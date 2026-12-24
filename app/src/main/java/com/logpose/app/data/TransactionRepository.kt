package com.logpose.app.data

import com.logpose.app.data.local.TransactionDao
import com.logpose.app.data.local.TransactionEntity
import com.logpose.app.data.local.BudgetEntity
import com.logpose.app.data.local.SavingsGoalEntity
import com.logpose.app.data.local.RecurringEntity
import com.logpose.app.data.local.CategoryEntity
import com.logpose.app.data.local.MerchantRuleEntity
import com.logpose.app.notification.RechargeReminderUpdate
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TransactionRepository @Inject constructor(private val dao: TransactionDao) {
    fun observeTransactions(): Flow<List<TransactionEntity>> = dao.observeAll()
    fun observePending() = dao.observePending()
    fun observeBudgets() = dao.observeBudgets()
    fun observeGoals() = dao.observeGoals()
    fun observeRecurring() = dao.observeRecurring()
    fun observeCategories() = dao.observeCategories()
    fun observeMerchantRules() = dao.observeMerchantRules()
    suspend fun add(transaction: TransactionEntity) = dao.insert(transaction)
    suspend fun addIfNotDuplicate(transaction: TransactionEntity): Boolean {
        val normalized = transaction.merchant.trim().lowercase()
        val matchedRule = if (transaction.category.equals("Uncategorized", true)) dao.allMerchantRules()
            .filter { it.type == transaction.type.name && normalized.contains(it.keyword) }
            .maxByOrNull { it.keyword.length } else null
        val categorized = if (matchedRule != null) transaction.copy(category = matchedRule.category) else transaction
        val cleanReference = categorized.referenceId.filter(Char::isLetterOrDigit).uppercase()
        if (cleanReference.isNotBlank()) {
            val referenced = dao.findAllByReference(cleanReference, categorized.type)
            val primary = referenced.firstOrNull()
            if (primary != null) {
                mergeNotificationDetails(primary, categorized)
                removeReferenceDuplicates(referenced, primary.id)
                return false
            }
        }
        val duplicate = dao.findDuplicate(categorized.amountPaise, categorized.type, categorized.occurredAt - 120_000, categorized.occurredAt + 120_000)
        if (duplicate != null) {
            val sameReference = categorized.referenceId.isNotBlank() && categorized.referenceId.equals(duplicate.referenceId, true)
            val conflictingReferences = categorized.referenceId.isNotBlank() && duplicate.referenceId.isNotBlank() && !sameReference
            val oldMerchant = duplicate.merchant.trim().lowercase()
            val sameMerchant = oldMerchant.isNotBlank() && normalized.isNotBlank() && (normalized == oldMerchant || normalized.contains(oldMerchant) || oldMerchant.contains(normalized))
            val pairedNotifications = isSmsSource(duplicate.source) && categorized.source in paymentAppSources ||
                isSmsSource(categorized.source) && duplicate.source in paymentAppSources
            if (sameReference) {
                mergeNotificationDetails(duplicate, categorized)
                return false
            }
            if (sameMerchant && !conflictingReferences) return false
            if (pairedNotifications && !conflictingReferences) {
                mergeNotificationDetails(duplicate, categorized, needsReview = true)
                return false
            }
            dao.insert(categorized.copy(reviewStatus = "PENDING_DUPLICATE"))
            return true
        }
        dao.insert(categorized)
        return true
    }

    private suspend fun mergeNotificationDetails(existing: TransactionEntity, incoming: TransactionEntity, needsReview: Boolean = false) {
        if (!isFinanceNotification(existing.source) || !isFinanceNotification(incoming.source)) return
        val incomingIsPaymentApp = incoming.source in paymentAppSources
        val existingIsSms = existing.source in smsSources
        val incomingHasBetterMerchant = incoming.merchant.isNotBlank() && !incoming.merchant.equals("Payment notification", true)
        val useIncomingMerchant = incomingHasBetterMerchant && (isGenericMerchant(existing.merchant) || (incomingIsPaymentApp && existingIsSms))
        val merged = existing.copy(
            merchant = if (useIncomingMerchant) incoming.merchant else existing.merchant,
            category = if (existing.category.equals("Uncategorized", true) && !incoming.category.equals("Uncategorized", true)) incoming.category else existing.category,
            description = if (useIncomingMerchant) "Matched bank SMS with payment-app notification" else existing.description,
            referenceId = existing.referenceId.ifBlank { incoming.referenceId },
            reviewStatus = when {
                needsReview -> "PENDING_DUPLICATE"
                existing.reviewStatus.startsWith("PENDING") && incoming.reviewStatus == "CONFIRMED" -> "CONFIRMED"
                else -> existing.reviewStatus
            },
            updatedAt = System.currentTimeMillis()
        )
        if (merged != existing) dao.update(merged)
    }

    private fun isGenericMerchant(value: String) = value.isBlank() || value.equals("Payment notification", true) || value.equals("Imported transaction", true)
    private fun isFinanceNotification(source: String) = source in paymentAppSources || source in smsSources
    private fun isSmsSource(source: String) = source in smsSources

    private val paymentAppSources = setOf("com.google.android.apps.nbu.paisa.user", "com.phonepe.app", "net.one97.paytm")
    private val smsSources = setOf("com.google.android.apps.messaging", "com.coloros.mms", "com.android.mms", "com.samsung.android.messaging", "com.miui.sms")
    suspend fun addImportedIfNotDuplicate(transaction: TransactionEntity): Boolean {
        val cleanReference = transaction.referenceId.filter(Char::isLetterOrDigit).uppercase()
        if (cleanReference.isNotBlank()) {
            val sameReferences = dao.findAllByReference(cleanReference, transaction.type)
            val primary = sameReferences.firstOrNull()
            if (primary != null) {
                refreshImportedRecord(primary, transaction, cleanReference)
                removeReferenceDuplicates(sameReferences, primary.id)
                return false
            }
        }
        val day = java.util.Calendar.getInstance().apply {
            timeInMillis = transaction.occurredAt
            set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0)
        }
        val from = day.timeInMillis
        day.add(java.util.Calendar.DAY_OF_MONTH, 1)
        val possibleDuplicates = dao.findSameAmountOnDate(transaction.amountPaise, transaction.type, from, day.timeInMillis)
        val merchant = normalizeMerchant(transaction.merchant)
        val duplicates = possibleDuplicates.filter { existing ->
            val oldReference = existing.referenceId.filter(Char::isLetterOrDigit).uppercase()
            when {
                cleanReference.isNotBlank() && oldReference.isNotBlank() -> cleanReference == oldReference
                else -> {
                val oldMerchant = normalizeMerchant(existing.merchant)
                val sameNamedMerchant = merchant.isNotBlank() && oldMerchant.isNotBlank() &&
                    !isGenericMerchant(transaction.merchant) && !isGenericMerchant(existing.merchant) &&
                    (merchant == oldMerchant || merchant.contains(oldMerchant) || oldMerchant.contains(merchant))
                val statementMatchingGenericNotification = transaction.source.startsWith("CSV", true) &&
                    isFinanceNotification(existing.source) && isGenericMerchant(existing.merchant)
                sameNamedMerchant || statementMatchingGenericNotification
                }
            }
        }
        // Amount, type, and date can collide for small transfers (such as ₹1).
        // Only merge the notification with a statement row when that match is unique.
        val duplicate = duplicates.singleOrNull()
        if (duplicate != null) {
            refreshImportedRecord(duplicate, transaction, cleanReference)
            return false
        }
        dao.insert(transaction.copy(referenceId = cleanReference))
        return true
    }

    private suspend fun refreshImportedRecord(existing: TransactionEntity, imported: TransactionEntity, cleanReference: String) {
        val hasPreciseTime = imported.source.equals("CSV_WITH_TIME", true)
        val existingWasImported = existing.source.equals("CSV", true) || existing.source.startsWith("CSV_", true)
        val importedHasDetails = imported.merchant.isNotBlank() && !isGenericMerchant(imported.merchant)
        val mergeStatementDetails = isFinanceNotification(existing.source) && imported.source.startsWith("CSV", true)
        if (!existingWasImported && !mergeStatementDetails) return
        if (!mergeStatementDetails && !hasPreciseTime) return
        dao.update(existing.copy(
            amountPaise = imported.amountPaise,
            occurredAt = if (hasPreciseTime || mergeStatementDetails) imported.occurredAt else existing.occurredAt,
            merchant = if (mergeStatementDetails && importedHasDetails) imported.merchant else existing.merchant,
            category = if (imported.category.isNotBlank() && !imported.category.equals("Uncategorized", true)) imported.category else existing.category,
            description = imported.description.ifBlank { existing.description },
            source = imported.source,
            referenceId = existing.referenceId.ifBlank { cleanReference },
            reviewStatus = "CONFIRMED",
            updatedAt = System.currentTimeMillis()
        ))
    }

    private suspend fun removeReferenceDuplicates(matches: List<TransactionEntity>, keepId: Long) {
        matches.filter { it.id != keepId }.forEach { dao.delete(it) }
    }

    private fun normalizeMerchant(value: String): String = value.lowercase()
        .replace(Regex("^(paid to|received from|upi payment to|upi transfer to)\\s*"), "")
        .replace(Regex("[^a-z0-9]"), "")
    suspend fun rememberMerchantCategory(transaction: TransactionEntity) {
        val keyword = transaction.merchant.trim().lowercase().takeIf { it.length >= 3 } ?: return
        dao.putMerchantRule(MerchantRuleEntity(keyword = keyword, category = transaction.category, type = transaction.type.name))
    }
    suspend fun setReviewStatus(id: Long, status: String) = dao.setReviewStatus(id, status)
    suspend fun clearTransactions() = dao.deleteAllTransactions()
    suspend fun addBudget(item: BudgetEntity) = dao.insertBudget(item)
    suspend fun addGoal(item: SavingsGoalEntity) = dao.insertGoal(item)
    suspend fun addRecurring(item: RecurringEntity) = dao.insertRecurring(item)
    suspend fun updateRechargeReminderFromNotification(update: RechargeReminderUpdate, postedAt: Long): Boolean {
        val reminders = dao.enabledRecurring().filter { item ->
            val name = item.name.lowercase()
            name.contains("recharge") || name.contains("prepaid") || name.contains("mobile plan") || name.contains("phone plan")
        }
        val item = reminders.singleOrNull() ?: return false
        val explicitExpiry = update.expiryAt?.takeIf { expiry ->
            val receivedDay = java.time.Instant.ofEpochMilli(postedAt).atZone(java.time.ZoneId.systemDefault()).toLocalDate()
            val expiryDay = java.time.Instant.ofEpochMilli(expiry).atZone(java.time.ZoneId.systemDefault()).toLocalDate()
            !expiryDay.isBefore(receivedDay)
        }
        val nextDueAt = explicitExpiry ?: java.util.Calendar.getInstance().apply {
            timeInMillis = postedAt
            if (update.validityDays != null) {
                add(java.util.Calendar.DAY_OF_YEAR, update.validityDays)
            } else {
                when (item.frequency.uppercase()) {
                    "DAILY" -> add(java.util.Calendar.DAY_OF_YEAR, 1)
                    "WEEKLY" -> add(java.util.Calendar.DAY_OF_YEAR, 7)
                    "YEARLY" -> add(java.util.Calendar.YEAR, 1)
                    else -> add(java.util.Calendar.MONTH, 1)
                }
            }
        }.timeInMillis
        dao.updateRecurring(item.copy(nextDueAt = nextDueAt, lastReminderAt = 0))
        return true
    }
    suspend fun addCategory(item: CategoryEntity) = dao.insertCategory(item)
    suspend fun update(transaction: TransactionEntity) = dao.update(transaction)
    suspend fun updateBudget(item: BudgetEntity) = dao.updateBudget(item)
    suspend fun updateGoal(item: SavingsGoalEntity) = dao.updateGoal(item)
    suspend fun updateRecurring(item: RecurringEntity) = dao.updateRecurring(item)
    suspend fun delete(transaction: TransactionEntity) = dao.delete(transaction)
    suspend fun deleteBudget(item: BudgetEntity) = dao.deleteBudget(item)
    suspend fun deleteGoal(item: SavingsGoalEntity) = dao.deleteGoal(item)
    suspend fun deleteRecurring(item: RecurringEntity) = dao.deleteRecurring(item)
    suspend fun deleteCategory(item: CategoryEntity) = dao.deleteCategory(item)
    suspend fun deleteMerchantRule(item: MerchantRuleEntity) = dao.deleteMerchantRule(item)
}
