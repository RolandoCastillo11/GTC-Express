package com.example.app_tienda_conveniencia

import android.content.Intent
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// El constructor ahora es más simple
class OrderAdapter(private var orderList: MutableList<Venta>) : RecyclerView.Adapter<OrderAdapter.OrderViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): OrderViewHolder {
        val itemView = LayoutInflater.from(parent.context).inflate(R.layout.item_order, parent, false)
        return OrderViewHolder(itemView)
    }

    override fun onBindViewHolder(holder: OrderViewHolder, position: Int) {
        val currentItem = orderList[position]

        val customerName = currentItem.clienteNombre ?: "Cliente no encontrado"

        holder.orderIdTextView.text = "Pedido #${currentItem.id_venta}"
        holder.customerInfoTextView.text = "Cliente: $customerName"
        holder.orderDateTextView.text = "Fecha: ${formatDate(currentItem.fecha)}"
        holder.orderTotalTextView.text = "Total: $${String.format("%.2f", currentItem.total)}"
        holder.orderStatusTextView.text = currentItem.estado
        StatusStyleHelper.applyStatusPill(holder.orderStatusTextView, currentItem.estado)

        holder.itemView.setOnClickListener {
            val intent = Intent(holder.itemView.context, OrderDetailActivity::class.java).apply {
                putExtra("ORDER_ID", currentItem.id_venta)
                // El rol se determina en la actividad de destino
                putExtra("USER_ROLE", SessionManager.userRole)
            }
            holder.itemView.context.startActivity(intent)
        }
    }

    override fun getItemCount() = orderList.size

    fun updateOrders(orders: List<Venta>) {
        this.orderList.clear()
        this.orderList.addAll(orders)
        notifyDataSetChanged()
    }

    private fun formatDate(timestamp: String?): String {
        if (timestamp == null) return "Fecha desconocida"
        // Supabase manda strings ISO, pero por ahora intentemos parsear o mostrar crudo:
        return timestamp.substringBefore("T")
    }

    class OrderViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val orderIdTextView: TextView = itemView.findViewById(R.id.orderIdTextView)
        val orderStatusTextView: TextView = itemView.findViewById(R.id.orderStatusTextView)
        val customerInfoTextView: TextView = itemView.findViewById(R.id.customerInfoTextView)
        val orderDateTextView: TextView = itemView.findViewById(R.id.orderDateTextView)
        val orderTotalTextView: TextView = itemView.findViewById(R.id.orderTotalTextView)
    }
}