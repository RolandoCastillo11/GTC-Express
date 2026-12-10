package com.example.app_tienda_conveniencia

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

// Un objeto simple que contiene solo los datos que necesitamos mostrar
data class OrderDetailDisplay(
    val productName: String,
    val quantity: Int,
    val unitPrice: Double
)

class OrderDetailAdapter(private var details: List<OrderDetailDisplay>) : RecyclerView.Adapter<OrderDetailAdapter.DetailViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DetailViewHolder {
        val itemView = LayoutInflater.from(parent.context).inflate(R.layout.item_order_product, parent, false)
        return DetailViewHolder(itemView)
    }

    override fun onBindViewHolder(holder: DetailViewHolder, position: Int) {
        val currentDetail = details[position]

        // El adaptador ya no busca datos, solo los muestra
        holder.quantityTextView.text = "${currentDetail.quantity}x"
        holder.productNameTextView.text = currentDetail.productName
        holder.priceTextView.text = "$${String.format("%.2f", currentDetail.unitPrice)}"
    }

    override fun getItemCount() = details.size

    class DetailViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val quantityTextView: TextView = itemView.findViewById(R.id.quantityTextView)
        val productNameTextView: TextView = itemView.findViewById(R.id.productNameTextView)
        val priceTextView: TextView = itemView.findViewById(R.id.priceTextView)
    }
}