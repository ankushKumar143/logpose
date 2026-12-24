package com.logpose.app.presentation

import android.app.DatePickerDialog
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color
import com.logpose.app.data.local.*
import com.logpose.app.presentation.theme.*
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

private val expenseCategories = listOf("Food", "Groceries", "Shopping", "Transport", "Bills", "Entertainment", "Health", "Education", "Travel", "Personal Care", "Rent", "Subscriptions", "Other")
private val incomeCategories = listOf("Salary", "Freelance", "Business", "Refund", "Gift", "Other Income")

@Composable
fun ManagementScreen(
    transactions: List<TransactionEntity>, budgets: List<BudgetEntity>, goals: List<SavingsGoalEntity>, recurring: List<RecurringEntity>,
    addBudget: (String, String, String) -> Unit, updateBudget: (BudgetEntity) -> Unit, deleteBudget: (BudgetEntity) -> Unit,
    addGoal: (String, String, String, Long?, String) -> Unit, updateGoal: (SavingsGoalEntity) -> Unit, contribute: (SavingsGoalEntity, String) -> Unit, withdraw: (SavingsGoalEntity, String) -> Unit, deleteGoal: (SavingsGoalEntity) -> Unit,
    addRecurring: (String, String, TransactionType, String, String, Long) -> Unit, updateRecurring: (RecurringEntity) -> Unit,
    completeRecurring: (RecurringEntity) -> Unit, toggleRecurring: (RecurringEntity) -> Unit, deleteRecurring: (RecurringEntity) -> Unit,
    initialTab: String = "Limits"
) {
    var tab by remember { mutableStateOf(initialTab) }
    var budgetEdit by remember { mutableStateOf<BudgetEntity?>(null) }
    var goalEdit by remember { mutableStateOf<SavingsGoalEntity?>(null) }
    var recurringEdit by remember { mutableStateOf<RecurringEntity?>(null) }
    var showBudget by remember { mutableStateOf(false) }
    var showGoal by remember { mutableStateOf(false) }
    var showRecurring by remember { mutableStateOf(false) }
    var contribution by remember { mutableStateOf<SavingsGoalEntity?>(null) }
    var withdrawal by remember { mutableStateOf(false) }
    val tabLabels = listOf("Limits", "Goals", "Recurring")
    val pagerState = rememberPagerState(initialPage = tabLabels.indexOf(initialTab).coerceAtLeast(0)) { tabLabels.size }
    val tabScope = rememberCoroutineScope()
    LaunchedEffect(initialTab) { if (initialTab == "Goals") { tab = "Goals"; if (goals.isEmpty()) { goalEdit = null; showGoal = true } } }
    LaunchedEffect(pagerState.currentPage) { tab = tabLabels[pagerState.currentPage] }
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(20.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Treasure Limits", style = MaterialTheme.typography.headlineMedium, color = Woodland, fontWeight = FontWeight.Bold)
                Text("Monthly caps & Grand Line goals", color = Brown.copy(alpha = .88f), style = MaterialTheme.typography.bodySmall)
            }
            Button(onClick = {
                when (tab) {
                    "Limits" -> { budgetEdit = null; showBudget = true }
                    "Goals" -> { goalEdit = null; showGoal = true }
                    else -> { recurringEdit = null; showRecurring = true }
                }
            }, contentPadding = PaddingValues(horizontal = 12.dp), colors = ButtonDefaults.buttonColors(containerColor = Woodland), shape = RoundedCornerShape(24.dp)) {
                Text(when (tab) { "Limits" -> "＋ New Limit"; "Goals" -> "＋ New Goal"; else -> "＋ Add Item" }, style = MaterialTheme.typography.labelMedium, maxLines = 1)
            }
        }
        Spacer(Modifier.height(12.dp))
        ScrollableTabRow(selectedTabIndex = pagerState.currentPage, containerColor = Cream, edgePadding = 0.dp) {
            tabLabels.forEachIndexed { index, label -> Tab(index == pagerState.currentPage, onClick = { tabScope.launch { pagerState.animateScrollToPage(index) } }, text = { Text(label) }) }
        }
        HorizontalPager(state = pagerState, modifier = Modifier.weight(1f).fillMaxWidth()) { page ->
              when (tabLabels[page]) {
                  "Limits" -> BudgetList(transactions, budgets, onAdd = { budgetEdit = null; showBudget = true }, onEdit = { budgetEdit = it; showBudget = true }, onDelete = deleteBudget, modifier = Modifier.fillMaxSize())
                  "Goals" -> GoalList(goals, onAdd = { goalEdit = null; showGoal = true }, onEdit = { goalEdit = it; showGoal = true }, onContribute = { contribution = it; withdrawal = false }, onWithdraw = { contribution = it; withdrawal = true }, onDelete = deleteGoal, modifier = Modifier.fillMaxSize())
                  else -> RecurringList(recurring, onAdd = { recurringEdit = null; showRecurring = true }, onEdit = { recurringEdit = it; showRecurring = true }, onComplete = completeRecurring, onToggle = toggleRecurring, onDelete = deleteRecurring, modifier = Modifier.fillMaxSize())
              }
        }
    }
    if (showBudget) BudgetDialog(budgetEdit, onDismiss = { showBudget = false }, onSave = { item -> if (budgetEdit == null || budgetEdit?.id == 0L) addBudget(item.name, item.category, item.limitPaise.toStringPaise()) else updateBudget(item); showBudget = false })
    if (showGoal) GoalDialog(goalEdit, onDismiss = { showGoal = false }, onSave = { name, target, saved, date, notes -> if (goalEdit == null) addGoal(name, target, saved, date, notes) else updateGoal(goalEdit!!.copy(name = name, targetPaise = target.toPaiseOrZero(), savedPaise = saved.toPaiseOrZero(), targetDate = date, notes = notes)); showGoal = false })
    if (showRecurring) RecurringDialog(recurringEdit, onDismiss = { showRecurring = false }, onSave = { item -> if (recurringEdit == null) addRecurring(item.name, item.amountPaise.toStringPaise(), item.type, item.category, item.frequency, item.nextDueAt) else updateRecurring(item); showRecurring = false })
    contribution?.let { item -> AmountDialog(if (withdrawal) "Withdraw from ${item.name}" else "Add to ${item.name}", onDismiss = { contribution = null }, onSave = { if (withdrawal) withdraw(item, it) else contribute(item, it); contribution = null }) }
}

