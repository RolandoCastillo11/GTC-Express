package com.example.app_tienda_conveniencia

import java.io.Serializable
import kotlinx.serialization.Serializable as KSerializable
import kotlinx.serialization.SerialName
import kotlinx.serialization.Transient

@KSerializable
data class Venta(
    val id_venta: Int? = null,
    val id_cliente: Int,
    val id_empleado: Int? = null,
    val fecha: String? = null,
    val subtotal: Double,
    val iva: Double,
    val total: Double,
    @Transient var detalles: List<DetalleVenta> = emptyList(), // Ignorar al enviar a BD
    val estado: String = "COMPLETADO",
    @SerialName("clientenombre") val clienteNombre: String? = null,
    @SerialName("clientedireccion") val clienteDireccion: String? = null,
    @SerialName("metodo_pago") val metodoPago: String? = null,
    @SerialName("costo_envio") val costoEnvio: Double? = null,
    @SerialName("destino_lat") val destinoLat: Double? = null,
    @SerialName("destino_lng") val destinoLng: Double? = null,
    @SerialName("repartidor_lat") val repartidorLat: Double? = null,
    @SerialName("repartidor_lng") val repartidorLng: Double? = null
) : Serializable
