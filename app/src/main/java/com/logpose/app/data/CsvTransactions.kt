package com.logpose.app.data

import com.logpose.app.data.local.TransactionEntity
import com.logpose.app.data.local.TransactionType
import java.text.SimpleDateFormat
import java.util.Locale

object CsvTransactions {
    private val outputDate = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)

    data class ColumnMapping(
        val date: String = "", val amount: String = "", val type: String = "", val category: String = "",
        val description: String = "", val debit: String = "", val credit: String = "", val reference: String = "", val time: String = ""
    )

    fun headers(csv: String): List<String> = csv.lineSequence().firstOrNull { it.isNotBlank() }?.let(::parseRow).orEmpty()

    fun suggestedMapping(csv: String): ColumnMapping {
        val values = headers(csv)
        fun pick(vararg candidates: String): String = candidates.firstNotNullOfOrNull { candidate ->
            values.firstOrNull { it.trim().equals(candidate, true) }
                ?: values.firstOrNull { it.trim().equals(candidate, true) }
        }.orEmpty()
        return ColumnMapping(
            date = pick("date", "datetime", "transaction date", "transaction date/time", "timestamp"),
            amount = pick("amount", "transaction amount"), type = pick("type", "transaction type"),
            category = pick("category", "tags", "tag"), description = pick("description", "narration", "merchant", "details", "transaction details"),
            debit = pick("debit", "withdrawal", "paid out"), credit = pick("credit", "deposit", "paid in"),
            reference = pick("reference", "reference id", "transaction id", "txn id", "upi ref no", "upi reference", "utr"),
            time = values.firstOrNull { it.trim().equals("time", true) }
                ?: pick("transaction time", "time of transaction")
        )
    }

    fun export(items: List<TransactionEntity>): String = buildString {
        appendLine("Date,Amount,Type,Category,Merchant,Description,Payment Method,Source,Reference,Notes")
        items.sortedBy { it.occurredAt }.forEach { item ->
            val amount = java.math.BigDecimal.valueOf(item.amountPaise, 2).toPlainString()
            val values = listOf(outputDate.format(item.occurredAt), amount, item.type.name, item.category, item.merchant,
                item.description, item.paymentMethod, item.source, item.referenceId, item.notes)
            appendLine(values.joinToString(",") { quote(it) })
        }
    }

    fun parse(csv: String, mapping: ColumnMapping = suggestedMapping(csv)): List<TransactionEntity> {
        val rows = csv.lineSequence().filter { it.isNotBlank() }.map(::parseRow).toList()
        if (rows.size < 2) return emptyList()
        val headers = rows.first().map { it.trim().lowercase(Locale.ROOT) }
        fun column(selected: String, vararg names: String): Int? {
            val selectedIndex = headers.indexOf(selected.trim().lowercase(Locale.ROOT))
            return selectedIndex.takeIf { selected.isNotBlank() && it >= 0 }
                ?: names.firstNotNullOfOrNull { name -> headers.indexOf(name).takeIf { it >= 0 } }
        }
        val dateCol = column(mapping.date, "date", "datetime", "transaction date", "timestamp") ?: error("Map a Date column to continue")
        val descCol = column(mapping.description, "description", "narration", "merchant", "details", "transaction details")
        val debitCol = column(mapping.debit, "debit", "withdrawal", "paid out")
        val creditCol = column(mapping.credit, "credit", "deposit", "paid in")
        val amountCol = column(mapping.amount, "amount", "transaction amount")
        val typeCol = column(mapping.type, "type", "transaction type")
        val categoryCol = column(mapping.category, "category", "tags", "tag")
        val referenceCol = column(mapping.reference, "reference", "reference id", "transaction id", "txn id", "upi ref no", "upi reference", "utr")
        val timeCol = column(mapping.time, "time", "transaction time", "time of transaction")
        if (amountCol == null && debitCol == null && creditCol == null) error("CSV needs an Amount, Debit, or Credit column")
        return rows.drop(1).mapNotNull { cells ->
            fun at(index: Int?) = index?.let { cells.getOrNull(it)?.trim().orEmpty() }.orEmpty()
            val debit = at(debitCol).toMoneyPaiseOrNull()
            val credit = at(creditCol).toMoneyPaiseOrNull()
            val rawAmount = at(amountCol).replace(",", "").replace("₹", "").replace(Regex("(?i)inr|rs\\.?"), "").trim().toBigDecimalOrNull()
            val direction = at(typeCol).uppercase(Locale.ROOT)
            val type = when {
                credit != null && credit > 0 -> TransactionType.INCOME
                debit != null && debit > 0 -> TransactionType.EXPENSE
                listOf("CREDIT", "INCOME", "RECEIVED", "DEPOSIT", "REFUND", "CASHBACK").any { direction.contains(it) } -> TransactionType.INCOME
                listOf("DEBIT", "EXPENSE", "PAID", "PAYMENT", "WITHDRAW", "PURCHASE", "SPENT").any { direction.contains(it) } -> TransactionType.EXPENSE
                rawAmount != null && rawAmount.signum() < 0 -> TransactionType.EXPENSE
                rawAmount != null -> TransactionType.INCOME
                else -> return@mapNotNull null
            }
            val paise = when {
                type == TransactionType.INCOME && credit != null -> credit
                type == TransactionType.EXPENSE && debit != null -> debit
                else -> rawAmount?.abs()?.setScale(2, java.math.RoundingMode.DOWN)?.movePointRight(2)?.longValueExact()
            } ?: return@mapNotNull null
            if (paise <= 0) return@mapNotNull null
            val dateText = at(dateCol)
            val timeText = at(timeCol)
            val occurred = parseDate(dateText, timeText) ?: return@mapNotNull null
            val preciseTimeWasProvided = timeText.isNotBlank() || Regex("(?:T|\\s)\\d{1,2}:\\d{2}").containsMatchIn(dateText)
            val description = at(descCol)
            TransactionEntity(amountPaise = paise, type = type, category = at(categoryCol).ifBlank { "Uncategorized" },
                merchant = description.ifBlank { "Imported transaction" }, description = description, occurredAt = occurred,
                source = if (preciseTimeWasProvided) "CSV_WITH_TIME" else "CSV", referenceId = at(referenceCol), reviewStatus = "CONFIRMED")
        }
    }

    private fun String.toMoneyPaiseOrNull(): Long? = replace(",", "").replace("₹", "").trim().toBigDecimalOrNull()
        ?.abs()?.setScale(2, java.math.RoundingMode.DOWN)?.movePointRight(2)?.longValueExact()

    private fun parseDate(value: String, separateTime: String = ""): Long? {
        val dateHasTime = Regex("(?:T|\\s)\\d{1,2}:\\d{2}").containsMatchIn(value)
        val combined = if (separateTime.isNotBlank() && !dateHasTime) "$value ${separateTime.trim()}" else value.trim()
        val formats = listOf(
            "yyyy-MM-dd HH:mm:ss.SSS", "yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd HH:mm", "yyyy-MM-dd h:mm a", "yyyy-MM-dd hh:mm a", "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss", "yyyy-MM-dd'T'HH:mm", "dd/MM/yyyy HH:mm:ss", "dd/MM/yyyy HH:mm",
            "dd/MM/yyyy h:mm a", "dd/MM/yyyy hh:mm a", "dd-MM-yyyy HH:mm:ss", "dd-MM-yyyy HH:mm", "dd-MM-yyyy h:mm a", "dd-MM-yyyy hh:mm a", "MM/dd/yyyy HH:mm:ss", "MM/dd/yyyy HH:mm", "MM/dd/yyyy h:mm a",
            "dd/MM/yy HH:mm:ss", "dd/MM/yy HH:mm", "dd/MM/yy h:mm a", "dd-MM-yy HH:mm", "dd-MM-yy h:mm a", "dd MMM yyyy HH:mm:ss", "dd MMM yyyy HH:mm",
            "dd MMM yyyy, h:mm a", "dd MMM yyyy h:mm a", "dd-MMM-yyyy HH:mm:ss", "dd-MMM-yyyy HH:mm", "dd-MMM-yy HH:mm:ss", "dd-MMM-yy HH:mm", "dd-MMM-yyyy", "dd-MMM-yy", "yyyy-MM-dd", "dd/MM/yyyy", "dd-MM-yyyy",
            "MM/dd/yyyy", "dd MMM yyyy", "dd/MM/yy"
        )
        return formats.firstNotNullOfOrNull { pattern -> runCatching {
            val parser = SimpleDateFormat(pattern, Locale.US).apply { isLenient = false }
            val position = java.text.ParsePosition(0)
            val parsed = parser.parse(combined, position)
            parsed?.time?.takeIf { position.index == combined.length }
        }.getOrNull() }
    }

    private fun parseRow(line: String): List<String> {
        val fields = mutableListOf<String>()
        val value = StringBuilder()
        var quoted = false
        var index = 0
        while (index < line.length) {
            val char = line[index]
            when {
                char == '"' && quoted && index + 1 < line.length && line[index + 1] == '"' -> { value.append('"'); index++ }
                char == '"' -> quoted = !quoted
                char == ',' && !quoted -> { fields += value.toString(); value.clear() }
                else -> value.append(char)
            }
            index++
        }
        fields += value.toString()
        return fields
    }

    private fun quote(value: String): String = "\"${value.replace("\"", "\"\"")}\""
}
