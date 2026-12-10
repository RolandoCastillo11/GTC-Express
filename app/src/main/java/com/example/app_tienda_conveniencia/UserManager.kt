package com.example.app_tienda_conveniencia

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns

object UserManager {

    suspend fun login(emailOrUsername: String, pass: String): LoginResult = withContext(Dispatchers.IO) {
        try {
            val hashedPassword = SecurityUtils.hashPassword(pass)

            var result = Database.client.from("usuario").select(columns = Columns.ALL) {
                filter {
                    or {
                        eq("correo", emailOrUsername)
                        eq("nombre_usuario", emailOrUsername)
                    }
                    eq("password", hashedPassword)
                    eq("rol", "CLIENT")
                }
            }.decodeList<Usuario>()

            // Compatibilidad con cuentas antiguas guardadas sin hash
            if (result.isEmpty()) {
                result = Database.client.from("usuario").select(columns = Columns.ALL) {
                    filter {
                        or {
                            eq("correo", emailOrUsername)
                            eq("nombre_usuario", emailOrUsername)
                        }
                        eq("password", pass)
                        eq("rol", "CLIENT")
                    }
                }.decodeList<Usuario>()
            }
            
            if (result.isNotEmpty()) {
                val usuario = result.first()
                val userDTO = User(
                    id_usuario = usuario.id_usuario,
                    nombre = usuario.nombre,
                    apellidos = usuario.apellidos,
                    nombre_usuario = usuario.nombre_usuario,
                    correo = usuario.correo,
                    telefono = usuario.telefono,
                    direccion = usuario.direccion,
                    curp = usuario.curp,
                    rfc = usuario.rfc,
                    activo = usuario.activo,
                    rol = usuario.rol,
                    fecha_registro = usuario.fecha_registro
                )
                return@withContext LoginResult.Success(userDTO)
            } else {
                return@withContext LoginResult.InvalidCredentials
            }
        } catch (e: Exception) {
            Log.e("UserManager", "Error en Supabase login de cliente", e)
            return@withContext LoginResult.ConnectionError("Error en DB: ${e.message}")
        }
    }

    suspend fun register(user: User, pass: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val hashedPassword = SecurityUtils.hashPassword(pass)
            val insertUser = user.copy(password = hashedPassword, rol = "CLIENT")
            Database.client.from("usuario").insert(insertUser)
            true
        } catch (e: Exception) {
            Log.e("UserManager", "Error en Supabase registro", e)
            false
        }
    }

    suspend fun changePassword(userId: Int, currentPass: String, newPass: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val hashedCurrentPass = SecurityUtils.hashPassword(currentPass)
            val hashedNewPass = SecurityUtils.hashPassword(newPass)
            
            val match = Database.client.from("usuario").select(Columns.list("id_usuario")) {
                filter {
                    eq("id_usuario", userId)
                    eq("password", hashedCurrentPass)
                }
            }.decodeList<Usuario>()

            if (match.isEmpty()) {
                return@withContext false
            }

            Database.client.from("usuario").update(
                {
                    set("password", hashedNewPass)
                }
            ) {
                filter {
                    eq("id_usuario", userId)
                }
            }
            true
        } catch (e: Exception) {
            Log.e("UserManager", "Error en cambio password", e)
            false
        }
    }

    suspend fun checkIfUserExists(username: String, email: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val result = Database.client.from("usuario").select(Columns.list("id_usuario")) {
                filter {
                    or {
                        eq("nombre_usuario", username)
                        eq("correo", email)
                    }
                }
            }.decodeList<Usuario>()
            result.isNotEmpty()
        } catch (e: Exception) {
            Log.e("UserManager", "Error al comprobar si existe", e)
            true
        }
    }

    suspend fun getUserById(userId: Int): User? = withContext(Dispatchers.IO) {
         try {
            val result = Database.client.from("usuario").select {
                filter { eq("id_usuario", userId) }
            }.decodeList<User>()
            result.firstOrNull()
        } catch (e: Exception) {
            Log.e("UserManager", "Error al obtener perfil", e)
            null
        }
    }
    
    suspend fun updateUser(user: User): Boolean = withContext(Dispatchers.IO) {
        try {
            Database.client.from("usuario").update(
                {
                    set("nombre", user.nombre)
                    set("apellidos", user.apellidos)
                    set("telefono", user.telefono)
                    set("direccion", user.direccion)
                    set("rfc", user.rfc)
                }
            ) {
                filter { eq("id_usuario", user.id_usuario!!) }
            }
            true
        } catch (e: Exception) {
            Log.e("UserManager", "Error al actualizar perfil", e)
            false
        }
    }

    suspend fun isRfcTaken(rfc: String, excludeUserId: Int?): Boolean = withContext(Dispatchers.IO) {
        try {
            val matches = Database.client.from("usuario").select(Columns.list("id_usuario", "rfc")) {
                filter { eq("rfc", rfc) }
            }.decodeList<Usuario>()
            matches.any { it.id_usuario != excludeUserId }
        } catch (e: Exception) {
            Log.e("UserManager", "Error al validar RFC duplicado", e)
            false
        }
    }
}