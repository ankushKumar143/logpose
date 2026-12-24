package com.logpose.app.notification

import com.logpose.app.data.local.TransactionEntity
import com.logpose.app.data.local.TransactionType

internal object NotificationParser {
    private val amountPattern = Regex("(?:₹\\s*|INR\\s*|Rs\\.?\\s*)([0-9][0-9,]*(?:\\.[0-9]{1,2})?)|\\b(?:amount|amt|transaction amount)\\s*[:=-]?\\s*(?:₹\\s*|INR\\s*|Rs\\.?\\s*)?([0-9][0-9,]*(?:\\.[0-9]{1,2})?)", RegexOption.IGNORE_CASE)
    private val debitPattern = Regex("\\b(debited|debit|paid|sent|money sent|purchase|spent|withdrawn|transferred|withdrawal|payment successful|paid successfully)\\b", RegexOption.IGNORE_CASE)
    private val creditPattern = Regex("\\b(credited|credit|received|money received|refund|deposited|cashback)\\b", RegexOption.IGNORE_CASE)
    private val completedDebitPattern = Regex("\\b(debited|withdrawn|deducted|transferred|sent|paid|spent)\\b", RegexOption.IGNORE_CASE)
    private val completedCreditPattern = Regex("\\b(credited|received|deposited|refunded|cashback received)\\b", RegexOption.IGNORE_CASE)
    private val futureOrOfferPattern = Regex(
        "\\b(?:will|shall|may|might|could|would|expected|scheduled)\\b.{0,70}\\b(?:be\\s+)?(?:credited|debited|transferred|disbursed|released|paid)\\b|\\b(?:to be|yet to be)\\s+(?:credited|debited|transferred|disbursed|released)\\b",
        RegexOption.IGNORE_CASE
    )
    private val ambiguousPaymentPattern = Regex("\\b(?:UPI|transaction|txn)\\b.*\\b(?:successful|completed|processed|payment|transfer)\\b|\\b(?:successful|completed|processed)\\b.*\\b(?:UPI|transaction|txn)\\b", RegexOption.IGNORE_CASE)
    private val paymentActivityPattern = Regex("\\b(?:UPI|transaction|txn|payment|transfer|money sent|money received|paid|received|sent|debited|credited)\\b", RegexOption.IGNORE_CASE)
    private val referencePattern = Regex("\\b(?:UPI\\s*Ref(?:erence)?(?:\\s*No)?|Ref(?:erence)?\\s*No|UTR)\\s*[:#-]?\\s*([A-Z0-9-]{8,})", RegexOption.IGNORE_CASE)

    fun parse(title: String, text: String, packageName: String, postedAt: Long, requireCompletedDirection: Boolean = false): TransactionEntity? {
        val content = "$title $text"
        if (requireCompletedDirection && futureOrOfferPattern.containsMatchIn(content)) return null
        val debit = if (requireCompletedDirection) completedDebitPattern.containsMatchIn(content) else debitPattern.containsMatchIn(content)
        val credit = if (requireCompletedDirection) completedCreditPattern.containsMatchIn(content) else creditPattern.containsMatchIn(content)
        val ambiguousPayment = ambiguousPaymentPattern.containsMatchIn(content)
        if (requireCompletedDirection && !debit.xor(credit)) return null
        if (!debit && !credit && !ambiguousPayment && !paymentActivityPattern.containsMatchIn(content)) return null
        val transactionText = AccountBalanceParser.removeBalanceAmounts(content)
        val amountMatch = amountPattern.find(transactionText) ?: return null
        val amount = (amountMatch.groups[1]?.value ?: amountMatch.groups[2]?.value)?.replace(",", "")?.toBigDecimalOrNull() ?: return null
        val paise = runCatching { amount.movePointRight(2).setScale(0, java.math.RoundingMode.UNNECESSARY).longValueExact() }.getOrNull() ?: return null
        if (paise <= 0) return null
        val type = if (credit && !debit) TransactionType.INCOME else TransactionType.EXPENSE
        val category = categorize(content)
        val occurredAt = parseMessageTime(content) ?: postedAt
        return TransactionEntity(
            amountPaise = paise,
            type = type,
            category = category,
            merchant = extractMerchant(title, text),
            description = "Detected from a payment notification",
            occurredAt = occurredAt,
            source = packageName,
            referenceId = referencePattern.find(content)?.groupValues?.getOrNull(1).orEmpty(),
            reviewStatus = if (debit.xor(credit)) "CONFIRMED" else "PENDING"
        )
    }

    private fun parseMessageTime(content: String): Long? {
        val candidates = Regex("\\b(?:\\d{1,2}[-/]\\d{1,2}[-/]\\d{2,4}[, ]+\\d{1,2}:\\d{2}(?::\\d{2})?(?:\\s*[AP]M)?|\\d{4}-\\d{2}-\\d{2}[ T]\\d{2}:\\d{2}(?::\\d{2})?)\\b", RegexOption.IGNORE_CASE)
            .findAll(content).map { it.value.replace(',', ' ').trim() }
        val patterns = listOf("dd-MM-yyyy HH:mm:ss", "dd-MM-yyyy HH:mm", "dd/MM/yyyy HH:mm:ss", "dd/MM/yyyy HH:mm", "dd-MMM-yyyy HH:mm:ss", "dd-MMM-yyyy HH:mm", "dd-MMM-yy HH:mm:ss", "dd-MMM-yy HH:mm", "dd-MM-yy HH:mm:ss", "dd-MM-yy HH:mm", "dd/MM/yy HH:mm", "dd/MM/yyyy h:mm a", "yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd HH:mm", "yyyy-MM-dd'T'HH:mm:ss")
        return candidates.firstNotNullOfOrNull { candidate -> patterns.firstNotNullOfOrNull { pattern ->
            runCatching { java.text.SimpleDateFormat(pattern, java.util.Locale.US).apply { isLenient = false }.parse(candidate)?.time }.getOrNull()
        } }
    }

    private fun extractMerchant(title: String, text: String): String {
        val content = "$title $text"
        val patterns = listOf(
            Regex("(?:paid|sent|payment to|transferred to)\\s+(?:₹\\s*[0-9,.]+\\s*)?(?:to\\s+)?([A-Za-z0-9][A-Za-z0-9 &.'_-]{1,35})", RegexOption.IGNORE_CASE),
            Regex("(?:received|credited|refund)\\s+(?:₹\\s*[0-9,.]+\\s*)?(?:from\\s+)([A-Za-z0-9][A-Za-z0-9 &.'_-]{1,35})", RegexOption.IGNORE_CASE)
        )
        val extracted = patterns.firstNotNullOfOrNull { it.find(content)?.groupValues?.getOrNull(1)?.trim()?.trimEnd('.', ' ') }
        return extracted?.takeIf { it.isNotBlank() } ?: title.takeIf { it.isNotBlank() && !it.equals("Paytm", true) } ?: "Payment notification"
    }

    private fun categorize(text: String): String = when {
        Regex("swiggy|zomato|restaurant|food", RegexOption.IGNORE_CASE).containsMatchIn(text) -> "Food"
        Regex("uber|rapido|ola|fuel|metro", RegexOption.IGNORE_CASE).containsMatchIn(text) -> "Transport"
        Regex("amazon|flipkart|shopping", RegexOption.IGNORE_CASE).containsMatchIn(text) -> "Shopping"
        Regex("electricity|water bill|recharge", RegexOption.IGNORE_CASE).containsMatchIn(text) -> "Bills"
        else -> "Uncategorized"
    }
}
