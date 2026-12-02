package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.BillDebtType
import com.example.data.model.EquipmentCategory
import com.example.data.model.EquipmentEntity
import com.example.domain.BillDebtSummary
import com.example.domain.UpcomingTaskItem
import com.example.domain.formatDateShort
import com.example.domain.formatKm
import com.example.domain.formatRupiah
import com.example.ui.BillListFilter
import com.example.ui.EquipmentSubTab
import com.example.ui.RawatKuUiState
import com.example.ui.components.BillProgressBar
import com.example.ui.components.BillTypeIconBadge
import com.example.ui.components.CategoryIconBadge
import com.example.ui.components.EmptyScheduleArtworkCard
import com.example.ui.components.StatusPill
import com.example.ui.components.UrgencyPill

@Composable
fun EquipmentScreen(
    uiState: RawatKuUiState,
    onSelectSubTab: (EquipmentSubTab) -> Unit,
    onSearchChange: (String) -> Unit,
    onCategoryFilterChange: (EquipmentCategory?) -> Unit,
    onOpenEquipmentDetail: (Long) -> Unit,
    onAddEquipment: () -> Unit,
    onBillSearchChange: (String) -> Unit,
    onBillFilterChange: (BillListFilter) -> Unit,
    onOpenBillDetail: (Long) -> Unit,
    onQuickPayBill: (BillDebtSummary) -> Unit,
    onAddBillToCalendar: (BillDebtSummary) -> Unit,
    onAddBillDebt: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tasksByEquipment = uiState.upcomingTasks.groupBy { it.equipment.id }
    val logsByEquipment = uiState.serviceLogs.groupBy { it.equipmentId }
    val activeBillsByEquipment = uiState.billSummaries
        .filter { !it.isPaidOff && it.bill.linkedEquipmentId != null }
        .groupBy { it.bill.linkedEquipmentId }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header
        item {
            Column {
                Text(
                    text = "${uiState.equipmentList.size} alat · ${uiState.activeBillsCount} hutang & tagihan aktif",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Alat, Hutang & Tagihan",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        // Clean Segmented Sub-Tab Switcher (Peralatan | Hutang & Tagihan)
        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                EquipmentSubTab.entries.forEachIndexed { index, tab ->
                    val label = when (tab) {
                        EquipmentSubTab.EQUIPMENT -> "Peralatan (${uiState.equipmentList.size})"
                        EquipmentSubTab.BILLS_DEBTS -> "Hutang & Tagihan (${uiState.billSummaries.size})"
                    }
                    SegmentedButton(
                        selected = uiState.equipmentSubTab == tab,
                        onClick = { onSelectSubTab(tab) },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = EquipmentSubTab.entries.size
                        ),
                        icon = {
                            SegmentedButtonDefaults.Icon(
                                active = uiState.equipmentSubTab == tab,
                                inactiveContent = {
                                    Icon(
                                        imageVector = if (tab == EquipmentSubTab.EQUIPMENT) Icons.Filled.Build else Icons.Filled.CreditCard,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                        },
                        modifier = Modifier.testTag("equipment_subtab_${tab.name.lowercase()}")
                    ) {
                        Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        if (uiState.equipmentSubTab == EquipmentSubTab.EQUIPMENT) {
            // Equipment Search
            item {
                OutlinedTextField(
                    value = uiState.equipmentSearch,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Cari AC, motor, mesin cuci, lokasi...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (uiState.equipmentSearch.isNotBlank()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Filled.Close, contentDescription = "Hapus pencarian")
                            }
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("equipment_search_input")
                )
            }

            // Equipment Category Filter
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = uiState.selectedCategoryFilter == null,
                        onClick = { onCategoryFilterChange(null) },
                        label = { Text("Semua") }
                    )
                    EquipmentCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = uiState.selectedCategoryFilter == cat,
                            onClick = {
                                onCategoryFilterChange(if (uiState.selectedCategoryFilter == cat) null else cat)
                            },
                            label = { Text(cat.labelId) }
                        )
                    }
                }
            }

            if (uiState.equipmentList.isEmpty()) {
                item {
                    EmptyScheduleArtworkCard(
                        title = "Belum Ada Peralatan",
                        subtitle = "Tambahkan AC, motor, mobil, atau peralatan dapur Anda. Satu alat dapat memiliki banyak jadwal perawatan rutin.",
                        actionLabel = "Tambah Peralatan",
                        actionTestTag = "equipment_empty_add_button",
                        onAction = onAddEquipment
                    )
                }
            } else if (uiState.filteredEquipment.isEmpty()) {
                item {
                    EmptyFilterResultCard("Coba ubah kata kunci pencarian atau pilih kategori lain.")
                }
            } else {
                items(
                    items = uiState.filteredEquipment,
                    key = { "eq_${it.id}" }
                ) { equipment ->
                    val eqTasks = tasksByEquipment[equipment.id].orEmpty()
                    val eqLogs = logsByEquipment[equipment.id].orEmpty()
                    val linkedBill = activeBillsByEquipment[equipment.id]?.firstOrNull()
                    EquipmentOverviewCard(
                        equipment = equipment,
                        nearestTask = eqTasks.firstOrNull(),
                        taskCount = eqTasks.size,
                        serviceCount = eqLogs.size,
                        totalSpend = eqLogs.sumOf { it.cost },
                        linkedBill = linkedBill,
                        onClick = { onOpenEquipmentDetail(equipment.id) }
                    )
                }
            }
        } else {
            // Bills & Debts Summary Hero Card
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "Sisa Hutang Aktif",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Text(
                                        text = formatRupiah(uiState.totalActiveRemainingDebt),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "Total Sudah Dibayar",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = formatRupiah(uiState.totalBillPaidAllTime),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                        Text(
                            text = "Total tercatat: ${uiState.totalBillPaidCountAllTime} kali pembayaran · ${uiState.activeBillsCount} daftar aktif",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Bill Search
            item {
                OutlinedTextField(
                    value = uiState.billSearch,
                    onValueChange = onBillSearchChange,
                    placeholder = { Text("Cari cicilan motor, PLN, WiFi, hutang...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (uiState.billSearch.isNotBlank()) {
                            IconButton(onClick = { onBillSearchChange("") }) {
                                Icon(Icons.Filled.Close, contentDescription = "Hapus pencarian")
                            }
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bill_search_input")
                )
            }

            // Bill Filter Chips
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BillListFilter.entries.forEach { filter ->
                        FilterChip(
                            selected = uiState.selectedBillFilter == filter,
                            onClick = { onBillFilterChange(filter) },
                            label = { Text(filter.label) },
                            modifier = Modifier.testTag("bill_filter_${filter.name.lowercase()}")
                        )
                    }
                }
            }

            if (uiState.billSummaries.isEmpty()) {
                item {
                    EmptyScheduleArtworkCard(
                        title = "Belum Ada Daftar Hutang & Tagihan",
                        subtitle = "Catat cicilan motor/elektronik, hutang pribadi, listrik, atau WiFi. Pantau sudah bayar berapa, berapa kali bayar, sisa, dan jatuh temponya.",
                        actionLabel = "Tambah Hutang / Tagihan",
                        actionTestTag = "bill_empty_add_button",
                        onAction = onAddBillDebt
                    )
                }
            } else if (uiState.filteredBills.isEmpty()) {
                item {
                    EmptyFilterResultCard("Tidak ada data di filter \"${uiState.selectedBillFilter.label}\".")
                }
            } else {
                items(
                    items = uiState.filteredBills,
                    key = { "bill_${it.bill.id}" }
                ) { summary ->
                    BillDebtCard(
                        summary = summary,
                        onClick = { onOpenBillDetail(summary.bill.id) },
                        onQuickPay = { onQuickPayBill(summary) },
                        onAddToCalendar = { onAddBillToCalendar(summary) }
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyFilterResultCard(message: String) {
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
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Tidak ditemukan", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun EquipmentOverviewCard(
    equipment: EquipmentEntity,
    nearestTask: UpcomingTaskItem?,
    taskCount: Int,
    serviceCount: Int,
    totalSpend: Long,
    linkedBill: BillDebtSummary?,
    onClick: () -> Unit
) {
    val category = EquipmentCategory.fromId(equipment.category)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("equipment_card_${equipment.id}"),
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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CategoryIconBadge(category = category)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = equipment.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            append(category.labelId)
                            if (equipment.brandOrLocation.isNotBlank()) {
                                append(" · ")
                                append(equipment.brandOrLocation)
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Buka detail ${equipment.name}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = "$taskCount jadwal · ${serviceCount}x servis",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    if (equipment.currentOdometerKm != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Speed,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = formatKm(equipment.currentOdometerKm),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                }

                if (nearestTask != null) {
                    UrgencyPill(
                        urgency = nearestTask.urgency,
                        daysRemaining = nearestTask.daysRemaining
                    )
                } else {
                    Text(
                        text = formatRupiah(totalSpend),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (nearestTask != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Terdekat: ${nearestTask.task.title}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "Servis: ${formatRupiah(totalSpend)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (linkedBill != null) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val countPart = if (linkedBill.bill.totalInstallments != null) {
                        "${linkedBill.totalPaidCount}/${linkedBill.bill.totalInstallments}x"
                    } else {
                        "${linkedBill.totalPaidCount}x"
                    }
                    val remPart = linkedBill.remainingAmount?.let { " · Sisa ${formatRupiah(it)}" } ?: ""
                    Text(
                        text = "${linkedBill.type.shortLabel}: sudah bayar $countPart (${formatRupiah(linkedBill.totalPaidAmount)})$remPart",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun BillDebtCard(
    summary: BillDebtSummary,
    onClick: () -> Unit,
    onQuickPay: () -> Unit,
    onAddToCalendar: () -> Unit
) {
    val bill = summary.bill
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("bill_card_${bill.id}"),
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
                    Text(
                        text = buildString {
                            append(summary.type.labelId)
                            if (bill.creditorOrProvider.isNotBlank()) {
                                append(" · ")
                                append(bill.creditorOrProvider)
                            }
                            if (summary.linkedEquipment != null) {
                                append(" · ")
                                append(summary.linkedEquipment.name)
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                when {
                    summary.isPaidOff -> StatusPill(label = "Lunas", isPositive = true)
                    summary.type == BillDebtType.RECURRING_BILL && summary.isPaidThisMonth ->
                        StatusPill(label = "Lunas Bln Ini", isPositive = true)
                    summary.urgency != null && summary.daysRemaining != null ->
                        UrgencyPill(urgency = summary.urgency, daysRemaining = summary.daysRemaining)
                }
            }

            // Clear "Sudah bayar berapa & berapa kali bayar" highlight
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = buildString {
                        append("Sudah bayar: ")
                        append(formatRupiah(summary.totalPaidAmount))
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    val countText = if (bill.totalInstallments != null) {
                        "${summary.totalPaidCount} / ${bill.totalInstallments} kali"
                    } else {
                        "${summary.totalPaidCount} kali bayar"
                    }
                    Text(
                        text = countText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            if (summary.type != BillDebtType.RECURRING_BILL && summary.targetTotalAmount != null) {
                BillProgressBar(
                    ratio = summary.progressRatio,
                    isPaidOff = summary.isPaidOff
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (summary.remainingAmount != null && !summary.isPaidOff) {
                        Text(
                            text = buildString {
                                append("Sisa: ${formatRupiah(summary.remainingAmount)}")
                                summary.remainingInstallments?.takeIf { it > 0 }?.let { append(" (${it}x lagi)") }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    } else if (bill.installmentAmount > 0L) {
                        Text(
                            text = "Per bayar: ${formatRupiah(bill.installmentAmount)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (!summary.isPaidOff && bill.nextDueDateMillis != null) {
                        Text(
                            text = "Jatuh tempo: ${formatDateShort(bill.nextDueDateMillis)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (!summary.isPaidOff || summary.type == BillDebtType.RECURRING_BILL) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (bill.nextDueDateMillis != null) {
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
                        }
                        Button(
                            onClick = onQuickPay,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            ),
                            modifier = Modifier
                                .height(40.dp)
                                .testTag("quick_pay_bill_button_${bill.id}")
                        ) {
                            Icon(Icons.Filled.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Bayar", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}
