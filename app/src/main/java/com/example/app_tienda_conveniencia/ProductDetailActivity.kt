package com.example.app_tienda_conveniencia

import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.appbar.MaterialToolbar
import kotlinx.coroutines.launch

class ProductDetailActivity : AppCompatActivity() {

    private var quantity = 1
    private var currentProduct: Product? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_product_detail)

        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { onBackPressedDispatcher.onBackPressed() }

        val productId = intent.getIntExtra("PRODUCT_ID", -1)
        if (productId == -1) {
            Toast.makeText(this, "Error al cargar el producto", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        observeProduct(productId)
    }

    override fun onResume() {
        super.onResume()
        lifecycleScope.launch {
            InventoryManager.refreshProducts()
        }
    }

    private fun observeProduct(productId: Int) {
        InventoryManager.productList.observe(this) { products ->
            products.find { it.id_producto == productId }?.let { product ->
                currentProduct = product
                updateUi(product)
            }
        }
    }

    private fun updateUi(product: Product) {
        supportActionBar?.title = product.nombre

        val productImageView = findViewById<ImageView>(R.id.productImageView)
        val detailCategoryTextView = findViewById<TextView>(R.id.detailCategoryTextView)
        val detailStockTextView = findViewById<TextView>(R.id.detailStockTextView)
        val productNameTextView = findViewById<TextView>(R.id.productNameTextView)
        val productDescriptionTextView = findViewById<TextView>(R.id.productDescriptionTextView)
        val productPriceTextView = findViewById<TextView>(R.id.productPriceTextView)
        val quantityTextView = findViewById<TextView>(R.id.quantityTextView)
        val addToCartButton = findViewById<Button>(R.id.addToCartButton)

        ProductImageHelper.loadProductImage(productImageView, product)

        detailCategoryTextView.text = when (product.id_categoria) {
            1 -> "Bebidas"
            2 -> "Botanas"
            3 -> "Lácteos"
            4 -> "Abarrotes"
            5 -> "Higiene"
            else -> "General"
        }

        if (product.stock <= 0) {
            detailStockTextView.text = "Agotado"
            detailStockTextView.setTextColor(Color.parseColor("#B91C1C"))
            detailStockTextView.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#FEE2E2"))
        } else if (product.stock <= 5) {
            detailStockTextView.text = "¡Últimas ${product.stock}!"
            detailStockTextView.setTextColor(Color.parseColor("#C2410C"))
            detailStockTextView.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#FFEDD5"))
        } else {
            detailStockTextView.text = "${product.stock} disponibles"
            detailStockTextView.setTextColor(Color.parseColor("#065F46"))
            detailStockTextView.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#D1FAE5"))
        }

        productNameTextView.text = product.nombre
        productDescriptionTextView.text = product.descripcion?.ifBlank { "Producto fresco disponible en GTC Express Tampico." }
            ?: "Producto disponible en GTC Express Tampico."
        productPriceTextView.text = String.format("$%.2f", product.precio)

        if (product.stock > 0) {
            findViewById<View>(R.id.quantitySelectorLayout).visibility = View.VISIBLE
            addToCartButton.isEnabled = true
            setupQuantityControls(product)
            updateQuantityDisplay(quantityTextView, addToCartButton, product)
        } else {
            findViewById<View>(R.id.quantitySelectorLayout).visibility = View.GONE
            addToCartButton.isEnabled = false
            addToCartButton.text = "AGOTADO"
        }
    }

    private fun setupQuantityControls(product: Product) {
        val decreaseButton = findViewById<Button>(R.id.decreaseButton)
        val increaseButton = findViewById<Button>(R.id.increaseButton)
        val quantityTextView = findViewById<TextView>(R.id.quantityTextView)
        val addToCartButton = findViewById<Button>(R.id.addToCartButton)

        increaseButton.setOnClickListener {
            if (quantity < product.stock) {
                quantity++
                updateQuantityDisplay(quantityTextView, addToCartButton, product)
            }
        }

        decreaseButton.setOnClickListener {
            if (quantity > 1) {
                quantity--
                updateQuantityDisplay(quantityTextView, addToCartButton, product)
            }
        }

        addToCartButton.setOnClickListener {
            val success = CartManager.addMultipleProducts(product, quantity)
            if (success) {
                Toast.makeText(this, "$quantity x '${product.nombre}' añadido al carrito", Toast.LENGTH_SHORT).show()
                finish()
            } else {
                Toast.makeText(this, "No hay suficiente stock", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun updateQuantityDisplay(quantityTextView: TextView, addToCartButton: Button, product: Product) {
        quantityTextView.text = quantity.toString()
        val total = product.precio * quantity
        addToCartButton.text = "Añadir $quantity al carrito ($${String.format("%.2f", total)})"
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            onBackPressedDispatcher.onBackPressed()
            return true
        }
        return super.onOptionsItemSelected(item)
    }
}
