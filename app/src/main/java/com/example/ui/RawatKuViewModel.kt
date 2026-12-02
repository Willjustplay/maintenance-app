package com.example.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.calendar.CalendarSyncManager
import com.example.calendar.DeviceCalendarInfo
import com.example.data.local.RawatKuDatabase
import com.example.data.model.BillDebtEntity
import com.example.data.model.BillDebtType
import com.example.data.model.BillPaymentEntity
import com.example.data.model.EquipmentCategory
import com.example.data.model.EquipmentEntity
import com.example.data.model.MaintenanceTaskEntity
import com.example.data.model.ServiceLogEntity
import com.example.data.repository.RawatKuRepository
import com.example.domain.AgendaItem
import com.example.domain.BillDebtSummary
import com.example.domain.BudgetAnalytics
import com.example.domain.HouseholdConfig
import com.example.domain.MonthlyReportSummary
import com.example.domain.TaskUrgency
import com.example.domain.UpcomingTaskItem
import com.example.domain.currentYearMonth
import com.example.domain.shiftYearMonth
import com.example.domain.startOfDayMillis
import com.example.reminder.ReminderNotificationHelper
import com.example.reminder.ReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class HomeUrgencyFilter(val label: String) {
    ALL("Semua"),
    OVERDUE("Terlambat"),
    DUE_SOON("≤ 7 Hari"),
    UPCOMING("Terjadwal")
}

enum class HomeAgendaTypeFilter(val label: String) {
    ALL("Semua"),
    MAINTENANCE("Servis Alat"),
    BILLS("Hutang & Tagihan")
}

enum class HomeViewMode {
    LIST,
    CALENDAR
}

enum class EquipmentSubTab(val label: String) {
    EQUIPMENT("Peralatan"),
    BILLS_DEBTS("Hutang & Tagihan")
}

enum class BillListFilter(val label: String) {
    ACTIVE("Aktif"),
    INSTALLMENT("Cicilan"),
    DEBT("Hutang"),
    RECURRING_BILL("Tagihan"),
    PAID_OFF("Lunas")
}

