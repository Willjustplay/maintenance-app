package com.example.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.RawatKuDatabase
import com.example.data.model.EquipmentCategory
import com.example.data.model.EquipmentEntity
import com.example.data.model.MaintenanceTaskEntity
import com.example.data.model.ServiceLogEntity
import com.example.data.repository.RawatKuRepository
import com.example.domain.BudgetAnalytics
import com.example.domain.HouseholdConfig
import com.example.domain.MonthlyReportSummary
import com.example.domain.TaskUrgency
import com.example.domain.UpcomingTaskItem
import com.example.domain.currentYearMonth
import com.example.domain.shiftYearMonth
import com.example.reminder.ReminderNotificationHelper
import com.example.reminder.ReminderScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class HomeUrgencyFilter(val label: String) {
    ALL("Semua"),
    OVERDUE("Terlambat"),
    DUE_SOON("Minggu Ini"),
    UPCOMING("Terjadwal")
}

data class RawatKuUiState(
    val isLoading: Boolean = true,
    val settings: HouseholdConfig = HouseholdConfig(),
    val equipmentList: List<EquipmentEntity> = emptyList(),
    val tasksList: List<MaintenanceTaskEntity> = emptyList(),
    val serviceLogs: List<ServiceLogEntity> = emptyList(),
    val upcomingTasks: List<UpcomingTaskItem> = emptyList(),
    val homeFilter: HomeUrgencyFilter = HomeUrgencyFilter.ALL,
    val equipmentSearch: String = "",
    val selectedCategoryFilter: EquipmentCategory? = null,
    val selectedReportMonth: String = currentYearMonth(),
    val currentMonthSummary: MonthlyReportSummary = BudgetAnalytics.buildMonthlyReport(
        currentYearMonth(), emptyList(), HouseholdConfig()
    ),
    val selectedMonthSummary: MonthlyReportSummary = BudgetAnalytics.buildMonthlyReport(
        currentYearMonth(), emptyList(), HouseholdConfig()
    ),
    val snackbarMessage: String? = null
) {
    val overdueCount: Int get() = upcomingTasks.count { it.urgency == TaskUrgency.OVERDUE }
    val dueSoonCount: Int get() = upcomingTasks.count { it.urgency == TaskUrgency.DUE_SOON }
    val safeCount: Int get() = upcomingTasks.count { it.urgency == TaskUrgency.UPCOMING }

    val filteredUpcomingTasks: List<UpcomingTaskItem>
        get() = when (homeFilter) {
            HomeUrgencyFilter.ALL -> upcomingTasks
            HomeUrgencyFilter.OVERDUE -> upcomingTasks.filter { it.urgency == TaskUrgency.OVERDUE }
            HomeUrgencyFilter.DUE_SOON -> upcomingTasks.filter { it.urgency == TaskUrgency.DUE_SOON }
            HomeUrgencyFilter.UPCOMING -> upcomingTasks.filter { it.urgency == TaskUrgency.UPCOMING }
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
}

private data class FilterState(
    val homeFilter: HomeUrgencyFilter = HomeUrgencyFilter.ALL,
    val equipmentSearch: String = "",
    val selectedCategoryFilter: EquipmentCategory? = null,
    val selectedReportMonth: String = currentYearMonth(),
    val snackbarMessage: String? = null
)

class RawatKuViewModel(
    private val repository: RawatKuRepository,
    private val appContext: Context
) : ViewModel() {

    private val filterState = MutableStateFlow(FilterState())

    val uiState: StateFlow<RawatKuUiState> = combine(
        repository.settingsFlow,
        repository.equipmentFlow,
        repository.tasksFlow,
        repository.serviceLogsFlow,
        filterState
    ) { settings, equipment, tasks, logs, filters ->
        val upcoming = BudgetAnalytics.buildUpcomingTasks(equipment, tasks)
        val curYm = currentYearMonth()
        val curSummary = BudgetAnalytics.buildMonthlyReport(curYm, logs, settings)
        val selSummary = if (filters.selectedReportMonth == curYm) {
            curSummary
        } else {
            BudgetAnalytics.buildMonthlyReport(filters.selectedReportMonth, logs, settings)
        }
        RawatKuUiState(
            isLoading = false,
            settings = settings,
            equipmentList = equipment,
            tasksList = tasks,
            serviceLogs = logs,
            upcomingTasks = upcoming,
            homeFilter = filters.homeFilter,
            equipmentSearch = filters.equipmentSearch,
            selectedCategoryFilter = filters.selectedCategoryFilter,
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

    fun setEquipmentSearch(query: String) {
        filterState.value = filterState.value.copy(equipmentSearch = query)
    }

    fun setCategoryFilter(category: EquipmentCategory?) {
        filterState.value = filterState.value.copy(selectedCategoryFilter = category)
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
            showMessage("Alat \"${name.trim()}\" berhasil ditambahkan")
        }
    }

    fun updateEquipment(equipment: EquipmentEntity) {
        viewModelScope.launch {
            repository.updateEquipment(equipment)
            showMessage("Data ${equipment.name} diperbarui")
        }
    }

    fun deleteEquipment(equipment: EquipmentEntity) {
        viewModelScope.launch {
            repository.deleteEquipment(equipment)
            showMessage("${equipment.name} dihapus")
        }
    }

    fun saveTask(task: MaintenanceTaskEntity) {
        viewModelScope.launch {
            repository.addOrUpdateTask(task)
            ReminderScheduler.scheduleDailyReminderCheck(appContext, uiState.value.settings.remindersEnabled)
            showMessage("Jadwal \"${task.title}\" disimpan")
        }
    }

    fun deleteTask(task: MaintenanceTaskEntity) {
        viewModelScope.launch {
            repository.deleteTask(task)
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
            showMessage("Riwayat servis ${equipment.name} tersimpan")
        }
    }

    fun deleteServiceLog(log: ServiceLogEntity) {
        viewModelScope.launch {
            repository.deleteServiceLog(log)
            showMessage("Catatan servis dihapus")
        }
    }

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
        val nextTask = uiState.value.upcomingTasks.firstOrNull()
        val sent = ReminderNotificationHelper.showTestNotification(appContext, nextTask)
        showMessage(
            if (sent) "Notifikasi pengingat tes dikirim"
            else "Aktifkan izin notifikasi terlebih dahulu"
        )
    }

    fun exportBackupJson(onReady: (String) -> Unit) {
        viewModelScope.launch {
            val json = repository.exportHouseholdBackupJson()
            onReady(json)
        }
    }

    fun importBackupJson(jsonText: String) {
        viewModelScope.launch {
            val result = repository.importHouseholdBackupJson(jsonText)
            result.onSuccess { count ->
                ReminderScheduler.scheduleDailyReminderCheck(appContext, uiState.value.settings.remindersEnabled)
                showMessage("Berhasil memuat $count peralatan dari cadangan keluarga")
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
