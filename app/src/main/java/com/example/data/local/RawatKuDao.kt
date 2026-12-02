package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.EquipmentEntity
import com.example.data.model.HouseholdSettingsEntity
import com.example.data.model.MaintenanceTaskEntity
import com.example.data.model.ServiceLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RawatKuDao {

    // Equipment
    @Query("SELECT * FROM equipment ORDER BY name ASC")
    fun observeAllEquipment(): Flow<List<EquipmentEntity>>

    @Query("SELECT * FROM equipment ORDER BY name ASC")
    suspend fun getAllEquipmentOnce(): List<EquipmentEntity>

    @Query("SELECT * FROM equipment WHERE id = :id")
    suspend fun getEquipmentById(id: Long): EquipmentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEquipment(equipment: EquipmentEntity): Long

    @Update
    suspend fun updateEquipment(equipment: EquipmentEntity)

    @Delete
    suspend fun deleteEquipment(equipment: EquipmentEntity)

    // Maintenance Tasks
    @Query("SELECT * FROM maintenance_tasks ORDER BY nextDueDateMillis ASC")
    fun observeAllTasks(): Flow<List<MaintenanceTaskEntity>>

    @Query("SELECT * FROM maintenance_tasks ORDER BY nextDueDateMillis ASC")
    suspend fun getAllTasksOnce(): List<MaintenanceTaskEntity>

    @Query("SELECT * FROM maintenance_tasks WHERE id = :id")
    suspend fun getTaskById(id: Long): MaintenanceTaskEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: MaintenanceTaskEntity): Long

    @Update
    suspend fun updateTask(task: MaintenanceTaskEntity)

    @Delete
    suspend fun deleteTask(task: MaintenanceTaskEntity)

    // Service Logs
    @Query("SELECT * FROM service_logs ORDER BY serviceDateMillis DESC, createdAtMillis DESC")
    fun observeAllServiceLogs(): Flow<List<ServiceLogEntity>>

    @Query("SELECT * FROM service_logs ORDER BY serviceDateMillis DESC, createdAtMillis DESC")
    suspend fun getAllServiceLogsOnce(): List<ServiceLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertServiceLog(log: ServiceLogEntity): Long

    @Delete
    suspend fun deleteServiceLog(log: ServiceLogEntity)

    // Household Settings
    @Query("SELECT * FROM household_settings WHERE id = 1")
    fun observeSettings(): Flow<HouseholdSettingsEntity?>

    @Query("SELECT * FROM household_settings WHERE id = 1")
    suspend fun getSettingsOnce(): HouseholdSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: HouseholdSettingsEntity)

    // Clear for full backup restore
    @Query("DELETE FROM service_logs")
    suspend fun clearAllLogs()

    @Query("DELETE FROM maintenance_tasks")
    suspend fun clearAllTasks()

    @Query("DELETE FROM equipment")
    suspend fun clearAllEquipment()
}
