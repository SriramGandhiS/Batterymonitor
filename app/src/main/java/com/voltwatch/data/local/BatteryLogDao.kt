package com.voltwatch.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * DAO for battery log CRUD operations.
 * Uses Flow for reactive observation of historical data.
 */
@Dao
interface BatteryLogDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: BatteryLogEntity)

    @Query("SELECT * FROM battery_logs ORDER BY timestamp DESC")
    fun getAllLogs(): Flow<List<BatteryLogEntity>>

    @Query("SELECT * FROM battery_logs ORDER BY timestamp DESC LIMIT :limit")
    fun getRecentLogs(limit: Int): Flow<List<BatteryLogEntity>>

    @Query("SELECT * FROM battery_logs WHERE timestamp >= :since ORDER BY timestamp ASC")
    fun getLogsSince(since: Long): Flow<List<BatteryLogEntity>>

    @Query("DELETE FROM battery_logs WHERE timestamp < :before")
    suspend fun deleteLogsBefore(before: Long)

    @Query("SELECT COUNT(*) FROM battery_logs")
    suspend fun getLogCount(): Int
}
