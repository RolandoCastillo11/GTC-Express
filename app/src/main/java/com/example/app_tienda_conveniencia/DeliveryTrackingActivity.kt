package com.example.app_tienda_conveniencia

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.Uri
import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.DrawableCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.material.appbar.MaterialToolbar
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint as OsmGeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import java.util.Locale

class DeliveryTrackingActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_ORDER_ID = "extra_order_id"
        const val EXTRA_MODE = "extra_mode"
        const val MODE_DRIVER = "DRIVER"
        const val MODE_CLIENT = "CLIENT"
    }

    private lateinit var trackingOsmMapView: MapView
    private lateinit var statusTextView: TextView
    private lateinit var destinationTextView: TextView
    private lateinit var etaTextView: TextView
    private lateinit var productsSummaryTextView: TextView
    private lateinit var driverControlsLayout: LinearLayout
    private lateinit var startDeliveryButton: Button
    private lateinit var completeDeliveryButton: Button
    private lateinit var simulateStepButton: Button
    private lateinit var openExternalNavButton: Button
    private lateinit var callCustomerButton: Button
    private var customerPhone: String? = null

    private var driverMarker: Marker? = null
    private var destinationMarker: Marker? = null
    private var routePolyline: Polyline? = null
    private var hasFittedCamera: Boolean = false

    private var orderId: Int = -1
    private var mode: String = MODE_CLIENT
    private var currentOrder: Venta? = null
    private var destinationPoint: GeoPoint = AddressUtils.STORE_LOCATION
    private var driverPoint: GeoPoint = AddressUtils.STORE_LOCATION
    private var routePoints: List<GeoPoint> = emptyList()
    private var simulatedRouteIndex: Int = 0
    private var pollingJob: Job? = null
    private var locationManager: LocationManager? = null

    private val gpsListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            val isEmulatorDefaultGoogleplex = location.latitude in 37.3..37.5 &&
                location.longitude in -122.2..-121.9
            if (!isEmulatorDefaultGoogleplex && mode == MODE_DRIVER && currentOrder?.estado == "En Camino") {
                updateDriverPosition(GeoPoint(location.latitude, location.longitude), pushToDb = true)
            }
        }
    }

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            startGpsUpdates()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_delivery_tracking)

        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { onBackPressedDispatcher.onBackPressed() }

        orderId = intent.getIntExtra(EXTRA_ORDER_ID, -1)
        mode = intent.getStringExtra(EXTRA_MODE) ?: MODE_CLIENT

        if (orderId == -1) {
            Toast.makeText(this, "Pedido no válido", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        statusTextView = findViewById(R.id.trackingStatusTextView)
        destinationTextView = findViewById(R.id.trackingDestinationTextView)
        etaTextView = findViewById(R.id.trackingEtaTextView)
        productsSummaryTextView = findViewById(R.id.trackingProductsSummaryTextView)
        trackingOsmMapView = findViewById(R.id.trackingOsmMapView)
        driverControlsLayout = findViewById(R.id.driverControlsLayout)
        startDeliveryButton = findViewById(R.id.startDeliveryButton)
        completeDeliveryButton = findViewById(R.id.completeDeliveryButton)
        simulateStepButton = findViewById(R.id.simulateStepButton)
        openExternalNavButton = findViewById(R.id.openExternalNavButton)
        callCustomerButton = findViewById(R.id.callCustomerButton)

        callCustomerButton.setOnClickListener {
            val phone = customerPhone
            if (!phone.isNullOrBlank()) {
                startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
            } else {
                Toast.makeText(this, "El cliente no tiene teléfono registrado", Toast.LENGTH_SHORT).show()
            }
        }

        supportActionBar?.title = if (mode == MODE_DRIVER) "Entrega #$orderId" else "Rastreo Pedido #$orderId"
        driverControlsLayout.visibility = if (mode == MODE_DRIVER) View.VISIBLE else View.GONE

        setupOsmMap()
        setupDriverButtons()
        loadInitialOrderAndRoute()
    }

    private fun setupOsmMap() {
        OsmMapHelper.setupMapView(trackingOsmMapView)
        trackingOsmMapView.controller.setZoom(14.5)
        trackingOsmMapView.controller.setCenter(
            OsmGeoPoint(AddressUtils.STORE_LOCATION.lat, AddressUtils.STORE_LOCATION.lng)
        )
    }

    private fun setupDriverButtons() {
        startDeliveryButton.setOnClickListener {
            val driver = SessionManager.currentEmployee.value ?: return@setOnClickListener
            val driverId = driver.id_usuario ?: return@setOnClickListener
            lifecycleScope.launch {
                val ok = OrderManager.updateOrderStatus(orderId, "En Camino", driverId)
                if (ok) {
                    OrderManager.updateDriverLocation(orderId, driverId, driverPoint.lat, driverPoint.lng)
                    currentOrder = currentOrder?.copy(estado = "En Camino", id_empleado = driverId)
                    updateHeaderUi()
                    requestGpsPermissionAndStart()
                    Toast.makeText(
                        this@DeliveryTrackingActivity,
                        "Entrega iniciada. Compartiendo ruta con el cliente.",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    Toast.makeText(this@DeliveryTrackingActivity, "No se pudo iniciar la entrega", Toast.LENGTH_SHORT).show()
                }
            }
        }

        completeDeliveryButton.setOnClickListener {
            val driver = SessionManager.currentEmployee.value ?: return@setOnClickListener
            val driverId = driver.id_usuario ?: return@setOnClickListener
            lifecycleScope.launch {
                val ok = OrderManager.updateOrderStatus(orderId, "Entregado", driverId)
                if (ok) {
                    currentOrder = currentOrder?.copy(estado = "Entregado")
                    updateHeaderUi()
                    stopGpsUpdates()
                    Toast.makeText(this@DeliveryTrackingActivity, "Pedido marcado como Entregado", Toast.LENGTH_LONG).show()
                    finish()
                } else {
                    Toast.makeText(this@DeliveryTrackingActivity, "Error al marcar como entregado", Toast.LENGTH_SHORT).show()
                }
            }
        }

        simulateStepButton.setOnClickListener {
            if (routePoints.isEmpty()) {
                Toast.makeText(this, "Ruta aún no calculada", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val stepSize = maxOf(1, routePoints.size / 6)
            simulatedRouteIndex = minOf(routePoints.lastIndex, simulatedRouteIndex + stepSize)
            val nextPt = routePoints[simulatedRouteIndex]
            val remaining = routePoints.subList(simulatedRouteIndex, routePoints.size)
            updateDriverPosition(nextPt, pushToDb = true, remainingPoints = remaining)
        }

        openExternalNavButton.setOnClickListener {
            val uri = Uri.parse(
                String.format(
                    Locale.US,
                    "google.navigation:q=%.6f,%.6f",
                    destinationPoint.lat,
                    destinationPoint.lng
                )
            )
            val mapIntent = Intent(Intent.ACTION_VIEW, uri)
            if (mapIntent.resolveActivity(packageManager) != null) {
                startActivity(mapIntent)
            } else {
                val geoUri = Uri.parse(
                    String.format(
                        Locale.US,
                        "geo:%.6f,%.6f?q=%.6f,%.6f(Entrega)",
                        destinationPoint.lat,
                        destinationPoint.lng,
                        destinationPoint.lat,
                        destinationPoint.lng
                    )
                )
                startActivity(Intent(Intent.ACTION_VIEW, geoUri))
            }
        }
    }

    private fun loadInitialOrderAndRoute() {
        lifecycleScope.launch {
            val order = OrderManager.getOrderById(orderId)
            if (order == null) {
                Toast.makeText(this@DeliveryTrackingActivity, "No se encontró el pedido", Toast.LENGTH_SHORT).show()
                finish()
                return@launch
            }
            currentOrder = order
            updateHeaderUi()

            if (InventoryManager.productList.value.isNullOrEmpty()) {
                InventoryManager.refreshProducts()
            }
            val productsList = InventoryManager.productList.value.orEmpty()
            if (order.detalles.isNotEmpty()) {
                val summary = order.detalles.joinToString(", ") { d ->
                    val name = productsList.find { it.id_producto == d.id_producto }?.nombre ?: "Producto #${d.id_producto}"
                    "${d.cantidad}x $name"
                }
                productsSummaryTextView.text = "Artículos: $summary"
                productsSummaryTextView.visibility = View.VISIBLE
            }
            if (mode == MODE_DRIVER) {
                customerPhone = UserManager.getUserById(order.id_cliente)?.telefono
                callCustomerButton.visibility = if (!customerPhone.isNullOrBlank()) View.VISIBLE else View.GONE
            }

            val storedLat = order.destinoLat
            val storedLng = order.destinoLng
            val rawAddress = order.clienteDireccion.orEmpty()
            destinationPoint = if (storedLat != null && storedLng != null) {
                GeoPoint(storedLat, storedLng)
            } else {
                AddressUtils.geocodeAddress(this@DeliveryTrackingActivity, rawAddress)
                    ?: GeoPoint(
                        AddressUtils.STORE_LOCATION.lat + 0.012,
                        AddressUtils.STORE_LOCATION.lng + 0.010
                    )
            }

            val branchOrigin = AddressUtils.getBranchOriginForDestination(destinationPoint)
            driverPoint = branchOrigin

            val orderDriverLat = order.repartidorLat
            val orderDriverLng = order.repartidorLng
            if (orderDriverLat != null && orderDriverLng != null) {
                val candidate = GeoPoint(orderDriverLat, orderDriverLng)
                if (AddressUtils.haversineKm(candidate, destinationPoint) <= 50.0) {
                    driverPoint = candidate
                }
            } else if (order.id_empleado != null) {
                OrderManager.getDriverLocation(order.id_empleado)?.let { loc ->
                    if (AddressUtils.haversineKm(loc, destinationPoint) <= 50.0) {
                        driverPoint = loc
                    }
                }
            }

            if (mode == MODE_DRIVER && order.estado == "En Camino") {
                requestGpsPermissionAndStart()
            }

            recalculateRouteAndDraw()

            if (mode == MODE_CLIENT) {
                startClientPolling()
            }
        }
    }

    private fun updateHeaderUi() {
        val order = currentOrder ?: return
        val paymentMethod = order.metodoPago
            ?: AddressUtils.extractPaymentMethod(order.clienteDireccion)
            ?: "Efectivo"
        statusTextView.text = "Estado: ${order.estado} | Pago: $paymentMethod | ${order.clienteNombre ?: "Cliente"}"
        val cleanAddr = AddressUtils.stripCoords(order.clienteDireccion).ifBlank { "Dirección no especificada" }
        destinationTextView.text = "Destino: $cleanAddr"

        if (mode == MODE_DRIVER) {
            val isPendingOrSent = order.estado == "Pendiente" || order.estado == "Enviado"
            val isInProgress = order.estado == "En Camino"
            startDeliveryButton.isEnabled = isPendingOrSent
            completeDeliveryButton.isEnabled = isInProgress || isPendingOrSent
            simulateStepButton.isEnabled = isInProgress
        }
    }

    private suspend fun recalculateRouteAndDraw() {
        val route = AddressUtils.fetchDrivingRoute(driverPoint, destinationPoint)
        routePoints = route.points
        simulatedRouteIndex = 0
        etaTextView.text = String.format(
            Locale.getDefault(),
            "Distancia restante: %.2f km • Tiempo estimado: %.0f min",
            route.distanceKm,
            maxOf(1.0, route.durationMin)
        )
        drawMapOverlays(routePoints)
    }

    private fun updateDriverPosition(
        newPoint: GeoPoint,
        pushToDb: Boolean,
        remainingPoints: List<GeoPoint>? = null
    ) {
        driverPoint = newPoint
        val distKm = AddressUtils.haversineKm(driverPoint, destinationPoint)
        val etaMin = maxOf(1.0, (distKm / 28.0) * 60.0)
        etaTextView.text = String.format(
            Locale.getDefault(),
            "Distancia restante: %.2f km • Tiempo estimado: %.0f min",
            distKm,
            etaMin
        )
        drawMapOverlays(remainingPoints ?: routePoints)

        if (pushToDb) {
            val driverId = SessionManager.currentEmployee.value?.id_usuario ?: return
            lifecycleScope.launch {
                OrderManager.updateDriverLocation(orderId, driverId, driverPoint.lat, driverPoint.lng)
            }
        }
    }

    private fun startClientPolling() {
        pollingJob?.cancel()
        pollingJob = lifecycleScope.launch {
            while (isActive) {
                delay(4000)
                val latestOrder = OrderManager.getOrderById(orderId) ?: continue
                currentOrder = latestOrder
                updateHeaderUi()

                val latestLat = latestOrder.repartidorLat
                val latestLng = latestOrder.repartidorLng
                val remoteLoc = if (latestLat != null && latestLng != null) {
                    GeoPoint(latestLat, latestLng)
                } else {
                    latestOrder.id_empleado?.let { OrderManager.getDriverLocation(it) }
                }

                if (remoteLoc != null &&
                    AddressUtils.haversineKm(remoteLoc, destinationPoint) <= 50.0 &&
                    (remoteLoc.lat != driverPoint.lat || remoteLoc.lng != driverPoint.lng)
                ) {
                    driverPoint = remoteLoc
                    recalculateRouteAndDraw()
                }
            }
        }
    }

    private fun drawMapOverlays(pointsToDraw: List<GeoPoint>) {
        val osmDriver = OsmGeoPoint(driverPoint.lat, driverPoint.lng)
        val osmDest = OsmGeoPoint(destinationPoint.lat, destinationPoint.lng)

        if (routePolyline == null) {
            routePolyline = Polyline(trackingOsmMapView).apply {
                outlinePaint.color = Color.parseColor("#1976D2")
                outlinePaint.strokeWidth = 11f
            }
            trackingOsmMapView.overlays.add(routePolyline)
        }
        val polyPoints = if (pointsToDraw.isNotEmpty()) {
            pointsToDraw.map { OsmGeoPoint(it.lat, it.lng) }
        } else {
            listOf(osmDriver, osmDest)
        }
        routePolyline?.setPoints(polyPoints)

        if (destinationMarker == null) {
            destinationMarker = Marker(trackingOsmMapView).apply {
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                title = "Destino de entrega"
            }
            trackingOsmMapView.overlays.add(destinationMarker)
        }
        destinationMarker?.position = osmDest

        if (driverMarker == null) {
            driverMarker = Marker(trackingOsmMapView).apply {
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                title = "Repartidor"
                val baseDrawable = ContextCompat.getDrawable(
                    this@DeliveryTrackingActivity,
                    org.osmdroid.library.R.drawable.marker_default
                )?.mutate()
                if (baseDrawable != null) {
                    DrawableCompat.setTint(baseDrawable, Color.parseColor("#1976D2"))
                    icon = baseDrawable
                }
            }
            trackingOsmMapView.overlays.add(driverMarker)
        }
        driverMarker?.position = osmDriver

        if (!hasFittedCamera) {
            val allBoxPoints = (polyPoints + listOf(osmDriver, osmDest))
            val box = BoundingBox.fromGeoPoints(allBoxPoints)
            trackingOsmMapView.post {
                try {
                    trackingOsmMapView.zoomToBoundingBox(box, true, 90)
                } catch (_: Exception) {
                    trackingOsmMapView.controller.setCenter(osmDest)
                }
            }
            hasFittedCamera = true
        }
        trackingOsmMapView.invalidate()
    }

    private fun requestGpsPermissionAndStart() {
        val fine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (fine || coarse) {
            startGpsUpdates()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        }
    }

    @SuppressLint("MissingPermission")
    private fun startGpsUpdates() {
        try {
            if (locationManager == null) {
                locationManager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
            }
            locationManager?.requestLocationUpdates(LocationManager.GPS_PROVIDER, 4000L, 10f, gpsListener)
            locationManager?.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 4000L, 10f, gpsListener)
        } catch (_: Exception) {
        }
    }

    private fun stopGpsUpdates() {
        try {
            locationManager?.removeUpdates(gpsListener)
        } catch (_: Exception) {
        }
    }

    override fun onResume() {
        super.onResume()
        trackingOsmMapView.onResume()
    }

    override fun onPause() {
        super.onPause()
        trackingOsmMapView.onPause()
    }

    override fun onDestroy() {
        super.onDestroy()
        pollingJob?.cancel()
        stopGpsUpdates()
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            onBackPressedDispatcher.onBackPressed()
            return true
        }
        return super.onOptionsItemSelected(item)
    }
}
