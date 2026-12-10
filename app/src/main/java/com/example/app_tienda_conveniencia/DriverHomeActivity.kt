package com.example.app_tienda_conveniencia

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.fragment.app.Fragment
import com.google.android.material.bottomnavigation.BottomNavigationView

class DriverHomeActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_driver_home)

        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)

        val bottomNav = findViewById<BottomNavigationView>(R.id.driver_bottom_navigation)
        bottomNav.setOnItemSelectedListener { item ->
            var selectedFragment: Fragment? = null
            var title = ""

            when (item.itemId) {
                R.id.navigation_deliveries -> {
                    selectedFragment = DriverDeliveriesFragment()
                    title = "Entregas"
                }
                R.id.navigation_driver_profile -> {
                    selectedFragment = ProfileFragment()
                    title = "Perfil"
                }
            }

            if (selectedFragment != null) {
                supportFragmentManager.beginTransaction()
                    .replace(R.id.driver_fragment_container, selectedFragment)
                    .commit()
                supportActionBar?.title = title
            }
            true
        }

        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction()
                .replace(R.id.driver_fragment_container, DriverDeliveriesFragment())
                .commit()
            supportActionBar?.title = "Entregas"
        }
    }
}
