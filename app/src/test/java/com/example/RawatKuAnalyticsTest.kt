package com.example

import com.example.data.model.EquipmentCategory
import com.example.data.model.EquipmentEntity
import com.example.data.model.MaintenanceTaskEntity
import com.example.data.model.ServiceLogEntity
import com.example.domain.BudgetAlertLevel
import com.example.domain.BudgetAnalytics
import com.example.domain.DAY_MILLIS
import com.example.domain.HouseholdConfig
import com.example.domain.TaskUrgency
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RawatKuAnalyticsTest {

    @Test
    fun `budget alerts trigger at 80 percent warning and 100 percent exceeded`() {
        val config = HouseholdConfig(
            monthlyTotalBudget = 1_000_000L,
            categoryBudgets = mapOf(
                EquipmentCategory.AC_ELECTRONICS to 300_000L,
                EquipmentCategory.VEHICLE to 500_000L,
                EquipmentCategory.KITCHEN to 200_000L,
                EquipmentCategory.HOME_UTILITY to 200_000L,
                EquipmentCategory.OTHER to 200_000L
            )
        )
        val logs = listOf(
            ServiceLogEntity(
                id = 1,
                equipmentId = 1,
                equipmentName = "AC Kamar",
                taskTitle = "Cuci AC",
                category = EquipmentCategory.AC_ELECTRONICS.id,
                serviceDateMillis = 1_700_000_000_000L,
                yearMonth = "2026-12",
                cost = 350_000L
            ),
            ServiceLogEntity(
                id = 2,
                equipmentId = 2,
                equipmentName = "Motor Vario",
                taskTitle = "Ganti Oli & CVT",
                category = EquipmentCategory.VEHICLE.id,
                serviceDateMillis = 1_700_000_000_000L,
                yearMonth = "2026-12",
                cost = 460_000L
            )
        )

        val summary = BudgetAnalytics.buildMonthlyReport("2026-12", logs, config)
        assertEquals(810_000L, summary.totalSpent)
        assertEquals(BudgetAlertLevel.WARNING_80, summary.totalAlertLevel)
        val acStatus = summary.categoryStatuses.first { it.category == EquipmentCategory.AC_ELECTRONICS }
        assertEquals(BudgetAlertLevel.EXCEEDED_100, acStatus.alertLevel)
        val vehicleStatus = summary.categoryStatuses.first { it.category == EquipmentCategory.VEHICLE }
        assertEquals(BudgetAlertLevel.WARNING_80, vehicleStatus.alertLevel)
        assertTrue(summary.activeAlerts.size >= 3)
    }

    @Test
    fun `upcoming tasks sort overdue first then due soon then upcoming`() {
        val now = 1_750_000_000_000L
        val ac = EquipmentEntity(id = 1, name = "AC Kamar", category = EquipmentCategory.AC_ELECTRONICS.id)
        val motor = EquipmentEntity(id = 2, name = "Motor Vario", category = EquipmentCategory.VEHICLE.id, currentOdometerKm = 12000)

        val tasks = listOf(
            MaintenanceTaskEntity(id = 1, equipmentId = 1, title = "Cuci AC", intervalDays = 90, nextDueDateMillis = now + 20 * DAY_MILLIS),
            MaintenanceTaskEntity(id = 2, equipmentId = 2, title = "Ganti Oli", intervalDays = 60, nextDueDateMillis = now - 2 * DAY_MILLIS),
            MaintenanceTaskEntity(id = 3, equipmentId = 2, title = "Servis CVT", intervalDays = 180, nextDueDateMillis = now + 4 * DAY_MILLIS)
        )

        val upcoming = BudgetAnalytics.buildUpcomingTasks(listOf(ac, motor), tasks, now)
        assertEquals(TaskUrgency.OVERDUE, upcoming[0].urgency)
        assertEquals("Ganti Oli", upcoming[0].task.title)
        assertEquals(TaskUrgency.DUE_SOON, upcoming[1].urgency)
        assertEquals(TaskUrgency.UPCOMING, upcoming[2].urgency)
    }
}