data class RawatKuUiState(
    val isLoading: Boolean = true,
    val settings: HouseholdConfig = HouseholdConfig(),
    val equipmentList: List<EquipmentEntity> = emptyList(),
    val tasksList: List<MaintenanceTaskEntity> = emptyList(),
    val serviceLogs: List<ServiceLogEntity> = emptyList(),
    val upcomingTasks: List<UpcomingTaskItem> = emptyList(),
    val billDebts: List<BillDebtEntity> = emptyList(),
    val billPayments: List<BillPaymentEntity> = emptyList(),
    val billSummaries: List<BillDebtSummary> = emptyList(),
    val unifiedAgenda: List<AgendaItem> = emptyList(),
    val homeFilter: HomeUrgencyFilter = HomeUrgencyFilter.ALL,
    val homeTypeFilter: HomeAgendaTypeFilter = HomeAgendaTypeFilter.ALL,
    val homeViewMode: HomeViewMode = HomeViewMode.LIST,
    val calendarYearMonth: String = currentYearMonth(),
    val selectedCalendarDayMillis: Long? = null,
    val equipmentSubTab: EquipmentSubTab = EquipmentSubTab.EQUIPMENT,
    val equipmentSearch: String = "",
    val selectedCategoryFilter: EquipmentCategory? = null,
    val billSearch: String = "",
    val selectedBillFilter: BillListFilter = BillListFilter.ACTIVE,
    val selectedReportMonth: String = currentYearMonth(),
    val currentMonthSummary: MonthlyReportSummary = BudgetAnalytics.buildMonthlyReport(
        currentYearMonth(), emptyList(), HouseholdConfig()
    ),
    val selectedMonthSummary: MonthlyReportSummary = BudgetAnalytics.buildMonthlyReport(
        currentYearMonth(), emptyList(), HouseholdConfig()
    ),
    val snackbarMessage: String? = null
) {
    val overdueCount: Int get() = unifiedAgenda.count { it.urgency == TaskUrgency.OVERDUE }
    val dueSoonCount: Int get() = unifiedAgenda.count { it.urgency == TaskUrgency.DUE_SOON }
    val safeCount: Int get() = unifiedAgenda.count { it.urgency == TaskUrgency.UPCOMING }

    val activeBillsCount: Int get() = billSummaries.count { !it.isPaidOff }
    val totalActiveRemainingDebt: Long
        get() = billSummaries.filter { !it.isPaidOff }.sumOf { it.remainingAmount ?: 0L }
    val totalBillPaidAllTime: Long
        get() = billSummaries.sumOf { it.totalPaidAmount }
    val totalBillPaidCountAllTime: Int
        get() = billSummaries.sumOf { it.totalPaidCount }

    val filteredAgenda: List<AgendaItem>
        get() = unifiedAgenda.filter { item ->
            val matchesUrgency = when (homeFilter) {
                HomeUrgencyFilter.ALL -> true
                HomeUrgencyFilter.OVERDUE -> item.urgency == TaskUrgency.OVERDUE
                HomeUrgencyFilter.DUE_SOON -> item.urgency == TaskUrgency.DUE_SOON
                HomeUrgencyFilter.UPCOMING -> item.urgency == TaskUrgency.UPCOMING
            }
            val matchesType = when (homeTypeFilter) {
                HomeAgendaTypeFilter.ALL -> true
                HomeAgendaTypeFilter.MAINTENANCE -> item is AgendaItem.Maintenance
                HomeAgendaTypeFilter.BILLS -> item is AgendaItem.BillDebt
            }
            matchesUrgency && matchesType
        }

    val filteredEquipment: List<EquipmentEntity>
        get() = equipmentList.filter { eq ->
            val matchesCat = selectedCategoryFilter == null ||
                EquipmentCategory.fromId(eq.category) == selectedCategoryFilter
            val query = equipmentSearch.trim().lowercase()
            val matchesQuery = query.isEmpty() ||
                eq.name.lowercase().contains(query) ||
                eq.brandOrLocation.lowercase().contains(query) ||
                eq.notes.lowercase().contains(query)
            matchesCat && matchesQuery
        }

    val filteredBills: List<BillDebtSummary>
        get() = billSummaries.filter { summary ->
            val matchesFilter = when (selectedBillFilter) {
                BillListFilter.ACTIVE -> !summary.isPaidOff
                BillListFilter.INSTALLMENT -> !summary.isPaidOff && summary.type == BillDebtType.INSTALLMENT
                BillListFilter.DEBT -> !summary.isPaidOff && summary.type == BillDebtType.DEBT
                BillListFilter.RECURRING_BILL -> !summary.isPaidOff && summary.type == BillDebtType.RECURRING_BILL
                BillListFilter.PAID_OFF -> summary.isPaidOff
            }
            val query = billSearch.trim().lowercase()
            val matchesQuery = query.isEmpty() ||
                summary.bill.title.lowercase().contains(query) ||
                summary.bill.creditorOrProvider.lowercase().contains(query) ||
                summary.bill.notes.lowercase().contains(query) ||
                (summary.linkedEquipment?.name?.lowercase()?.contains(query) == true)
            matchesFilter && matchesQuery
        }
}

private data class FilterState(
    val homeFilter: HomeUrgencyFilter = HomeUrgencyFilter.ALL,
    val homeTypeFilter: HomeAgendaTypeFilter = HomeAgendaTypeFilter.ALL,
    val homeViewMode: HomeViewMode = HomeViewMode.LIST,
    val calendarYearMonth: String = currentYearMonth(),
    val selectedCalendarDayMillis: Long? = null,
    val equipmentSubTab: EquipmentSubTab = EquipmentSubTab.EQUIPMENT,
    val equipmentSearch: String = "",
    val selectedCategoryFilter: EquipmentCategory? = null,
    val billSearch: String = "",
    val selectedBillFilter: BillListFilter = BillListFilter.ACTIVE,
    val selectedReportMonth: String = currentYearMonth(),
    val snackbarMessage: String? = null
)

