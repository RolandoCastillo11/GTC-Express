package com.example.app_tienda_conveniencia

import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.cardview.widget.CardView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class CartFragment : Fragment() {

    private lateinit var cartAdapter: CartAdapter
    private lateinit var recyclerView: RecyclerView
    private lateinit var emptyView: TextView
    private lateinit var freeShippingCard: CardView
    private lateinit var summaryCardView: CardView
    private lateinit var shippingInfoTextView: TextView
    private lateinit var freeShippingProgressBar: ProgressBar
    private lateinit var subtotalTextView: TextView
    private lateinit var taxTextView: TextView
    private lateinit var shippingTextView: TextView
    private lateinit var totalTextView: TextView

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_cart, container, false)

        recyclerView = view.findViewById(R.id.cartRecyclerView)
        emptyView = view.findViewById(R.id.emptyView)
        freeShippingCard = view.findViewById(R.id.freeShippingCard)
        summaryCardView = view.findViewById(R.id.summaryCardView)
        shippingInfoTextView = view.findViewById(R.id.shippingInfoTextView)
        freeShippingProgressBar = view.findViewById(R.id.freeShippingProgressBar)
        subtotalTextView = view.findViewById(R.id.subtotalTextView)
        taxTextView = view.findViewById(R.id.taxTextView)
        shippingTextView = view.findViewById(R.id.shippingTextView)
        totalTextView = view.findViewById(R.id.totalTextView)

        cartAdapter = CartAdapter(mutableListOf())
        recyclerView.layoutManager = LinearLayoutManager(context)
        recyclerView.adapter = cartAdapter

        val checkoutButton = view.findViewById<Button>(R.id.checkoutButton)
        checkoutButton.setOnClickListener {
            val cartItems = CartManager.cartItems.value ?: emptyList()
            if (cartItems.isNotEmpty()) {
                val subtotal = cartItems.sumOf { it.product.precio * it.quantity }

                val intent = Intent(activity, CheckoutActivity::class.java)
                intent.putExtra("SUBTOTAL_AMOUNT", subtotal)
                startActivity(intent)
            } else {
                Toast.makeText(context, R.string.cart_is_empty_message, Toast.LENGTH_SHORT).show()
            }
        }

        observeCart()

        return view
    }

    private fun observeCart() {
        CartManager.cartItems.observe(viewLifecycleOwner) { cartItems ->
            cartAdapter.updateCartItems(cartItems)
            updateSummary(cartItems)
            checkEmptyState(cartItems)
        }
    }

    private fun calculateShipping(subtotal: Double): Double {
        return when {
            subtotal >= 300.0 -> 0.00
            subtotal > 0 -> 30.00
            else -> 0.00
        }
    }

    private fun updateSummary(cartItems: List<CartItem>) {
        val subtotal = cartItems.sumOf { it.product.precio * it.quantity }
        val iva = subtotal * 0.16
        val shipping = calculateShipping(subtotal)
        val total = subtotal + iva + shipping

        subtotalTextView.text = "$${String.format("%.2f", subtotal)}"
        taxTextView.text = "$${String.format("%.2f", iva)}"
        shippingTextView.text = "$${String.format("%.2f", shipping)}"
        totalTextView.text = "$${String.format("%.2f", total)}"

        val ctx = context ?: return
        freeShippingProgressBar.progress = subtotal.toInt().coerceIn(0, 300)
        if (subtotal >= 300.0) {
            shippingInfoTextView.text = "¡Felicidades! Tienes Envío GRATIS"
            shippingInfoTextView.setTextColor(ContextCompat.getColor(ctx, R.color.emerald_dark))
            freeShippingProgressBar.progressTintList = ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.emerald_primary))
        } else {
            val falta = 300.0 - subtotal
            shippingInfoTextView.text = String.format("Te faltan $%.2f para Envío GRATIS", falta)
            shippingInfoTextView.setTextColor(ContextCompat.getColor(ctx, R.color.orange_dark))
            freeShippingProgressBar.progressTintList = ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.orange_accent))
        }
    }

    private fun checkEmptyState(cartItems: List<CartItem>) {
        if (cartItems.isEmpty()) {
            recyclerView.visibility = View.GONE
            freeShippingCard.visibility = View.GONE
            summaryCardView.visibility = View.GONE
            emptyView.visibility = View.VISIBLE
        } else {
            recyclerView.visibility = View.VISIBLE
            freeShippingCard.visibility = View.VISIBLE
            summaryCardView.visibility = View.VISIBLE
            emptyView.visibility = View.GONE
        }
    }
}
