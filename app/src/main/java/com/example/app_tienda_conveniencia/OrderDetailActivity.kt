package com.example.app_tienda_conveniencia

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.appbar.MaterialToolbar
import kotlinx.coroutines.launch

class OrderDetailActivity : AppCompatActivity() {

    private var currentOrder: Venta? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_order_detail)

        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { onBackPressedDispatcher.onBackPressed() }

        val orderId = intent.getIntExtra("ORDER_ID", -1)
        if (orderId != -1) {
            OrderManager.orderList.observe(this) { orders ->
                orders.find { it.id_venta == orderId }?.let { order ->
                    currentOrder = order
                    updateUi(order)
                }
            }
            // Observar también las devoluciones para la lógica del botón
            ReturnManager.returnList.observe(this) { 
                // Si la lista de devoluciones cambia, re-evaluar la visibilidad del botón
                currentOrder?.let { handleButtonVisibility(it) } 
            }
        } else {
            Toast.makeText(this, "Error al cargar el pedido", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    override fun onResume() {
        super.onResume()
        val currentClient = SessionManager.currentClient.value
        lifecycleScope.launch {
            if (currentClient != null) {
                // CORRECCIÓN: Refrescar tanto pedidos como devoluciones
                OrderManager.refreshOrdersForCustomer(currentClient.id_usuario ?: 0)
                ReturnManager.refreshReturnsForCustomer(currentClient.id_usuario ?: 0)
            } else {
                OrderManager.refreshOrders() // Para empleados
            }
            InventoryManager.refreshProducts()
        }
    }

    private fun updateUi(order: Venta) {
        val orderStatusTextView = findViewById<TextView>(R.id.orderStatusTextView)
        val customerNameTextView = findViewById<TextView>(R.id.customerNameTextView)
        val customerAddressTextView = findViewById<TextView>(R.id.customerAddressTextView)
        val orderProductsRecyclerView = findViewById<RecyclerView>(R.id.orderProductsRecyclerView)
        val productList = InventoryManager.productList.value ?: emptyList()
        
        val displayDetails = order.detalles.map {
            val productName = productList.find { p -> p.id_producto == it.id_producto }?.nombre ?: "Producto no encontrado"
            OrderDetailDisplay(productName, it.cantidad, it.precio_unitario)
        }

        supportActionBar?.title = "Pedido #${order.id_venta}"
        val paymentMethod = order.metodoPago
            ?: AddressUtils.extractPaymentMethod(order.clienteDireccion)
            ?: "Efectivo"
        orderStatusTextView.text = "${order.estado} • Pago: $paymentMethod"
        StatusStyleHelper.applyStatusPill(orderStatusTextView, order.estado)
        updateOrderTimeline(order.estado)
        customerNameTextView.text = "Nombre: ${order.clienteNombre ?: "No disponible"}"
        customerAddressTextView.text = "Dirección: ${AddressUtils.stripCoords(order.clienteDireccion).ifBlank { "No especificada" }}"
        orderProductsRecyclerView.layoutManager = LinearLayoutManager(this)
        orderProductsRecyclerView.adapter = OrderDetailAdapter(displayDetails)

        handleButtonVisibility(order)
    }

    private fun updateOrderTimeline(estado: String) {
        val progressBar = findViewById<ProgressBar>(R.id.orderTimelineProgressBar)
        val step1 = findViewById<TextView>(R.id.step1TextView)
        val step2 = findViewById<TextView>(R.id.step2TextView)
        val step3 = findViewById<TextView>(R.id.step3TextView)
        val step4 = findViewById<TextView>(R.id.step4TextView)
        val steps = listOf(step1, step2, step3, step4)

        val emerald = ContextCompat.getColor(this, R.color.emerald_primary)
        val orange = ContextCompat.getColor(this, R.color.orange_accent)
        val muted = ContextCompat.getColor(this, R.color.text_secondary)
        val red = Color.parseColor("#DC2626")

        if (estado.equals("Cancelado", ignoreCase = true)) {
            progressBar.progress = 100
            progressBar.progressTintList = ColorStateList.valueOf(red)
            steps.forEach {
                it.setTextColor(red)
                it.setTypeface(null, Typeface.NORMAL)
            }
            step1.text = "Cancelado"
            return
        }

        step1.text = "1. Recibido"
        val activeStage = when {
            estado.equals("Entregado", ignoreCase = true) -> 4
            estado.equals("En Camino", ignoreCase = true) -> 3
            estado.equals("Enviado", ignoreCase = true) -> 2
            else -> 1
        }
        val progress = when (activeStage) {
            4 -> 100
            3 -> 80
            2 -> 55
            else -> 25
        }
        progressBar.progress = progress
        progressBar.progressTintList = ColorStateList.valueOf(if (activeStage == 1) orange else emerald)

        steps.forEachIndexed { index, textView ->
            if (index < activeStage) {
                textView.setTextColor(if (activeStage == 1 && index == 0) orange else emerald)
                textView.setTypeface(null, Typeface.BOLD)
            } else {
                textView.setTextColor(muted)
                textView.setTypeface(null, Typeface.NORMAL)
            }
        }
    }

    private fun handleButtonVisibility(order: Venta) {
        val userRole = SessionManager.userRole
        val currentClient = SessionManager.currentClient.value
        val completeOrderButton = findViewById<Button>(R.id.completeOrderButton)
        val cancelOrderButton = findViewById<Button>(R.id.cancelOrderButton)
        val requestReturnButton = findViewById<Button>(R.id.requestReturnButton)
        val downloadInvoiceButton = findViewById<Button>(R.id.downloadInvoiceButton)
        val trackDeliveryButton = findViewById<Button>(R.id.trackDeliveryButton)

        if (userRole == "CLIENT") {
            completeOrderButton.visibility = View.GONE
            if (order.estado == "Pendiente") {
                cancelOrderButton.visibility = View.VISIBLE
                cancelOrderButton.setOnClickListener { showClientCancelConfirmationDialog(order) }
            } else {
                cancelOrderButton.visibility = View.GONE
            }

            // Mostrar botón de rastreo en mapa si el pedido está activo (Pendiente, Enviado o En Camino)
            if (order.estado == "Pendiente" || order.estado == "Enviado" || order.estado == "En Camino") {
                trackDeliveryButton.visibility = View.VISIBLE
                trackDeliveryButton.setOnClickListener {
                    val intent = Intent(this, DeliveryTrackingActivity::class.java).apply {
                        putExtra(DeliveryTrackingActivity.EXTRA_ORDER_ID, order.id_venta ?: -1)
                        putExtra(DeliveryTrackingActivity.EXTRA_MODE, DeliveryTrackingActivity.MODE_CLIENT)
                    }
                    startActivity(intent)
                }
            } else {
                trackDeliveryButton.visibility = View.GONE
            }

            // Mostrar botón de descargar factura si la orden no está cancelada
            if (order.estado != "Cancelado") {
                downloadInvoiceButton.visibility = View.VISIBLE
                downloadInvoiceButton.setOnClickListener {
                    val rfc = SessionManager.currentClient.value?.rfc
                    if (rfc.isNullOrEmpty()) {
                        AlertDialog.Builder(this)
                            .setTitle("RFC requerido para facturar")
                            .setMessage("Para generar tu factura en PDF necesitas registrar tu RFC en tu perfil.")
                            .setPositiveButton("Registrar RFC ahora") { _, _ ->
                                startActivity(Intent(this, EditProfileActivity::class.java))
                            }
                            .setNegativeButton("Cerrar", null)
                            .show()
                    } else {
                        generarYDescargarFactura(order, rfc)
                    }
                }
            } else {
                downloadInvoiceButton.visibility = View.GONE
            }

            // CORRECCIÓN: Lógica de visibilidad del botón de devolución
            val returns = ReturnManager.returnList.value ?: emptyList()
            val hasReturn = returns.any { it.id_venta == order.id_venta }
            
            if (order.estado == "Entregado" && !hasReturn) {
                requestReturnButton.visibility = View.VISIBLE
                requestReturnButton.setOnClickListener {
                    val intent = Intent(this, RequestReturnActivity::class.java).apply {
                        putExtra("ORDER_ID", order.id_venta!!)
                    }
                    startActivity(intent)
                }
            } else {
                requestReturnButton.visibility = View.GONE
            }

        } else { // Es un empleado
            requestReturnButton.visibility = View.GONE
            downloadInvoiceButton.visibility = View.GONE
            if (order.estado == "En Camino" || order.estado == "Enviado") {
                trackDeliveryButton.visibility = View.VISIBLE
                trackDeliveryButton.setOnClickListener {
                    val intent = Intent(this, DeliveryTrackingActivity::class.java).apply {
                        putExtra(DeliveryTrackingActivity.EXTRA_ORDER_ID, order.id_venta ?: -1)
                        putExtra(DeliveryTrackingActivity.EXTRA_MODE, DeliveryTrackingActivity.MODE_CLIENT)
                    }
                    startActivity(intent)
                }
            } else {
                trackDeliveryButton.visibility = View.GONE
            }
            if (order.estado == "Pendiente") {
                completeOrderButton.visibility = View.VISIBLE
                cancelOrderButton.visibility = View.VISIBLE
                completeOrderButton.setOnClickListener { updateOrderStatusWithEmployee(order, "Enviado") }
                cancelOrderButton.setOnClickListener { showCancelConfirmationDialog(order) }
            } else {
                completeOrderButton.visibility = View.GONE
                cancelOrderButton.visibility = View.GONE
            }
        }
    }

    private fun generarYDescargarFactura(order: Venta, rfcCliente: String) {
        lifecycleScope.launch {
            val productList = InventoryManager.productList.value ?: emptyList()
            val pdfUri = FacturaGenerator.generarFacturaPdf(this@OrderDetailActivity, order, productList, rfcCliente)

            if (pdfUri != null) {
                val orderId = order.id_venta ?: 0
                if (!OrderManager.existsFacturaForOrder(orderId)) {
                    val facturaRecord = Factura(
                        id_venta = orderId,
                        rfc_cliente = rfcCliente,
                        total = order.total
                    )
                    OrderManager.registrarFacturaDB(facturaRecord)
                }

                Toast.makeText(this@OrderDetailActivity, "Factura guardada en Descargas", Toast.LENGTH_LONG).show()
                try {
                    val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(pdfUri, "application/pdf")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    startActivity(viewIntent)
                } catch (_: Exception) {
                    try {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "application/pdf"
                            putExtra(Intent.EXTRA_STREAM, pdfUri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        startActivity(Intent.createChooser(shareIntent, "Abrir o compartir factura"))
                    } catch (_: Exception) {
                        Toast.makeText(this@OrderDetailActivity, "Factura disponible en tu carpeta Descargas", Toast.LENGTH_SHORT).show()
                    }
                }
            } else {
                Toast.makeText(this@OrderDetailActivity, "Error al generar la factura", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun updateOrderStatusWithEmployee(order: Venta, newStatus: String) {
        val currentEmployee = SessionManager.currentEmployee.value
        if (currentEmployee == null) {
            Toast.makeText(this, "Error: No se pudo identificar al empleado.", Toast.LENGTH_LONG).show()
            return
        }
        lifecycleScope.launch {
            val success = OrderManager.updateOrderStatus(order.id_venta!!, newStatus, currentEmployee.id_usuario ?: 0)
            if (success) {
                Toast.makeText(this@OrderDetailActivity, "Pedido #${order.id_venta} marcado como $newStatus", Toast.LENGTH_SHORT).show()
                finish()
            } else {
                Toast.makeText(this@OrderDetailActivity, "Error al actualizar el estado del pedido", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showCancelConfirmationDialog(order: Venta) {
        AlertDialog.Builder(this)
            .setTitle("Cancelar Pedido")
            .setMessage("¿Estás seguro de que deseas cancelar este pedido? El stock será devuelto.")
            .setPositiveButton("Sí, Cancelar") { _, _ ->
                lifecycleScope.launch {
                    order.detalles.forEach { detalle ->
                        InventoryManager.increaseStock(detalle.id_producto, detalle.cantidad)
                    }
                    updateOrderStatusWithEmployee(order, "Cancelado")
                }
            }
            .setNegativeButton("No", null)
            .show()
    }

    private fun showClientCancelConfirmationDialog(order: Venta) {
        AlertDialog.Builder(this)
            .setTitle("Cancelar Pedido")
            .setMessage("¿Estás seguro de que deseas cancelar tu pedido #${order.id_venta}? El stock será devuelto a la tienda.")
            .setPositiveButton("Sí, Cancelar") { _, _ ->
                lifecycleScope.launch {
                    order.detalles.forEach { detalle ->
                        InventoryManager.increaseStock(detalle.id_producto, detalle.cantidad)
                    }
                    val success = OrderManager.cancelOrderByClient(order.id_venta!!)
                    if (success) {
                        SessionManager.currentClient.value?.id_usuario?.let {
                            OrderManager.refreshOrdersForCustomer(it)
                        }
                        Toast.makeText(this@OrderDetailActivity, "Pedido #${order.id_venta} cancelado", Toast.LENGTH_SHORT).show()
                        finish()
                    } else {
                        Toast.makeText(this@OrderDetailActivity, "Error al cancelar el pedido", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton("No", null)
            .show()
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            onBackPressedDispatcher.onBackPressed()
            return true
        }
        return super.onOptionsItemSelected(item)
    }
}