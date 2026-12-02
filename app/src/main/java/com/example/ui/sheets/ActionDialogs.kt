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
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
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
import com.example.data.model.EquipmentCategory
import com.example.data.model.EquipmentEntity
import com.example.data.model.MaintenanceTaskEntity
import com.example.domain.DAY_MILLIS
import com.example.domain.HouseholdConfig
import com.example.domain.formatDateShort
import com.example.domain.formatRupiah

private data class IntervalPreset(val label: String, val days: Int)

private val IntervalPresets = listOf(
    IntervalPreset("1 Bln", 30),
    IntervalPreset("2 Bln", 60),
    IntervalPreset("3 Bln", 90),
    IntervalPreset("6 Bln", 180),
    IntervalPreset("1 Thn", 365)
)

private data class QuickEquipmentTemplate(
    val chipLabel: String,
    val name: String,
    val category: EquipmentCategory,
    val brandOrLocation: String,
    val taskTitle: String,
    val intervalDays: Int,
    val intervalKm: Int?,
    val estimatedCost: Long
)

private val QuickTemplates = listOf(
    QuickEquipmentTemplate("AC (Cuci 3 Bln)", "AC Kamar Utama", EquipmentCategory.AC_ELECTRONICS, "Kamar Utama", "Cuci AC", 90, null, 85_000L),
    QuickEquipmentTemplate("Motor (Oli 2 Bln)", "Motor Harian", EquipmentCategory.VEHICLE, "Garasi", "Ganti Oli Mesin", 60, 2000, 75_000L),
    QuickEquipmentTemplate("Mobil (Servis 6 Bln)", "Mobil Keluarga", EquipmentCategory.VEHICLE, "Garasi", "Servis Berkala & Oli", 180, 10000, 850_000L),
    QuickEquipmentTemplate("Filter Air (6 Bln)", "Filter Air Dapur", EquipmentCategory.KITCHEN, "Dapur", "Ganti Cartridge Filter", 180, null, 180_000L)
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditEquipmentDialog(
    existing: EquipmentEntity? = null,
    onDismiss: () -> Unit,
    onSaveNew: (
        name: String,
        category: EquipmentCategory,
        brandOrLocation: String,
        odometerKm: Int?,
        notes: String,
        taskTitle: String?,
        intervalDays: Int?,
        intervalKm: Int?,
        nextDueMillis: Long?,
        estimatedCost: Long,
        reminderDays: Int
    ) -> Unit,
    onUpdateExisting: (EquipmentEntity) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var category by remember { mutableStateOf(existing?.let { EquipmentCategory.fromId(it.category) } ?: EquipmentCategory.AC_ELECTRONICS) }
    var brandOrLocation by remember { mutableStateOf(existing?.brandOrLocation ?: "") }
    var odometerText by remember { mutableStateOf(existing?.currentOdometerKm?.toString() ?: "") }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }

    // Initial schedule fields (only when adding a new equipment)
    var includeInitialTask by remember { mutableStateOf(existing == null) }
    var taskTitle by remember { mutableStateOf("Cuci AC") }
    var intervalDaysText by remember { mutableStateOf("90") }
    var intervalKmText by remember { mutableStateOf("") }
    var nextDueMillis by remember { mutableLongStateOf(System.currentTimeMillis() + 90L * DAY_MILLIS) }
    var estimatedCostText by remember { mutableStateOf("85000") }
    var reminderDays by remember { mutableIntStateOf(3) }
    var showDatePicker by remember { mutableStateOf(false) }

    val isEdit = existing != null
    val canSave = name.isNotBlank() && (!includeInitialTask || isEdit || (taskTitle.isNotBlank() && (intervalDaysText.toIntOrNull() ?: 0) > 0))

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isEdit) "Ubah Peralatan" else "Tambah Peralatan Baru",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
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
                        QuickTemplates.forEach { tpl ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    name = tpl.name
                                    category = tpl.category
                                    brandOrLocation = tpl.brandOrLocation
                                    includeInitialTask = true
                                    taskTitle = tpl.taskTitle
                                    intervalDaysText = tpl.intervalDays.toString()
                                    intervalKmText = tpl.intervalKm?.toString() ?: ""
                                    nextDueMillis = System.currentTimeMillis() + tpl.intervalDays.toLong() * DAY_MILLIS
                                    estimatedCostText = tpl.estimatedCost.toString()
                                },
                                label = { Text(tpl.chipLabel) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Alat *") },
                    placeholder = { Text("Contoh: AC Kamar Utama, Motor Vario") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("equipment_name_input")
                )

                Text(
                    text = "Kategori",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    EquipmentCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = {
                                category = cat
                                if (!isEdit && taskTitle.isBlank()) {
                                    taskTitle = if (cat == EquipmentCategory.VEHICLE) "Ganti Oli Mesin" else "Servis Rutin"
                                }
                            },
                            label = { Text(cat.labelId) }
                        )
                    }
                }

                OutlinedTextField(
                    value = brandOrLocation,
                    onValueChange = { brandOrLocation = it },
                    label = { Text("Merek / Lokasi (opsional)") },
                    placeholder = { Text("Contoh: Daikin 1 PK · Kamar Utama") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (category.supportsOdometer || odometerText.isNotBlank()) {
                    OutlinedTextField(
                        value = odometerText,
                        onValueChange = { odometerText = it.filter(Char::isDigit) },
                        label = { Text("Odometer Saat Ini (KM, opsional)") },
                        placeholder = { Text("Contoh: 14500") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Catatan Umum (opsional)") },
                    placeholder = { Text("Nomor seri, nama teknisi langganan, dll.") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                if (!isEdit) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Sekalian buat jadwal pertama",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Bisa tambah jadwal lain nanti di Detail Alat",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = includeInitialTask,
                            onCheckedChange = { includeInitialTask = it }
                        )
                    }

                    if (includeInitialTask) {
                        OutlinedTextField(
                            value = taskTitle,
                            onValueChange = { taskTitle = it },
                            label = { Text("Jenis Perawatan *") },
                            placeholder = { Text("Cuci AC, Ganti Oli, Servis CVT...") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("initial_task_title_input")
                        )

                        Text(
                            text = "Interval Rutin (hari)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            IntervalPresets.forEach { preset ->
                                FilterChip(
                                    selected = intervalDaysText == preset.days.toString(),
                                    onClick = {
                                        intervalDaysText = preset.days.toString()
                                        nextDueMillis = System.currentTimeMillis() + preset.days.toLong() * DAY_MILLIS
                                    },
                                    label = { Text(preset.label) }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = intervalDaysText,
                                onValueChange = { intervalDaysText = it.filter(Char::isDigit) },
                                label = { Text("Tiap (hari)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            if (category.supportsOdometer) {
                                OutlinedTextField(
                                    value = intervalKmText,
                                    onValueChange = { intervalKmText = it.filter(Char::isDigit) },
                                    label = { Text("Tiap (KM)") },
                                    placeholder = { Text("2000") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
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
                            Text("Jadwal Berikutnya: ${formatDateShort(nextDueMillis)}")
                        }

                        OutlinedTextField(
                            value = estimatedCostText,
                            onValueChange = { estimatedCostText = it.filter(Char::isDigit) },
                            label = { Text("Estimasi Biaya (Rp)") },
                            prefix = { Text("Rp ") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (isEdit && existing != null) {
                        onUpdateExisting(
                            existing.copy(
                                name = name.trim(),
                                category = category.id,
                                brandOrLocation = brandOrLocation.trim(),
                                currentOdometerKm = odometerText.toIntOrNull(),
                                notes = notes.trim()
                            )
                        )
                    } else {
                        onSaveNew(
                            name,
                            category,
                            brandOrLocation,
                            odometerText.toIntOrNull(),
                            notes,
                            if (includeInitialTask) taskTitle else null,
                            if (includeInitialTask) intervalDaysText.toIntOrNull() else null,
                            if (includeInitialTask) intervalKmText.toIntOrNull() else null,
                            if (includeInitialTask) nextDueMillis else null,
                            estimatedCostText.toLongOrNull() ?: 0L,
                            reminderDays
                        )
                    }
                },
                enabled = canSave,
                modifier = Modifier.testTag("save_equipment_button")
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

@Composable
fun AddEditTaskDialog(
    equipment: EquipmentEntity,
    existingTask: MaintenanceTaskEntity? = null,
    onDismiss: () -> Unit,
    onSave: (MaintenanceTaskEntity) -> Unit
) {
    val category = EquipmentCategory.fromId(equipment.category)
    var title by remember { mutableStateOf(existingTask?.title ?: "") }
    var intervalDaysText by remember { mutableStateOf((existingTask?.intervalDays ?: 90).toString()) }
    var intervalKmText by remember { mutableStateOf(existingTask?.intervalKm?.toString() ?: "") }
    var nextDueMillis by remember {
        mutableLongStateOf(existingTask?.nextDueDateMillis ?: (System.currentTimeMillis() + 90L * DAY_MILLIS))
    }
    var estimatedCostText by remember { mutableStateOf(existingTask?.estimatedCost?.takeIf { it > 0 }?.toString() ?: "") }
    var reminderDays by remember { mutableIntStateOf(existingTask?.reminderDaysBefore ?: 3) }
    var notes by remember { mutableStateOf(existingTask?.notes ?: "") }
    var showDatePicker by remember { mutableStateOf(false) }

    val intervalDays = intervalDaysText.toIntOrNull() ?: 0
    val canSave = title.isNotBlank() && intervalDays > 0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existingTask == null) "Tambah Jadwal Perawatan" else "Ubah Jadwal Perawatan",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Untuk: ${equipment.name}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Nama Perawatan *") },
                    placeholder = { Text("Misal: Cuci AC, Isi Freon, Ganti Oli, Servis CVT") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("task_title_input")
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IntervalPresets.forEach { preset ->
                        FilterChip(
                            selected = intervalDaysText == preset.days.toString(),
                            onClick = {
                                intervalDaysText = preset.days.toString()
                                if (existingTask == null) {
                                    nextDueMillis = System.currentTimeMillis() + preset.days.toLong() * DAY_MILLIS
                                }
                            },
                            label = { Text(preset.label) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = intervalDaysText,
                        onValueChange = { intervalDaysText = it.filter(Char::isDigit) },
                        label = { Text("Interval (hari) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    if (category.supportsOdometer) {
                        OutlinedTextField(
                            value = intervalKmText,
                            onValueChange = { intervalKmText = it.filter(Char::isDigit) },
                            label = { Text("Interval KM") },
                            placeholder = { Text("2000") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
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
                    Text("Jatuh Tempo: ${formatDateShort(nextDueMillis)}")
                }
                OutlinedTextField(
                    value = estimatedCostText,
                    onValueChange = { estimatedCostText = it.filter(Char::isDigit) },
                    label = { Text("Estimasi Biaya (Rp)") },
                    prefix = { Text("Rp ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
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
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Catatan (opsional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val intervalKm = intervalKmText.toIntOrNull()?.takeIf { it > 0 }
                    val nextDueKm = if (intervalKm != null && equipment.currentOdometerKm != null) {
                        existingTask?.nextDueKm ?: (equipment.currentOdometerKm + intervalKm)
                    } else null
                    onSave(
                        MaintenanceTaskEntity(
                            id = existingTask?.id ?: 0L,
                            equipmentId = equipment.id,
                            title = title.trim(),
                            intervalDays = intervalDays,
                            intervalKm = intervalKm,
                            lastServiceDateMillis = existingTask?.lastServiceDateMillis,
                            nextDueDateMillis = nextDueMillis,
                            nextDueKm = nextDueKm,
                            estimatedCost = estimatedCostText.toLongOrNull() ?: 0L,
                            reminderDaysBefore = reminderDays,
                            notes = notes.trim()
                        )
                    )
                },
                enabled = canSave,
                modifier = Modifier.testTag("save_task_button")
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
            onConfirm = {
                nextDueMillis = it
                showDatePicker = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LogServiceDialog(
    equipment: EquipmentEntity,
    task: MaintenanceTaskEntity? = null,
    settings: HouseholdConfig,
    onDismiss: () -> Unit,
    onSave: (
        taskTitle: String,
        serviceDateMillis: Long,
        cost: Long,
        odometerKm: Int?,
        notes: String,
        receiptUri: Uri?,
        performedBy: String
    ) -> Unit
) {
    val category = EquipmentCategory.fromId(equipment.category)
    var taskTitle by remember { mutableStateOf(task?.title ?: "") }
    var serviceDateMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var costText by remember {
        mutableStateOf(task?.estimatedCost?.takeIf { it > 0 }?.toString() ?: "")
    }
    var odometerText by remember { mutableStateOf(equipment.currentOdometerKm?.toString() ?: "") }
    var notes by remember { mutableStateOf("") }
    var performedBy by remember { mutableStateOf(settings.activeMemberName) }
    var selectedReceiptUri by remember { mutableStateOf<Uri?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) selectedReceiptUri = uri
    }

    val canSave = taskTitle.isNotBlank() && (costText.isBlank() || costText.toLongOrNull() != null)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("Catat Riwayat Servis", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = equipment.name,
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
                OutlinedTextField(
                    value = taskTitle,
                    onValueChange = { taskTitle = it },
                    label = { Text("Jenis Pekerjaan *") },
                    placeholder = { Text("Misal: Cuci AC, Ganti Oli, Tambal Ban") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("log_task_title_input")
                )

                OutlinedButton(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Tanggal Servis: ${formatDateShort(serviceDateMillis)}")
                }

                OutlinedTextField(
                    value = costText,
                    onValueChange = { costText = it.filter(Char::isDigit) },
                    label = { Text("Biaya Servis (Rp)") },
                    prefix = { Text("Rp ") },
                    placeholder = { Text("0") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("log_cost_input")
                )

                if (category.supportsOdometer || odometerText.isNotBlank()) {
                    OutlinedTextField(
                        value = odometerText,
                        onValueChange = { odometerText = it.filter(Char::isDigit) },
                        label = { Text("Kilometer / Odometer (opsional)") },
                        suffix = { Text("km") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("log_odometer_input")
                    )
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Catatan / Bengkel / Teknisi") },
                    placeholder = { Text("Sparepart diganti, nama bengkel, garansi...") },
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("log_notes_input")
                )

                Text(
                    text = "Dicatat oleh:",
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

                // Zero-permission Android Photo Picker for receipt attachment
                Text(
                    text = "Foto Nota / Struk (opsional)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (selectedReceiptUri != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        AsyncImage(
                            model = selectedReceiptUri,
                            contentDescription = "Pratinjau foto nota terpilih",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().height(140.dp)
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
                            Icon(Icons.Filled.Close, contentDescription = "Hapus foto nota")
                        }
                    }
                } else {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                            .testTag("pick_receipt_photo_button"),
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
                                text = "Pilih Foto Nota dari Galeri",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                if (task != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = "Jadwal berikutnya akan otomatis diperbarui +${task.intervalDays} hari dari tanggal servis ini.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        taskTitle.trim(),
                        serviceDateMillis,
                        costText.toLongOrNull() ?: 0L,
                        odometerText.toIntOrNull(),
                        notes.trim(),
                        selectedReceiptUri,
                        performedBy
                    )
                },
                enabled = canSave,
                modifier = Modifier.testTag("save_service_log_button")
            ) {
                Text("Simpan Servis")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )

    if (showDatePicker) {
        RawatKuDatePickerDialog(
            initialMillis = serviceDateMillis,
            onDismiss = { showDatePicker = false },
            onConfirm = {
                serviceDateMillis = it
                showDatePicker = false
            }
        )
    }
}

@Composable
fun BudgetSettingsDialog(
    settings: HouseholdConfig,
    onDismiss: () -> Unit,
    onSave: (Long, Map<EquipmentCategory, Long>) -> Unit
) {
    var totalBudgetText by remember { mutableStateOf(settings.monthlyTotalBudget.toString()) }
    val categoryTexts = remember {
        mutableStateMapOf<EquipmentCategory, String>().apply {
            EquipmentCategory.entries.forEach { cat ->
                put(cat, (settings.categoryBudgets[cat] ?: cat.defaultBudgetRp).toString())
            }
        }
    }

    val sumCategories = EquipmentCategory.entries.sumOf { categoryTexts[it]?.toLongOrNull() ?: 0L }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Atur Anggaran Bulanan", style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 500.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Peringatan muncul otomatis jika pengeluaran mencapai 80% (Waspada) atau 100% (Melebihi Batas).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = totalBudgetText,
                    onValueChange = { totalBudgetText = it.filter(Char::isDigit) },
                    label = { Text("Target Total Bulanan (Rp)") },
                    prefix = { Text("Rp ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("total_budget_input")
                )

                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Batas per Kategori",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "Total: ${formatRupiah(sumCategories)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                EquipmentCategory.entries.forEach { cat ->
                    OutlinedTextField(
                        value = categoryTexts[cat] ?: "0",
                        onValueChange = { categoryTexts[cat] = it.filter(Char::isDigit) },
                        label = { Text(cat.labelId) },
                        prefix = { Text("Rp ") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val total = totalBudgetText.toLongOrNull() ?: settings.monthlyTotalBudget
                    val map = EquipmentCategory.entries.associateWith { cat ->
                        categoryTexts[cat]?.toLongOrNull() ?: 0L
                    }
                    onSave(total, map)
                },
                modifier = Modifier.testTag("save_budget_button")
            ) {
                Text("Simpan Anggaran")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RawatKuDatePickerDialog(
    initialMillis: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    val state = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm(state.selectedDateMillis ?: initialMillis)
                }
            ) {
                Text("Pilih")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    ) {
        DatePicker(state = state)
    }
}
