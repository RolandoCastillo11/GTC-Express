package com.example.app_tienda_conveniencia

import android.os.Bundle
import android.view.Menu
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SearchView
import androidx.appcompat.widget.Toolbar
import androidx.fragment.app.Fragment
import com.google.android.material.bottomnavigation.BottomNavigationView

class HomeActivity : AppCompatActivity() {

    private lateinit var bottomNav: BottomNavigationView
    private var productsFragment: ProductsFragment? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)

        bottomNav = findViewById(R.id.bottom_navigation)
        bottomNav.setOnNavigationItemSelectedListener(navListener)

        if (savedInstanceState == null) {
            productsFragment = ProductsFragment()
            supportFragmentManager.beginTransaction().replace(R.id.fragment_container, productsFragment!!).commit()
            supportActionBar?.title = "Productos"
        }

        setupCartBadge()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.home_toolbar_menu, menu)
        val searchItem = menu.findItem(R.id.action_search)
        val searchView = searchItem.actionView as SearchView

        searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                return false
            }

            override fun onQueryTextChange(newText: String?): Boolean {
                productsFragment?.filterProducts(newText.orEmpty())
                return true
            }
        })

        return true
    }

    override fun onResume() {
        super.onResume()
        if (!NetworkUtils.isNetworkAvailable(this)) {
            Toast.makeText(this, "Modo sin conexión. La información podría no estar actualizada.", Toast.LENGTH_LONG).show()
        }
    }

    private fun setupCartBadge() {
        CartManager.cartItems.observe(this) { cartItems ->
            val badge = bottomNav.getOrCreateBadge(R.id.navigation_cart)
            badge.isVisible = cartItems.isNotEmpty()
            badge.number = cartItems.sumOf { it.quantity }
        }
    }

    private val navListener = BottomNavigationView.OnNavigationItemSelectedListener { item ->
        var selectedFragment: Fragment? = null
        var title = ""

        when (item.itemId) {
            R.id.navigation_products -> {
                if (productsFragment == null) productsFragment = ProductsFragment()
                selectedFragment = productsFragment
                title = "Productos"
            }
            R.id.navigation_cart -> {
                selectedFragment = CartFragment()
                title = "Carrito"
            }
            R.id.navigation_profile -> {
                selectedFragment = ProfileFragment()
                title = "Perfil"
            }
        }

        if (selectedFragment != null) {
            supportFragmentManager.beginTransaction().replace(R.id.fragment_container, selectedFragment).commit()
            supportActionBar?.title = title
        }

        true
    }
}