package com.logpose.app.notification

import android.content.Context

object NotificationSources {
    val banks = listOf(
        "State Bank of India", "Bank of Baroda", "Punjab National Bank", "Canara Bank", "Union Bank of India",
        "Bank of India", "Indian Bank", "Central Bank of India", "Indian Overseas Bank", "UCO Bank",
        "Bank of Maharashtra", "Punjab & Sind Bank", "HDFC Bank", "ICICI Bank", "Axis Bank", "Kotak Mahindra Bank",
        "IndusInd Bank", "IDFC FIRST Bank", "Yes Bank", "Federal Bank", "RBL Bank", "Bandhan Bank", "IDBI Bank",
        "AU Small Finance Bank", "Equitas Small Finance Bank", "Ujjivan Small Finance Bank", "Jana Small Finance Bank",
        "Utkarsh Small Finance Bank", "ESAF Small Finance Bank", "Suryoday Small Finance Bank", "Shivalik Small Finance Bank",
        "Unity Small Finance Bank", "North East Small Finance Bank", "Capital Small Finance Bank", "Fincare Small Finance Bank",
        "City Union Bank", "DCB Bank", "Dhanlaxmi Bank", "Jammu & Kashmir Bank", "Karnataka Bank", "Karur Vysya Bank",
        "South Indian Bank", "Tamilnad Mercantile Bank", "Nainital Bank", "Airtel Payments Bank", "India Post Payments Bank",
        "Fino Payments Bank", "NSDL Payments Bank", "Jio Payments Bank", "Paytm Payments Bank",
        "HSBC India", "Standard Chartered India", "DBS Bank India", "Deutsche Bank India", "Barclays India"
    )

    val apps = listOf(
        "Google Pay" to "com.google.android.apps.nbu.paisa.user",
        "PhonePe" to "com.phonepe.app",
        "Paytm" to "net.one97.paytm",
        "Google Messages · SMS" to "com.google.android.apps.messaging",
        "OPPO Messages · SMS" to "com.coloros.mms",
        "Android Messages · SMS" to "com.android.mms",
        "Samsung Messages · SMS" to "com.samsung.android.messaging",
        "Xiaomi Messages · SMS" to "com.miui.sms"
    )

    private val senderAliases = mapOf(
        "sbi" to setOf("sbi", "sbibank", "sbibnk", "sbitxn", "statebankofindia"),
        "statebankofindia" to setOf("sbi", "sbibank", "sbibnk", "sbitxn", "statebankofindia"),
        "hdfc" to setOf("hdfc", "hdfcbank", "hdfcbk"),
        "hdfcbank" to setOf("hdfc", "hdfcbank", "hdfcbk"),
        "icici" to setOf("icici", "icicibank", "icicib"),
        "icicibank" to setOf("icici", "icicibank", "icicib"),
        "axis" to setOf("axis", "axisbank", "axisbk"),
        "axisbank" to setOf("axis", "axisbank", "axisbk"),
        "kotak" to setOf("kotak", "kotakbank", "kkbk"),
        "kotakmahindra" to setOf("kotak", "kotakbank", "kkbk"),
        "punjabnationalbank" to setOf("pnb", "punjabnationalbank", "pnbtxn"),
        "pnb" to setOf("pnb", "punjabnationalbank", "pnbtxn"),
        "bankofindia" to setOf("boi", "boibnk", "bankofindia"),
        "bankofbaroda" to setOf("bob", "barodabk", "bankofbaroda"),
        "bob" to setOf("bob", "barodabk", "bankofbaroda"),
        "canarabank" to setOf("canara", "canbnk", "canarabank"),
        "centralbankofindia" to setOf("cbin", "cbinb", "centralbank"),
        "indianbank" to setOf("indianbank", "indbnk", "indbank"),
        "indianoverseasbank" to setOf("iob", "iobbnk", "indianoverseas"),
        "uco" to setOf("uco", "ucobank", "ucobnk", "ucotxn"),
        "ucobank" to setOf("uco", "ucobank", "ucobnk", "ucotxn"),
        "unionbankofindia" to setOf("ubi", "ubin", "unionbankofindia"),
        "bankofmaharashtra" to setOf("bom", "mahbnk", "bankofmaharashtra"),
        "punjabsindbank" to setOf("psb", "punjabsind", "punjabsindbank"),
        "aubank" to setOf("au", "aubank", "aubnk"),
        "ausmallfinancebank" to setOf("au", "aubank", "aubnk", "aubsfb"),
        "equitassmallfinancebank" to setOf("equitas", "eqtsbank", "eqtsbnk"),
        "kotakmahindrabank" to setOf("kotak", "kotakbank", "kkbk"),
        "idfcfirst" to setOf("idfc", "idfcbank", "idfcfirst"),
        "indusind" to setOf("indusind", "indusbank"),
        "yesbank" to setOf("yesbank", "yesbk"),
        "federalbank" to setOf("federal", "federalbank", "fedbnk")
    )

    /** SMS notification titles usually carry the sender ID; substring matching tolerates prefixes/suffixes. */
    fun matchesBankSender(bankName: String, notificationTitle: String): Boolean {
        val configured = normalize(bankName)
        val sender = normalize(notificationTitle)
        if (configured.isBlank() || sender.isBlank()) return false
        val aliases = senderAliases[configured]
            ?: senderAliases.entries.firstOrNull { (name, _) -> configured.startsWith(name) && name.length >= 4 }?.value
            ?: buildSet {
            add(configured)
            val words = bankName.lowercase().split(Regex("[^a-z0-9]+"))
                .filter { it.length >= 3 && it !in setOf("bank", "india", "limited", "small", "finance", "payments") }
            addAll(words)
            if (words.size >= 2) add(words.joinToString("") { it.take(1) })
        }
        return aliases.any { alias -> alias.length >= 3 && sender.contains(alias) }
    }

    private fun normalize(value: String) = value.lowercase().filter(Char::isLetterOrDigit)

    fun enableAutomaticSourcesOnUpgrade(context: Context) {
        val prefs = context.getSharedPreferences("detection", Context.MODE_PRIVATE)
        if (prefs.getBoolean("all_finance_sources_added", false)) return
        val saved = prefs.getStringSet("packages", null)
        val defaults = if (saved == null) apps.map { it.second }.toSet()
            else saved.toSet() + apps.map { it.second }
        prefs.edit().putStringSet("packages", defaults).putBoolean("enabled", true)
            .putBoolean("message_sources_added", true).putBoolean("all_finance_sources_added", true).apply()
    }
}
