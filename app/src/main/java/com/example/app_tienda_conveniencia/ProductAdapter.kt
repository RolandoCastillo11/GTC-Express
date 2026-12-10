package com.example.app_tienda_conveniencia

import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView

class ProductAdapter(private var productList: MutableList<Product>) : RecyclerView.Adapter<ProductAdapter.ProductViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProductViewHolder {
        val itemView = LayoutInflater.from(parent.context).inflate(R.layout.item_product, parent, false)
        return ProductViewHolder(itemView)
    }

    override fun onBindViewHolder(holder: ProductViewHolder, position: Int) {
        val currentItem = productList[position]

        holder.productNameTextView.text = currentItem.nombre
        holder.productPriceTextView.text = String.format("$%.2f", currentItem.precio)
        holder.categoryTagTextView.text = when (currentItem.id_categoria) {
            1 -> "Bebidas"
            2 -> "Botanas"
            3 -> "Lácteos"
            4 -> "Abarrotes"
            5 -> "Higiene"
            else -> "General"
        }

        if (currentItem.stock in 1..5) {
            holder.lowStockBadgeTextView.visibility = View.VISIBLE
            holder.lowStockBadgeTextView.text = "¡Últimas ${currentItem.stock}!"
        } else {
            holder.lowStockBadgeTextView.visibility = View.GONE
        }

        ProductImageHelper.loadProductImage(holder.productImageView, currentItem)

        if (currentItem.stock > 0) {
            holder.outOfStockTextView.visibility = View.GONE
            holder.addToCartButton.isEnabled = true
            holder.addToCartButton.setOnClickListener {
                val success = CartManager.addProduct(currentItem)
                if (success) {
                    Toast.makeText(holder.itemView.context, "${currentItem.nombre} agregado", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(holder.itemView.context, "No hay más unidades disponibles", Toast.LENGTH_SHORT).show()
                }
            }
        } else {
            holder.outOfStockTextView.visibility = View.VISIBLE
            holder.addToCartButton.isEnabled = false
        }

        holder.itemView.setOnClickListener {
            val intent = Intent(holder.itemView.context, ProductDetailActivity::class.java).apply {
                putExtra("PRODUCT_ID", currentItem.id_producto)
            }
            holder.itemView.context.startActivity(intent)
        }
    }

    override fun getItemCount() = productList.size

    fun updateProducts(products: List<Product>) {
        this.productList.clear()
        this.productList.addAll(products)
        notifyDataSetChanged()
    }

    class ProductViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val productImageView: ImageView = itemView.findViewById(R.id.productImageView)
        val lowStockBadgeTextView: TextView = itemView.findViewById(R.id.lowStockBadgeTextView)
        val outOfStockTextView: TextView = itemView.findViewById(R.id.outOfStockTextView)
        val categoryTagTextView: TextView = itemView.findViewById(R.id.categoryTagTextView)
        val productNameTextView: TextView = itemView.findViewById(R.id.productNameTextView)
        val productPriceTextView: TextView = itemView.findViewById(R.id.productPriceTextView)
        val addToCartButton: Button = itemView.findViewById(R.id.addToCartButton)
    }
}
