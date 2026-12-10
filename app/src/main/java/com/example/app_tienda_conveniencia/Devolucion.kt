package com.example.app_tienda_conveniencia

import java.io.Serializable
import kotlinx.serialization.Serializable as KSerializable

// Esta clase refleja la estructura de la tabla dbo.devolucion
@KSerializable
data class Devolucion(
    val id_devolucion: Int? = null,
    val id_venta: Int,
    // Ahora usamos el id_empleado de la nueva tabla, que puede ser nulo
    val id_empleado: Int?,
    val motivo: String,
    val fecha: String? = null,
    val estado: String = "SOLICITADA", // SOLICITADA, APROBADA, RECHAZADA
    val total_reembolsado: Double,
    var detalles: List<DetalleDevolucion> = emptyList()
) : Serializable
