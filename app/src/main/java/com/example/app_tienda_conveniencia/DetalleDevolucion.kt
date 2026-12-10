package com.example.app_tienda_conveniencia

import java.io.Serializable
import kotlinx.serialization.Serializable as KSerializable

// CORRECCIÓN TOTAL: Sincronizado con el diagrama de la BD (precio_unitario y subtotal)
@KSerializable
data class DetalleDevolucion(
    val id_detalle_devolucion: Int? = null,
    val id_devolucion: Int? = null,
    val id_producto: Int,
    val cantidad: Int,
    val precio_unitario: Double,
    val subtotal: Double
) : Serializable
