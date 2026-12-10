package com.example.app_tienda_conveniencia

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object OrderManager {
    private val _orderList = MutableLiveData<List<Venta>>()
    val orderList: LiveData<List<Venta>> get() = _orderList

    suspend fun refreshOrdersForCustomer(customerId: Int) = withContext(Dispatchers.IO) {
        try {
            val ventas = Database.client.from("venta").select {
                filter { eq("id_cliente", customerId) }
            }.decodeList<Venta>()

            val ordersWithDetails = ventas.map { venta ->
                val detalles = getOrderDetails(venta.id_venta!!)
                venta.copy(detalles = detalles)
            }.sortedByDescending { it.fecha }

            _orderList.postValue(ordersWithDetails)
        } catch (e: Exception) {
            Log.e("OrderManager", "Error al refrescar pedidos del cliente", e)
        }
    }

    suspend fun refreshOrders() = withContext(Dispatchers.IO) {
        try {
            val ventas = Database.client.from("venta").select().decodeList<Venta>()

            val ordersWithDetails = ventas.map { venta ->
                val detalles = getOrderDetails(venta.id_venta!!)
                venta.copy(detalles = detalles)
            }.sortedByDescending { it.fecha }

            _orderList.postValue(ordersWithDetails)
        } catch (e: Exception) {
            Log.e("OrderManager", "Error al refrescar todos los pedidos", e)
        }
    }

    suspend fun addOrder(venta: Venta): Boolean = addOrderReturningId(venta) != null

    suspend fun addOrderReturningId(venta: Venta): Int? = withContext(Dispatchers.IO) {
        try {
            val insertedVenta = try {
                Database.client.from("venta")
                    .insert(venta) { select() }
                    .decodeSingle<Venta>()
            } catch (e: Exception) {
                Log.w("OrderManager", "Reintentando inserción compatible sin columnas extendidas", e)
                val fallbackVenta = venta.copy(
                    metodoPago = null,
                    costoEnvio = null,
                    destinoLat = null,
                    destinoLng = null,
                    repartidorLat = null,
                    repartidorLng = null
                )
                Database.client.from("venta")
                    .insert(fallbackVenta) { select() }
                    .decodeSingle<Venta>()
            }

            val ventaId = insertedVenta.id_venta ?: return@withContext null
            val detallesParaInsertar = venta.detalles.map { it.copy(id_venta = ventaId) }

            if (detallesParaInsertar.isNotEmpty()) {
                Database.client.from("detalle_venta").insert(detallesParaInsertar)
            }
            return@withContext ventaId
        } catch (e: Exception) {
            Log.e("OrderManager", "Error en el registro de venta Supabase", e)
            return@withContext null
        }
    }

    suspend fun updateOrderStatus(orderId: Int, newStatus: String, employeeId: Int): Boolean = withContext(Dispatchers.IO) {
        try {
            Database.client.from("venta").update(
                {
                    set("estado", newStatus)
                    set("id_empleado", employeeId)
                }
            ) { filter { eq("id_venta", orderId) } }
            true
        } catch (e: Exception) {
            Log.e("OrderManager", "Error al actualizar estado del pedido", e)
            false
        }
    }

    suspend fun cancelOrderByClient(orderId: Int): Boolean = withContext(Dispatchers.IO) {
        try {
            Database.client.from("venta").update(
                {
                    set("estado", "Cancelado")
                }
            ) { filter { eq("id_venta", orderId) } }
            true
        } catch (e: Exception) {
            Log.e("OrderManager", "Error al cancelar pedido #$orderId por cliente", e)
            false
        }
    }

    private suspend fun getOrderDetails(orderId: Int): List<DetalleVenta> = withContext(Dispatchers.IO) {
        try {
            Database.client.from("detalle_venta").select {
                filter { eq("id_venta", orderId) }
            }.decodeList<DetalleVenta>()
        } catch (e: Exception) {
            Log.e("OrderManager", "Error al obtener detalles de venta", e)
            emptyList()
        }
    }

    suspend fun registrarFacturaDB(factura: Factura): Boolean = withContext(Dispatchers.IO) {
        try {
            Database.client.from("factura").insert(factura)
            true
        } catch (e: Exception) {
            Log.e("OrderManager", "Error al registrar factura en DB", e)
            false
        }
    }

    suspend fun existsFacturaForOrder(orderId: Int): Boolean = withContext(Dispatchers.IO) {
        try {
            Database.client.from("factura").select {
                filter { eq("id_venta", orderId) }
            }.decodeList<Factura>().isNotEmpty()
        } catch (e: Exception) {
            Log.e("OrderManager", "Error al verificar factura existente #$orderId", e)
            false
        }
    }

    suspend fun getOrderById(orderId: Int): Venta? = withContext(Dispatchers.IO) {
        try {
            val result = Database.client.from("venta").select {
                filter { eq("id_venta", orderId) }
            }.decodeList<Venta>()
            val order = result.firstOrNull() ?: return@withContext null
            order.copy(detalles = getOrderDetails(orderId))
        } catch (e: Exception) {
            Log.e("OrderManager", "Error al obtener pedido #$orderId", e)
            null
        }
    }

    suspend fun updateDriverLocation(orderId: Int, driverId: Int, lat: Double, lng: Double): Boolean = withContext(Dispatchers.IO) {
        var updatedOrder = false
        try {
            Database.client.from("venta").update(
                {
                    set("repartidor_lat", lat)
                    set("repartidor_lng", lng)
                }
            ) {
                filter { eq("id_venta", orderId) }
            }
            updatedOrder = true
        } catch (_: Exception) {
            // Si aún no existen las columnas en 'venta', usar respaldo en 'usuario.direccion'
        }

        if (updatedOrder) true else updateDriverLocation(driverId, lat, lng)
    }

    suspend fun updateDriverLocation(driverId: Int, lat: Double, lng: Double): Boolean = withContext(Dispatchers.IO) {
        try {
            val encoded = AddressUtils.encodeDriverGps(lat, lng)
            Database.client.from("usuario").update(
                { set("direccion", encoded) }
            ) {
                filter { eq("id_usuario", driverId) }
            }
            true
        } catch (e: Exception) {
            Log.e("OrderManager", "Error al actualizar ubicación del repartidor", e)
            false
        }
    }

    suspend fun getDriverLocation(driverId: Int): GeoPoint? = withContext(Dispatchers.IO) {
        try {
            val result = Database.client.from("usuario").select(Columns.list("id_usuario", "direccion")) {
                filter { eq("id_usuario", driverId) }
            }.decodeList<Usuario>()
            val rawDir = result.firstOrNull()?.direccion
            AddressUtils.extractCoords(rawDir)
        } catch (e: Exception) {
            Log.e("OrderManager", "Error al obtener ubicación del repartidor", e)
            null
        }
    }
}
