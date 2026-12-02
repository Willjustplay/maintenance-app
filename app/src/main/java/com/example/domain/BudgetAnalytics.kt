package com.example.domain

import com.example.data.model.BillDebtEntity
import com.example.data.model.BillDebtType
import com.example.data.model.BillPaymentEntity
import com.example.data.model.EquipmentCategory
import com.example.data.model.EquipmentEntity
import com.example.data.model.HouseholdSettingsEntity
import com.example.data.model.MaintenanceTaskEntity
import com.example.data.model.ServiceLogEntity
import org.json.JSONObject
import kotlin.math.abs

enum class BudgetAlertLevel {
    SAFE,
    WARNING_80,
    EXCEEDED_100
}

data class HouseholdConfig(
    val householdName: String = "Rumah Kami",
    val activeMemberName: String = "Saya",
    val members: List<String> = listOf("Saya", "Pasangan"),
    val monthlyTotalBudget: Long = 1_500_000L,
    val categoryBudgets: Map<EquipmentCategory, Long> = defaultCategoryBudgets(),
    val remindersEnabled: Boolean = true,
    val reminderDays: List<Int> = listOf(7, 3, 1),
    val calendarAutoSync: Boolean = false,
    val selectedCalendarId: Long? = null,
    val selectedCalendarName: String = ""
) {
    fun toEntity(): HouseholdSettingsEntity {
        val json = JSONObject()
        categoryBudgets.forEach { (cat, value) -> json.put(cat.id, value) }
        return HouseholdSettingsEntity(
            id = 1,
            householdName = householdName.ifBlank { "Rumah Kami" },
            activeMemberName = activeMemberName.ifBlank { members.firstOrNull() ?: "Saya" },
            membersCsv = members.filter { it.isNotBlank() }.distinct().joinToString(","),
            monthlyTotalBudget = monthlyTotalBudget.coerceAtLeast(0L),
            categoryBudgetsJson = json.toString(),
            remindersEnabled = remindersEnabled,
            reminderDaysCsv = reminderDays.sortedDescending().joinToString(","),
            calendarAutoSync = calendarAutoSync,
            selectedCalendarId = selectedCalendarId,
            selectedCalendarName = selectedCalendarName
        )
    }

    companion object {
        fun fromEntity(entity: HouseholdSettingsEntity?): HouseholdConfig {
            if (entity == null) return HouseholdConfig()
            val members = entity.membersCsv
                .split(",")
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .ifEmpty { listOf("Saya", "Pasangan") }
            val active = if (entity.activeMemberName in members) {
                entity.activeMemberName
            } else {
                members.first()
            }
            val parsedBudgets = defaultCategoryBudgets().toMutableMap()
            if (entity.categoryBudgetsJson.isNotBlank()) {
                runCatching {
                    val obj = JSONObject(entity.categoryBudgetsJson)
                    EquipmentCategory.entries.forEach { cat ->
                        if (obj.has(cat.id)) {
                            parsedBudgets[cat] = obj.optLong(cat.id, cat.defaultBudgetRp).coerceAtLeast(0L)
                        }
                    }
                }
            }
            val reminderDays = entity.reminderDaysCsv
                .split(",")
                .mapNotNull { it.trim().toIntOrNull() }
                .filter { it in 0..30 }
                .distinct()
                .sortedDescending()
                .ifEmpty { listOf(7, 3, 1) }

            return HouseholdConfig(
                householdName = entity.householdName.ifBlank { "Rumah Kami" },
                activeMemberName = active,
                members = members,
                monthlyTotalBudget = entity.monthlyTotalBudget.coerceAtLeast(0L),
                categoryBudgets = parsedBudgets,
                remindersEnabled = entity.remindersEnabled,
                reminderDays = reminderDays,
                calendarAutoSync = entity.calendarAutoSync,
                selectedCalendarId = entity.selectedCalendarId,
                selectedCalendarName = entity.selectedCalendarName
            )
        }
    }
}

