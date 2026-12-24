package com.logpose.app.presentation

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.logpose.app.data.local.TransactionEntity
import com.logpose.app.data.AccountBalanceStore
import com.logpose.app.data.local.TransactionType
import com.logpose.app.data.local.SavingsGoalEntity
import com.logpose.app.presentation.theme.*
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class Destination(val route: String, val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)
private val destinations = listOf(
    Destination("home", "Home", Icons.Default.Home),
    Destination("journal", "Logbook", Icons.AutoMirrored.Filled.ReceiptLong),
    Destination("insights", "Voyage", Icons.Default.Analytics),
    Destination("budgets", "Limits", Icons.Default.Wallet),
    Destination("settings", "Cabin", Icons.Default.Settings)
)

@Composable
fun LogPoseApp(viewModel: LogPoseViewModel = hiltViewModel(), appLockEnabled: Boolean = false, onAppLockChange: (Boolean) -> Unit = {}) {
    val nav = rememberNavController()
    val transactions by viewModel.transactions.collectAsState()
    val budgets by viewModel.budgets.collectAsState()
    val goals by viewModel.goals.collectAsState()
    val recurring by viewModel.recurring.collectAsState()
    val pending by viewModel.pending.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val merchantRules by viewModel.merchantRules.collectAsState()
    var showAdd by remember { mutableStateOf(false) }
    var addType by remember { mutableStateOf(TransactionType.EXPENSE) }
    var editing by remember { mutableStateOf<TransactionEntity?>(null) }
    val entry by nav.currentBackStackEntryAsState()
    val current = entry?.destination?.route
    Scaffold(
        containerColor = Cream,
        bottomBar = {
            NavigationBar(containerColor = Ivory, tonalElevation = 0.dp) {
                destinations.forEach { destination ->
                    NavigationBarItem(
                        selected = current == destination.route,
                        onClick = { nav.navigate(destination.route) { launchSingleTop = true; restoreState = true } },
                        icon = { Icon(destination.icon, contentDescription = destination.label) },
                        label = { Text(destination.label) },
                        colors = NavigationBarItemDefaults.colors(selectedIconColor = Woodland, selectedTextColor = Woodland,
                            indicatorColor = Sage.copy(alpha = .45f), unselectedIconColor = Brown.copy(alpha = .55f))
                    )
                }
            }
        },
        floatingActionButton = {
            if (current == "home" || current == "journal") {
                FloatingActionButton(onClick = { addType = TransactionType.EXPENSE; showAdd = true }, containerColor = Woodland, contentColor = Ivory,
                    shape = CircleShape) { Icon(Icons.Default.Add, contentDescription = "Add transaction") }
            }
        }
    ) { padding ->
        NavHost(navController = nav, startDestination = "home", modifier = Modifier.padding(padding)) {
            composable("home") { HomeScreen(transactions, goals, onAdd = { addType = it; showAdd = true }, onJournal = { nav.navigate("journal") }, onVoyage = { nav.navigate("insights") }, onLimits = { nav.navigate("goals") }, onContribute = { goal, amount -> viewModel.contribute(goal, amount) }) }
            composable("journal") { JournalScreen(transactions, onDelete = { viewModel.delete(it) }, onEdit = { editing = it; addType = it.type; showAdd = true }, onReview = { id, accepted -> viewModel.markReviewed(id, accepted) }) }
            composable("insights") { InsightsScreen(transactions, recurring) }
            composable("budgets") { ManagementScreen(transactions, budgets, goals, recurring, viewModel::addBudget, { viewModel.updateBudget(it) }, { viewModel.deleteBudget(it) }, { name, target, saved, date, notes -> viewModel.addGoal(name, target, saved, date, notes) }, { viewModel.updateGoal(it) }, { item, amount -> viewModel.contribute(item, amount) }, { item, amount -> viewModel.withdraw(item, amount) }, { viewModel.deleteGoal(it) }, viewModel::addRecurring, { viewModel.updateRecurring(it) }, { viewModel.completeRecurring(it) }, { viewModel.toggleRecurring(it) }, { viewModel.deleteRecurring(it) }) }
            composable("goals") { ManagementScreen(transactions, budgets, goals, recurring, viewModel::addBudget, { viewModel.updateBudget(it) }, { viewModel.deleteBudget(it) }, { name, target, saved, date, notes -> viewModel.addGoal(name, target, saved, date, notes) }, { viewModel.updateGoal(it) }, { item, amount -> viewModel.contribute(item, amount) }, { item, amount -> viewModel.withdraw(item, amount) }, { viewModel.deleteGoal(it) }, viewModel::addRecurring, { viewModel.updateRecurring(it) }, { viewModel.completeRecurring(it) }, { viewModel.toggleRecurring(it) }, { viewModel.deleteRecurring(it) }, initialTab = "Goals") }
            composable("settings") { CabinScreen(transactions, pending, categories, merchantRules, viewModel::addCategory, { viewModel.deleteCategory(it) }, { viewModel.deleteMerchantRule(it) }, { viewModel.importTransactions(it) }, { id, accepted -> viewModel.markReviewed(id, accepted) }, onEdit = { editing = it; addType = it.type; showAdd = true }, onClearTransactions = { viewModel.clearTransactions() }, appLockEnabled = appLockEnabled, onAppLockChange = onAppLockChange) }
        }
    }
    if (showAdd) AddTransactionDialog(initialType = addType, existing = editing, customCategories = categories, onDismiss = { showAdd = false; editing = null }, onSave = { amount, type, category, merchant, notes, occurredAt ->
        viewModel.saveTransaction(editing, amount, type, category, merchant, notes, occurredAt)
        showAdd = false
        editing = null
    })
}

