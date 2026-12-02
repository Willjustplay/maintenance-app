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
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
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
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.BudgetAlertLevel
import com.example.domain.UpcomingTaskItem
import com.example.domain.formatDateShort
import com.example.domain.formatKm
import com.example.domain.formatRupiah
import com.example.ui.HomeUrgencyFilter
import com.example.ui.RawatKuUiState
import com.example.ui.components.BudgetProgressBar
import com.example.ui.components.CategoryIconBadge
import com.example.ui.components.EmptyScheduleArtworkCard
import com.example.ui.components.UrgencyPill
import com.example.ui.theme.LocalRawatKuStatusColors
import kotlin.math.abs

@Composable
fun HomeScreen(
    uiState: RawatKuUiState,
    onSelectFilter: (HomeUrgencyFilter) -> Unit,
    onSwitchMember: (String) -> Unit,
    onOpenReports: () -> Unit,
    onAddEquipment: () -> Unit,
    onOpenEquipmentDetail: (Long) -> Unit,
    onQuickLogTask: (UpcomingTaskItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val statusColors = LocalRawatKuStatusColors.current
    val summary = uiState.currentMonthSummary
    var memberMenuExpanded by remember { mutableStateOf(false) }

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
                        text = "Jadwal Perawatan",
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
                            .height(48.dp)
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

        // Monthly Budget Snapshot Card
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
                            .padding(horizontal = 18.dp, vertical = 16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Biaya ${summary.monthDisplayName}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                )
                                Spacer(Modifier.height(4.dp))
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
                                text = "Anggaran: ${formatRupiah(summary.totalBudget)}",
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

        // Urgency Quick Stat Strip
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
                    selected = uiState.homeFilter == HomeUrgencyFilter.OVERDUE,
                    onClick = {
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
                    selected = uiState.homeFilter == HomeUrgencyFilter.DUE_SOON,
                    onClick = {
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
                    selected = uiState.homeFilter == HomeUrgencyFilter.UPCOMING,
                    onClick = {
                        onSelectFilter(
                            if (uiState.homeFilter == HomeUrgencyFilter.UPCOMING) HomeUrgencyFilter.ALL
                            else HomeUrgencyFilter.UPCOMING
                        )
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Filter Chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HomeUrgencyFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = uiState.homeFilter == filter,
                        onClick = { onSelectFilter(filter) },
                        label = { Text(filter.label) },
                        modifier = Modifier.testTag("home_filter_${filter.name.lowercase()}")
                    )
                }
            }
        }

        // Upcoming Maintenance List or Empty State
        if (uiState.upcomingTasks.isEmpty()) {
            item {
                EmptyScheduleArtworkCard(
                    title = "Belum Ada Jadwal Perawatan",
                    subtitle = "Mulai catat AC, motor, mesin cuci, atau alat rumah lainnya agar tidak terlewat tanggal servis dan biaya bulanan tetap terkendali.",
                    actionLabel = "Tambah Alat Pertama",
                    actionTestTag = "empty_add_equipment_button",
                    onAction = onAddEquipment
                )
            }
        } else if (uiState.filteredUpcomingTasks.isEmpty()) {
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
                            text = "Tidak ada jadwal perawatan di kategori \"${uiState.homeFilter.label}\".",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(
                items = uiState.filteredUpcomingTasks,
                key = { it.task.id }
            ) { item ->
                UpcomingTaskCard(
                    item = item,
                    onClickCard = { onOpenEquipmentDetail(item.equipment.id) },
                    onQuickLog = { onQuickLogTask(item) }
                )
            }
        }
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
        modifier = modifier.height(78.dp),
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
    onQuickLog: () -> Unit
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                            append(item.task.title)
                            if (item.equipment.brandOrLocation.isNotBlank()) {
                                append(" · ")
                                append(item.equipment.brandOrLocation)
                            }
                        },
                        style = MaterialTheme.typography.bodyMedium,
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
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
                            text = "Target: ${formatDateShort(item.task.nextDueDateMillis)}",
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
                                text = "Target KM: ${formatKm(item.task.nextDueKm)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    } else if (item.task.estimatedCost > 0L) {
                        Text(
                            text = "Estimasi: ${formatRupiah(item.task.estimatedCost)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Button(
                    onClick = onQuickLog,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier
                        .height(44.dp)
                        .testTag("quick_log_button_${item.task.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Catat Servis",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}
