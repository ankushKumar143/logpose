package com.logpose.app.presentation

import android.app.DatePickerDialog
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.os.Build
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.logpose.app.data.CsvTransactions
import com.logpose.app.data.XlsxTransactions
import com.logpose.app.data.local.TransactionEntity
import com.logpose.app.data.local.CategoryEntity
import com.logpose.app.data.local.TransactionType
import com.logpose.app.data.local.MerchantRuleEntity
import com.logpose.app.notification.NotificationSources
import com.logpose.app.presentation.theme.*
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val monitoredPaymentApps = NotificationSources.apps

@Composable
fun CabinScreen(
    transactions: List<TransactionEntity>, pending: List<TransactionEntity>, categories: List<CategoryEntity>, merchantRules: List<MerchantRuleEntity>,
    onAddCategory: (String, TransactionType) -> Unit, onDeleteCategory: (CategoryEntity) -> Unit, onDeleteMerchantRule: (MerchantRuleEntity) -> Unit,
    onImport: (List<TransactionEntity>) -> Unit, onReview: (Long, Boolean) -> Unit, onEdit: (TransactionEntity) -> Unit,
    onClearTransactions: () -> Unit, appLockEnabled: Boolean, onAppLockChange: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences("detection", 0) }
    val initialPackages = remember { NotificationSources.enableAutomaticSourcesOnUpgrade(context); prefs.getStringSet("packages", emptySet()).orEmpty() }
    var detectionEnabled by remember { mutableStateOf(prefs.getBoolean("enabled", false)) }
    var selectedPackages by remember { mutableStateOf(initialPackages) }
    var bankSender by remember { mutableStateOf(prefs.getString("bank_sender", "").orEmpty()) }
    var bankMenuExpanded by remember { mutableStateOf(false) }
    var remindersEnabled by remember { mutableStateOf(prefs.getBoolean("reminders_enabled", false)) }
    var budgetReminders by remember { mutableStateOf(prefs.getBoolean("reminders_budget", true)) }
    var recurringReminders by remember { mutableStateOf(prefs.getBoolean("reminders_recurring", true)) }
    var budgetThreshold by remember { mutableIntStateOf(prefs.getInt("budget_threshold_percent", 80)) }
    var preview by remember { mutableStateOf<List<TransactionEntity>?>(null) }
    var importError by remember { mutableStateOf<String?>(null) }
    var csvText by remember { mutableStateOf("") }
    var csvHeaders by remember { mutableStateOf(emptyList<String>()) }
    var showColumnMapping by remember { mutableStateOf(false) }
    var columnMapping by remember { mutableStateOf(CsvTransactions.ColumnMapping()) }
    var exportText by remember { mutableStateOf("") }
    var confirmClear by remember { mutableStateOf(false) }
    val appearance = remember { context.getSharedPreferences("appearance", 0) }
    var captainUri by remember { mutableStateOf(appearance.getString("captain_uri", null)) }
    var captainName by remember { mutableStateOf(appearance.getString("captain_name", "LogPose Captain") ?: "LogPose Captain") }
    var editingCaptainName by remember { mutableStateOf(false) }
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            captainUri = uri.toString()
            appearance.edit().putString("captain_uri", captainUri).apply()
        }
    }
    var newCategory by remember { mutableStateOf("") }
    var categoryType by remember { mutableStateOf(TransactionType.EXPENSE) }
    var rangeStart by remember { mutableLongStateOf(Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -30); set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0) }.timeInMillis) }
    var rangeEnd by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val reminderPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        remindersEnabled = granted
        prefs.edit().putBoolean("reminders_enabled", granted).apply()
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) coroutineScope.launch {
            importError = null
            runCatching {
                val displayName = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                    ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0).orEmpty() else "" }.orEmpty()
                val mimeType = context.contentResolver.getType(uri).orEmpty()
                withContext(Dispatchers.IO) {
                    val input = context.contentResolver.openInputStream(uri) ?: error("Could not open this statement file")
                    input.use {
                        when {
                            displayName.endsWith(".xlsx", true) || mimeType == "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet" -> XlsxTransactions.toCsv(it)
                            displayName.endsWith(".pdf", true) || mimeType == "application/pdf" -> error("PDF statements can’t be imported directly yet. In Paytm, choose Excel (.xlsx) export and select that file here.")
                            displayName.endsWith(".xls", true) -> error("This is an older .xls file. Please export the statement as .xlsx from Paytm.")
                            else -> it.bufferedReader().use { reader -> reader.readText() }
                        }
                    }
                }
            }.onSuccess { content ->
                csvText = content
                csvHeaders = CsvTransactions.headers(content)
                columnMapping = CsvTransactions.suggestedMapping(content)
                if (csvHeaders.isEmpty()) importError = "No statement columns found. Choose a CSV or Excel (.xlsx) statement."
                else showColumnMapping = true
            }.onFailure { importError = it.message ?: "Could not read this statement file." }
        }
    }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null && exportText.isNotEmpty()) context.contentResolver.openOutputStream(uri)?.use { it.write(exportText.toByteArray(Charsets.UTF_8)) }
        exportText = ""
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { Text("Captain’s Cabin", style = MaterialTheme.typography.headlineMedium, color = Woodland, fontWeight = FontWeight.Bold); Text("Crew profile & ship settings", color = Brown.copy(alpha = .88f)) }
        item {
            CabinCard(containerColor = Color(0xFFE3EDE0), borderColor = Sage) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Box(Modifier.size(60.dp).clip(CircleShape).background(Ivory, CircleShape).border(2.dp, Sage, CircleShape).clickable { photoPicker.launch(arrayOf("image/*")) }, contentAlignment = Alignment.Center) {
                        if (captainUri != null) LocalPhoto(captainUri!!, Modifier.fillMaxSize().clip(CircleShape)) else Text("⚓", style = MaterialTheme.typography.headlineMedium)
                        Surface(Modifier.align(Alignment.BottomEnd), color = Woodland, shape = CircleShape) { Text("✎", Modifier.padding(horizontal = 5.dp, vertical = 2.dp), color = Ivory, style = MaterialTheme.typography.labelSmall) }
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (editingCaptainName) {
                            OutlinedTextField(captainName, { captainName = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Captain name") }, singleLine = true)
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(onClick = { if (captainName.isNotBlank()) { appearance.edit().putString("captain_name", captainName.trim()).apply(); captainName = captainName.trim(); editingCaptainName = false } }, enabled = captainName.isNotBlank()) { Text("Save") }
                                TextButton(onClick = { captainName = appearance.getString("captain_name", "LogPose Captain") ?: "LogPose Captain"; editingCaptainName = false }) { Text("Cancel") }
                            }
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(captainName, modifier = Modifier.weight(1f), color = Woodland, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 1)
                                TextButton(onClick = { editingCaptainName = true }, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) { Text("Edit") }
                            }
                        }
                        Text("Your personal finance logbook", color = Brown.copy(alpha = .78f), style = MaterialTheme.typography.bodySmall)
                        Surface(color = Ivory, shape = RoundedCornerShape(99.dp)) { Text("On this device · Private", Modifier.padding(horizontal = 10.dp, vertical = 5.dp), color = Woodland, style = MaterialTheme.typography.labelSmall) }
                    }
                }
                HorizontalDivider(color = Sage.copy(alpha = .55f))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${transactions.size} saved entries", color = Woodland, style = MaterialTheme.typography.labelMedium)
                    Text("Cloud backup off", color = Brown.copy(alpha = .84f), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        item {
            CabinCard {
                Text("Transaction Detection", style = MaterialTheme.typography.titleLarge, color = Woodland, fontWeight = FontWeight.Bold)
                Text("LogPose reads only notifications from apps you select. Data is parsed on this device and is not uploaded.", color = Brown.copy(alpha = .88f))
                Box {
                    OutlinedButton(onClick = { bankMenuExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(bankSender.ifBlank { "Select your bank" })
                            Text("▾")
                        }
                    }
                    DropdownMenu(expanded = bankMenuExpanded, onDismissRequest = { bankMenuExpanded = false }, modifier = Modifier.heightIn(max = 400.dp)) {
                        NotificationSources.banks.forEach { bank ->
                            DropdownMenuItem(text = { Text(bank) }, onClick = {
                                bankSender = bank
                                prefs.edit().putString("bank_sender", bank).apply()
                                bankMenuExpanded = false
                            })
                        }
                    }
                }
                Text("Bank for SMS detection · sender IDs can have any prefix or suffix. Payment-app alerts do not need this setting.", color = Brown.copy(alpha = .84f), style = MaterialTheme.typography.bodySmall)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text("Enable notification detection", color = Brown); Switch(detectionEnabled, onCheckedChange = { detectionEnabled = it; prefs.edit().putBoolean("enabled", it).apply() }) }
                monitoredPaymentApps.forEach { (label, packageName) ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(label, color = Brown)
                        Checkbox(packageName in selectedPackages, onCheckedChange = { checked ->
                            selectedPackages = (selectedPackages.toMutableSet().apply { if (checked) add(packageName) else remove(packageName) }).toSet()
                            prefs.edit().putStringSet("packages", selectedPackages).apply()
                        })
                    }
                }
                OutlinedButton(onClick = { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }, modifier = Modifier.fillMaxWidth()) { Text("Open Android notification access settings") }
                Text("Selected payment and SMS app notifications are parsed automatically on this phone. Android notification access and message previews must be enabled; the SMS inbox itself is never opened.", style = MaterialTheme.typography.bodySmall, color = Brown.copy(alpha = .84f))
            }
        }
        item {
            CabinCard {
                Text("Remembered Merchant Categories", style = MaterialTheme.typography.titleLarge, color = Woodland, fontWeight = FontWeight.Bold)
                Text("When you save a category for a merchant, LogPose remembers it locally for future imports and detected transactions.", color = Brown.copy(alpha = .88f))
                if (merchantRules.isEmpty()) Text("No merchant rules learned yet.", color = Brown.copy(alpha = .84f))
                merchantRules.forEach { rule ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text("${rule.keyword} → ${rule.category}", color = Brown); TextButton(onClick = { onDeleteMerchantRule(rule) }) { Text("Remove") } }
                }
            }
        }
        item {
            CabinCard {
                Text("Categories", style = MaterialTheme.typography.titleLarge, color = Woodland, fontWeight = FontWeight.Bold)
                Text("Add your own income or expense categories.", color = Brown.copy(alpha = .88f))
                OutlinedTextField(newCategory, { newCategory = it }, label = { Text("Category name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(categoryType == TransactionType.EXPENSE, { categoryType = TransactionType.EXPENSE }, label = { Text("Expense") })
                    FilterChip(categoryType == TransactionType.INCOME, { categoryType = TransactionType.INCOME }, label = { Text("Income") })
                    Button(onClick = { onAddCategory(newCategory, categoryType); newCategory = "" }, enabled = newCategory.isNotBlank(), colors = ButtonDefaults.buttonColors(containerColor = Woodland)) { Text("Add") }
                }
                categories.forEach { category ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text("${category.name} · ${category.type.lowercase()}", color = Brown); TextButton(onClick = { onDeleteCategory(category) }) { Text("Remove") } }
                }
            }
        }
        item {
            CabinCard {
                Text("Statement Import", style = MaterialTheme.typography.titleLarge, color = Woodland, fontWeight = FontWeight.Bold)
                Text("Import CSV or Excel (.xlsx). Map the statement columns and preview rows before importing. The file is read locally.", color = Brown.copy(alpha = .88f))
                Button(onClick = { importLauncher.launch(arrayOf("text/*", "application/csv", "application/vnd.ms-excel", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "application/pdf")) }, colors = ButtonDefaults.buttonColors(containerColor = Woodland)) { Text("Choose statement file") }
                importError?.let { Text(it, color = TerracottaInk) }
            }
        }
        item {
            CabinCard {
                Text("Gentle Reminders", style = MaterialTheme.typography.titleLarge, color = Woodland, fontWeight = FontWeight.Bold)
                Text("Get one daily reminder for due recurring items and budget thresholds. LogPose never records a payment automatically.", color = Brown.copy(alpha = .88f))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Enable reminders", color = Brown)
                    Switch(remindersEnabled, onCheckedChange = { enabled ->
                        if (!enabled) { remindersEnabled = false; prefs.edit().putBoolean("reminders_enabled", false).apply() }
                        else if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) reminderPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                        else { remindersEnabled = true; prefs.edit().putBoolean("reminders_enabled", true).apply() }
                    })
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text("Budget threshold alerts", color = Brown); Switch(checked = budgetReminders, onCheckedChange = { budgetReminders = it; prefs.edit().putBoolean("reminders_budget", it).apply() }, enabled = remindersEnabled) }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text("Recurring item reminders", color = Brown); Switch(checked = recurringReminders, onCheckedChange = { recurringReminders = it; prefs.edit().putBoolean("reminders_recurring", it).apply() }, enabled = remindersEnabled) }
                Text("Budget alert at", color = Brown)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { listOf(50, 75, 80, 90).forEach { value -> FilterChip(selected = budgetThreshold == value, onClick = { budgetThreshold = value; prefs.edit().putInt("budget_threshold_percent", value).apply() }, label = { Text("$value%") }, enabled = remindersEnabled) } }
            }
        }
        item {
            CabinCard {
                Text("App Lock", style = MaterialTheme.typography.titleLarge, color = Woodland, fontWeight = FontWeight.Bold)
                Text("Require your phone’s biometric check when opening LogPose. This setting stays on this device.", color = Brown.copy(alpha = .88f))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text("Lock with biometrics", color = Brown); Switch(appLockEnabled, onCheckedChange = onAppLockChange) }
            }
        }
        item {
            CabinCard {
                Text("CSV Export", style = MaterialTheme.typography.titleLarge, color = Woodland, fontWeight = FontWeight.Bold)
                Text("Export transactions in a date range to a file you choose.", color = Brown.copy(alpha = .88f))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DateRangeButton("From · ${shortDate(rangeStart)}", rangeStart, false) { rangeStart = it }
                    DateRangeButton("To · ${shortDate(rangeEnd)}", rangeEnd, true) { rangeEnd = it }
                }
                Button(onClick = {
                    val selected = transactions.filter { it.occurredAt in rangeStart..rangeEnd && it.reviewStatus != "REJECTED" }
                    exportText = CsvTransactions.export(selected)
                    exportLauncher.launch("logpose-transactions.csv")
                }, colors = ButtonDefaults.buttonColors(containerColor = Woodland)) { Text("Export ${transactions.count { it.occurredAt in rangeStart..rangeEnd }} entries") }
            }
        }
        if (pending.isNotEmpty()) item {
            CabinCard {
                Text("Needs Your Review · ${pending.size}", style = MaterialTheme.typography.titleLarge, color = Woodland, fontWeight = FontWeight.Bold)
                pending.forEach { item ->
                    Text("${item.merchant} · ${cashAmount(item.amountPaise)}", color = Brown)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onEdit(item) }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 8.dp)) { Text("Choose type & review", maxLines = 1, softWrap = false) }
                        TextButton(onClick = { onReview(item.id, false) }, modifier = Modifier.widthIn(min = 76.dp)) { Text("Ignore", maxLines = 1, softWrap = false) }
                    }
                }
            }
        }
        item {
            CabinCard {
                Text("Privacy & Data", style = MaterialTheme.typography.titleLarge, color = Woodland, fontWeight = FontWeight.Bold)
                Text("All records stay in this app on this device. Cloud backup is off. Export a CSV yourself before clearing data if you want a separate copy.", color = Brown.copy(alpha = .88f))
                OutlinedButton(onClick = { confirmClear = true }) { Text("Clear all transactions") }
            }
        }
    }
    preview?.let { rows ->
        AlertDialog(onDismissRequest = { preview = null }, title = { Text("Review CSV import · ${rows.size} rows") },
            text = { LazyColumn(Modifier.heightIn(max = 360.dp)) { items(rows.take(20)) { Text("${shortDate(it.occurredAt)} · ${it.type} · ${cashAmount(it.amountPaise)} · ${it.merchant}", modifier = Modifier.padding(vertical = 5.dp)) }; if (rows.size > 20) item { Text("…and ${rows.size - 20} more rows") } } },
            confirmButton = { Button(onClick = { onImport(rows); preview = null }) { Text("Import valid rows") } }, dismissButton = { TextButton(onClick = { preview = null }) { Text("Cancel") } })
    }
    if (showColumnMapping) AlertDialog(
        onDismissRequest = { showColumnMapping = false },
        title = { Text("Map your statement columns") },
        text = {
            LazyColumn(Modifier.heightIn(max = 420.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                item { ColumnPicker("Date · required", csvHeaders, columnMapping.date) { columnMapping = columnMapping.copy(date = it) } }
                item { ColumnPicker("Time · auto-detected", csvHeaders, columnMapping.time) { columnMapping = columnMapping.copy(time = it) } }
                item { ColumnPicker("Amount", csvHeaders, columnMapping.amount) { columnMapping = columnMapping.copy(amount = it) } }
                item { ColumnPicker("Debit", csvHeaders, columnMapping.debit) { columnMapping = columnMapping.copy(debit = it) } }
                item { ColumnPicker("Credit", csvHeaders, columnMapping.credit) { columnMapping = columnMapping.copy(credit = it) } }
                item { ColumnPicker("Type", csvHeaders, columnMapping.type) { columnMapping = columnMapping.copy(type = it) } }
                item { ColumnPicker("Description / merchant", csvHeaders, columnMapping.description) { columnMapping = columnMapping.copy(description = it) } }
                item { ColumnPicker("Category", csvHeaders, columnMapping.category) { columnMapping = columnMapping.copy(category = it) } }
                item { ColumnPicker("Reference ID", csvHeaders, columnMapping.reference) { columnMapping = columnMapping.copy(reference = it) } }
                if (importError != null) item { Text(importError!!, color = TerracottaInk) }
            }
        },
        confirmButton = { Button(onClick = {
            runCatching { CsvTransactions.parse(csvText, columnMapping) }
                .onSuccess { parsed -> preview = parsed; showColumnMapping = false; importError = if (parsed.isEmpty()) "No valid rows found. Check the required column mapping and date format." else null }
                .onFailure { importError = it.message ?: "Could not parse these columns." }
        }, enabled = columnMapping.date.isNotBlank() && (columnMapping.amount.isNotBlank() || columnMapping.debit.isNotBlank() || columnMapping.credit.isNotBlank())) { Text("Preview rows") } },
        dismissButton = { TextButton(onClick = { showColumnMapping = false }) { Text("Cancel") } }
    )
    if (confirmClear) AlertDialog(onDismissRequest = { confirmClear = false }, title = { Text("Clear all transactions?") }, text = { Text("This removes every transaction saved on this device. Export a CSV first if you need a copy.") }, confirmButton = { TextButton(onClick = { onClearTransactions(); confirmClear = false }) { Text("Clear all") } }, dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Cancel") } })
}

@Composable
private fun CabinCard(containerColor: Color = Ivory, borderColor: Color = Paper.copy(alpha = .65f), content: @Composable ColumnScope.() -> Unit) {
    Surface(color = containerColor, shape = RoundedCornerShape(20.dp), shadowElevation = 1.dp, border = androidx.compose.foundation.BorderStroke(1.dp, borderColor)) { Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content) }
}

