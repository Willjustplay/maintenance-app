package com.example.domain

import com.example.data.model.EquipmentCategory
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

private val IndonesianLocale = Locale("in", "ID")

const val DAY_MILLIS = 86_400_000L

enum class TaskUrgency {
    OVERDUE,
    DUE_SOON,
    UPCOMING
}

fun formatRupiah(amount: Long): String {
    val formatter = NumberFormat.getNumberInstance(IndonesianLocale)
    val prefix = if (amount < 0) "-Rp " else "Rp "
    return prefix + formatter.format(abs(amount))
}

fun formatRupiahCompact(amount: Long): String {
    val absVal = abs(amount)
    val sign = if (amount < 0) "-" else ""
    return when {
        absVal >= 1_000_000L -> {
            val jt = absVal / 1_000_000.0
            val formatted = if (absVal % 1_000_000L == 0L) {
                "${absVal / 1_000_000L}"
            } else {
                String.format(IndonesianLocale, "%.1f", jt)
            }
            "${sign}Rp${formatted}jt"
        }
        absVal >= 1_000L -> "${sign}Rp${absVal / 1_000L}rb"
        else -> "${sign}Rp$absVal"
    }
}

fun formatKm(km: Int): String {
    val formatter = NumberFormat.getNumberInstance(IndonesianLocale)
    return "${formatter.format(km)} km"
}

fun formatDateShort(millis: Long): String {
    val sdf = SimpleDateFormat("d MMM yyyy", IndonesianLocale)
    return sdf.format(Date(millis))
}

fun formatDateFull(millis: Long): String {
    val sdf = SimpleDateFormat("EEEE, d MMMM yyyy", IndonesianLocale)
    return sdf.format(Date(millis))
}

fun yearMonthFromMillis(millis: Long): String {
    val cal = Calendar.getInstance().apply { timeInMillis = millis }
    val year = cal.get(Calendar.YEAR)
    val month = cal.get(Calendar.MONTH) + 1
    return String.format(Locale.US, "%04d-%02d", year, month)
}

fun currentYearMonth(): String = yearMonthFromMillis(System.currentTimeMillis())

fun shiftYearMonth(yearMonth: String, deltaMonths: Int): String {
    val parts = yearMonth.split("-")
    val year = parts.getOrNull(0)?.toIntOrNull() ?: Calendar.getInstance().get(Calendar.YEAR)
    val month = (parts.getOrNull(1)?.toIntOrNull() ?: (Calendar.getInstance().get(Calendar.MONTH) + 1)) - 1
    val cal = Calendar.getInstance().apply {
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, month)
        set(Calendar.DAY_OF_MONTH, 1)
        add(Calendar.MONTH, deltaMonths)
    }
    return String.format(Locale.US, "%04d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
}

fun formatYearMonthDisplay(yearMonth: String): String {
    val parts = yearMonth.split("-")
    val year = parts.getOrNull(0)?.toIntOrNull() ?: return yearMonth
    val month = (parts.getOrNull(1)?.toIntOrNull() ?: 1) - 1
    val cal = Calendar.getInstance().apply {
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, month.coerceIn(0, 11))
        set(Calendar.DAY_OF_MONTH, 1)
    }
    val sdf = SimpleDateFormat("MMMM yyyy", IndonesianLocale)
    return sdf.format(cal.time).replaceFirstChar { it.titlecase(IndonesianLocale) }
}

fun formatYearMonthShortLabel(yearMonth: String): String {
    val parts = yearMonth.split("-")
    val year = parts.getOrNull(0)?.toIntOrNull() ?: return yearMonth
    val month = (parts.getOrNull(1)?.toIntOrNull() ?: 1) - 1
    val cal = Calendar.getInstance().apply {
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, month.coerceIn(0, 11))
        set(Calendar.DAY_OF_MONTH, 1)
    }
    val sdf = SimpleDateFormat("MMM", IndonesianLocale)
    return sdf.format(cal.time).replaceFirstChar { it.titlecase(IndonesianLocale) }
}

