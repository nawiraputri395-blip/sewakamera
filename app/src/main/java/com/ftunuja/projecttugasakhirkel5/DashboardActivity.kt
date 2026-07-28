package com.ftunuja.projecttugasakhirkel5

import android.content.Intent
import android.os.Build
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
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import java.util.concurrent.TimeUnit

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

        setupReminderScheduler()
        checkNotificationPermission()
        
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
        CameraRepository.fetchCamerasFromApi(this) {
            tvTersediaDash.text = CameraRepository.getAvailableUnits().toString()
        }
        
        CustomerRepository.fetchCustomersFromApi(this) {
            tvCustCount.text = it.size.toString()
        }
        
        TransactionRepository.fetchTransactionsFromApi(this) { transactions ->
            val activeBookings = transactions.count { 
                val status = it.status?.uppercase()?.trim() ?: ""
                status == "BERLANGSUNG" || status == "PROSES"
            }
            tvDisewaDash.text = activeBookings.toString()
        }
        
        tvTersediaDash.text = CameraRepository.getAvailableUnits().toString()
        
        // Menghitung Booking Aktif dari jumlah transaksi yang statusnya "BERLANGSUNG" atau "PROSES"
        val activeBookings = TransactionRepository.getTransactions().count { 
            val status = it.status?.uppercase()?.trim() ?: ""
            status == "BERLANGSUNG" || status == "PROSES"
        }
        tvDisewaDash.text = activeBookings.toString()

        tvCustCount.text = CustomerRepository.getCustomers().size.toString()
    }

    private fun setupReminderScheduler() {
        // Pemicu sekali jalan (Immediate)
        val immediateRequest = androidx.work.OneTimeWorkRequestBuilder<ReminderWorker>()
            .build()
        WorkManager.getInstance(this).enqueue(immediateRequest)

        // Penjadwalan rutin (Periodic)
        val periodicRequest = PeriodicWorkRequestBuilder<ReminderWorker>(1, TimeUnit.HOURS)
            .build()
        
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "RentalReminderWork",
            ExistingPeriodicWorkPolicy.KEEP,
            periodicRequest
        )
    }

    private fun checkNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != 
                android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 101)
            }
        }
    }
}