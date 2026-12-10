package com.example.app_tienda_conveniencia

import android.content.Intent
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

class ReturnHistoryActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var emptyView: TextView
    private lateinit var returnAdapter: ReturnRequestAdapter
    private lateinit var swipeRefreshLayout: SwipeRefreshLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_return_history)

        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.title = "Mis Devoluciones"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { onBackPressedDispatcher.onBackPressed() }

        recyclerView = findViewById(R.id.returnHistoryRecyclerView)
        emptyView = findViewById(R.id.emptyView)
        swipeRefreshLayout = findViewById(R.id.swipeRefreshLayout)

        setupRecyclerView()
        setupSwipeToRefresh()
        observeReturnList()
    }

    override fun onResume() {
        super.onResume()
        refreshReturnList()
    }

    private fun setupSwipeToRefresh() {
        swipeRefreshLayout.setOnRefreshListener {
            refreshReturnList()
        }
    }

    private fun refreshReturnList() {
        val currentClient = SessionManager.currentClient.value
        if (currentClient != null) {
            swipeRefreshLayout.isRefreshing = true
            lifecycleScope.launch {
                ReturnManager.refreshReturnsForCustomer(currentClient.id_usuario ?: 0)
            }
        } else {
            handleEmptyState(true)
            swipeRefreshLayout.isRefreshing = false
        }
    }

    private fun setupRecyclerView() {
        returnAdapter = ReturnRequestAdapter(mutableListOf()) { returnId ->
            val intent = Intent(this, ReturnDetailActivity::class.java).apply {
                putExtra("RETURN_ID", returnId)
            }
            startActivity(intent)
        }
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = returnAdapter
    }

    private fun observeReturnList() {
        ReturnManager.returnList.observe(this) { userReturns ->
            returnAdapter.updateReturns(userReturns)
            handleEmptyState(userReturns.isEmpty())
            // Detener la animación de carga una vez que los datos se han actualizado.
            if (swipeRefreshLayout.isRefreshing) {
                swipeRefreshLayout.isRefreshing = false
            }
        }
    }

    private fun handleEmptyState(isEmpty: Boolean) {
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