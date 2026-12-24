package com.logpose.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(entities = [TransactionEntity::class, BudgetEntity::class, SavingsGoalEntity::class, RecurringEntity::class, CategoryEntity::class, MerchantRuleEntity::class], version = 5, exportSchema = true)
@TypeConverters(Converters::class)
abstract class LogPoseDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
}
