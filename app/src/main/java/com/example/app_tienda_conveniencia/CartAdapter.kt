package com.example.app_tienda_conveniencia

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView

class CartAdapter(private var cartItems: MutableList<CartItem>) : RecyclerView.Adapter<CartAdapter.CartViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CartViewHolder {
        val itemView = LayoutInflater.from(parent.context).inflate(R.layout.item_cart_product, parent, false)
        return CartViewHolder(itemView)
    }

    override fun onBindViewHolder(holder: CartViewHolder, position: Int) {
        val currentItem = cartItems[position]

        holder.productNameTextView.text = currentItem.product.nombre
        holder.productPriceTextView.text = String.format("$%.2f", currentItem.product.precio)
        holder.quantityTextView.text = currentItem.quantity.toString()

        ProductImageHelper.loadProductImage(holder.productImageView, currentItem.product)

        holder.increaseButton.setOnClickListener {
            val success = CartManager.increaseQuantity(currentItem.product.id_producto!!)
            if (!success) {
                Toast.makeText(holder.itemView.context, "No hay más unidades disponibles", Toast.LENGTH_SHORT).show()
            }
        }

        holder.decreaseButton.setOnClickListener {
            CartManager.decreaseQuantity(currentItem.product.id_producto!!)
        }

        holder.deleteButton.setOnClickListener {
            CartManager.removeProduct(currentItem.product.id_producto!!)
        }
    }

    override fun getItemCount() = cartItems.size

    fun updateCartItems(newCartItems: List<CartItem>) {
        this.cartItems.clear()
        this.cartItems.addAll(newCartItems)
        notifyDataSetChanged()
    }

    class CartViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val productImageView: ImageView = itemView.findViewById(R.id.productImageView)
        val productNameTextView: TextView = itemView.findViewById(R.id.productNameTextView)
        val productPriceTextView: TextView = itemView.findViewById(R.id.productPriceTextView)
        val deleteButton: ImageButton = itemView.findViewById(R.id.deleteButton)
        val decreaseButton: Button = itemView.findViewById(R.id.decreaseButton)
        val quantityTextView: TextView = itemView.findViewById(R.id.quantityTextView)
        val increaseButton: Button = itemView.findViewById(R.id.increaseButton)
    }
}
