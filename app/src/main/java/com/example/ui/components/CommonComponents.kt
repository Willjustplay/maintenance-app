package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.HomeRepairService
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.BillDebtType
import com.example.data.model.EquipmentCategory
import com.example.domain.AgendaItem
import com.example.domain.BudgetAlertLevel
import com.example.domain.TaskUrgency
import com.example.domain.formatDueBadge
import com.example.domain.formatYearMonthDisplay
import com.example.domain.startOfDayMillis
import com.example.ui.theme.LocalRawatKuStatusColors
import java.io.File
import java.util.Calendar

fun categoryIcon(category: EquipmentCategory): ImageVector = when (category) {
    EquipmentCategory.AC_ELECTRONICS -> Icons.Filled.AcUnit
    EquipmentCategory.VEHICLE -> Icons.Filled.TwoWheeler
    EquipmentCategory.KITCHEN -> Icons.Filled.Kitchen
    EquipmentCategory.HOME_UTILITY -> Icons.Filled.HomeRepairService
    EquipmentCategory.OTHER -> Icons.Filled.Build
}

fun billTypeIcon(type: BillDebtType): ImageVector = when (type) {
    BillDebtType.INSTALLMENT -> Icons.Filled.CreditCard
    BillDebtType.DEBT -> Icons.Filled.AccountBalanceWallet
    BillDebtType.RECURRING_BILL -> Icons.AutoMirrored.Filled.ReceiptLong
}

