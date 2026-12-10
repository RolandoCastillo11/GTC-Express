package com.example.app_tienda_conveniencia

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

class DriverDeliveriesFragment : Fragment() {

    private lateinit var adapter: DriverOrderAdapter
    private lateinit var emptyView: TextView
    private lateinit var swipeRefreshLayout: SwipeRefreshLayout
    private lateinit var filterChips: ChipGroup
    private var allOrders: List<Venta> = emptyList()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_driver_deliveries, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val recyclerView = view.findViewById<RecyclerView>(R.id.deliveriesRecyclerView)
        emptyView = view.findViewById(R.id.emptyView)
        swipeRefreshLayout = view.findViewById(R.id.swipeRefreshLayout)
        filterChips = view.findViewById(R.id.deliveryFilterChips)

        recyclerView.layoutManager = LinearLayoutManager(context)
        adapter = DriverOrderAdapter(emptyList())
        recyclerView.adapter = adapter

        swipeRefreshLayout.setOnRefreshListener { refreshDeliveries() }

        filterChips.setOnCheckedStateChangeListener { _, _ ->
            applyFilter()
        }

        OrderManager.orderList.observe(viewLifecycleOwner) { orders ->
            allOrders = orders
            val toTakeCount = orders.count { it.estado == "Pendiente" || it.estado == "Enviado" }
            val inProgressCount = orders.count { it.estado == "En Camino" }
            val deliveredCount = orders.count { it.estado == "Entregado" }
            this@DriverDeliveriesFragment.view?.findViewById<TextView>(R.id.driverSummaryTextView)?.text =
                "Por tomar: $toTakeCount  •  En camino: $inProgressCount  •  Entregados: $deliveredCount"
            applyFilter()
            if (swipeRefreshLayout.isRefreshing) {
                swipeRefreshLayout.isRefreshing = false
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshDeliveries()
    }

    private fun refreshDeliveries() {
        swipeRefreshLayout.isRefreshing = true
        lifecycleScope.launch {
            OrderManager.refreshOrders()
        }
    }

    private fun applyFilter() {
        val currentDriverId = SessionManager.currentEmployee.value?.id_usuario
        val filtered = when (filterChips.checkedChipId) {
            R.id.chipInProgress -> allOrders.filter {
                it.estado.equals("En Camino", ignoreCase = true) &&
                    (currentDriverId == null || it.id_empleado == null || it.id_empleado == currentDriverId)
            }
            R.id.chipDelivered -> allOrders.filter {
                it.estado.equals("Entregado", ignoreCase = true)
            }
            else -> allOrders.filter {
                it.estado.equals("Pendiente", ignoreCase = true) ||
                    it.estado.equals("Enviado", ignoreCase = true)
            }
        }

        adapter.updateOrders(filtered)
        emptyView.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
    }
}
