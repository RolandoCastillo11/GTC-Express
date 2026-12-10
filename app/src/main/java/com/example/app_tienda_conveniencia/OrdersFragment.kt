package com.example.app_tienda_conveniencia

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.google.android.material.chip.ChipGroup
import kotlinx.coroutines.launch

class OrdersFragment : Fragment() {

    private lateinit var orderAdapter: OrderAdapter
    private lateinit var emptyView: TextView
    private lateinit var swipeRefreshLayout: SwipeRefreshLayout
    private lateinit var salesSummaryTextView: TextView
    private lateinit var lowStockAlertTextView: TextView
    private lateinit var orderStatusChipGroup: ChipGroup
    private var allOrders: List<Venta> = emptyList()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_orders, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val recyclerView = view.findViewById<RecyclerView>(R.id.ordersRecyclerView)
        emptyView = view.findViewById(R.id.emptyView)
        swipeRefreshLayout = view.findViewById(R.id.swipeRefreshLayout)
        salesSummaryTextView = view.findViewById(R.id.salesSummaryTextView)
        lowStockAlertTextView = view.findViewById(R.id.lowStockAlertTextView)
        orderStatusChipGroup = view.findViewById(R.id.orderStatusChipGroup)

        recyclerView.layoutManager = LinearLayoutManager(context)
        orderAdapter = OrderAdapter(mutableListOf())
        recyclerView.adapter = orderAdapter

        orderStatusChipGroup.setOnCheckedStateChangeListener { _, _ ->
            applyOrderFilter()
        }

        setupSwipeToRefresh()
        observeOrdersAndInventory()
    }

    override fun onResume() {
        super.onResume()
        refreshOrders()
    }

    private fun setupSwipeToRefresh() {
        swipeRefreshLayout.setOnRefreshListener {
            refreshOrders()
        }
    }

    private fun refreshOrders() {
        swipeRefreshLayout.isRefreshing = true
        lifecycleScope.launch {
            OrderManager.refreshOrders()
            InventoryManager.refreshProducts()
        }
    }

    private fun observeOrdersAndInventory() {
        OrderManager.orderList.observe(viewLifecycleOwner) { orders ->
            allOrders = orders
            updateSalesSummary(orders)
            applyOrderFilter()

            if (swipeRefreshLayout.isRefreshing) {
                swipeRefreshLayout.isRefreshing = false
            }
        }

        InventoryManager.productList.observe(viewLifecycleOwner) { products ->
            val lowStock = products.filter { it.activo && it.stock <= 5 }
            if (lowStock.isEmpty()) {
                lowStockAlertTextView.text = "Inventario saludable (sin productos con stock bajo)"
                lowStockAlertTextView.setTextColor(Color.parseColor("#2E7D32"))
            } else {
                val names = lowStock.take(3).joinToString(", ") { "${it.nombre} (${it.stock})" }
                val extra = if (lowStock.size > 3) " +${lowStock.size - 3} más" else ""
                lowStockAlertTextView.text = "Stock bajo (${lowStock.size}): $names$extra"
                lowStockAlertTextView.setTextColor(Color.parseColor("#D32F2F"))
            }
        }
    }

    private fun updateSalesSummary(orders: List<Venta>) {
        val validOrders = orders.filter { !it.estado.equals("Cancelado", ignoreCase = true) }
        val totalSales = validOrders.sumOf { it.total }
        val activeCount = orders.count {
            it.estado.equals("Pendiente", ignoreCase = true) ||
                it.estado.equals("En Camino", ignoreCase = true) ||
                it.estado.equals("Enviado", ignoreCase = true)
        }
        salesSummaryTextView.text = String.format(
            "Ventas acumuladas: $%.2f • Pedidos activos: %d • Total: %d",
            totalSales,
            activeCount,
            orders.size
        )
    }

    private fun applyOrderFilter() {
        val filtered = when (orderStatusChipGroup.checkedChipId) {
            R.id.chipOrderInTransit -> allOrders.filter {
                it.estado.equals("En Camino", ignoreCase = true) ||
                    it.estado.equals("Enviado", ignoreCase = true)
            }
            R.id.chipOrderDelivered -> allOrders.filter {
                it.estado.equals("Entregado", ignoreCase = true)
            }
            R.id.chipOrderCancelled -> allOrders.filter {
                it.estado.equals("Cancelado", ignoreCase = true)
            }
            R.id.chipOrderAll -> allOrders
            else -> allOrders.filter {
                it.estado.equals("Pendiente", ignoreCase = true)
            }
        }

        orderAdapter.updateOrders(filtered)
        emptyView.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
    }
}
