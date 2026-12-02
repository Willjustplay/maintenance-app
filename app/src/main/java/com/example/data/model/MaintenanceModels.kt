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
    val notes: String = ""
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

@Entity(tableName = "household_settings")
data class HouseholdSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val householdName: String = "Rumah Kami",
    val activeMemberName: String = "Saya",
    val membersCsv: String = "Saya,Pasangan",
    val monthlyTotalBudget: Long = 1_500_000L,
    val categoryBudgetsJson: String = "",
    val remindersEnabled: Boolean = true,
    val reminderDaysCsv: String = "7,3,1"
)
