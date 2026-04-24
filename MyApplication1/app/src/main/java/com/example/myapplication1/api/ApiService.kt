package com.example.myapplication1

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.GET
import retrofit2.*
import retrofit2.http.Header
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiService {

    @POST("api/auth/login/")
    suspend fun login(
        @Body request: LoginRequest
    ): Response<LoginResponse>


    @POST("api/auth/register/")                          // ← ADD THIS
     suspend fun register(@Body request: RegisterRequest): Response<RegisterResponse>

    @GET("api/rsu/")
    suspend fun getRsuList(): Response<List<RsuPosition>>

    // ── Trips ─────────────────────────────────────────────────────────────────

    /** Start a new trip (requires Driver profile) */
    @POST("api/mobile/trips/start/")
    suspend fun startTrip(
        @Header("Authorization") token: String,
        @Body request: StartTripRequest
    ): Response<TripDetail>

    /** Send GPS telemetry for an active trip */
    @GET("api/mobile/trips/")
    suspend fun getDriverTrips(
        @Query("status") status: String? = null,
        @Query("page") page: Int = 1,
        @Query("page_size") pageSize: Int = 20
    ): Response<TripListResponse>

    /** Get a specific trip by ID */
    @GET("api/mobile/trips/{tripId}/")
    suspend fun getTripDetails(
        @Path("tripId") tripId: Int
    ): Response<TripDetail>

    /** Search trips by date range or location */
    @POST("api/mobile/trips/search/")
    suspend fun searchTrips(
        @Body request: TripSearchRequest
    ): Response<TripListResponse>
    @POST("api/mobile/trips/{tripId}/stop/")
    suspend fun stopTrip(
        @Path("tripId") tripId: Int
    ): Response<StopTripResponse>

    @POST("api/mobile/trips/{tripId}/telemetry/")
    suspend fun sendTelemetry(
        @Header("Authorization") token: String,
        @Path("tripId") tripId: Int,
        @Body request: TelemetryRequest
    ): Response<TelemetryResponse>
}
