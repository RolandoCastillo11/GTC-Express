package com.example.app_tienda_conveniencia

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import kotlinx.coroutines.launch

class CheckoutActivity : AppCompatActivity() {

    private lateinit var addressTextView: TextView

    private val mapPickerLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val selectedAddress = result.data?.getStringExtra(MapAddressPickerActivity.EXTRA_ADDRESS)
            val currentClient = SessionManager.currentClient.value
            if (!selectedAddress.isNullOrBlank() && currentClient != null) {
                addressTextView.text = AddressUtils.stripCoords(selectedAddress)
                val updatedClient = currentClient.copy(direccion = selectedAddress)
                SessionManager.login(updatedClient)
                lifecycleScope.launch {
                    UserManager.updateUser(
                        User(
                            id_usuario = updatedClient.id_usuario,
                            nombre = updatedClient.nombre,
                            apellidos = updatedClient.apellidos,
                            nombre_usuario = updatedClient.nombre_usuario,
                            correo = updatedClient.correo,
                            telefono = updatedClient.telefono,
                            direccion = selectedAddress,
                            curp = updatedClient.curp,
                            rfc = updatedClient.rfc,
                            activo = updatedClient.activo,
                            fecha_registro = updatedClient.fecha_registro
                        )
                    )
                }
                Toast.makeText(this, "Dirección de envío actualizada", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_checkout)

        val backButton = findViewById<ImageView>(R.id.backButton)
        val subtotalTextView = findViewById<TextView>(R.id.subtotalTextView)
        val shippingTextView = findViewById<TextView>(R.id.shippingTextView)
        val taxTextView = findViewById<TextView>(R.id.taxTextView)
        val totalTextView = findViewById<TextView>(R.id.totalTextView)
        val confirmPurchaseButton = findViewById<Button>(R.id.payButton)
        addressTextView = findViewById(R.id.addressTextView)
        val changeAddressMapButton = findViewById<Button>(R.id.changeAddressMapButton)
        val paymentMethodRadioGroup = findViewById<RadioGroup>(R.id.paymentMethodRadioGroup)
        val rbCard = findViewById<RadioButton>(R.id.rbCard)
        val rbTransfer = findViewById<RadioButton>(R.id.rbTransfer)
        val cardDigitsInputLayout = findViewById<TextInputLayout>(R.id.cardDigitsInputLayout)
        val cardDigitsEditText = findViewById<TextInputEditText>(R.id.cardDigitsEditText)

        val cartItems = CartManager.cartItems.value ?: emptyList()
        val subtotal = cartItems.sumOf { it.product.precio * it.quantity }
        val iva = subtotal * 0.16
        val shipping = if (subtotal >= 300.0) 0.00 else 30.00
        val total = subtotal + iva + shipping

        subtotalTextView.text = "$${String.format("%.2f", subtotal)}"
        taxTextView.text = "$${String.format("%.2f", iva)}"
        shippingTextView.text = "$${String.format("%.2f", shipping)}"
        totalTextView.text = "$${String.format("%.2f", total)}"

        val currentClient = SessionManager.currentClient.value
        if (currentClient != null) {
            addressTextView.text = AddressUtils.stripCoords(currentClient.direccion).ifBlank { "Sin dirección registrada" }
        } else {
            addressTextView.text = "Dirección no disponible"
            confirmPurchaseButton.isEnabled = false
            changeAddressMapButton.isEnabled = false
        }

        paymentMethodRadioGroup.setOnCheckedChangeListener { _, checkedId ->
            if (checkedId == R.id.rbCard) {
                cardDigitsInputLayout.visibility = View.VISIBLE
            } else {
                cardDigitsInputLayout.visibility = View.GONE
                cardDigitsInputLayout.error = null
            }
        }

        changeAddressMapButton.setOnClickListener {
            val intent = Intent(this, MapAddressPickerActivity::class.java).apply {
                putExtra(MapAddressPickerActivity.EXTRA_INITIAL_ADDRESS, SessionManager.currentClient.value?.direccion)
            }
            mapPickerLauncher.launch(intent)
        }

        confirmPurchaseButton.setOnClickListener {
            val client = SessionManager.currentClient.value
            if (client == null) {
                Toast.makeText(this, "Error: Debes iniciar sesión como cliente para comprar", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }

            if (AddressUtils.stripCoords(client.direccion).isBlank()) {
                Toast.makeText(this, "Selecciona tu dirección de entrega en el mapa antes de continuar", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }

            val selectedPaymentMethod = when {
                rbCard.isChecked -> {
                    val digits = cardDigitsEditText.text.toString().trim()
                    if (digits.length < 4 || !digits.all { it.isDigit() }) {
                        cardDigitsInputLayout.error = "Ingresa al menos los últimos 4 dígitos"
                        Toast.makeText(this, "Completa los dígitos de tu tarjeta", Toast.LENGTH_SHORT).show()
                        return@setOnClickListener
                    }
                    cardDigitsInputLayout.error = null
                    "Tarjeta ****${digits.takeLast(4)}"
                }
                rbTransfer.isChecked -> "Transferencia SPEI"
                else -> "Efectivo"
            }

            val intent = Intent(this, PaymentSuccessActivity::class.java).apply {
                putExtra("PAYMENT_METHOD", selectedPaymentMethod)
            }
            startActivity(intent)
            finish()
        }

        backButton.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }
    }
}
