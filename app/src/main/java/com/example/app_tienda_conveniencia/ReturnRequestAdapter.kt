package com.example.app_tienda_conveniencia

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ReturnRequestAdapter(
    private var returnList: MutableList<Devolucion>,
    private val onItemClick: (Int) -> Unit
) : RecyclerView.Adapter<ReturnRequestAdapter.ReturnRequestViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ReturnRequestViewHolder {
        val itemView = LayoutInflater.from(parent.context).inflate(R.layout.item_return_request, parent, false)
        return ReturnRequestViewHolder(itemView)
    }

    override fun onBindViewHolder(holder: ReturnRequestViewHolder, position: Int) {
        val currentItem = returnList[position]

        holder.returnIdTextView.text = "Devolución #${currentItem.id_devolucion}"
        holder.orderIdTextView.text = "Pedido Original: #${currentItem.id_venta}"
        holder.returnDateTextView.text = "Fecha: ${formatDate(currentItem.fecha)}"
        holder.returnStatusTextView.text = currentItem.estado

        // Cambiar el fondo del TextView de estado
        val statusBackground = when (currentItem.estado) {
            "SOLICITADA" -> R.drawable.status_background_pending
            "APROBADA" -> R.drawable.status_background_approved // Necesitaremos crear este drawable
            "RECHAZADA" -> R.drawable.status_background_rejected // y este también
            else -> R.drawable.status_background_default
        }
        holder.returnStatusTextView.setBackgroundResource(statusBackground)

        holder.itemView.setOnClickListener {
            onItemClick(currentItem.id_devolucion!!)
        }
    }

    override fun getItemCount() = returnList.size

    fun updateReturns(returns: List<Devolucion>) {
        this.returnList.clear()
        this.returnList.addAll(returns)
        notifyDataSetChanged()
    }

    private fun formatDate(timestamp: String?): String {
        if (timestamp == null) return "Fecha desconocida"
        return timestamp.substringBefore("T")
    }

    class ReturnRequestViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val returnIdTextView: TextView = itemView.findViewById(R.id.returnIdTextView)
        val returnStatusTextView: TextView = itemView.findViewById(R.id.returnStatusTextView)
        val orderIdTextView: TextView = itemView.findViewById(R.id.orderIdTextView)
        val returnDateTextView: TextView = itemView.findViewById(R.id.returnDateTextView)
    }
}