package com.ftunuja.projecttugasakhirkel5

import android.os.Bundle
import android.widget.ArrayAdapter
import android.content.Intent
import android.widget.AutoCompleteTextView
import android.widget.Button
import android.widget.Toast
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import com.google.android.material.navigation.NavigationView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import com.google.android.material.textfield.TextInputEditText

class AddCameraActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_camera)

        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayShowTitleEnabled(false)
        
        toolbar.setNavigationOnClickListener { onBackPressed() }
        setupDrawer()

        val etMerk = findViewById<TextInputEditText>(R.id.etMerk)
        val etTipe = findViewById<TextInputEditText>(R.id.etTipe)
        val etHarga = findViewById<TextInputEditText>(R.id.etHarga)
        val etStok = findViewById<TextInputEditText>(R.id.etStok)
        val statusDropdown = findViewById<AutoCompleteTextView>(R.id.statusDropdown)

        // Setup Dropdown Status
        val items = listOf("Tersedia", "Disewa", "Perbaikan")
        val adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, items)
        statusDropdown.setAdapter(adapter)

        // CEK APAKAH INI MODE EDIT
        val isEdit = intent.getBooleanExtra("IS_EDIT", false)
        val oldId = intent.getStringExtra("OLD_ID") ?: ""
        val oldMerk = intent.getStringExtra("OLD_MERK") ?: ""
        val oldTipe = intent.getStringExtra("OLD_TIPE") ?: ""
        val oldHarga = intent.getStringExtra("OLD_HARGA") ?: ""
        val oldStok = intent.getStringExtra("OLD_STOK") ?: ""
        val oldStatus = intent.getStringExtra("OLD_STATUS") ?: "Tersedia"

        if (isEdit) {
            etMerk.setText(oldMerk)
            etTipe.setText(oldTipe)
            etHarga.setText(oldHarga)
            etStok.setText(oldStok)
            statusDropdown.setText(oldStatus, false)
            findViewById<Button>(R.id.btnSimpan).text = "Update Data Unit"
        }

        findViewById<Button>(R.id.btnSimpan).setOnClickListener {
            val merk = etMerk.text.toString()
            val tipe = etTipe.text.toString()
            val harga = etHarga.text.toString()
            val stok = etStok.text.toString()
            val status = statusDropdown.text.toString()

            if (merk.isNotEmpty() && tipe.isNotEmpty() && harga.isNotEmpty() && stok.isNotEmpty()) {
                if (isEdit) {
                    val newCamera = Camera(oldId, merk, tipe, harga, stok, status)
                    val oldCamera = Camera(oldId, oldMerk, oldTipe, oldHarga, oldStok, oldStatus)
                    CameraRepository.updateCamera(this, oldCamera, newCamera)
                    Toast.makeText(this, "Unit Kamera Berhasil Diupdate", Toast.LENGTH_SHORT).show()
                } else {
                    val newId = System.currentTimeMillis().toString()
                    val newCamera = Camera(newId, merk, tipe, harga, stok, status)
                    CameraRepository.addCamera(this, newCamera)
                    Toast.makeText(this, "Unit Kamera Berhasil Disimpan", Toast.LENGTH_SHORT).show()
                }
                finish()
            } else {
                Toast.makeText(this, "Mohon lengkapi semua data", Toast.LENGTH_SHORT).show()
            }
        }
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