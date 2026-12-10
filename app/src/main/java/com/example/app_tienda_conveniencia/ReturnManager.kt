package com.example.app_tienda_conveniencia

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import io.github.jan.supabase.postgrest.from

object ReturnManager {
    private val _returnList = MutableLiveData<List<Devolucion>>()
    val returnList: LiveData<List<Devolucion>> get() = _returnList

    suspend fun refreshReturnsForCustomer(customerId: Int) = withContext(Dispatchers.IO) {
        try {
            // Para obtener las devoluciones del cliente, cruzamos con la tabla venta
            val ventasCliente = Database.client.from("venta").select {
                filter { eq("id_cliente", customerId) }
            }.decodeList<Venta>()
            
            val idsVentas = ventasCliente.mapNotNull { it.id_venta }

            if (idsVentas.isNotEmpty()) {
                val devoluciones = Database.client.from("devolucion").select {
                    filter { isIn("id_venta", idsVentas) }
                }.decodeList<Devolucion>()

                val fullDevs = devoluciones.map { dev ->
                    val detalles = getReturnDetails(dev.id_devolucion!!)
                    dev.copy(detalles = detalles)
                }.sortedByDescending { it.fecha }
                
                _returnList.postValue(fullDevs)
            } else {
                _returnList.postValue(emptyList())
            }
        } catch (e: Exception) {
            Log.e("ReturnManager", "Error al refrescar devoluciones de cliente", e)
        }
    }

    suspend fun refreshAllReturns() = withContext(Dispatchers.IO) {
        try {
            val devoluciones = Database.client.from("devolucion").select().decodeList<Devolucion>()
            val fullDevs = devoluciones.map { dev ->
                val detalles = getReturnDetails(dev.id_devolucion!!)
                dev.copy(detalles = detalles)
            }.sortedByDescending { it.fecha }
            _returnList.postValue(fullDevs)
        } catch (e: Exception) {
            Log.e("ReturnManager", "Error al refrescar todas las devoluciones", e)
        }
    }

    suspend fun addReturn(devolucion: Devolucion): Boolean = withContext(Dispatchers.IO) {
        try {
            val insertDev = Database.client.from("devolucion")
                .insert(devolucion) { select() }
                .decodeSingle<Devolucion>()

            val devId = insertDev.id_devolucion ?: return@withContext false

            val detalles = devolucion.detalles.map { it.copy(id_devolucion = devId) }
            if (detalles.isNotEmpty()) {
                Database.client.from("detalle_devolucion").insert(detalles)
            }
            return@withContext true
        } catch (e: Exception) {
            Log.e("ReturnManager", "Error en Supabase registrar devolucion", e)
            return@withContext false
        }
    }

    suspend fun updateReturnStatus(returnId: Int, newStatus: String, employeeId: Int): Boolean = withContext(Dispatchers.IO) {
        try {
            Database.client.from("devolucion").update(
                {
                    set("estado", newStatus)
                    set("id_empleado", employeeId)
                }
            ) { filter { eq("id_devolucion", returnId) } }
            true
        } catch (e: Exception) {
            Log.e("ReturnManager", "Error actualizando estado de devolución", e)
            false
        }
    }

    private suspend fun getReturnDetails(returnId: Int): List<DetalleDevolucion> = withContext(Dispatchers.IO) {
        try {
            Database.client.from("detalle_devolucion").select {
                filter { eq("id_devolucion", returnId) }
            }.decodeList<DetalleDevolucion>()
        } catch (e: Exception) {
            Log.e("ReturnManager", "Error al obtener detalles", e)
            emptyList()
        }
    }
}