data class UpcomingTaskItem(
    val task: MaintenanceTaskEntity,
    val equipment: EquipmentEntity,
    val category: EquipmentCategory,
    val daysRemaining: Int,
    val urgency: TaskUrgency,
    val kmRemaining: Int?
)

data class BillDebtSummary(
    val bill: BillDebtEntity,
    val type: BillDebtType,
    val linkedEquipment: EquipmentEntity?,
    val payments: List<BillPaymentEntity>,
    val totalPaidAmount: Long,
    val totalPaidCount: Int,
    val targetTotalAmount: Long?,
    val remainingAmount: Long?,
    val remainingInstallments: Int?,
    val progressRatio: Float,
    val isPaidOff: Boolean,
    val isPaidThisMonth: Boolean,
    val daysRemaining: Int?,
    val urgency: TaskUrgency?,
    val estimatedPayoffLabel: String?
)

sealed interface AgendaItem {
    val dueDateMillis: Long
    val daysRemaining: Int
    val urgency: TaskUrgency
    val key: String

    data class Maintenance(val item: UpcomingTaskItem) : AgendaItem {
        override val dueDateMillis: Long get() = item.task.nextDueDateMillis
        override val daysRemaining: Int get() = item.daysRemaining
        override val urgency: TaskUrgency get() = item.urgency
        override val key: String get() = "maint_${item.task.id}"
    }

    data class BillDebt(val summary: BillDebtSummary) : AgendaItem {
        override val dueDateMillis: Long get() = summary.bill.nextDueDateMillis ?: Long.MAX_VALUE
        override val daysRemaining: Int get() = summary.daysRemaining ?: Int.MAX_VALUE
        override val urgency: TaskUrgency get() = summary.urgency ?: TaskUrgency.UPCOMING
        override val key: String get() = "bill_${summary.bill.id}"
    }
}

data class CategoryBudgetStatus(
    val category: EquipmentCategory,
    val spent: Long,
    val budget: Long,
    val ratio: Float,
    val alertLevel: BudgetAlertLevel
)

data class BudgetAlertItem(
    val title: String,
    val message: String,
    val isExceeded: Boolean
)

data class MonthlyTrendPoint(
    val yearMonth: String,
    val shortLabel: String,
    val totalSpent: Long,
    val serviceCount: Int
)

data class EquipmentSpendItem(
    val equipmentId: Long,
    val equipmentName: String,
    val category: EquipmentCategory,
    val totalSpent: Long,
    val serviceCount: Int
)

data class MonthlyBillReportSummary(
    val yearMonth: String = currentYearMonth(),
    val totalBillPaid: Long = 0L,
    val paymentCount: Int = 0,
    val paidByType: Map<BillDebtType, Long> = emptyMap(),
    val totalActiveRemainingDebt: Long = 0L,
    val activeDebtCount: Int = 0,
    val monthPayments: List<BillPaymentEntity> = emptyList()
)

data class MonthlyReportSummary(
    val yearMonth: String,
    val monthDisplayName: String,
    val totalSpent: Long,
    val totalBudget: Long,
    val remaining: Long,
    val ratio: Float,
    val totalAlertLevel: BudgetAlertLevel,
    val categoryStatuses: List<CategoryBudgetStatus>,
    val activeAlerts: List<BudgetAlertItem>,
    val sixMonthTrend: List<MonthlyTrendPoint>,
    val topEquipment: List<EquipmentSpendItem>,
    val monthLogs: List<ServiceLogEntity>,
    val billSummary: MonthlyBillReportSummary = MonthlyBillReportSummary(yearMonth = yearMonth)
) {
    val combinedTotalSpent: Long get() = totalSpent + billSummary.totalBillPaid
}

object BudgetAnalytics {

    fun alertLevelFor(spent: Long, budget: Long): BudgetAlertLevel {
        if (budget <= 0L) return BudgetAlertLevel.SAFE
        val ratio = spent.toDouble() / budget.toDouble()
        return when {
            ratio >= 1.0 -> BudgetAlertLevel.EXCEEDED_100
            ratio >= 0.8 -> BudgetAlertLevel.WARNING_80
            else -> BudgetAlertLevel.SAFE
        }
    }

