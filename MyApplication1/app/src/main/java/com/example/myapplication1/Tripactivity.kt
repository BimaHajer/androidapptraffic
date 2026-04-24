package com.example.myapplication1

import android.Manifest
import android.content.pm.PackageManager
import android.location.Location
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.location.*
import com.google.android.material.floatingactionbutton.FloatingActionButton
import kotlinx.coroutines.launch
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay

class TripActivity : AppCompatActivity() {

    private lateinit var mapView: MapView
    private lateinit var locationOverlay: MyLocationNewOverlay
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var locationCallback: LocationCallback

    private var activeTripId: Int? = null
    private var isTripActive = false
    private val routePoints = mutableListOf<GeoPoint>()
    private var routePolyline: Polyline? = null

    private val telemetryHandler = Handler(Looper.getMainLooper())
    private val telemetryInterval = 5000L

    private val telemetryRunnable = object : Runnable {
        override fun run() {
            sendCurrentTelemetry()
            telemetryHandler.postDelayed(this, telemetryInterval)
        }
    }

    // UI refs
    private lateinit var tvStatus: TextView
    private lateinit var tvSpeed: TextView
    private lateinit var tvRsu: TextView
    private lateinit var tvTripId: TextView
    private lateinit var cardInfo: CardView
    private lateinit var btnStart: Button
    private lateinit var btnStop: Button

    private val prefs by lazy {
        getSharedPreferences("app_prefs", MODE_PRIVATE)
    }

    // ── Lifecycle ─────────────────────────────────────────────────────────────

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Configuration.getInstance().load(
            applicationContext,
            getSharedPreferences("osmdroid", MODE_PRIVATE)
        )
        Configuration.getInstance().userAgentValue = packageName

        setContentView(R.layout.activity_trip)

        mapView = findViewById(R.id.trip_map)
        mapView.setTileSource(TileSourceFactory.MAPNIK)
        mapView.setMultiTouchControls(true)
        mapView.controller.setZoom(16.0)