@Composable
private fun HomeScreen(items: List<TransactionEntity>, goals: List<SavingsGoalEntity>, onAdd: (TransactionType) -> Unit, onJournal: () -> Unit, onVoyage: () -> Unit, onLimits: () -> Unit, onContribute: (SavingsGoalEntity, String) -> Unit) {
    val context = LocalContext.current
    val appearance = remember { context.getSharedPreferences("appearance", 0) }
    var bannerUri by remember { mutableStateOf(appearance.getString("banner_uri", null)) }
    var captainUri by remember { mutableStateOf(appearance.getString("captain_uri", null)) }
    var photoTarget by remember { mutableStateOf("captain") }
    val profilePhotoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            if (photoTarget == "captain") {
                captainUri = uri.toString()
                appearance.edit().putString("captain_uri", captainUri).apply()
            } else {
                bannerUri = uri.toString()
                appearance.edit().putString("banner_uri", bannerUri).apply()
            }
        }
    }
    var accountBalance by remember { mutableStateOf(AccountBalanceStore.read(context)) }
    var contributionGoal by remember { mutableStateOf<SavingsGoalEntity?>(null) }
    val balancePreferences = remember { context.getSharedPreferences("account_balance", 0) }
    DisposableEffect(balancePreferences) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> accountBalance = AccountBalanceStore.read(context) }
        balancePreferences.registerOnSharedPreferenceChangeListener(listener)
        onDispose { balancePreferences.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    val now = remember { java.util.Calendar.getInstance() }
    val monthStart = remember { (now.clone() as java.util.Calendar).apply { set(java.util.Calendar.DAY_OF_MONTH, 1); set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0); set(java.util.Calendar.SECOND, 0) }.timeInMillis }
    val month = items.filter { it.occurredAt >= monthStart && it.reviewStatus == "CONFIRMED" }
    val income = month.filter { it.type == TransactionType.INCOME }.sumOf { it.amountPaise }
    val expense = month.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountPaise }
    val expenseByCategory = month.filter { it.type == TransactionType.EXPENSE }.groupBy { it.category }.mapValues { (_, rows) -> rows.sumOf { it.amountPaise } }.toList().sortedByDescending { it.second }.take(5)
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 100.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        Modifier.size(46.dp).clip(CircleShape).background(Sage.copy(alpha = .35f))
                            .border(1.dp, Sage, CircleShape).clickable { profilePhotoPicker.launch(arrayOf("image/*")) },
                        contentAlignment = Alignment.Center
                    ) {
                        if (captainUri.isNullOrBlank()) Text("⚓", fontSize = 22.sp)
                        else LocalPhoto(captainUri!!, Modifier.fillMaxSize().clip(CircleShape))
                    }
                    Column { Text("LogPose", style = MaterialTheme.typography.headlineSmall, color = Woodland, fontWeight = FontWeight.Bold); Text("Your financial voyage", style = MaterialTheme.typography.bodySmall, color = Brown.copy(alpha = .88f)) }
                }
                Surface(color = Ivory, shape = CircleShape, border = androidx.compose.foundation.BorderStroke(1.dp, Paper.copy(alpha = .7f))) {
                    Text(SimpleDateFormat("MMM yyyy", Locale.getDefault()).format(Date()), Modifier.padding(horizontal = 13.dp, vertical = 9.dp), color = Woodland, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        item {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Ivory).border(1.dp, Paper.copy(alpha = .7f), RoundedCornerShape(24.dp)).padding(12.dp)) {
                val bannerModifier = Modifier.fillMaxWidth().height(104.dp).clip(RoundedCornerShape(18.dp))
                    .clickable { photoTarget = "banner"; profilePhotoPicker.launch(arrayOf("image/*")) }
                if (bannerUri.isNullOrBlank()) CountrysideBanner(bannerModifier)
                else LocalPhoto(bannerUri!!, bannerModifier)
                Column(Modifier.padding(horizontal = 8.dp, vertical = 13.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("TREASURE CHEST", style = MaterialTheme.typography.labelMedium, color = Brown.copy(alpha = .88f), fontWeight = FontWeight.Bold)
                        Text(if (accountBalance != null) "LATEST BALANCE" else "BALANCE NOT SET", color = Moss, style = MaterialTheme.typography.labelSmall)
                    }
                    Text(accountBalance?.let { money(it.amountPaise) } ?: "—", style = MaterialTheme.typography.headlineLarge, color = Woodland, fontWeight = FontWeight.Medium)
                    if (accountBalance == null) Text("Turn on Messages notifications in Cabin to show the latest reported balance here.", color = Brown.copy(alpha = .88f), style = MaterialTheme.typography.bodySmall)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Monthly recorded net", color = Brown.copy(alpha = .88f), style = MaterialTheme.typography.labelMedium)
                        Text(money(income - expense), color = Woodland, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        BalancePill("↗ Received", money(income), Modifier.weight(1f), Sage)
                        BalancePill("↘ Spent", money(expense), Modifier.weight(1f), Peach)
                    }
                }
            }
        }
        item {
            val goal = goals.firstOrNull()
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color(0xFFE3EDE0),
                shape = RoundedCornerShape(22.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, Sage.copy(alpha = .75f))
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Box(Modifier.size(48.dp).clip(CircleShape).background(Ivory), contentAlignment = Alignment.Center) {
                        Text("🧭", fontSize = 25.sp)
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Grand Line Progress", style = MaterialTheme.typography.titleMedium, color = Woodland, fontWeight = FontWeight.Bold)
                            if (goal != null) Text("${if (goal.targetPaise == 0L) 0 else (goal.savedPaise * 100 / goal.targetPaise).coerceIn(0, 100)}%", style = MaterialTheme.typography.labelMedium, color = Moss, fontWeight = FontWeight.Bold)
                        }
                        val progress = goal?.let { if (it.targetPaise == 0L) 0f else (it.savedPaise.toFloat() / it.targetPaise).coerceIn(0f, 1f) } ?: 0f
                        LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape), color = Leaf, trackColor = Ivory)
                        Text(
                            goal?.let { "${money(it.savedPaise)} saved of ${money(it.targetPaise)} · ${it.name}" } ?: "Set a savings goal and watch it grow",
                            color = Woodland,
                            style = MaterialTheme.typography.bodySmall
                        )
                        TextButton(onClick = { if (goal == null) onLimits() else contributionGoal = goal }) {
                            Text(if (goal == null) "Set a goal" else "＋ Add savings", color = Woodland)
                        }
                    }
                }
            }
        }
        item { Text("Monthly Overview", style = MaterialTheme.typography.titleLarge, color = Woodland, fontWeight = FontWeight.Bold) }
        item {
            Surface(color = Ivory, shape = RoundedCornerShape(20.dp), shadowElevation = 1.dp, border = androidx.compose.foundation.BorderStroke(1.dp, Paper.copy(alpha = .65f))) {
                Column {
                    Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) { Text("Income", color = Brown.copy(alpha = .88f)); Text(money(income), color = Moss, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall) }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) { Text("Expenses", color = Brown.copy(alpha = .88f)); Text(money(expense), color = TerracottaInk, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall) }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) { Text("Savings", color = Brown.copy(alpha = .88f)); Text(money(income - expense), color = Woodland, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall) }
                    }
                    Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp)) {
                        MiniMonthlyBars(items)
                    }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Spending Categories", style = MaterialTheme.typography.titleLarge, color = Woodland, fontWeight = FontWeight.Bold)
                Text("See Voyage  ›", color = Woodland, modifier = Modifier.clickable(onClick = onVoyage))
            }
        }
        if (expenseByCategory.isNotEmpty()) item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                expenseByCategory.chunked(2).forEach { rowCategories ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        rowCategories.forEach { (category, amount) ->
                            val tint = categoryTint(category)
                            Column(
                                Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).background(tint.copy(alpha = .48f))
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(categoryMark(category), fontSize = 19.sp)
                                    Text("${if (expense == 0L) 0 else amount * 100 / expense}%", color = Woodland.copy(alpha = .75f), style = MaterialTheme.typography.labelSmall)
                                }
                                Text(category, color = Woodland, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                Text(money(amount), color = Brown, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                        if (rowCategories.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        } else item { Text("Your spending categories will appear here as you add expenses.", color = Brown.copy(alpha = .84f)) }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Recent Logbook", style = MaterialTheme.typography.titleLarge, color = Woodland, fontWeight = FontWeight.Bold)
                Text("Full Logbook  ›", color = Woodland, modifier = Modifier.clickable(onClick = onJournal))
            }
        }
        if (items.isEmpty()) {
            item { EmptyGarden { onAdd(TransactionType.EXPENSE) } }
        } else {
            items(items.take(4), key = { it.id }) { TransactionRow(it) }
        }
    }
    contributionGoal?.let { goal -> GoalContributionDialog(
        goal = goal,
        onDismiss = { contributionGoal = null },
        onSave = { amount -> onContribute(goal, amount); contributionGoal = null }
    ) }
}

