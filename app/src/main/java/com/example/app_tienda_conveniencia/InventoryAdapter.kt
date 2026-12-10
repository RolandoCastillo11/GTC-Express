package com.example.app_tienda_conveniencia

import android.content.res.ColorStateList
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class InventoryAdapter(
    private var productList: MutableList<Product>,
    private val onEditClick: (Product) -> Unit,
    private val onDeleteClick: (Product) -> Unit,
    private var canManageProducts: Boolean = true
) : RecyclerView.Adapter<InventoryAdapter.InventoryViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): InventoryViewHolder {
        val itemView = LayoutInflater.from(parent.context).inflate(R.layout.item_inventory_product, parent, false)
        return InventoryViewHolder(itemView)
    }

    override fun onBindViewHolder(holder: InventoryViewHolder, position: Int) {
        val currentItem = productList[position]

        holder.productNameTextView.text = currentItem.nombre
        holder.productPriceTextView.text = String.format("$%.2f", currentItem.precio)
        holder.productStockTextView.text = "Stock: ${currentItem.stock}"

        if (currentItem.stock <= 5) {
            holder.productStockTextView.setTextColor(Color.parseColor("#C2410C"))
            holder.productStockTextView.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#FFEDD5"))
        } else {
            holder.productStockTextView.setTextColor(Color.parseColor("#065F46"))
            holder.productStockTextView.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#D1FAE5"))
        }

        ProductImageHelper.loadProductImage(holder.productImageView, currentItem)

        holder.editButton.setOnClickListener { onEditClick(currentItem) }
        holder.deleteButton.visibility = if (canManageProducts) View.VISIBLE else View.GONE
        holder.deleteButton.setOnClickListener { onDeleteClick(currentItem) }
    }

    override fun getItemCount() = productList.size

    fun updateProducts(products: List<Product>) {
        this.productList.clear()
        this.productList.addAll(products)
        notifyDataSetChanged()
    }

    fun setCanManageProducts(canManage: Boolean) {
        if (canManageProducts != canManage) {
            canManageProducts = canManage
            notifyDataSetChanged()
        }
    }

    class InventoryViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val productImageView: ImageView = itemView.findViewById(R.id.productImageView)
        val productNameTextView: TextView = itemView.findViewById(R.id.productNameTextView)
        val productPriceTextView: TextView = itemView.findViewById(R.id.productPriceInventoryTextView)
        val productStockTextView: TextView = itemView.findViewById(R.id.productStockTextView)
        val editButton: Button = itemView.findViewById(R.id.editButton)
        val deleteButton: Button = itemView.findViewById(R.id.deleteButton)
    }
}
