package com.example.app_tienda_conveniencia

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import java.time.Instant

class PaymentSuccessActivity : AppCompatActivity() {

    private var createdOrderId: Int? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_payment_success)

        val paymentMethod = intent.getStringExtra("PAYMENT_METHOD") ?: "Efectivo"
        val trackOrderNowButton = findViewById<Button>(R.id.trackOrderNowButton)

        generateOrder(paymentMethod, trackOrderNowButton)

        trackOrderNowButton.setOnClickListener {
            val orderId = createdOrderId ?: return@setOnClickListener
            val intent = Intent(this, DeliveryTrackingActivity::class.java).apply {
                putExtra(DeliveryTrackingActivity.EXTRA_ORDER_ID, orderId)
                putExtra(DeliveryTrackingActivity.EXTRA_MODE, DeliveryTrackingActivity.MODE_CLIENT)
            }
            startActivity(intent)
        }

        findViewById<Button>(R.id.backToHomeButton).setOnClickListener {
            val intent = Intent(this, HomeActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
        }
    }

    private fun generateOrder(paymentMethod: String, trackButton: Button) {
        val receiptFolioTextView = findViewById<TextView>(R.id.receiptFolioTextView)
        val receiptTotalTextView = findViewById<TextView>(R.id.receiptTotalTextView)
        val receiptPaymentTextView = findViewById<TextView>(R.id.receiptPaymentTextView)
        val receiptAddressTextView = findViewById<TextView>(R.id.receiptAddressTextView)

        val currentClient = SessionManager.currentClient.value
        val cartItems = CartManager.cartItems.value ?: emptyList()

        if (currentClient != null && cartItems.isNotEmpty()) {
            val subtotalGeneral = cartItems.sumOf { it.product.precio * it.quantity }
            val iva = subtotalGeneral * 0.16
            val shipping = if (subtotalGeneral >= 300.0) 0.00 else 30.00
            val total = subtotalGeneral + iva + shipping

            receiptTotalTextView.text = String.format("Total pagado: $%.2f", total)
            receiptPaymentTextView.text = "Método de pago: $paymentMethod"
            receiptAddressTextView.text = "Entrega en: ${AddressUtils.stripCoords(currentClient.direccion).ifBlank { "Tampico, Tamaulipas" }}"

            lifecycleScope.launch {
                val detalles = cartItems.map {
                    val subtotalProducto = it.product.precio * it.quantity
                    DetalleVenta(
                        id_producto = it.product.id_producto ?: 0,
                        cantidad = it.quantity,
                        precio_unitario = it.product.precio,
                        subtotal = subtotalProducto
                    )
                }

                val coords = AddressUtils.extractCoords(currentClient.direccion)
                val formattedAddress = AddressUtils.formatAddressFull(
                    address = currentClient.direccion.orEmpty(),
                    lat = coords?.lat,
                    lng = coords?.lng,
                    metodoPago = paymentMethod
                )

                val newVenta = Venta(
                    id_cliente = currentClient.id_usuario ?: 0,
                    id_empleado = null,
                    fecha = Instant.now().toString(),
                    subtotal = subtotalGeneral,
                    iva = iva,
                    total = total,
                    detalles = detalles,
                    estado = "Pendiente",
                    clienteNombre = "${currentClient.nombre} ${currentClient.apellidos}",
                    clienteDireccion = formattedAddress,
                    metodoPago = paymentMethod,
                    costoEnvio = shipping,
                    destinoLat = coords?.lat,
                    destinoLng = coords?.lng
                )

                val newOrderId = OrderManager.addOrderReturningId(newVenta)

                if (newOrderId != null) {
                    createdOrderId = newOrderId
                    receiptFolioTextView.text = "Folio del Pedido: #$newOrderId"
                    trackButton.isEnabled = true

                    detalles.forEach { detalle ->
                        InventoryManager.decreaseStock(detalle.id_producto, detalle.cantidad)
                    }
                    CartManager.clearCart()
                    Toast.makeText(this@PaymentSuccessActivity, "¡Pedido #$newOrderId creado exitosamente!", Toast.LENGTH_SHORT).show()
                } else {
                    receiptFolioTextView.text = "Folio: Error al registrar"
                    Toast.makeText(this@PaymentSuccessActivity, "Error al generar el pedido", Toast.LENGTH_LONG).show()
                }
            }
        } else {
            receiptFolioTextView.text = "Folio: No disponible"
            Toast.makeText(this, "Error: Carrito vacío o usuario no identificado.", Toast.LENGTH_SHORT).show()
        }
    }
}
