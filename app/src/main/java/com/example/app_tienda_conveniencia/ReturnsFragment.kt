package com.example.app_tienda_conveniencia

import android.content.Intent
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
import kotlinx.coroutines.launch

class ReturnsFragment : Fragment() {

    private lateinit var returnRequestAdapter: ReturnRequestAdapter
    private lateinit var recyclerView: RecyclerView
    private lateinit var emptyView: TextView
    private lateinit var swipeRefreshLayout: SwipeRefreshLayout

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_returns, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        recyclerView = view.findViewById(R.id.returnsRecyclerView)
        emptyView = view.findViewById(R.id.emptyView)
        swipeRefreshLayout = view.findViewById(R.id.swipeRefreshLayout)

        setupRecyclerView()
        setupStatusChips(view)
        setupSwipeToRefresh()
        observeReturns()
    }

    override fun onResume() {
        super.onResume()
        refreshReturns()
    }

    private fun setupSwipeToRefresh() {
        swipeRefreshLayout.setOnRefreshListener {
            refreshReturns()
        }
    }

    private fun refreshReturns() {
        swipeRefreshLayout.isRefreshing = true
        lifecycleScope.launch {
            ReturnManager.refreshAllReturns()
        }
    }

    private fun setupRecyclerView() {
        returnRequestAdapter = ReturnRequestAdapter(mutableListOf()) { returnId ->
            val intent = Intent(activity, ReturnDetailActivity::class.java).apply {
                putExtra("RETURN_ID", returnId)
            }
            startActivity(intent)
        }
        recyclerView.layoutManager = LinearLayoutManager(context)
        recyclerView.adapter = returnRequestAdapter
    }

    private var currentStatusFilter: String = "SOLICITADA"

    private fun setupStatusChips(view: View) {
        val chipGroup = view.findViewById<com.google.android.material.chip.ChipGroup>(R.id.returnStatusChipGroup)
        chipGroup.setOnCheckedStateChangeListener { _, checkedIds ->
            currentStatusFilter = when (checkedIds.firstOrNull()) {
                R.id.chipReturnApproved -> "APROBADA"
                R.id.chipReturnRejected -> "RECHAZADA"
                R.id.chipReturnAll -> "ALL"
                else -> "SOLICITADA"
            }
            applyReturnFilter()
        }
    }

    private fun applyReturnFilter() {
        val allReturns = ReturnManager.returnList.value.orEmpty()
        val filtered = if (currentStatusFilter == "ALL") {
            allReturns
        } else {
            allReturns.filter { it.estado.equals(currentStatusFilter, ignoreCase = true) }
        }
        returnRequestAdapter.updateReturns(filtered)
        checkEmptyState(filtered)
    }

    private fun observeReturns() {
        ReturnManager.returnList.observe(viewLifecycleOwner) { _ ->
            applyReturnFilter()

            if (swipeRefreshLayout.isRefreshing) {
                swipeRefreshLayout.isRefreshing = false
            }
        }
    }

    private fun checkEmptyState(returns: List<Devolucion>) {
        if (returns.isEmpty()) {
            recyclerView.visibility = View.GONE
            emptyView.visibility = View.VISIBLE
        } else {
            recyclerView.visibility = View.VISIBLE
            emptyView.visibility = View.GONE
        }
    }
}