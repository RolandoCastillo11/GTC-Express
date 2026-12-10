package com.example.app_tienda_conveniencia

import android.content.Context
import android.content.SharedPreferences
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

object SessionManager {

    private const val PREFS_NAME = "AppSession"
    private const val KEY_USER_ROLE = "user_role"
    private const val KEY_USER_JSON = "user_json"

    private val json = Json { ignoreUnknownKeys = true }
    private lateinit var sharedPreferences: SharedPreferences

    private val _currentClient = MutableLiveData<Cliente?>()
    val currentClient: LiveData<Cliente?> = _currentClient

    private val _currentEmployee = MutableLiveData<Empleado?>()
    val currentEmployee: LiveData<Empleado?> = _currentEmployee

    val userRole: String?
        get() {
            return when {
                _currentClient.value != null -> "CLIENT"
                _currentEmployee.value != null -> _currentEmployee.value!!.rol.ifBlank { _currentEmployee.value!!.puesto }
                else -> null
            }
        }

    val isAdmin: Boolean
        get() = _currentEmployee.value?.rol?.equals("ADMIN", ignoreCase = true) == true

    val isDriver: Boolean
        get() = _currentEmployee.value?.let {
            it.rol.equals("DRIVER", ignoreCase = true) ||
                it.rol.equals("REPARTIDOR", ignoreCase = true) ||
                it.puesto.equals("Repartidor", ignoreCase = true) ||
                it.puesto.equals("DRIVER", ignoreCase = true)
        } == true

    val isUserLoggedIn: Boolean
        get() = _currentClient.value != null || _currentEmployee.value != null

    // Debe ser llamado una única vez, al inicio de la aplicación.
    fun init(context: Context) {
        sharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        loadSession()
    }

    private fun loadSession() {
        val role = sharedPreferences.getString(KEY_USER_ROLE, null)
        val userJson = sharedPreferences.getString(KEY_USER_JSON, null)

        if (role != null && userJson != null) {
            try {
                when {
                    role == "CLIENT" -> {
                        val client = json.decodeFromString<Cliente>(userJson)
                        _currentClient.postValue(client)
                    }
                    else -> {
                        val employee = json.decodeFromString<Empleado>(userJson)
                        _currentEmployee.postValue(employee)
                    }
                }
            } catch (e: Exception) {
                // Si el JSON está corrupto, limpiar la sesión
                logout()
            }
        }
    }

    fun login(cliente: Cliente) {
        _currentEmployee.value = null
        _currentClient.value = cliente

        val userJson = json.encodeToString(cliente)
        sharedPreferences.edit().apply {
            putString(KEY_USER_ROLE, "CLIENT")
            putString(KEY_USER_JSON, userJson)
            apply()
        }
    }

    fun login(employee: Empleado) {
        _currentClient.value = null
        _currentEmployee.value = employee

        val userJson = json.encodeToString(employee)
        val storedRole = employee.rol.ifBlank { employee.puesto }
        sharedPreferences.edit().apply {
            putString(KEY_USER_ROLE, storedRole) // Guardar el rol específico
            putString(KEY_USER_JSON, userJson)
            apply()
        }
    }

    fun logout() {
        _currentClient.value = null
        _currentEmployee.value = null
        CartManager.clearCart()

        sharedPreferences.edit().apply {
            remove(KEY_USER_ROLE)
            remove(KEY_USER_JSON)
            apply()
        }
    }
}