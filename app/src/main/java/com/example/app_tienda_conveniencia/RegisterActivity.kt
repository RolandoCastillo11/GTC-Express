package com.example.app_tienda_conveniencia

import android.content.Intent
import android.os.Bundle
import android.text.InputFilter
import android.util.Patterns
import android.widget.Button
import android.widget.ImageView
import android.widget.RadioButton
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import kotlinx.coroutines.launch
import java.time.Instant
import java.util.regex.Pattern

class RegisterActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        val backButton = findViewById<ImageView>(R.id.backButton)
        backButton.setOnClickListener { finish() }

        val rbDriver = findViewById<RadioButton>(R.id.rbDriver)

        val nameInputLayout = findViewById<TextInputLayout>(R.id.nameInputLayout)
        val nameEditText = findViewById<TextInputEditText>(R.id.nameEditText)
        val lastNameInputLayout = findViewById<TextInputLayout>(R.id.lastNameInputLayout)
        val lastNameEditText = findViewById<TextInputEditText>(R.id.lastNameEditText)
        val curpInputLayout = findViewById<TextInputLayout>(R.id.curpInputLayout)
        val curpEditText = findViewById<TextInputEditText>(R.id.curpEditText)
        val rfcInputLayout = findViewById<TextInputLayout>(R.id.rfcInputLayout)
        val rfcEditText = findViewById<TextInputEditText>(R.id.rfcEditText)
        val phoneInputLayout = findViewById<TextInputLayout>(R.id.phoneInputLayout)
        val phoneEditText = findViewById<TextInputEditText>(R.id.phoneEditText)
        val addressInputLayout = findViewById<TextInputLayout>(R.id.addressInputLayout)
        val addressEditText = findViewById<TextInputEditText>(R.id.addressEditText)
        val pickAddressMapButton = findViewById<Button>(R.id.pickAddressMapButton)

        val mapPickerLauncher = registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->
            if (result.resultCode == RESULT_OK) {
                val selected = result.data?.getStringExtra(MapAddressPickerActivity.EXTRA_ADDRESS)
                if (!selected.isNullOrBlank()) {
                    addressEditText.setText(selected.take(200))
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
        val emailInputLayout = findViewById<TextInputLayout>(R.id.emailInputLayout)
        val emailEditText = findViewById<TextInputEditText>(R.id.emailEditText)
        val usernameInputLayout = findViewById<TextInputLayout>(R.id.usernameInputLayout)
        val usernameEditText = findViewById<TextInputEditText>(R.id.usernameEditText)
        val passwordInputLayout = findViewById<TextInputLayout>(R.id.passwordInputLayout)
        val passwordEditText = findViewById<TextInputEditText>(R.id.passwordEditText)
        val confirmPasswordInputLayout = findViewById<TextInputLayout>(R.id.confirmPasswordInputLayout)
        val confirmPasswordEditText = findViewById<TextInputEditText>(R.id.confirmPasswordEditText)
        val registerButton = findViewById<Button>(R.id.registerButton)

        // --- InputFilters Programáticos ---
        val nameFilter = InputFilter { source, _, _, _, _, _ ->
            source.filter { it.isLetter() || it.isWhitespace() }
        }
        nameEditText.filters = nameEditText.filters + nameFilter
        lastNameEditText.filters = lastNameEditText.filters + nameFilter

        val alphanumericUpperCaseFilter = InputFilter { source, _, _, _, _, _ ->
            source.filter { it.isLetterOrDigit() }.toString().uppercase()
        }
        curpEditText.filters = curpEditText.filters + alphanumericUpperCaseFilter
        rfcEditText.filters = rfcEditText.filters + alphanumericUpperCaseFilter

        val usernameFilter = InputFilter { source, _, _, _, _, _ ->
            source.filter { it.isLetterOrDigit() || it == '_' || it == '.' }
        }
        usernameEditText.filters = usernameEditText.filters + usernameFilter

        val phoneFilter = InputFilter { source, _, _, _, _, _ ->
            source.filter { it.isDigit() }
        }
        phoneEditText.filters = phoneEditText.filters + phoneFilter

        // CORRECCIÓN: ELIMINADO FILTRO RESTRICTIVO DE DIRECCIÓN
        // Dejamos la dirección libre en caracteres, pero limitada en longitud por XML
        // y validada lógicamente por el método validateAddress()

        val emailFilter = InputFilter { source, _, _, _, _, _ ->
            source.filter { !it.isWhitespace() }
        }
        emailEditText.filters = emailEditText.filters + emailFilter
        // ---------------------------------

        registerButton.setOnClickListener {
            if (!NetworkUtils.isNetworkAvailable(this)) {
                Toast.makeText(this, "No tienes conexión a internet para registrarte", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }

            val name = nameEditText.text.toString().trim()
            val lastName = lastNameEditText.text.toString().trim()
            val curp = curpEditText.text.toString().trim()
            val rfc = rfcEditText.text.toString().trim()
            val phone = phoneEditText.text.toString().trim()
            val address = addressEditText.text.toString().trim()
            val email = emailEditText.text.toString().trim()
            val username = usernameEditText.text.toString().trim()
            val password = passwordEditText.text.toString()
            val confirmPassword = confirmPasswordEditText.text.toString()

            // Limpiar errores previos
            usernameInputLayout.error = null
            emailInputLayout.error = null
            curpInputLayout.error = null
            rfcInputLayout.error = null
            phoneInputLayout.error = null
            nameInputLayout.error = null
            lastNameInputLayout.error = null
            addressInputLayout.error = null

            val isNameValid = validateName(name, nameInputLayout, "Nombre")
            val isLastNameValid = validateName(lastName, lastNameInputLayout, "Apellido")
            val isCurpValid = validateCurp(curp, curpInputLayout)
            val isRfcValid = validateRfc(rfc, curp, rfcInputLayout)
            val isPhoneValid = validatePhone(phone, phoneInputLayout)
            val isAddressValid = validateAddress(address, addressInputLayout)
            val isEmailValid = validateEmail(email, emailInputLayout)
            val isUsernameValid = validateUsername(username, usernameInputLayout)
            val isPasswordValid = validatePassword(password, passwordInputLayout)
            val doPasswordsMatch = passwordsMatch(password, confirmPassword, confirmPasswordInputLayout)

            if (isNameValid && isLastNameValid && isCurpValid && isRfcValid && isPhoneValid && isAddressValid && isEmailValid && isUsernameValid && isPasswordValid && doPasswordsMatch) {
                
                registerButton.isEnabled = false
                
                lifecycleScope.launch {
                    val duplicates = ClienteManager.checkDuplicates(username, email, curp, rfc, phone)

                    if (duplicates.isNotEmpty()) {
                        var errorMessage = "Los siguientes campos ya están registrados:"
                        if (duplicates.contains("username")) {
                            usernameInputLayout.error = "Este nombre de usuario ya existe"
                            errorMessage += "\n- Nombre de usuario"
                        }
                        if (duplicates.contains("email")) {
                            emailInputLayout.error = "Este correo ya está en uso"
                            errorMessage += "\n- Correo electrónico"
                        }
                        if (duplicates.contains("curp")) {
                            curpInputLayout.error = "Este CURP ya está registrado"
                             errorMessage += "\n- CURP"
                        }
                        if (duplicates.contains("rfc")) {
                            rfcInputLayout.error = "Este RFC ya está registrado"
                             errorMessage += "\n- RFC"
                        }
                        if (duplicates.contains("phone")) {
                            phoneInputLayout.error = "Este número de teléfono ya está registrado"
                            errorMessage += "\n- Teléfono"
                        }

                        Toast.makeText(this@RegisterActivity, errorMessage, Toast.LENGTH_LONG).show()
                        registerButton.isEnabled = true
                    } else {
                        val selectedRole = if (rbDriver.isChecked) "DRIVER" else "CLIENT"
                        val newUser = User(
                            nombre = name, apellidos = lastName, nombre_usuario = username, 
                            correo = email, telefono = phone, direccion = address, curp = curp, 
                            rfc = rfc.ifEmpty { null }, activo = true, rol = selectedRole, fecha_registro = Instant.now().toString()
                        )

                        val success = ClienteManager.register(newUser, password)

                        if (success) {
                            Toast.makeText(this@RegisterActivity, "¡Registro exitoso! Por favor, inicia sesión.", Toast.LENGTH_LONG).show()
                            finish()
                        } else {
                            Toast.makeText(this@RegisterActivity, "Error en el registro. Inténtalo de nuevo.", Toast.LENGTH_LONG).show()
                            registerButton.isEnabled = true
                        }
                    }
                }
            } else {
                Toast.makeText(this, "Por favor, completa todos los campos y corrige los errores.", Toast.LENGTH_SHORT).show()
            }
        }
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
        layout.error = null
        return true
    }

    private fun validateEmail(email: String, layout: TextInputLayout): Boolean {
        if (email.isEmpty()) {
            layout.error = "Campo requerido"
            return false
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            layout.error = "Por favor, ingresa un correo electrónico válido"
            return false
        }
        val repeatPattern = Pattern.compile("([a-zA-Z0-9])\\1\\1")
        if (repeatPattern.matcher(email.substringBefore("@")).find()) {
            layout.error = "Parece que hay un error en tu correo"
            return false
        }
        layout.error = null
        return true
    }

    private fun validateAddress(address: String, layout: TextInputLayout): Boolean {
        if (address.isEmpty()) {
            layout.error = "Campo requerido"
            return false
        }
        // CORRECCIÓN: Escapar el guion '-' para evitar error de rango inválido
        val safePattern = Pattern.compile("([,.\\-#/])\\1\\1")
        
        if (safePattern.matcher(address).find()) {
            layout.error = "La dirección contiene demasiados símbolos repetidos"
            return false
        }
        layout.error = null
        return true
    }

    private fun validateCurp(curp: String, layout: TextInputLayout): Boolean {
        return if (curp.length == 18) { layout.error = null; true } else { layout.error = "El CURP debe tener 18 caracteres"; false }
    }

    private fun validateRfc(rfc: String, curp: String, layout: TextInputLayout): Boolean {
        if (rfc.isEmpty()) {
            layout.error = null
            return true
        }
        val result = RfcValidator.validate(rfc, curp)
        return if (result.isValid) {
            layout.error = null
            true
        } else {
            layout.error = result.message
            false
        }
    }

    private fun validatePhone(phone: String, layout: TextInputLayout): Boolean {
        return if (phone.length == 10 && phone.all { it.isDigit() }) { layout.error = null; true } else { layout.error = "El teléfono debe tener 10 dígitos numéricos"; false }
    }

    private fun validateUsername(username: String, layout: TextInputLayout): Boolean {
        return if (username.isNotEmpty() && !username.contains(" ")) { layout.error = null; true } else { layout.error = "El nombre de usuario es requerido y no puede contener espacios"; false }
    }

    private fun validatePassword(password: String, layout: TextInputLayout): Boolean {
        return if (password.length >= 8) { layout.error = null; true } else { layout.error = "La contraseña debe tener al menos 8 caracteres"; false }
    }

    private fun passwordsMatch(password: String, confirm: String, layout: TextInputLayout): Boolean {
        return if (password == confirm) { layout.error = null; true } else { layout.error = "Las contraseñas no coinciden"; false }
    }
}