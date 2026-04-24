package com.example.myapplication1

import android.content.Context
import com.example.myapplication1.api.ApiService2
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import com.google.gson.GsonBuilder
object RetrofitClient {
    private const val BASE_URL = "http://51.255.205.156:8001/"
    private const val BASE_URL_2 = "http://51.255.205.156:5000/"

    private val client= OkHttpClient.Builder()
    .addInterceptor(HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    })
    .build()
    private val gson = GsonBuilder()
        .setLenient()           // ✅ tolerates malformed JSON
        .serializeNulls()       // ✅ handles null fields
        .create()

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    val apiService: ApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
            .create(ApiService::class.java)
    }
    val instance: ApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }
    val apiService2: ApiService2 by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL_2)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
            .create(ApiService2::class.java)
    }
    val instance2: ApiService2 by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService2::class.java)
    }
    fun getAuthHeader(prefs: android.content.SharedPreferences): String {
        val token = prefs.getString("auth_token", "") ?: ""
        return "Token $token"
    }
}