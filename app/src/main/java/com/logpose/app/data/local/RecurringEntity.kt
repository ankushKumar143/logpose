package com.logpose.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "recurring_transactions")
data class RecurringEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val amountPaise: Long,
    val type: TransactionType,
    val category: String,
    val frequency: String,
    val nextDueAt: Long,
    val enabled: Boolean = true,
    val lastReminderAt: Long = 0
)
