package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Close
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
import com.example.data.model.EquipmentCategory
import com.example.domain.BudgetAlertLevel
import com.example.domain.TaskUrgency
import com.example.domain.formatDueBadge
import com.example.ui.theme.LocalRawatKuStatusColors
import java.io.File

fun categoryIcon(category: EquipmentCategory): ImageVector = when (category) {
    EquipmentCategory.AC_ELECTRONICS -> Icons.Filled.AcUnit
    EquipmentCategory.VEHICLE -> Icons.Filled.TwoWheeler
    EquipmentCategory.KITCHEN -> Icons.Filled.Kitchen
    EquipmentCategory.HOME_UTILITY -> Icons.Filled.HomeRepairService
    EquipmentCategory.OTHER -> Icons.Filled.Build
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
                contentDescription = "Foto nota servis ukuran penuh",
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