private data class CoreDataBundle(
    val settings: HouseholdConfig,
    val equipment: List<EquipmentEntity>,
    val tasks: List<MaintenanceTaskEntity>,
    val logs: List<ServiceLogEntity>
)

class RawatKuViewModel(
    private val repository: RawatKuRepository,
    private val appContext: Context
) : ViewModel() {

    private val filterState = MutableStateFlow(FilterState())

    private val coreDataFlow = combine(
        repository.settingsFlow,
        repository.equipmentFlow,
        repository.tasksFlow,
        repository.serviceLogsFlow
    ) { settings, equipment, tasks, logs ->
        CoreDataBundle(settings, equipment, tasks, logs)
    }

    val uiState: StateFlow<RawatKuUiState> = combine(
        coreDataFlow,
        repository.billDebtsFlow,
        repository.billPaymentsFlow,
        filterState
    ) { core, bills, billPayments, filters ->
        val upcoming = BudgetAnalytics.buildUpcomingTasks(core.equipment, core.tasks)
        val billSummaries = BudgetAnalytics.buildBillDebtSummaries(bills, billPayments, core.equipment)
        val unifiedAgenda = BudgetAnalytics.buildUnifiedAgenda(upcoming, billSummaries)
        val curYm = currentYearMonth()
        val curSummary = BudgetAnalytics.buildMonthlyReport(
            selectedYearMonth = curYm,
            allLogs = core.logs,
            config = core.settings,
            allBillPayments = billPayments,
            billSummaries = billSummaries
        )
        val selSummary = if (filters.selectedReportMonth == curYm) {
            curSummary
        } else {
            BudgetAnalytics.buildMonthlyReport(
                selectedYearMonth = filters.selectedReportMonth,
                allLogs = core.logs,
                config = core.settings,
                allBillPayments = billPayments,
                billSummaries = billSummaries
            )
        }
        RawatKuUiState(
            isLoading = false,
            settings = core.settings,
            equipmentList = core.equipment,
            tasksList = core.tasks,
            serviceLogs = core.logs,
            upcomingTasks = upcoming,
            billDebts = bills,
            billPayments = billPayments,
            billSummaries = billSummaries,
            unifiedAgenda = unifiedAgenda,
            homeFilter = filters.homeFilter,
            homeTypeFilter = filters.homeTypeFilter,
            homeViewMode = filters.homeViewMode,
            calendarYearMonth = filters.calendarYearMonth,
            selectedCalendarDayMillis = filters.selectedCalendarDayMillis,
            equipmentSubTab = filters.equipmentSubTab,
            equipmentSearch = filters.equipmentSearch,
            selectedCategoryFilter = filters.selectedCategoryFilter,
            billSearch = filters.billSearch,
            selectedBillFilter = filters.selectedBillFilter,
            selectedReportMonth = filters.selectedReportMonth,
            currentMonthSummary = curSummary,
            selectedMonthSummary = selSummary,
            snackbarMessage = filters.snackbarMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = RawatKuUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureDefaultSettings()
            ReminderNotificationHelper.ensureChannel(appContext)
            ReminderScheduler.scheduleDailyReminderCheck(appContext, true)
        }
    }

    fun setHomeFilter(filter: HomeUrgencyFilter) {
        filterState.value = filterState.value.copy(homeFilter = filter)
    }

    fun setHomeTypeFilter(filter: HomeAgendaTypeFilter) {
        filterState.value = filterState.value.copy(homeTypeFilter = filter)
    }

    fun setHomeViewMode(mode: HomeViewMode) {
        filterState.value = filterState.value.copy(homeViewMode = mode)
    }

    fun shiftCalendarMonth(delta: Int) {
        val next = shiftYearMonth(filterState.value.calendarYearMonth, delta)
        filterState.value = filterState.value.copy(
            calendarYearMonth = next,
            selectedCalendarDayMillis = null
        )
    }

    fun selectCalendarDay(dayMillis: Long?) {
        val normalized = dayMillis?.let { startOfDayMillis(it) }
        val current = filterState.value.selectedCalendarDayMillis
        filterState.value = filterState.value.copy(
            selectedCalendarDayMillis = if (normalized == current) null else normalized
        )
    }

    fun setEquipmentSubTab(subTab: EquipmentSubTab) {
        filterState.value = filterState.value.copy(equipmentSubTab = subTab)
    }

    fun setEquipmentSearch(query: String) {
        filterState.value = filterState.value.copy(equipmentSearch = query)
    }

    fun setCategoryFilter(category: EquipmentCategory?) {
        filterState.value = filterState.value.copy(selectedCategoryFilter = category)
    }

    fun setBillSearch(query: String) {
        filterState.value = filterState.value.copy(billSearch = query)
    }

    fun setBillFilter(filter: BillListFilter) {
        filterState.value = filterState.value.copy(selectedBillFilter = filter)
    }

    fun selectReportMonth(yearMonth: String) {
        filterState.value = filterState.value.copy(selectedReportMonth = yearMonth)
    }

    fun shiftReportMonth(delta: Int) {
        val next = shiftYearMonth(filterState.value.selectedReportMonth, delta)
        filterState.value = filterState.value.copy(selectedReportMonth = next)
    }

    fun clearSnackbar() {
        filterState.value = filterState.value.copy(snackbarMessage = null)
    }

    fun showMessage(msg: String) {
        filterState.value = filterState.value.copy(snackbarMessage = msg)
    }

    // Equipment & Maintenance Tasks
    fun addEquipment(
        name: String,
        category: EquipmentCategory,
        brandOrLocation: String,
        currentOdometerKm: Int?,
        notes: String,
        initialTaskTitle: String?,
        initialIntervalDays: Int?,
        initialIntervalKm: Int?,
        initialNextDueMillis: Long?,
        initialEstimatedCost: Long,
        initialReminderDays: Int
    ) {
        viewModelScope.launch {
            repository.addEquipmentWithInitialTask(
                name = name,
                category = category,
                brandOrLocation = brandOrLocation,
                currentOdometerKm = currentOdometerKm,
                notes = notes,
                initialTaskTitle = initialTaskTitle,
                initialIntervalDays = initialIntervalDays,
                initialIntervalKm = initialIntervalKm,
                initialNextDueMillis = initialNextDueMillis,
                initialEstimatedCost = initialEstimatedCost,
                initialReminderDays = initialReminderDays
            )
            ReminderScheduler.scheduleDailyReminderCheck(appContext, uiState.value.settings.remindersEnabled)
            maybeAutoSyncCalendarSilent()
            showMessage("Alat \"${name.trim()}\" berhasil ditambahkan")
        }
    }

    fun updateEquipment(equipment: EquipmentEntity) {
        viewModelScope.launch {
            repository.updateEquipment(equipment)
            maybeAutoSyncCalendarSilent()
            showMessage("Data ${equipment.name} diperbarui")
        }
    }

    fun deleteEquipment(equipment: EquipmentEntity) {
        viewModelScope.launch {
            val taskEventIds = uiState.value.tasksList
                .filter { it.equipmentId == equipment.id }
                .mapNotNull { it.calendarEventId }
            repository.deleteEquipment(equipment)
            if (taskEventIds.isNotEmpty() && CalendarSyncManager.hasCalendarPermissions(appContext)) {
                withContext(Dispatchers.IO) {
                    taskEventIds.forEach { CalendarSyncManager.deleteEvent(appContext, it) }
                }
            }
            showMessage("${equipment.name} dihapus")
        }
    }

    fun saveTask(task: MaintenanceTaskEntity) {
        viewModelScope.launch {
            repository.addOrUpdateTask(task)
            ReminderScheduler.scheduleDailyReminderCheck(appContext, uiState.value.settings.remindersEnabled)
            maybeAutoSyncCalendarSilent()
            showMessage("Jadwal \"${task.title}\" disimpan")
        }
    }

    fun deleteTask(task: MaintenanceTaskEntity) {
        viewModelScope.launch {
            repository.deleteTask(task)
            if (task.calendarEventId != null && CalendarSyncManager.hasCalendarPermissions(appContext)) {
                withContext(Dispatchers.IO) {
                    CalendarSyncManager.deleteEvent(appContext, task.calendarEventId)
                }
            }
            showMessage("Jadwal \"${task.title}\" dihapus")
        }
    }

    fun recordService(
        equipment: EquipmentEntity,
        task: MaintenanceTaskEntity?,
        taskTitle: String,
        serviceDateMillis: Long,
        cost: Long,
        odometerKm: Int?,
        notes: String,
        receiptUri: Uri?,
        performedByName: String
    ) {
        viewModelScope.launch {
            val savedReceiptPath = receiptUri?.let { repository.saveCompressedReceipt(it) }
            repository.recordServiceCompletion(
                equipment = equipment,
                task = task,
                taskTitle = taskTitle,
                serviceDateMillis = serviceDateMillis,
                cost = cost,
                odometerKm = odometerKm,
                notes = notes,
                receiptImagePath = savedReceiptPath,
                performedByName = performedByName
            )
            ReminderScheduler.scheduleDailyReminderCheck(appContext, uiState.value.settings.remindersEnabled)
            maybeAutoSyncCalendarSilent()
            showMessage("Riwayat servis ${equipment.name} tersimpan")
        }
    }

    fun deleteServiceLog(log: ServiceLogEntity) {
        viewModelScope.launch {
            repository.deleteServiceLog(log)
            showMessage("Catatan servis dihapus")
        }
    }

    // Bills & Debts
    fun saveBillDebt(billDebt: BillDebtEntity) {
        viewModelScope.launch {
            repository.addOrUpdateBillDebt(billDebt)
            ReminderScheduler.scheduleDailyReminderCheck(appContext, uiState.value.settings.remindersEnabled)
            maybeAutoSyncCalendarSilent()
            showMessage("\"${billDebt.title}\" berhasil disimpan")
        }
    }

    fun deleteBillDebt(billDebt: BillDebtEntity) {
        viewModelScope.launch {
            repository.deleteBillDebt(billDebt)
            if (billDebt.calendarEventId != null && CalendarSyncManager.hasCalendarPermissions(appContext)) {
                withContext(Dispatchers.IO) {
                    CalendarSyncManager.deleteEvent(appContext, billDebt.calendarEventId)
                }
            }
            showMessage("\"${billDebt.title}\" dihapus")
        }
    }

    fun toggleBillPaidOff(billDebt: BillDebtEntity, paidOff: Boolean) {
        viewModelScope.launch {
            repository.setBillDebtPaidOff(billDebt, paidOff)
            maybeAutoSyncCalendarSilent()
            showMessage(
                if (paidOff) "\"${billDebt.title}\" ditandai LUNAS"
                else "\"${billDebt.title}\" diaktifkan kembali"
            )
        }
    }

    fun recordBillPayment(
        bill: BillDebtEntity,
        paymentDateMillis: Long,
        amount: Long,
        paymentMethod: String,
        notes: String,
        receiptUri: Uri?,
        performedByName: String
    ) {
        viewModelScope.launch {
            val savedReceiptPath = receiptUri?.let { repository.saveCompressedReceipt(it) }
            val updated = repository.recordBillPayment(
                bill = bill,
                paymentDateMillis = paymentDateMillis,
                amount = amount,
                paymentMethod = paymentMethod,
                notes = notes,
                receiptImagePath = savedReceiptPath,
                performedByName = performedByName
            )
            ReminderScheduler.scheduleDailyReminderCheck(appContext, uiState.value.settings.remindersEnabled)
            maybeAutoSyncCalendarSilent()
            showMessage(
                if (updated.isPaidOff && !bill.isPaidOff) "Pembayaran tersimpan · \"${bill.title}\" sekarang LUNAS!"
                else "Pembayaran \"${bill.title}\" tersimpan"
            )
        }
    }

    fun deleteBillPayment(payment: BillPaymentEntity) {
        viewModelScope.launch {
            repository.deleteBillPayment(payment)
            maybeAutoSyncCalendarSilent()
            showMessage("Riwayat pembayaran dihapus")
        }
    }

    // Budget, Household & Reminders
    fun updateBudgets(monthlyTotalBudget: Long, categoryBudgets: Map<EquipmentCategory, Long>) {
        viewModelScope.launch {
            val updated = uiState.value.settings.copy(
                monthlyTotalBudget = monthlyTotalBudget,
                categoryBudgets = categoryBudgets
            )
            repository.saveSettings(updated)
            showMessage("Anggaran bulanan berhasil diperbarui")
        }
    }

    fun updateHouseholdProfile(householdName: String, activeMember: String, members: List<String>) {
        viewModelScope.launch {
            val cleanMembers = members.map { it.trim() }.filter { it.isNotBlank() }.distinct()
                .ifEmpty { listOf("Saya") }
            val safeActive = if (activeMember in cleanMembers) activeMember else cleanMembers.first()
            val updated = uiState.value.settings.copy(
                householdName = householdName.trim().ifBlank { "Rumah Kami" },
                activeMemberName = safeActive,
                members = cleanMembers
            )
            repository.saveSettings(updated)
            showMessage("Profil rumah tangga diperbarui")
        }
    }

    fun selectActiveMember(memberName: String) {
        viewModelScope.launch {
            val current = uiState.value.settings
            if (memberName in current.members) {
                repository.saveSettings(current.copy(activeMemberName = memberName))
                showMessage("Pencatat aktif: $memberName")
            }
        }
    }

    fun updateReminderSettings(enabled: Boolean, reminderDays: List<Int>) {
        viewModelScope.launch {
            val safeDays = reminderDays.filter { it in 0..30 }.distinct().sortedDescending()
                .ifEmpty { listOf(3, 1) }
            val updated = uiState.value.settings.copy(
                remindersEnabled = enabled,
                reminderDays = safeDays
            )
            repository.saveSettings(updated)
            ReminderScheduler.scheduleDailyReminderCheck(appContext, enabled)
            showMessage(if (enabled) "Pengingat jatuh tempo diaktifkan" else "Pengingat dinonaktifkan")
        }
    }

    fun triggerTestNotification() {
        val nextAgenda = uiState.value.unifiedAgenda.firstOrNull()
        val sent = ReminderNotificationHelper.showTestNotification(appContext, nextAgenda)
        showMessage(
            if (sent) "Notifikasi pengingat tes dikirim"
            else "Aktifkan izin notifikasi terlebih dahulu"
        )
    }

    // Calendar Integration
    fun updateCalendarSettings(
        autoSync: Boolean,
        calendar: DeviceCalendarInfo?
    ) {
        viewModelScope.launch {
            val current = uiState.value.settings
            val updated = current.copy(
                calendarAutoSync = autoSync,
                selectedCalendarId = calendar?.id ?: current.selectedCalendarId,
                selectedCalendarName = calendar?.displayName ?: current.selectedCalendarName
            )
            repository.saveSettings(updated)
            if (autoSync && updated.selectedCalendarId != null && CalendarSyncManager.hasCalendarPermissions(appContext)) {
                syncAllToDeviceCalendar(updated.selectedCalendarId, updated.selectedCalendarName)
            } else {
                showMessage(
                    if (autoSync) "Sinkronisasi kalender otomatis aktif"
                    else "Sinkronisasi kalender otomatis dimatikan"
                )
            }
        }
    }

    fun syncAllToDeviceCalendar(
        explicitCalendarId: Long? = null,
        explicitCalendarName: String? = null
    ) {
        viewModelScope.launch {
            if (!CalendarSyncManager.hasCalendarPermissions(appContext)) {
                showMessage("Aktifkan izin Kalender terlebih dahulu")
                return@launch
            }
            val calendars = withContext(Dispatchers.IO) {
                CalendarSyncManager.listWritableCalendars(appContext)
            }
            if (calendars.isEmpty()) {
                showMessage("Tidak ditemukan akun kalender yang bisa ditulis di perangkat ini")
                return@launch
            }

            val currentSettings = uiState.value.settings
            val targetCal = calendars.firstOrNull { it.id == (explicitCalendarId ?: currentSettings.selectedCalendarId) }
                ?: calendars.firstOrNull { it.isPrimary }
                ?: calendars.first()

            if (currentSettings.selectedCalendarId != targetCal.id ||
                currentSettings.selectedCalendarName != targetCal.displayName
            ) {
                repository.saveSettings(
                    currentSettings.copy(
                        selectedCalendarId = targetCal.id,
                        selectedCalendarName = explicitCalendarName?.ifBlank { targetCal.displayName } ?: targetCal.displayName
                    )
                )
            }

            val state = uiState.value
            val result = withContext(Dispatchers.IO) {
                CalendarSyncManager.syncAllSchedules(
                    context = appContext,
                    calendarId = targetCal.id,
                    tasks = state.upcomingTasks,
                    bills = state.billSummaries,
                    onTaskEventIdUpdated = { taskId, eventId ->
                        repository.updateTaskCalendarEventId(taskId, eventId)
                    },
                    onBillEventIdUpdated = { billId, eventId ->
                        repository.updateBillCalendarEventId(billId, eventId)
                    }
                )
            }

            showMessage(
                if (result.totalSynced > 0 || result.removedCount > 0) {
                    "Tersinkron ke ${targetCal.displayName}: ${result.syncedTasks} servis & ${result.syncedBills} tagihan/hutang"
                } else {
                    "Belum ada jadwal aktif untuk disinkronkan ke kalender"
                }
            )
        }
    }

    private suspend fun maybeAutoSyncCalendarSilent() {
        val settings = uiState.value.settings
        val calId = settings.selectedCalendarId ?: return
        if (!settings.calendarAutoSync || !CalendarSyncManager.hasCalendarPermissions(appContext)) return
        withContext(Dispatchers.IO) {
            val state = uiState.value
            CalendarSyncManager.syncAllSchedules(
                context = appContext,
                calendarId = calId,
                tasks = state.upcomingTasks,
                bills = state.billSummaries,
                onTaskEventIdUpdated = { taskId, eventId ->
                    repository.updateTaskCalendarEventId(taskId, eventId)
                },
                onBillEventIdUpdated = { billId, eventId ->
                    repository.updateBillCalendarEventId(billId, eventId)
                }
            )
        }
    }

    fun exportCalendarIcs(onIntentReady: (Intent) -> Unit) {
        viewModelScope.launch {
            val state = uiState.value
            val totalEvents = state.upcomingTasks.size +
                state.billSummaries.count { !it.isPaidOff && it.bill.nextDueDateMillis != null }
            if (totalEvents == 0) {
                showMessage("Belum ada jadwal servis atau tagihan aktif untuk diekspor")
                return@launch
            }
            val intent = withContext(Dispatchers.IO) {
                val ics = CalendarSyncManager.generateIcsContent(
                    householdName = state.settings.householdName,
                    tasks = state.upcomingTasks,
                    bills = state.billSummaries
                )
                CalendarSyncManager.createIcsShareIntent(appContext, state.settings.householdName, ics)
            }
            if (intent != null) {
                onIntentReady(intent)
            } else {
                showMessage("Gagal menyiapkan file kalender (.ics)")
            }
        }
    }

    // Backup & Restore
    fun exportBackupJson(onReady: (String) -> Unit) {
        viewModelScope.launch {
            val json = repository.exportHouseholdBackupJson()
            onReady(json)
        }
    }

    fun importBackupJson(jsonText: String) {
        viewModelScope.launch {
            val result = repository.importHouseholdBackupJson(jsonText)
            result.onSuccess { (eqCount, billCount) ->
                ReminderScheduler.scheduleDailyReminderCheck(appContext, uiState.value.settings.remindersEnabled)
                showMessage("Berhasil memuat $eqCount peralatan & $billCount hutang/tagihan dari cadangan")
            }.onFailure {
                showMessage("Format data cadangan tidak valid. Pastikan seluruh teks JSON disalin.")
            }
        }
    }

    companion object {
        fun factory(context: Context): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val appCtx = context.applicationContext
                val dao = RawatKuDatabase.getInstance(appCtx).rawatKuDao()
                val repo = RawatKuRepository(dao, appCtx)
                return RawatKuViewModel(repo, appCtx) as T
            }
        }
    }
}
