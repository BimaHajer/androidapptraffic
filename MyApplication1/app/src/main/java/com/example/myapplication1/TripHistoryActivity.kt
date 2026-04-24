package com.example.myapplication1

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class TripHistoryActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var searchEditText: TextInputEditText
    private lateinit var filterButton: MaterialButton
    private lateinit var statusChipGroup: ChipGroup
    private lateinit var progressBar: ProgressBar
    private lateinit var emptyView: TextView

    private lateinit var tripAdapter: TripAdapter
    private val trips = mutableListOf<TripDetail>()
    private var currentFilter = TripSearchRequest()
    private var currentPage = 1
    private var isLoading = false
    private var hasMorePages = true

    private val prefs by lazy {
        getSharedPreferences("app_prefs", MODE_PRIVATE)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_trip_history)

        setupViews()
        setupRecyclerView()
        setupSearchListener()
        loadTrips()
    }

    private fun setupViews() {
        recyclerView = findViewById(R.id.trips_recycler_view)
        searchEditText = findViewById(R.id.search_trips_input)
        filterButton = findViewById(R.id.filter_button)
        statusChipGroup = findViewById(R.id.status_chip_group)
        progressBar = findViewById(R.id.progress_bar)
        emptyView = findViewById(R.id.empty_view)

        filterButton.setOnClickListener { showFilterDialog() }

        // Setup status chips filtering
        statusChipGroup.setOnCheckedStateChangeListener { group, checkedIds ->
            val selectedChip = group.findViewById<Chip>(checkedIds.firstOrNull() ?: 0)
            currentFilter.status = when (selectedChip?.text.toString()) {
                "Actifs" -> "active"
                "Terminés" -> "completed"
                "Annulés" -> "cancelled"
                else -> null
            }
            resetAndReload()
        }
    }

    private fun setupRecyclerView() {
        tripAdapter = TripAdapter(trips) { tripId ->
            viewTripDetails(tripId)
        }
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = tripAdapter

        // Pagination scroll listener
        recyclerView.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                super.onScrolled(recyclerView, dx, dy)
                val layoutManager = recyclerView.layoutManager as LinearLayoutManager
                val lastVisiblePosition = layoutManager.findLastVisibleItemPosition()
                if (!isLoading && hasMorePages && lastVisiblePosition >= trips.size - 3) {
                    loadMoreTrips()
                }
            }
        })
    }

    private fun setupSearchListener() {
        searchEditText.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                currentFilter.searchText = s?.toString()?.takeIf { it.isNotBlank() }
                resetAndReload()
            }
        })
    }

    private fun showFilterDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_trip_filters, null)
        val startDateInput = dialogView.findViewById<TextInputEditText>(R.id.start_date_input)
        val endDateInput = dialogView.findViewById<TextInputEditText>(R.id.end_date_input)

        // Date pickers
        startDateInput.setOnClickListener {
            showDatePicker { date ->
                startDateInput.setText(date)
                currentFilter.startDate = date
            }
        }

        endDateInput.setOnClickListener {
            showDatePicker { date ->
                endDateInput.setText(date)
                currentFilter.endDate = date
            }
        }

        MaterialAlertDialogBuilder(this)
            .setTitle("Filtrer les trajets")
            .setView(dialogView)
            .setPositiveButton("Appliquer") { _, _ ->
                resetAndReload()
            }
            .setNegativeButton("Réinitialiser") { _, _ ->
                currentFilter = TripSearchRequest()
                searchEditText.text?.clear()
                statusChipGroup.clearCheck()
                resetAndReload()
            }
            .show()
    }

    private fun showDatePicker(onDateSelected: (String) -> Unit) {
        val datePicker = MaterialDatePicker.Builder.datePicker()
            .setTitleText("Sélectionner une date")
            .build()

        datePicker.addOnPositiveButtonClickListener { selection ->
            val date = Date(selection)
            val format = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            onDateSelected(format.format(date))
        }

        datePicker.show(supportFragmentManager, "date_picker")
    }

    private fun loadTrips() {
        lifecycleScope.launch {
            isLoading = true
            progressBar.isVisible = true

            try {
                val response = RetrofitClient.apiService.searchTrips(currentFilter)
                if (response.isSuccessful) {
                    val result = response.body()
                    if (result != null && result.results.isNotEmpty()) {
                        trips.clear()
                        trips.addAll(result.results)
                        tripAdapter.notifyDataSetChanged()
                        emptyView.isVisible = false
                        hasMorePages = result.next != null
                        currentPage = 1
                    } else {
                        emptyView.isVisible = true
                        trips.clear()
                        tripAdapter.notifyDataSetChanged()
                    }
                } else {
                    Toast.makeText(this@TripHistoryActivity,
                        "Erreur: ${response.code()}", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@TripHistoryActivity,
                    "Erreur réseau: ${e.message}", Toast.LENGTH_SHORT).show()
            } finally {
                isLoading = false
                progressBar.isVisible = false
            }
        }
    }

    private fun loadMoreTrips() {
        if (!hasMorePages) return

        lifecycleScope.launch {
            isLoading = true
            val nextPage = currentPage + 1

            try {
                val searchRequest = currentFilter.copy(page = nextPage)
                val response = RetrofitClient.apiService.searchTrips(searchRequest)
                if (response.isSuccessful) {
                    val result = response.body()
                    if (result != null) {
                        val startIndex = trips.size
                        trips.addAll(result.results)
                        tripAdapter.notifyItemRangeInserted(startIndex, result.results.size)
                        currentPage = nextPage
                        hasMorePages = result.next != null
                    }
                }
            } catch (e: Exception) {
                // Handle error silently for pagination
            } finally {
                isLoading = false
            }
        }
    }

    private fun resetAndReload() {
        currentPage = 1
        hasMorePages = true
        loadTrips()
    }

    private fun viewTripDetails(tripId: Int) {
        // Navigate to trip detail view or reuse TripActivity in view mode
        val intent = Intent(this, TripDetailActivity::class.java)
        intent.putExtra("trip_id", tripId)
        startActivity(intent)
    }

    // RecyclerView Adapter
    inner class TripAdapter(
        private val trips: List<TripDetail>,
        private val onItemClick: (Int) -> Unit
    ) : RecyclerView.Adapter<TripAdapter.TripViewHolder>() {

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TripViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_trip, parent, false)
            return TripViewHolder(view)
        }

        override fun onBindViewHolder(holder: TripViewHolder, position: Int) {
            holder.bind(trips[position])
        }

        override fun getItemCount() = trips.size

        inner class TripViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
            private val cardView: CardView = itemView.findViewById(R.id.trip_card)
            private val tripIdText: TextView = itemView.findViewById(R.id.trip_id_text)
            private val tripStatusText: TextView = itemView.findViewById(R.id.trip_status_text)
            private val routeText: TextView = itemView.findViewById(R.id.route_text)
            private val dateText: TextView = itemView.findViewById(R.id.date_text)
            private val distanceText: TextView = itemView.findViewById(R.id.distance_text)

            fun bind(trip: TripDetail) {
                tripIdText.text = "Trajet #${trip.id}"
                tripStatusText.text = trip.status
                tripStatusText.setTextColor(getStatusColor(trip.status))
                routeText.text = "Départ → Arrivée"
                dateText.text = formatDate(trip.startedAt)
                formatDistance(trip)

                cardView.setOnClickListener { onItemClick(trip.id) }
            }

            private fun getStatusColor(status: String): Int {
                return when (status.lowercase()) {
                    "active" -> android.graphics.Color.parseColor("#4CAF50")
                    "completed" -> android.graphics.Color.parseColor("#2196F3")
                    else -> android.graphics.Color.parseColor("#9E9E9E")
                }
            }

            private fun formatDate(dateString: String?): String {
                if (dateString.isNullOrEmpty()) return "Date inconnue"
                return try {
                    val inputFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault())
                    val outputFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
                    val date = inputFormat.parse(dateString)
                    outputFormat.format(date ?: Date())
                } catch (e: Exception) {
                    dateString
                }
            }

            private fun formatDistance(trip: TripDetail) {
                // Calculate approximate distance between origin and destination
                val distance = calculateDistance(
                    trip.originLat, trip.originLon,
                    trip.destLat, trip.destLon
                )
                distanceText.text = String.format("Distance: %.1f km", distance)
            }

            private fun calculateDistance(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
                val R = 6371 // Earth radius in km
                val dLat = Math.toRadians(lat2 - lat1)
                val dLon = Math.toRadians(lon2 - lon1)
                val a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                        Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
                        Math.sin(dLon / 2) * Math.sin(dLon / 2)
                val c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a))
                return R * c
            }
        }
    }
}