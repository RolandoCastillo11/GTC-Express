package com.example.app_tienda_conveniencia

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

// Objeto simple que contiene solo los datos que necesitamos mostrar
data class ReturnableProductDisplay(
    val productName: String,
    val originalDetail: DetalleVenta
)

class ReturnProductAdapter(private val productList: List<ReturnableProductDisplay>) : RecyclerView.Adapter<ReturnProductAdapter.ReturnViewHolder>() {

    val selectedProducts = mutableSetOf<DetalleVenta>()

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ReturnViewHolder {
        val itemView = LayoutInflater.from(parent.context).inflate(R.layout.item_return_product, parent, false)
        return ReturnViewHolder(itemView)
    }

    override fun onBindViewHolder(holder: ReturnViewHolder, position: Int) {
        val currentItem = productList[position]

        // El adaptador ya no busca datos, solo los muestra
        holder.productNameTextView.text = currentItem.productName
        holder.quantityTextView.text = "Cant: ${currentItem.originalDetail.cantidad}"

        holder.productCheckBox.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                selectedProducts.add(currentItem.originalDetail)
            } else {
                selectedProducts.remove(currentItem.originalDetail)
            }
        }
    }

    override fun getItemCount() = productList.size

    class ReturnViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val productCheckBox: CheckBox = itemView.findViewById(R.id.productCheckBox)
        val productNameTextView: TextView = itemView.findViewById(R.id.productNameTextView)
        val quantityTextView: TextView = itemView.findViewById(R.id.quantityTextView)
    }
}