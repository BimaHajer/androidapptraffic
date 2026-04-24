package com.example.myapplication1.api
import com.example.myapplication1.SimData
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.GET
interface ApiService2 {
    @GET("data")
    suspend fun getSimData(): Response<SimData>
}