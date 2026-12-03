package com.example

import com.example.calendar.CalendarSyncManager
import com.example.data.model.BillDebtEntity
import com.example.data.model.BillDebtType
import com.example.data.model.BillPaymentEntity
import com.example.data.model.EquipmentCategory
import com.example.data.model.EquipmentEntity
import com.example.data.model.MaintenanceTaskEntity
import com.example.data.model.ServiceLogEntity
import com.example.domain.BudgetAlertLevel
import com.example.domain.BudgetAnalytics
import com.example.domain.DAY_MILLIS
import com.example.domain.HouseholdConfig
import com.example.domain.TaskUrgency
import com.example.domain.advanceDueDateByMonths
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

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

    @Test
    fun `bill debt summary tracks initial prior payments plus logged payments accurately`() {
        val now = 1_796_200_000_000L
        val motor = EquipmentEntity(id = 10, name = "Motor Vario", category = EquipmentCategory.VEHICLE.id)
        val installment = BillDebtEntity(
            id = 1,
            title = "Cicilan Motor Vario",
            type = BillDebtType.INSTALLMENT.id,
            linkedEquipmentId = 10,
            creditorOrProvider = "BCA Finance",
            totalAmount = 30_000_000L,
            installmentAmount = 1_250_000L,
            totalInstallments = 24,
            initialPaidAmount = 6_250_000L,
            initialPaidCount = 5,
            dueDayOfMonth = 5,
            intervalMonths = 1,
            nextDueDateMillis = now + 3 * DAY_MILLIS
        )
        val recurringPln = BillDebtEntity(
            id = 2,
            title = "Listrik PLN",
            type = BillDebtType.RECURRING_BILL.id,
            installmentAmount = 350_000L,
            initialPaidAmount = 700_000L,
            initialPaidCount = 2,
            nextDueDateMillis = now + 10 * DAY_MILLIS
        )
        val payments = listOf(
            BillPaymentEntity(
                id = 101,
                billDebtId = 1,
                billTitle = "Cicilan Motor Vario",
                billType = BillDebtType.INSTALLMENT.id,
                paymentDateMillis = now - 30 * DAY_MILLIS,
                yearMonth = "2026-11",
                amount = 1_250_000L,
                installmentNumber = 6
            ),
            BillPaymentEntity(
                id = 102,
                billDebtId = 1,
                billTitle = "Cicilan Motor Vario",
                billType = BillDebtType.INSTALLMENT.id,
                paymentDateMillis = now,
                yearMonth = "2026-12",
                amount = 1_250_000L,
                installmentNumber = 7
            ),
            BillPaymentEntity(
                id = 103,
                billDebtId = 2,
                billTitle = "Listrik PLN",
                billType = BillDebtType.RECURRING_BILL.id,
                paymentDateMillis = now,
                yearMonth = "2026-12",
                amount = 365_000L,
                installmentNumber = 3
            )
        )

        val summaries = BudgetAnalytics.buildBillDebtSummaries(
            bills = listOf(installment, recurringPln),
            payments = payments,
            equipmentList = listOf(motor),
            nowMillis = now
        )
        val motorSummary = summaries.first { it.bill.id == 1L }
        assertEquals(8_750_000L, motorSummary.totalPaidAmount)
        assertEquals(7, motorSummary.totalPaidCount)
        assertEquals(21_250_000L, motorSummary.remainingAmount)
        assertEquals(17, motorSummary.remainingInstallments)
        assertEquals("Motor Vario", motorSummary.linkedEquipment?.name)
        assertFalse(motorSummary.isPaidOff)
        assertEquals(TaskUrgency.DUE_SOON, motorSummary.urgency)

        val plnSummary = summaries.first { it.bill.id == 2L }
        assertEquals(1_065_000L, plnSummary.totalPaidAmount)
        assertEquals(3, plnSummary.totalPaidCount)
        assertNull(plnSummary.remainingAmount)
        assertFalse(plnSummary.isPaidOff)
    }

    @Test
    fun `monthly report keeps bill payments separated from maintenance budget alerts`() {
        val config = HouseholdConfig(monthlyTotalBudget = 1_000_000L)
        val serviceLogs = listOf(
            ServiceLogEntity(
                id = 1,
                equipmentId = 1,
                equipmentName = "AC Kamar",
                taskTitle = "Cuci AC",
                category = EquipmentCategory.AC_ELECTRONICS.id,
                serviceDateMillis = 1_796_200_000_000L,
                yearMonth = "2026-12",
                cost = 150_000L
            )
        )
        val bill = BillDebtEntity(
            id = 1,
            title = "Cicilan Motor",
            type = BillDebtType.INSTALLMENT.id,
            totalAmount = 12_000_000L,
            installmentAmount = 1_500_000L,
            totalInstallments = 8
        )
        val billPayments = listOf(
            BillPaymentEntity(
                id = 1,
                billDebtId = 1,
                billTitle = "Cicilan Motor",
                billType = BillDebtType.INSTALLMENT.id,
                paymentDateMillis = 1_796_200_000_000L,
                yearMonth = "2026-12",
                amount = 1_500_000L,
                installmentNumber = 1
            )
        )
        val billSummaries = BudgetAnalytics.buildBillDebtSummaries(listOf(bill), billPayments, emptyList())
        val report = BudgetAnalytics.buildMonthlyReport("2026-12", serviceLogs, config, billPayments, billSummaries)

        // Maintenance budget remains SAFE (150k / 1M) even though 1.5M was paid toward installments
        assertEquals(150_000L, report.totalSpent)
        assertEquals(BudgetAlertLevel.SAFE, report.totalAlertLevel)
        assertEquals(1_500_000L, report.billSummary.totalBillPaid)
        assertEquals(1, report.billSummary.paymentCount)
        assertEquals(1_650_000L, report.combinedTotalSpent)
        assertEquals(10_500_000L, report.billSummary.totalActiveRemainingDebt)
    }

    @Test
    fun `advanceDueDateByMonths clamps end of month and preserves preferred day`() {
        val jan31 = Calendar.getInstance().apply {
            set(2026, Calendar.JANUARY, 31, 9, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val febDue = advanceDueDateByMonths(jan31, 1, preferredDayOfMonth = 31)
        val febCal = Calendar.getInstance().apply { timeInMillis = febDue }
        assertEquals(Calendar.FEBRUARY, febCal.get(Calendar.MONTH))
        assertEquals(28, febCal.get(Calendar.DAY_OF_MONTH))

        val marDue = advanceDueDateByMonths(febDue, 1, preferredDayOfMonth = 31)
        val marCal = Calendar.getInstance().apply { timeInMillis = marDue }
        assertEquals(Calendar.MARCH, marCal.get(Calendar.MONTH))
        assertEquals(31, marCal.get(Calendar.DAY_OF_MONTH))
    }

    @Test
    fun `generateIcsContent outputs valid VCALENDAR events for tasks and unpaid bills only`() {
        val now = 1_796_200_000_000L
        val eq = EquipmentEntity(id = 1, name = "AC Kamar", category = EquipmentCategory.AC_ELECTRONICS.id)
        val task = MaintenanceTaskEntity(
            id = 10,
            equipmentId = 1,
            title = "Cuci AC",
            intervalDays = 90,
            nextDueDateMillis = now + 5 * DAY_MILLIS
        )
        val activeBill = BillDebtEntity(
            id = 20,
            title = "Cicilan Motor",
            type = BillDebtType.INSTALLMENT.id,
            totalAmount = 12_000_000L,
            installmentAmount = 1_000_000L,
            totalInstallments = 12,
            initialPaidCount = 2,
            initialPaidAmount = 2_000_000L,
            intervalMonths = 1,
            nextDueDateMillis = now + 4 * DAY_MILLIS
        )
        val paidOffBill = BillDebtEntity(
            id = 21,
            title = "Hutang Lunas",
            type = BillDebtType.DEBT.id,
            totalAmount = 1_000_000L,
            initialPaidAmount = 1_000_000L,
            initialPaidCount = 1,
            isPaidOff = true,
            nextDueDateMillis = now + 4 * DAY_MILLIS
        )

        val upcoming = BudgetAnalytics.buildUpcomingTasks(listOf(eq), listOf(task), now)
        val bills = BudgetAnalytics.buildBillDebtSummaries(listOf(activeBill, paidOffBill), emptyList(), listOf(eq), now)
        val ics = CalendarSyncManager.generateIcsContent("Rumah Kami", upcoming, bills, now)

        assertTrue(ics.contains("BEGIN:VCALENDAR"))
        assertTrue(ics.contains("END:VCALENDAR"))
        assertTrue(ics.contains("SUMMARY:[RawatKu] AC Kamar: Cuci AC"))
        assertTrue(ics.contains("SUMMARY:[RawatKu] Bayar Cicilan Motor (ke-3/12)"))
        assertTrue(ics.contains("RRULE:FREQ=MONTHLY;INTERVAL=1;COUNT=10"))
        assertTrue(ics.contains("BEGIN:VALARM"))
        assertFalse(ics.contains("Hutang Lunas"))
    }
}