@Composable
fun CategoryIconBadge(
    category: EquipmentCategory,
    modifier: Modifier = Modifier
) {
    val bg = when (category) {
        EquipmentCategory.AC_ELECTRONICS -> MaterialTheme.colorScheme.primaryContainer
        EquipmentCategory.VEHICLE -> MaterialTheme.colorScheme.secondaryContainer
        EquipmentCategory.KITCHEN -> MaterialTheme.colorScheme.tertiaryContainer
        EquipmentCategory.HOME_UTILITY -> MaterialTheme.colorScheme.surfaceVariant
        EquipmentCategory.OTHER -> MaterialTheme.colorScheme.surfaceVariant
    }
    val fg = when (category) {
        EquipmentCategory.AC_ELECTRONICS -> MaterialTheme.colorScheme.onPrimaryContainer
        EquipmentCategory.VEHICLE -> MaterialTheme.colorScheme.onSecondaryContainer
        EquipmentCategory.KITCHEN -> MaterialTheme.colorScheme.onTertiaryContainer
        EquipmentCategory.HOME_UTILITY -> MaterialTheme.colorScheme.onSurfaceVariant
        EquipmentCategory.OTHER -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Box(
        modifier = modifier
            .size(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = categoryIcon(category),
            contentDescription = category.labelId,
            tint = fg,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
fun BillTypeIconBadge(
    type: BillDebtType,
    isPaidOff: Boolean = false,
    modifier: Modifier = Modifier
) {
    val statusColors = LocalRawatKuStatusColors.current
    val (bg, fg) = if (isPaidOff) {
        statusColors.safeBg to statusColors.safeFg
    } else {
        when (type) {
            BillDebtType.INSTALLMENT -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
            BillDebtType.DEBT -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
            BillDebtType.RECURRING_BILL -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        }
    }
    Box(
        modifier = modifier
            .size(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (isPaidOff) Icons.Filled.CheckCircle else billTypeIcon(type),
            contentDescription = type.labelId,
            tint = fg,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
fun UrgencyPill(
    urgency: TaskUrgency,
    daysRemaining: Int,
    modifier: Modifier = Modifier
) {
    val statusColors = LocalRawatKuStatusColors.current
    val (bg, fg) = when (urgency) {
        TaskUrgency.OVERDUE -> statusColors.urgentBg to statusColors.urgentFg
        TaskUrgency.DUE_SOON -> statusColors.warningBg to statusColors.warningFg
        TaskUrgency.UPCOMING -> statusColors.safeBg to statusColors.safeFg
    }
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(999.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (urgency != TaskUrgency.UPCOMING) {
                Icon(
                    imageVector = if (urgency == TaskUrgency.OVERDUE) Icons.Outlined.WarningAmber else Icons.Outlined.NotificationsActive,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = formatDueBadge(daysRemaining),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = fg
            )
        }
    }
}

@Composable
fun StatusPill(
    label: String,
    isPositive: Boolean = true,
    modifier: Modifier = Modifier
) {
    val statusColors = LocalRawatKuStatusColors.current
    val (bg, fg) = if (isPositive) {
        statusColors.safeBg to statusColors.safeFg
    } else {
        statusColors.warningBg to statusColors.warningFg
    }
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(999.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
fun BudgetProgressBar(
    ratio: Float,
    alertLevel: BudgetAlertLevel,
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = ratio.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 350f),
        label = "budget_progress"
    )
    val barColor = when (alertLevel) {
        BudgetAlertLevel.SAFE -> MaterialTheme.colorScheme.primary
        BudgetAlertLevel.WARNING_80 -> MaterialTheme.colorScheme.tertiary
        BudgetAlertLevel.EXCEEDED_100 -> MaterialTheme.colorScheme.error
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(10.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(animatedProgress)
                .height(10.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(barColor)
        )
    }
}

@Composable
fun BillProgressBar(
    ratio: Float,
    isPaidOff: Boolean,
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = if (isPaidOff) 1f else ratio.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 350f),
        label = "bill_progress"
    )
    val barColor = if (isPaidOff) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.secondary
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(10.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(animatedProgress)
                .height(10.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(barColor)
        )
    }
}

@Composable
fun InteractiveMonthCalendarCard(
    yearMonth: String,
    selectedDayMillis: Long?,
    agendaItems: List<AgendaItem>,
    onShiftMonth: (Int) -> Unit,
    onSelectDay: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val parts = yearMonth.split("-")
    val year = parts.getOrNull(0)?.toIntOrNull() ?: Calendar.getInstance().get(Calendar.YEAR)
    val monthZero = ((parts.getOrNull(1)?.toIntOrNull() ?: 1) - 1).coerceIn(0, 11)

    val monthCal = Calendar.getInstance().apply {
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, monthZero)
        set(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val daysInMonth = monthCal.getActualMaximum(Calendar.DAY_OF_MONTH)
    // Convert Sunday=1..Saturday=7 to Monday=0..Sunday=6
    val firstDayOffset = (monthCal.get(Calendar.DAY_OF_WEEK) + 5) % 7
    val todayMillis = startOfDayMillis(System.currentTimeMillis())

    val agendaByDay = agendaItems.groupBy { startOfDayMillis(it.dueDateMillis) }
    val cells: List<Long?> = buildList {
        repeat(firstDayOffset) { add(null) }
        for (day in 1..daysInMonth) {
            val c = (monthCal.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, day) }
            add(c.timeInMillis)
        }
        while (size % 7 != 0) add(null)
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { onShiftMonth(-1) }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Bulan sebelumnya")
                }
                Text(
                    text = formatYearMonthDisplay(yearMonth),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                IconButton(onClick = { onShiftMonth(1) }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Bulan berikutnya")
                }
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min").forEach { dayName ->
                    Text(
                        text = dayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            cells.chunked(7).forEach { week ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    week.forEach { dayMillis ->
                        if (dayMillis == null) {
                            Spacer(modifier = Modifier.weight(1f).height(44.dp))
                        } else {
                            val dayNum = Calendar.getInstance().apply { timeInMillis = dayMillis }.get(Calendar.DAY_OF_MONTH)
                            val itemsOnDay = agendaByDay[dayMillis].orEmpty()
                            val hasMaint = itemsOnDay.any { it is AgendaItem.Maintenance }
                            val hasBill = itemsOnDay.any { it is AgendaItem.BillDebt }
                            val isSelected = selectedDayMillis == dayMillis
                            val isToday = dayMillis == todayMillis

                            val cellBg = when {
                                isSelected -> MaterialTheme.colorScheme.primary
                                isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                else -> MaterialTheme.colorScheme.surface
                            }
                            val textColor = when {
                                isSelected -> MaterialTheme.colorScheme.onPrimary
                                isToday -> MaterialTheme.colorScheme.onPrimaryContainer
                                else -> MaterialTheme.colorScheme.onSurface
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(cellBg)
                                    .then(
                                        if (isToday && !isSelected) {
                                            Modifier.border(
                                                width = 1.dp,
                                                color = MaterialTheme.colorScheme.primary,
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                        } else Modifier
                                    )
                                    .clickable { onSelectDay(dayMillis) },
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = dayNum.toString(),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSelected || isToday || itemsOnDay.isNotEmpty()) FontWeight.Bold else FontWeight.Normal,
                                        color = textColor
                                    )
                                    if (hasMaint || hasBill) {
                                        Spacer(Modifier.height(2.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                            if (hasMaint) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(5.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            if (isSelected) MaterialTheme.colorScheme.onPrimary
                                                            else MaterialTheme.colorScheme.primary
                                                        )
                                                )
                                            }
                                            if (hasBill) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(5.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            if (isSelected) MaterialTheme.colorScheme.tertiaryContainer
                                                            else MaterialTheme.colorScheme.secondary
                                                        )
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                    )
                    Text(
                        text = "Jadwal Servis",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondary)
                    )
                    Text(
                        text = "Hutang & Tagihan",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyScheduleArtworkCard(
    title: String,
    subtitle: String,
    actionLabel: String,
    actionTestTag: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_empty_schedule_1796190080857),
                contentDescription = "Ilustrasi peralatan rumah tangga dan motor RawatKu",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(RoundedCornerShape(18.dp)),
                contentScale = ContentScale.Crop
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag(actionTestTag)
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = actionLabel)
            }
        }
    }
}

@Composable
fun ReceiptFullscreenDialog(
    imagePath: String,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.88f))
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center
        ) {
            AsyncImage(
                model = File(imagePath),
                contentDescription = "Foto nota ukuran penuh",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .clip(RoundedCornerShape(18.dp))
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(20.dp)
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .testTag("close_receipt_preview_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Tutup foto nota",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
