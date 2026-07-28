package com.ftunuja.projecttugasakhirkel5

import android.app.DatePickerDialog
import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import com.google.android.material.navigation.NavigationView
import com.ftunuja.projecttugasakhirkel5.databinding.ActivityTransactionBinding
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.TimeUnit

class TransactionActivity : AppCompatActivity() {

    private lateinit var binding: ActivityTransactionBinding
    private val calendar = Calendar.getInstance()
    private var selectedPricePerDay: Long = 0
    private var startDate: Date? = null
    private var endDate: Date? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityTransactionBinding.inflate(layoutInflater)
        setContentView(binding.root)

        TransactionRepository.init(this)
        CameraRepository.init(this)
        CustomerRepository.init(this)

        setupDropdowns()
        setupDatePickers()
        setupBottomNavigation()
        setupDrawer()

        binding.btnSaveTransaction.setOnClickListener {
            saveTransaction()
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
                    drawerLayout.closeDrawer(GravityCompat.START)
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

    private fun setupDropdowns() {
        // Customer Dropdown
        val customers = CustomerRepository.getCustomers().filter { !it.nama.isNullOrEmpty() }
        val customerNames = customers.map { it.nama ?: "" }
        val customerAdapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, customerNames)
        binding.customerDropdown.setAdapter(customerAdapter)

        // Camera Dropdown
        val cameras = CameraRepository.getCameras().filter { (it.stok?.toIntOrNull() ?: 0) > 0 }
        val cameraDisplayNames = cameras.map { "${it.merk} ${it.tipe}" }
        val cameraAdapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, cameraDisplayNames)
        binding.cameraDropdown.setAdapter(cameraAdapter)

        binding.cameraDropdown.setOnItemClickListener { parent, _, position, _ ->
            val selectedName = parent.getItemAtPosition(position).toString()
            val selectedCamera = cameras.find { "${it.merk} ${it.tipe}" == selectedName }
            if (selectedCamera != null) {
                selectedPricePerDay = try {
                    (selectedCamera.harga ?: "0").replace(".", "").replace("Rp", "").trim().toLong()
                } catch (_: Exception) {
                    0
                }
                calculateTotal()
            }
        }
    }

    private fun setupDatePickers() {
        binding.etStartDate.setOnClickListener {
            showDatePicker { date ->
                startDate = date
                binding.etStartDate.setText(SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(date))
                calculateTotal()
            }
        }

        binding.etEndDate.setOnClickListener {
            showDatePicker { date ->
                endDate = date
                binding.etEndDate.setText(SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(date))
                calculateTotal()
            }
        }
    }

    private fun showDatePicker(onDateSelected: (Date) -> Unit) {
        DatePickerDialog(
            this,
            { _, year, month, dayOfMonth ->
                val selectedCalendar = Calendar.getInstance()
                selectedCalendar.set(year, month, dayOfMonth)
                onDateSelected(selectedCalendar.time)
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun calculateTotal() {
        if (startDate != null && endDate != null) {
            val diff = endDate!!.time - startDate!!.time
            val days = TimeUnit.DAYS.convert(diff, TimeUnit.MILLISECONDS).toInt()
            val duration = if (days <= 0) 1 else days
            
            binding.tvDuration.text = "$duration Hari"
            
            val total = duration * selectedPricePerDay
            binding.tvTotalPrice.text = formatRupiah(total)
        }
    }

    private fun formatRupiah(number: Long): String {
        val localeID = Locale("id", "ID")
        val format = NumberFormat.getNumberInstance(localeID)
        return "Rp ${format.format(number)}"
    }

    private fun saveTransaction() {
        val customerName = binding.customerDropdown.text.toString()
        val cameraName = binding.cameraDropdown.text.toString()
        val start = binding.etStartDate.text.toString()
        val end = binding.etEndDate.text.toString()
        
        val durationText = binding.tvDuration.text.toString().split(" ")[0]
        val duration = durationText.toIntOrNull() ?: 1
        
        // Calculate raw numeric total for database
        val rawTotal = (selectedPricePerDay * duration).toString()

        if (customerName.isEmpty() || cameraName.isEmpty() || start.isEmpty() || end.isEmpty()) {
            Toast.makeText(this, "Mohon lengkapi semua data", Toast.LENGTH_SHORT).show()
            return
        }

        // Find customer details
        val customerObj = CustomerRepository.getCustomers().find { it.nama == customerName }
        val phone = customerObj?.telepon ?: "-"
        val ktp = customerObj?.ktp ?: "-"
        
        // Generate a clean Transaction ID (numeric/alphanumeric without special chars like #)
        val timestamp = System.currentTimeMillis().toString().takeLast(6)
        val transactionId = "SK$timestamp"

        val transaction = Transaction(
            transactionId, customerName, phone, ktp, cameraName, start, end, duration, rawTotal, "BERLANGSUNG"
        )

        // Save to Local and Remote
        TransactionRepository.addTransaction(this, transaction)
        
        // Update Camera Stock and Status
        val cameras = CameraRepository.getCameras()
        val selectedCamera = cameras.find { "${it.merk} ${it.tipe}" == cameraName }
        if (selectedCamera != null) {
            val currentStok = selectedCamera.stok?.toIntOrNull() ?: 0
            val newStok = if (currentStok > 0) currentStok - 1 else 0
            val newStatus = if (newStok > 0) "Tersedia" else "Disewa"
            
            CameraRepository.updateCamera(this, selectedCamera, selectedCamera.copy(
                stok = newStok.toString(),
                status = newStatus
            ))
        }

        Toast.makeText(this, "Transaksi Berhasil Disimpan", Toast.LENGTH_LONG).show()
        finish()
    }

    override fun onResume() {
        super.onResume()
        TransactionRepository.fetchTransactionsFromApi(this) {
            setupDropdowns()
        }
        CameraRepository.fetchCamerasFromApi(this) {
            setupDropdowns()
        }
        CustomerRepository.fetchCustomersFromApi(this) {
            setupDropdowns()
        }
    }

    private fun setupBottomNavigation() {
        binding.bottomNavigation.selectedItemId = R.id.nav_transactions
        binding.bottomNavigation.setOnItemSelectedListener { item ->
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
                R.id.nav_transactions -> true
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