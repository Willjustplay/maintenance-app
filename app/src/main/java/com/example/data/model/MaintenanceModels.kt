package com.example.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class EquipmentCategory(
    val id: String,
    val labelId: String,
    val defaultBudgetRp: Long,
    val supportsOdometer: Boolean = false
) {
    AC_ELECTRONICS("AC_ELECTRONICS", "AC & Elektronik", 500_000L, false),
    VEHICLE("VEHICLE", "Kendaraan", 600_000L, true),
    KITCHEN("KITCHEN", "Dapur", 200_000L, false),
    HOME_UTILITY("HOME_UTILITY", "Rumah & Utilitas", 300_000L, false),
    OTHER("OTHER", "Lainnya", 200_000L, false);

    companion object {
        fun fromId(raw: String): EquipmentCategory =
            entries.firstOrNull { it.id == raw } ?: OTHER
    }
}

enum class BillDebtType(
    val id: String,
    val labelId: String,
    val shortLabel: String
) {
    INSTALLMENT("INSTALLMENT", "Cicilan Peralatan", "Cicilan"),
    DEBT("DEBT", "Hutang Fleksibel", "Hutang"),
    RECURRING_BILL("RECURRING_BILL", "Tagihan Rutin", "Tagihan");

    companion object {
        fun fromId(raw: String): BillDebtType =
            entries.firstOrNull { it.id == raw } ?: RECURRING_BILL
    }
}

val DefaultPaymentMethods = listOf("Transfer", "QRIS", "Tunai", "Autodebet", "Lainnya")

@Entity(tableName = "equipment")
data class EquipmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: String,
    val brandOrLocation: String = "",
    val currentOdometerKm: Int? = null,
    val notes: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "maintenance_tasks",
    foreignKeys = [
        ForeignKey(
            entity = EquipmentEntity::class,
            parentColumns = ["id"],
            childColumns = ["equipmentId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["equipmentId"]), Index(value = ["nextDueDateMillis"])]
)
data class MaintenanceTaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val equipmentId: Long,
    val title: String,
    val intervalDays: Int,
    val intervalKm: Int? = null,
    val lastServiceDateMillis: Long? = null,
    val nextDueDateMillis: Long,
    val nextDueKm: Int? = null,
    val estimatedCost: Long = 0L,
    val reminderDaysBefore: Int = 3,
    val notes: String = "",
    val calendarEventId: Long? = null
)

@Entity(
    tableName = "service_logs",
    foreignKeys = [
        ForeignKey(
            entity = EquipmentEntity::class,
            parentColumns = ["id"],
            childColumns = ["equipmentId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["equipmentId"]), Index(value = ["yearMonth"])]
)
data class ServiceLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val equipmentId: Long,
    val taskId: Long? = null,
    val equipmentName: String,
    val taskTitle: String,
    val category: String,
    val serviceDateMillis: Long,
    val yearMonth: String,
    val cost: Long,
    val odometerKm: Int? = null,
    val notes: String = "",
    val receiptImagePath: String? = null,
    val performedByName: String = "Saya",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "bill_debts",
    foreignKeys = [
        ForeignKey(
            entity = EquipmentEntity::class,
            parentColumns = ["id"],
            childColumns = ["linkedEquipmentId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index(value = ["linkedEquipmentId"]), Index(value = ["nextDueDateMillis"])]
)
data class BillDebtEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val type: String,
    val linkedEquipmentId: Long? = null,
    val creditorOrProvider: String = "",
    val totalAmount: Long? = null,
    val installmentAmount: Long = 0L,
    val totalInstallments: Int? = null,
    val initialPaidAmount: Long = 0L,
    val initialPaidCount: Int = 0,
    val dueDayOfMonth: Int? = null,
    val intervalMonths: Int = 1,
    val nextDueDateMillis: Long? = null,
    val reminderDaysBefore: Int = 3,
    val isPaidOff: Boolean = false,
    val calendarEventId: Long? = null,
    val notes: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "bill_payments",
    foreignKeys = [
        ForeignKey(
            entity = BillDebtEntity::class,
            parentColumns = ["id"],
            childColumns = ["billDebtId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["billDebtId"]), Index(value = ["yearMonth"])]
)
data class BillPaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val billDebtId: Long,
    val billTitle: String,
    val billType: String,
    val paymentDateMillis: Long,
    val yearMonth: String,
    val amount: Long,
    val installmentNumber: Int? = null,
    val paymentMethod: String = "Transfer",
    val performedByName: String = "Saya",
    val receiptImagePath: String? = null,
    val notes: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "household_settings")
data class HouseholdSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val householdName: String = "Rumah Kami",
    val activeMemberName: String = "Saya",
    val membersCsv: String = "Saya,Pasangan",
    val monthlyTotalBudget: Long = 1_500_000L,
    val categoryBudgetsJson: String = "",
    val remindersEnabled: Boolean = true,
    val reminderDaysCsv: String = "7,3,1",
    val calendarAutoSync: Boolean = false,
    val selectedCalendarId: Long? = null,
    val selectedCalendarName: String = ""
)
