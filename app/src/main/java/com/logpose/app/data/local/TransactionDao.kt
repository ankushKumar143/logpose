package com.logpose.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY occurredAt DESC")
    fun observeAll(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM budgets ORDER BY name") fun observeBudgets(): Flow<List<BudgetEntity>>
    @Query("SELECT * FROM savings_goals ORDER BY createdAt DESC") fun observeGoals(): Flow<List<SavingsGoalEntity>>
    @Query("SELECT * FROM recurring_transactions ORDER BY nextDueAt") fun observeRecurring(): Flow<List<RecurringEntity>>
    @Query("SELECT * FROM categories ORDER BY name") fun observeCategories(): Flow<List<CategoryEntity>>
    @Query("SELECT * FROM merchant_rules ORDER BY keyword") fun observeMerchantRules(): Flow<List<MerchantRuleEntity>>
    @Query("SELECT * FROM merchant_rules") suspend fun allMerchantRules(): List<MerchantRuleEntity>
    @Query("SELECT * FROM recurring_transactions WHERE enabled = 1") suspend fun enabledRecurring(): List<RecurringEntity>
    @Query("SELECT * FROM budgets") suspend fun allBudgets(): List<BudgetEntity>
    @Query("SELECT * FROM transactions WHERE type = 'EXPENSE' AND reviewStatus = 'CONFIRMED' AND occurredAt >= :from AND occurredAt < :to") suspend fun expensesBetween(from: Long, to: Long): List<TransactionEntity>
    @Query("UPDATE recurring_transactions SET lastReminderAt = :time WHERE id = :id") suspend fun setReminderAt(id: Long, time: Long)
    @Query("SELECT * FROM transactions WHERE amountPaise = :amount AND type = :type AND occurredAt BETWEEN :from AND :to LIMIT 1")
    suspend fun findDuplicate(amount: Long, type: TransactionType, from: Long, to: Long): TransactionEntity?
    @Query("SELECT * FROM transactions WHERE amountPaise = :amount AND type = :type AND occurredAt >= :from AND occurredAt < :to")
    suspend fun findSameAmountOnDate(amount: Long, type: TransactionType, from: Long, to: Long): List<TransactionEntity>
    @Query("SELECT * FROM transactions WHERE upper(replace(replace(replace(replace(replace(referenceId, ' ', ''), '-', ''), '/', ''), '.', ''), ':', '')) = :referenceId AND type = :type LIMIT 1")
    suspend fun findByReference(referenceId: String, type: TransactionType): TransactionEntity?
    @Query("SELECT * FROM transactions WHERE upper(replace(replace(replace(replace(replace(referenceId, ' ', ''), '-', ''), '/', ''), '.', ''), ':', '')) = :referenceId AND type = :type ORDER BY createdAt, id")
    suspend fun findAllByReference(referenceId: String, type: TransactionType): List<TransactionEntity>
    @Query("UPDATE transactions SET reviewStatus = :status WHERE id = :id") suspend fun setReviewStatus(id: Long, status: String)
    @Query("SELECT * FROM transactions WHERE reviewStatus IN ('PENDING', 'PENDING_DUPLICATE') ORDER BY occurredAt DESC") fun observePending(): Flow<List<TransactionEntity>>
    @Query("DELETE FROM transactions") suspend fun deleteAllTransactions()

    @Insert suspend fun insert(transaction: TransactionEntity): Long
    @Insert suspend fun insertBudget(item: BudgetEntity): Long
    @Insert suspend fun insertGoal(item: SavingsGoalEntity): Long
    @Insert suspend fun insertRecurring(item: RecurringEntity): Long
    @Insert suspend fun insertCategory(item: CategoryEntity): Long
    @Insert(onConflict = androidx.room.OnConflictStrategy.REPLACE) suspend fun putMerchantRule(item: MerchantRuleEntity): Long
    @Update suspend fun update(transaction: TransactionEntity)
    @Update suspend fun updateBudget(item: BudgetEntity)
    @Update suspend fun updateGoal(item: SavingsGoalEntity)
    @Update suspend fun updateRecurring(item: RecurringEntity)
    @Delete suspend fun delete(transaction: TransactionEntity)
    @Delete suspend fun deleteBudget(item: BudgetEntity)
    @Delete suspend fun deleteGoal(item: SavingsGoalEntity)
    @Delete suspend fun deleteRecurring(item: RecurringEntity)
    @Delete suspend fun deleteCategory(item: CategoryEntity)
    @Delete suspend fun deleteMerchantRule(item: MerchantRuleEntity)
}
