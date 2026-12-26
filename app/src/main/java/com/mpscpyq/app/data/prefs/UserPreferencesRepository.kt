package com.mpscpyq.app.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.mpscpyq.app.data.model.LanguagePref
import com.mpscpyq.app.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "mpsc_pyq_prefs")

data class UserPreferences(
    val userName: String = "",
    val targetExam: String = "MPSC Group B & C",
    val languagePref: LanguagePref = LanguagePref.ENGLISH,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val bundledBankVersion: Int = 0
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val USER_NAME = stringPreferencesKey("user_name")
        val TARGET_EXAM = stringPreferencesKey("target_exam")
        val LANGUAGE_PREF = stringPreferencesKey("language_pref")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val BUNDLED_BANK_VERSION = intPreferencesKey("bundled_bank_version")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            userName = prefs[Keys.USER_NAME].orEmpty(),
            targetExam = prefs[Keys.TARGET_EXAM] ?: "MPSC Group B & C",
            languagePref = LanguagePref.fromCode(prefs[Keys.LANGUAGE_PREF]),
            themeMode = ThemeMode.fromCode(prefs[Keys.THEME_MODE]),
            bundledBankVersion = prefs[Keys.BUNDLED_BANK_VERSION] ?: 0
        )
    }

    suspend fun getBundledBankVersion(): Int {
        return context.dataStore.data.first()[Keys.BUNDLED_BANK_VERSION] ?: 0
    }

    suspend fun setBundledBankVersion(version: Int) {
        context.dataStore.edit { it[Keys.BUNDLED_BANK_VERSION] = version }
    }

    suspend fun setUserName(name: String) {
        context.dataStore.edit { it[Keys.USER_NAME] = name.trim() }
    }

    suspend fun setTargetExam(target: String) {
        context.dataStore.edit { it[Keys.TARGET_EXAM] = target.trim() }
    }

    suspend fun setLanguagePref(language: LanguagePref) {
        context.dataStore.edit { it[Keys.LANGUAGE_PREF] = language.code }
    }

    suspend fun setThemeMode(theme: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = theme.code }
    }
}
