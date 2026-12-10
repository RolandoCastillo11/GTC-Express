package com.example.app_tienda_conveniencia

import android.os.Bundle
import android.text.InputFilter
import android.view.MenuItem
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.launch
import java.time.Instant

class RequestReturnActivity : AppCompatActivity() {

    private lateinit var returnAdapter: ReturnProductAdapter
    private var order: Venta? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_request_return)

        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.title = "Solicitar Devolución"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { onBackPressedDispatcher.onBackPressed() }

        val orderId = intent.getIntExtra("ORDER_ID", -1)
        if (orderId == -1) {
            Toast.makeText(this, "Error: Pedido no encontrado", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        observeOrder(orderId)
        setupSubmitButton()
    }

    override fun onResume() {
        super.onResume()
        val currentClient = SessionManager.currentClient.value
        if (currentClient != null) {
            lifecycleScope.launch {
                OrderManager.refreshOrdersForCustomer(currentClient.id_usuario ?: 0)
                InventoryManager.refreshProducts()
            }
        }
    }

    private fun observeOrder(orderId: Int) {
        OrderManager.orderList.observe(this) { orders ->
            orders.find { it.id_venta == orderId }?.let { foundOrder ->
                this.order = foundOrder
                setupRecyclerView(foundOrder)
            }
        }
    }

    private fun setupRecyclerView(order: Venta) {
        val recyclerView = findViewById<RecyclerView>(R.id.returnProductsRecyclerView)
        val productList = InventoryManager.productList.value ?: emptyList()
        val displayList = order.detalles.map { detalle ->
            val productName = productList.find { p -> p.id_producto == detalle.id_producto }?.nombre ?: "Producto Desconocido"
            ReturnableProductDisplay(productName, detalle)
        }

        returnAdapter = ReturnProductAdapter(displayList)
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = returnAdapter
    }

    private fun setupSubmitButton() {
        val reasonEditText = findViewById<TextInputEditText>(R.id.reasonEditText)
        val submitButton = findViewById<Button>(R.id.submitReturnButton)

        // --- AÑADIR FILTRO DE CARACTERES (Seguridad y Validación) ---
        // Permite letras, números, espacios y signos de puntuación básicos.
        val characterFilter = InputFilter { source, start, end, dest, dstart, dend ->
            source.filter { it.isLetterOrDigit() || it.isWhitespace() || it in ".,-!?()@#$" }
        }
        // Mantiene el filtro de longitud máxima (definido en XML como maxLength) y añade el de caracteres
        reasonEditText.filters = reasonEditText.filters + characterFilter
        // ------------------------------------------------------------

        submitButton.setOnClickListener {
            if (!::returnAdapter.isInitialized || order == null) {
                Toast.makeText(this, "Error: Los datos del pedido no están listos", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val selectedProducts = returnAdapter.selectedProducts
            val reason = reasonEditText.text.toString().trim()

            if (selectedProducts.isNotEmpty() && reason.isNotBlank()) {
                submitButton.isEnabled = false

                lifecycleScope.launch {
                    val totalReembolsado = selectedProducts.sumOf { it.precio_unitario * it.cantidad }
                    val detallesDevolucion = selectedProducts.map { 
                        val subtotalProducto = it.precio_unitario * it.cantidad
                        DetalleDevolucion(
                            id_producto = it.id_producto, 
                            cantidad = it.cantidad, 
                            precio_unitario = it.precio_unitario, 
                            subtotal = subtotalProducto
                        )
                    }

                    val newDevolucion = Devolucion(
                        id_venta = order!!.id_venta!!,
                        id_empleado = null,
                        motivo = reason,
                        fecha = Instant.now().toString(),
                        estado = "SOLICITADA",
                        total_reembolsado = totalReembolsado,
                        detalles = detallesDevolucion
                    )

                    val success = ReturnManager.addReturn(newDevolucion)

                    if (success) {
                        Toast.makeText(this@RequestReturnActivity, "Solicitud de devolución enviada con éxito", Toast.LENGTH_LONG).show()
                        finish()
                    } else {
                        Toast.makeText(this@RequestReturnActivity, "Error al enviar la solicitud. Inténtalo de nuevo.", Toast.LENGTH_LONG).show()
                        submitButton.isEnabled = true
                    }
                }
            } else {
                Toast.makeText(this, "Selecciona al menos un producto y especifica un motivo", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            onBackPressedDispatcher.onBackPressed()
            return true
        }
        return super.onOptionsItemSelected(item)
    }
}