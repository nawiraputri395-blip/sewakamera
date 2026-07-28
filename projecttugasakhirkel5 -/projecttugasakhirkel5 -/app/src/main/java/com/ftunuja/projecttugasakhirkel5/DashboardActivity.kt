package com.ftunuja.projecttugasakhirkel5

import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.drawerlayout.widget.DrawerLayout
import com.google.android.material.navigation.NavigationView
import androidx.core.view.GravityCompat
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.floatingactionbutton.FloatingActionButton

class DashboardActivity : AppCompatActivity() {

    private lateinit var tvTersediaDash: TextView
    private lateinit var tvDisewaDash: TextView
    private lateinit var tvCustCount: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_dashboard)

        // Inisialisasi semua data dari memori saat aplikasi dimulai
        CameraRepository.init(this)
        CustomerRepository.init(this)
        TransactionRepository.init(this)

        val dashboardRoot = findViewById<android.view.View>(R.id.dashboard_root)
        val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNavigation)
        val fabAdd = findViewById<FloatingActionButton>(R.id.fabAdd)
        val drawerLayout = findViewById<DrawerLayout>(R.id.drawerLayout)
        val navigationView = findViewById<NavigationView>(R.id.navigationView)
        val btnMenu = findViewById<android.view.View>(R.id.btnMenu)

        btnMenu.setOnClickListener {
            drawerLayout.openDrawer(GravityCompat.START)
        }

        navigationView.setNavigationItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> {
                    drawerLayout.closeDrawer(GravityCompat.START)
                    true
                }
                R.id.nav_cameras -> {
                    startActivity(Intent(this, CameraActivity::class.java))
                    drawerLayout.closeDrawer(GravityCompat.START)
                    true
                }
                R.id.nav_customers -> {
                    startActivity(Intent(this, CustomerActivity::class.java))
                    drawerLayout.closeDrawer(GravityCompat.START)
                    true
                }
                R.id.nav_transactions -> {
                    startActivity(Intent(this, TransactionActivity::class.java))
                    drawerLayout.closeDrawer(GravityCompat.START)
                    true
                }
                R.id.nav_reports -> {
                    startActivity(Intent(this, ReportActivity::class.java))
                    drawerLayout.closeDrawer(GravityCompat.START)
                    true
                }
                else -> false
            }
        }
        
        tvTersediaDash = findViewById(R.id.tvTersediaDash)
        tvDisewaDash = findViewById(R.id.tvDisewaDash)
        tvCustCount = findViewById(R.id.tvCustCount)

        fabAdd.setOnClickListener {
            startActivity(Intent(this, AddCameraActivity::class.java))
        }

        bottomNav.selectedItemId = R.id.nav_home
        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> true
                R.id.nav_cameras -> {
                    startActivity(Intent(this, CameraActivity::class.java))
                    true
                }
                R.id.nav_customers -> {
                    startActivity(Intent(this, CustomerActivity::class.java))
                    true
                }
                R.id.nav_transactions -> {
                    startActivity(Intent(this, TransactionActivity::class.java))
                    true
                }
                R.id.nav_reports -> {
                    startActivity(Intent(this, ReportActivity::class.java))
                    true
                }
                else -> false
            }
        }

        ViewCompat.setOnApplyWindowInsetsListener(dashboardRoot) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0)
            bottomNav.setPadding(0, 0, 0, systemBars.bottom)
            insets
        }
        
        updateDashboardStats()
    }

    override fun onResume() {
        super.onResume()
        updateDashboardStats()
    }

    private fun updateDashboardStats() {
        CameraRepository.init(this)
        CustomerRepository.init(this)
        TransactionRepository.init(this) // Memastikan status transaksi diperbarui otomatis
        tvTersediaDash.text = CameraRepository.getAvailableUnits().toString()
        
        // Total Booking Aktif harus berdasarkan jumlah transaksi yang statusnya "BERLANGSUNG"
        val activeBookings = TransactionRepository.getTransactions().count { 
            it.status.equals("BERLANGSUNG", ignoreCase = true) 
        }
        tvDisewaDash.text = activeBookings.toString()

        tvCustCount.text = CustomerRepository.getCustomers().size.toString()
    }
}