@Composable
private fun GoalContributionDialog(goal: SavingsGoalEntity, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var amount by remember(goal.id) { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add savings to ${goal.name}") },
        text = { OutlinedTextField(amount, { amount = it }, label = { Text("Amount (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true) },
        confirmButton = { Button(onClick = { onSave(amount) }, enabled = amount.toBigDecimalOrNull()?.let { it > java.math.BigDecimal.ZERO } == true) { Text("Add to goal") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        containerColor = Ivory
    )
}

@Composable
private fun BalancePill(title: String, value: String, modifier: Modifier, tint: Color) {
    Column(modifier.clip(RoundedCornerShape(18.dp)).background(tint.copy(alpha = .28f)).padding(13.dp)) {
        Text(title, color = tint, style = MaterialTheme.typography.labelMedium)
        Spacer(Modifier.height(4.dp))
        Text(value, color = Woodland, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun MiniMonthlyBars(items: List<TransactionEntity>) {
    val months = (5 downTo 0).map { offset ->
        val start = java.util.Calendar.getInstance().apply { set(java.util.Calendar.DAY_OF_MONTH, 1); set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0); set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0); add(java.util.Calendar.MONTH, -offset) }
        val end = (start.clone() as java.util.Calendar).apply { add(java.util.Calendar.MONTH, 1) }
        val records = items.filter { it.reviewStatus == "CONFIRMED" && it.occurredAt in start.timeInMillis until end.timeInMillis }
        records.filter { it.type == TransactionType.INCOME }.sumOf { it.amountPaise } to records.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountPaise }
    }
    val max = months.maxOfOrNull { maxOf(it.first, it.second) }?.coerceAtLeast(1L) ?: 1L
    Row(Modifier.fillMaxWidth()) {
        months.forEachIndexed { index, values ->
            val calendar = java.util.Calendar.getInstance().apply { set(java.util.Calendar.DAY_OF_MONTH, 1); add(java.util.Calendar.MONTH, -(5 - index)) }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Canvas(Modifier.fillMaxWidth().height(72.dp)) {
                    val center = size.width / 2f
                    val barWidth = (size.width * .22f).coerceAtMost(12.dp.toPx())
                    val gap = 2.dp.toPx()
                    val incomeHeight = size.height * (values.first.toFloat() / max).coerceIn(0f, 1f)
                    val expenseHeight = size.height * (values.second.toFloat() / max).coerceIn(0f, 1f)
                    drawRoundRect(Leaf.copy(alpha = .9f), Offset(center - gap / 2f - barWidth, size.height - incomeHeight), Size(barWidth, incomeHeight), CornerRadius(barWidth / 2f))
                    drawRoundRect(Peach.copy(alpha = .95f), Offset(center + gap / 2f, size.height - expenseHeight), Size(barWidth, expenseHeight), CornerRadius(barWidth / 2f))
                }
                Text(SimpleDateFormat("MMM", Locale.getDefault()).format(calendar.time), color = Brown.copy(alpha = .9f), style = MaterialTheme.typography.labelSmall, maxLines = 1)
            }
        }
    }
}

@Composable
private fun CountrysideBanner(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        drawRect(Color(0xFFB9DCE5))
        drawCircle(Color(0xFFF2CF78), radius = size.minDimension * .14f, center = Offset(size.width * .82f, size.height * .27f))
        val farHill = Path().apply {
            moveTo(0f, size.height * .75f)
            cubicTo(size.width * .2f, size.height * .38f, size.width * .42f, size.height * .48f, size.width * .58f, size.height * .72f)
            cubicTo(size.width * .76f, size.height * .35f, size.width * .9f, size.height * .55f, size.width, size.height * .45f)
            lineTo(size.width, size.height); lineTo(0f, size.height); close()
        }
        drawPath(farHill, Color(0xFFA8BFA0))
        val nearHill = Path().apply {
            moveTo(0f, size.height * .82f)
            cubicTo(size.width * .3f, size.height * .58f, size.width * .42f, size.height * .98f, size.width * .68f, size.height * .72f)
            cubicTo(size.width * .82f, size.height * .56f, size.width * .9f, size.height * .65f, size.width, size.height * .54f)
            lineTo(size.width, size.height); lineTo(0f, size.height); close()
        }
        drawPath(nearHill, Color(0xFF7FA383))
        drawCircle(Color(0xFF455B49), size.height * .09f, Offset(size.width * .17f, size.height * .64f))
        drawRect(Color(0xFF455B49), Offset(size.width * .155f, size.height * .64f), androidx.compose.ui.geometry.Size(size.height * .03f, size.height * .27f))
        drawCircle(Color(0xFF6E9778), size.height * .14f, Offset(size.width * .17f, size.height * .55f))
        drawCircle(Color(0xFF6E9778), size.height * .11f, Offset(size.width * .1f, size.height * .61f))
        drawCircle(Color(0xFF6E9778), size.height * .11f, Offset(size.width * .24f, size.height * .61f))
        drawRect(Color(0xFFDDA58D), Offset(size.width * .72f, size.height * .62f), androidx.compose.ui.geometry.Size(size.width * .11f, size.height * .23f))
        val roof = Path().apply { moveTo(size.width * .69f, size.height * .63f); lineTo(size.width * .775f, size.height * .48f); lineTo(size.width * .86f, size.height * .63f); close() }
        drawPath(roof, Color(0xFFD77C66))
    }
}

@Composable
internal fun LocalPhoto(uriString: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var bitmap by remember(uriString) { mutableStateOf<android.graphics.Bitmap?>(null) }
    LaunchedEffect(uriString) {
        bitmap = withContext(Dispatchers.IO) {
            runCatching { context.contentResolver.openInputStream(Uri.parse(uriString))?.use(BitmapFactory::decodeStream) }.getOrNull()
        }
    }
    bitmap?.let { Image(bitmap = it.asImageBitmap(), contentDescription = "Selected photo", modifier = modifier, contentScale = ContentScale.Crop) }
        ?: Box(modifier.background(Sage.copy(alpha = .55f)), contentAlignment = Alignment.Center) { Text("Photo unavailable", color = Woodland) }
}

@Composable
private fun QuickAction(title: String, mark: String, modifier: Modifier, onClick: () -> Unit) {
    Surface(modifier = modifier.clickable(onClick = onClick), color = Ivory, shape = RoundedCornerShape(20.dp), shadowElevation = 1.dp) {
        Row(Modifier.padding(horizontal = 15.dp, vertical = 15.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.size(34.dp).clip(CircleShape).background(Sage.copy(alpha = .35f)), contentAlignment = Alignment.Center) {
                Text(mark, color = Woodland, fontWeight = FontWeight.Bold)
            }
            Text(title, color = Woodland, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun EmptyGarden(onAdd: () -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Ivory).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("🌱", style = MaterialTheme.typography.displaySmall)
        Spacer(Modifier.height(8.dp))
        Text("A fresh page", style = MaterialTheme.typography.titleLarge, color = Woodland, fontWeight = FontWeight.Bold)
        Text("Your first entry will help your money garden grow.", color = Brown.copy(alpha = .88f))
        Spacer(Modifier.height(14.dp))
        Button(onClick = onAdd, colors = ButtonDefaults.buttonColors(containerColor = Moss)) { Text("Add your first entry") }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun JournalScreen(items: List<TransactionEntity>, onDelete: (TransactionEntity) -> Unit, onEdit: (TransactionEntity) -> Unit, onReview: (Long, Boolean) -> Unit) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("All") }
    var categoryFilter by remember { mutableStateOf("All categories") }
    var dateFilter by remember { mutableStateOf("Any date") }
    var newestFirst by remember { mutableStateOf(true) }
    var showFilters by remember { mutableStateOf(false) }
    val monthStart = remember { java.util.Calendar.getInstance().apply { set(java.util.Calendar.DAY_OF_MONTH, 1); set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0); set(java.util.Calendar.SECOND, 0) }.timeInMillis }
    val cutoff = System.currentTimeMillis() - 30L * 24 * 60 * 60 * 1000
    val categories = listOf("All categories") + items.map { it.category }.distinct().sorted()
    val visible = items.filter { it.reviewStatus != "REJECTED" }
        .filter { it.merchant.contains(query, true) || it.category.contains(query, true) || it.description.contains(query, true) || it.notes.contains(query, true) }
        .filter { filter == "All" || (filter == "Income" && it.type == TransactionType.INCOME) || (filter == "Expense" && it.type == TransactionType.EXPENSE) }
        .filter { categoryFilter == "All categories" || it.category == categoryFilter }
        .filter { dateFilter == "Any date" || (dateFilter == "This month" && it.occurredAt >= monthStart) || (dateFilter == "Last 30 days" && it.occurredAt >= cutoff) }
        .let { if (newestFirst) it.sortedByDescending(TransactionEntity::occurredAt) else it.sortedBy(TransactionEntity::occurredAt) }
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(22.dp))
        Text("Logbook", style = MaterialTheme.typography.headlineMedium, color = Woodland, fontWeight = FontWeight.Bold)
        Text("Captain’s transaction ledger", color = Brown.copy(alpha = .88f))
        Spacer(Modifier.height(15.dp))
        OutlinedTextField(query, { query = it }, modifier = Modifier.fillMaxWidth(), placeholder = { Text("Search merchants, crew, or entries…") }, singleLine = true, shape = RoundedCornerShape(14.dp), leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Moss) })
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = { showFilters = true }) {
                Icon(Icons.Default.FilterList, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                val activeCount = listOf(filter != "All", categoryFilter != "All categories", dateFilter != "Any date", !newestFirst).count { it }
                Text(if (activeCount == 0) "Filters" else "Filters · $activeCount")
            }
        }
        if (visible.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(if (items.isEmpty()) "Your journal is ready for its first entry 🌱" else "No entries match this search.", color = Brown.copy(alpha = .88f)) }
        } else {
            val grouped = visible.groupBy { SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault()).format(Date(it.occurredAt)) }
            LazyColumn(contentPadding = PaddingValues(bottom = 100.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                grouped.forEach { (label, entries) ->
                    item(key = "day-$label") {
                val dayIncome = entries.filter { it.type == TransactionType.INCOME && it.reviewStatus == "CONFIRMED" }.sumOf { it.amountPaise }
                        val dayExpense = entries.filter { it.type == TransactionType.EXPENSE && it.reviewStatus == "CONFIRMED" }.sumOf { it.amountPaise }
                        val day = java.util.Calendar.getInstance().apply { timeInMillis = entries.first().occurredAt }
                        val today = java.util.Calendar.getInstance()
                        val heading = if (day.get(java.util.Calendar.YEAR) == today.get(java.util.Calendar.YEAR) && day.get(java.util.Calendar.DAY_OF_YEAR) == today.get(java.util.Calendar.DAY_OF_YEAR)) "TODAY · ${SimpleDateFormat("d MMM", Locale.getDefault()).format(day.time)}" else label.uppercase(Locale.getDefault())
                        Row(Modifier.fillMaxWidth().padding(top = 8.dp, start = 3.dp, end = 3.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(heading, color = Woodland, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            Text((if (dayIncome - dayExpense >= 0) "+" else "−") + money(kotlin.math.abs(dayIncome - dayExpense)), color = if (dayIncome - dayExpense >= 0) Moss else TerracottaInk, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    items(entries, key = { it.id }) { row ->
                    var confirm by remember { mutableStateOf(false) }
                    TransactionRow(row, Modifier.clickable { onEdit(row) }, onDelete = { confirm = true })
                    if (row.reviewStatus.startsWith("PENDING")) Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(if (row.reviewStatus == "PENDING_DUPLICATE") "Possible duplicate · please check" else "Needs review · direction is uncertain", color = TerracottaInk, style = MaterialTheme.typography.bodySmall)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { onEdit(row) }, modifier = Modifier.weight(1f)) { Text("Review", maxLines = 1, softWrap = false) }
                            TextButton(onClick = { onReview(row.id, false) }, modifier = Modifier.weight(1f)) { Text("Ignore", maxLines = 1, softWrap = false) }
                        }
                    }
                    if (confirm) AlertDialog(onDismissRequest = { confirm = false }, title = { Text("Remove this entry?") }, text = { Text("${row.merchant} · ${money(row.amountPaise)}") }, confirmButton = { TextButton(onClick = { onDelete(row); confirm = false }) { Text("Delete") } }, dismissButton = { TextButton(onClick = { confirm = false }) { Text("Keep") } })
                    }
                }
            }
        }
    }
    if (showFilters) ModalBottomSheet(onDismissRequest = { showFilters = false }, containerColor = Ivory) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Filter logbook", style = MaterialTheme.typography.titleLarge, color = Woodland, fontWeight = FontWeight.Bold)
                IconButton(onClick = { showFilters = false }) { Icon(Icons.Default.Close, contentDescription = "Close filters") }
            }
            Text("Entry type", color = Woodland, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("All", "Income", "Expense").forEach { label -> FilterChip(filter == label, { filter = label }, label = { Text(label) }) } }
            Text("Category", color = Woodland, fontWeight = FontWeight.SemiBold)
            Column(Modifier.heightIn(max = 140.dp)) { LazyColumn { items(categories) { label -> FilterChip(categoryFilter == label, { categoryFilter = label }, label = { Text(if (label == "All categories") "All categories" else label) }) } } }
            Text("Date range", color = Woodland, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { listOf("Any date", "This month", "Last 30 days").forEach { label -> FilterChip(dateFilter == label, { dateFilter = label }, label = { Text(label) }) } }
            Text("Sort order", color = Woodland, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf(true to "Newest first", false to "Oldest first").forEach { (newest, label) -> FilterChip(newestFirst == newest, { newestFirst = newest }, label = { Text(label) }) } }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = { filter = "All"; categoryFilter = "All categories"; dateFilter = "Any date"; newestFirst = true }) { Text("Clear filters") }
                Button(onClick = { showFilters = false }, colors = ButtonDefaults.buttonColors(containerColor = Woodland)) { Text("Done") }
            }
        }
    }
}