    fun buildUpcomingTasks(
        equipmentList: List<EquipmentEntity>,
        tasks: List<MaintenanceTaskEntity>,
        nowMillis: Long = System.currentTimeMillis()
    ): List<UpcomingTaskItem> {
        val equipmentMap = equipmentList.associateBy { it.id }
        return tasks.mapNotNull { task ->
            val equipment = equipmentMap[task.equipmentId] ?: return@mapNotNull null
            val days = daysUntilDue(task.nextDueDateMillis, nowMillis)
            val kmRemaining = if (task.nextDueKm != null && equipment.currentOdometerKm != null) {
                task.nextDueKm - equipment.currentOdometerKm
            } else null
            val urgency = when {
                days < 0 || (kmRemaining != null && kmRemaining <= 0) -> TaskUrgency.OVERDUE
                days <= 7 || (kmRemaining != null && kmRemaining <= 300) -> TaskUrgency.DUE_SOON
                else -> TaskUrgency.UPCOMING
            }
            UpcomingTaskItem(
                task = task,
                equipment = equipment,
                category = EquipmentCategory.fromId(equipment.category),
                daysRemaining = days,
                urgency = urgency,
                kmRemaining = kmRemaining
            )
        }.sortedWith(compareBy<UpcomingTaskItem> { it.daysRemaining }.thenBy { it.equipment.name })
    }

    fun buildBillDebtSummaries(
        bills: List<BillDebtEntity>,
        payments: List<BillPaymentEntity>,
        equipmentList: List<EquipmentEntity>,
        nowMillis: Long = System.currentTimeMillis()
    ): List<BillDebtSummary> {
        val equipmentMap = equipmentList.associateBy { it.id }
        val paymentsByBill = payments.groupBy { it.billDebtId }
        val curYm = yearMonthFromMillis(nowMillis)

        return bills.map { bill ->
            val type = BillDebtType.fromId(bill.type)
            val billPayments = paymentsByBill[bill.id].orEmpty()
                .sortedWith(compareByDescending<BillPaymentEntity> { it.paymentDateMillis }.thenByDescending { it.createdAtMillis })

            val totalPaidAmount = bill.initialPaidAmount.coerceAtLeast(0L) + billPayments.sumOf { it.amount }
            val totalPaidCount = bill.initialPaidCount.coerceAtLeast(0) + billPayments.size

            val computedTotalTarget: Long? = when (type) {
                BillDebtType.RECURRING_BILL -> null
                BillDebtType.INSTALLMENT -> bill.totalAmount?.takeIf { it > 0L }
                    ?: if (bill.totalInstallments != null && bill.totalInstallments > 0 && bill.installmentAmount > 0L) {
                        bill.installmentAmount * bill.totalInstallments.toLong()
                    } else null
                BillDebtType.DEBT -> bill.totalAmount?.takeIf { it > 0L }
            }

            val remainingAmount = computedTotalTarget?.let { (it - totalPaidAmount).coerceAtLeast(0L) }
            val remainingInstallments = bill.totalInstallments
                ?.takeIf { it > 0 }
                ?.let { (it - totalPaidCount).coerceAtLeast(0) }

            val reachedAmountTarget = computedTotalTarget != null && totalPaidAmount >= computedTotalTarget
            val reachedCountTarget = bill.totalInstallments != null &&
                bill.totalInstallments > 0 &&
                totalPaidCount >= bill.totalInstallments

            val effectivePaidOff = if (type == BillDebtType.RECURRING_BILL) {
                bill.isPaidOff
            } else {
                bill.isPaidOff || reachedAmountTarget || reachedCountTarget
            }

            val progressRatio = when {
                type == BillDebtType.RECURRING_BILL -> 0f
                effectivePaidOff -> 1f
                computedTotalTarget != null && computedTotalTarget > 0L ->
                    (totalPaidAmount.toFloat() / computedTotalTarget.toFloat()).coerceIn(0f, 1f)
                bill.totalInstallments != null && bill.totalInstallments > 0 ->
                    (totalPaidCount.toFloat() / bill.totalInstallments.toFloat()).coerceIn(0f, 1f)
                else -> 0f
            }

            val isPaidThisMonth = billPayments.any { it.yearMonth == curYm }
            val daysRemaining = if (!effectivePaidOff && bill.nextDueDateMillis != null) {
                daysUntilDue(bill.nextDueDateMillis, nowMillis)
            } else null
            val urgency = daysRemaining?.let { urgencyForDays(it) }

            val estimatedPayoff = if (!effectivePaidOff && type == BillDebtType.INSTALLMENT) {
                formatEstimatedPayoffMonth(
                    nextDueMillis = bill.nextDueDateMillis,
                    remainingInstallments = remainingInstallments,
                    intervalMonths = bill.intervalMonths.coerceAtLeast(1),
                    preferredDayOfMonth = bill.dueDayOfMonth
                )
            } else null

            BillDebtSummary(
                bill = bill,
                type = type,
                linkedEquipment = bill.linkedEquipmentId?.let { equipmentMap[it] },
                payments = billPayments,
                totalPaidAmount = totalPaidAmount,
                totalPaidCount = totalPaidCount,
                targetTotalAmount = computedTotalTarget,
                remainingAmount = remainingAmount,
                remainingInstallments = remainingInstallments,
                progressRatio = progressRatio,
                isPaidOff = effectivePaidOff,
                isPaidThisMonth = isPaidThisMonth,
                daysRemaining = daysRemaining,
                urgency = urgency,
                estimatedPayoffLabel = estimatedPayoff
            )
        }.sortedWith(
            compareBy<BillDebtSummary> { it.isPaidOff }
                .thenBy { it.daysRemaining ?: Int.MAX_VALUE }
                .thenBy { it.bill.title }
        )
    }

