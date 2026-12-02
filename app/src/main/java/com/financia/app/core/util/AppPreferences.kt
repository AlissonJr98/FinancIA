package com.financia.app.core.util

import android.content.Context
import android.content.SharedPreferences
import com.financia.app.ui.theme.AppThemeMode
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Armazena preferências locais de sessão do usuário (último modo Casal/Pessoal,
 * última aba aberta, modo privacidade e último tema) para que o app reabra
 * exatamente no estado em que o usuário saiu.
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

    companion object {
        private const val PREFS_NAME = "financia_ui_prefs"
        private const val KEY_VIEWING_SHARED_SPACE = "is_viewing_shared_couple_space"
        private const val KEY_LAST_ACTIVE_TAB = "last_active_tab"
        private const val KEY_PRIVACY_MODE = "is_privacy_mode"
        private const val KEY_THEME_MODE = "last_theme_mode"
        private const val DEFAULT_TAB = "DASHBOARD"
    }
}
