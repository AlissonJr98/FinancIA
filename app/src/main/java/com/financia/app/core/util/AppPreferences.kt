package com.financia.app.core.util

import android.content.Context
import android.content.SharedPreferences
import com.financia.app.ui.theme.AppThemeMode
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

data class DashboardVisibilityConfig(
    val showCreditCards: Boolean = true,
    val showCalendar: Boolean = true,
    val showSavingsGoals: Boolean = true,
    val showFutureProjection: Boolean = true,
    val showWishlist: Boolean = true,
    val showRule503020: Boolean = true,
    val showSixMonthsChart: Boolean = true
)

/**
 * Armazena preferências locais de sessão do usuário (último modo Casal/Pessoal,
 * última aba aberta, modo privacidade, último tema e visibilidade dos blocos do Início).
 */
@Singleton
class AppPreferences @Inject constructor(
    @ApplicationContext context: Context
) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var isViewingSharedCoupleSpace: Boolean
        get() = prefs.getBoolean(KEY_VIEWING_SHARED_SPACE, false)
        set(value) {
            prefs.edit().putBoolean(KEY_VIEWING_SHARED_SPACE, value).apply()
        }

    var lastActiveTab: String
        get() = prefs.getString(KEY_LAST_ACTIVE_TAB, DEFAULT_TAB) ?: DEFAULT_TAB
        set(value) {
            prefs.edit().putString(KEY_LAST_ACTIVE_TAB, value).apply()
        }

    var isPrivacyMode: Boolean
        get() = prefs.getBoolean(KEY_PRIVACY_MODE, false)
        set(value) {
            prefs.edit().putBoolean(KEY_PRIVACY_MODE, value).apply()
        }

    var lastThemeMode: String
        get() = prefs.getString(KEY_THEME_MODE, AppThemeMode.EMERALD_DARK.name)
            ?: AppThemeMode.EMERALD_DARK.name
        set(value) {
            prefs.edit().putString(KEY_THEME_MODE, value).apply()
        }

    fun getDashboardVisibility(): DashboardVisibilityConfig = DashboardVisibilityConfig(
        showCreditCards = prefs.getBoolean(KEY_SHOW_CREDIT_CARDS, true),
        showCalendar = prefs.getBoolean(KEY_SHOW_CALENDAR, true),
        showSavingsGoals = prefs.getBoolean(KEY_SHOW_SAVINGS_GOALS, true),
        showFutureProjection = prefs.getBoolean(KEY_SHOW_FUTURE_PROJECTION, true),
        showWishlist = prefs.getBoolean(KEY_SHOW_WISHLIST, true),
        showRule503020 = prefs.getBoolean(KEY_SHOW_RULE_503020, true),
        showSixMonthsChart = prefs.getBoolean(KEY_SHOW_SIX_MONTHS_CHART, true)
    )

    fun saveDashboardVisibility(config: DashboardVisibilityConfig) {
        prefs.edit()
            .putBoolean(KEY_SHOW_CREDIT_CARDS, config.showCreditCards)
            .putBoolean(KEY_SHOW_CALENDAR, config.showCalendar)
            .putBoolean(KEY_SHOW_SAVINGS_GOALS, config.showSavingsGoals)
            .putBoolean(KEY_SHOW_FUTURE_PROJECTION, config.showFutureProjection)
            .putBoolean(KEY_SHOW_WISHLIST, config.showWishlist)
            .putBoolean(KEY_SHOW_RULE_503020, config.showRule503020)
            .putBoolean(KEY_SHOW_SIX_MONTHS_CHART, config.showSixMonthsChart)
            .apply()
    }

    fun isLoanScheduleSynced(spaceKey: String, loanId: String): Boolean {
        val key = "$spaceKey:$loanId"
        return prefs.getStringSet(KEY_SYNCED_LOAN_SCHEDULES, emptySet())?.contains(key) == true
    }

    fun markLoanScheduleSynced(spaceKey: String, loanId: String) {
        val key = "$spaceKey:$loanId"
        val updated = prefs.getStringSet(KEY_SYNCED_LOAN_SCHEDULES, emptySet())?.toMutableSet() ?: mutableSetOf()
        if (updated.add(key)) {
            prefs.edit().putStringSet(KEY_SYNCED_LOAN_SCHEDULES, updated).apply()
        }
    }

    companion object {
        private const val PREFS_NAME = "financia_ui_prefs"
        private const val KEY_VIEWING_SHARED_SPACE = "is_viewing_shared_couple_space"
        private const val KEY_LAST_ACTIVE_TAB = "last_active_tab"
        private const val KEY_PRIVACY_MODE = "is_privacy_mode"
        private const val KEY_THEME_MODE = "last_theme_mode"
        private const val DEFAULT_TAB = "DASHBOARD"

        private const val KEY_SHOW_CREDIT_CARDS = "dash_show_credit_cards"
        private const val KEY_SHOW_CALENDAR = "dash_show_calendar"
        private const val KEY_SHOW_SAVINGS_GOALS = "dash_show_savings_goals"
        private const val KEY_SHOW_FUTURE_PROJECTION = "dash_show_future_projection"
        private const val KEY_SHOW_WISHLIST = "dash_show_wishlist"
        private const val KEY_SHOW_RULE_503020 = "dash_show_rule_503020"
        private const val KEY_SHOW_SIX_MONTHS_CHART = "dash_show_six_months_chart"
        private const val KEY_SYNCED_LOAN_SCHEDULES = "synced_loan_schedule_ids"

        fun isPrivacyModeEnabled(context: Context): Boolean {
            return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getBoolean(KEY_PRIVACY_MODE, false)
        }
    }
}
