package com.encox3.manager.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "listening_sessions")
data class ListeningSession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val deviceName: String,
    val deviceAddress: String,
    val startTime: Long,
    val endTime: Long? = null,
    val avgVolumePercent: Int
)
