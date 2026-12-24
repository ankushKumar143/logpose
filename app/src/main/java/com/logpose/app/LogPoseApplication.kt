package com.logpose.app

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.logpose.app.notification.FinanceReminderWorker
import com.logpose.app.notification.NotificationSources
import java.util.concurrent.TimeUnit

@HiltAndroidApp
class LogPoseApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        NotificationSources.enableAutomaticSourcesOnUpgrade(this)
        val request = PeriodicWorkRequestBuilder<FinanceReminderWorker>(24, TimeUnit.HOURS).build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork("logpose-finance-reminders", ExistingPeriodicWorkPolicy.KEEP, request)
    }
}
