package com.example.app_tienda_conveniencia

import kotlinx.serialization.Serializable

@Serializable
data class Factura(
    val id_factura: Int? = null,
    val id_venta: Int,
    val fecha_emision: String? = null,
    val rfc_cliente: String?,
    val total: Double
)