package com.example.app_tienda_conveniencia

import java.io.Serializable
import kotlinx.serialization.Serializable as KSerializable

// Modelo de datos completo que refleja la tabla dbo.producto
@KSerializable
data class Product(
    val id_producto: Int? = null,
    val nombre: String,
    val descripcion: String?,
    val precio: Double,
    val id_categoria: Int?,
    val stock: Int = 0,
    val imagen_url: String?,
    val activo: Boolean = true
) : Serializable
