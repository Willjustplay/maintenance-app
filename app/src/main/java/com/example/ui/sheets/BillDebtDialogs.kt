package com.example.ui.sheets

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.BillDebtEntity
import com.example.data.model.BillDebtType
import com.example.data.model.DefaultPaymentMethods
import com.example.data.model.EquipmentEntity
import com.example.domain.BillDebtSummary
import com.example.domain.DAY_MILLIS
import com.example.domain.HouseholdConfig
import com.example.domain.dayOfMonthFromMillis
import com.example.domain.formatDateShort
import com.example.domain.formatRupiah

private data class QuickBillTemplate(
    val chipLabel: String,
    val title: String,
    val type: BillDebtType,
    val provider: String,
    val installmentAmount: Long,
    val totalInstallments: Int?,
    val totalAmount: Long?,
    val intervalMonths: Int
)

private val QuickBillTemplates = listOf(
    QuickBillTemplate("Cicilan Motor 24x", "Cicilan Motor", BillDebtType.INSTALLMENT, "Leasing", 1_250_000L, 24, 30_000_000L, 1),
    QuickBillTemplate("Cicilan Elektronik 12x", "Cicilan AC / Kulkas", BillDebtType.INSTALLMENT, "PayLater / Kredit", 450_000L, 12, 5_400_000L, 1),
    QuickBillTemplate("Listrik PLN", "Tagihan Listrik PLN", BillDebtType.RECURRING_BILL, "PLN", 350_000L, null, null, 1),
    QuickBillTemplate("WiFi Bulanan", "Tagihan WiFi Rumah", BillDebtType.RECURRING_BILL, "Internet Rumah", 320_000L, null, null, 1),
    QuickBillTemplate("Hutang Pribadi", "Hutang Renovasi / Pinjaman", BillDebtType.DEBT, "Keluarga / Rekan", 500_000L, null, 5_000_000L, 1)
)