    fun buildUnifiedAgenda(
        upcomingTasks: List<UpcomingTaskItem>,
        billSummaries: List<BillDebtSummary>
    ): List<AgendaItem> {
        val taskItems = upcomingTasks.map { AgendaItem.Maintenance(it) }
        val billItems = billSummaries
            .filter { !it.isPaidOff && it.bill.nextDueDateMillis != null }
            .map { AgendaItem.BillDebt(it) }
        return (taskItems + billItems).sortedWith(
            compareBy<AgendaItem> { it.daysRemaining }.thenBy { it.dueDateMillis }
        )
    }

    fun buildMonthlyBillSummary(
        selectedYearMonth: String,
        allPayments: List<BillPaymentEntity>,
        billSummaries: List<BillDebtSummary>
    ): MonthlyBillReportSummary {
        val monthPayments = allPayments.filter { it.yearMonth == selectedYearMonth }
        val totalPaid = monthPayments.sumOf { it.amount }
        val byType = BillDebtType.entries.associateWith { type ->
            monthPayments.filter { BillDebtType.fromId(it.billType) == type }.sumOf { it.amount }
        }
        val activeDebts = billSummaries.filter { !it.isPaidOff && it.remainingAmount != null && it.remainingAmount > 0L }
        val remainingTotal = activeDebts.sumOf { it.remainingAmount ?: 0L }

        return MonthlyBillReportSummary(
            yearMonth = selectedYearMonth,
            totalBillPaid = totalPaid,
            paymentCount = monthPayments.size,
            paidByType = byType,
            totalActiveRemainingDebt = remainingTotal,
            activeDebtCount = activeDebts.size,
            monthPayments = monthPayments
        )
    }

