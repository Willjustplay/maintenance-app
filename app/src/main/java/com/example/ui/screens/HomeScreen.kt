package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.AgendaItem
import com.example.domain.BillDebtSummary
import com.example.domain.BudgetAlertLevel
import com.example.domain.UpcomingTaskItem
import com.example.domain.formatDateFull
import com.example.domain.formatDateShort
import com.example.domain.formatKm
import com.example.domain.formatRupiah
import com.example.domain.formatRupiahCompact
import com.example.domain.startOfDayMillis
import com.example.domain.yearMonthFromMillis
import com.example.ui.HomeAgendaTypeFilter
import com.example.ui.HomeUrgencyFilter
import com.example.ui.HomeViewMode
import com.example.ui.RawatKuUiState
import com.example.ui.components.BillProgressBar
import com.example.ui.components.BillTypeIconBadge
import com.example.ui.components.BudgetProgressBar
import com.example.ui.components.CategoryIconBadge
import com.example.ui.components.EmptyScheduleArtworkCard
import com.example.ui.components.InteractiveMonthCalendarCard
import com.example.ui.components.UrgencyPill
import com.example.ui.theme.LocalRawatKuStatusColors
import kotlin.math.abs

@Composable
fun HomeScreen(
    uiState: RawatKuUiState,
    onSelectFilter: (HomeUrgencyFilter) -> Unit,
    onSelectTypeFilter: (HomeAgendaTypeFilter) -> Unit,
    onSelectViewMode: (HomeViewMode) -> Unit,
    onShiftCalendarMonth: (Int) -> Unit,
    onSelectCalendarDay: (Long) -> Unit,
    onSwitchMember: (String) -> Unit,
    onOpenReports: () -> Unit,
    onOpenBillsTab: () -> Unit,
    onOpenCalendarSettings: () -> Unit,
    onAddEquipment: () -> Unit,
    onAddBillDebt: () -> Unit,
    onOpenEquipmentDetail: (Long) -> Unit,
    onOpenBillDetail: (Long) -> Unit,
    onQuickLogTask: (UpcomingTaskItem) -> Unit,
    onQuickPayBill: (BillDebtSummary) -> Unit,
    onAddTaskToCalendar: (UpcomingTaskItem) -> Unit,
    onAddBillToCalendar: (BillDebtSummary) -> Unit,
    modifier: Modifier = Modifier
) {
    val statusColors = LocalRawatKuStatusColors.current
    val summary = uiState.currentMonthSummary
    val billSummary = summary.billSummary
    var memberMenuExpanded by remember { mutableStateOf(false) }

    val calendarDayAgenda = remember(uiState.unifiedAgenda, uiState.calendarYearMonth, uiState.selectedCalendarDayMillis) {
        val selectedDay = uiState.selectedCalendarDayMillis
        if (selectedDay != null) {
            uiState.unifiedAgenda.filter { startOfDayMillis(it.dueDateMillis) == selectedDay }
        } else {
            uiState.unifiedAgenda.filter { yearMonthFromMillis(it.dueDateMillis) == uiState.calendarYearMonth }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Editorial Warm Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = uiState.settings.householdName,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Beranda RawatKu",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                Box {
                    Surface(
                        onClick = { memberMenuExpanded = true },
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .height(44.dp)
                            .testTag("active_member_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = "Ganti anggota keluarga aktif",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = uiState.settings.activeMemberName,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    DropdownMenu(
                        expanded = memberMenuExpanded,
                        onDismissRequest = { memberMenuExpanded = false }
                    ) {
                        uiState.settings.members.forEach { member ->
                            DropdownMenuItem(
                                text = { Text(member) },
                                onClick = {
                                    memberMenuExpanded = false
                                    onSwitchMember(member)
                                }
                            )
                        }
                    }
                }
            }
        }

        // Quick Action Row — 1-tap access for simplest daily use
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickActionTile(
                    icon = Icons.Filled.Add,
                    label = "Alat",
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    onClick = onAddEquipment,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_quick_add_equipment")
                )
                QuickActionTile(
                    icon = Icons.Filled.CreditCard,
                    label = "Hutang/Tagihan",
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    onClick = onAddBillDebt,
                    modifier = Modifier
                        .weight(1.25f)
                        .testTag("home_quick_add_bill")
                )
                QuickActionTile(
                    icon = Icons.Filled.EventAvailable,
                    label = if (uiState.settings.calendarAutoSync) "Kalender ✓" else "Kalender HP",
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    onClick = onOpenCalendarSettings,
                    modifier = Modifier
                        .weight(1.1f)
                        .testTag("home_quick_calendar_sync")
                )
            }
        }

        // Separated Dual Monthly Financial Snapshot Card
        item {
            val gradientBrush = Brush.linearGradient(
                colors = listOf(
                    MaterialTheme.colorScheme.primary,
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.86f)
                )
            )
            Card(
                onClick = onOpenReports,
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_budget_summary_card")
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(gradientBrush)
                            .padding(horizontal = 18.dp, vertical = 14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Perawatan ${summary.monthDisplayName}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = formatRupiah(summary.totalSpent),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Laporan",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = "Buka laporan bulanan",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BudgetProgressBar(
                            ratio = summary.ratio,
                            alertLevel = summary.totalAlertLevel
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Anggaran Servis: ${formatRupiah(summary.totalBudget)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (summary.remaining >= 0) {
                                    "Sisa ${formatRupiah(summary.remaining)}"
                                } else {
                                    "Lebih ${formatRupiah(abs(summary.remaining))}"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = when (summary.totalAlertLevel) {
                                    BudgetAlertLevel.EXCEEDED_100 -> MaterialTheme.colorScheme.error
                                    BudgetAlertLevel.WARNING_80 -> MaterialTheme.colorScheme.tertiary
                                    BudgetAlertLevel.SAFE -> MaterialTheme.colorScheme.primary
                                }
                            )
                        }

                        // Separated Debt & Bill Strip
                        Surface(
                            onClick = onOpenBillsTab,
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Hutang & Tagihan (Terpisah)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                                    )
                                    Text(
                                        text = "Bayar bln ini: ${formatRupiah(billSummary.totalBillPaid)} (${billSummary.paymentCount}x)",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                                if (uiState.totalActiveRemainingDebt > 0L) {
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "Sisa Hutang",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                                        )
                                        Text(
                                            text = formatRupiahCompact(uiState.totalActiveRemainingDebt),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                }
                            }
                        }

                        AnimatedVisibility(visible = summary.activeAlerts.isNotEmpty()) {
                            val firstAlert = summary.activeAlerts.first()
                            val alertBg = if (firstAlert.isExceeded) statusColors.urgentBg else statusColors.warningBg
                            val alertFg = if (firstAlert.isExceeded) statusColors.urgentFg else statusColors.warningFg
                            Surface(
                                color = alertBg,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.WarningAmber,
                                        contentDescription = null,
                                        tint = alertFg,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "${firstAlert.title} · ${firstAlert.message}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = alertFg,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Urgency Quick Stat Strip (Unified across Servis + Hutang/Tagihan)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatusMetricCard(
                    count = uiState.overdueCount,
                    label = "Terlambat",
                    bg = statusColors.urgentBg,
                    fg = statusColors.urgentFg,
                    selected = uiState.homeViewMode == HomeViewMode.LIST && uiState.homeFilter == HomeUrgencyFilter.OVERDUE,
                    onClick = {
                        onSelectViewMode(HomeViewMode.LIST)
                        onSelectFilter(
                            if (uiState.homeFilter == HomeUrgencyFilter.OVERDUE) HomeUrgencyFilter.ALL
                            else HomeUrgencyFilter.OVERDUE
                        )
                    },
                    modifier = Modifier.weight(1f)
                )
                StatusMetricCard(
                    count = uiState.dueSoonCount,
                    label = "≤ 7 Hari",
                    bg = statusColors.warningBg,
                    fg = statusColors.warningFg,
                    selected = uiState.homeViewMode == HomeViewMode.LIST && uiState.homeFilter == HomeUrgencyFilter.DUE_SOON,
                    onClick = {
                        onSelectViewMode(HomeViewMode.LIST)
                        onSelectFilter(
                            if (uiState.homeFilter == HomeUrgencyFilter.DUE_SOON) HomeUrgencyFilter.ALL
                            else HomeUrgencyFilter.DUE_SOON
                        )
                    },
                    modifier = Modifier.weight(1f)
                )
                StatusMetricCard(
                    count = uiState.safeCount,
                    label = "Terjadwal",
                    bg = statusColors.safeBg,
                    fg = statusColors.safeFg,
                    selected = uiState.homeViewMode == HomeViewMode.LIST && uiState.homeFilter == HomeUrgencyFilter.UPCOMING,
                    onClick = {
                        onSelectViewMode(HomeViewMode.LIST)
                        onSelectFilter(
                            if (uiState.homeFilter == HomeUrgencyFilter.UPCOMING) HomeUrgencyFilter.ALL
                            else HomeUrgencyFilter.UPCOMING
                        )
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Agenda Header + View Switcher (Daftar | Kalender)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Agenda & Jatuh Tempo",
                    style = MaterialTheme.typography.titleMedium
                )
                SingleChoiceSegmentedButtonRow {
                    SegmentedButton(
                        selected = uiState.homeViewMode == HomeViewMode.LIST,
                        onClick = { onSelectViewMode(HomeViewMode.LIST) },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                        icon = {},
                        modifier = Modifier.testTag("home_mode_list")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ViewList, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("Daftar")
                        }
                    }
                    SegmentedButton(
                        selected = uiState.homeViewMode == HomeViewMode.CALENDAR,
                        onClick = { onSelectViewMode(HomeViewMode.CALENDAR) },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                        icon = {},
                        modifier = Modifier.testTag("home_mode_calendar")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("Kalender")
                        }
                    }
                }
            }
        }

        if (uiState.homeViewMode == HomeViewMode.CALENDAR) {
            item {
                InteractiveMonthCalendarCard(
                    yearMonth = uiState.calendarYearMonth,
                    selectedDayMillis = uiState.selectedCalendarDayMillis,
                    agendaItems = uiState.unifiedAgenda,
                    onShiftMonth = onShiftCalendarMonth,
                    onSelectDay = onSelectCalendarDay
                )
            }

            item {
                val heading = uiState.selectedCalendarDayMillis?.let {
                    "Jadwal ${formatDateFull(it)} (${calendarDayAgenda.size})"
                } ?: "Semua Jadwal Bulan Ini (${calendarDayAgenda.size})"
                Text(
                    text = heading,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (calendarDayAgenda.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (uiState.selectedCalendarDayMillis != null) {
                                "Tidak ada jadwal servis atau tagihan pada tanggal ini."
                            } else {
                                "Belum ada jadwal servis atau tagihan jatuh tempo pada bulan ini."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(calendarDayAgenda, key = { "cal_${it.key}" }) { agenda ->
                    AgendaItemCard(
                        agenda = agenda,
                        onOpenEquipmentDetail = onOpenEquipmentDetail,
                        onOpenBillDetail = onOpenBillDetail,
                        onQuickLogTask = onQuickLogTask,
                        onQuickPayBill = onQuickPayBill,
                        onAddTaskToCalendar = onAddTaskToCalendar,
                        onAddBillToCalendar = onAddBillToCalendar
                    )
                }
            }
        } else {
            // List Mode Filter Chips (Type + Urgency)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HomeAgendaTypeFilter.entries.forEach { typeFilter ->
                        FilterChip(
                            selected = uiState.homeTypeFilter == typeFilter,
                            onClick = { onSelectTypeFilter(typeFilter) },
                            label = { Text(typeFilter.label) }
                        )
                    }
                    HomeUrgencyFilter.entries.filter { it != HomeUrgencyFilter.ALL }.forEach { urgencyFilter ->
                        FilterChip(
                            selected = uiState.homeFilter == urgencyFilter,
                            onClick = {
                                onSelectFilter(
                                    if (uiState.homeFilter == urgencyFilter) HomeUrgencyFilter.ALL else urgencyFilter
                                )
                            },
                            label = { Text(urgencyFilter.label) },
                            modifier = Modifier.testTag("home_filter_${urgencyFilter.name.lowercase()}")
                        )
                    }
                }
            }

            if (uiState.unifiedAgenda.isEmpty()) {
                item {
                    EmptyScheduleArtworkCard(
                        title = "Belum Ada Jadwal atau Tagihan",
                        subtitle = "Tambahkan AC, motor, cicilan, atau tagihan rutin agar semua jatuh tempo terlihat jelas di Beranda dan tersambung ke kalender Anda.",
                        actionLabel = "Tambah Alat Pertama",
                        actionTestTag = "empty_add_equipment_button",
                        onAction = onAddEquipment
                    )
                }
            } else if (uiState.filteredAgenda.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(statusColors.safeBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = statusColors.safeFg
                                )
                            }
                            Text(
                                text = "Semua aman pada filter ini",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Tidak ada jadwal di kategori yang dipilih.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(
                    items = uiState.filteredAgenda,
                    key = { it.key }
                ) { agenda ->
                    AgendaItemCard(
                        agenda = agenda,
                        onOpenEquipmentDetail = onOpenEquipmentDetail,
                        onOpenBillDetail = onOpenBillDetail,
                        onQuickLogTask = onQuickLogTask,
                        onQuickPayBill = onQuickPayBill,
                        onAddTaskToCalendar = onAddTaskToCalendar,
                        onAddBillToCalendar = onAddBillToCalendar
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        modifier = modifier.height(48.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(17.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AgendaItemCard(
    agenda: AgendaItem,
    onOpenEquipmentDetail: (Long) -> Unit,
    onOpenBillDetail: (Long) -> Unit,
    onQuickLogTask: (UpcomingTaskItem) -> Unit,
    onQuickPayBill: (BillDebtSummary) -> Unit,
    onAddTaskToCalendar: (UpcomingTaskItem) -> Unit,
    onAddBillToCalendar: (BillDebtSummary) -> Unit
) {
    when (agenda) {
        is AgendaItem.Maintenance -> UpcomingTaskCard(
            item = agenda.item,
            onClickCard = { onOpenEquipmentDetail(agenda.item.equipment.id) },
            onQuickLog = { onQuickLogTask(agenda.item) },
            onAddToCalendar = { onAddTaskToCalendar(agenda.item) }
        )

        is AgendaItem.BillDebt -> HomeBillAgendaCard(
            summary = agenda.summary,
            onClickCard = { onOpenBillDetail(agenda.summary.bill.id) },
            onQuickPay = { onQuickPayBill(agenda.summary) },
            onAddToCalendar = { onAddBillToCalendar(agenda.summary) }
        )
    }
}

@Composable
private fun StatusMetricCard(
    count: Int,
    label: String,
    bg: androidx.compose.ui.graphics.Color,
    fg: androidx.compose.ui.graphics.Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(74.dp),
        shape = RoundedCornerShape(18.dp),
        color = bg,
        border = if (selected) BorderStroke(2.dp, fg) else null
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.headlineSmall,
                color = fg
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = fg.copy(alpha = 0.9f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun UpcomingTaskCard(
    item: UpcomingTaskItem,
    onClickCard: () -> Unit,
    onQuickLog: () -> Unit,
    onAddToCalendar: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClickCard)
            .testTag("upcoming_task_card_${item.task.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CategoryIconBadge(category = item.category)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.equipment.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            append("Servis · ")
                            append(item.task.title)
                            if (item.equipment.brandOrLocation.isNotBlank()) {
                                append(" · ")
                                append(item.equipment.brandOrLocation)
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                UrgencyPill(
                    urgency = item.urgency,
                    daysRemaining = item.daysRemaining
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CalendarToday,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = formatDateShort(item.task.nextDueDateMillis),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (item.task.nextDueKm != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Speed,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Target ${formatKm(item.task.nextDueKm)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    } else if (item.task.estimatedCost > 0L) {
                        Text(
                            text = "Est. ${formatRupiah(item.task.estimatedCost)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = onAddToCalendar,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CalendarMonth,
                            contentDescription = "Tambah ke Kalender HP",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Button(
                        onClick = onQuickLog,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier
                            .height(40.dp)
                            .testTag("quick_log_button_${item.task.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "Servis",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeBillAgendaCard(
    summary: BillDebtSummary,
    onClickCard: () -> Unit,
    onQuickPay: () -> Unit,
    onAddToCalendar: () -> Unit
) {
    val bill = summary.bill
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClickCard)
            .testTag("home_bill_card_${bill.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                BillTypeIconBadge(type = summary.type, isPaidOff = summary.isPaidOff)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = bill.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val countPart = if (bill.totalInstallments != null) {
                        "${summary.totalPaidCount}/${bill.totalInstallments}x bayar"
                    } else {
                        "${summary.totalPaidCount}x bayar"
                    }
                    Text(
                        text = "${summary.type.shortLabel} · Sudah ${formatRupiah(summary.totalPaidAmount)} ($countPart)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (summary.urgency != null && summary.daysRemaining != null) {
                    UrgencyPill(urgency = summary.urgency, daysRemaining = summary.daysRemaining)
                }
            }

            if (summary.targetTotalAmount != null) {
                BillProgressBar(ratio = summary.progressRatio, isPaidOff = summary.isPaidOff)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    bill.nextDueDateMillis?.let { due ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CalendarToday,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = formatDateShort(due),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (bill.installmentAmount > 0L) {
                        Text(
                            text = "Bayar: ${formatRupiah(bill.installmentAmount)}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = onAddToCalendar,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CalendarMonth,
                            contentDescription = "Tambah ke Kalender HP",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Button(
                        onClick = onQuickPay,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ),
                        modifier = Modifier
                            .height(40.dp)
                            .testTag("home_quick_pay_${bill.id}")
                    ) {
                        Icon(Icons.Filled.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Bayar", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
