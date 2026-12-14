package com.example.masakaja.data.local

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.example.masakaja.model.User

/**
 * Menyimpan token dan data user.
 *
 * Memakai EncryptedSharedPreferences bila tersedia. Jika perangkat tidak mendukung,
 * dipakai SharedPreferences biasa agar aplikasi tetap berjalan (fallback).
 */
class SessionManager private constructor(context: Context) {

    private val prefs: SharedPreferences = createPrefs(context)

    var token: String?
        get() = prefs.getString(KEY_TOKEN, null)
        private set(value) {
            prefs.edit().apply {
                if (value.isNullOrBlank()) remove(KEY_TOKEN) else putString(KEY_TOKEN, value)
            }.apply()
        }

    var userName: String?
        get() = prefs.getString(KEY_USER_NAME, null)
        private set(value) {
            prefs.edit().putString(KEY_USER_NAME, value).apply()
        }

    var userEmail: String?
        get() = prefs.getString(KEY_USER_EMAIL, null)
        private set(value) {
            prefs.edit().putString(KEY_USER_EMAIL, value).apply()
        }

    var avatarUrl: String?
        get() = prefs.getString(KEY_AVATAR_URL, null)
        private set(value) {
            prefs.edit().putString(KEY_AVATAR_URL, value).apply()
        }

    fun isLoggedIn(): Boolean = !token.isNullOrBlank()

    fun saveSession(token: String, user: User) {
        this.token = token
        userName = user.name
        userEmail = user.email
        avatarUrl = user.avatarUrl
    }

    fun updateUser(user: User) {
        userName = user.name
        userEmail = user.email
        avatarUrl = user.avatarUrl
    }

    fun clear() {
        prefs.edit().clear().apply()
    }

    companion object {
        private const val PREFS_NAME = "masakaja_session_secure"
        private const val FALLBACK_PREFS_NAME = "masakaja_session"
        private const val KEY_TOKEN = "token"
        private const val KEY_USER_NAME = "user_name"
        private const val KEY_USER_EMAIL = "user_email"
        private const val KEY_AVATAR_URL = "avatar_url"

        @Volatile
        private var instance: SessionManager? = null

        fun get(context: Context): SessionManager =
            instance ?: synchronized(this) {
                instance ?: SessionManager(context).also { instance = it }
            }

        private fun createPrefs(context: Context): SharedPreferences {
            return try {
                val masterKey = MasterKey.Builder(context)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build()

                EncryptedSharedPreferences.create(
                    context,
                    PREFS_NAME,
                    masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
                )
            } catch (e: Exception) {
                context.applicationContext.getSharedPreferences(
                    FALLBACK_PREFS_NAME,
                    Context.MODE_PRIVATE
                )
            }
        }
    }
}
