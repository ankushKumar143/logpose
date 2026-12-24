package com.logpose.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class TransactionType { INCOME, EXPENSE }

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amountPaise: Long,
    val type: TransactionType,
    val category: String,
    val merchant: String,
    val description: String = "",
    val occurredAt: Long,
    val paymentMethod: String = "",
    val source: String = "MANUAL",
    val referenceId: String = "",
    val reviewStatus: String = "CONFIRMED",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
