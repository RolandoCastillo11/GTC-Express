package com.example.app_tienda_conveniencia

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import io.github.jan.supabase.postgrest.from

object ClienteManager {

    suspend fun checkDuplicates(username: String, email: String, curp: String, rfc: String, phone: String): List<String> = withContext(Dispatchers.IO) {
        val duplicates = mutableListOf<String>()
        try {
            val userMatch = Database.client.from("usuario").select { filter { eq("nombre_usuario", username) } }.decodeList<Cliente>()
            if (userMatch.isNotEmpty()) duplicates.add("username")
            
            val emailMatch = Database.client.from("usuario").select { filter { eq("correo", email) } }.decodeList<Cliente>()
            if (emailMatch.isNotEmpty()) duplicates.add("email")

            val curpMatch = Database.client.from("usuario").select { filter { eq("curp", curp) } }.decodeList<Cliente>()
            if (curpMatch.isNotEmpty()) duplicates.add("curp")

            if (rfc.isNotEmpty()) {
                val rfcMatch = Database.client.from("usuario").select { filter { eq("rfc", rfc) } }.decodeList<Cliente>()
                if (rfcMatch.isNotEmpty()) duplicates.add("rfc")
            }

            val phoneMatch = Database.client.from("usuario").select { filter { eq("telefono", phone) } }.decodeList<Cliente>()
            if (phoneMatch.isNotEmpty()) duplicates.add("phone")
            
        } catch (e: Exception) {
            Log.e("ClienteManager", "Error al verificar duplicados", e)
        }
        return@withContext duplicates
    }

    suspend fun register(user: User, pass: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val hashedPassword = SecurityUtils.hashPassword(pass)
            val insertUser = user.copy(password = hashedPassword, rol = user.rol.ifBlank { "CLIENT" })
            Database.client.from("usuario").insert(insertUser)
            true
        } catch (e: Exception) {
            Log.e("ClienteManager", "Error en el registro Supabase", e)
            false
        }
    }
}