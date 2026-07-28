package com.ftunuja.projecttugasakhirkel5

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import com.google.android.material.navigation.NavigationView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomnavigation.BottomNavigationView

class CustomerActivity : AppCompatActivity() {

    private lateinit var rvCustomers: RecyclerView
    private lateinit var adapter: CustomerAdapter
    private lateinit var etSearch: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_customers)

        CustomerRepository.init(this)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.toolbar)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(0, systemBars.top, 0, 0)
            insets
        }

        etSearch = findViewById(R.id.etSearch)
        rvCustomers = findViewById(R.id.rvCustomers)
        rvCustomers.layoutManager = LinearLayoutManager(this)

        setupSearch()
        updateList()

        findViewById<Button>(R.id.btnAddCustomer).setOnClickListener {
            startActivity(Intent(this, AddCustomerActivity::class.java))
        }

        setupBottomNavigation()
        setupDrawer()
    }

    private fun setupDrawer() {
        val drawerLayout = findViewById<DrawerLayout>(R.id.drawerLayout)
        val navigationView = findViewById<NavigationView>(R.id.navigationView)
        val btnMenu = findViewById<android.view.View>(R.id.btnMenu)

        btnMenu.setOnClickListener {
            drawerLayout.openDrawer(GravityCompat.START)
        }

        navigationView.setNavigationItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> {
                    startActivity(Intent(this, DashboardActivity::class.java))
                    finish()
                    true
                }
                R.id.nav_cameras -> {
                    startActivity(Intent(this, CameraActivity::class.java))
                    finish()
                    true
                }
                R.id.nav_customers -> {
                    drawerLayout.closeDrawer(GravityCompat.START)
                    true
                }
                R.id.nav_transactions -> {
                    startActivity(Intent(this, TransactionActivity::class.java))
                    finish()
                    true
                }
                R.id.nav_reports -> {
                    startActivity(Intent(this, ReportActivity::class.java))
                    finish()
                    true
                }
                else -> false
            }
        }
    }

    private fun setupSearch() {
        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                updateList(s.toString())
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun updateList(query: String = "") {
        val allCustomers = CustomerRepository.getCustomers()
        val filteredList = if (query.isEmpty()) {
            allCustomers
        } else {
            allCustomers.filter {
                (it.nama ?: "").contains(query, ignoreCase = true) || 
                (it.ktp ?: "").contains(query, ignoreCase = true) ||
                (it.alamat ?: "").contains(query, ignoreCase = true)
            }
        }

        adapter = CustomerAdapter(
            filteredList.toMutableList(),
            onDelete = { customer -> showDeleteDialog(customer) },
            onEdit = { customer -> openEditPage(customer) }
        )
        rvCustomers.adapter = adapter
    }

    private fun showDeleteDialog(customer: Customer) {
        AlertDialog.Builder(this)
            .setTitle("Hapus Pelanggan")
            .setMessage("Apakah Anda yakin ingin menghapus data ${customer.nama}?")
            .setPositiveButton("Hapus") { _, _ ->
                CustomerRepository.deleteCustomer(this, customer)
                updateList(etSearch.text.toString())
                Toast.makeText(this, "Data pelanggan dihapus", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun openEditPage(customer: Customer) {
        val intent = Intent(this, AddCustomerActivity::class.java)
        intent.putExtra("IS_EDIT", true)
        intent.putExtra("OLD_ID", customer.id)
        intent.putExtra("OLD_NAMA", customer.nama)
        intent.putExtra("OLD_TELP", customer.telepon)
        intent.putExtra("OLD_KTP", customer.ktp)
        intent.putExtra("OLD_ALAMAT", customer.alamat)
        startActivity(intent)
    }

    override fun onResume() {
        super.onResume()
        CustomerRepository.fetchCustomersFromApi(this) {
            updateList(etSearch.text.toString())
        }
        updateList(etSearch.text.toString())
    }

    private fun setupBottomNavigation() {
        val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNavigation)
        bottomNav.selectedItemId = R.id.nav_customers
        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> {
                    startActivity(Intent(this, DashboardActivity::class.java))
                    finish()
                    true
                }
                R.id.nav_cameras -> {
                    startActivity(Intent(this, CameraActivity::class.java))
                    finish()
                    true
                }
                R.id.nav_customers -> true
                R.id.nav_transactions -> {
                    startActivity(Intent(this, TransactionActivity::class.java))
                    finish()
                    true
                }
                R.id.nav_reports -> {
                    startActivity(Intent(this, ReportActivity::class.java))
                    finish()
                    true
                }
                else -> false
            }
        }
    }
}