package com.example.app_tienda_conveniencia

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val emailEditText = findViewById<TextInputEditText>(R.id.emailEditText)
        val passwordEditText = findViewById<TextInputEditText>(R.id.passwordEditText)
        val loginButton = findViewById<Button>(R.id.loginButton)
        val registerTextView = findViewById<TextView>(R.id.registerTextView)
        val progressBar = findViewById<ProgressBar>(R.id.progressBar)
        val demoClientButton = findViewById<Button>(R.id.demoClientButton)
        val demoDriverButton = findViewById<Button>(R.id.demoDriverButton)
        val demoAdminButton = findViewById<Button>(R.id.demoAdminButton)

        demoClientButton.setOnClickListener {
            emailEditText.setText("cliente@gtc.com")
            passwordEditText.setText("12345678")
        }
        demoDriverButton.setOnClickListener {
            emailEditText.setText("repartidor@gtc.com")
            passwordEditText.setText("12345678")
        }
        demoAdminButton.setOnClickListener {
            emailEditText.setText("admin@gtc.com")
            passwordEditText.setText("12345678")
        }

        loginButton.setOnClickListener {
            if (!NetworkUtils.isNetworkAvailable(this)) {
                Toast.makeText(this, "Sin conexión a internet. Revisa tu red.", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }

            val email = emailEditText.text.toString().trim()
            val password = passwordEditText.text.toString()

            if (email.isNotEmpty() && password.isNotEmpty()) {
                progressBar.visibility = View.VISIBLE
                loginButton.isEnabled = false

                lifecycleScope.launch {
                    // 1. Intentar como cliente
                    when (val clientResult = UserManager.login(email, password)) {
                        is LoginResult.Success -> {
                            val userDto = clientResult.data as? User
                            if (userDto != null) {
                                // Mapear el User al DTO Cliente para la sesión
                                val cliente = Cliente(
                                    id_usuario = userDto.id_usuario,
                                    nombre = userDto.nombre,
                                    apellidos = userDto.apellidos,
                                    nombre_usuario = userDto.nombre_usuario,
                                    correo = userDto.correo,
                                    telefono = userDto.telefono,
                                    direccion = userDto.direccion,
                                    curp = userDto.curp,
                                    rfc = userDto.rfc,
                                    activo = userDto.activo,
                                    fecha_registro = userDto.fecha_registro
                                )
                                SessionManager.login(cliente)
                                redirectToHome()
                            } else {
                                showError("Error de tipo de dato en login de cliente")
                            }
                            return@launch
                        }
                        is LoginResult.ConnectionError -> {
                            showError(clientResult.message)
                            return@launch
                        }
                        is LoginResult.InvalidCredentials -> { /* Continuar */ }
                    }

                    // 2. Si falla, intentar como empleado
                    when (val employeeResult = EmpleadoManager.login(email, password)) {
                        is LoginResult.Success -> {
                             // CORRECCIÓN: Usar un casting seguro (as?)
                            val empleado = employeeResult.data as? Empleado
                            if (empleado != null) {
                                SessionManager.login(empleado)
                                redirectToHome()
                            } else {
                                showError("Error de tipo de dato en login de empleado")
                            }
                            return@launch
                        }
                        is LoginResult.ConnectionError -> {
                            showError(employeeResult.message)
                            return@launch
                        }
                        is LoginResult.InvalidCredentials -> { /* Ambos fallaron */ }
                    }

                    // 3. Si ambos devuelven InvalidCredentials, mostrar error genérico
                    showError("Correo o contraseña incorrectos")
                }
            } else {
                Toast.makeText(this, "Por favor, completa todos los campos", Toast.LENGTH_SHORT).show()
            }
        }

        registerTextView.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }

    private fun showError(message: String) {
        findViewById<ProgressBar>(R.id.progressBar).visibility = View.GONE
        findViewById<Button>(R.id.loginButton).isEnabled = true
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    override fun onResume() {
        super.onResume()
        if (SessionManager.isUserLoggedIn) {
            redirectToHome()
        }
    }

    private fun redirectToHome() {
        val intent = when {
            SessionManager.userRole == "CLIENT" -> Intent(this, HomeActivity::class.java)
            SessionManager.isDriver -> Intent(this, DriverHomeActivity::class.java)
            else -> Intent(this, EmployeeHomeActivity::class.java)
        }
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
}