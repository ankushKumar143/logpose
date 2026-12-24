package com.logpose.app.notification

import java.math.RoundingMode

/** Reads only an explicitly labelled available/current balance, never a transaction amount. */
internal object AccountBalanceParser {
    private val balancePattern = Regex(
        "\\b(?:available\\s+balance|avl\\.?\\s*bal(?:ance)?|current\\s+balance|account\\s+balance|balance|bal\\.?)(?:\\s*(?:is|of|:|-|\\.))?\\s*(?:INR\\s*|Rs\\.?\\s*|₹\\s*)?(-?[0-9][0-9,]*(?:\\.[0-9]{1,2})?)",
        RegexOption.IGNORE_CASE
    )

    fun parsePaise(message: String): Long? {
        val match = balancePattern.findAll(message).firstOrNull { candidate ->
            val prefix = message.substring((candidate.range.first - 35).coerceAtLeast(0), candidate.range.first)
            !Regex("\\b(minimum|maintain|threshold|limit|required)\\b", RegexOption.IGNORE_CASE).containsMatchIn(prefix)
        } ?: return null
        val raw = match.groupValues.getOrNull(1)?.replace(",", "") ?: return null
        return runCatching {
            java.math.BigDecimal(raw).setScale(2, RoundingMode.UNNECESSARY).movePointRight(2).longValueExact()
        }.getOrNull()?.takeIf { it >= 0 }
    }

    fun removeBalanceAmounts(message: String): String = balancePattern.replace(message) { match ->
        if (match.range.first > 0) " " else " "
    }
}
