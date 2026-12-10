package com.example.app_tienda_conveniencia

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import kotlinx.coroutines.launch

class InventoryFragment : Fragment() {

    private lateinit var inventoryAdapter: InventoryAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_inventory, container, false)

        val recyclerView = view.findViewById<RecyclerView>(R.id.inventoryRecyclerView)
        val fab = view.findViewById<FloatingActionButton>(R.id.addProductFab)
        emptyViewRef = view.findViewById(R.id.emptyView)
        val searchEditText = view.findViewById<com.google.android.material.textfield.TextInputEditText>(R.id.inventorySearchEditText)

        // CORRECCIÓN FINAL Y DEFINITIVA: Usar los nombres de parámetros CORRECTOS del constructor
        inventoryAdapter = InventoryAdapter(
            mutableListOf<Product>(),
            onEditClick = { product ->
                val intent = Intent(activity, AddEditProductActivity::class.java).apply {
                    putExtra("PRODUCT_ID", product.id_producto)
                }
                startActivity(intent)
            },
            onDeleteClick = { product ->
                val productId = product.id_producto
                if (productId != null) {
                    AlertDialog.Builder(requireContext())
                        .setTitle("Eliminar Producto")
                        .setMessage("¿Deseas eliminar '${product.nombre}' del inventario?")
                        .setPositiveButton("Eliminar") { _, _ ->
                            lifecycleScope.launch {
                                val deleted = InventoryManager.deleteOrDeactivateProduct(productId)
                                val msg = if (deleted) {
                                    "Producto eliminado del inventario"
                                } else {
                                    "No se pudo eliminar el producto"
                                }
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            }
                        }
                        .setNegativeButton("Cancelar", null)
                        .show()
                }
            }
        )

        recyclerView.layoutManager = LinearLayoutManager(context)
        recyclerView.adapter = inventoryAdapter
        inventoryAdapter.setCanManageProducts(SessionManager.isAdmin)

        if (SessionManager.isAdmin) {
            fab.visibility = View.VISIBLE
            fab.setOnClickListener {
                val intent = Intent(activity, AddEditProductActivity::class.java)
                startActivity(intent)
            }
        } else {
            fab.visibility = View.GONE
        }

        searchEditText.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                currentSearchQuery = s?.toString()?.trim().orEmpty()
                applyInventoryFilter()
            }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })

        observeInventory()

        return view
    }

    override fun onResume() {
        super.onResume()
        lifecycleScope.launch {
            InventoryManager.refreshProducts()
        }
    }

    private var allProducts: List<Product> = emptyList()
    private var currentSearchQuery: String = ""
    private var emptyViewRef: View? = null

    private fun observeInventory() {
        InventoryManager.productList.observe(viewLifecycleOwner) { products ->
            allProducts = products
            applyInventoryFilter()
        }
    }

    private fun applyInventoryFilter() {
        val filtered = if (currentSearchQuery.isBlank()) {
            allProducts
        } else {
            allProducts.filter {
                it.nombre.contains(currentSearchQuery, ignoreCase = true) ||
                    (it.descripcion?.contains(currentSearchQuery, ignoreCase = true) == true)
            }
        }
        inventoryAdapter.updateProducts(filtered)
        emptyViewRef?.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
    }
}