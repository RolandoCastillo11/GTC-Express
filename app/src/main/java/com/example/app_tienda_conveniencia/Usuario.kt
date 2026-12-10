package com.example.app_tienda_conveniencia

import kotlinx.serialization.Serializable

// Esta clase refleja la estructura de la tabla dbo.usuario en la base de datos.
@Serializable
data class Usuario(
    val id_usuario: Int? = null, // Puede ser nulo en inserciones ya que es Serial en DB
    val nombre: String,
    val apellidos: String,
    val nombre_usuario: String,
    val correo: String,
    val rol: String, // Roles: CLIENT, STAFF, MANAGER, ADMIN
    val telefono: String?,
    val direccion: String?,
    val curp: String?,
    val rfc: String?,
    val activo: Boolean = true,
    val fecha_registro: String? = null // Usamos String porque Supabase devuelve Timestamps ISO
)
