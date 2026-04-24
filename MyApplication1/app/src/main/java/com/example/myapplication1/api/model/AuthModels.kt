package com.example.myapplication1
import com.google.gson.annotations.SerializedName

data class LoginRequest(
    val username:    String,
    val password: String
)

data class LoginResponse(
    val refresh: String,
    val access:  String,
    val user:    UserData
)

data class UserData(
    val id:         Int,
    val username:   String,
    val email:      String,
    val first_name: String,
    val last_name:  String
)
data class SimData(
    val step: Double = 0.0,
    val vehicles: List<Vehicle> = emptyList(),
    val alerts: List<Alert> = emptyList(),
    val metrics: List<Metric> = emptyList(),
    val stats: Stats? = null,
    val security: Security? = null,
    val scenario: Scenario = Scenario()
)

data class Vehicle(
    val id: String = "",
    val lat: Double = 0.0,
    val lon: Double = 0.0,
    val speed: Double = 0.0,
    val is_attacker: Boolean = false,
    val attack_type: String? = null,   // ✅ nullable
    val trusted: Boolean = true,
    val dropped: Boolean = false,
    val rsu: String = "",
    val distance_rsu: Double = 0.0,
    val pdr: Double = 0.0,
    val delay: Double = 0.0,
    val throughput: Double = 0.0,
    val edge_node: String = "",
    val edge_lat_ms: Double = 0.0,
    val zone_color: String = "#00b8d9",
    val zone_city: String = ""
)

data class Alert(
    val id: String = "",
    val time: Double = 0.0,
    val timestamp: String = "",
    val type: String = "",
    val level: String = "",
    val vehicle_id: String = "",
    val message: String = "",
    val action: String = "",
    val status: String = ""
)

data class Metric(
    val t: Double = 0.0,
    val pdr: Double = 0.0,
    val delay: Double = 0.0,
    val throughput: Double = 0.0,
    val vehicles: Int = 0
)

data class Stats(
    val total_vehicles: Int = 0,
    val legit_vehicles: Int = 0,
    val attacker_vehicles: Int = 0,
    val avg_speed: Double = 0.0,
    val avg_pdr: Double = 0.0,
    val avg_delay: Double = 0.0,
    val avg_throughput: Double = 0.0,
    val alerts_count: Int = 0,
    val sim_time: Double = 0.0
)

data class Security(
    val blacklist: List<String> = emptyList(),
    val attacker_breakdown: Map<String, Int> = emptyMap()
)

data class Scenario(
    val id: Int = 0,
    val name: String = "",
    val city: String = "",
    val rsu_positions: List<RsuPosition> = emptyList()
)

data class RsuPosition(
    val id: String = "",
    val lat: Double = 0.0,
    val lon: Double = 0.0,
    val name: String = "",
    val range: Int = 350
)
data class RegisterResponse(
    val id: Int?,
    val username: String?,
    val email: String?,
    val message: String?       // some APIs return a message field
)
data class RegisterRequest(
    val username: String,
    val email: String,
    val password: String
)
data class StartTripRequest(
    @SerializedName("origin_lat")  val originLat: Double,
    @SerializedName("origin_lon")  val originLon: Double,
    @SerializedName("dest_lat")    val destLat:   Double,
    @SerializedName("dest_lon")    val destLon:   Double
)

data class TelemetryRequest(
    @SerializedName("lat")      val lat:      Double,
    @SerializedName("lon")      val lon:      Double,
    @SerializedName("speed")    val speed:    Double,
    @SerializedName("heading")  val heading:  Int,
    @SerializedName("accuracy") val accuracy: Int
)

data class TelemetryResponse(
    @SerializedName("status")      val status:     String,
    @SerializedName("trip_id")     val tripId:     Int,
    @SerializedName("current_lat") val currentLat: Double,
    @SerializedName("current_lon") val currentLon: Double,
    @SerializedName("current_rsu") val currentRsu: String
)

data class ActiveTripResponse(
    @SerializedName("active") val active: Boolean,
    @SerializedName("trip")   val trip:   TripDetail?
)

data class TripDetail(
    @SerializedName("id")              val id:             Int,
    @SerializedName("driver_username") val driverUsername: String,
    @SerializedName("status")          val status:         String,
    @SerializedName("origin_lat")      val originLat:      Double,
    @SerializedName("origin_lon")      val originLon:      Double,
    @SerializedName("dest_lat")        val destLat:        Double,
    @SerializedName("dest_lon")        val destLon:        Double,
    @SerializedName("current_lat")     val currentLat:     Double,
    @SerializedName("current_lon")     val currentLon:     Double,
    @SerializedName("current_speed")   val currentSpeed:   Double,
    @SerializedName("current_rsu")     val currentRsu:     String,
    @SerializedName("started_at")      val startedAt:      String?,
    @SerializedName("ended_at")        val endedAt:        String?
)

data class StopTripResponse(
    @SerializedName("id")              val id:             Int,
    @SerializedName("driver_username") val driverUsername: String,
    @SerializedName("status")          val status:         String,
    @SerializedName("origin_lat")      val originLat:      Double,
    @SerializedName("origin_lon")      val originLon:      Double,
    @SerializedName("dest_lat")        val destLat:        Double,
    @SerializedName("dest_lon")        val destLon:        Double,
    @SerializedName("current_lat")     val currentLat:     Double,
    @SerializedName("current_lon")     val currentLon:     Double,
    @SerializedName("current_speed")   val currentSpeed:   Double,
    @SerializedName("current_rsu")     val currentRsu:     String,
    @SerializedName("started_at")      val startedAt:      String?,
    @SerializedName("ended_at")        val endedAt:        String?
)
data class TripListResponse(
    @SerializedName("count") val count: Int,
    @SerializedName("next") val next: String?,
    @SerializedName("previous") val previous: String?,
    @SerializedName("results") val results: List<TripDetail>
)

data class TripSearchRequest(
    @SerializedName("start_date") var startDate: String? = null,
    @SerializedName("end_date") var endDate: String? = null,
    @SerializedName("status") var status: String? = null,
    @SerializedName("search_text") var searchText: String? = null,
    @SerializedName("page") var page: Int = 1
)
data class TripSummary(
    @SerializedName("id") val id: Int,
    @SerializedName("status") val status: String,
    @SerializedName("origin_lat") val originLat: Double,
    @SerializedName("origin_lon") val originLon: Double,
    @SerializedName("dest_lat") val destLat: Double,
    @SerializedName("dest_lon") val destLon: Double,
    @SerializedName("started_at") val startedAt: String?,
    @SerializedName("ended_at") val endedAt: String?,
    @SerializedName("total_distance_km") val totalDistanceKm: Double?,
    @SerializedName("total_duration_min") val totalDurationMin: Double?
)
data class ErrorResponse(
    @SerializedName("error") val error: String
)