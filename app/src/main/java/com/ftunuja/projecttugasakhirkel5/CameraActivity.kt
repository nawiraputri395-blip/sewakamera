package com.ftunuja.projecttugasakhirkel5

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.EditText
import android.widget.TextView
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
import com.google.android.material.floatingactionbutton.FloatingActionButton

class CameraActivity : AppCompatActivity() {

    private lateinit var rvCameras: RecyclerView
    private lateinit var adapter: CameraAdapter
    private lateinit var tvTotalUnit: TextView
    private lateinit var tvTotalAvailable: TextView
    private lateinit var etSearch: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_cameras)

        CameraRepository.init(this)
        TransactionRepository.init(this)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.toolbar)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(0, systemBars.top, 0, 0)
            insets
        }

        // Inisialisasi View
        tvTotalUnit = findViewById(R.id.tvTotalUnit)
        tvTotalAvailable = findViewById(R.id.tvTotalAvailable)
        etSearch = findViewById(R.id.etSearch)
        rvCameras = findViewById(R.id.rvCameras)
        rvCameras.layoutManager = LinearLayoutManager(this)
        
        setupSearch()
        updateList()

        findViewById<FloatingActionButton>(R.id.fabAdd).setOnClickListener {
            startActivity(Intent(this, AddCameraActivity::class.java))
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
                    drawerLayout.closeDrawer(GravityCompat.START)
                    true
                }
                R.id.nav_customers -> {
                    startActivity(Intent(this, CustomerActivity::class.java))
                    finish()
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
        val allCameras = CameraRepository.getCameras()
        val filteredList = if (query.isEmpty()) {
            allCameras
        } else {
            allCameras.filter { 
                it.merk?.contains(query, ignoreCase = true) == true || it.tipe?.contains(query, ignoreCase = true) == true
            }
        }

        adapter = CameraAdapter(
            filteredList.toMutableList(),
            onDelete = { camera -> showDeleteDialog(camera) },
            onEdit = { camera -> openEditPage(camera) }
        )
        rvCameras.adapter = adapter
        
        // Update Ringkasan Angka
        tvTotalUnit.text = CameraRepository.getTotalUnits().toString()
        tvTotalAvailable.text = CameraRepository.getAvailableUnits().toString()
    }

    private fun showDeleteDialog(camera: Camera) {
        AlertDialog.Builder(this)
            .setTitle("Hapus Unit")
            .setMessage("Apakah Anda yakin ingin menghapus ${camera.merk}?")
            .setPositiveButton("Hapus") { _, _ ->
                CameraRepository.deleteCamera(this, camera)
                updateList(etSearch.text.toString())
                Toast.makeText(this, "Unit berhasil dihapus", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun openEditPage(camera: Camera) {
        val intent = Intent(this, AddCameraActivity::class.java)
        intent.putExtra("IS_EDIT", true)
        intent.putExtra("OLD_ID", camera.id)
        intent.putExtra("OLD_MERK", camera.merk)
        intent.putExtra("OLD_TIPE", camera.tipe)
        intent.putExtra("OLD_HARGA", camera.harga)
        intent.putExtra("OLD_STOK", camera.stok)
        intent.putExtra("OLD_STATUS", camera.status)
        startActivity(intent)
    }

    override fun onResume() {
        super.onResume()
        // Ambil data terbaru dari API PHP saat halaman dibuka
        CameraRepository.fetchCamerasFromApi(this) {
            updateList(etSearch.text.toString())
        }
        updateList(etSearch.text.toString())
    }

    private fun setupBottomNavigation() {
        val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNavigation)
        bottomNav.selectedItemId = R.id.nav_cameras
        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> {
                    startActivity(Intent(this, DashboardActivity::class.java))
                    finish()
                    true
                }
                R.id.nav_cameras -> true
                R.id.nav_customers -> {
                    startActivity(Intent(this, CustomerActivity::class.java))
                    finish()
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
}