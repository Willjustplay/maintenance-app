package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.EventNote
import androidx.compose.material.icons.automirrored.outlined.EventNote
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.calendar.CalendarSyncManager
import com.example.data.model.BillDebtEntity
import com.example.data.model.EquipmentCategory
import com.example.data.model.EquipmentEntity
import com.example.data.model.MaintenanceTaskEntity
import com.example.domain.BillDebtSummary
import com.example.domain.UpcomingTaskItem
import com.example.domain.daysUntilDue
import com.example.domain.urgencyForDays
import com.example.ui.EquipmentSubTab
import com.example.ui.RawatKuViewModel
import com.example.ui.components.ReceiptFullscreenDialog
import com.example.ui.screens.BillDebtDetailScreen
import com.example.ui.screens.EquipmentDetailScreen
import com.example.ui.screens.EquipmentScreen
import com.example.ui.screens.FamilyScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.sheets.AddEditBillDebtDialog
import com.example.ui.sheets.AddEditEquipmentDialog
import com.example.ui.sheets.AddEditTaskDialog
import com.example.ui.sheets.BudgetSettingsDialog
import com.example.ui.sheets.LogBillPaymentDialog
import com.example.ui.sheets.LogServiceDialog
import com.example.ui.sheets.QuickAddChoiceDialog
import com.example.ui.theme.RawatKuTheme

private enum class RawatKuTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME(R.string.nav_home, Icons.AutoMirrored.Filled.EventNote, Icons.AutoMirrored.Outlined.EventNote, "nav_tab_home"),
    EQUIPMENT(R.string.nav_equipment, Icons.Filled.Build, Icons.Outlined.Build, "nav_tab_equipment"),
    REPORTS(R.string.nav_reports, Icons.Filled.Assessment, Icons.Outlined.Assessment, "nav_tab_reports"),
    FAMILY(R.string.nav_family, Icons.Filled.Groups, Icons.Outlined.Groups, "nav_tab_family")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RawatKuTheme {
                RawatKuRootApp()
            }
        }
    }
}

