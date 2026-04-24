package com.example.myapplication1

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.View
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay

class MapActivity : AppCompatActivity() {

    private lateinit var mapView: MapView
    private lateinit var locationOverlay: MyLocationNewOverlay
    private val PERMISSION_REQUEST_CODE = 1

    private var vehicles: List<Vehicle>         = emptyList()
    private var rsuPositions: List<RsuPosition> = emptyList()

    private val refreshHandler  = Handler(Looper.getMainLooper())
    private val refreshRunnable = object : Runnable {
        override fun run() {
            fetchSimData()
            refreshHandler.postDelayed(this, 3000)
        }
    }

    // ── Lifecycle ─────────────────────────────────────────────────────────────

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        Configuration.getInstance().load(
            applicationContext,
            getSharedPreferences("osmdroid", MODE_PRIVATE)
        )
        Configuration.getInstance().userAgentValue = packageName

        setContentView(R.layout.activity_map)

        mapView = findViewById(R.id.map)
        mapView.setTileSource(TileSourceFactory.MAPNIK)
        mapView.setMultiTouchControls(true)
        mapView.controller.setZoom(15.0)
        mapView.controller.setCenter(GeoPoint(36.819, 10.1658))

        setupButtons()
        checkPermissions()

        // ✅ Show hardcoded test markers immediately
        testWithHardcodedData()
    }

    override fun onResume() {
        super.onResume()
        mapView.onResume()
        refreshHandler.post(refreshRunnable)
    }

    override fun onPause() {
        super.onPause()
        mapView.onPause()
        refreshHandler.removeCallbacks(refreshRunnable)
    }

    override fun onDestroy() {
        super.onDestroy()
        mapView.onDetach()
        refreshHandler.removeCallbacks(refreshRunnable)
    }

    // ── Hardcoded test ────────────────────────────────────────────────────────

    private fun testWithHardcodedData() {
        Log.d("MapActivity", "Loading hardcoded test data")
        vehicles = listOf(
            Vehicle(id = "V1",  lat = 36.8190, lon = 10.1658,
                is_attacker = false, speed = 50.0),
            Vehicle(id = "V2",  lat = 36.8150, lon = 10.1750,
                is_attacker = true,  attack_type = "BLACKHOLE", speed = 80.0),
            Vehicle(id = "V3",  lat = 36.8220, lon = 10.1640,
                is_attacker = true,  attack_type = "DOS",       speed = 0.0),
            Vehicle(id = "V4",  lat = 36.8080, lon = 10.1810,
                is_attacker = true,  attack_type = "SYBIL",     speed = 30.0),
            Vehicle(id = "V5",  lat = 36.8060, lon = 10.1590,
                is_attacker = true,  attack_type = "MITM",      speed = 20.0)
        )
        rsuPositions = listOf(
            RsuPosition(id = "RSU_001", lat = 36.8190, lon = 10.1658,
                name = "Tunis Centre", range = 350),
            RsuPosition(id = "RSU_002", lat = 36.8310, lon = 10.1800,
                name = "Tunis Nord",   range = 350),
            RsuPosition(id = "RSU_005", lat = 36.7900, lon = 10.1550,
                name = "Tunis Ouest",  range = 350)
        )
        refreshMarkers()
    }

    // ── API ───────────────────────────────────────────────────────────────────

    private fun fetchSimData() {
        lifecycleScope.launch {
            try {
                Log.d("MapActivity", "Fetching from API...")
                val response = RetrofitClient.apiService2.getSimData()
                Log.d("MapActivity", "HTTP ${response.code()}")

                if (response.isSuccessful) {
                    val body = response.body()
                    if (body != null) {
                        Log.d("MapActivity", "✅ vehicles=${body.vehicles.size} rsu=${body.scenario.rsu_positions.size}")
                        vehicles     = body.vehicles
                        rsuPositions = body.scenario.rsu_positions
                        runOnUiThread { refreshMarkers() }
                    } else {
                        Log.e("MapActivity", "❌ body is null")
                    }
                } else {
                    Log.e("MapActivity", "❌ error body: ${response.errorBody()?.string()}")
                }
            } catch (e: Exception) {
                Log.e("MapActivity", "❌ ${e.javaClass.simpleName}: ${e.message}")
            }
        }
    }

    // ── Markers ───────────────────────────────────────────────────────────────

    private fun refreshMarkers() {
        Log.d("MapActivity", "refreshMarkers: ${vehicles.size} vehicles, ${rsuPositions.size} RSUs")

        mapView.overlays.clear()

        if (::locationOverlay.isInitialized) {
            mapView.overlays.add(locationOverlay)
        }

        // RSU markers
        for (rsu in rsuPositions) {
            val marker = Marker(mapView)
            marker.position = GeoPoint(rsu.lat, rsu.lon)
            marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            marker.icon    = createRsuDrawable(rsu.id)
            marker.title   = rsu.name
            marker.snippet = "RSU • Range: ${rsu.range}m"
            mapView.overlays.add(marker)
        }

        // Vehicle markers
        for (vehicle in vehicles) {
            val marker = Marker(mapView)
            marker.position = GeoPoint(vehicle.lat, vehicle.lon)
            marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            marker.icon    = createVehicleDrawable(vehicle)
            marker.title   = "Véhicule #${vehicle.id}"
            marker.snippet = buildSnippet(vehicle)
            mapView.overlays.add(marker)
        }

        Log.d("MapActivity", "Total overlays: ${mapView.overlays.size}")
        mapView.invalidate()
    }

    private fun buildSnippet(v: Vehicle): String = buildString {
        append("${"%.1f".format(v.speed)} km/h")
        append(" • PDR: ${"%.2f".format(v.pdr)}")
        append(" • ${v.rsu}")
        if (v.is_attacker) append(" ⚠️ ${v.attack_type ?: "UNKNOWN"}")
    }

    // ── Vehicle pin ───────────────────────────────────────────────────────────

    private fun createVehicleDrawable(v: Vehicle): android.graphics.drawable.BitmapDrawable {
        val size   = 72
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val cx     = size / 2f
        val cy     = size / 2f
        val r      = size * 0.38f

        val fillColor = when {
            !v.is_attacker              -> Color.parseColor("#00b8d9") // trusted  – cyan
            v.attack_type == "BLACKHOLE"-> Color.parseColor("#f0384a") // blackhole– red
            v.attack_type == "DOS"      -> Color.parseColor("#f59e0b") // dos      – amber
            v.attack_type == "SYBIL"    -> Color.parseColor("#8b5cf6") // sybil   – purple
            v.attack_type == "MITM"     -> Color.parseColor("#ec4899") // mitm    – pink
            else                        -> Color.parseColor("#999999")
        }

        // Shadow
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#55000000")
            style = Paint.Style.FILL
        }.also { canvas.drawCircle(cx + 2f, cy + 3f, r, it) }

        // Fill
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fillColor
            style = Paint.Style.FILL
        }.also { canvas.drawCircle(cx, cy, r, it) }

        // White border
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color       = Color.WHITE
            style       = Paint.Style.STROKE
            strokeWidth = 4f
        }.also { canvas.drawCircle(cx, cy, r, it) }

        // ID text
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color     = Color.WHITE
            textSize  = if (v.id.length <= 3) 22f else 16f
            typeface  = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }.also { canvas.drawText(v.id, cx, cy + 8f, it) }

        return android.graphics.drawable.BitmapDrawable(resources, bitmap)
    }

    // ── RSU pin ───────────────────────────────────────────────────────────────

    private fun createRsuDrawable(rsuId: String): android.graphics.drawable.BitmapDrawable {
        val size   = 72
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val cx     = size / 2f
        val cy     = size / 2f
        val r      = size * 0.40f

        // Shadow
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#55000000")
            style = Paint.Style.FILL
        }.also { canvas.drawCircle(cx + 2f, cy + 3f, r, it) }

        // Dark fill
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1a1a2e")
            style = Paint.Style.FILL
        }.also { canvas.drawCircle(cx, cy, r, it) }

        // Cyan border
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color       = Color.parseColor("#00b8d9")
            style       = Paint.Style.STROKE
            strokeWidth = 5f
        }.also { canvas.drawCircle(cx, cy, r, it) }

        // Label e.g. "R1"
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color     = Color.parseColor("#00b8d9")
            textSize  = 20f
            typeface  = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }.also {
            val label = rsuId.replace("RSU_", "R")
            canvas.drawText(label, cx, cy + 8f, it)
        }

        return android.graphics.drawable.BitmapDrawable(resources, bitmap)
    }

    // ── Permissions ───────────────────────────────────────────────────────────

    private fun checkPermissions() {
        val perms = arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        val denied = perms.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (denied.isEmpty()) enableLocation()
        else ActivityCompat.requestPermissions(
            this, denied.toTypedArray(), PERMISSION_REQUEST_CODE
        )
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == PERMISSION_REQUEST_CODE &&
            grantResults.isNotEmpty() &&
            grantResults[0] == PackageManager.PERMISSION_GRANTED
        ) {
            enableLocation()
        }
    }

    private fun enableLocation() {
        locationOverlay = MyLocationNewOverlay(GpsMyLocationProvider(this), mapView)
        locationOverlay.enableMyLocation()
        mapView.overlays.add(locationOverlay)
        locationOverlay.runOnFirstFix {
            runOnUiThread {
                val loc = locationOverlay.myLocation ?: return@runOnUiThread
                mapView.controller.animateTo(loc)
            }
        }
    }

    // ── Buttons ───────────────────────────────────────────────────────────────

    private fun setupButtons() {
        findViewById<ImageButton>(R.id.btn_locate)?.setOnClickListener {
            if (::locationOverlay.isInitialized) {
                locationOverlay.enableFollowLocation()
                locationOverlay.myLocation?.let { mapView.controller.animateTo(it) }
            } else {
                checkPermissions()
            }

        }

        findViewById<com.google.android.material.floatingactionbutton.FloatingActionButton>(
            R.id.fab_center
        )?.setOnClickListener {
            mapView.controller.setZoom(15.0)
            mapView.controller.animateTo(GeoPoint(36.819, 10.1658))
        }

        findViewById<ImageButton>(R.id.btn_close_popup)?.setOnClickListener {
            findViewById<CardView>(R.id.station_popup)?.visibility = View.GONE
        }

        setupBottomNav()
    }

    private fun setupBottomNav() {
        val navIds = listOf(
            R.id.nav_carte,
            R.id.nav_trajet,
            R.id.nav_info,
            R.id.nav_profil
        )
        navIds.forEach { id ->
            findViewById<LinearLayout>(id)?.setOnClickListener {
                navIds.forEach { navId ->
                    val item = findViewById<LinearLayout>(navId)
                    (item?.getChildAt(0) as? ImageButton)
                        ?.setColorFilter(Color.parseColor("#AAAAAA"))
                    (item?.getChildAt(1) as? TextView)
                        ?.setTextColor(Color.parseColor("#AAAAAA"))
                }
                val sel = findViewById<LinearLayout>(id)
                (sel?.getChildAt(0) as? ImageButton)
                    ?.setColorFilter(Color.parseColor("#E8001C"))
                (sel?.getChildAt(1) as? TextView)
                    ?.setTextColor(Color.parseColor("#E8001C"))

                when (id) {
                    R.id.nav_profil ->
                        startActivity(Intent(this, ProfileActivity::class.java))
                }
            }
        }
    }
}