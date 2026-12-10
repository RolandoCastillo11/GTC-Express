package com.example.app_tienda_conveniencia

import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.lifecycle.lifecycleScope
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.launch

class ChangePasswordActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_change_password)

        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.title = "Cambiar Contraseña"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { onBackPressedDispatcher.onBackPressed() }

        // --- IDs Corregidos ---
        val currentPasswordEditText = findViewById<TextInputEditText>(R.id.currentPasswordEditText)
        val newPasswordEditText = findViewById<TextInputEditText>(R.id.newPasswordEditText)
        val confirmPasswordEditText = findViewById<TextInputEditText>(R.id.confirmNewPasswordEditText) // CORREGIDO
        val updatePasswordButton = findViewById<Button>(R.id.updatePasswordButton) // CORREGIDO

        updatePasswordButton.setOnClickListener { // CORREGIDO
            val currentPassword = currentPasswordEditText.text.toString()
            val newPassword = newPasswordEditText.text.toString()
            val confirmPassword = confirmPasswordEditText.text.toString()

            if (newPassword != confirmPassword) {
                Toast.makeText(this, "Las contraseñas nuevas no coinciden", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (newPassword.length < 8) {
                Toast.makeText(this, "La nueva contraseña debe tener al menos 8 caracteres", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val currentClient = SessionManager.currentClient.value
            val currentEmployee = SessionManager.currentEmployee.value
            var userId: Int? = null

            if (currentClient != null) {
                userId = currentClient.id_usuario
            } else if (currentEmployee != null) {
                userId = currentEmployee.id_usuario
            }

            if (userId == null) {
                Toast.makeText(this, "Error: No se pudo identificar al usuario.", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }

            lifecycleScope.launch {
                val success = if (currentClient != null) {
                    UserManager.changePassword(userId, currentPassword, newPassword)
                } else {
                    EmpleadoManager.changePassword(userId, currentPassword, newPassword)
                }

                if (success) {
                    Toast.makeText(this@ChangePasswordActivity, "Contraseña cambiada con éxito", Toast.LENGTH_SHORT).show()
                    finish()
                } else {
                    Toast.makeText(this@ChangePasswordActivity, "La contraseña actual es incorrecta", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    override fun onOptionsItemSelected(item: android.view.MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            finish()
            return true
        }
        return super.onOptionsItemSelected(item)
    }
}