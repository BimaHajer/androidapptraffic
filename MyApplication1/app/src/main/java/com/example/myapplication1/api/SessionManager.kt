package com.example.myapplication1.api

import android.content.Context
import com.example.myapplication1.LoginResponse

class SessionManager (context: Context) {
    private val prefs = context
        .getSharedPreferences("MedicalApp", Context.MODE_PRIVATE)
    fun saveNewToken(newToken: String) {
        prefs.edit().putString("access_token", newToken).apply()
    }

    fun saveSession(response: LoginResponse) {
        prefs.edit()
            .putString("access_token",  response.access)
            .putString("refresh_token", response.refresh)
            .putString("refreshToken", response.refresh)
            .putInt("user_id",       response.user.id)
            .putString("username",         response.user.username)
            .putString("email",    response.user.email)
            .apply()
    }
    fun getToken(): String?    = prefs.getString("access_token", null)
    fun username(): String? = prefs.getString("username", null)
    fun email(): String?  = prefs.getString("email", null)
    fun getUserId(): Int     = prefs.getInt("user_id", -1)
    fun getRefreshToken(): String?  = prefs.getString("refresh_token", null)
    fun getBearerToken(): String = "Bearer ${getToken()}"
    fun isLoggedIn(): Boolean   = getToken() != null
    fun clearSession()          = prefs.edit().clear().apply()

}