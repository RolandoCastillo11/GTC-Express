package com.example.app_tienda_conveniencia

import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.launch

class ReturnDetailActivity : AppCompatActivity() {

    private var devolucion: Devolucion? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_return_detail)

        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { onBackPressedDispatcher.onBackPressed() }

        val returnId = intent.getIntExtra("RETURN_ID", -1)
        if (returnId == -1) {
            Toast.makeText(this, "Error al cargar la devolución", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        observeReturn(returnId)
    }

    override fun onResume() {
        super.onResume()
        lifecycleScope.launch {
            // Dependiendo del rol, refrescar las devoluciones necesarias
            val currentClient = SessionManager.currentClient.value
            if (currentClient != null) {
                ReturnManager.refreshReturnsForCustomer(currentClient.id_usuario ?: 0)
            } else {
                ReturnManager.refreshAllReturns()
            }
            InventoryManager.refreshProducts()
            EmpleadoManager.refreshEmployees()
        }
    }

    private fun observeReturn(returnId: Int) {
        ReturnManager.returnList.observe(this) { returns ->
            returns.find { it.id_devolucion == returnId }?.let { updateUi(it) }
        }
    }

    private fun updateUi(devolucion: Devolucion) {
        val returnStatusTextView = findViewById<TextView>(R.id.returnStatusTextView)
        val reasonTextView = findViewById<TextView>(R.id.reasonTextView)
        val returnProductsRecyclerView = findViewById<RecyclerView>(R.id.returnProductsRecyclerView)
        val productList = InventoryManager.productList.value ?: emptyList()
        
        val displayDetails = devolucion.detalles.map {
            val productName = productList.find { p -> p.id_producto == it.id_producto }?.nombre ?: "Producto no encontrado"
            OrderDetailDisplay(productName, it.cantidad, it.precio_unitario)
        }

        supportActionBar?.title = "Devolución #${devolucion.id_devolucion}"
        returnStatusTextView.text = devolucion.estado
        reasonTextView.text = devolucion.motivo
        returnProductsRecyclerView.layoutManager = LinearLayoutManager(this)
        returnProductsRecyclerView.adapter = OrderDetailAdapter(displayDetails)

        handleButtonVisibility(devolucion)
    }

    private fun handleButtonVisibility(devolucion: Devolucion) {
        val rejectButton = findViewById<Button>(R.id.rejectButton)
        val approveButton = findViewById<Button>(R.id.approveButton)
        val userRole = SessionManager.userRole

        // CORRECCIÓN DE SEGURIDAD: Solo los empleados pueden ver los botones
        if (devolucion.estado == "SOLICITADA" && userRole != "CLIENT") {
            rejectButton.visibility = View.VISIBLE
            approveButton.visibility = View.VISIBLE
            rejectButton.setOnClickListener { showConfirmationDialog("Rechazar", devolucion) }
            approveButton.setOnClickListener { showConfirmationDialog("Aprobar", devolucion) }
        } else {
            rejectButton.visibility = View.GONE
            approveButton.visibility = View.GONE
        }
    }

    private fun showConfirmationDialog(action: String, devolucion: Devolucion) {
        val currentEmployee = SessionManager.currentEmployee.value
        
        if (currentEmployee == null) {
            Toast.makeText(this, "Error: No se pudo identificar al empleado.", Toast.LENGTH_LONG).show()
            return
        }

        AlertDialog.Builder(this)
            .setTitle("$action Devolución")
            .setMessage("¿Estás seguro de que deseas $action esta solicitud?")
            .setPositiveButton("Sí") { _, _ ->
                lifecycleScope.launch {
                    var success = false
                    val employeeId = currentEmployee.id_empleado

                    if (action == "Aprobar") {
                        devolucion.detalles.forEach { detalle ->
                            InventoryManager.increaseStock(detalle.id_producto, detalle.cantidad)
                        }
                        success = ReturnManager.updateReturnStatus(devolucion.id_devolucion!!, "APROBADA", currentEmployee.id_usuario ?: 0)
                        if(success) Toast.makeText(this@ReturnDetailActivity, "Devolución APROBADA con éxito", Toast.LENGTH_SHORT).show()
                    } else {
                        success = ReturnManager.updateReturnStatus(devolucion.id_devolucion!!, "RECHAZADA", currentEmployee.id_usuario ?: 0)
                        if(success) Toast.makeText(this@ReturnDetailActivity, "Devolución RECHAZADA con éxito", Toast.LENGTH_SHORT).show()
                    }
                    
                    if (success) {
                        finish()
                    } else {
                        Toast.makeText(this@ReturnDetailActivity, "Error al actualizar el estado.", Toast.LENGTH_LONG).show()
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