        tvStatus = findViewById(R.id.tv_trip_status)
        tvSpeed = findViewById(R.id.tv_speed)
        tvRsu = findViewById(R.id.tv_rsu)
        tvTripId = findViewById(R.id.tv_trip_id)
        cardInfo = findViewById(R.id.card_trip_info)
        btnStart = findViewById(R.id.btn_start_trip)
        btnStop = findViewById(R.id.btn_stop_trip)

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        setupLocationCallback()
        setupButtons()
        checkPermissions()
        checkActiveTrip()
    }

    override fun onResume() {
        super.onResume()
        mapView.onResume()
    }

    override fun onPause() {
        super.onPause()
        mapView.onPause()
    }

    override fun onDestroy() {
        super.onDestroy()
        mapView.onDetach()
        telemetryHandler.removeCallbacks(telemetryRunnable)
        stopLocationUpdates()
    }

    // ── Location ──────────────────────────────────────────────────────────────

    private fun setupLocationCallback() {
        locationCallback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let { onNewLocation(it) }
            }
        }
    }

    private fun startLocationUpdates() {
        if (ContextCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) return

        val request = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY, 3000L
        ).setMinUpdateIntervalMillis(2000L).build()

        fusedLocationClient.requestLocationUpdates(request, locationCallback, Looper.getMainLooper())
    }

    private fun stopLocationUpdates() {
        fusedLocationClient.removeLocationUpdates(locationCallback)
    }

    private fun onNewLocation(location: Location) {
        val gp = GeoPoint(location.latitude, location.longitude)
        routePoints.add(gp)
        mapView.controller.animateTo(gp)
        updateRoutePolyline()
        updateDriverMarker(gp)

        tvSpeed.text = "%.1f km/h".format(location.speed * 3.6)
    }

    private var lastLocation: Location? = null

    private fun sendCurrentTelemetry() {
        if (!isTripActive) return
        val tripId = activeTripId ?: return

        if (ContextCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) return

        fusedLocationClient.lastLocation.addOnSuccessListener { location ->
            // Extra safety: if trip stopped while waiting, don't send
            if (!isTripActive) return@addOnSuccessListener
            location ?: return@addOnSuccessListener
            lastLocation = location
            val token = RetrofitClient.getAuthHeader(prefs)

            lifecycleScope.launch {
                try {
                    val req = TelemetryRequest(
                        lat = location.latitude,
                        lon = location.longitude,
                        speed = location.speed.toDouble() * 3.6,
                        heading = location.bearing.toInt(),
                        accuracy = location.accuracy.toInt()
                    )
                    // If backend requires auth for telemetry, add token parameter
                    val response = RetrofitClient.apiService.sendTelemetry(token, tripId, req)
                    if (response.isSuccessful) {
                        val body = response.body()
                        body?.let {
                            tvRsu.text = if (it.currentRsu.isNotBlank()) it.currentRsu else "Aucun RSU"
                            tvTripId.text = "Trip #${it.tripId}"
                        }
                    } else {
                        Log.w("TripActivity", "Telemetry error: ${response.code()}")
                    }
                } catch (e: Exception) {
                    Log.e("TripActivity", "Telemetry exception: ${e.message}")
                }
            }
        }
    }

    // ── Map helpers ───────────────────────────────────────────────────────────

    private var driverMarker: Marker? = null

    private fun updateDriverMarker(gp: GeoPoint) {
        if (driverMarker == null) {
            driverMarker = Marker(mapView).apply {
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                title = "Ma position"
            }
            mapView.overlays.add(driverMarker)
        }
        driverMarker!!.position = gp
        mapView.invalidate()
    }

    private fun updateRoutePolyline() {
        routePolyline?.let { mapView.overlays.remove(it) }
        routePolyline = Polyline(mapView).apply {
            setPoints(routePoints)
            outlinePaint.color = android.graphics.Color.parseColor("#E8001C")
            outlinePaint.strokeWidth = 8f
        }
        mapView.overlays.add(routePolyline)
        mapView.invalidate()
    }

    // ── API calls ─────────────────────────────────────────────────────────────

    private fun checkActiveTrip() {
        val token = RetrofitClient.getAuthHeader(prefs)
        lifecycleScope.launch {
            try {
                val response = RetrofitClient.apiService.getActiveTrip(token)
                if (response.isSuccessful) {
                    val body = response.body()
                    if (body?.active == true) {
                        val trip = body.trip!!
                        activeTripId = trip.id
                        isTripActive = true
                        onTripStarted(trip.id)
                        tvStatus.text = "Trajet actif #${trip.id}"
                        tvRsu.text = if (trip.currentRsu.isNotBlank()) trip.currentRsu else "Aucun RSU"
                    }
                }
            } catch (e: Exception) {
                Log.e("TripActivity", "checkActiveTrip: ${e.message}")
            }
        }
    }

    private fun startTrip() {
        val token = RetrofitClient.getAuthHeader(prefs)
        val request = StartTripRequest(
            originLat = 35.5034, originLon = 11.0619,
            destLat = 35.5090, destLon = 11.0660
        )
        lifecycleScope.launch {
            try {
                val response = RetrofitClient.apiService.startTrip(token, request)
                if (response.isSuccessful) {
                    val trip = response.body()!!
                    activeTripId = trip.id
                    isTripActive = true
                    onTripStarted(trip.id)
                    Toast.makeText(this@TripActivity, "Trajet démarré #${trip.id}", Toast.LENGTH_SHORT).show()
                } else {
                    val err = response.errorBody()?.string() ?: "Erreur inconnue"
                    Toast.makeText(this@TripActivity, "Erreur: $err", Toast.LENGTH_LONG).show()
                    Log.e("TripActivity", "startTrip ${response.code()}: $err")
                }
            } catch (e: Exception) {
                Toast.makeText(this@TripActivity, "Réseau: ${e.message}", Toast.LENGTH_LONG).show()
                Log.e("TripActivity", "startTrip exception: ${e.message}")
            }
        }
    }

    private fun stopTrip() {
        val tripId = activeTripId ?: return
        val token = RetrofitClient.getAuthHeader(prefs)
        lifecycleScope.launch {
            try {
                val response = RetrofitClient.apiService.stopTrip(token, tripId)
                if (response.isSuccessful) {
                    onTripStopped()
                    Toast.makeText(this@TripActivity, "Trajet terminé ✓", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this@TripActivity, "Erreur arrêt trajet", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@TripActivity, "Réseau: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    // ── State transitions ─────────────────────────────────────────────────────

    private fun onTripStarted(tripId: Int) {
        btnStart.visibility = View.GONE
        btnStop.visibility = View.VISIBLE
        cardInfo.visibility = View.VISIBLE
        tvStatus.text = "Trajet actif #$tripId"
        tvTripId.text = "Trip #$tripId"
        startLocationUpdates()
        telemetryHandler.post(telemetryRunnable)
    }

    private fun onTripStopped() {
        isTripActive = false
        activeTripId = null
        btnStart.visibility = View.VISIBLE
        btnStop.visibility = View.GONE
        tvStatus.text = "Aucun trajet actif"
        telemetryHandler.removeCallbacks(telemetryRunnable)
        stopLocationUpdates()
        routePoints.clear()
        routePolyline?.let { mapView.overlays.remove(it) }
        mapView.invalidate()
    }

    // ── Buttons & permissions ─────────────────────────────────────────────────

    private fun setupButtons() {
        btnStart.setOnClickListener { startTrip() }
        btnStop.setOnClickListener { stopTrip() }

        findViewById<FloatingActionButton>(R.id.fab_my_location)?.setOnClickListener {
            if (::locationOverlay.isInitialized) {
                locationOverlay.myLocation?.let { mapView.controller.animateTo(it) }
            }
        }
    }

    private fun checkPermissions() {
        val perms = arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        val denied = perms.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (denied.isEmpty()) enableLocationOverlay()
        else ActivityCompat.requestPermissions(this, denied.toTypedArray(), 1)
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 1 && grantResults.isNotEmpty() &&
            grantResults[0] == PackageManager.PERMISSION_GRANTED
        ) {
            enableLocationOverlay()
            if (isTripActive) startLocationUpdates()
        }
    }

    private fun enableLocationOverlay() {
        locationOverlay = MyLocationNewOverlay(GpsMyLocationProvider(this), mapView)
        locationOverlay.enableMyLocation()
        mapView.overlays.add(locationOverlay)
        locationOverlay.runOnFirstFix {
            runOnUiThread {
                locationOverlay.myLocation?.let { mapView.controller.animateTo(it) }
            }
        }
    }
}