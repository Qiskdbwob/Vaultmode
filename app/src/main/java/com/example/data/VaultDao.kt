package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface VaultDao {
    @Query("SELECT * FROM vault_profiles ORDER BY isPreset DESC, createdAt ASC")
    fun observeProfiles(): Flow<List<VaultProfileEntity>>

    @Query("SELECT * FROM vault_profiles WHERE id = :id LIMIT 1")
    suspend fun getProfileById(id: Long): VaultProfileEntity?

    @Query("SELECT COUNT(*) FROM vault_profiles")
    suspend fun getProfileCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfile(profile: VaultProfileEntity): Long

    @Update
    suspend fun updateProfile(profile: VaultProfileEntity)

    @Query("DELETE FROM vault_profiles WHERE id = :id")
    suspend fun deleteProfileById(id: Long)

    @Query("SELECT * FROM security_logs ORDER BY timestamp DESC LIMIT 100")
    fun observeSecurityLogs(): Flow<List<SecurityLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: SecurityLogEntity)

    @Query("DELETE FROM security_logs")
    suspend fun clearLogs()
}
