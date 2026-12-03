package com.example.calendar

import android.Manifest
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.data.model.BillDebtType
import com.example.domain.BillDebtSummary
import com.example.domain.UpcomingTaskItem
import com.example.domain.formatIntervalLabel
import com.example.domain.formatRupiah
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class DeviceCalendarInfo(
    val id: Long,
    val displayName: String,
    val accountName: String,
    val isPrimary: Boolean
)

data class CalendarSyncResult(
    val syncedTasks: Int,
    val syncedBills: Int,
    val removedCount: Int,
    val failedCount: Int
) {
    val totalSynced: Int get() = syncedTasks + syncedBills
}

object CalendarSyncManager {

    fun hasCalendarPermissions(context: Context): Boolean {
        val readGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CALENDAR
        ) == PackageManager.PERMISSION_GRANTED
        val writeGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.WRITE_CALENDAR
        ) == PackageManager.PERMISSION_GRANTED
        return readGranted && writeGranted
    }

    fun listWritableCalendars(context: Context): List<DeviceCalendarInfo> {
        if (!hasCalendarPermissions(context)) return emptyList()
        val projection = arrayOf(
            CalendarContract.Calendars._ID,
            CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
            CalendarContract.Calendars.ACCOUNT_NAME,
            CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL,
            CalendarContract.Calendars.IS_PRIMARY
        )
        val selection = "${CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL} >= ?"
        val selectionArgs = arrayOf(CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR.toString())

        val result = mutableListOf<DeviceCalendarInfo>()
        runCatching {
            context.contentResolver.query(
                CalendarContract.Calendars.CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                "${CalendarContract.Calendars.IS_PRIMARY} DESC, ${CalendarContract.Calendars.CALENDAR_DISPLAY_NAME} ASC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndex(CalendarContract.Calendars._ID)
                val nameIdx = cursor.getColumnIndex(CalendarContract.Calendars.CALENDAR_DISPLAY_NAME)
                val accIdx = cursor.getColumnIndex(CalendarContract.Calendars.ACCOUNT_NAME)
                val primIdx = cursor.getColumnIndex(CalendarContract.Calendars.IS_PRIMARY)
                while (cursor.moveToNext()) {
                    val id = if (idIdx >= 0) cursor.getLong(idIdx) else continue
                    val name = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty() else ""
                    val account = if (accIdx >= 0) cursor.getString(accIdx).orEmpty() else ""
                    val isPrimary = if (primIdx >= 0) cursor.getInt(primIdx) == 1 else false
                    result.add(
                        DeviceCalendarInfo(
                            id = id,
                            displayName = name.ifBlank { account.ifBlank { "Kalender #$id" } },
                            accountName = account,
                            isPrimary = isPrimary
                        )
                    )
                }
            }
        }
        return result
    }

    fun buildAddTaskToCalendarIntent(item: UpcomingTaskItem): Intent {
        val (startMillis, endMillis) = morningEventWindow(item.task.nextDueDateMillis)
        val title = "[RawatKu] ${item.equipment.name}: ${item.task.title}"
        val description = buildTaskDescription(item)
        val rrule = buildTaskRRule(item.task.intervalDays)

        return Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, title)
            putExtra(CalendarContract.Events.DESCRIPTION, description)
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMillis)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMillis)
            if (rrule != null) {
                putExtra(CalendarContract.Events.RRULE, rrule)
            }
            if (item.equipment.brandOrLocation.isNotBlank()) {
                putExtra(CalendarContract.Events.EVENT_LOCATION, item.equipment.brandOrLocation)
            }
        }
    }

    fun buildAddBillToCalendarIntent(summary: BillDebtSummary): Intent {
        val dueMillis = summary.bill.nextDueDateMillis ?: System.currentTimeMillis()
        val (startMillis, endMillis) = morningEventWindow(dueMillis)
        val nextNum = summary.totalPaidCount + 1
        val suffix = when {
            summary.type == BillDebtType.INSTALLMENT && summary.bill.totalInstallments != null ->
                " (ke-$nextNum/${summary.bill.totalInstallments})"
            else -> ""
        }
        val title = "[RawatKu] Bayar ${summary.bill.title}$suffix"
        val description = buildBillDescription(summary)
        val rrule = buildBillRRule(summary)

        return Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, title)
            putExtra(CalendarContract.Events.DESCRIPTION, description)
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMillis)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMillis)
            if (rrule != null) {
                putExtra(CalendarContract.Events.RRULE, rrule)
            }
            if (summary.bill.creditorOrProvider.isNotBlank()) {
                putExtra(CalendarContract.Events.EVENT_LOCATION, summary.bill.creditorOrProvider)
            }
        }
    }

    fun upsertTaskEvent(
        context: Context,
        calendarId: Long,
        item: UpcomingTaskItem
    ): Long? {
        if (!hasCalendarPermissions(context)) return null
        val (startMillis, endMillis) = morningEventWindow(item.task.nextDueDateMillis)
        val title = "[RawatKu] ${item.equipment.name}: ${item.task.title}"
        val description = buildTaskDescription(item)
        val rrule = buildTaskRRule(item.task.intervalDays)
        return upsertEventInternal(
            context = context,
            calendarId = calendarId,
            existingEventId = item.task.calendarEventId,
            title = title,
            description = description,
            location = item.equipment.brandOrLocation,
            startMillis = startMillis,
            endMillis = endMillis,
            rrule = rrule,
            reminderDaysBefore = item.task.reminderDaysBefore
        )
    }

    fun upsertBillEvent(
        context: Context,
        calendarId: Long,
        summary: BillDebtSummary
    ): Long? {
        if (!hasCalendarPermissions(context)) return null
        val existingId = summary.bill.calendarEventId
        val dueMillis = summary.bill.nextDueDateMillis
        if (summary.isPaidOff || dueMillis == null) {
            if (existingId != null) deleteEvent(context, existingId)
            return null
        }

        val (startMillis, endMillis) = morningEventWindow(dueMillis)
        val nextNum = summary.totalPaidCount + 1
        val suffix = if (summary.type == BillDebtType.INSTALLMENT && summary.bill.totalInstallments != null) {
            " (ke-$nextNum/${summary.bill.totalInstallments})"
        } else {
            ""
        }
        val title = "[RawatKu] Bayar ${summary.bill.title}$suffix"
        val description = buildBillDescription(summary)
        val rrule = buildBillRRule(summary)

        return upsertEventInternal(
            context = context,
            calendarId = calendarId,
            existingEventId = existingId,
            title = title,
            description = description,
            location = summary.bill.creditorOrProvider,
            startMillis = startMillis,
            endMillis = endMillis,
            rrule = rrule,
            reminderDaysBefore = summary.bill.reminderDaysBefore
        )
    }

    fun deleteEvent(context: Context, eventId: Long): Boolean {
        if (!hasCalendarPermissions(context)) return false
        return runCatching {
            val uri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, eventId)
            context.contentResolver.delete(uri, null, null) > 0
        }.getOrDefault(false)
    }

    suspend fun syncAllSchedules(
        context: Context,
        calendarId: Long,
        tasks: List<UpcomingTaskItem>,
        bills: List<BillDebtSummary>,
        onTaskEventIdUpdated: suspend (taskId: Long, eventId: Long?) -> Unit,
        onBillEventIdUpdated: suspend (billId: Long, eventId: Long?) -> Unit
    ): CalendarSyncResult {
        var syncedTasks = 0
        var syncedBills = 0
        var removedCount = 0
        var failedCount = 0

        tasks.forEach { item ->
            val newId = upsertTaskEvent(context, calendarId, item)
            if (newId != null) {
                syncedTasks++
                if (newId != item.task.calendarEventId) {
                    onTaskEventIdUpdated(item.task.id, newId)
                }
            } else {
                failedCount++
            }
        }

        bills.forEach { summary ->
            if (summary.isPaidOff || summary.bill.nextDueDateMillis == null) {
                if (summary.bill.calendarEventId != null) {
                    deleteEvent(context, summary.bill.calendarEventId)
                    onBillEventIdUpdated(summary.bill.id, null)
                    removedCount++
                }
            } else {
                val newId = upsertBillEvent(context, calendarId, summary)
                if (newId != null) {
                    syncedBills++
                    if (newId != summary.bill.calendarEventId) {
                        onBillEventIdUpdated(summary.bill.id, newId)
                    }
                } else {
                    failedCount++
                }
            }
        }

        return CalendarSyncResult(
            syncedTasks = syncedTasks,
            syncedBills = syncedBills,
            removedCount = removedCount,
            failedCount = failedCount
        )
    }

    fun generateIcsContent(
        householdName: String,
        tasks: List<UpcomingTaskItem>,
        bills: List<BillDebtSummary>,
        nowMillis: Long = System.currentTimeMillis()
    ): String {
        val dtStamp = formatIcsUtcTimestamp(nowMillis)
        val sb = StringBuilder()
        sb.append("BEGIN:VCALENDAR\r\n")
        sb.append("VERSION:2.0\r\n")
        sb.append("PRODID:-//RawatKu//Jadwal Perawatan & Tagihan//ID\r\n")
        sb.append("CALSCALE:GREGORIAN\r\n")
        sb.append("X-WR-CALNAME:${escapeIcsText("RawatKu - $householdName")}\r\n")

        tasks.forEach { item ->
            val (start, end) = morningEventWindow(item.task.nextDueDateMillis)
            val title = "[RawatKu] ${item.equipment.name}: ${item.task.title}"
            val desc = buildTaskDescription(item)
            val rrule = buildTaskRRule(item.task.intervalDays)
            appendIcsEvent(
                sb = sb,
                uid = "rawatku-task-${item.task.id}@rawatku.local",
                dtStamp = dtStamp,
                startMillis = start,
                endMillis = end,
                summary = title,
                description = desc,
                location = item.equipment.brandOrLocation,
                rrule = rrule,
                reminderDaysBefore = item.task.reminderDaysBefore
            )
        }

        bills.filter { !it.isPaidOff && it.bill.nextDueDateMillis != null }.forEach { summary ->
            val dueMillis = summary.bill.nextDueDateMillis ?: return@forEach
            val (start, end) = morningEventWindow(dueMillis)
            val nextNum = summary.totalPaidCount + 1
            val suffix = if (summary.type == BillDebtType.INSTALLMENT && summary.bill.totalInstallments != null) {
                " (ke-$nextNum/${summary.bill.totalInstallments})"
            } else {
                ""
            }
            val title = "[RawatKu] Bayar ${summary.bill.title}$suffix"
            val desc = buildBillDescription(summary)
            val rrule = buildBillRRule(summary)
            appendIcsEvent(
                sb = sb,
                uid = "rawatku-bill-${summary.bill.id}@rawatku.local",
                dtStamp = dtStamp,
                startMillis = start,
                endMillis = end,
                summary = title,
                description = desc,
                location = summary.bill.creditorOrProvider,
                rrule = rrule,
                reminderDaysBefore = summary.bill.reminderDaysBefore
            )
        }

        sb.append("END:VCALENDAR\r\n")
        return sb.toString()
    }

    fun createIcsShareIntent(
        context: Context,
        householdName: String,
        icsContent: String
    ): Intent? {
        return runCatching {
            val dir = File(context.cacheDir, "calendar").apply { mkdirs() }
            val safeName = householdName.lowercase(Locale.US)
                .replace(Regex("[^a-z0-9]+"), "_")
                .trim('_')
                .ifBlank { "rumah" }
            val file = File(dir, "rawatku_jadwal_${safeName}.ics")
            file.writeText(icsContent, Charsets.UTF_8)
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            Intent(Intent.ACTION_SEND).apply {
                type = "text/calendar"
                putExtra(Intent.EXTRA_SUBJECT, "Jadwal RawatKu - $householdName")
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }.getOrNull()
    }

    private fun upsertEventInternal(
        context: Context,
        calendarId: Long,
        existingEventId: Long?,
        title: String,
        description: String,
        location: String,
        startMillis: Long,
        endMillis: Long,
        rrule: String?,
        reminderDaysBefore: Int
    ): Long? {
        val tzId = TimeZone.getDefault().id
        val values = ContentValues().apply {
            put(CalendarContract.Events.CALENDAR_ID, calendarId)
            put(CalendarContract.Events.TITLE, title)
            put(CalendarContract.Events.DESCRIPTION, description)
            put(CalendarContract.Events.EVENT_LOCATION, location)
            put(CalendarContract.Events.DTSTART, startMillis)
            put(CalendarContract.Events.EVENT_TIMEZONE, tzId)
            if (rrule != null) {
                put(CalendarContract.Events.RRULE, rrule)
                put(CalendarContract.Events.DURATION, "PT1H")
                putNull(CalendarContract.Events.DTEND)
            } else {
                put(CalendarContract.Events.DTEND, endMillis)
                putNull(CalendarContract.Events.RRULE)
                putNull(CalendarContract.Events.DURATION)
            }
            put(CalendarContract.Events.HAS_ALARM, 1)
        }

        val resolver = context.contentResolver
        if (existingEventId != null) {
            val updated = runCatching {
                val eventUri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, existingEventId)
                resolver.update(eventUri, values, null, null)
            }.getOrDefault(0)
            if (updated > 0) {
                replaceReminder(context, existingEventId, reminderDaysBefore)
                return existingEventId
            }
        }

        val insertedId = runCatching {
            val uri = resolver.insert(CalendarContract.Events.CONTENT_URI, values)
            uri?.lastPathSegment?.toLongOrNull()
        }.getOrNull() ?: return null

        replaceReminder(context, insertedId, reminderDaysBefore)
        return insertedId
    }

    private fun replaceReminder(context: Context, eventId: Long, reminderDaysBefore: Int) {
        runCatching {
            context.contentResolver.delete(
                CalendarContract.Reminders.CONTENT_URI,
                "${CalendarContract.Reminders.EVENT_ID} = ?",
                arrayOf(eventId.toString())
            )
            val minutes = (reminderDaysBefore.coerceIn(0, 30) * 24 * 60).coerceAtLeast(30)
            val remValues = ContentValues().apply {
                put(CalendarContract.Reminders.EVENT_ID, eventId)
                put(CalendarContract.Reminders.MINUTES, minutes)
                put(CalendarContract.Reminders.METHOD, CalendarContract.Reminders.METHOD_ALERT)
            }
            context.contentResolver.insert(CalendarContract.Reminders.CONTENT_URI, remValues)
        }
    }

    private fun morningEventWindow(dueDateMillis: Long): Pair<Long, Long> {
        val cal = Calendar.getInstance().apply {
            timeInMillis = dueDateMillis
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val start = cal.timeInMillis
        val end = start + 60 * 60 * 1000L
        return start to end
    }

    private fun buildTaskDescription(item: UpcomingTaskItem): String = buildString {
        appendLine("Jadwal Perawatan RawatKu")
        appendLine("Alat: ${item.equipment.name} (${item.category.labelId})")
        appendLine("Pekerjaan: ${item.task.title}")
        appendLine("Siklus: ${formatIntervalLabel(item.task.intervalDays, item.task.intervalKm)}")
        if (item.task.estimatedCost > 0L) {
            appendLine("Estimasi Biaya: ${formatRupiah(item.task.estimatedCost)}")
        }
        if (item.task.notes.isNotBlank()) {
            appendLine("Catatan: ${item.task.notes}")
        }
    }.trim()

    private fun buildBillDescription(summary: BillDebtSummary): String = buildString {
        appendLine("Pengingat ${summary.type.labelId} - RawatKu")
        if (summary.bill.creditorOrProvider.isNotBlank()) {
            appendLine("Pihak/Penyedia: ${summary.bill.creditorOrProvider}")
        }
        if (summary.bill.installmentAmount > 0L) {
            appendLine("Nominal per bayar: ${formatRupiah(summary.bill.installmentAmount)}")
        }
        val countLabel = if (summary.bill.totalInstallments != null) {
            "${summary.totalPaidCount}/${summary.bill.totalInstallments} kali"
        } else {
            "${summary.totalPaidCount} kali"
        }
        appendLine("Sudah dibayar: ${formatRupiah(summary.totalPaidAmount)} ($countLabel)")
        if (summary.remainingAmount != null) {
            appendLine("Sisa: ${formatRupiah(summary.remainingAmount)}")
        }
        if (summary.linkedEquipment != null) {
            appendLine("Terkait alat: ${summary.linkedEquipment.name}")
        }
        if (summary.bill.notes.isNotBlank()) {
            appendLine("Catatan: ${summary.bill.notes}")
        }
    }.trim()

    private fun buildTaskRRule(intervalDays: Int): String? {
        if (intervalDays <= 0) return null
        return when {
            intervalDays % 365 == 0 -> "FREQ=YEARLY;INTERVAL=${(intervalDays / 365).coerceAtLeast(1)}"
            intervalDays % 30 == 0 -> "FREQ=MONTHLY;INTERVAL=${(intervalDays / 30).coerceAtLeast(1)}"
            else -> "FREQ=DAILY;INTERVAL=$intervalDays"
        }
    }

    private fun buildBillRRule(summary: BillDebtSummary): String? {
        val intervalMonths = summary.bill.intervalMonths
        if (intervalMonths <= 0) return null
        val freqPart = if (intervalMonths == 12) {
            "FREQ=YEARLY"
        } else {
            "FREQ=MONTHLY;INTERVAL=$intervalMonths"
        }
        val remaining = summary.remainingInstallments
        return if (remaining != null && remaining > 0) {
            "$freqPart;COUNT=$remaining"
        } else {
            freqPart
        }
    }

    private fun appendIcsEvent(
        sb: StringBuilder,
        uid: String,
        dtStamp: String,
        startMillis: Long,
        endMillis: Long,
        summary: String,
        description: String,
        location: String,
        rrule: String?,
        reminderDaysBefore: Int
    ) {
        sb.append("BEGIN:VEVENT\r\n")
        sb.append("UID:$uid\r\n")
        sb.append("DTSTAMP:$dtStamp\r\n")
        sb.append("DTSTART:${formatIcsUtcTimestamp(startMillis)}\r\n")
        sb.append("DTEND:${formatIcsUtcTimestamp(endMillis)}\r\n")
        sb.append("SUMMARY:${escapeIcsText(summary)}\r\n")
        sb.append("DESCRIPTION:${escapeIcsText(description)}\r\n")
        if (location.isNotBlank()) {
            sb.append("LOCATION:${escapeIcsText(location)}\r\n")
        }
        if (rrule != null) {
            sb.append("RRULE:$rrule\r\n")
        }
        val triggerDays = reminderDaysBefore.coerceIn(0, 30)
        sb.append("BEGIN:VALARM\r\n")
        sb.append("ACTION:DISPLAY\r\n")
        sb.append("DESCRIPTION:${escapeIcsText(summary)}\r\n")
        if (triggerDays > 0) {
            sb.append("TRIGGER:-P${triggerDays}D\r\n")
        } else {
            sb.append("TRIGGER:-PT30M\r\n")
        }
        sb.append("END:VALARM\r\n")
        sb.append("END:VEVENT\r\n")
    }

    private fun formatIcsUtcTimestamp(millis: Long): String {
        val sdf = SimpleDateFormat("yyyyMMdd'T'HHmmss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return sdf.format(Date(millis))
    }

    private fun escapeIcsText(raw: String): String = raw
        .replace("\\", "\\\\")
        .replace(";", "\\;")
        .replace(",", "\\,")
        .replace("\r\n", "\\n")
        .replace("\n", "\\n")
}
