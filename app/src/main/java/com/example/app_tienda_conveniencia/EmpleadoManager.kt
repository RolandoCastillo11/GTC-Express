package com.example.app_tienda_conveniencia

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import io.github.jan.supabase.postgrest.from

object EmpleadoManager {

    private val _employeeList = MutableLiveData<List<Empleado>>(emptyList())
    val employeeList: LiveData<List<Empleado>> = _employeeList

    suspend fun login(email: String, pass: String): LoginResult = withContext(Dispatchers.IO) {
        try {
            val hashedPassword = SecurityUtils.hashPassword(pass)
            var result = Database.client.from("usuario").select {
                filter {
                    or {
                        eq("correo", email)
                        eq("nombre_usuario", email)
                    }
                    eq("password", hashedPassword)
                    neq("rol", "CLIENT")
                }
            }.decodeList<Empleado>()

            // Compatibilidad con cuentas antiguas guardadas sin hash
            if (result.isEmpty()) {
                result = Database.client.from("usuario").select {
                    filter {
                        or {
                            eq("correo", email)
                            eq("nombre_usuario", email)
                        }
                        eq("password", pass)
                        neq("rol", "CLIENT")
                    }
                }.decodeList<Empleado>()
            }

            if (result.isNotEmpty()) {
                val emp = result.first()
                if (emp.activo) {
                    return@withContext LoginResult.Success(emp)
                }
                return@withContext LoginResult.InvalidCredentials
            }
            return@withContext LoginResult.InvalidCredentials
        } catch (e: Exception) {
            Log.e("EmpleadoManager", "Error login de empleado", e)
            return@withContext LoginResult.ConnectionError("Error en DB: ${e.message}")
        }
    }

    suspend fun updateUser(empleado: Empleado): Boolean = withContext(Dispatchers.IO) {
        try {
            Database.client.from("usuario").update(
                {
                    set("nombre", empleado.nombre)
                    set("apellidos", empleado.apellidos)
                    set("direccion", empleado.direccion)
                    set("telefono", empleado.telefono)
                    set("rfc", empleado.rfc)
                }
            ) { filter { eq("id_usuario", empleado.id_usuario!!) } }
            true
        } catch (e: Exception) {
            Log.e("EmpleadoManager", "Error al actualizar empleado", e)
            false
        }
    }

    suspend fun changePassword(userId: Int, currentPass: String, newPass: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val hashedCurrentPass = SecurityUtils.hashPassword(currentPass)
            val hashedNewPass = SecurityUtils.hashPassword(newPass)
            
            val match = Database.client.from("usuario").select {
                filter {
                    eq("id_usuario", userId)
                    eq("password", hashedCurrentPass)
                }
            }.decodeList<Empleado>()

            if (match.isEmpty()) return@withContext false

            Database.client.from("usuario").update(
                { set("password", hashedNewPass) }
            ) { filter { eq("id_usuario", userId) } }
            true
        } catch (e: Exception) {
            Log.e("EmpleadoManager", "Error al cambiar contraseña de empleado", e)
            false
        }
    }

    suspend fun refreshEmployees() = withContext(Dispatchers.IO) {
        try {
            val result = Database.client.from("usuario").select {
                filter { neq("rol", "CLIENT") }
            }.decodeList<Empleado>()
            _employeeList.postValue(result)
        } catch (e: Exception) {
             Log.e("EmpleadoManager", "Error al refrescar empleados", e)
        }
    }
}