package com.example.app_tienda_conveniencia

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.InputFilter
import android.text.InputType
import android.text.TextWatcher
import android.view.MenuItem
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.lifecycle.lifecycleScope
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import kotlinx.coroutines.launch
import java.util.regex.Pattern

class EditProfileActivity : AppCompatActivity() {

    private var originalRfc: String = ""
    private var verifiedRfc: String = ""
    private var isRfcVerified: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_profile)

        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.title = "Editar Perfil"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { onBackPressedDispatcher.onBackPressed() }

        val nameInputLayout = findViewById<TextInputLayout>(R.id.nameInputLayout)
        val nameEditText = findViewById<TextInputEditText>(R.id.nameEditText)
        val lastNameInputLayout = findViewById<TextInputLayout>(R.id.lastNameInputLayout)
        val lastNameEditText = findViewById<TextInputEditText>(R.id.lastNameEditText)
        val phoneInputLayout = findViewById<TextInputLayout>(R.id.phoneInputLayout)
        val phoneEditText = findViewById<TextInputEditText>(R.id.phoneEditText)
        val addressInputLayout = findViewById<TextInputLayout>(R.id.addressInputLayout)
        val addressEditText = findViewById<TextInputEditText>(R.id.addressEditText)
        val pickAddressMapButton = findViewById<Button>(R.id.pickAddressMapButton)
        val rfcInputLayout = findViewById<TextInputLayout>(R.id.rfcInputLayout)
        val rfcEditText = findViewById<TextInputEditText>(R.id.rfcEditText)
        val rfcStatusTextView = findViewById<TextView>(R.id.rfcStatusTextView)
        val verifyRfcButton = findViewById<Button>(R.id.verifyRfcButton)
        val saveChangesButton = findViewById<Button>(R.id.saveChangesButton)
        val changePasswordButton = findViewById<Button>(R.id.changePasswordButton)

        // --- FILTROS DE ENTRADA ---
        val nameFilter = InputFilter { source, _, _, _, _, _ ->
            source.filter { it.isLetter() || it.isWhitespace() }
        }
        nameEditText.filters = nameEditText.filters + nameFilter
        lastNameEditText.filters = lastNameEditText.filters + nameFilter

        val phoneFilter = InputFilter { source, _, _, _, _, _ ->
            source.filter { it.isDigit() }
        }
        phoneEditText.filters = phoneEditText.filters + phoneFilter

        val rfcFilter = InputFilter { source, _, _, _, _, _ ->
            source.filter { it.isLetterOrDigit() || it == '&' || it == 'ñ' || it == 'Ñ' }.toString().uppercase()
        }
        rfcEditText.filters = rfcEditText.filters + rfcFilter

        val mapPickerLauncher = registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->
            if (result.resultCode == RESULT_OK) {
                val selected = result.data?.getStringExtra(MapAddressPickerActivity.EXTRA_ADDRESS)
                if (!selected.isNullOrBlank()) {
                    addressEditText.setText(selected)
                    addressInputLayout.error = null
                }
            }
        }

        pickAddressMapButton.setOnClickListener {
            val intent = Intent(this, MapAddressPickerActivity::class.java).apply {
                putExtra(MapAddressPickerActivity.EXTRA_INITIAL_ADDRESS, addressEditText.text?.toString())
            }
            mapPickerLauncher.launch(intent)
        }

        val currentClient = SessionManager.currentClient.value
        val currentEmployee = SessionManager.currentEmployee.value
        val currentUserId: Int?
        val currentCurp: String?
        val userContactHint: String

        if (currentClient != null) {
            currentUserId = currentClient.id_usuario
            currentCurp = currentClient.curp
            userContactHint = currentClient.correo
            nameEditText.setText(currentClient.nombre)
            lastNameEditText.setText(currentClient.apellidos)
            phoneEditText.setText(currentClient.telefono)
            addressEditText.setText(currentClient.direccion)
            originalRfc = currentClient.rfc.orEmpty().trim().uppercase()
            rfcEditText.setText(originalRfc)
        } else if (currentEmployee != null) {
            currentUserId = currentEmployee.id_usuario
            currentCurp = currentEmployee.curp
            userContactHint = currentEmployee.correo
            nameEditText.setText(currentEmployee.nombre)
            lastNameEditText.setText(currentEmployee.apellidos)
            phoneEditText.setText(currentEmployee.telefono)
            addressEditText.setText(currentEmployee.direccion)
            originalRfc = currentEmployee.rfc.orEmpty().trim().uppercase()
            rfcEditText.setText(originalRfc)
        } else {
            Toast.makeText(this, "Error: No se pudo cargar el usuario", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        if (originalRfc.isNotEmpty()) {
            isRfcVerified = true
            verifiedRfc = originalRfc
            rfcStatusTextView.text = "Estado RFC: Verificado ($originalRfc)"
        } else {
            rfcStatusTextView.text = "Estado RFC: Sin registrar"
        }

        rfcEditText.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val currentText = s?.toString()?.trim()?.uppercase().orEmpty()
                rfcInputLayout.error = null
                if (currentText.isEmpty()) {
                    isRfcVerified = false
                    rfcStatusTextView.text = "Estado RFC: Sin registrar"
                } else if (currentText == verifiedRfc && verifiedRfc.isNotEmpty()) {
                    isRfcVerified = true
                    rfcStatusTextView.text = "Estado RFC: Verificado"
                } else {
                    isRfcVerified = false
                    rfcStatusTextView.text = "Estado RFC: Pendiente de verificación"
                }
            }
        })

        verifyRfcButton.setOnClickListener {
            val rfcCandidate = rfcEditText.text.toString().trim().uppercase()
            rfcInputLayout.error = null

            val validation = RfcValidator.validate(rfcCandidate, currentCurp)
            if (!validation.isValid) {
                rfcInputLayout.error = validation.message
                Toast.makeText(this, validation.message, Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }

            verifyRfcButton.isEnabled = false
            lifecycleScope.launch {
                val taken = UserManager.isRfcTaken(rfcCandidate, currentUserId)
                verifyRfcButton.isEnabled = true
                if (taken) {
                    rfcInputLayout.error = "Este RFC ya está registrado en otra cuenta"
                    Toast.makeText(this@EditProfileActivity, "Este RFC ya está asociado a otro usuario.", Toast.LENGTH_LONG).show()
                    return@launch
                }

                showRfcOtpVerificationDialog(
                    rfc = rfcCandidate,
                    validationDetail = validation.message,
                    contactHint = userContactHint,
                    onVerified = {
                        isRfcVerified = true
                        verifiedRfc = rfcCandidate
                        rfcStatusTextView.text = "Estado RFC: Verificado (${validation.tipoPersona})"
                        Toast.makeText(this@EditProfileActivity, "RFC verificado correctamente. Presiona Guardar Cambios.", Toast.LENGTH_LONG).show()
                    }
                )
            }
        }

        saveChangesButton.setOnClickListener {
            val newName = nameEditText.text.toString().trim()
            val newLastName = lastNameEditText.text.toString().trim()
            val newPhone = phoneEditText.text.toString().trim()
            val newAddress = addressEditText.text.toString().trim()
            val newRfc = rfcEditText.text.toString().trim().uppercase()

            nameInputLayout.error = null
            lastNameInputLayout.error = null
            phoneInputLayout.error = null
            addressInputLayout.error = null
            rfcInputLayout.error = null

            val isNameValid = validateName(newName, nameInputLayout, "Nombre")
            val isLastNameValid = validateName(newLastName, lastNameInputLayout, "Apellido")
            val isPhoneValid = validatePhone(newPhone, phoneInputLayout)
            val isAddressValid = validateAddress(newAddress, addressInputLayout)

            if (newRfc.isNotEmpty() && (!isRfcVerified || newRfc != verifiedRfc)) {
                rfcInputLayout.error = "Debes verificar el RFC antes de guardarlo"
                Toast.makeText(this, "Presiona 'Verificar RFC' para validar y confirmar tu RFC.", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }

            if (isNameValid && isLastNameValid && isPhoneValid && isAddressValid) {
                lifecycleScope.launch {
                    var success = false
                    val finalRfc = newRfc.ifEmpty { null }

                    if (currentClient != null) {
                        val userDTO = User(
                            id_usuario = currentClient.id_usuario,
                            nombre = newName,
                            apellidos = newLastName,
                            nombre_usuario = currentClient.nombre_usuario,
                            correo = currentClient.correo,
                            telefono = newPhone,
                            direccion = newAddress,
                            curp = currentClient.curp,
                            rfc = finalRfc,
                            activo = currentClient.activo,
                            fecha_registro = currentClient.fecha_registro
                        )
                        success = UserManager.updateUser(userDTO)
                        if (success) {
                            val updatedClient = currentClient.copy(
                                nombre = newName,
                                apellidos = newLastName,
                                telefono = newPhone,
                                direccion = newAddress,
                                rfc = finalRfc
                            )
                            SessionManager.login(updatedClient)
                        }
                    } else if (currentEmployee != null) {
                        val updatedEmployee = currentEmployee.copy(
                            nombre = newName,
                            apellidos = newLastName,
                            telefono = newPhone,
                            direccion = newAddress,
                            rfc = finalRfc
                        )
                        success = EmpleadoManager.updateUser(updatedEmployee)
                        if (success) SessionManager.login(updatedEmployee)
                    }

                    if (success) {
                        Toast.makeText(this@EditProfileActivity, "Perfil actualizado exitosamente", Toast.LENGTH_SHORT).show()
                        finish()
                    } else {
                        Toast.makeText(this@EditProfileActivity, "Error al actualizar el perfil", Toast.LENGTH_SHORT).show()
                    }
                }
            } else {
                Toast.makeText(this, "Por favor, corrige los errores.", Toast.LENGTH_SHORT).show()
            }
        }

        changePasswordButton.setOnClickListener {
            val intent = Intent(this, ChangePasswordActivity::class.java)
            startActivity(intent)
        }
    }

    private fun showRfcOtpVerificationDialog(
        rfc: String,
        validationDetail: String,
        contactHint: String,
        onVerified: () -> Unit
    ) {
        val code = RfcValidator.generateVerificationCode()
        val input = EditText(this).apply {
            hint = "Código de 6 dígitos"
            inputType = InputType.TYPE_CLASS_NUMBER
        }

        Toast.makeText(this, "Código de verificación RFC: $code", Toast.LENGTH_LONG).show()

        AlertDialog.Builder(this)
            .setTitle("Verificación de RFC")
            .setMessage(
                "$validationDetail\n\n" +
                    "Se envió un código de confirmación a $contactHint para autorizar el RFC $rfc.\n" +
                    "(Código de prueba: $code)"
            )
            .setView(input)
            .setPositiveButton("Confirmar") { _, _ ->
                val entered = input.text.toString().trim()
                if (entered == code) {
                    onVerified()
                } else {
                    Toast.makeText(this, "Código incorrecto. Intenta verificar de nuevo.", Toast.LENGTH_LONG).show()
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun validateName(text: String, layout: TextInputLayout, fieldName: String): Boolean {
        if (text.isEmpty()) {
            layout.error = "Campo requerido"
            return false
        }
        if (text.length < 3) {
            layout.error = "$fieldName debe tener al menos 3 letras"
            return false
        }
        val repeatPattern = Pattern.compile("(.)\\1\\1")
        if (repeatPattern.matcher(text).find()) {
            layout.error = "Parece que hay un error en el $fieldName (letras repetidas)"
            return false
        }
        return true
    }

    private fun validateAddress(address: String, layout: TextInputLayout): Boolean {
        if (address.isEmpty()) {
            layout.error = "Campo requerido"
            return false
        }
        val safePattern = Pattern.compile("([,.\\-#/])\\1\\1")
        if (safePattern.matcher(address).find()) {
            layout.error = "La dirección contiene demasiados símbolos repetidos"
            return false
        }
        return true
    }

    private fun validatePhone(phone: String, layout: TextInputLayout): Boolean {
        return if (phone.length == 10 && phone.all { it.isDigit() }) {
            layout.error = null
            true
        } else {
            layout.error = "El teléfono debe tener 10 dígitos numéricos"
            false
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
