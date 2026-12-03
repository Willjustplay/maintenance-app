package com.example.reminder

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.domain.AgendaItem
import com.example.domain.BillDebtSummary
import com.example.domain.UpcomingTaskItem
import com.example.domain.formatDueBadge
import com.example.domain.formatRupiah

object ReminderNotificationHelper {
    const val CHANNEL_ID = "rawatku_maintenance_reminders"
    private const val SUMMARY_NOTIFICATION_ID = 4201
    private const val TEST_NOTIFICATION_ID = 4202

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.reminder_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.reminder_channel_desc)
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showDueReminderNotification(
        context: Context,
        dueTasks: List<UpcomingTaskItem>,
        dueBills: List<BillDebtSummary> = emptyList()
    ): Boolean {
        val totalCount = dueTasks.size + dueBills.size
        if (totalCount == 0 || !hasNotificationPermission(context)) return false
        ensureChannel(context)

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            100,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = when {
            totalCount == 1 && dueTasks.size == 1 -> "Pengingat Servis: ${dueTasks.first().equipment.name}"
            totalCount == 1 && dueBills.size == 1 -> "Pengingat Tagihan: ${dueBills.first().bill.title}"
            else -> "$totalCount Jadwal & Tagihan Perlu Perhatian"
        }

        val lines = buildList {
            dueBills.forEach { b ->
                val badge = b.daysRemaining?.let { formatDueBadge(it) } ?: ""
                val amt = if (b.bill.installmentAmount > 0L) " (${formatRupiah(b.bill.installmentAmount)})" else ""
                add("• [Tagihan] ${b.bill.title}$amt — $badge")
            }
            dueTasks.forEach { t ->
                add("• [Servis] ${t.equipment.name} (${t.task.title}) — ${formatDueBadge(t.daysRemaining)}")
            }
        }

        val body = if (totalCount == 1) {
            lines.first().removePrefix("• ")
        } else {
            lines.take(4).joinToString("\n")
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body.lineSequence().firstOrNull() ?: body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(SUMMARY_NOTIFICATION_ID, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun showTestNotification(context: Context, nextAgenda: AgendaItem?): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannel(context)

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            101,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val contentText = when (nextAgenda) {
            is AgendaItem.Maintenance -> {
                val t = nextAgenda.item
                "Jadwal terdekat: ${t.equipment.name} (${t.task.title}) — ${formatDueBadge(t.daysRemaining)}."
            }
            is AgendaItem.BillDebt -> {
                val b = nextAgenda.summary
                val amt = if (b.bill.installmentAmount > 0L) " (${formatRupiah(b.bill.installmentAmount)})" else ""
                "Tagihan terdekat: ${b.bill.title}$amt — ${formatDueBadge(nextAgenda.daysRemaining)}."
            }
            null -> "Notifikasi RawatKu aktif! Pengingat akan dikirim sebelum jadwal servis & tagihan jatuh tempo."
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("RawatKu · Pengingat Aktif")
            .setContentText(contentText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(contentText))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(TEST_NOTIFICATION_ID, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }
}
