package com.ftunuja.projecttugasakhirkel5

import android.os.Bundle
import android.content.Intent
import android.widget.Button
import android.widget.Toast
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import com.google.android.material.navigation.NavigationView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import com.google.android.material.textfield.TextInputEditText

class AddCustomerActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_customer)

        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayShowTitleEnabled(false)
        toolbar.setNavigationOnClickListener { onBackPressed() }
        setupDrawer()

        val etNama = findViewById<TextInputEditText>(R.id.etNama)
        val etTelepon = findViewById<TextInputEditText>(R.id.etTelepon)
        val etKtp = findViewById<TextInputEditText>(R.id.etKtp)
        val etAlamat = findViewById<TextInputEditText>(R.id.etAlamat)
        val btnSimpan = findViewById<Button>(R.id.btnSimpan)

        val isEdit = intent.getBooleanExtra("IS_EDIT", false)
        val oldId = intent.getStringExtra("OLD_ID") ?: ""
        val oldNama = intent.getStringExtra("OLD_NAMA") ?: ""
        val oldTelp = intent.getStringExtra("OLD_TELP") ?: ""
        val oldKtp = intent.getStringExtra("OLD_KTP") ?: ""
        val oldAlamat = intent.getStringExtra("OLD_ALAMAT") ?: ""

        if (isEdit) {
            etNama.setText(oldNama)
            etTelepon.setText(oldTelp)
            etKtp.setText(oldKtp)
            etAlamat.setText(oldAlamat)
            btnSimpan.text = "Update Data Pelanggan"
        }

        btnSimpan.setOnClickListener {
            val nama = etNama.text.toString()
            val telp = etTelepon.text.toString()
            val ktp = etKtp.text.toString()
            val alamat = etAlamat.text.toString()

            if (nama.isNotEmpty() && telp.isNotEmpty() && ktp.isNotEmpty() && alamat.isNotEmpty()) {
                if (isEdit) {
                    val newCustomer = Customer(oldId, nama, telp, ktp, alamat)
                    val oldCustomer = Customer(oldId, oldNama, oldTelp, oldKtp, oldAlamat)
                    CustomerRepository.updateCustomer(this, oldCustomer, newCustomer)
                    Toast.makeText(this, "Data pelanggan diupdate", Toast.LENGTH_SHORT).show()
                } else {
                    val newId = System.currentTimeMillis().toString()
                    val newCustomer = Customer(newId, nama, telp, ktp, alamat)
                    CustomerRepository.addCustomer(this, newCustomer)
                    Toast.makeText(this, "Pelanggan berhasil ditambahkan", Toast.LENGTH_SHORT).show()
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