@Composable
private fun TransactionRow(item: TransactionEntity, modifier: Modifier = Modifier, onDelete: (() -> Unit)? = null) {
    val positive = item.type == TransactionType.INCOME
    val iconTint = categoryTint(item.category)
    Surface(modifier.fillMaxWidth(), color = Ivory, shape = RoundedCornerShape(18.dp), shadowElevation = .5.dp, border = androidx.compose.foundation.BorderStroke(1.dp, if (positive) Sage.copy(alpha = .7f) else iconTint)) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(42.dp).clip(CircleShape).background(if (positive) Color(0xFFE3EDE0) else iconTint.copy(alpha = .45f)).border(1.dp, if (positive) Sage else iconTint, CircleShape), contentAlignment = Alignment.Center) {
                Text(if (positive) "↙" else categoryMark(item.category), color = Woodland, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(item.merchant, color = Woodland, fontWeight = FontWeight.SemiBold)
                Text("${item.category} · ${dateTimeLabel(item.occurredAt, item.source)}", color = Brown.copy(alpha = .82f), style = MaterialTheme.typography.bodySmall)
            }
            Text((if (positive) "+" else "−") + money(item.amountPaise), color = if (positive) Moss else TerracottaInk, fontWeight = FontWeight.Medium, style = MaterialTheme.typography.titleSmall)
            if (onDelete != null) IconButton(onClick = onDelete) { Icon(Icons.Default.Delete, contentDescription = "Delete transaction", tint = Brown.copy(alpha = .84f)) }
        }
    }
}

