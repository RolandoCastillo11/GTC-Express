package com.example.app_tienda_conveniencia

// Esta clase representa un producto en el carrito, incluyendo su cantidad.
data class CartItem(
    val product: Product,
    var quantity: Int
)