fun startOfDayMillis(millis: Long): Long {
    val cal = Calendar.getInstance().apply {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return cal.timeInMillis
}

fun daysUntilDue(nextDueMillis: Long, nowMillis: Long = System.currentTimeMillis()): Int {
    val diff = startOfDayMillis(nextDueMillis) - startOfDayMillis(nowMillis)
    return (diff / DAY_MILLIS).toInt()
}

fun urgencyForDays(daysRemaining: Int): TaskUrgency = when {
    daysRemaining < 0 -> TaskUrgency.OVERDUE
    daysRemaining <= 7 -> TaskUrgency.DUE_SOON
    else -> TaskUrgency.UPCOMING
}

fun formatDueBadge(daysRemaining: Int): String = when {
    daysRemaining < 0 -> "Terlambat ${abs(daysRemaining)} hari"
    daysRemaining == 0 -> "Jatuh tempo hari ini"
    daysRemaining == 1 -> "Besok"
    daysRemaining <= 30 -> "$daysRemaining hari lagi"
    else -> {
        val months = daysRemaining / 30
        "$months bulan lagi"
    }
}

fun formatIntervalLabel(intervalDays: Int, intervalKm: Int?): String {
    val timePart = when {
        intervalDays % 365 == 0 -> "Tiap ${intervalDays / 365} tahun"
        intervalDays % 30 == 0 -> "Tiap ${intervalDays / 30} bulan"
        intervalDays % 7 == 0 -> "Tiap ${intervalDays / 7} minggu"
        else -> "Tiap $intervalDays hari"
    }
    return if (intervalKm != null && intervalKm > 0) {
        "$timePart / ${formatKm(intervalKm)}"
    } else {
        timePart
    }
}

fun buildShareableMonthlyReportText(
    householdName: String,
    summary: MonthlyReportSummary
): String {
    val sb = StringBuilder()
    sb.appendLine("Laporan Perawatan $householdName")
    sb.appendLine("Periode: ${summary.monthDisplayName}")
    sb.appendLine("------------------------------")
    sb.appendLine("Total Biaya: ${formatRupiah(summary.totalSpent)}")
    sb.appendLine("Target Anggaran: ${formatRupiah(summary.totalBudget)}")
    if (summary.remaining >= 0) {
        sb.appendLine("Sisa Anggaran: ${formatRupiah(summary.remaining)}")
    } else {
        sb.appendLine("Melebihi Anggaran: ${formatRupiah(abs(summary.remaining))}")
    }
    sb.appendLine()
    sb.appendLine("Rincian per Kategori:")
    summary.categoryStatuses.forEach { cat ->
        if (cat.spent > 0 || cat.budget > 0) {
            val pct = if (cat.budget > 0) "${(cat.ratio * 100).toInt()}%" else "-"
            sb.appendLine("- ${cat.category.labelId}: ${formatRupiah(cat.spent)} / ${formatRupiah(cat.budget)} ($pct)")
        }
    }
    if (summary.monthLogs.isNotEmpty()) {
        sb.appendLine()
        sb.appendLine("Daftar Servis (${summary.monthLogs.size}):")
        summary.monthLogs.forEach { log ->
            val kmInfo = log.odometerKm?.let { " | ${formatKm(it)}" } ?: ""
            sb.appendLine("• ${formatDateShort(log.serviceDateMillis)} - ${log.equipmentName} (${log.taskTitle}): ${formatRupiah(log.cost)}$kmInfo [${log.performedByName}]")
        }
    }
    sb.appendLine()
    sb.appendLine("Dibuat dari RawatKu")
    return sb.toString()
}

fun defaultCategoryBudgets(): Map<EquipmentCategory, Long> =
    EquipmentCategory.entries.associateWith { it.defaultBudgetRp }