private data class MonthFlow(val label: String, val income: Long, val expense: Long)

@Composable
private fun MetricTile(label: String, value: String, caption: String, tint: Color, ink: Color, modifier: Modifier = Modifier) {
    Column(modifier.clip(RoundedCornerShape(18.dp)).background(tint).border(1.dp, ink.copy(alpha = .13f), RoundedCornerShape(18.dp)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, color = Woodland, style = MaterialTheme.typography.labelMedium)
        Text(value, color = ink, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false)
        Text(caption, color = Brown.copy(alpha = .84f), style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun SectionCard(title: String, subtitle: String, content: @Composable ColumnScope.() -> Unit) {
    Surface(color = Ivory, shape = RoundedCornerShape(22.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Paper.copy(alpha = .68f))) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Column { Text(title, color = Woodland, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold); Text(subtitle, color = Brown.copy(alpha = .82f), style = MaterialTheme.typography.bodySmall) }
            content()
        }
    }
}

@Composable
private fun MonthlyFlowChart(values: List<MonthFlow>) {
    val max = values.maxOfOrNull { maxOf(it.income, it.expense) }?.coerceAtLeast(1L) ?: 1L
    Canvas(Modifier.fillMaxWidth().height(148.dp)) {
        val topPad = 7.dp.toPx(); val bottomPad = 4.dp.toPx()
        val chartHeight = size.height - topPad - bottomPad
        repeat(4) { line ->
            val y = topPad + chartHeight * line / 3f
            drawLine(Paper.copy(alpha = .58f), Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
        }
        val slot = size.width / values.size
        val bar = slot * .22f
        values.forEachIndexed { index, month ->
            val center = slot * index + slot / 2f
            val incomeHeight = chartHeight * month.income.toFloat() / max
            val expenseHeight = chartHeight * month.expense.toFloat() / max
            drawRoundRect(Leaf, Offset(center - bar - 2.dp.toPx(), topPad + chartHeight - incomeHeight), Size(bar, incomeHeight), CornerRadius(bar / 2))
            drawRoundRect(Peach, Offset(center + 2.dp.toPx(), topPad + chartHeight - expenseHeight), Size(bar, expenseHeight), CornerRadius(bar / 2))
        }
    }
    Row(Modifier.fillMaxWidth()) {
        values.forEach { month ->
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Text(month.label, color = Brown.copy(alpha = .8f), style = MaterialTheme.typography.labelSmall, maxLines = 1)
            }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        ChartLegend("Income", Leaf)
        ChartLegend("Expenses", Peach)
    }
}

@Composable
private fun SpendingTrendChart(values: List<MonthFlow>) {
    val max = values.maxOfOrNull { it.expense }?.coerceAtLeast(1L) ?: 1L
    Canvas(Modifier.fillMaxWidth().height(112.dp)) {
        repeat(4) { line ->
            val y = size.height * line / 3f
            drawLine(Paper.copy(alpha = .5f), Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
        }
        val points = values.mapIndexed { index, month ->
            val x = if (values.size < 2) size.width / 2 else size.width * index / (values.size - 1)
            Offset(x, size.height - (month.expense.toFloat() / max * (size.height - 10.dp.toPx())) - 5.dp.toPx())
        }
        if (points.size > 1) {
            val path = Path().apply { moveTo(points.first().x, points.first().y); points.drop(1).forEach { lineTo(it.x, it.y) } }
            drawPath(path, Woodland, style = Stroke(width = 2.5.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
        }
        points.forEach { drawCircle(Ivory, 5.dp.toPx(), it); drawCircle(Moss, 3.dp.toPx(), it) }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { values.forEach { Text(it.label, color = Brown.copy(alpha = .8f), style = MaterialTheme.typography.labelSmall) } }
}

@Composable
private fun ChartLegend(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(9.dp).clip(CircleShape).background(color))
        Text(label, color = Brown.copy(alpha = .78f), style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun CategoryDonut(values: List<Pair<String, Long>>, modifier: Modifier = Modifier) {
    val total = values.sumOf { it.second }
    Canvas(modifier) {
        if (total <= 0L) return@Canvas
        var startAngle = -90f
        val colors = values.map { categoryTint(it.first) }
        values.forEachIndexed { index, item ->
            val sweep = (item.second.toFloat() / total * 360f).coerceAtLeast(2f)
            drawArc(color = colors[index], startAngle = startAngle, sweepAngle = sweep, useCenter = false, style = Stroke(width = 21.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Butt))
            startAngle += sweep
        }
    }
}

@Composable
private fun InsightsScreen(items: List<TransactionEntity>, recurring: List<com.logpose.app.data.local.RecurringEntity>) {
    var showCalendar by remember { mutableStateOf(false) }
    var period by remember { mutableStateOf("This month") }
    if (showCalendar) {
        CalendarScreen(items, recurring, onBack = { showCalendar = false })
        return
    }
    val now = remember { java.util.Calendar.getInstance() }
    val startCalendar = (now.clone() as java.util.Calendar).apply { set(java.util.Calendar.DAY_OF_MONTH, 1); set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0); set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0) }
    when (period) { "Last month" -> startCalendar.add(java.util.Calendar.MONTH, -1); "Last 3 months" -> startCalendar.add(java.util.Calendar.MONTH, -2); "This year" -> { startCalendar.set(java.util.Calendar.MONTH, 0); startCalendar.set(java.util.Calendar.DAY_OF_MONTH, 1) } }
    val start = startCalendar.timeInMillis
    val endCalendar = if (period == "Last month") (startCalendar.clone() as java.util.Calendar).apply { add(java.util.Calendar.MONTH, 1) }
        else (now.clone() as java.util.Calendar).apply { set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0); set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0); add(java.util.Calendar.DAY_OF_YEAR, 1) }
    val nextStart = endCalendar.timeInMillis
    val previousDuration = (nextStart - start).coerceAtLeast(1L)
    val previousStart = start - previousDuration
    val currentExpenses = items.filter { it.reviewStatus == "CONFIRMED" && it.type == TransactionType.EXPENSE && it.occurredAt in start until nextStart }
    val previousExpenses = items.filter { it.reviewStatus == "CONFIRMED" && it.type == TransactionType.EXPENSE && it.occurredAt in previousStart until start }
    val month = currentExpenses
    val total = month.sumOf { it.amountPaise }
    val previousTotal = previousExpenses.sumOf { it.amountPaise }
    val currentIncome = items.filter { it.reviewStatus == "CONFIRMED" && it.type == TransactionType.INCOME && it.occurredAt in start until nextStart }.sumOf { it.amountPaise }
    val rangeChange = if (previousTotal == 0L) null else ((total - previousTotal) * 100 / previousTotal)
    val byCategory = month.groupBy { it.category }.mapValues { entry -> entry.value.sumOf { it.amountPaise } }.toList().sortedByDescending { it.second }
    val monthHistory = (5 downTo 0).map { offset ->
        val monthStart = java.util.Calendar.getInstance().apply { set(java.util.Calendar.DAY_OF_MONTH, 1); set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0); set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0); add(java.util.Calendar.MONTH, -offset) }
        val monthEnd = (monthStart.clone() as java.util.Calendar).apply { add(java.util.Calendar.MONTH, 1) }
        val rows = items.filter { it.reviewStatus == "CONFIRMED" && it.occurredAt in monthStart.timeInMillis until monthEnd.timeInMillis }
        MonthFlow(SimpleDateFormat("MMM", Locale.getDefault()).format(monthStart.time), rows.filter { it.type == TransactionType.INCOME }.sumOf { it.amountPaise }, rows.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountPaise })
    }
    val savingsRate = if (currentIncome <= 0L) 0L else ((currentIncome - total) * 100 / currentIncome).coerceIn(-999, 100)
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Text("Voyage Report", style = MaterialTheme.typography.headlineMedium, color = Woodland, fontWeight = FontWeight.Bold)
            Text("Your money’s journey, month by month.", color = Brown.copy(alpha = .88f))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) { items(listOf("This month", "Last month", "Last 3 months", "This year")) { value -> FilterChip(selected = period == value, onClick = { period = value }, label = { Text(value) }, colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Sage.copy(alpha = .5f), selectedLabelColor = Woodland)) } }
            TextButton(onClick = { showCalendar = true }) { Icon(Icons.Default.DateRange, contentDescription = null); Spacer(Modifier.width(6.dp)); Text("Financial calendar") }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricTile("Income", money(currentIncome), "received", Color(0xFFE3EDE0), Moss, Modifier.weight(1f))
                    MetricTile("Expenses", money(total), "spent", Color(0xFFF7DFD8), TerracottaInk, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricTile("Net savings", money(currentIncome - total), "income less spending", Color(0xFFFCF4DC), Woodland, Modifier.weight(1f))
                    MetricTile("Savings rate", "$savingsRate%", "of recorded income", Color(0xFFE9F4F7), Woodland, Modifier.weight(1f))
                }
            }
        }
        item { SectionCard("Income vs Expenses", "Last six months") { MonthlyFlowChart(monthHistory) } }
        item { SectionCard("Spending Trend", rangeChange?.let { if (it > 0) "$it% above the previous period" else if (it < 0) "${-it}% below the previous period" else "About the same as the previous period" } ?: "Add more history to compare periods") { SpendingTrendChart(monthHistory) } }
        item {
            SectionCard("Category Breakdown", "$period · ${month.size} recorded expenses") {
                if (byCategory.isEmpty()) Text("Add an expense to see your category breakdown.", color = Brown.copy(alpha = .88f))
                else Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    CategoryDonut(byCategory, Modifier.size(136.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        byCategory.take(5).forEach { (category, amount) ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                Box(Modifier.size(9.dp).clip(CircleShape).background(categoryTint(category)))
                                Column(Modifier.weight(1f)) { Text(category, color = Woodland, style = MaterialTheme.typography.labelMedium); Text(if (total == 0L) money(amount) else "${amount * 100 / total}% · ${money(amount)}", color = Brown.copy(alpha = .84f), style = MaterialTheme.typography.labelSmall) }
                            }
                        }
                    }
                }
            }
        }
        item {
            val lead = byCategory.firstOrNull()
            val dailyAverage = total / ((nextStart - start) / 86_400_000L).coerceAtLeast(1L)
            SectionCard("Navigator’s Notes", "A quick look at this period") {
                Text(lead?.let { "${it.first} is your largest category at ${money(it.second)}." } ?: "Your report will take shape as you record transactions.", color = Woodland)
                Text("${month.size} expenses · average ${money(dailyAverage)} per day", color = Brown.copy(alpha = .88f))
                Text(rangeChange?.let { if (it > 0) "Spending is ${it}% above the previous period." else if (it < 0) "Spending is ${-it}% below the previous period." else "Spending matches the previous period." } ?: "Add previous-period records to see a comparison.", color = Brown.copy(alpha = .88f))
            }
        }
    }
}

