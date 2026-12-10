package com.example.app_tienda_conveniencia

import java.io.Serializable
import kotlinx.serialization.Serializable as KSerializable

// En el modelo de Supabase con la tabla única, Cliente es un subconjunto de usuario (o el mismo)
@KSerializable
data class Cliente(
    val id_usuario: Int? = null,
    val nombre: String,
    val apellidos: String,
    val nombre_usuario: String,
    val correo: String,
    val telefono: String?,
    val direccion: String?,
    val curp: String?,
    val rfc: String?,
    val activo: Boolean = true,
    val fecha_registro: String? = null, // Será fecha_registro_usuario en UI
    // En caso de que se necesiten compatibilizar getters
    val id_cliente: Int? = null,
    val nombre_cliente: String? = null,
    val fecha_registro_cliente: String? = null
) : Serializable {
    // Helpers para compatibilidad con código antiguo
    val fecha_registro_usuario: Long
        get() = 0L 
}
