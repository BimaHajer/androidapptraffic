package com.example.myapplication1

import android.content.Context
import android.content.SharedPreferences

object TokenManager {

    private const val PREF_NAME     = "auth_prefs"
    private const val KEY_ACCESS    = "access_token"
    private const val KEY_REFRESH   = "refresh_token"
    private const val KEY_USER_ID   = "user_id"
    private const val KEY_USERNAME  = "username"
    private const val KEY_EMAIL     = "email"
    private const val KEY_FIRSTNAME = "first_name"
    private const val KEY_LASTNAME  = "last_name"

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    // ✅ Sauvegarde token + user
    fun saveAuth(context: Context, response: LoginResponse) {
        prefs(context).edit().apply {
            putString(KEY_ACCESS,    response.access)
            putString(KEY_REFRESH,   response.refresh)
            putInt(KEY_USER_ID,      response.user.id)
            putString(KEY_USERNAME,  response.user.username)
            putString(KEY_EMAIL,     response.user.email)
            putString(KEY_FIRSTNAME, response.user.first_name)
            putString(KEY_LASTNAME,  response.user.last_name)
            apply()
        }
    }

    fun getAccessToken(context: Context): String? =
        prefs(context).getString(KEY_ACCESS, null)

    fun getRefreshToken(context: Context): String? =
        prefs(context).getString(KEY_REFRESH, null)

    fun getUserId(context: Context): Int =
        prefs(context).getInt(KEY_USER_ID, 0)

    fun getUsername(context: Context): String? =
        prefs(context).getString(KEY_USERNAME, null)

    fun getFirstName(context: Context): String? =
        prefs(context).getString(KEY_FIRSTNAME, null)

    fun getLastName(context: Context): String? =
        prefs(context).getString(KEY_LASTNAME, null)

    fun getEmail(context: Context): String? =
        prefs(context).getString(KEY_EMAIL, null)

    fun isLoggedIn(context: Context): Boolean =
        getAccessToken(context) != null

    // ✅ Déconnexion — supprime tout
    fun logout(context: Context) {
        prefs(context).edit().clear().apply()
    }
}