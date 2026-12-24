package com.logpose.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "savings_goals")
data class SavingsGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val targetPaise: Long,
    val savedPaise: Long = 0,
    val targetDate: Long? = null,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
