package com.logpose.app.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.room.Room
import com.logpose.app.MainActivity
import com.logpose.app.data.local.LogPoseDatabase
import com.logpose.app.di.DatabaseModule
import java.util.Calendar

class FinanceReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = runCatching {
        val preferences = applicationContext.getSharedPreferences("detection", Context.MODE_PRIVATE)
        if (!preferences.getBoolean("reminders_enabled", false)) return Result.success()
        val database = Room.databaseBuilder(applicationContext, LogPoseDatabase::class.java, "logpose.db")
            .addMigrations(DatabaseModule.MIGRATION_1_2, DatabaseModule.MIGRATION_2_3, DatabaseModule.MIGRATION_3_4, DatabaseModule.MIGRATION_4_5).build()
        try {
            val dao = database.transactionDao()
            val now = System.currentTimeMillis()
            val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (Build.VERSION.SDK_INT >= 26) manager.createNotificationChannel(NotificationChannel("logpose_finance", "LogPose reminders", NotificationManager.IMPORTANCE_DEFAULT))
            val openApp = PendingIntent.getActivity(applicationContext, 0, Intent(applicationContext, MainActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            if (preferences.getBoolean("reminders_recurring", true)) dao.enabledRecurring().filter { it.nextDueAt <= now && (now - it.lastReminderAt) > 20 * 60 * 60 * 1000L }.forEach { item ->
                val title = if (item.type.name == "INCOME") "Expected income" else "Upcoming payment"
                val body = "${item.name} is due · ${formatMoney(item.amountPaise)}"
                manager.notify(item.id.toInt(), NotificationCompat.Builder(applicationContext, "logpose_finance")
                    .setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle(title).setContentText(body)
                    .setContentIntent(openApp).setAutoCancel(true).build())
                dao.setReminderAt(item.id, now)
            }
            val dayStart = Calendar.getInstance().apply { set(Calendar.DAY_OF_MONTH, 1); set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }
            val from = dayStart.timeInMillis
            dayStart.add(Calendar.MONTH, 1)
            val expenses = dao.expensesBetween(from, dayStart.timeInMillis)
            val budgets = dao.allBudgets()
            if (preferences.getBoolean("reminders_budget", true)) budgets.forEach { budget ->
                val used = expenses.filter { budget.category.isBlank() || it.category.equals(budget.category, true) }.sumOf { it.amountPaise }
                val configuredThreshold = preferences.getInt("budget_threshold_percent", 80).coerceIn(50, 90)
                val threshold = if (used >= budget.limitPaise) 100L else if (used >= budget.limitPaise * configuredThreshold / 100) configuredThreshold.toLong() else 0L
                val alertKey = "budget_${budget.id}_$threshold"
                val today = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis
                if (threshold > 0 && preferences.getLong(alertKey, -1L) != today) {
                    val title = if (threshold == 100L) "Spending limit reached" else "Getting close to your limit"
                    manager.notify(100000 + budget.id.toInt(), NotificationCompat.Builder(applicationContext, "logpose_finance")
                        .setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle(title)
                        .setContentText("${budget.name}: ${formatMoney(used)} of ${formatMoney(budget.limitPaise)}")
                        .setContentIntent(openApp).setAutoCancel(true).build())
                    preferences.edit().putLong(alertKey, today).apply()
                }
            }
        } finally { database.close() }
        Result.success()
    }.getOrElse { Result.retry() }

    private fun formatMoney(paise: Long) = java.text.NumberFormat.getCurrencyInstance(java.util.Locale("en", "IN"))
        .format(java.math.BigDecimal.valueOf(paise, 2))
}
