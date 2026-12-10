package com.example.app_tienda_conveniencia

import java.io.Serializable
import kotlinx.serialization.Serializable as KSerializable

// Clase que usaremos para inserción de usuario (mapea exacto a la tabla)
@KSerializable
data class User(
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
    val password: String? = null,
    val rol: String = "CLIENT",
    val fecha_registro: String? = null
) : Serializable
