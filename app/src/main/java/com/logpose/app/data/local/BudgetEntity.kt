package com.logpose.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "budgets")
data class BudgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: String = "",
    val limitPaise: Long,
    val period: String = "MONTHLY",
    val createdAt: Long = System.currentTimeMillis()
)
