package com.example.app_tienda_conveniencia

import android.os.Bundle
import android.text.InputFilter
import android.view.MenuItem
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.lifecycle.lifecycleScope
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.launch

class AddEditProductActivity : AppCompatActivity() {

    private var existingProduct: Product? = null
    private lateinit var nameEditText: TextInputEditText
    private lateinit var descriptionEditText: TextInputEditText
    private lateinit var priceEditText: TextInputEditText
    private lateinit var stockEditText: TextInputEditText
    private lateinit var imageUrlEditText: TextInputEditText
    private lateinit var categoryEditText: TextInputEditText

    private val categories = listOf(
        1 to "1 - Bebidas",
        2 to "2 - Botanas",
        3 to "3 - Lácteos",
        4 to "4 - Abarrotes",
        5 to "5 - Higiene y Limpieza"
    )
    private var selectedCategoryId = 1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_edit_product)

        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { onBackPressedDispatcher.onBackPressed() }

        nameEditText = findViewById(R.id.productNameEditText)
        descriptionEditText = findViewById(R.id.productDescriptionEditText)
        priceEditText = findViewById(R.id.productPriceEditText)
        stockEditText = findViewById(R.id.productStockEditText)
        imageUrlEditText = findViewById(R.id.productImageUrlEditText)
        categoryEditText = findViewById(R.id.productCategoryEditText)
        val saveButton = findViewById<Button>(R.id.saveProductButton)

        categoryEditText.setText(labelForCategory(selectedCategoryId))
        categoryEditText.setOnClickListener { showCategoryPickerDialog() }

        // --- FILTROS DE SEGURIDAD AÑADIDOS ---
        val nameFilter = InputFilter { source, _, _, _, _, _ ->
            source.filter { it.isLetterOrDigit() || it.isWhitespace() || it in "-&.'#" }
        }
        nameEditText.filters = nameEditText.filters + nameFilter

        val descFilter = InputFilter { source, _, _, _, _, _ ->
            source.filter { it.isLetterOrDigit() || it.isWhitespace() || it in ".,:;()!?-&'\"$%" }
        }
        descriptionEditText.filters = descriptionEditText.filters + descFilter

        val productId = intent.getIntExtra("PRODUCT_ID", -1)
        if (productId != -1) {
            supportActionBar?.title = "Editar Producto"
            observeProduct(productId)
        } else {
            supportActionBar?.title = "Añadir Producto"
        }

        saveButton.setOnClickListener {
            saveProduct()
        }
    }

    private fun labelForCategory(categoryId: Int): String {
        return categories.find { it.first == categoryId }?.second ?: "$categoryId - General"
    }

    private fun showCategoryPickerDialog() {
        val labels = categories.map { it.second }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Seleccionar Categoría")
            .setItems(labels) { _, which ->
                selectedCategoryId = categories[which].first
                categoryEditText.setText(categories[which].second)
            }
            .show()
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
                if (existingProduct == null) {
                    existingProduct = product
                    updateUiWithProductData(product)
                }
            }
        }
    }

    private fun updateUiWithProductData(product: Product) {
        nameEditText.setText(product.nombre)
        descriptionEditText.setText(product.descripcion)
        priceEditText.setText(product.precio.toString())
        stockEditText.setText(product.stock.toString())
        imageUrlEditText.setText(product.imagen_url)
        selectedCategoryId = product.id_categoria ?: 1
        categoryEditText.setText(labelForCategory(selectedCategoryId))
    }

    private fun saveProduct() {
        val name = nameEditText.text.toString().trim()
        val description = descriptionEditText.text.toString().trim()
        val price = priceEditText.text.toString().toDoubleOrNull() ?: 0.0
        val stock = stockEditText.text.toString().toIntOrNull() ?: 0
        val imageUrl = imageUrlEditText.text.toString().trim()
        val categoryId = selectedCategoryId

        if (name.isBlank()) {
            Toast.makeText(this, "El nombre del producto no puede estar vacío", Toast.LENGTH_SHORT).show()
            return
        }

        val productToSave = Product(
            id_producto = existingProduct?.id_producto,
            nombre = name,
            descripcion = description,
            precio = price,
            id_categoria = categoryId,
            stock = stock,
            imagen_url = imageUrl,
            activo = true
        )

        lifecycleScope.launch {
            val success: Boolean
            if (existingProduct != null) {
                success = InventoryManager.updateProduct(productToSave)
                if (success) {
                    Toast.makeText(this@AddEditProductActivity, "Producto actualizado", Toast.LENGTH_SHORT).show()
                    finish()
                } else {
                    Toast.makeText(this@AddEditProductActivity, "Error al actualizar el producto", Toast.LENGTH_SHORT).show()
                }
            } else {
                success = InventoryManager.addProduct(productToSave)
                if (success) {
                    Toast.makeText(this@AddEditProductActivity, "Producto añadido", Toast.LENGTH_SHORT).show()
                    finish()
                } else {
                    Toast.makeText(this@AddEditProductActivity, "Error al añadir el producto", Toast.LENGTH_SHORT).show()
                }
            }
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