@Composable
fun QuickAddChoiceDialog(
    onDismiss: () -> Unit,
    onAddEquipment: () -> Unit,
    onAddBillDebt: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Mau Catat Apa?", style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    onClick = {
                        onDismiss()
                        onAddEquipment()
                    },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_add_equipment_choice")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Build,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Peralatan & Jadwal Servis",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "AC, motor, mobil, mesin cuci, filter air, dll.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                    }
                }

                Surface(
                    onClick = {
                        onDismiss()
                        onAddBillDebt()
                    },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_add_bill_choice")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.secondary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CreditCard,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondary
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Hutang, Cicilan & Tagihan",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = "Cicilan alat, hutang pribadi, listrik, WiFi, pajak.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Tutup") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEditBillDebtDialog(
    existing: BillDebtEntity? = null,
    equipmentList: List<EquipmentEntity>,
    preselectedEquipmentId: Long? = null,
    onDismiss: () -> Unit,
    onSave: (BillDebtEntity) -> Unit
) {
    val isEdit = existing != null
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var type by remember {
        mutableStateOf(
            existing?.let { BillDebtType.fromId(it.type) }
                ?: if (preselectedEquipmentId != null) BillDebtType.INSTALLMENT else BillDebtType.INSTALLMENT
        )
    }
    var linkedEquipmentId by remember { mutableStateOf(existing?.linkedEquipmentId ?: preselectedEquipmentId) }
    var provider by remember { mutableStateOf(existing?.creditorOrProvider ?: "") }
    var installmentAmountText by remember {
        mutableStateOf(existing?.installmentAmount?.takeIf { it > 0L }?.toString() ?: "")
    }
    var totalInstallmentsText by remember {
        mutableStateOf(existing?.totalInstallments?.toString() ?: if (existing == null) "12" else "")
    }
    var totalAmountText by remember {
        mutableStateOf(existing?.totalAmount?.takeIf { it > 0L }?.toString() ?: "")
    }
    var totalManuallyEdited by remember { mutableStateOf(existing?.totalAmount != null) }

    var hasInitialProgress by remember {
        mutableStateOf((existing?.initialPaidCount ?: 0) > 0 || (existing?.initialPaidAmount ?: 0L) > 0L)
    }
    var initialPaidCountText by remember {
        mutableStateOf(existing?.initialPaidCount?.takeIf { it > 0 }?.toString() ?: "")
    }
    var initialPaidAmountText by remember {
        mutableStateOf(existing?.initialPaidAmount?.takeIf { it > 0L }?.toString() ?: "")
    }

    var hasDueDate by remember { mutableStateOf(existing?.nextDueDateMillis != null || !isEdit) }
    var nextDueMillis by remember {
        mutableLongStateOf(existing?.nextDueDateMillis ?: (System.currentTimeMillis() + 30L * DAY_MILLIS))
    }
    var intervalMonths by remember { mutableIntStateOf(existing?.intervalMonths ?: 1) }
    var reminderDays by remember { mutableIntStateOf(existing?.reminderDaysBefore ?: 3) }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var showDatePicker by remember { mutableStateOf(false) }

    val installmentAmt = installmentAmountText.toLongOrNull() ?: 0L
    val totalInstallments = totalInstallmentsText.toIntOrNull()?.takeIf { it > 0 }
    val autoTotal = if (type == BillDebtType.INSTALLMENT && installmentAmt > 0L && totalInstallments != null) {
        installmentAmt * totalInstallments.toLong()
    } else null
    val effectiveTotal = totalAmountText.toLongOrNull()?.takeIf { it > 0L } ?: autoTotal

    val canSave = title.isNotBlank() && when (type) {
        BillDebtType.INSTALLMENT -> installmentAmt > 0L || (effectiveTotal ?: 0L) > 0L
        BillDebtType.DEBT -> (effectiveTotal ?: 0L) > 0L
        BillDebtType.RECURRING_BILL -> true
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isEdit) "Ubah Hutang / Tagihan" else "Tambah Hutang / Tagihan",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 540.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!isEdit) {
                    Text(
                        text = "Isi cepat contoh umum:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickBillTemplates.forEach { tpl ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    title = tpl.title
                                    type = tpl.type
                                    provider = tpl.provider
                                    installmentAmountText = tpl.installmentAmount.toString()
                                    totalInstallmentsText = tpl.totalInstallments?.toString() ?: ""
                                    totalAmountText = tpl.totalAmount?.toString() ?: ""
                                    totalManuallyEdited = tpl.totalAmount != null
                                    intervalMonths = tpl.intervalMonths
                                    hasDueDate = true
                                },
                                label = { Text(tpl.chipLabel) }
                            )
                        }
                    }
                }

                Text(
                    text = "Jenis",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    BillDebtType.entries.forEach { itemType ->
                        FilterChip(
                            selected = type == itemType,
                            onClick = { type = itemType },
                            label = { Text(itemType.labelId) }
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Nama Hutang / Cicilan / Tagihan *") },
                    placeholder = { Text("Contoh: Cicilan Motor Vario, Listrik PLN") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bill_title_input")
                )

                OutlinedTextField(
                    value = provider,
                    onValueChange = { provider = it },
                    label = { Text("Pihak / Leasing / Penyedia (opsional)") },
                    placeholder = { Text("Contoh: BCA Finance, PLN, IndiHome, Pak Budi") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (equipmentList.isNotEmpty()) {
                    Text(
                        text = "Hubungkan ke Peralatan (opsional):",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = linkedEquipmentId == null,
                            onClick = { linkedEquipmentId = null },
                            label = { Text("Tanpa Alat") }
                        )
                        equipmentList.forEach { eq ->
                            FilterChip(
                                selected = linkedEquipmentId == eq.id,
                                onClick = { linkedEquipmentId = eq.id },
                                label = { Text(eq.name) }
                            )
                        }
                    }
                }

                if (type == BillDebtType.INSTALLMENT) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = installmentAmountText,
                            onValueChange = { raw ->
                                val clean = raw.filter(Char::isDigit)
                                installmentAmountText = clean
                                if (!totalManuallyEdited) {
                                    val amt = clean.toLongOrNull() ?: 0L
                                    val count = totalInstallmentsText.toIntOrNull() ?: 0
                                    if (amt > 0L && count > 0) {
                                        totalAmountText = (amt * count.toLong()).toString()
                                    }
                                }
                            },
                            label = { Text("Cicilan / Bayar *") },
                            prefix = { Text("Rp ") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1.4f)
                                .testTag("bill_installment_input")
                        )
                        OutlinedTextField(
                            value = totalInstallmentsText,
                            onValueChange = { raw ->
                                val clean = raw.filter(Char::isDigit)
                                totalInstallmentsText = clean
                                if (!totalManuallyEdited) {
                                    val amt = installmentAmountText.toLongOrNull() ?: 0L
                                    val count = clean.toIntOrNull() ?: 0
                                    if (amt > 0L && count > 0) {
                                        totalAmountText = (amt * count.toLong()).toString()
                                    }
                                }
                            },
                            label = { Text("Tenor (x)") },
                            placeholder = { Text("24") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(0.8f)
                                .testTag("bill_tenor_input")
                        )
                    }
                    OutlinedTextField(
                        value = totalAmountText,
                        onValueChange = {
                            totalManuallyEdited = true
                            totalAmountText = it.filter(Char::isDigit)
                        },
                        label = { Text("Total Harga / Pokok Hutang (Rp)") },
                        prefix = { Text("Rp ") },
                        supportingText = autoTotal?.let { { Text("Otomatis: ${formatRupiah(it)}") } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else if (type == BillDebtType.DEBT) {
                    OutlinedTextField(
                        value = totalAmountText,
                        onValueChange = { totalAmountText = it.filter(Char::isDigit) },
                        label = { Text("Total Hutang (Rp) *") },
                        prefix = { Text("Rp ") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bill_total_debt_input")
                    )
                    OutlinedTextField(
                        value = installmentAmountText,
                        onValueChange = { installmentAmountText = it.filter(Char::isDigit) },
                        label = { Text("Target Bayar per Cicilan (opsional)") },
                        prefix = { Text("Rp ") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    OutlinedTextField(
                        value = installmentAmountText,
                        onValueChange = { installmentAmountText = it.filter(Char::isDigit) },
                        label = { Text("Estimasi Tagihan per Periode (Rp)") },
                        prefix = { Text("Rp ") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bill_estimate_input")
                    )
                }

                // Initial Progress section: "Sudah bayar berapa & berapa kali"
                HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Sudah pernah bayar sebelumnya?",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Isi progres awal (berapa kali & berapa rupiah) jika sudah berjalan",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = hasInitialProgress,
                        onCheckedChange = { hasInitialProgress = it }
                    )
                }

                if (hasInitialProgress) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = initialPaidCountText,
                            onValueChange = { raw ->
                                val clean = raw.filter(Char::isDigit)
                                initialPaidCountText = clean
                                val cnt = clean.toIntOrNull() ?: 0
                                if (cnt > 0 && installmentAmt > 0L) {
                                    initialPaidAmountText = (cnt.toLong() * installmentAmt).toString()
                                }
                            },
                            label = { Text("Sudah (kali)") },
                            placeholder = { Text("5") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(0.9f)
                                .testTag("bill_initial_count_input")
                        )
                        OutlinedTextField(
                            value = initialPaidAmountText,
                            onValueChange = { initialPaidAmountText = it.filter(Char::isDigit) },
                            label = { Text("Sudah Bayar (Rp)") },
                            prefix = { Text("Rp ") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1.3f)
                                .testTag("bill_initial_amount_input")
                        )
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Jadwal Jatuh Tempo & Pengingat",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Switch(
                        checked = hasDueDate,
                        onCheckedChange = { hasDueDate = it }
                    )
                }

                if (hasDueDate) {
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Jatuh Tempo: ${formatDateShort(nextDueMillis)}")
                    }

                    Text(
                        text = "Siklus Tagihan:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            1 to "Bulanan",
                            3 to "Tiap 3 Bln",
                            12 to "Tahunan",
                            0 to "Fleksibel"
                        ).forEach { (months, label) ->
                            FilterChip(
                                selected = intervalMonths == months,
                                onClick = { intervalMonths = months },
                                label = { Text(label) }
                            )
                        }
                    }

                    Text(
                        text = "Ingatkan sebelum jatuh tempo:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1, 3, 7, 14).forEach { days ->
                            FilterChip(
                                selected = reminderDays == days,
                                onClick = { reminderDays = days },
                                label = { Text("H-$days") }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Catatan / No. Kontrak / ID Pelanggan") },
                    placeholder = { Text("No. VA, ID PLN, nomor kontrak leasing...") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val initCount = if (hasInitialProgress) (initialPaidCountText.toIntOrNull() ?: 0) else 0
                    val initAmount = if (hasInitialProgress) (initialPaidAmountText.toLongOrNull() ?: 0L) else 0L
                    val dueMillisFinal = if (hasDueDate) nextDueMillis else null
                    val dueDay = dueMillisFinal?.let { dayOfMonthFromMillis(it) }
                    onSave(
                        BillDebtEntity(
                            id = existing?.id ?: 0L,
                            title = title.trim(),
                            type = type.id,
                            linkedEquipmentId = linkedEquipmentId,
                            creditorOrProvider = provider.trim(),
                            totalAmount = if (type == BillDebtType.RECURRING_BILL) null else effectiveTotal,
                            installmentAmount = installmentAmt,
                            totalInstallments = if (type == BillDebtType.INSTALLMENT) totalInstallments else null,
                            initialPaidAmount = initAmount,
                            initialPaidCount = initCount,
                            dueDayOfMonth = dueDay,
                            intervalMonths = if (hasDueDate) intervalMonths else 0,
                            nextDueDateMillis = dueMillisFinal,
                            reminderDaysBefore = reminderDays,
                            isPaidOff = existing?.isPaidOff ?: false,
                            calendarEventId = existing?.calendarEventId,
                            notes = notes.trim(),
                            createdAtMillis = existing?.createdAtMillis ?: System.currentTimeMillis()
                        )
                    )
                },
                enabled = canSave,
                modifier = Modifier.testTag("save_bill_button")
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )

    if (showDatePicker) {
        RawatKuDatePickerDialog(
            initialMillis = nextDueMillis,
            onDismiss = { showDatePicker = false },
            onConfirm = { picked ->
                nextDueMillis = picked
                showDatePicker = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LogBillPaymentDialog(
    summary: BillDebtSummary,
    settings: HouseholdConfig,
    onDismiss: () -> Unit,
    onSave: (
        paymentDateMillis: Long,
        amount: Long,
        paymentMethod: String,
        notes: String,
        receiptUri: Uri?,
        performedBy: String
    ) -> Unit
) {
    val bill = summary.bill
    val defaultAmount = when {
        bill.installmentAmount > 0L -> bill.installmentAmount
        summary.remainingAmount != null && summary.remainingAmount > 0L -> summary.remainingAmount
        else -> 0L
    }

    var paymentDateMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var amountText by remember { mutableStateOf(if (defaultAmount > 0L) defaultAmount.toString() else "") }
    var paymentMethod by remember { mutableStateOf(DefaultPaymentMethods.first()) }
    var notes by remember { mutableStateOf("") }
    var performedBy by remember { mutableStateOf(settings.activeMemberName) }
    var selectedReceiptUri by remember { mutableStateOf<Uri?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) selectedReceiptUri = uri
    }

    val amountVal = amountText.toLongOrNull() ?: 0L
    val nextCount = summary.totalPaidCount + 1
    val previewPaidTotal = summary.totalPaidAmount + amountVal
    val previewRemaining = summary.targetTotalAmount?.let { (it - previewPaidTotal).coerceAtLeast(0L) }
    val canSave = amountVal > 0L

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("Catat Pembayaran", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = buildString {
                        append(bill.title)
                        append(" · Bayar ke-$nextCount")
                        if (bill.totalInstallments != null) append("/${bill.totalInstallments}")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Live Progress Preview Banner
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Sudah dibayar sebelumnya: ${formatRupiah(summary.totalPaidAmount)} (${summary.totalPaidCount}x)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        if (previewRemaining != null) {
                            Text(
                                text = "Setelah pembayaran ini: ${formatRupiah(previewPaidTotal)} (${nextCount}x) · Sisa ${formatRupiah(previewRemaining)}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        } else {
                            Text(
                                text = "Setelah pembayaran ini: Total ${formatRupiah(previewPaidTotal)} (${nextCount}x bayar)",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Tanggal Bayar: ${formatDateShort(paymentDateMillis)}")
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter(Char::isDigit) },
                    label = { Text("Nominal Dibayar (Rp) *") },
                    prefix = { Text("Rp ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bill_payment_amount_input")
                )

                // Quick Amount Chips
                if (bill.installmentAmount > 0L || (summary.remainingAmount != null && summary.remainingAmount > 0L)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (bill.installmentAmount > 0L) {
                            FilterChip(
                                selected = amountVal == bill.installmentAmount,
                                onClick = { amountText = bill.installmentAmount.toString() },
                                label = { Text("Standar ${formatRupiah(bill.installmentAmount)}") }
                            )
                        }
                        if (summary.remainingAmount != null && summary.remainingAmount > 0L && summary.remainingAmount != bill.installmentAmount) {
                            FilterChip(
                                selected = amountVal == summary.remainingAmount,
                                onClick = { amountText = summary.remainingAmount.toString() },
                                label = { Text("Lunasi ${formatRupiah(summary.remainingAmount)}") }
                            )
                        }
                    }
                }

                Text(
                    text = "Metode Pembayaran:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DefaultPaymentMethods.forEach { method ->
                        FilterChip(
                            selected = paymentMethod == method,
                            onClick = { paymentMethod = method },
                            label = { Text(method) }
                        )
                    }
                }

                Text(
                    text = "Dibayar / Dicatat oleh:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    settings.members.forEach { member ->
                        FilterChip(
                            selected = performedBy == member,
                            onClick = { performedBy = member },
                            leadingIcon = if (performedBy == member) {
                                { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else null,
                            label = { Text(member) }
                        )
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Catatan / No. Referensi (opsional)") },
                    placeholder = { Text("No. resi, catatan transfer...") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Foto Bukti Transfer / Struk (opsional)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (selectedReceiptUri != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        AsyncImage(
                            model = selectedReceiptUri,
                            contentDescription = "Pratinjau bukti bayar",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().height(130.dp)
                        )
                        IconButton(
                            onClick = { selectedReceiptUri = null },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .size(36.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.9f))
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Hapus bukti")
                        }
                    }
                } else {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AddPhotoAlternate,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Pilih Bukti Bayar dari Galeri",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        paymentDateMillis,
                        amountVal,
                        paymentMethod,
                        notes.trim(),
                        selectedReceiptUri,
                        performedBy
                    )
                },
                enabled = canSave,
                modifier = Modifier.testTag("save_bill_payment_button")
            ) {
                Text("Simpan Pembayaran")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )

    if (showDatePicker) {
        RawatKuDatePickerDialog(
            initialMillis = paymentDateMillis,
            onDismiss = { showDatePicker = false },
            onConfirm = {
                paymentDateMillis = it
                showDatePicker = false
            }
        )
    }
}
