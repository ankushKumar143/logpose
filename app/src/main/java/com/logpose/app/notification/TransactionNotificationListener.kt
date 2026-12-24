package com.logpose.app.notification

import android.app.Notification
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import com.logpose.app.data.AccountBalanceStore
import com.logpose.app.data.TransactionRepository
import com.logpose.app.data.local.LogPoseDatabase
import com.logpose.app.di.DatabaseModule
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@AndroidEntryPoint
class TransactionNotificationListener : NotificationListenerService() {
    @Inject lateinit var repository: TransactionRepository
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val preferences = getSharedPreferences("detection", MODE_PRIVATE)
        if (!preferences.getBoolean("enabled", false)) return
        val monitored = preferences.getStringSet("packages", emptySet()).orEmpty()
        if (sbn.packageName !in monitored) return
        val extras = sbn.notification.extras ?: return
        val title = sequenceOf(NotificationCompat.EXTRA_TITLE, Notification.EXTRA_TITLE_BIG)
            .mapNotNull { extras.getCharSequence(it)?.toString()?.takeIf(String::isNotBlank) }.firstOrNull().orEmpty()
        val isSmsSource = NotificationSources.apps.any { (label, packageName) -> label.contains("SMS") && packageName == sbn.packageName }
        val fields = buildList {
            listOf(NotificationCompat.EXTRA_BIG_TEXT, NotificationCompat.EXTRA_TEXT, Notification.EXTRA_SUB_TEXT,
                Notification.EXTRA_SUMMARY_TEXT, Notification.EXTRA_INFO_TEXT).forEach { key ->
                extras.getCharSequence(key)?.toString()?.takeIf(String::isNotBlank)?.let(::add)
            }
            @Suppress("DEPRECATION")
            extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)?.forEach { line -> line?.toString()?.takeIf(String::isNotBlank)?.let(::add) }
            if (android.os.Build.VERSION.SDK_INT >= 24) {
                @Suppress("DEPRECATION")
                listOf(Notification.EXTRA_MESSAGES, Notification.EXTRA_HISTORIC_MESSAGES).forEach { key ->
                    extras.getParcelableArray(key)?.forEach { parcel ->
                        when (parcel) {
                            is Bundle -> parcel.getCharSequence("text")?.toString()?.takeIf(String::isNotBlank)?.let(::add)
                            is Notification.MessagingStyle.Message -> parcel.text?.toString()?.takeIf(String::isNotBlank)?.let(::add)
                        }
                    }
                }
            }
            sbn.notification.tickerText?.toString()?.takeIf(String::isNotBlank)?.let(::add)
        }.distinct().joinToString(" ")
        val rechargeUpdate = RechargeReminderParser.parse("$title $fields")
        if (isSmsSource && !NotificationSources.matchesBankSender(preferences.getString("bank_sender", "").orEmpty(), title) && rechargeUpdate == null) return
        // Notification contents are parsed locally and are never logged.
        AccountBalanceParser.parsePaise("$title $fields")?.let { balance ->
            AccountBalanceStore.save(applicationContext, balance, sbn.postTime, title.ifBlank { sbn.packageName })
        }
        val transaction = NotificationParser.parse(
            title = title,
            text = fields,
            packageName = sbn.packageName,
            postedAt = sbn.postTime,
            requireCompletedDirection = isSmsSource
        )
        if (transaction == null && rechargeUpdate == null) return
        serviceScope.launch {
            rechargeUpdate?.let { repository.updateRechargeReminderFromNotification(it, sbn.postTime) }
            transaction?.let { repository.addIfNotDuplicate(it) }
        }
    }
}