@Composable
fun RawatKuRootApp() {
    val context = LocalContext.current
    val viewModel: RawatKuViewModel = viewModel(factory = RawatKuViewModel.factory(context))
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var selectedTab by rememberSaveable { mutableStateOf(RawatKuTab.HOME) }
    var selectedEquipmentId by rememberSaveable { mutableStateOf<Long?>(null) }
    var selectedBillDebtId by rememberSaveable { mutableStateOf<Long?>(null) }

    var showQuickAddChoice by remember { mutableStateOf(false) }
    var showAddEquipmentDialog by remember { mutableStateOf(false) }
    var editingEquipment by remember { mutableStateOf<EquipmentEntity?>(null) }
    var taskDialogEquipment by remember { mutableStateOf<EquipmentEntity?>(null) }
    var editingTask by remember { mutableStateOf<MaintenanceTaskEntity?>(null) }
    var logDialogTarget by remember { mutableStateOf<Pair<EquipmentEntity, MaintenanceTaskEntity?>?>(null) }

    var showAddBillDialog by remember { mutableStateOf(false) }
    var preselectedEquipmentForBill by remember { mutableStateOf<Long?>(null) }
    var editingBill by remember { mutableStateOf<BillDebtEntity?>(null) }
    var logBillPaymentTarget by remember { mutableStateOf<BillDebtSummary?>(null) }

    var showBudgetDialog by remember { mutableStateOf(false) }
    var fullscreenReceiptPath by remember { mutableStateOf<String?>(null) }

    fun launchCalendarIntent(intent: Intent) {
        runCatching {
            context.startActivity(intent)
        }.onFailure {
            viewModel.showMessage("Tidak ditemukan aplikasi Kalender di perangkat ini")
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    val detailBillSummary = selectedBillDebtId?.let { id ->
        uiState.billSummaries.firstOrNull { it.bill.id == id }
    }
    val detailEquipment = selectedEquipmentId?.let { id ->
        uiState.equipmentList.firstOrNull { it.id == id }
    }

    if (detailBillSummary != null) {
        BillDebtDetailScreen(
            summary = detailBillSummary,
            onBack = { selectedBillDebtId = null },
            onEdit = { editingBill = detailBillSummary.bill },
            onDelete = {
                viewModel.deleteBillDebt(detailBillSummary.bill)
                selectedBillDebtId = null
            },
            onLogPayment = { logBillPaymentTarget = detailBillSummary },
            onTogglePaidOff = { paidOff ->
                viewModel.toggleBillPaidOff(detailBillSummary.bill, paidOff)
            },
            onDeletePayment = { viewModel.deleteBillPayment(it) },
            onViewReceipt = { path -> fullscreenReceiptPath = path },
            onOpenLinkedEquipment = { eqId ->
                selectedBillDebtId = null
                selectedEquipmentId = eqId
            },
            onAddToCalendar = {
                launchCalendarIntent(CalendarSyncManager.buildAddBillToCalendarIntent(detailBillSummary))
            }
        )
    } else if (detailEquipment != null) {
        val detailTasks = uiState.tasksList.filter { it.equipmentId == detailEquipment.id }
        val detailLogs = uiState.serviceLogs.filter { it.equipmentId == detailEquipment.id }
        val linkedBills = uiState.billSummaries.filter { it.bill.linkedEquipmentId == detailEquipment.id }
        EquipmentDetailScreen(
            equipment = detailEquipment,
            tasks = detailTasks,
            logs = detailLogs,
            linkedBills = linkedBills,
            onBack = { selectedEquipmentId = null },
            onEditEquipment = { editingEquipment = detailEquipment },
            onDeleteEquipment = {
                viewModel.deleteEquipment(detailEquipment)
                selectedEquipmentId = null
            },
            onAddTask = {
                editingTask = null
                taskDialogEquipment = detailEquipment
            },
            onEditTask = { task ->
                editingTask = task
                taskDialogEquipment = detailEquipment
            },
            onDeleteTask = { viewModel.deleteTask(it) },
            onLogTaskService = { task ->
                logDialogTarget = detailEquipment to task
            },
            onAddTaskToCalendar = { task ->
                val days = daysUntilDue(task.nextDueDateMillis)
                val item = UpcomingTaskItem(
                    task = task,
                    equipment = detailEquipment,
                    category = EquipmentCategory.fromId(detailEquipment.category),
                    daysRemaining = days,
                    urgency = urgencyForDays(days),
                    kmRemaining = if (task.nextDueKm != null && detailEquipment.currentOdometerKm != null) {
                        task.nextDueKm - detailEquipment.currentOdometerKm
                    } else null
                )
                launchCalendarIntent(CalendarSyncManager.buildAddTaskToCalendarIntent(item))
            },
            onAddLinkedBill = {
                editingBill = null
                preselectedEquipmentForBill = detailEquipment.id
                showAddBillDialog = true
            },
            onOpenLinkedBill = { billId ->
                selectedEquipmentId = null
                selectedBillDebtId = billId
            },
            onDeleteLog = { viewModel.deleteServiceLog(it) },
            onViewReceipt = { path -> fullscreenReceiptPath = path }
        )
    } else {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useNavRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 2.dp
                        ) {
                            RawatKuTab.entries.forEach { tab ->
                                val isSelected = selectedTab == tab
                                NavigationBarItem(
                                    selected = isSelected,
                                    onClick = { selectedTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(tab.labelRes)) },
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                },
                floatingActionButton = {
                    if (selectedTab == RawatKuTab.HOME || selectedTab == RawatKuTab.EQUIPMENT) {
                        val isBillsSubTab = selectedTab == RawatKuTab.EQUIPMENT &&
                            uiState.equipmentSubTab == EquipmentSubTab.BILLS_DEBTS
                        val fabLabel = when {
                            selectedTab == RawatKuTab.HOME -> "Tambah"
                            isBillsSubTab -> "Hutang / Tagihan"
                            else -> "Tambah Alat"
                        }
                        ExtendedFloatingActionButton(
                            onClick = {
                                when {
                                    selectedTab == RawatKuTab.HOME -> showQuickAddChoice = true
                                    isBillsSubTab -> {
                                        editingBill = null
                                        preselectedEquipmentForBill = null
                                        showAddBillDialog = true
                                    }
                                    else -> {
                                        editingEquipment = null
                                        showAddEquipmentDialog = true
                                    }
                                }
                            },
                            shape = RoundedCornerShape(18.dp),
                            containerColor = if (isBillsSubTab) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                            contentColor = if (isBillsSubTab) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onPrimary,
                            icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                            text = { Text(fabLabel) },
                            modifier = Modifier.testTag("fab_add_equipment")
                        )
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            RawatKuTab.entries.forEach { tab ->
                                val isSelected = selectedTab == tab
                                NavigationRailItem(
                                    selected = isSelected,
                                    onClick = { selectedTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(tab.labelRes)) },
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        val contentModifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 720.dp)

                        when (selectedTab) {
                            RawatKuTab.HOME -> HomeScreen(
                                uiState = uiState,
                                onSelectFilter = viewModel::setHomeFilter,
                                onSelectTypeFilter = viewModel::setHomeTypeFilter,
                                onSelectViewMode = viewModel::setHomeViewMode,
                                onShiftCalendarMonth = viewModel::shiftCalendarMonth,
                                onSelectCalendarDay = viewModel::selectCalendarDay,
                                onSwitchMember = viewModel::selectActiveMember,
                                onOpenReports = { selectedTab = RawatKuTab.REPORTS },
                                onOpenBillsTab = {
                                    viewModel.setEquipmentSubTab(EquipmentSubTab.BILLS_DEBTS)
                                    selectedTab = RawatKuTab.EQUIPMENT
                                },
                                onOpenCalendarSettings = { selectedTab = RawatKuTab.FAMILY },
                                onAddEquipment = {
                                    editingEquipment = null
                                    showAddEquipmentDialog = true
                                },
                                onAddBillDebt = {
                                    editingBill = null
                                    preselectedEquipmentForBill = null
                                    showAddBillDialog = true
                                },
                                onOpenEquipmentDetail = { selectedEquipmentId = it },
                                onOpenBillDetail = { selectedBillDebtId = it },
                                onQuickLogTask = { item ->
                                    logDialogTarget = item.equipment to item.task
                                },
                                onQuickPayBill = { billSummary ->
                                    logBillPaymentTarget = billSummary
                                },
                                onAddTaskToCalendar = { item ->
                                    launchCalendarIntent(CalendarSyncManager.buildAddTaskToCalendarIntent(item))
                                },
                                onAddBillToCalendar = { billSummary ->
                                    launchCalendarIntent(CalendarSyncManager.buildAddBillToCalendarIntent(billSummary))
                                },
                                modifier = contentModifier
                            )

                            RawatKuTab.EQUIPMENT -> EquipmentScreen(
                                uiState = uiState,
                                onSelectSubTab = viewModel::setEquipmentSubTab,
                                onSearchChange = viewModel::setEquipmentSearch,
                                onCategoryFilterChange = viewModel::setCategoryFilter,
                                onOpenEquipmentDetail = { selectedEquipmentId = it },
                                onAddEquipment = {
                                    editingEquipment = null
                                    showAddEquipmentDialog = true
                                },
                                onBillSearchChange = viewModel::setBillSearch,
                                onBillFilterChange = viewModel::setBillFilter,
                                onOpenBillDetail = { selectedBillDebtId = it },
                                onQuickPayBill = { billSummary ->
                                    logBillPaymentTarget = billSummary
                                },
                                onAddBillToCalendar = { billSummary ->
                                    launchCalendarIntent(CalendarSyncManager.buildAddBillToCalendarIntent(billSummary))
                                },
                                onAddBillDebt = {
                                    editingBill = null
                                    preselectedEquipmentForBill = null
                                    showAddBillDialog = true
                                },
                                modifier = contentModifier
                            )

                            RawatKuTab.REPORTS -> ReportsScreen(
                                uiState = uiState,
                                onShiftMonth = viewModel::shiftReportMonth,
                                onSelectMonth = viewModel::selectReportMonth,
                                onOpenBudgetDialog = { showBudgetDialog = true },
                                onViewReceipt = { path -> fullscreenReceiptPath = path },
                                modifier = contentModifier
                            )

                            RawatKuTab.FAMILY -> FamilyScreen(
                                uiState = uiState,
                                onUpdateHousehold = viewModel::updateHouseholdProfile,
                                onUpdateReminders = viewModel::updateReminderSettings,
                                onTriggerTestNotification = viewModel::triggerTestNotification,
                                onUpdateCalendarSettings = viewModel::updateCalendarSettings,
                                onSyncCalendarNow = viewModel::syncAllToDeviceCalendar,
                                onExportCalendarIcs = viewModel::exportCalendarIcs,
                                onExportBackup = viewModel::exportBackupJson,
                                onImportBackup = viewModel::importBackupJson,
                                onShowMessage = viewModel::showMessage,
                                modifier = contentModifier
                            )
                        }
                    }
                }
            }
        }
    }

    // Modal Dialogs
    if (showQuickAddChoice) {
        QuickAddChoiceDialog(
            onDismiss = { showQuickAddChoice = false },
            onAddEquipment = {
                editingEquipment = null
                showAddEquipmentDialog = true
            },
            onAddBillDebt = {
                editingBill = null
                preselectedEquipmentForBill = null
                showAddBillDialog = true
            }
        )
    }

    if (showAddEquipmentDialog || editingEquipment != null) {
        AddEditEquipmentDialog(
            existing = editingEquipment,
            onDismiss = {
                showAddEquipmentDialog = false
                editingEquipment = null
            },
            onSaveNew = { name, cat, brand, odo, notes, taskTitle, intDays, intKm, nextDue, estCost, remDays ->
                viewModel.addEquipment(
                    name = name,
                    category = cat,
                    brandOrLocation = brand,
                    currentOdometerKm = odo,
                    notes = notes,
                    initialTaskTitle = taskTitle,
                    initialIntervalDays = intDays,
                    initialIntervalKm = intKm,
                    initialNextDueMillis = nextDue,
                    initialEstimatedCost = estCost,
                    initialReminderDays = remDays
                )
                showAddEquipmentDialog = false
            },
            onUpdateExisting = { updated ->
                viewModel.updateEquipment(updated)
                editingEquipment = null
            }
        )
    }

    if (showAddBillDialog || editingBill != null) {
        AddEditBillDebtDialog(
            existing = editingBill,
            equipmentList = uiState.equipmentList,
            preselectedEquipmentId = preselectedEquipmentForBill,
            onDismiss = {
                showAddBillDialog = false
                editingBill = null
                preselectedEquipmentForBill = null
            },
            onSave = { billDebt ->
                viewModel.saveBillDebt(billDebt)
                showAddBillDialog = false
                editingBill = null
                preselectedEquipmentForBill = null
            }
        )
    }

    val targetBillForPay = logBillPaymentTarget
    if (targetBillForPay != null) {
        LogBillPaymentDialog(
            summary = targetBillForPay,
            settings = uiState.settings,
            onDismiss = { logBillPaymentTarget = null },
            onSave = { paymentDate, amount, method, notes, receiptUri, performedBy ->
                viewModel.recordBillPayment(
                    bill = targetBillForPay.bill,
                    paymentDateMillis = paymentDate,
                    amount = amount,
                    paymentMethod = method,
                    notes = notes,
                    receiptUri = receiptUri,
                    performedByName = performedBy
                )
                logBillPaymentTarget = null
            }
        )
    }

    val targetEqForTask = taskDialogEquipment
    if (targetEqForTask != null) {
        AddEditTaskDialog(
            equipment = targetEqForTask,
            existingTask = editingTask,
            onDismiss = {
                taskDialogEquipment = null
                editingTask = null
            },
            onSave = { task ->
                viewModel.saveTask(task)
                taskDialogEquipment = null
                editingTask = null
            }
        )
    }

    val targetForLog = logDialogTarget
    if (targetForLog != null) {
        LogServiceDialog(
            equipment = targetForLog.first,
            task = targetForLog.second,
            settings = uiState.settings,
            onDismiss = { logDialogTarget = null },
            onSave = { taskTitle, serviceDate, cost, odometer, notes, receiptUri, performedBy ->
                viewModel.recordService(
                    equipment = targetForLog.first,
                    task = targetForLog.second,
                    taskTitle = taskTitle,
                    serviceDateMillis = serviceDate,
                    cost = cost,
                    odometerKm = odometer,
                    notes = notes,
                    receiptUri = receiptUri,
                    performedByName = performedBy
                )
                logDialogTarget = null
            }
        )
    }

    if (showBudgetDialog) {
        BudgetSettingsDialog(
            settings = uiState.settings,
            onDismiss = { showBudgetDialog = false },
            onSave = { total, categoryMap ->
                viewModel.updateBudgets(total, categoryMap)
                showBudgetDialog = false
            }
        )
    }

    val receiptPath = fullscreenReceiptPath
    if (receiptPath != null) {
        ReceiptFullscreenDialog(
            imagePath = receiptPath,
            onDismiss = { fullscreenReceiptPath = null }
        )
    }
}
