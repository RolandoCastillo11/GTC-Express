package com.example.app_tienda_conveniencia

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData

object CartManager {
    private val _cartItems = MutableLiveData<MutableList<CartItem>>(mutableListOf())
    val cartItems: LiveData<MutableList<CartItem>> = _cartItems

    fun addProduct(product: Product): Boolean {
        return addMultipleProducts(product, 1)
    }

    fun addMultipleProducts(product: Product, quantity: Int): Boolean {
        val list = _cartItems.value!!
        val cartItem = list.find { it.product.id_producto == product.id_producto }

        val quantityInCart = cartItem?.quantity ?: 0

        if ((quantityInCart + quantity) <= product.stock) {
            if (cartItem != null) {
                cartItem.quantity += quantity
            } else {
                list.add(CartItem(product, quantity))
            }
            _cartItems.value = list
            return true
        } else {
            return false // No hay suficiente stock
        }
    }

    fun increaseQuantity(productId: Int): Boolean {
        val list = _cartItems.value!!
        val cartItem = list.find { it.product.id_producto == productId }
        if (cartItem != null && cartItem.quantity < cartItem.product.stock) {
            cartItem.quantity++
            _cartItems.value = list
            return true
        }
        return false
    }

    fun decreaseQuantity(productId: Int) {
        val list = _cartItems.value!!
        val cartItem = list.find { it.product.id_producto == productId }
        if (cartItem != null) {
            if (cartItem.quantity > 1) {
                cartItem.quantity--
            } else {
                list.remove(cartItem)
            }
            _cartItems.value = list
        }
    }

    fun removeProduct(productId: Int) {
        val list = _cartItems.value!!
        list.removeAll { it.product.id_producto == productId }
        _cartItems.value = list
    }

    fun clearCart() {
        _cartItems.value = mutableListOf()
    }
}