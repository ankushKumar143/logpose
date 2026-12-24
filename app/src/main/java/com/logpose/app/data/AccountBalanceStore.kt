package com.logpose.app.data

import android.content.Context

data class BalanceSnapshot(val amountPaise: Long, val observedAt: Long, val source: String)

object AccountBalanceStore {
    private const val PREFS = "account_balance"
    private const val AMOUNT = "amount_paise"
    private const val OBSERVED_AT = "observed_at"
    private const val SOURCE = "source"

    fun read(context: Context): BalanceSnapshot? {
        val preferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!preferences.contains(AMOUNT)) return null
        return BalanceSnapshot(preferences.getLong(AMOUNT, 0L), preferences.getLong(OBSERVED_AT, 0L), preferences.getString(SOURCE, "Bank message").orEmpty())
    }

    fun save(context: Context, amountPaise: Long, observedAt: Long, source: String) {
        if (amountPaise < 0) return
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putLong(AMOUNT, amountPaise)
            .putLong(OBSERVED_AT, observedAt)
            .putString(SOURCE, source.ifBlank { "Bank message" })
            .apply()
    }
}
