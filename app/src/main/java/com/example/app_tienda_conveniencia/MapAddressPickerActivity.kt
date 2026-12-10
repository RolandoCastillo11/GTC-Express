package com.example.app_tienda_conveniencia

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.Bundle
import android.view.MenuItem
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.floatingactionbutton.FloatingActionButton
import kotlinx.coroutines.launch
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.util.GeoPoint as OsmGeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import java.util.Locale

class MapAddressPickerActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_INITIAL_ADDRESS = "extra_initial_address"
        const val EXTRA_ADDRESS = "extra_address"
        const val EXTRA_LAT = "extra_lat"
        const val EXTRA_LNG = "extra_lng"
    }

    private lateinit var osmMapView: MapView
    private lateinit var selectedAddressTextView: TextView
    private lateinit var searchAddressEditText: EditText
    private lateinit var pinMarker: Marker

    private var selectedLat: Double = AddressUtils.STORE_LOCATION.lat
    private var selectedLng: Double = AddressUtils.STORE_LOCATION.lng
    private var selectedAddressText: String = ""

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            centerOnMyLocation()
        } else {
            Toast.makeText(
                this,
                "Permiso denegado. Selecciona tu calle directamente en el mapa.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_map_address_picker)

        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { onBackPressedDispatcher.onBackPressed() }

        osmMapView = findViewById(R.id.osmMapView)
        selectedAddressTextView = findViewById(R.id.selectedAddressTextView)
        searchAddressEditText = findViewById(R.id.searchAddressEditText)
        val searchButton = findViewById<Button>(R.id.searchAddressButton)
        val confirmButton = findViewById<Button>(R.id.confirmAddressButton)
        val myLocationFab = findViewById<FloatingActionButton>(R.id.myLocationFab)

        val initialAddress = intent.getStringExtra(EXTRA_INITIAL_ADDRESS)
        val initialCoords = AddressUtils.extractCoords(initialAddress)
        if (initialCoords != null) {
            selectedLat = initialCoords.lat
            selectedLng = initialCoords.lng
        }
        val cleanInitial = AddressUtils.stripCoords(initialAddress)
        if (cleanInitial.isNotBlank()) {
            selectedAddressText = cleanInitial
            searchAddressEditText.setText(cleanInitial)
        }

        setupOsmMap()

        if (initialCoords == null && cleanInitial.isNotBlank()) {
            searchAndCenter(cleanInitial)
        } else {
            reverseGeocode(selectedLat, selectedLng)
        }

        searchButton.setOnClickListener {
            val query = searchAddressEditText.text.toString().trim()
            if (query.isNotEmpty()) {
                searchAndCenter(query)
            } else {
                Toast.makeText(this, "Escribe una calle o colonia para buscar", Toast.LENGTH_SHORT).show()
            }
        }

        searchAddressEditText.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                val query = searchAddressEditText.text.toString().trim()
                if (query.isNotEmpty()) searchAndCenter(query)
                true
            } else {
                false
            }
        }

        myLocationFab.setOnClickListener {
            requestLocationOrCenter()
        }

        confirmButton.setOnClickListener {
            if (selectedAddressText.isBlank()) {
                selectedAddressText = String.format(Locale.US, "Tampico, Tamps. (%.5f, %.5f)", selectedLat, selectedLng)
            }
            val formatted = AddressUtils.formatAddressWithCoords(selectedAddressText, selectedLat, selectedLng)
            val result = Intent().apply {
                putExtra(EXTRA_ADDRESS, formatted)
                putExtra(EXTRA_LAT, selectedLat)
                putExtra(EXTRA_LNG, selectedLng)
            }
            setResult(RESULT_OK, result)
            finish()
        }
    }

    private fun setupOsmMap() {
        OsmMapHelper.setupMapView(osmMapView)
        val startPoint = OsmGeoPoint(selectedLat, selectedLng)
        osmMapView.controller.setZoom(16.0)
        osmMapView.controller.setCenter(startPoint)

        pinMarker = Marker(osmMapView).apply {
            position = startPoint
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            title = "Dirección seleccionada"
            isDraggable = true
            setOnMarkerDragListener(object : Marker.OnMarkerDragListener {
                override fun onMarkerDrag(marker: Marker?) {}
                override fun onMarkerDragStart(marker: Marker?) {}
                override fun onMarkerDragEnd(marker: Marker?) {
                    marker?.position?.let { pos ->
                        selectedLat = pos.latitude
                        selectedLng = pos.longitude
                        reverseGeocode(pos.latitude, pos.longitude)
                    }
                }
            })
        }

        val tapEventsOverlay = MapEventsOverlay(object : MapEventsReceiver {
            override fun singleTapConfirmedHelper(p: OsmGeoPoint?): Boolean {
                p ?: return false
                movePinTo(p.latitude, p.longitude, animateCamera = false)
                return true
            }

            override fun longPressHelper(p: OsmGeoPoint?): Boolean = false
        })

        osmMapView.overlays.add(tapEventsOverlay)
        osmMapView.overlays.add(pinMarker)
    }

    private fun requestLocationOrCenter() {
        val fineGranted = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (fineGranted || coarseGranted) {
            centerOnMyLocation()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        }
    }

    @SuppressLint("MissingPermission")
    private fun centerOnMyLocation() {
        try {
            val lm = getSystemService(Context.LOCATION_SERVICE) as LocationManager
            val gpsLoc = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            val netLoc = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            val loc = gpsLoc ?: netLoc

            val isEmulatorDefaultGoogleplex = loc != null &&
                loc.latitude in 37.3..37.5 &&
                loc.longitude in -122.2..-121.9

            if (loc != null && !isEmulatorDefaultGoogleplex) {
                movePinTo(loc.latitude, loc.longitude, animateCamera = true)
            } else {
                movePinTo(AddressUtils.STORE_LOCATION.lat, AddressUtils.STORE_LOCATION.lng, animateCamera = true)
                Toast.makeText(this, "Ubicación centrada en Tampico, Tamaulipas", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            movePinTo(AddressUtils.STORE_LOCATION.lat, AddressUtils.STORE_LOCATION.lng, animateCamera = true)
            Toast.makeText(this, "Ubicación centrada en Tampico, Tamaulipas", Toast.LENGTH_SHORT).show()
        }
    }

    private fun movePinTo(lat: Double, lng: Double, animateCamera: Boolean) {
        selectedLat = lat
        selectedLng = lng
        val osmPoint = OsmGeoPoint(lat, lng)
        pinMarker.position = osmPoint
        if (animateCamera) {
            osmMapView.controller.animateTo(osmPoint)
        }
        osmMapView.invalidate()
        reverseGeocode(lat, lng)
    }

    private fun searchAndCenter(query: String) {
        selectedAddressTextView.text = "Buscando \"$query\"..."
        lifecycleScope.launch {
            val point = AddressUtils.geocodeAddress(this@MapAddressPickerActivity, query)
            if (point != null) {
                movePinTo(point.lat, point.lng, animateCamera = true)
            } else {
                Toast.makeText(
                    this@MapAddressPickerActivity,
                    "No se encontró esa dirección. Toca el mapa para fijar el pin.",
                    Toast.LENGTH_SHORT
                ).show()
                reverseGeocode(selectedLat, selectedLng)
            }
        }
    }

    private fun reverseGeocode(lat: Double, lng: Double) {
        selectedAddressTextView.text = "Obteniendo dirección..."
        lifecycleScope.launch {
            val resolved = AddressUtils.reverseGeocode(this@MapAddressPickerActivity, lat, lng)
            selectedAddressText = resolved
            selectedAddressTextView.text = resolved
        }
    }

    override fun onResume() {
        super.onResume()
        osmMapView.onResume()
    }

    override fun onPause() {
        super.onPause()
        osmMapView.onPause()
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            onBackPressedDispatcher.onBackPressed()
            return true
        }
        return super.onOptionsItemSelected(item)
    }
}
