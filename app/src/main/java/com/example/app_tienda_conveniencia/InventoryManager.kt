package com.example.app_tienda_conveniencia

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import io.github.jan.supabase.postgrest.from

object InventoryManager {

    private val _productList = MutableLiveData<MutableList<Product>>(mutableListOf())
    val productList: LiveData<MutableList<Product>> = _productList

    suspend fun refreshProducts() = withContext(Dispatchers.IO) {
        try {
            val result = Database.client.from("producto").select().decodeList<Product>()
            _productList.postValue(result.filter { it.activo }.toMutableList())
        } catch (e: Exception) {
            Log.e("InventoryManager", "Error al cargar productos de Supabase", e)
        }
    }

    suspend fun deleteOrDeactivateProduct(productId: Int): Boolean = withContext(Dispatchers.IO) {
        try {
            try {
                Database.client.from("producto").delete {
                    filter { eq("id_producto", productId) }
                }
            } catch (_: Exception) {
                // Si el producto ya tiene ventas asociadas (FK), hacer baja lógica
                Database.client.from("producto").update(
                    { set("activo", false) }
                ) {
                    filter { eq("id_producto", productId) }
                }
            }
            refreshProducts()
            true
        } catch (e: Exception) {
            Log.e("InventoryManager", "Error al eliminar/desactivar producto", e)
            false
        }
    }

    suspend fun addProduct(product: Product): Boolean = withContext(Dispatchers.IO) {
        try {
            Database.client.from("producto").insert(product)
            refreshProducts()
            true
        } catch (e: Exception) {
            Log.e("InventoryManager", "Error al añadir producto en Supabase", e)
            false
        }
    }

    suspend fun updateProduct(product: Product): Boolean = withContext(Dispatchers.IO) {
        try {
            Database.client.from("producto").update(
                {
                    set("nombre", product.nombre)
                    set("descripcion", product.descripcion)
                    set("precio", product.precio)
                    set("stock", product.stock)
                    set("id_categoria", product.id_categoria)
                    set("imagen_url", product.imagen_url)
                    set("activo", product.activo)
                }
            ) {
                filter {
                    eq("id_producto", product.id_producto!!)
                }
            }
            refreshProducts()
            true
        } catch (e: Exception) {
            Log.e("InventoryManager", "Error updating product", e)
            false
        }
    }

    suspend fun updateStock(productId: Int, amount: Int): Boolean = withContext(Dispatchers.IO) {
        // En Supabase, para actualizar con un offset atómico (stock = stock + amount),
        // se usa la función RPC o se consulta primero y luego se actualiza.
        // Por simplicidad, leeremos primero el stock actual:
        try {
            val product = Database.client.from("producto").select {
                filter { eq("id_producto", productId) }
            }.decodeList<Product>().firstOrNull()

            if (product != null) {
                val newStock = product.stock + amount
                Database.client.from("producto").update(
                    { set("stock", newStock) }
                ) {
                    filter { eq("id_producto", productId) }
                }
                refreshProducts()
                return@withContext true
            }
            return@withContext false
        } catch (e: Exception) {
            Log.e("InventoryManager", "Error al actualizar stock", e)
            return@withContext false
        }
    }

    suspend fun decreaseStock(productId: Int, quantity: Int) {
        updateStock(productId, -quantity)
    }

    suspend fun increaseStock(productId: Int, quantity: Int) {
        updateStock(productId, quantity)
    }
}