@Composable
private fun SimpleScreen(title: String, subtitle: String, body: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Spacer(Modifier.height(16.dp))
        Icon(icon, contentDescription = null, tint = Moss, modifier = Modifier.size(36.dp))
        Text(title, style = MaterialTheme.typography.headlineMedium, color = Woodland, fontWeight = FontWeight.Bold)
        Text(subtitle, color = Brown.copy(alpha = .88f))
        Surface(color = Ivory, shape = RoundedCornerShape(24.dp)) { Text(body, Modifier.padding(20.dp), color = Brown) }
    }
}

@Composable
private fun AddTransactionDialog(initialType: TransactionType, existing: TransactionEntity?, customCategories: List<com.logpose.app.data.local.CategoryEntity>, onDismiss: () -> Unit, onSave: (String, TransactionType, String, String, String, Long) -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var amount by remember(existing) { mutableStateOf(existing?.amountPaise?.let { java.math.BigDecimal.valueOf(it, 2).toPlainString() }.orEmpty()) }
    var merchant by remember(existing) { mutableStateOf(existing?.merchant.orEmpty()) }
    var notes by remember(existing) { mutableStateOf(existing?.notes.orEmpty()) }
    var category by remember(existing) { mutableStateOf(existing?.category ?: "Food") }
    var occurredAt by remember(existing) { mutableLongStateOf(existing?.occurredAt ?: System.currentTimeMillis()) }
    var type by remember(initialType) { mutableStateOf(initialType) }
    var categoryExpanded by remember { mutableStateOf(false) }
    val error = amount.isNotBlank() && (amount.toBigDecimalOrNull()?.let { it <= java.math.BigDecimal.ZERO } != false)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add to your journal", color = Woodland) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = type == TransactionType.EXPENSE, onClick = { type = TransactionType.EXPENSE; if (category in incomeCategories || customCategories.any { it.name == category && it.type == "INCOME" }) category = "Food" }, label = { Text("Expense") })
                    FilterChip(selected = type == TransactionType.INCOME, onClick = { type = TransactionType.INCOME; if (category in expenseCategories || customCategories.any { it.name == category && it.type == "EXPENSE" }) category = "Salary" }, label = { Text("Income") })
                }
                OutlinedTextField(amount, { amount = it }, label = { Text("Amount (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), isError = error, supportingText = { if (error) Text("Enter an amount greater than zero") }, singleLine = true)
                Box {
                    OutlinedButton(onClick = { categoryExpanded = true }, modifier = Modifier.fillMaxWidth()) { Text("Category · $category") }
                    DropdownMenu(expanded = categoryExpanded, onDismissRequest = { categoryExpanded = false }) {
                        ((if (type == TransactionType.EXPENSE) expenseCategories else incomeCategories) + customCategories.filter { it.type == type.name }.map { it.name }).distinct().forEach { item -> DropdownMenuItem(text = { Text(item) }, onClick = { category = item; categoryExpanded = false }) }
                    }
                }
                OutlinedTextField(merchant, { merchant = it }, label = { Text(if (type == TransactionType.INCOME) "From (optional)" else "Merchant (optional)") }, singleLine = true)
                OutlinedTextField(notes, { notes = it }, label = { Text("Notes (optional)") }, minLines = 2)
                TextButton(onClick = {
                    val calendar = java.util.Calendar.getInstance().apply { timeInMillis = occurredAt }
                    android.app.DatePickerDialog(context, { _, year, month, day ->
                        val chosen = java.util.Calendar.getInstance().apply { timeInMillis = occurredAt; set(year, month, day) }
                        android.app.TimePickerDialog(context, { _, hour, minute -> chosen.set(java.util.Calendar.HOUR_OF_DAY, hour); chosen.set(java.util.Calendar.MINUTE, minute); occurredAt = chosen.timeInMillis }, chosen.get(java.util.Calendar.HOUR_OF_DAY), chosen.get(java.util.Calendar.MINUTE), false).show()
                    }, calendar.get(java.util.Calendar.YEAR), calendar.get(java.util.Calendar.MONTH), calendar.get(java.util.Calendar.DAY_OF_MONTH)).show()
                }) { Text("Date & time · ${SimpleDateFormat("d MMM, h:mm a", Locale.getDefault()).format(Date(occurredAt))}") }
            }
        },
        confirmButton = { Button(enabled = amount.toBigDecimalOrNull()?.let { it > java.math.BigDecimal.ZERO } == true, onClick = { onSave(amount, type, category, merchant, notes, occurredAt) }, colors = ButtonDefaults.buttonColors(containerColor = Moss)) { Text(if (existing == null) "Save entry" else "Save changes") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        containerColor = Ivory
    )
}

private val expenseCategories = listOf("Food", "Groceries", "Shopping", "Transport", "Bills", "Entertainment", "Health", "Education", "Travel", "Personal Care", "Rent", "Subscriptions", "Other")
private val incomeCategories = listOf("Salary", "Freelance", "Business", "Refund", "Gift", "Other Income")
private fun money(paise: Long): String = NumberFormat.getCurrencyInstance(Locale("en", "IN")).format(java.math.BigDecimal.valueOf(paise, 2))
private fun dateTimeLabel(epoch: Long, source: String = ""): String {
    val calendar = java.util.Calendar.getInstance().apply { timeInMillis = epoch }
    val day = SimpleDateFormat("d MMM", Locale.getDefault()).format(Date(epoch))
    val dateOnlyImport = source.equals("CSV", true) && calendar.get(java.util.Calendar.HOUR_OF_DAY) == 0 && calendar.get(java.util.Calendar.MINUTE) == 0 && calendar.get(java.util.Calendar.SECOND) == 0
    return if (dateOnlyImport) day else SimpleDateFormat("d MMM · h:mm:ss a", Locale.getDefault()).format(Date(epoch))
}
private fun categoryMark(category: String): String = when (category.lowercase()) { "food" -> "☕"; "groceries" -> "🥕"; "shopping" -> "🧺"; "transport" -> "🚲"; "bills" -> "🏡"; "health" -> "🌼"; else -> "✿" }
private fun categoryTint(category: String): Color = when (category.lowercase()) {
    "food" -> Color(0xFFFF9852)
    "groceries" -> Color(0xFF83B95D)
    "shopping", "personal care" -> Color(0xFFEF7293)
    "transport", "travel" -> Color(0xFF38A9C0)
    "bills", "rent" -> Color(0xFF6EAA73)
    "entertainment" -> Color(0xFF9C79D9)
    else -> Color(0xFFE5B843)
}