@Composable
private fun BudgetList(transactions: List<TransactionEntity>, budgets: List<BudgetEntity>, onAdd: () -> Unit, onEdit: (BudgetEntity) -> Unit, onDelete: (BudgetEntity) -> Unit, modifier: Modifier = Modifier) {
    val monthStart = remember { Calendar.getInstance().apply { set(Calendar.DAY_OF_MONTH, 1); set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis }
    val expenses = transactions.filter { it.type == TransactionType.EXPENSE && it.reviewStatus == "CONFIRMED" && it.occurredAt >= monthStart }
    val totalLimit = budgets.filter { it.category.isBlank() }.sumOf { it.limitPaise }
    val monthlyBudget = budgets.firstOrNull { it.category.isBlank() } ?: BudgetEntity(name = "Monthly spending", category = "", limitPaise = 0)
    val totalSpent = expenses.sumOf { it.amountPaise }
    LazyColumn(modifier, contentPadding = PaddingValues(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            FeatureCard(Modifier.clickable { onEdit(monthlyBudget) }, containerColor = Color(0xFFF8F4E8)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("MONTHLY SPENDING LIMIT", color = Brown.copy(alpha = .88f), style = MaterialTheme.typography.labelMedium)
                        Text(if (totalLimit == 0L) "Not set" else cash(totalLimit), style = MaterialTheme.typography.headlineSmall, color = Woodland, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false)
                        Text("Spent · ${cash(totalSpent)}", color = Brown.copy(alpha = .88f), style = MaterialTheme.typography.bodySmall, maxLines = 1)
                    }
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("REMAINING", color = Brown.copy(alpha = .82f), style = MaterialTheme.typography.labelSmall)
                        Text(if (totalLimit == 0L) "—" else cash((totalLimit - totalSpent).coerceAtLeast(0L)), color = if (totalSpent >= totalLimit && totalLimit > 0) TerracottaInk else Moss, style = MaterialTheme.typography.titleMedium, maxLines = 1, softWrap = false)
                    }
                }
                if (totalLimit > 0) LinearProgressIndicator({ (totalSpent.toFloat() / totalLimit).coerceIn(0f, 1f) }, Modifier.fillMaxWidth().height(10.dp), color = if (totalSpent >= totalLimit) TerracottaInk else Leaf, trackColor = Paper.copy(alpha = .45f))
                if (totalLimit > 0) Text("${(totalSpent * 100 / totalLimit)}% of this month’s cap", color = Brown.copy(alpha = .88f), style = MaterialTheme.typography.bodySmall)
                OutlinedButton(onClick = { onEdit(monthlyBudget) }, modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 8.dp)) {
                    Text(if (totalLimit == 0L) "Set monthly limit" else "Edit monthly limit")
                }
            }
        }
        item { Text("Category Limits", color = Woodland, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
        if (budgets.isEmpty()) item { FeatureCard { Text("No limits set yet 🌱", color = Woodland) } }
        items(budgets, key = { "budget-${it.id}" }) { budget ->
            val spent = expenses.filter { budget.category.isBlank() || it.category.equals(budget.category, true) }.sumOf { it.amountPaise }
            val ratio = if (budget.limitPaise == 0L) 0f else spent.toFloat() / budget.limitPaise
            val over = spent > budget.limitPaise
            val accent = budgetAccent(budget.category)
            FeatureCard(Modifier.clickable { onEdit(budget) }, containerColor = budgetTint(budget.category), borderColor = accent.copy(alpha = .55f)) {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(Modifier.size(48.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = .82f)).border(1.dp, accent.copy(alpha = .35f), RoundedCornerShape(50)), contentAlignment = Alignment.Center) { Text(budgetMark(budget.category), fontSize = 20.sp) }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(if (budget.category.isBlank()) budget.name else budget.category, color = Woodland, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                            Text("${cash(spent)} / ${cash(budget.limitPaise)}", color = Brown, style = MaterialTheme.typography.bodySmall, maxLines = 1, softWrap = false)
                        }
                        Surface(modifier = Modifier.widthIn(min = 62.dp), color = if (over) Color(0xFFFFE1D9) else Color.White.copy(alpha = .76f), shape = RoundedCornerShape(99.dp), border = androidx.compose.foundation.BorderStroke(1.dp, if (over) TerracottaInk.copy(alpha = .30f) else accent.copy(alpha = .55f))) {
                            Text(if (over) "Over" else "${(ratio * 100).toInt()}%", Modifier.padding(horizontal = 10.dp, vertical = 8.dp), color = if (over) TerracottaInk else Woodland, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        }
                    }
                    LinearProgressIndicator({ ratio.coerceIn(0f, 1f) }, Modifier.fillMaxWidth().height(8.dp), color = if (over) TerracottaInk else accent, trackColor = Color.White.copy(alpha = .70f))
                    Text(if (over) "${cash(spent - budget.limitPaise)} over your monthly cap" else "${cash((budget.limitPaise - spent).coerceAtLeast(0L))} remaining this month", color = if (over) TerracottaInk else Woodland, style = MaterialTheme.typography.bodySmall, maxLines = 1, softWrap = false)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        TextButton(onClick = { onEdit(budget) }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(vertical = 4.dp)) { Text("Edit", maxLines = 1) }
                        TextButton(onClick = { onDelete(budget) }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(vertical = 4.dp)) { Text("Delete", maxLines = 1) }
                    }
                }
            }
        }
    }
}

