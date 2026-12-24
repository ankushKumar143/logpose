package com.logpose.app.data

import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.time.LocalDateTime
import java.util.zip.ZipInputStream

/** Small, local XLSX reader for statement tables. It converts the first worksheet into CSV
 *  so the existing column mapping and transaction validation stay shared with CSV imports. */
object XlsxTransactions {
    fun toCsv(input: InputStream): String {
        val entries = mutableMapOf<String, ByteArray>()
        ZipInputStream(input).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (!entry.isDirectory) {
                    val out = ByteArrayOutputStream()
                    zip.copyTo(out)
                    entries[entry.name] = out.toByteArray()
                }
                zip.closeEntry()
            }
        }
        val sheetPaths = findWorksheetPaths(entries).ifEmpty {
            entries.keys.filter { it.matches(Regex("xl/worksheets/sheet[0-9]+\\.xml")) }.sorted()
        }
        if (sheetPaths.isEmpty()) error("No worksheet found in this Excel file")
        val sharedStrings = entries["xl/sharedStrings.xml"]?.let(::readSharedStrings).orEmpty()
        val sheets = sheetPaths.mapNotNull { path ->
            val rows = entries[path]?.let { readRows(it, sharedStrings) }.orEmpty()
            if (rows.isEmpty()) null else {
                val (headerIndex, score) = findHeader(rows)
                Triple(rows, headerIndex, score)
            }
        }
        val chosen = sheets.maxByOrNull { it.third } ?: error("The Excel workbook has no readable rows")
        if (chosen.third < 5) error("Could not find a transaction table in this Excel workbook")
        val table = chosen.first.drop(chosen.second)
        val headers = table.firstOrNull().orEmpty()
        if (headers.none { it.isNotBlank() }) error("Could not find the statement header row")
        val dateColumn = headers.indexOfFirst { it.contains("date", true) }.takeIf { it >= 0 }
        val timeColumn = headers.indexOfFirst { it.trim().equals("time", true) || it.contains("transaction time", true) }.takeIf { it >= 0 }
        val descriptionColumn = headers.indexOfFirst { it.contains("transaction details", true) || it.contains("description", true) }.takeIf { it >= 0 }
        val categoryColumn = headers.indexOfFirst { it.contains("category", true) || it.equals("tags", true) }.takeIf { it >= 0 }

        return table.mapIndexed { rowIndex, row ->
            headers.indices.joinToString(",") { column ->
                var value = row.getOrElse(column) { "" }
                if (rowIndex > 0 && column == dateColumn) value = excelDate(value).take(10)
                if (rowIndex > 0 && column == timeColumn && value.isNotBlank()) value = excelTime(value)
                if (rowIndex > 0 && column == descriptionColumn) value = value.replace(Regex("^(Paid to|Received from)\\s+", RegexOption.IGNORE_CASE), "").trim()
                if (rowIndex > 0 && column == categoryColumn) value = normalizeTag(value)
                quote(value)
            }
        }.joinToString("\n")
    }

    private fun findWorksheetPaths(entries: Map<String, ByteArray>): List<String> {
        val workbook = entries["xl/workbook.xml"] ?: return emptyList()
        val relationshipIds = parser(workbook).let { xml ->
            val found = mutableListOf<String>()
            while (xml.eventType != XmlPullParser.END_DOCUMENT) {
                if (xml.eventType == XmlPullParser.START_TAG && xml.name == "sheet") {
                    (xml.getAttributeValue("http://schemas.openxmlformats.org/officeDocument/2006/relationships", "id")
                        ?: xml.getAttributeValue(null, "r:id"))?.let(found::add)
                }
                xml.next()
            }
            found
        }
        val relationships = entries["xl/_rels/workbook.xml.rels"] ?: return emptyList()
        val targets = parser(relationships).let { xml ->
            val found = mutableMapOf<String, String>()
            while (xml.eventType != XmlPullParser.END_DOCUMENT) {
                if (xml.eventType == XmlPullParser.START_TAG && xml.name == "Relationship") {
                    val id = xml.getAttributeValue(null, "Id")
                    val target = xml.getAttributeValue(null, "Target")
                    if (id != null && target != null) found[id] = target
                }
                xml.next()
            }
            found
        }
        return relationshipIds.mapNotNull { targets[it] }.map { target ->
            when {
                target.startsWith("/") -> target.removePrefix("/")
                target.startsWith("xl/") -> target
                else -> "xl/$target".replace("xl/./", "xl/")
            }
        }.filter { it in entries }
    }

    private fun findHeader(rows: List<List<String>>): Pair<Int, Int> {
        return rows.take(40).mapIndexed { index, row ->
            val cells = row.map { it.trim().lowercase() }.filter { it.isNotBlank() }
            var score = 0
            if (cells.any { it.contains("date") }) score += 5
            if (cells.any { it == "amount" || it.contains("amount") || it == "debit" || it == "credit" }) score += 4
            if (cells.any { it.contains("transaction") || it.contains("description") || it.contains("narration") || it.contains("merchant") || it.contains("details") }) score += 3
            if (cells.any { it.contains("reference") || it.contains("ref no") || it.contains("utr") }) score += 1
            index to score
        }.maxByOrNull { it.second } ?: (0 to 0)
    }

    private fun normalizeTag(value: String): String {
        val tag = value.substringAfter(' ', value).trim().removePrefix("#").trim()
        return when {
            tag.contains("grocer", true) -> "Groceries"
            tag.contains("food", true) -> "Food"
            tag.contains("money received", true) -> "Other Income"
            tag.contains("bill", true) -> "Bills"
            tag.contains("travel", true) -> "Travel"
            tag.contains("shopping", true) -> "Shopping"
            else -> tag.ifBlank { "Uncategorized" }
        }
    }

    private fun excelTime(value: String): String {
        val serial = value.toDoubleOrNull()
        if (serial != null) {
            val seconds = ((serial % 1.0) * 86_400).toLong().coerceIn(0, 86_399)
            return "%02d:%02d:%02d".format(java.util.Locale.US, seconds / 3600, (seconds % 3600) / 60, seconds % 60)
        }
        val timePatterns = listOf("H:mm:ss", "H:mm", "HH:mm:ss", "HH:mm", "h:mm:ss a", "h:mm a", "hh:mm:ss a", "hh:mm a")
        val parsed = timePatterns.firstNotNullOfOrNull { pattern -> runCatching {
            java.time.LocalTime.parse(value.trim(), java.time.format.DateTimeFormatter.ofPattern(pattern, java.util.Locale.US))
        }.getOrNull() }
        return parsed?.format(java.time.format.DateTimeFormatter.ofPattern("HH:mm:ss", java.util.Locale.US)) ?: value.trim()
    }

    private fun readSharedStrings(bytes: ByteArray): List<String> {
        val xml = parser(bytes)
        val values = mutableListOf<String>()
        var current = StringBuilder()
        var inItem = false
        while (xml.eventType != XmlPullParser.END_DOCUMENT) {
            when (xml.eventType) {
                XmlPullParser.START_TAG -> if (xml.name == "si") { current = StringBuilder(); inItem = true }
                XmlPullParser.TEXT -> if (inItem) current.append(xml.text)
                XmlPullParser.END_TAG -> if (xml.name == "si" && inItem) { values += current.toString(); inItem = false }
            }
            xml.next()
        }
        return values
    }

    private fun readRows(bytes: ByteArray, sharedStrings: List<String>): List<List<String>> {
        val xml = parser(bytes)
        val rows = mutableListOf<List<String>>()
        var cells = mutableMapOf<Int, String>()
        var rowOpen = false
        var column = 0
        var cellType = ""
        var cellValue = StringBuilder()
        var cellOpen = false
        while (xml.eventType != XmlPullParser.END_DOCUMENT) {
            when (xml.eventType) {
                XmlPullParser.START_TAG -> when (xml.name) {
                    "row" -> { cells = mutableMapOf(); rowOpen = true }
                    "c" -> {
                        column = columnIndex(xml.getAttributeValue(null, "r").orEmpty())
                        cellType = xml.getAttributeValue(null, "t").orEmpty()
                        cellValue = StringBuilder()
                        cellOpen = true
                    }
                    "v", "t" -> if (cellOpen) cellValue.append(xml.nextText())
                }
                XmlPullParser.END_TAG -> when (xml.name) {
                    "c" -> {
                        val raw = cellValue.toString()
                        cells[column] = if (cellType == "s") sharedStrings.getOrNull(raw.toIntOrNull() ?: -1).orEmpty() else raw
                        cellOpen = false
                    }
                    "row" -> if (rowOpen) {
                        val max = cells.keys.maxOrNull() ?: -1
                        rows += (0..max).map { cells[it].orEmpty() }
                        rowOpen = false
                    }
                }
            }
            xml.next()
        }
        return rows
    }

    private fun parser(bytes: ByteArray): XmlPullParser = Xml.newPullParser().apply {
        setInput(ByteArrayInputStream(bytes), "UTF-8")
    }

    private fun columnIndex(reference: String): Int {
        var result = 0
        reference.takeWhile { it.isLetter() }.uppercase().forEach { result = result * 26 + (it - 'A' + 1) }
        return (result - 1).coerceAtLeast(0)
    }

    private fun excelDate(value: String): String {
        val serial = value.toDoubleOrNull() ?: return value
        if (serial < 1.0 || serial > 2_958_466.0) return value
        val dateTime = LocalDateTime.of(1899, 12, 30, 0, 0).plusNanos((serial * 86_400_000_000_000.0).toLong())
        return java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").format(dateTime)
    }

    private fun quote(value: String): String = "\"${value.replace("\r\n", " ").replace('\r', ' ').replace('\n', ' ').replace("\"", "\"\"")}\""
}