@Composable
private fun ColumnPicker(label: String, options: List<String>, selected: String, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = Brown)
        Box {
            OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) { Text(selected.ifBlank { "Choose column" }) }
            DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
                DropdownMenuItem(text = { Text("Not mapped") }, onClick = { onSelect(""); expanded = false })
                options.forEach { option -> DropdownMenuItem(text = { Text(option) }, onClick = { onSelect(option); expanded = false }) }
            }
        }
    }
}

@Composable
private fun DateRangeButton(label: String, current: Long, endOfDay: Boolean, onDate: (Long) -> Unit) {
    val context = LocalContext.current
    TextButton(onClick = { val c = Calendar.getInstance().apply { timeInMillis = current }; DatePickerDialog(context, { _, year, month, day -> onDate(Calendar.getInstance().apply { set(year, month, day, if (endOfDay) 23 else 0, if (endOfDay) 59 else 0, if (endOfDay) 59 else 0); set(Calendar.MILLISECOND, if (endOfDay) 999 else 0) }.timeInMillis) }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show() }) { Text(label) }
}

private fun shortDate(epoch: Long) = SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date(epoch))
private fun cashAmount(paise: Long) = java.text.NumberFormat.getCurrencyInstance(Locale("en", "IN")).format(java.math.BigDecimal.valueOf(paise, 2))
