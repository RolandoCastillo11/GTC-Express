package com.example.app_tienda_conveniencia

import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import kotlinx.coroutines.launch

class OrderHistoryActivity : AppCompatActivity() {

    private lateinit var orderAdapter: OrderAdapter
    private lateinit var swipeRefreshLayout: SwipeRefreshLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_order_history)

        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.title = "Mis Pedidos"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { onBackPressedDispatcher.onBackPressed() }

        swipeRefreshLayout = findViewById(R.id.swipeRefreshLayout)
        val recyclerView = findViewById<RecyclerView>(R.id.orderHistoryRecyclerView)
        recyclerView.layoutManager = LinearLayoutManager(this)
        
        orderAdapter = OrderAdapter(mutableListOf())
        recyclerView.adapter = orderAdapter

        setupSwipeToRefresh()
        observeOrders()
    }

    override fun onResume() {
        super.onResume()
        refreshOrderList()
    }

    private fun setupSwipeToRefresh() {
        swipeRefreshLayout.setOnRefreshListener {
            refreshOrderList()
        }
    }

    private fun refreshOrderList() {
        val currentClient = SessionManager.currentClient.value
        if (currentClient != null) {
            swipeRefreshLayout.isRefreshing = true
            lifecycleScope.launch {
                OrderManager.refreshOrdersForCustomer(currentClient.id_usuario ?: 0)
            }
        } else {
            handleEmptyState(true)
            swipeRefreshLayout.isRefreshing = false
        }
    }

    private fun observeOrders() {
        OrderManager.orderList.observe(this) { orders ->
            orderAdapter.updateOrders(orders)
            handleEmptyState(orders.isEmpty())
            // Detener la animación de carga una vez que los datos se han actualizado.
            if (swipeRefreshLayout.isRefreshing) {
                swipeRefreshLayout.isRefreshing = false
            }
        }
    }

    private fun handleEmptyState(isEmpty: Boolean) {
        val recyclerView = findViewById<RecyclerView>(R.id.orderHistoryRecyclerView)
        val emptyView = findViewById<TextView>(R.id.emptyView)
        if (isEmpty) {
            recyclerView.visibility = View.GONE
            emptyView.visibility = View.VISIBLE
        } else {
            recyclerView.visibility = View.VISIBLE
            emptyView.visibility = View.GONE
        }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            onBackPressedDispatcher.onBackPressed()
            return true
        }
        return super.onOptionsItemSelected(item)
    }
}