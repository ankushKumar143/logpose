package com.logpose.app.notification

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

data class RechargeReminderUpdate(
    val expiryAt: Long?,
    val validityDays: Int?
)

internal object RechargeReminderParser {
    private val rechargeWord = Regex("\\b(?:recharg(?:e|ed|ing)|top[ -]?up|prepaid)\\b", RegexOption.IGNORE_CASE)
    private val failedRecharge = Regex("\\b(?:failed|unsuccessful|pending|processing|cancelled|canceled)\\b", RegexOption.IGNORE_CASE)
    private val completedRecharge = Regex(
        "\\b(?:recharg(?:e|ed)|top[ -]?up|prepaid)\\b.{0,120}\\b(?:successful(?:ly)?|success|completed|activated|done|validity|expires?)\\b|\\b(?:successful(?:ly)?|completed|activated|done)\\b.{0,120}\\b(?:recharg(?:e|ed)|top[ -]?up|prepaid)\\b",
        RegexOption.IGNORE_CASE
    )
    private val validityDaysPattern = Regex("\\b(?:validity|valid\\s+for|plan\\s+valid(?:ity)?|benefits\\s+valid\\s+for|for)\\s*[:\\-]?\\s*(\\d{1,3})\\s*(?:days?|d)\\b", RegexOption.IGNORE_CASE)
    private val expiryDatePattern = Regex(
        "(?:expires?(?:\\s+on)?|expiry(?:\\s+date)?|valid(?:ity)?\\s*(?:till|until|upto|up\\s+to|through)|plan\\s+valid\\s*(?:till|until))\\D{0,12}((?:\\d{1,2}[/-]\\d{1,2}[/-]\\d{2,4})|(?:\\d{1,2}[-\\s][A-Za-z]{3,9}[-\\s,]*\\d{2,4})|(?:[A-Za-z]{3,9}\\s+\\d{1,2},?\\s+\\d{2,4}))",
        RegexOption.IGNORE_CASE
    )

    fun parse(content: String): RechargeReminderUpdate? {
        if (!rechargeWord.containsMatchIn(content) || failedRecharge.containsMatchIn(content)) return null
        val validity = validityDaysPattern.find(content)?.groupValues?.getOrNull(1)?.toIntOrNull()?.takeIf { it in 1..365 }
        val expiry = expiryDatePattern.find(content)?.groupValues?.getOrNull(1)?.let(::parseDate)
        if (!completedRecharge.containsMatchIn(content) && validity == null && expiry == null) return null
        return RechargeReminderUpdate(expiryAt = expiry, validityDays = validity)
    }

    private fun parseDate(value: String): Long? {
        val formats = listOf(
            "d/M/yyyy", "dd/MM/yyyy", "d-M-yyyy", "dd-MM-yyyy", "yyyy-MM-dd",
            "d/M/yy", "dd/MM/yy", "d-M-yy", "dd-MM-yy",
            "d-MMM-yyyy", "dd-MMM-yyyy", "d MMM yyyy", "dd MMM yyyy",
            "d-MMM-yy", "dd-MMM-yy", "d MMM yy", "dd MMM yy",
            "MMM d yyyy", "MMMM d yyyy", "MMM d, yyyy", "MMMM d, yyyy"
        )
        for (format in formats) {
            val parser = SimpleDateFormat(format, Locale.ENGLISH).apply {
                isLenient = false
                timeZone = TimeZone.getDefault()
            }
            val parsed = runCatching { parser.parse(value) }.getOrNull() ?: continue
            return Calendar.getInstance().apply {
                timeInMillis = parsed.time
                set(Calendar.HOUR_OF_DAY, 12)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        }
        return null
    }
}
