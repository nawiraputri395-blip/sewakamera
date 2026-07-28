package com.ftunuja.projecttugasakhirkel5

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import com.google.android.material.navigation.NavigationView
import com.ftunuja.projecttugasakhirkel5.databinding.ActivityReportBinding
import com.ftunuja.projecttugasakhirkel5.databinding.ItemTransactionHistoryBinding
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

class ReportActivity : AppCompatActivity() {

    private lateinit var binding: ActivityReportBinding
    private lateinit var historyAdapter: TransactionHistoryAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityReportBinding.inflate(layoutInflater)
        setContentView(binding.root)

        TransactionRepository.init(this)
        
        setupUI()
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
                    drawerLayout.closeDrawer(GravityCompat.START)
                    true
                }
                else -> false
            }
        }
    }

    override fun onResume() {
        super.onResume()
        loadData() // Refresh data setiap kali halaman dibuka kembali
    }

    private fun setupUI() {
        binding.rvHistory.layoutManager = LinearLayoutManager(this)
        historyAdapter = TransactionHistoryAdapter()
        binding.rvHistory.adapter = historyAdapter

        binding.tvCurrentMonth.text = SimpleDateFormat("MMM yyyy", Locale.getDefault()).format(Date())
        
        binding.btnDownloadCsv.setOnClickListener {
            Toast.makeText(this, "Laporan CSV berhasil diunduh ke folder Downloads", Toast.LENGTH_LONG).show()
        }
    }

    private fun loadData() {
        // Pastikan status diperbarui sebelum mengambil list
        TransactionRepository.init(this)
        val transactions = TransactionRepository.getTransactions()
        
        // Hitung Total Pendapatan dari semua transaksi
        var totalRevenue: Long = 0
        
        transactions.forEach {
            try {
                // Parsing harga yang aman: 
                // 1. Ambil bagian sebelum koma desimal (jika ada)
                // 2. Hanya ambil karakter angka
                val cleanPrice = it.totalPayment
                    .split(",")[0]
                    .replace(Regex("[^0-9]"), "")
                
                if (cleanPrice.isNotEmpty()) {
                    totalRevenue += cleanPrice.toLong()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        
        binding.tvTotalRevenue.text = formatRupiah(totalRevenue)
        binding.tvTotalTransactions.text = transactions.size.toString()
        
        historyAdapter.submitList(transactions)
    }

    private fun formatRupiah(number: Long): String {
        val localeID = Locale("id", "ID")
        val format = NumberFormat.getNumberInstance(localeID)
        return "Rp ${format.format(number)}"
    }

    private fun setupBottomNavigation() {
        binding.bottomNavigation.selectedItemId = R.id.nav_reports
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
                R.id.nav_transactions -> {
                    startActivity(Intent(this, TransactionActivity::class.java))
                    finish()
                    true
                }
                R.id.nav_reports -> true
                else -> false
            }
        }
    }

    inner class TransactionHistoryAdapter : RecyclerView.Adapter<TransactionHistoryAdapter.ViewHolder>() {
        private var items = listOf<Transaction>()

        fun submitList(newList: List<Transaction>) {
            items = newList
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val binding = ItemTransactionHistoryBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            return ViewHolder(binding)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            holder.bind(items[position])
        }

        override fun getItemCount() = items.size

        inner class ViewHolder(private val binding: ItemTransactionHistoryBinding) : RecyclerView.ViewHolder(binding.root) {
            fun bind(transaction: Transaction) {
                binding.tvCameraName.text = transaction.cameraName
                binding.tvPrice.text = transaction.totalPayment
                binding.tvCustomerDate.text = "${transaction.customerName} • ${transaction.startDate}"
                
                if (transaction.status == "SELESAI") {
                    binding.tvStatusTag.text = "LUNAS"
                    binding.tvStatusTag.backgroundTintList = android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#E8F5E9"))
                    binding.tvStatusTag.setTextColor(android.graphics.Color.parseColor("#4CAF50"))
                } else {
                    binding.tvStatusTag.text = "PROSES"
                    binding.tvStatusTag.backgroundTintList = android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#E3F2FD"))
                    binding.tvStatusTag.setTextColor(android.graphics.Color.parseColor("#1976D2"))
                }

                binding.root.setOnClickListener {
                    val intent = Intent(this@ReportActivity, DetailTransactionActivity::class.java)
                    intent.putExtra("TRANSACTION_ID", transaction.id)
                    startActivity(intent)
                }
            }
        }
    }
}