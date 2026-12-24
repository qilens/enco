package com.encox3.manager.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ListeningSessionDao {

    @Query("SELECT * FROM listening_sessions ORDER BY startTime DESC")
    fun observeAll(): Flow<List<ListeningSession>>

    @Query("SELECT * FROM listening_sessions WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ListeningSession?

    @Query("SELECT * FROM listening_sessions WHERE endTime IS NULL ORDER BY startTime DESC LIMIT 1")
    suspend fun getActiveSession(): ListeningSession?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: ListeningSession): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(sessions: List<ListeningSession>)

    @Update
    suspend fun update(session: ListeningSession)

    @Query("UPDATE listening_sessions SET endTime = :endTime, avgVolumePercent = :avgVolume WHERE id = :id")
    suspend fun closeSession(id: Long, endTime: Long, avgVolume: Int)

    @Query(
        "UPDATE listening_sessions " +
            "SET endTime = CASE WHEN :fallbackEnd > startTime THEN :fallbackEnd ELSE startTime END " +
            "WHERE endTime IS NULL"
    )
    suspend fun closeStaleSessions(fallbackEnd: Long)

    @Query("DELETE FROM listening_sessions WHERE endTime IS NOT NULL AND (endTime - startTime) < 5000")
    suspend fun pruneTinySessions()

    @Query("SELECT COUNT(*) FROM listening_sessions")
    suspend fun count(): Int

    @Query("DELETE FROM listening_sessions")
    suspend fun clearAll()

    @Query("DELETE FROM listening_sessions WHERE deviceAddress IN ('AA:BB:CC:11:22:33', 'DD:EE:FF:44:55:66')")
    suspend fun clearDemoSeeded()
}
