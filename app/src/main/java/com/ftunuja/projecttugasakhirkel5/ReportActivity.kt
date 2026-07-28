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
import android.content.ContentValues
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import java.nio.charset.StandardCharsets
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
        TransactionRepository.fetchTransactionsFromApi(this) {
            loadData()
        }
        //loadData() // Refresh data setiap kali halaman dibuka kembali
    }

    private fun setupUI() {
        binding.rvHistory.layoutManager = LinearLayoutManager(this)
        historyAdapter = TransactionHistoryAdapter()
        binding.rvHistory.adapter = historyAdapter

        binding.tvCurrentMonth.text = SimpleDateFormat("MMM yyyy", Locale.getDefault()).format(Date())
        
        binding.btnDownloadCsv.setOnClickListener {
            // Check permission for Android 9 and below
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                if (checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(arrayOf(android.Manifest.permission.WRITE_EXTERNAL_STORAGE), 100)
                } else {
                    exportToCSV()
                }
            } else {
                // Android 10+ doesn't need WRITE_EXTERNAL_STORAGE for Downloads folder via MediaStore
                exportToCSV()
            }
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 100 && grantResults.isNotEmpty() && grantResults[0] == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            exportToCSV()
        } else if (requestCode == 100) {
            Toast.makeText(this, "Izin penyimpanan diperlukan untuk mengunduh laporan", Toast.LENGTH_SHORT).show()
        }
    }

    private fun exportToCSV() {
        val transactions = try {
            TransactionRepository.getTransactions()
        } catch (e: Exception) {
            emptyList<Transaction>()
        }

        if (transactions.isEmpty()) {
            Toast.makeText(this, "Tidak ada data transaksi untuk diekspor", Toast.LENGTH_SHORT).show()
            return
        }

        // CSV Header and Content
        val csvHeader = "ID Transaksi,Pelanggan,Telepon,KTP,Kamera,Mulai,Selesai,Durasi,Total,Status\n"
        val csvContent = transactions.joinToString("\n") { 
            val id = (it.id ?: "").replace("\"", "\"\"")
            val name = (it.customerName ?: "-").replace("\"", "\"\"")
            val phone = (it.customerPhone ?: "-").replace("\"", "\"\"")
            val ktp = (it.customerKtp ?: "-").replace("\"", "\"\"")
            val camera = (it.cameraName ?: "-").replace("\"", "\"\"")
            val start = (it.startDate ?: "-").replace("\"", "\"\"")
            val end = (it.endDate ?: "-").replace("\"", "\"\"")
            val duration = "${it.duration ?: 0} Hari"
            val total = (it.totalPayment ?: "0").replace("\"", "\"\"")
            val status = (it.status ?: "").replace("\"", "\"\"")
            
            "\"$id\",\"$name\",\"$phone\",\"$ktp\",\"$camera\",\"$start\",\"$end\",\"$duration\",\"$total\",\"$status\""
        }
        
        // Add BOM for Excel compatibility (UTF-8)
        val bom = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())
        val fullData = (csvHeader + csvContent).toByteArray(StandardCharsets.UTF_8)
        val finalOutput = bom + fullData
        
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())
        val fileName = "Laporan_Sewa_Kamera_$timeStamp.csv"
        
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                // Android 10+ (API 29+) using MediaStore
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, "text/csv")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }
                
                val uri = contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                uri?.let {
                    contentResolver.openOutputStream(it)?.use { out ->
                        out.write(finalOutput)
                    }
                    Toast.makeText(this, "Laporan berhasil diunduh ke folder Downloads", Toast.LENGTH_LONG).show()
                } ?: throw Exception("Gagal membuat file di MediaStore")
            } else {
                // Legacy Android (API 28 and below)
                val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                if (!downloadsDir.exists()) downloadsDir.mkdirs()
                
                val file = File(downloadsDir, fileName)
                file.writeBytes(finalOutput)
                
                // Trigger MediaScanner to make file visible in Downloads app
                MediaScannerConnection.scanFile(this, arrayOf(file.absolutePath), arrayOf("text/csv"), null)
                
                Toast.makeText(this, "Laporan disimpan di: ${file.absolutePath}", Toast.LENGTH_LONG).show()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Gagal mengunduh: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun loadData() {
        // Pastikan status diperbarui sebelum mengambil list
        TransactionRepository.init(this)
        
        // Filter transaksi secara aman: Munculkan semua yang punya ID
        val transactions = TransactionRepository.getTransactions().filter { !(it.id).isNullOrBlank() }
        
        // Hitung Total Pendapatan dari semua transaksi
        var totalRevenue: Long = 0
        
        transactions.forEach {
            try {
                // Ambil string totalPayment, jika null gunakan "0"
                val rawPrice = try { it.totalPayment ?: "0" } catch(e: Exception) { "0" }
                
                // Parsing harga yang aman: 
                // 1. Ambil bagian sebelum koma desimal (jika ada)
                // 2. Hanya ambil karakter angka
                val cleanPrice = rawPrice
                    .replace("Rp", "")
                    .replace(".", "")
                    .split(",")[0]
                    .replace(Regex("[^0-9]"), "")
                
                if (cleanPrice.isNotEmpty()) {
                    totalRevenue += cleanPrice.toLong()
                }
            } catch (e: Exception) {
                android.util.Log.e("REPORT_ERROR", "Gagal hitung revenue: ${e.message}")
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
                binding.tvCameraName.text = transaction.cameraName ?: "Tanpa Nama Kamera"
                
                val rawTotal = transaction.totalPayment ?: "0"
                val totalLong = rawTotal.toLongOrNull() ?: 0L
                binding.tvPrice.text = formatRupiah(totalLong)

                binding.tvCustomerDate.text = "${transaction.customerName ?: "Pelanggan"} • ${transaction.startDate ?: "-"}"
                
                val currentStatus = transaction.status ?: ""
                if (currentStatus == "SELESAI") {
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