package com.example.app_tienda_conveniencia

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.google.android.material.chip.ChipGroup
import kotlinx.coroutines.launch

class ProductsFragment : Fragment() {

    private lateinit var productAdapter: ProductAdapter
    private lateinit var swipeRefreshLayout: SwipeRefreshLayout
    private lateinit var emptyView: TextView
    private val allProducts = mutableListOf<Product>()
    private var selectedCategoryId: Int? = null
    private var currentSearchQuery: String = ""

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_products, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val recyclerView = view.findViewById<RecyclerView>(R.id.productsRecyclerView)
        swipeRefreshLayout = view.findViewById(R.id.swipeRefreshLayout)
        emptyView = view.findViewById(R.id.emptyView)
        val categoryChipGroup = view.findViewById<ChipGroup>(R.id.categoryChipGroup)

        recyclerView.layoutManager = GridLayoutManager(context, 2)
        productAdapter = ProductAdapter(mutableListOf())
        recyclerView.adapter = productAdapter

        categoryChipGroup.setOnCheckedStateChangeListener { _, checkedIds ->
            val checkedId = checkedIds.firstOrNull()
            selectedCategoryId = when (checkedId) {
                R.id.chipDrinks -> 1
                R.id.chipSnacks -> 2
                R.id.chipDairy -> 3
                R.id.chipGrocery -> 4
                R.id.chipHygiene -> 5
                else -> null
            }
            applyFilters()
        }

        observeProducts()
        setupSwipeToRefresh()
    }

    override fun onResume() {
        super.onResume()
        swipeRefreshLayout.isRefreshing = true
        lifecycleScope.launch {
            InventoryManager.refreshProducts()
        }
    }

    private fun setupSwipeToRefresh() {
        swipeRefreshLayout.setOnRefreshListener {
            lifecycleScope.launch {
                InventoryManager.refreshProducts()
            }
        }
    }

    private fun observeProducts() {
        InventoryManager.productList.observe(viewLifecycleOwner) { products ->
            allProducts.clear()
            allProducts.addAll(products)
            applyFilters()

            if (swipeRefreshLayout.isRefreshing) {
                swipeRefreshLayout.isRefreshing = false
            }
        }
    }

    fun filterProducts(query: String) {
        currentSearchQuery = query
        if (::productAdapter.isInitialized) {
            applyFilters()
        }
    }

    private fun applyFilters() {
        val filtered = allProducts.filter { product ->
            val inStockAndActive = product.activo && product.stock > 0
            val matchesCategory = selectedCategoryId == null || product.id_categoria == selectedCategoryId
            val matchesQuery = currentSearchQuery.isBlank() ||
                product.nombre.contains(currentSearchQuery, ignoreCase = true)
            inStockAndActive && matchesCategory && matchesQuery
        }
        productAdapter.updateProducts(filtered)
        emptyView.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
    }
}
