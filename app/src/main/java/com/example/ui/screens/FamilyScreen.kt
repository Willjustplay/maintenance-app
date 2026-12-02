package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.calendar.CalendarSyncManager
import com.example.calendar.DeviceCalendarInfo
import com.example.reminder.ReminderNotificationHelper
import com.example.ui.RawatKuUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FamilyScreen(
    uiState: RawatKuUiState,
    onUpdateHousehold: (householdName: String, activeMember: String, members: List<String>) -> Unit,
    onUpdateReminders: (enabled: Boolean, days: List<Int>) -> Unit,
    onTriggerTestNotification: () -> Unit,
    onUpdateCalendarSettings: (autoSync: Boolean, calendar: DeviceCalendarInfo?) -> Unit,
    onSyncCalendarNow: (calendarId: Long?, calendarName: String?) -> Unit,
    onExportCalendarIcs: ((Intent) -> Unit) -> Unit,
    onExportBackup: ((String) -> Unit) -> Unit,
    onImportBackup: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val settings = uiState.settings

    var householdNameDraft by remember(settings.householdName) { mutableStateOf(settings.householdName) }
    var newMemberName by remember { mutableStateOf("") }
    var hasNotifPermission by remember {
        mutableStateOf(ReminderNotificationHelper.hasNotificationPermission(context))
    }
    var hasCalendarPermission by remember {
        mutableStateOf(CalendarSyncManager.hasCalendarPermissions(context))
    }
    var deviceCalendars by remember { mutableStateOf<List<DeviceCalendarInfo>>(emptyList()) }
    var showImportDialog by remember { mutableStateOf(false) }

    LaunchedEffect(hasCalendarPermission) {
        if (hasCalendarPermission) {
            deviceCalendars = CalendarSyncManager.listWritableCalendars(context)
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
        onShowMessage(
            if (granted) "Izin notifikasi pengingat diaktifkan"
            else "Izin notifikasi ditolak — aktifkan lewat Pengaturan perangkat jika perlu"
        )
    }

    val calendarPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val granted = results.values.all { it }
        hasCalendarPermission = granted || CalendarSyncManager.hasCalendarPermissions(context)
        if (hasCalendarPermission) {
            val loaded = CalendarSyncManager.listWritableCalendars(context)
            deviceCalendars = loaded
            val preferred = loaded.firstOrNull { it.isPrimary } ?: loaded.firstOrNull()
            if (preferred != null) {
                onUpdateCalendarSettings(true, preferred)
            } else {
                onShowMessage("Izin kalender aktif, tetapi belum ada akun kalender yang tersedia di perangkat")
            }
        } else {
            onShowMessage("Izin kalender ditolak. Anda tetap bisa memakai tombol \"Ekspor .ics\" atau \"Ke Kalender\" per item.")
        }
    }

    val activeCalendar = deviceCalendars.firstOrNull { it.id == settings.selectedCalendarId }
        ?: deviceCalendars.firstOrNull { it.isPrimary }
        ?: deviceCalendars.firstOrNull()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Keluarga, Kalender & Pengingat",
                style = MaterialTheme.typography.headlineMedium
            )
        }

        // Calendar Integration Card (Featured for easy access!)
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.EventAvailable,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text("Hubungkan ke Kalender HP", style = MaterialTheme.typography.titleMedium)
                            }
                            Text(
                                text = "Sinkronkan jadwal servis alat & jatuh tempo hutang/tagihan langsung ke Google Calendar atau Kalender perangkat.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.calendarAutoSync && hasCalendarPermission,
                            onCheckedChange = { enabled ->
                                if (enabled && !hasCalendarPermission) {
                                    calendarPermissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.READ_CALENDAR,
                                            Manifest.permission.WRITE_CALENDAR
                                        )
                                    )
                                } else {
                                    onUpdateCalendarSettings(enabled, activeCalendar)
                                }
                            },
                            modifier = Modifier.testTag("calendar_autosync_switch")
                        )
                    }

                    if (!hasCalendarPermission) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Izinkan akses kalender agar RawatKu bisa menyinkronkan semua jadwal otomatis tanpa duplikat.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = {
                                        calendarPermissionLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.READ_CALENDAR,
                                                Manifest.permission.WRITE_CALENDAR
                                            )
                                        )
                                    },
                                    modifier = Modifier.testTag("request_calendar_permission_button")
                                ) {
                                    Text("Izinkan")
                                }
                            }
                        }
                    } else if (deviceCalendars.isNotEmpty()) {
                        Text(
                            text = "Pilih Kalender Tujuan:",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            deviceCalendars.take(6).forEach { cal ->
                                val selected = activeCalendar?.id == cal.id
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        onUpdateCalendarSettings(settings.calendarAutoSync, cal)
                                    },
                                    leadingIcon = if (selected) {
                                        { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    } else null,
                                    label = { Text(cal.displayName, maxLines = 1) }
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                if (!hasCalendarPermission) {
                                    calendarPermissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.READ_CALENDAR,
                                            Manifest.permission.WRITE_CALENDAR
                                        )
                                    )
                                } else {
                                    onSyncCalendarNow(activeCalendar?.id, activeCalendar?.displayName)
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("sync_calendar_now_button")
                        ) {
                            Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Sinkronkan")
                        }
                        OutlinedButton(
                            onClick = {
                                onExportCalendarIcs { intent ->
                                    runCatching {
                                        context.startActivity(Intent.createChooser(intent, "Ekspor Jadwal Kalender (.ics)"))
                                    }.onFailure {
                                        onShowMessage("Tidak ada aplikasi untuk membuka file kalender (.ics)")
                                    }
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("export_calendar_ics_button")
                        ) {
                            Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Ekspor .ics")
                        }
                    }
                }
            }
        }

        // Visual Household Hero Banner
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Image(
                        painter = painterResource(id = R.drawable.img_household_banner_1796190080670),
                        contentDescription = "Ilustrasi rumah tangga RawatKu",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                    )
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Profil Rumah Tangga",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = householdNameDraft,
                                onValueChange = { householdNameDraft = it },
                                label = { Text("Nama Rumah Tangga") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("household_name_input")
                            )
                            Button(
                                onClick = {
                                    onUpdateHousehold(
                                        householdNameDraft,
                                        settings.activeMemberName,
                                        settings.members
                                    )
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("save_household_name_button")
                            ) {
                                Text("Simpan")
                            }
                        }

                        Text(
                            text = "Anggota Keluarga (ketuk untuk pilih pencatat aktif):",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            settings.members.forEach { member ->
                                val isActive = member == settings.activeMemberName
                                InputChip(
                                    selected = isActive,
                                    onClick = {
                                        onUpdateHousehold(settings.householdName, member, settings.members)
                                    },
                                    label = { Text(member) },
                                    leadingIcon = if (isActive) {
                                        { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    } else null,
                                    trailingIcon = if (settings.members.size > 1) {
                                        {
                                            IconButton(
                                                onClick = {
                                                    val remaining = settings.members.filterNot { it == member }
                                                    onUpdateHousehold(settings.householdName, remaining.first(), remaining)
                                                },
                                                modifier = Modifier.size(20.dp)
                                            ) {
                                                Icon(Icons.Filled.Close, contentDescription = "Hapus $member", modifier = Modifier.size(14.dp))
                                            }
                                        }
                                    } else null
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = newMemberName,
                                onValueChange = { newMemberName = it },
                                placeholder = { Text("Tambah anggota (misal: Ayah, Ibu)") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("new_member_input")
                            )
                            FilledTonalButton(
                                onClick = {
                                    val trimmed = newMemberName.trim()
                                    if (trimmed.isNotBlank()) {
                                        onUpdateHousehold(
                                            settings.householdName,
                                            settings.activeMemberName,
                                            settings.members + trimmed
                                        )
                                        newMemberName = ""
                                    }
                                },
                                enabled = newMemberName.isNotBlank(),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("add_member_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = "Tambah anggota")
                            }
                        }
                    }
                }
            }
        }

        // Reminder Notification Settings Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Notifikasi Pengingat Jatuh Tempo", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Pengingat harian otomatis sebelum jadwal servis & tagihan/cicilan tiba.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.remindersEnabled,
                            onCheckedChange = { enabled ->
                                onUpdateReminders(enabled, settings.reminderDays)
                            },
                            modifier = Modifier.testTag("reminder_toggle_switch")
                        )
                    }

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Izin notifikasi belum aktif di perangkat ini.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    },
                                    modifier = Modifier.testTag("request_notif_permission_button")
                                ) {
                                    Text("Izinkan")
                                }
                            }
                        }
                    }

                    Text(
                        text = "Ingatkan pada hari:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(14 to "H-14", 7 to "H-7", 3 to "H-3", 1 to "H-1", 0 to "Hari H").forEach { (day, label) ->
                            val selected = day in settings.reminderDays
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    val updated = if (selected) {
                                        settings.reminderDays - day
                                    } else {
                                        settings.reminderDays + day
                                    }
                                    onUpdateReminders(settings.remindersEnabled, updated)
                                },
                                label = { Text(label) }
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onTriggerTestNotification()
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("test_notification_button")
                    ) {
                        Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Kirim Notifikasi Tes")
                    }
                }
            }
        }

        // Family Backup & Sharing Card (Offline-First Sharing)
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Berbagi Data ke Pasangan / Keluarga", style = MaterialTheme.typography.titleMedium)
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Data tersimpan aman di perangkat ini. Anda dapat membagikan cadangan peralatan, jadwal servis, hutang/tagihan, riwayat bayar, dan anggaran ke ponsel keluarga kapan saja.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                onExportBackup { json ->
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "Cadangan RawatKu - ${settings.householdName}")
                                        putExtra(Intent.EXTRA_TEXT, json)
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Bagikan Cadangan RawatKu"))
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("export_family_backup_button")
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Bagikan Data")
                        }
                        OutlinedButton(
                            onClick = { showImportDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("import_family_backup_button")
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Impor Data")
                        }
                    }
                }
            }
        }
    }

    if (showImportDialog) {
        var jsonInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text("Impor Data Keluarga") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Tempel teks cadangan JSON yang dibagikan dari RawatKu pasangan/keluarga (mendukung cadangan v1 & v2). Data saat ini akan diganti dengan cadangan tersebut.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = jsonInput,
                        onValueChange = { jsonInput = it },
                        placeholder = { Text("{ \"version\": 2, ... }") },
                        minLines = 4,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showImportDialog = false
                        onImportBackup(jsonInput)
                    },
                    enabled = jsonInput.isNotBlank()
                ) {
                    Text("Muat Data")
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) { Text("Batal") }
            }
        )
    }
}
