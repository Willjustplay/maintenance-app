package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.BillDebtEntity
import com.example.data.model.BillPaymentEntity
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

    @Query("UPDATE maintenance_tasks SET calendarEventId = :eventId WHERE id = :taskId")
    suspend fun updateTaskCalendarEventId(taskId: Long, eventId: Long?)

    // Service Logs
    @Query("SELECT * FROM service_logs ORDER BY serviceDateMillis DESC, createdAtMillis DESC")
    fun observeAllServiceLogs(): Flow<List<ServiceLogEntity>>

    @Query("SELECT * FROM service_logs ORDER BY serviceDateMillis DESC, createdAtMillis DESC")
    suspend fun getAllServiceLogsOnce(): List<ServiceLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertServiceLog(log: ServiceLogEntity): Long

    @Delete
    suspend fun deleteServiceLog(log: ServiceLogEntity)

    // Bills & Debts
    @Query("SELECT * FROM bill_debts ORDER BY isPaidOff ASC, CASE WHEN nextDueDateMillis IS NULL THEN 1 ELSE 0 END ASC, nextDueDateMillis ASC, title ASC")
    fun observeAllBillDebts(): Flow<List<BillDebtEntity>>

    @Query("SELECT * FROM bill_debts ORDER BY isPaidOff ASC, nextDueDateMillis ASC, title ASC")
    suspend fun getAllBillDebtsOnce(): List<BillDebtEntity>

    @Query("SELECT * FROM bill_debts WHERE id = :id")
    suspend fun getBillDebtById(id: Long): BillDebtEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBillDebt(billDebt: BillDebtEntity): Long

    @Update
    suspend fun updateBillDebt(billDebt: BillDebtEntity)

    @Delete
    suspend fun deleteBillDebt(billDebt: BillDebtEntity)

    @Query("UPDATE bill_debts SET calendarEventId = :eventId WHERE id = :billDebtId")
    suspend fun updateBillCalendarEventId(billDebtId: Long, eventId: Long?)

    // Bill Payments
    @Query("SELECT * FROM bill_payments ORDER BY paymentDateMillis DESC, createdAtMillis DESC")
    fun observeAllBillPayments(): Flow<List<BillPaymentEntity>>

    @Query("SELECT * FROM bill_payments ORDER BY paymentDateMillis DESC, createdAtMillis DESC")
    suspend fun getAllBillPaymentsOnce(): List<BillPaymentEntity>

    @Query("SELECT * FROM bill_payments WHERE billDebtId = :billDebtId ORDER BY paymentDateMillis DESC, createdAtMillis DESC")
    suspend fun getBillPaymentsForDebtOnce(billDebtId: Long): List<BillPaymentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBillPayment(payment: BillPaymentEntity): Long

    @Delete
    suspend fun deleteBillPayment(payment: BillPaymentEntity)

    // Household Settings
    @Query("SELECT * FROM household_settings WHERE id = 1")
    fun observeSettings(): Flow<HouseholdSettingsEntity?>

    @Query("SELECT * FROM household_settings WHERE id = 1")
    suspend fun getSettingsOnce(): HouseholdSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: HouseholdSettingsEntity)

    // Clear for full backup restore
    @Query("DELETE FROM bill_payments")
    suspend fun clearAllBillPayments()

    @Query("DELETE FROM bill_debts")
    suspend fun clearAllBillDebts()

    @Query("DELETE FROM service_logs")
    suspend fun clearAllLogs()

    @Query("DELETE FROM maintenance_tasks")
    suspend fun clearAllTasks()

    @Query("DELETE FROM equipment")
    suspend fun clearAllEquipment()
}
