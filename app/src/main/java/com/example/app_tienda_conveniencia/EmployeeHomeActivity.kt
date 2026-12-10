package com.example.app_tienda_conveniencia

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.fragment.app.Fragment
import com.google.android.material.bottomnavigation.BottomNavigationView

class EmployeeHomeActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_employee_home)

        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)

        val bottomNav = findViewById<BottomNavigationView>(R.id.employee_bottom_navigation)
        bottomNav.setOnNavigationItemSelectedListener(navListener)

        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction().replace(R.id.employee_fragment_container, OrdersFragment()).commit()
            supportActionBar?.title = "Pedidos"
        }
    }

    private val navListener = BottomNavigationView.OnNavigationItemSelectedListener { item ->
        var selectedFragment: Fragment? = null
        var title = ""

        when (item.itemId) {
            R.id.navigation_orders -> {
                selectedFragment = OrdersFragment()
                title = "Pedidos"
            }
            R.id.navigation_inventory -> {
                selectedFragment = InventoryFragment()
                title = "Inventario"
            }
            R.id.navigation_returns -> {
                selectedFragment = ReturnsFragment()
                title = "Devoluciones"
            }
            R.id.navigation_profile -> {
                selectedFragment = ProfileFragment()
                title = "Perfil"
            }
        }

        if (selectedFragment != null) {
            supportFragmentManager.beginTransaction().replace(R.id.employee_fragment_container, selectedFragment).commit()
            supportActionBar?.title = title
        }

        true
    }
}