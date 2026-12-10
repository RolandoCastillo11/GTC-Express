package com.example.app_tienda_conveniencia

import java.io.Serializable
import kotlinx.serialization.Serializable as KSerializable

@KSerializable
data class Empleado(
    val id_usuario: Int? = null,
    val nombre: String,
    val apellidos: String,
    val nombre_usuario: String = "",
    val correo: String,
    val telefono: String?,
    val direccion: String?,
    val curp: String?,
    val rfc: String?,
    val activo: Boolean = true,
    val rol: String = "STAFF",
    // Campos legacy para compatibilidad
    val id_empleado: Int? = null,
    val puesto: String = "Staff",
    val fecha_contratacion: String? = null
) : Serializable
