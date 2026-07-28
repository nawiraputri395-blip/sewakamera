package com.ftunuja.projecttugasakhirkel5

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.ftunuja.projecttugasakhirkel5.databinding.ActivityDetailTransactionBinding
import java.text.NumberFormat
import java.util.Locale

class DetailTransactionActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDetailTransactionBinding

    private var currentTransactionId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityDetailTransactionBinding.inflate(layoutInflater)
        setContentView(binding.root)

        CameraRepository.init(this)
        TransactionRepository.init(this)
        
        currentTransactionId = intent.getStringExtra("TRANSACTION_ID")
        
        setupData()
        
        binding.toolbar.setNavigationOnClickListener {
            finish()
        }

        binding.btnReturnCamera.setOnClickListener {
            showReturnDialog()
        }
    }

    private fun setupData() {
        val transaction = if (currentTransactionId != null) {
            TransactionRepository.getTransactionById(currentTransactionId!!)
        } else {
            TransactionRepository.getLatestTransaction()
        }
        
        if (transaction != null) {
            currentTransactionId = transaction.id
            binding.tvTransactionId.text = transaction.id ?: "-"
            binding.tvStatusPill.text = "● ${transaction.status ?: ""}"
            binding.tvCustomerName.text = transaction.customerName ?: "-"
            binding.tvCustomerPhone.text = transaction.customerPhone ?: "-"
            binding.tvCustomerKtp.text = transaction.customerKtp ?: "-"
            binding.tvCameraModel.text = transaction.cameraName ?: "-"
            binding.tvStartDate.text = transaction.startDate ?: "-"
            binding.tvEndDate.text = transaction.endDate ?: "-"

            val rawTotal = transaction.totalPayment ?: "0"
            val totalLong = rawTotal.toLongOrNull() ?: 0L
            binding.tvTotalFinal.text = formatRupiah(totalLong)

            // Set daily rental price from Camera Repository
            val camera = CameraRepository.getCameras().find { 
                val camName = transaction.cameraName ?: ""
                val merk = it.merk ?: ""
                val tipe = it.tipe ?: ""
                (merk.isNotEmpty() && camName.contains(merk, ignoreCase = true)) ||
                "$merk $tipe".equals(camName, ignoreCase = true)
            }
            if (camera != null) {
                binding.tvRentalPriceValue.text = "Rp ${camera.harga ?: "0"}"
            } else {
                // Fallback if camera not found in repo (might be deleted)
                binding.tvRentalPriceValue.text = "-"
            }
            
            if (transaction.status == "SELESAI") {
                binding.tvStatusPill.setTextColor(android.graphics.Color.GRAY)
                binding.btnReturnCamera.isEnabled = false
                binding.btnReturnCamera.text = "Kamera Sudah Dikembalikan"
                binding.btnReturnCamera.alpha = 0.5f
            } else {
                binding.tvStatusPill.setTextColor(android.graphics.Color.parseColor("#1E88E5"))
                binding.btnReturnCamera.isEnabled = true
                binding.btnReturnCamera.text = "Kembalikan Kamera Sekarang"
                binding.btnReturnCamera.alpha = 1.0f
            }
        } else {
            // Dummy data if none exists
            binding.tvTransactionId.text = "#SK-2023-0892"
            binding.tvCustomerName.text = "Aditya Permana"
            binding.tvCustomerPhone.text = "+62 812-3456-7890"
            binding.tvCustomerKtp.text = "3273012345678901"
            binding.tvCameraModel.text = "Sony A7 IV"
            binding.tvStartDate.text = "12 Okt 2023"
            binding.tvEndDate.text = "15 Okt 2023"
            binding.tvTotalFinal.text = "Rp 1.600.000"
            binding.tvRentalPriceValue.text = "Rp 450.000"
        }
    }

    private fun showReturnDialog() {
        val transaction = TransactionRepository.getTransactionById(currentTransactionId ?: "")
        
        AlertDialog.Builder(this)
            .setTitle("Konfirmasi Pengembalian")
            .setMessage("Apakah Anda yakin ingin memproses pengembalian unit kamera ini?")
            .setPositiveButton("Ya, Kembalikan") { _, _ ->
                if (transaction != null) {
                    val tId = transaction.id ?: ""
                    TransactionRepository.updateTransactionStatus(this, tId, "SELESAI")
                    
                    // Update Camera Status back to "Tersedia"
                    val cameras = CameraRepository.getCameras()
                    // Perbaikan pencarian: Cek apakah merk kamera ada dalam nama kamera transaksi
                    val cameraToReturn = cameras.find { 
                        val camName = transaction.cameraName ?: ""
                        val merk = it.merk ?: ""
                        val tipe = it.tipe ?: ""
                        (merk.isNotEmpty() && camName.contains(merk, ignoreCase = true)) || 
                        "$merk $tipe".equals(camName, ignoreCase = true)
                    }
                    if (cameraToReturn != null) {
                        val currentStok = cameraToReturn.stok?.toIntOrNull() ?: 0
                        val newStok = currentStok + 1
                        
                        CameraRepository.updateCamera(this, cameraToReturn, cameraToReturn.copy(
                            stok = newStok.toString(),
                            status = "Tersedia"
                        ))
                    }
                }
                Toast.makeText(this, "Kamera berhasil dikembalikan", Toast.LENGTH_SHORT).show()
                setupData() // Refresh UI
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun formatRupiah(number: Long): String {
        val localeID = Locale("id", "ID")
        val format = NumberFormat.getNumberInstance(localeID)
        return "Rp ${format.format(number)}"
    }
}