@Composable
private fun GoalList(goals: List<SavingsGoalEntity>, onAdd: () -> Unit, onEdit: (SavingsGoalEntity) -> Unit, onContribute: (SavingsGoalEntity) -> Unit, onWithdraw: (SavingsGoalEntity) -> Unit, onDelete: (SavingsGoalEntity) -> Unit, modifier: Modifier = Modifier) {
    LazyColumn(modifier, contentPadding = PaddingValues(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("Grand Line Goals", color = Woodland, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
        if (goals.isEmpty()) item { FeatureCard { Text("Plant a savings goal and watch it grow 🌱", color = Woodland) } }
        items(goals, key = { "goal-${it.id}" }) { goal ->
            val progress = if (goal.targetPaise == 0L) 0f else (goal.savedPaise.toFloat() / goal.targetPaise).coerceIn(0f, 1f)
            FeatureCard {
                Text(goal.name, color = Woodland, fontWeight = FontWeight.Bold)
                Text("${cash(goal.savedPaise)} saved of ${cash(goal.targetPaise)}", color = Brown)
                goal.targetDate?.let { Text("Target · ${day(it)}", color = Brown.copy(alpha = .88f)) }
                if (goal.notes.isNotBlank()) Text(goal.notes, color = Brown.copy(alpha = .88f))
                LinearProgressIndicator({ progress }, Modifier.fillMaxWidth(), color = Moss, trackColor = Sage.copy(alpha = .25f))
                Text("${(progress * 100).toInt()}% grown", color = Brown.copy(alpha = .88f))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { Button(onClick = { onContribute(goal) }, colors = ButtonDefaults.buttonColors(containerColor = Woodland)) { Text("Add money") }; TextButton(onClick = { onWithdraw(goal) }) { Text("Withdraw") }; TextButton(onClick = { onEdit(goal) }) { Text("Edit") }; TextButton(onClick = { onDelete(goal) }) { Text("Delete") } }
            }
        }
    }
}

@Composable
private fun RecurringList(items: List<RecurringEntity>, onAdd: () -> Unit, onEdit: (RecurringEntity) -> Unit, onComplete: (RecurringEntity) -> Unit, onToggle: (RecurringEntity) -> Unit, onDelete: (RecurringEntity) -> Unit, modifier: Modifier = Modifier) {
    LazyColumn(modifier, contentPadding = PaddingValues(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("Recharge & renewals", color = Woodland, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
        if (items.isEmpty()) item {
            FeatureCard {
                Text("Track your phone recharge expiry", color = Woodland, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("Add the expiry date and LogPose will show exactly how many days are left. You can track rent and other renewals here too.", color = Brown)
                Button(onClick = onAdd, colors = ButtonDefaults.buttonColors(containerColor = Woodland)) { Text("Add a reminder") }
            }
        }
        items(items, key = { "repeat-${it.id}" }) { item ->
            val daysLeft = ChronoUnit.DAYS.between(
                LocalDate.now(),
                Instant.ofEpochMilli(item.nextDueAt).atZone(ZoneId.systemDefault()).toLocalDate()
            )
            val countdown = when {
                daysLeft < 0 -> "Expired ${-daysLeft} ${if (daysLeft == -1L) "day" else "days"} ago"
                daysLeft == 0L -> "Due today"
                daysLeft == 1L -> "1 day left"
                else -> "$daysLeft days left"
            }
            FeatureCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(item.name, color = Woodland, fontWeight = FontWeight.Bold); Text(if (item.enabled) "Active" else "Paused", color = if (item.enabled) Moss else Brown.copy(alpha = .8f)) }
                Text("${cash(item.amountPaise)} · ${item.frequency.lowercase().replaceFirstChar { it.uppercase() }}", color = Brown)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Expiry · ${day(item.nextDueAt)}", color = Brown.copy(alpha = .88f))
                    Surface(color = if (daysLeft <= 3) Color(0xFFFFE3D8) else Color(0xFFE3EDE0), shape = RoundedCornerShape(99.dp)) {
                        Text(countdown, Modifier.padding(horizontal = 10.dp, vertical = 6.dp), color = if (daysLeft <= 3) TerracottaInk else Woodland, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    TextButton(onClick = { onComplete(item) }, modifier = Modifier.weight(1f)) { Text(if (item.type == TransactionType.INCOME) "Mark received" else "Mark renewed", maxLines = 1, softWrap = false) }
                    TextButton(onClick = { onToggle(item) }) { Text(if (item.enabled) "Pause" else "Resume") }
                    TextButton(onClick = { onEdit(item) }) { Text("Edit") }
                    TextButton(onClick = { onDelete(item) }) { Text("Delete") }
                }
            }
        }
        item { Text("Reminders stay on this phone. LogPose won’t record a renewal unless you tap Mark renewed.", color = Brown.copy(alpha = .8f), style = MaterialTheme.typography.bodySmall) }
    }
}

@Composable
fun CalendarScreen(transactions: List<TransactionEntity>, recurring: List<RecurringEntity>, onBack: () -> Unit) {
    var monthEpoch by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var selectedDay by remember { mutableIntStateOf(Calendar.getInstance().get(Calendar.DAY_OF_MONTH)) }
    val month = Calendar.getInstance().apply { timeInMillis = monthEpoch; set(Calendar.DAY_OF_MONTH, 1); set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }
    val year = month.get(Calendar.YEAR); val monthIndex = month.get(Calendar.MONTH)
    val daysInMonth = month.getActualMaximum(Calendar.DAY_OF_MONTH)
    val firstOffset = month.get(Calendar.DAY_OF_WEEK) - 1
    val cells = (List(firstOffset) { 0 } + (1..daysInMonth).toList()).chunked(7).let { rows -> if (rows.last().size < 7) rows.dropLast(1) + listOf(rows.last() + List(7 - rows.last().size) { 0 }) else rows }
    val filtered = transactions.filter { it.reviewStatus == "CONFIRMED" && run { val c = Calendar.getInstance().apply { timeInMillis = it.occurredAt }; c.get(Calendar.YEAR) == year && c.get(Calendar.MONTH) == monthIndex } }
    val dayTotals = filtered.groupBy { Calendar.getInstance().apply { timeInMillis = it.occurredAt }.get(Calendar.DAY_OF_MONTH) }
    val selectedItems = filtered.filter { Calendar.getInstance().apply { timeInMillis = it.occurredAt }.get(Calendar.DAY_OF_MONTH) == selectedDay }
    val selectedRecurrence = recurring.filter { item -> item.enabled && Calendar.getInstance().apply { timeInMillis = item.nextDueAt }.let { it.get(Calendar.YEAR) == year && it.get(Calendar.MONTH) == monthIndex && it.get(Calendar.DAY_OF_MONTH) == selectedDay } }
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) { TextButton(onClick = onBack) { Text("‹ Voyage") }; Text("Financial Calendar", style = MaterialTheme.typography.titleLarge, color = Woodland, fontWeight = FontWeight.Bold) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { monthEpoch = Calendar.getInstance().apply { timeInMillis = monthEpoch; add(Calendar.MONTH, -1) }.timeInMillis }) { Text("‹") }
            Text(SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(Date(monthEpoch)), color = Woodland, fontWeight = FontWeight.Bold)
            TextButton(onClick = { monthEpoch = Calendar.getInstance().apply { timeInMillis = monthEpoch; add(Calendar.MONTH, 1) }.timeInMillis }) { Text("›") }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) { listOf("S", "M", "T", "W", "T", "F", "S").forEach { Text(it, Modifier.weight(1f), color = Brown.copy(alpha = .84f), textAlign = androidx.compose.ui.text.style.TextAlign.Center) } }
        cells.forEach { week ->
            Row(Modifier.fillMaxWidth()) {
                week.forEach { day ->
                    val dayItems = dayTotals[day].orEmpty()
                    val selected = selectedDay == day
                    Surface(onClick = { if (day > 0) selectedDay = day }, modifier = Modifier.weight(1f).padding(2.dp).height(52.dp), color = when { day == 0 -> Cream; selected -> Color(0xFFDCE6D5); dayItems.any { it.type == TransactionType.EXPENSE } -> Peach.copy(alpha = .24f); dayItems.any { it.type == TransactionType.INCOME } -> Sage.copy(alpha = .28f); else -> Ivory }, shape = RoundedCornerShape(12.dp)) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) { if (day > 0) Text(day.toString(), color = Woodland, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal); if (dayItems.isNotEmpty()) Text(if (dayItems.any { it.type == TransactionType.INCOME }) "•" else "·", color = Moss) }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Text("${selectedDay} ${SimpleDateFormat("MMMM", Locale.getDefault()).format(Date(monthEpoch))}", style = MaterialTheme.typography.titleMedium, color = Woodland, fontWeight = FontWeight.Bold)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
            items(selectedItems, key = { "calendar-${it.id}" }) { entry -> FeatureCard { Text("${entry.category} · ${entry.merchant}", color = Woodland, fontWeight = FontWeight.SemiBold); Text("${entry.type} · ${cash(entry.amountPaise)}", color = Brown) } }
            items(selectedRecurrence, key = { "calendar-recurring-${it.id}" }) { entry -> FeatureCard { Text("Upcoming · ${entry.name}", color = Woodland, fontWeight = FontWeight.SemiBold); Text(cash(entry.amountPaise), color = Brown) } }
            if (selectedItems.isEmpty() && selectedRecurrence.isEmpty()) item { Text("Nothing recorded this day yet.", color = Brown.copy(alpha = .84f)) }
        }
    }
}

@Composable
private fun FeatureCard(modifier: Modifier = Modifier, containerColor: Color = Ivory, borderColor: Color = Paper.copy(alpha = .65f), content: @Composable ColumnScope.() -> Unit) {
    Surface(modifier.fillMaxWidth(), color = containerColor, shape = RoundedCornerShape(20.dp), shadowElevation = 1.dp, border = androidx.compose.foundation.BorderStroke(1.dp, borderColor)) { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content) }
}

@Composable
private fun BudgetDialog(initial: BudgetEntity?, onDismiss: () -> Unit, onSave: (BudgetEntity) -> Unit) {
    var name by remember(initial) { mutableStateOf(initial?.name.orEmpty()) }
    var category by remember(initial) { mutableStateOf(initial?.category ?: "") }
    var amount by remember(initial) { mutableStateOf(initial?.limitPaise?.toStringPaise().orEmpty()) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(if (initial == null) "Add a spending limit" else "Edit limit") },
        text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { OutlinedTextField(name, { name = it }, label = { Text("Name") }); CategoryDropdown(category.ifBlank { "All categories" }, { category = if (it == "All categories") "" else it }, listOf("All categories", "Food", "Groceries", "Shopping", "Transport", "Bills", "Entertainment", "Health", "Education", "Travel", "Personal Care", "Rent", "Subscriptions", "Other")); OutlinedTextField(amount, { amount = it }, label = { Text("Limit (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)) } },
        confirmButton = { Button(onClick = { val paise = amount.toPaiseOrZero(); if (name.isNotBlank() && paise > 0) onSave(BudgetEntity(id = initial?.id ?: 0, name = name, category = category, limitPaise = paise)) }, enabled = name.isNotBlank() && amount.toPaiseOrZero() > 0) { Text("Save") } }, dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}

@Composable
private fun GoalDialog(initial: SavingsGoalEntity?, onDismiss: () -> Unit, onSave: (String, String, String, Long?, String) -> Unit) {
    val context = LocalContext.current
    var name by remember(initial) { mutableStateOf(initial?.name.orEmpty()) }; var target by remember(initial) { mutableStateOf(initial?.targetPaise?.toStringPaise().orEmpty()) }; var saved by remember(initial) { mutableStateOf(initial?.savedPaise?.toStringPaise().orEmpty()) }
    var targetDate by remember(initial) { mutableStateOf(initial?.targetDate) }; var notes by remember(initial) { mutableStateOf(initial?.notes.orEmpty()) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(if (initial == null) "New savings goal" else "Edit goal") }, text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { OutlinedTextField(name, { name = it }, label = { Text("Goal name") }); OutlinedTextField(target, { target = it }, label = { Text("Target (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)); OutlinedTextField(saved, { saved = it }, label = { Text("Already saved (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)); OutlinedTextField(notes, { notes = it }, label = { Text("Notes (optional)") }); TextButton(onClick = { val c = Calendar.getInstance().apply { timeInMillis = targetDate ?: System.currentTimeMillis() }; DatePickerDialog(context, { _, year, month, day -> targetDate = Calendar.getInstance().apply { set(year, month, day, 12, 0, 0) }.timeInMillis }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show() }) { Text(targetDate?.let { "Target date · ${day(it)}" } ?: "Choose target date (optional)") } } }, confirmButton = { Button(onClick = { if (name.isNotBlank() && target.toPaiseOrZero() > 0) onSave(name, target, saved, targetDate, notes) }, enabled = name.isNotBlank() && target.toPaiseOrZero() > 0) { Text("Save") } }, dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}

@Composable
private fun RecurringDialog(initial: RecurringEntity?, onDismiss: () -> Unit, onSave: (RecurringEntity) -> Unit) {
    val context = LocalContext.current
    var name by remember(initial) { mutableStateOf(initial?.name.orEmpty()) }; var amount by remember(initial) { mutableStateOf(initial?.amountPaise?.toStringPaise().orEmpty()) }
    var type by remember(initial) { mutableStateOf(initial?.type ?: TransactionType.EXPENSE) }; var category by remember(initial) { mutableStateOf(initial?.category ?: "Bills") }
    var frequency by remember(initial) { mutableStateOf(initial?.frequency ?: "MONTHLY") }; var due by remember(initial) { mutableLongStateOf(initial?.nextDueAt ?: System.currentTimeMillis()) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(if (initial == null) "Add recurring item" else "Edit recurring item") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(name, { name = it }, label = { Text("Name") }); OutlinedTextField(amount, { amount = it }, label = { Text("Amount (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
            Row { FilterChip(type == TransactionType.EXPENSE, { type = TransactionType.EXPENSE }, label = { Text("Expense") }); Spacer(Modifier.width(6.dp)); FilterChip(type == TransactionType.INCOME, { type = TransactionType.INCOME }, label = { Text("Income") }) }
            CategoryDropdown(category, { category = it }, if (type == TransactionType.EXPENSE) expenseCategories else incomeCategories)
            CategoryDropdown(frequency, { frequency = it }, listOf("DAILY", "WEEKLY", "MONTHLY", "YEARLY"))
            TextButton(onClick = { val calendar = Calendar.getInstance().apply { timeInMillis = due }; DatePickerDialog(context, { _, year, month, day -> due = Calendar.getInstance().apply { set(year, month, day, 9, 0, 0) }.timeInMillis }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show() }) { Text("Expiry / next renewal: ${day(due)}") }
        }
    }, confirmButton = { Button(onClick = { val paise = amount.toPaiseOrZero(); if (name.isNotBlank() && paise > 0) onSave((initial ?: RecurringEntity(name = name, amountPaise = paise, type = type, category = category, frequency = frequency, nextDueAt = due)).copy(name = name, amountPaise = paise, type = type, category = category, frequency = frequency, nextDueAt = due)) }, enabled = name.isNotBlank() && amount.toPaiseOrZero() > 0) { Text("Save") } }, dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}

@Composable
private fun CategoryDropdown(value: String, onChange: (String) -> Unit, options: List<String>) {
    var expanded by remember { mutableStateOf(false) }
    Box { OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) { Text(value) }; DropdownMenu(expanded, { expanded = false }) { options.forEach { DropdownMenuItem(text = { Text(it) }, onClick = { onChange(it); expanded = false }) } } }
}

@Composable
private fun AmountDialog(title: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var amount by remember { mutableStateOf("") }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(title) }, text = { OutlinedTextField(amount, { amount = it }, label = { Text("Amount (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)) }, confirmButton = { Button(enabled = amount.toPaiseOrZero() > 0, onClick = { onSave(amount) }) { Text("Add") } }, dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}

private fun String.toPaiseOrZero(): Long = runCatching { java.math.BigDecimal(trim().replace(",", "")).setScale(2, java.math.RoundingMode.UNNECESSARY).movePointRight(2).longValueExact() }.getOrDefault(0L)
private fun Long.toStringPaise(): String = java.math.BigDecimal.valueOf(this, 2).toPlainString()
private fun cash(paise: Long): String = NumberFormat.getCurrencyInstance(Locale("en", "IN")).format(java.math.BigDecimal.valueOf(paise, 2))
private fun day(epoch: Long): String = SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date(epoch))
private fun budgetTint(category: String): Color = when (category.lowercase()) {
    "food" -> Color(0xFFFFE4CF)
    "groceries" -> Color(0xFFE7F3D8)
    "shopping", "personal care" -> Color(0xFFF9DFE7)
    "transport", "travel" -> Color(0xFFDDF2F5)
    "bills", "rent" -> Color(0xFFE3F0DD)
    "entertainment" -> Color(0xFFEEE5FA)
    else -> Color(0xFFFFF1CC)
}
private fun budgetAccent(category: String): Color = when (category.lowercase()) {
    "food" -> Color(0xFFE78342)
    "groceries" -> Color(0xFF77A94E)
    "shopping", "personal care" -> Color(0xFFDA6383)
    "transport", "travel" -> Color(0xFF3295A7)
    "bills", "rent" -> Color(0xFF65995C)
    "entertainment" -> Color(0xFF8967C4)
    else -> Color(0xFFD4A433)
}
private fun budgetMark(category: String): String = when (category.lowercase()) {
    "food" -> "☕"; "groceries" -> "🥕"; "shopping" -> "🧺"; "transport" -> "🚲"; "bills" -> "🏡"; "travel" -> "🧭"; "health" -> "🌼"; else -> "✿"
}
