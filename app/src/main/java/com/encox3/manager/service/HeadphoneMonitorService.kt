package com.encox3.manager.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.AudioPlaybackConfiguration
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.encox3.manager.MainActivity
import com.encox3.manager.R
import com.encox3.manager.data.local.AppDatabase
import com.encox3.manager.data.local.ListeningSession
import com.encox3.manager.data.local.PreferencesStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class HeadphoneMonitorService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var audioManager: AudioManager? = null
    private lateinit var prefs: PreferencesStore
    private val dao by lazy { AppDatabase.getInstance(applicationContext).sessionDao() }

    private var currentSessionId: Long? = null
    private var sessionStarting = false
    private var cancelPendingStart = false
    private var volumeSamples = mutableListOf<Int>()
    private var isHeadphoneConnected = false
    private var isPlayingAudio = false
    private var activeDeviceName = "OPPO Enco X3"
    private var activeDeviceAddress = "BT-AUTO"
    private var callbacksRegistered = false

    private val handler = Handler(Looper.getMainLooper())

    private val deviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) {
            evaluateAudioDevices()
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) {
            evaluateAudioDevices()
        }
    }

    private val playbackRecheck = Runnable {
        isPlayingAudio = isActivelyPlayingAudio()
        syncSessionState()
    }

    private val playbackCallback = object : AudioManager.AudioPlaybackCallback() {
        override fun onPlaybackConfigChanged(configs: List<AudioPlaybackConfiguration>) {
            isPlayingAudio = isActivelyPlayingAudio()
            syncSessionState()
            // AudioManager.isMusicActive can lag 100-300ms behind AudioPlaybackCallback when a track starts;
            // schedule a single one-shot recheck so song starts / track transitions are never missed.
            handler.removeCallbacks(playbackRecheck)
            handler.postDelayed(playbackRecheck, 400L)
        }
    }

    private val volumeSampler = object : Runnable {
        override fun run() {
            if (currentSessionId != null) {
                volumeSamples.add(currentVolumePercent())
                prefs.lastSessionHeartbeatMs = System.currentTimeMillis()
                handler.postDelayed(this, 30_000L)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        prefs = PreferencesStore(applicationContext)
        audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager

        val fgsOk = runCatching {
            ensureChannel()
            startForegroundSafe("ENCO X3")
            true
        }.onFailure { e ->
            Log.e(TAG, "Foreground start rejected by OS", e)
        }.getOrDefault(false)

        if (!fgsOk) {
            stopSelf()
            return
        }

        // Close any orphaned active rows left behind by force-stop / swipe-kill using the last saved heartbeat
        // (NEVER System.currentTimeMillis(), which would credit hours spent while the process was dead!)
        serviceScope.launch {
            val now = System.currentTimeMillis()
            val safeEnd = prefs.lastSessionHeartbeatMs.takeIf { it in 1L..now } ?: now
            runCatching {
                dao.closeStaleSessions(safeEnd)
                dao.pruneTinySessions()
            }
            handler.post {
                runCatching {
                    audioManager?.registerAudioDeviceCallback(deviceCallback, handler)
                    audioManager?.registerAudioPlaybackCallback(playbackCallback, handler)
                    callbacksRegistered = true
                    evaluateAudioDevices()
                }.onFailure { e ->
                    Log.e(TAG, "Audio callback registration failed", e)
                }
            }
        }
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        if (currentSessionId != null || sessionStarting) {
            prefs.lastSessionHeartbeatMs = System.currentTimeMillis()
        }
        super.onTaskRemoved(rootIntent)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                closeActiveSession()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_SYNC_PREFS -> {
                evaluateAudioDevices()
            }
        }
        return START_STICKY
    }

    private fun isActivelyPlayingAudio(): Boolean {
        val am = audioManager ?: return false
        return runCatching {
            am.isMusicActive ||
                am.mode == AudioManager.MODE_IN_COMMUNICATION ||
                am.mode == AudioManager.MODE_IN_CALL
        }.getOrDefault(false)
    }

    private fun evaluateAudioDevices() {
        val am = audioManager ?: return
        runCatching {
            val outputs = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            val bt = outputs.firstOrNull {
                it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                    it.type == AudioDeviceInfo.TYPE_BLE_HEADSET
            }
            isHeadphoneConnected = bt != null
            if (bt != null) {
                val name = runCatching { bt.productName?.toString() }.getOrNull()
                    ?.takeIf { it.isNotBlank() } ?: "OPPO Enco X3"
                val addr = runCatching { bt.address }.getOrNull().orEmpty()
                activeDeviceName = name
                activeDeviceAddress = addr.ifBlank { name }
            }
            // Query active audio state immediately (callback only fires on subsequent changes)
            isPlayingAudio = isActivelyPlayingAudio()
            syncSessionState()
        }
    }

    private fun syncSessionState() {
        if (!prefs.autoTracking) {
            closeActiveSession()
            return
        }
        val now = System.currentTimeMillis()
        val shouldTrack = if (prefs.trackOnConnectOnly) {
            isHeadphoneConnected
        } else {
            isHeadphoneConnected && isPlayingAudio
        }
        if (shouldTrack) {
            cancelPendingStart = false
            if (currentSessionId == null && !sessionStarting) {
                sessionStarting = true
                val vol = currentVolumePercent()
                volumeSamples.clear()
                volumeSamples.add(vol)
                prefs.lastSessionHeartbeatMs = now
                val devName = activeDeviceName
                val devAddr = activeDeviceAddress
                serviceScope.launch {
                    val id = dao.insert(
                        ListeningSession(
                            deviceName = devName,
                            deviceAddress = devAddr,
                            startTime = now,
                            endTime = null,
                            avgVolumePercent = vol
                        )
                    )
                    handler.post {
                        sessionStarting = false
                        if (cancelPendingStart) {
                            cancelPendingStart = false
                            val endNow = System.currentTimeMillis()
                            prefs.lastSessionHeartbeatMs = endNow
                            serviceScope.launch {
                                dao.closeSession(id, endNow, vol)
                            }
                        } else {
                            currentSessionId = id
                            handler.removeCallbacks(volumeSampler)
                            handler.postDelayed(volumeSampler, 30_000L)
                            updateNotification("$devName · REC")
                        }
                    }
                }
            }
        } else {
            closeActiveSession()
        }
    }

    private fun closeActiveSession() {
        if (sessionStarting) {
            cancelPendingStart = true
        }
        val id = currentSessionId ?: return
        handler.removeCallbacks(volumeSampler)
        val avg = if (volumeSamples.isNotEmpty()) volumeSamples.average().toInt() else currentVolumePercent()
        val endTime = System.currentTimeMillis()
        prefs.lastSessionHeartbeatMs = endTime
        currentSessionId = null
        volumeSamples.clear()
        serviceScope.launch {
            dao.closeSession(id, endTime, avg)
            updateNotification("ENCO X3")
        }
    }

    private fun currentVolumePercent(): Int {
        val am = audioManager ?: return 0
        return runCatching {
            val vol = am.getStreamVolume(AudioManager.STREAM_MUSIC)
            val maxVol = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            if (maxVol > 0) (vol * 100 / maxVol).coerceIn(0, 100) else 0
        }.getOrDefault(0)
    }

    private fun ensureChannel() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notif_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            setShowBadge(false)
            enableLights(false)
            enableVibration(false)
        }
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(text: String): Notification {
        val intent = Intent(this, MainActivity::class.java)
        val pending = PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_enco)
            .setContentTitle(text)
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(pending)
            .build()
    }

    private fun startForegroundSafe(text: String) {
        val notification = buildNotification(text)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, notification)
        }
    }

    private fun updateNotification(text: String) {
        runCatching {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            manager.notify(NOTIF_ID, buildNotification(text))
        }
    }

    override fun onDestroy() {
        closeActiveSession()
        handler.removeCallbacks(volumeSampler)
        handler.removeCallbacks(playbackRecheck)
        if (callbacksRegistered) {
            runCatching {
                audioManager?.unregisterAudioDeviceCallback(deviceCallback)
                audioManager?.unregisterAudioPlaybackCallback(playbackCallback)
            }
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val TAG = "EncoMonitorService"
        private const val CHANNEL_ID = "encox3_tracking"
        private const val NOTIF_ID = 1003
        const val ACTION_STOP = "com.encox3.manager.STOP_TRACKING"
        const val ACTION_SYNC_PREFS = "com.encox3.manager.SYNC_PREFS"

        fun start(context: Context) {
            runCatching {
                val intent = Intent(context, HeadphoneMonitorService::class.java)
                ContextCompat.startForegroundService(context, intent)
            }.onFailure { e ->
                Log.e(TAG, "Failed to start monitor service", e)
            }
        }

        fun syncPrefs(context: Context) {
            runCatching {
                val intent = Intent(context, HeadphoneMonitorService::class.java).apply {
                    action = ACTION_SYNC_PREFS
                }
                context.startService(intent)
            }
        }
    }
}
