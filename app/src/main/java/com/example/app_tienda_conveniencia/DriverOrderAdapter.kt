package com.example.app_tienda_conveniencia

import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class DriverOrderAdapter(
    private var orders: List<Venta>
) : RecyclerView.Adapter<DriverOrderAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val orderIdTextView: TextView = view.findViewById(R.id.deliveryOrderIdTextView)
        val statusTextView: TextView = view.findViewById(R.id.deliveryStatusTextView)
        val customerTextView: TextView = view.findViewById(R.id.deliveryCustomerTextView)
        val addressTextView: TextView = view.findViewById(R.id.deliveryAddressTextView)
        val totalTextView: TextView = view.findViewById(R.id.deliveryTotalTextView)
        val viewRouteButton: Button = view.findViewById(R.id.viewRouteButton)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_driver_delivery, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val order = orders[position]
        holder.orderIdTextView.text = "Pedido #${order.id_venta ?: "-"}"
        holder.statusTextView.text = order.estado
        StatusStyleHelper.applyStatusPill(holder.statusTextView, order.estado)
        holder.customerTextView.text = "Cliente: ${order.clienteNombre ?: "No especificado"}"
        holder.addressTextView.text = "Dirección: ${AddressUtils.stripCoords(order.clienteDireccion).ifBlank { "Sin dirección" }}"
        val paymentMethod = order.metodoPago
            ?: AddressUtils.extractPaymentMethod(order.clienteDireccion)
            ?: "Efectivo"
        holder.totalTextView.text = "Total: $${String.format("%.2f", order.total)} • Pago: $paymentMethod"

        holder.viewRouteButton.setOnClickListener {
            val ctx = holder.itemView.context
            val intent = Intent(ctx, DeliveryTrackingActivity::class.java).apply {
                putExtra(DeliveryTrackingActivity.EXTRA_ORDER_ID, order.id_venta ?: -1)
                putExtra(DeliveryTrackingActivity.EXTRA_MODE, DeliveryTrackingActivity.MODE_DRIVER)
            }
            ctx.startActivity(intent)
        }
    }

    override fun getItemCount(): Int = orders.size

    fun updateOrders(newOrders: List<Venta>) {
        orders = newOrders
        notifyDataSetChanged()
    }
}
