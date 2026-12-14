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
import java.security.MessageDigest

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
        const val ADMIN_EMAIL = "alphadevelopments.alpha@gmail.com"
        private const val ADMIN_PASSWORD_SALT = "tuno_alpha_admin_v2:"
        private const val ADMIN_PASSWORD_SHA256 =
            "ef79d9413db36480bc3b5ed63e948503752cc97e77dec8aa536c7411ee0c50a4"

        private val KEY_IS_LOGGED_IN = booleanPreferencesKey("is_logged_in")
        private val KEY_EMAIL = stringPreferencesKey("user_email")
        private val KEY_DISPLAY_NAME = stringPreferencesKey("display_name")
        private val KEY_IS_ADMIN = booleanPreferencesKey("is_admin")
    }

    val sessionFlow: Flow<UserSession> = context.sessionDataStore.data.map { prefs ->
        val savedEmail = prefs[KEY_EMAIL] ?: ""
        val savedIsAdmin = (prefs[KEY_IS_ADMIN] ?: false) &&
            savedEmail.equals(ADMIN_EMAIL, ignoreCase = true)
        UserSession(
            isLoaded = true,
            isLoggedIn = prefs[KEY_IS_LOGGED_IN] ?: false,
            email = savedEmail,
            displayName = prefs[KEY_DISPLAY_NAME] ?: "",
            isAdmin = savedIsAdmin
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
        val isPasswordValid = if (isAdminEmail) verifyAdminPassword(password) else false
        if (isAdminEmail && !isPasswordValid) {
            return LoginResult.Error("Incorrect password for admin account.")
        }

        val isAdmin = isAdminEmail && isPasswordValid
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

    private fun verifyAdminPassword(password: String): Boolean {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest((ADMIN_PASSWORD_SALT + password).toByteArray(Charsets.UTF_8))
        val computedHex = digest.joinToString("") { "%02x".format(it) }
        return MessageDigest.isEqual(
            computedHex.toByteArray(Charsets.US_ASCII),
            ADMIN_PASSWORD_SHA256.toByteArray(Charsets.US_ASCII)
        )
    }

    private fun isValidEmail(email: String): Boolean {
        val atIdx = email.indexOf('@')
        val dotIdx = email.lastIndexOf('.')
        return atIdx > 0 && dotIdx > atIdx + 1 && dotIdx < email.length - 1 && !email.contains(' ')
    }
}
