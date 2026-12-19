package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.SecurityHelper
import com.example.domain.DashboardWidgets
import com.example.domain.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.tarazinoDataStore: DataStore<Preferences> by preferencesDataStore(name = "tarazino_prefs")

data class AppPreferences(
    val hasCompletedOnboarding: Boolean = false,
    val userName: String = "",
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val isDemoMode: Boolean = false,
    val pinHash: String = "",
    val pinSalt: String = "",
    val biometricEnabled: Boolean = false,
    val widgets: DashboardWidgets = DashboardWidgets(),
    val showPrivacyAmounts: Boolean = true
) {
    val isPinEnabled: Boolean get() = pinHash.isNotEmpty() && pinSalt.isNotEmpty()
}

class PreferencesManager(private val context: Context) {
    private object Keys {
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val USER_NAME = stringPreferencesKey("user_name")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DEMO_MODE = booleanPreferencesKey("demo_mode")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val SHOW_CHARTS = booleanPreferencesKey("widget_charts")
        val SHOW_ALERTS = booleanPreferencesKey("widget_alerts")
        val SHOW_DEBTS = booleanPreferencesKey("widget_debts")
        val SHOW_QUICK = booleanPreferencesKey("widget_quick")
        val SHOW_RECENT = booleanPreferencesKey("widget_recent")
        val SHOW_AMOUNTS = booleanPreferencesKey("show_amounts")
    }

    val preferencesFlow: Flow<AppPreferences> = context.tarazinoDataStore.data.map { prefs ->
        AppPreferences(
            hasCompletedOnboarding = prefs[Keys.ONBOARDING_DONE] ?: false,
            userName = prefs[Keys.USER_NAME] ?: "",
            themeMode = ThemeMode.fromName(prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name),
            isDemoMode = prefs[Keys.DEMO_MODE] ?: false,
            pinHash = prefs[Keys.PIN_HASH] ?: "",
            pinSalt = prefs[Keys.PIN_SALT] ?: "",
            biometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: false,
            widgets = DashboardWidgets(
                showCharts = prefs[Keys.SHOW_CHARTS] ?: true,
                showAlerts = prefs[Keys.SHOW_ALERTS] ?: true,
                showDebts = prefs[Keys.SHOW_DEBTS] ?: true,
                showQuickActions = prefs[Keys.SHOW_QUICK] ?: true,
                showRecentTransactions = prefs[Keys.SHOW_RECENT] ?: true
            ),
            showPrivacyAmounts = prefs[Keys.SHOW_AMOUNTS] ?: true
        )
    }

    suspend fun completeOnboarding(userName: String, demoMode: Boolean) {
        context.tarazinoDataStore.edit {
            it[Keys.ONBOARDING_DONE] = true
            it[Keys.USER_NAME] = userName.trim()
            it[Keys.DEMO_MODE] = demoMode
        }
    }

    suspend fun setUserName(name: String) {
        context.tarazinoDataStore.edit { it[Keys.USER_NAME] = name.trim() }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.tarazinoDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDemoMode(enabled: Boolean) {
        context.tarazinoDataStore.edit { it[Keys.DEMO_MODE] = enabled }
    }

    suspend fun setPin(pin: String) {
        val salt = SecurityHelper.generateSalt()
        val hash = SecurityHelper.hashPin(pin, salt)
        context.tarazinoDataStore.edit {
            it[Keys.PIN_SALT] = salt
            it[Keys.PIN_HASH] = hash
        }
    }

    suspend fun clearPin() {
        context.tarazinoDataStore.edit {
            it[Keys.PIN_SALT] = ""
            it[Keys.PIN_HASH] = ""
            it[Keys.BIOMETRIC_ENABLED] = false
        }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.tarazinoDataStore.edit { it[Keys.BIOMETRIC_ENABLED] = enabled }
    }

    suspend fun updateWidgets(widgets: DashboardWidgets) {
        context.tarazinoDataStore.edit {
            it[Keys.SHOW_CHARTS] = widgets.showCharts
            it[Keys.SHOW_ALERTS] = widgets.showAlerts
            it[Keys.SHOW_DEBTS] = widgets.showDebts
            it[Keys.SHOW_QUICK] = widgets.showQuickActions
            it[Keys.SHOW_RECENT] = widgets.showRecentTransactions
        }
    }

    suspend fun toggleShowAmounts(show: Boolean) {
        context.tarazinoDataStore.edit { it[Keys.SHOW_AMOUNTS] = show }
    }

    suspend fun resetAll() {
        context.tarazinoDataStore.edit { it.clear() }
    }
}