    fun buildMonthlyReport(
        selectedYearMonth: String,
        allLogs: List<ServiceLogEntity>,
        config: HouseholdConfig,
        allBillPayments: List<BillPaymentEntity> = emptyList(),
        billSummaries: List<BillDebtSummary> = emptyList()
    ): MonthlyReportSummary {
        val monthLogs = allLogs.filter { it.yearMonth == selectedYearMonth }
        val totalSpent = monthLogs.sumOf { it.cost }
        val totalBudget = config.monthlyTotalBudget
        val remaining = totalBudget - totalSpent
        val totalRatio = if (totalBudget > 0L) (totalSpent.toFloat() / totalBudget.toFloat()) else 0f
        val totalAlert = alertLevelFor(totalSpent, totalBudget)

        val categoryStatuses = EquipmentCategory.entries.map { cat ->
            val spent = monthLogs.filter { EquipmentCategory.fromId(it.category) == cat }.sumOf { it.cost }
            val limit = config.categoryBudgets[cat] ?: cat.defaultBudgetRp
            val ratio = if (limit > 0L) (spent.toFloat() / limit.toFloat()) else 0f
            CategoryBudgetStatus(
                category = cat,
                spent = spent,
                budget = limit,
                ratio = ratio,
                alertLevel = alertLevelFor(spent, limit)
            )
        }

        val alerts = mutableListOf<BudgetAlertItem>()
        when (totalAlert) {
            BudgetAlertLevel.EXCEEDED_100 -> alerts.add(
                BudgetAlertItem(
                    title = "Anggaran Total Terlewati",
                    message = "Pengeluaran bulan ini melebihi batas sebesar ${formatRupiah(abs(remaining))}.",
                    isExceeded = true
                )
            )
            BudgetAlertLevel.WARNING_80 -> alerts.add(
                BudgetAlertItem(
                    title = "Anggaran Total Hampir Penuh",
                    message = "Terpakai ${(totalRatio * 100).toInt()}% dari batas bulanan (sisa ${formatRupiah(remaining)}).",
                    isExceeded = false
                )
            )
            BudgetAlertLevel.SAFE -> Unit
        }

        categoryStatuses.forEach { status ->
            when (status.alertLevel) {
                BudgetAlertLevel.EXCEEDED_100 -> alerts.add(
                    BudgetAlertItem(
                        title = "Kategori ${status.category.labelId} Over Budget",
                        message = "Terpakai ${formatRupiah(status.spent)} dari batas ${formatRupiah(status.budget)}.",
                        isExceeded = true
                    )
                )
                BudgetAlertLevel.WARNING_80 -> alerts.add(
                    BudgetAlertItem(
                        title = "Kategori ${status.category.labelId} Mendekati Batas",
                        message = "Sudah ${(status.ratio * 100).toInt()}% (${formatRupiah(status.spent)} / ${formatRupiah(status.budget)}).",
                        isExceeded = false
                    )
                )
                BudgetAlertLevel.SAFE -> Unit
            }
        }

        val sixMonthTrend = (-5..0).map { offset ->
            val ym = shiftYearMonth(selectedYearMonth, offset)
            val logsInMonth = allLogs.filter { it.yearMonth == ym }
            MonthlyTrendPoint(
                yearMonth = ym,
                shortLabel = formatYearMonthShortLabel(ym),
                totalSpent = logsInMonth.sumOf { it.cost },
                serviceCount = logsInMonth.size
            )
        }

        val topEquipment = monthLogs
            .groupBy { it.equipmentId to it.equipmentName }
            .map { (key, logs) ->
                EquipmentSpendItem(
                    equipmentId = key.first,
                    equipmentName = key.second,
                    category = EquipmentCategory.fromId(logs.first().category),
                    totalSpent = logs.sumOf { it.cost },
                    serviceCount = logs.size
                )
            }
            .sortedByDescending { it.totalSpent }

        val billSummary = buildMonthlyBillSummary(selectedYearMonth, allBillPayments, billSummaries)

        return MonthlyReportSummary(
            yearMonth = selectedYearMonth,
            monthDisplayName = formatYearMonthDisplay(selectedYearMonth),
            totalSpent = totalSpent,
            totalBudget = totalBudget,
            remaining = remaining,
            ratio = totalRatio,
            totalAlertLevel = totalAlert,
            categoryStatuses = categoryStatuses,
            activeAlerts = alerts,
            sixMonthTrend = sixMonthTrend,
            topEquipment = topEquipment,
            monthLogs = monthLogs,
            billSummary = billSummary
        )
    }
}
