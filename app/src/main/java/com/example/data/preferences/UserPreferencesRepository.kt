package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.userPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "vault_user_prefs"
)

data class UserPreferences(
    val currencyCode: String = "USD",
    val hideBalances: Boolean = false
)

class UserPreferencesRepository(private val context: Context) {

    val preferencesFlow: Flow<UserPreferences> = context.userPrefsDataStore.data.map { prefs ->
        UserPreferences(
            currencyCode = prefs[KEY_CURRENCY_CODE] ?: "USD",
            hideBalances = prefs[KEY_HIDE_BALANCES] ?: false
        )
    }

    suspend fun setCurrencyCode(code: String) {
        context.userPrefsDataStore.edit { prefs ->
            prefs[KEY_CURRENCY_CODE] = code
        }
    }

    suspend fun setHideBalances(hide: Boolean) {
        context.userPrefsDataStore.edit { prefs ->
            prefs[KEY_HIDE_BALANCES] = hide
        }
    }

    companion object {
        private val KEY_CURRENCY_CODE = stringPreferencesKey("currency_code")
        private val KEY_HIDE_BALANCES = booleanPreferencesKey("hide_balances")
    }
}
