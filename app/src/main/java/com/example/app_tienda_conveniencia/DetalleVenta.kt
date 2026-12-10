package com.example.app_tienda_conveniencia

import java.io.Serializable
import kotlinx.serialization.Serializable as KSerializable

// CORRECCIÓN TOTAL: Sincronizado con el diagrama de la BD (id_detalle, precio_unitario, subtotal)
@KSerializable
data class DetalleVenta(
    val id_detalle: Int? = null,
    val id_venta: Int? = null,
    val id_producto: Int,
    val cantidad: Int,
    val precio_unitario: Double,
    val subtotal: Double
) : Serializable
