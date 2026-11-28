package com.sauce.bubbleledger.data

import android.content.Context
import android.content.SharedPreferences

/** 轻量设置，SharedPreferences 足够，不额外引依赖。 */
class Prefs(context: Context) {

    private val sp: SharedPreferences =
        context.applicationContext.getSharedPreferences("bubble_prefs", Context.MODE_PRIVATE)

    var cycleStartDay: Int
        get() = sp.getInt(KEY_START_DAY, DEFAULT_START_DAY).coerceIn(1, 28)
        set(value) = sp.edit().putInt(KEY_START_DAY, value.coerceIn(1, 28)).apply()

    var defaultBudgetCents: Long
        get() = sp.getLong(KEY_DEFAULT_BUDGET, DEFAULT_BUDGET_CENTS)
        set(value) = sp.edit().putLong(KEY_DEFAULT_BUDGET, value.coerceAtLeast(0L)).apply()

    companion object {
        const val DEFAULT_START_DAY = 10
        const val DEFAULT_BUDGET_CENTS = 200000L // ¥2,000

        private const val KEY_START_DAY = "cycle_start_day"
        private const val KEY_DEFAULT_BUDGET = "default_budget_cents"
    }
}
