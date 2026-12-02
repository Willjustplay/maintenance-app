package com.example.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.RawatKuDatabase
import com.example.domain.BudgetAnalytics
import com.example.domain.HouseholdConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MaintenanceReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dao = RawatKuDatabase.getInstance(context).rawatKuDao()
                val config = HouseholdConfig.fromEntity(dao.getSettingsOnce())
                if (!config.remindersEnabled) return@launch

                val equipment = dao.getAllEquipmentOnce()
                val tasks = dao.getAllTasksOnce()
                val upcoming = BudgetAnalytics.buildUpcomingTasks(equipment, tasks)
                val maxLeadDays = config.reminderDays.maxOrNull() ?: 7

                val dueToNotify = upcoming.filter { item ->
                    item.daysRemaining <= 0 ||
                        item.daysRemaining in config.reminderDays ||
                        item.daysRemaining <= item.task.reminderDaysBefore.coerceAtMost(maxLeadDays)
                }
                if (dueToNotify.isNotEmpty()) {
                    ReminderNotificationHelper.showDueReminderNotification(context, dueToNotify)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class ReminderBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val dao = RawatKuDatabase.getInstance(context).rawatKuDao()
                    val config = HouseholdConfig.fromEntity(dao.getSettingsOnce())
                    ReminderScheduler.scheduleDailyReminderCheck(context, config.remindersEnabled)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
