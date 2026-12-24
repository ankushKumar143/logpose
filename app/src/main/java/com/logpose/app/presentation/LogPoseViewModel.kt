package com.logpose.app.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.logpose.app.data.TransactionRepository
import com.logpose.app.data.local.TransactionEntity
import com.logpose.app.data.local.TransactionType
import com.logpose.app.data.local.BudgetEntity
import com.logpose.app.data.local.SavingsGoalEntity
import com.logpose.app.data.local.RecurringEntity
import com.logpose.app.data.local.CategoryEntity
import com.logpose.app.data.local.MerchantRuleEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class LogPoseViewModel @Inject constructor(private val repository: TransactionRepository) : ViewModel() {
    val transactions = repository.observeTransactions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val budgets = repository.observeBudgets().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val goals = repository.observeGoals().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val recurring = repository.observeRecurring().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val pending = repository.observePending().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val categories = repository.observeCategories().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val merchantRules = repository.observeMerchantRules().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun addTransaction(amount: String, type: TransactionType, category: String, merchant: String, notes: String) {
        val paise = parsePaise(amount) ?: return
        viewModelScope.launch {
            repository.add(TransactionEntity(
                amountPaise = paise,
                type = type,
                category = category,
                merchant = merchant.ifBlank { category },
                notes = notes,
                occurredAt = System.currentTimeMillis()
            ))
        }
    }

    fun saveTransaction(existing: TransactionEntity?, amount: String, type: TransactionType, category: String, merchant: String, notes: String, occurredAt: Long) {
        val paise = parsePaise(amount) ?: return
        viewModelScope.launch {
            val transaction = TransactionEntity(
                id = existing?.id ?: 0,
                amountPaise = paise,
                type = type,
                category = category,
                merchant = merchant.ifBlank { category },
                description = existing?.description.orEmpty(),
                occurredAt = occurredAt,
                paymentMethod = existing?.paymentMethod.orEmpty(),
                source = existing?.source ?: "MANUAL",
                referenceId = existing?.referenceId.orEmpty(),
                reviewStatus = if (existing?.reviewStatus?.startsWith("PENDING") == true) "CONFIRMED" else existing?.reviewStatus ?: "CONFIRMED",
                notes = notes,
                createdAt = existing?.createdAt ?: System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
            if (existing == null) repository.add(transaction) else repository.update(transaction)
            if (transaction.source == "MANUAL" && transaction.merchant.isNotBlank()) repository.rememberMerchantCategory(transaction)
        }
    }

    fun addBudget(name: String, category: String, limit: String) {
        val paise = parsePaise(limit) ?: return
        viewModelScope.launch { repository.addBudget(BudgetEntity(name = name, category = category, limitPaise = paise)) }
    }
    fun deleteBudget(item: BudgetEntity) = viewModelScope.launch { repository.deleteBudget(item) }
    fun updateBudget(item: BudgetEntity) = viewModelScope.launch { repository.updateBudget(item) }
    fun addGoal(name: String, target: String, saved: String, targetDate: Long?, notes: String) {
        val targetPaise = parsePaise(target) ?: return
        val savedPaise = if (saved.isBlank()) 0L else parsePaise(saved) ?: return
        viewModelScope.launch { repository.addGoal(SavingsGoalEntity(name = name, targetPaise = targetPaise, savedPaise = savedPaise, targetDate = targetDate, notes = notes)) }
    }
    fun contribute(item: SavingsGoalEntity, amount: String) {
        val paise = parsePaise(amount) ?: return
        viewModelScope.launch { repository.updateGoal(item.copy(savedPaise = (item.savedPaise + paise).coerceAtLeast(0))) }
    }
    fun withdraw(item: SavingsGoalEntity, amount: String) {
        val paise = parsePaise(amount) ?: return
        viewModelScope.launch { repository.updateGoal(item.copy(savedPaise = (item.savedPaise - paise).coerceAtLeast(0))) }
    }
    fun deleteGoal(item: SavingsGoalEntity) = viewModelScope.launch { repository.deleteGoal(item) }
    fun updateGoal(item: SavingsGoalEntity) = viewModelScope.launch { repository.updateGoal(item) }
    fun addRecurring(name: String, amount: String, type: TransactionType, category: String, frequency: String, firstDue: Long) {
        val paise = parsePaise(amount) ?: return
        viewModelScope.launch { repository.addRecurring(RecurringEntity(name = name, amountPaise = paise, type = type, category = category, frequency = frequency, nextDueAt = firstDue)) }
    }
    fun toggleRecurring(item: RecurringEntity) = viewModelScope.launch { repository.updateRecurring(item.copy(enabled = !item.enabled)) }
    fun updateRecurring(item: RecurringEntity) = viewModelScope.launch { repository.updateRecurring(item) }
    fun completeRecurring(item: RecurringEntity) = viewModelScope.launch {
        val now = System.currentTimeMillis()
        repository.add(TransactionEntity(amountPaise = item.amountPaise, type = item.type, category = item.category, merchant = item.name,
            occurredAt = now, source = "RECURRING", reviewStatus = "CONFIRMED"))
        val next = java.util.Calendar.getInstance().apply { timeInMillis = item.nextDueAt }
        do {
            when (item.frequency.uppercase()) {
                "DAILY" -> next.add(java.util.Calendar.DAY_OF_YEAR, 1)
                "WEEKLY" -> next.add(java.util.Calendar.DAY_OF_YEAR, 7)
                "YEARLY" -> next.add(java.util.Calendar.YEAR, 1)
                else -> next.add(java.util.Calendar.MONTH, 1)
            }
        } while (next.timeInMillis <= now)
        repository.updateRecurring(item.copy(nextDueAt = next.timeInMillis, lastReminderAt = 0))
    }
    fun deleteRecurring(item: RecurringEntity) = viewModelScope.launch { repository.deleteRecurring(item) }
    fun addCategory(name: String, type: TransactionType) {
        if (name.isBlank()) return
        viewModelScope.launch { runCatching { repository.addCategory(CategoryEntity(name = name.trim(), type = type.name)) } }
    }
    fun deleteCategory(item: CategoryEntity) = viewModelScope.launch { repository.deleteCategory(item) }
    fun deleteMerchantRule(item: MerchantRuleEntity) = viewModelScope.launch { repository.deleteMerchantRule(item) }

    fun delete(transaction: TransactionEntity) = viewModelScope.launch { repository.delete(transaction) }
    fun markReviewed(id: Long, accepted: Boolean) = viewModelScope.launch { repository.setReviewStatus(id, if (accepted) "CONFIRMED" else "REJECTED") }
    fun importTransactions(items: List<TransactionEntity>) = viewModelScope.launch { items.forEach { repository.addImportedIfNotDuplicate(it) } }
    fun clearTransactions() = viewModelScope.launch { repository.clearTransactions() }

    private fun parsePaise(value: String): Long? = runCatching {
        val amount = value.trim().replace(",", "").toBigDecimal()
        if (amount <= java.math.BigDecimal.ZERO) return null
        amount.setScale(2, java.math.RoundingMode.UNNECESSARY).movePointRight(2).longValueExact()
    }.getOrNull()
}
