package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.sessionDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "tuno_session_prefs"
)

data class UserSession(
    val isLoaded: Boolean = false,
    val isLoggedIn: Boolean = false,
    val email: String = "",
    val displayName: String = "",
    val isAdmin: Boolean = false
)

sealed interface LoginResult {
    data class Success(val session: UserSession) : LoginResult
    data class Error(val message: String) : LoginResult
}

class SessionManager(private val context: Context) {

    companion object {
        const val ADMIN_EMAIL = "tunomusic34@gmail.com"
        const val ADMIN_PASSWORD = "TunoMusic@1529"

        private val KEY_IS_LOGGED_IN = booleanPreferencesKey("is_logged_in")
        private val KEY_EMAIL = stringPreferencesKey("user_email")
        private val KEY_DISPLAY_NAME = stringPreferencesKey("display_name")
        private val KEY_IS_ADMIN = booleanPreferencesKey("is_admin")
    }

    val sessionFlow: Flow<UserSession> = context.sessionDataStore.data.map { prefs ->
        UserSession(
            isLoaded = true,
            isLoggedIn = prefs[KEY_IS_LOGGED_IN] ?: false,
            email = prefs[KEY_EMAIL] ?: "",
            displayName = prefs[KEY_DISPLAY_NAME] ?: "",
            isAdmin = prefs[KEY_IS_ADMIN] ?: false
        )
    }

    suspend fun login(rawEmail: String, password: String): LoginResult {
        val email = rawEmail.trim()
        if (email.isEmpty() || !isValidEmail(email)) {
            return LoginResult.Error("Please enter a valid email address.")
        }
        if (password.length < 4) {
            return LoginResult.Error("Password must be at least 4 characters.")
        }

        val isAdminEmail = email.equals(ADMIN_EMAIL, ignoreCase = true)
        if (isAdminEmail && password != ADMIN_PASSWORD) {
            return LoginResult.Error("Incorrect password for admin account.")
        }

        val isAdmin = isAdminEmail && password == ADMIN_PASSWORD
        val displayName = if (isAdmin) {
            "Tuno Admin"
        } else {
            email.substringBefore("@")
                .split(".", "_", "-")
                .filter { it.isNotBlank() }
                .joinToString(" ") { part ->
                    part.replaceFirstChar { ch -> ch.uppercase() }
                }
                .ifBlank { "Tuno Listener" }
        }

        context.sessionDataStore.edit { prefs ->
            prefs[KEY_IS_LOGGED_IN] = true
            prefs[KEY_EMAIL] = email
            prefs[KEY_DISPLAY_NAME] = displayName
            prefs[KEY_IS_ADMIN] = isAdmin
        }

        return LoginResult.Success(
            UserSession(
                isLoaded = true,
                isLoggedIn = true,
                email = email,
                displayName = displayName,
                isAdmin = isAdmin
            )
        )
    }

    suspend fun logout() {
        context.sessionDataStore.edit { prefs ->
            prefs.clear()
        }
    }

    private fun isValidEmail(email: String): Boolean {
        val atIdx = email.indexOf('@')
        val dotIdx = email.lastIndexOf('.')
        return atIdx > 0 && dotIdx > atIdx + 1 && dotIdx < email.length - 1 && !email.contains(' ')
    }
}
