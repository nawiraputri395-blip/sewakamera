package com.ftunuja.projecttugasakhirkel5

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.text.SimpleDateFormat
import java.util.*

data class Transaction(
    val id: String,
    val customerName: String,
    val customerPhone: String,
    val customerKtp: String,
    val cameraName: String,
    val startDate: String,
    val endDate: String,
    val duration: Int,
    val totalPayment: String,
    var status: String = "BERLANGSUNG"
)

object TransactionRepository {
    private const val PREF_NAME = "transaction_prefs"
    private const val KEY_TRANSACTIONS = "transactions_list"
    private var transactions = mutableListOf<Transaction>()
    private var isInitialized = false

    fun init(context: Context) {
        if (!isInitialized) {
            val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            val json = prefs.getString(KEY_TRANSACTIONS, null)
            
            if (json != null) {
                try {
                    val type = object : TypeToken<MutableList<Transaction>>() {}.type
                    val savedTransactions: MutableList<Transaction> = Gson().fromJson(json, type)
                    transactions = savedTransactions.toMutableList()
                } catch (e: Exception) {
                    transactions = mutableListOf()
                }
            } else {
                // Tambahkan transaksi default jika data kosong untuk mencocokkan kamera yang disewa
                if (transactions.isEmpty()) {
                    transactions.add(Transaction(
                        "#SK-2024-001",
                        "Budi Santoso",
                        "08123456789",
                        "3201234567890001",
                        "Canon EOS R5",
                        "15/10/2024",
                        "20/12/2024",
                        66,
                        "Rp 36.300.000",
                        "BERLANGSUNG"
                    ))
                }
            }
            isInitialized = true
        }
        autoUpdateStatus(context)
    }

    private fun autoUpdateStatus(context: Context) {
        val formats = arrayOf(
            "dd/MM/yyyy", "d/M/yyyy", "dd/MM/yy", "d/M/yy",
            "dd-MM-yyyy", "d-M-yyyy", "dd-MM-yy", "d-M-yy",
            "dd MMM yyyy", "d MMM yyyy", "dd MMM yy", "d MMM yy",
            "dd MMMM yyyy", "d MMMM yyyy", "yyyy-MM-dd"
        )
        val locales = arrayOf(Locale("id", "ID"), Locale.US, Locale.getDefault())
        
        val todayCalendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val today = todayCalendar.time

        var changed = false
        transactions.forEach { transaction ->
            // Gunakan casting manual untuk menghindari NPE dari Gson
            val currentStatus = try { (transaction.status as String?).orEmpty().uppercase().trim() } catch(e: Exception) { "" }
            
            if (currentStatus == "BERLANGSUNG" || currentStatus == "PROSES" || currentStatus.isEmpty()) {
                var endDate: Date? = null
                val dateStr = try { (transaction.endDate as String?).orEmpty().trim() } catch(e: Exception) { "" }
                
                if (dateStr.isEmpty()) return@forEach
                
                outer@for (locale in locales) {
                    for (format in formats) {
                        try {
                            val sdf = SimpleDateFormat(format, locale)
                            val parsed = sdf.parse(dateStr)
                            if (parsed != null) {
                                endDate = parsed
                                break@outer
                            }
                        } catch (e: Exception) {}
                    }
                }

                if (endDate != null) {
                    val endCal = Calendar.getInstance().apply {
                        time = endDate
                        set(Calendar.HOUR_OF_DAY, 0)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }

                    if (!endCal.time.after(today)) {
                        transaction.status = "SELESAI"
                        changed = true
                        
                        CameraRepository.init(context)
                        val camera = CameraRepository.getCameras().find { 
                            "${it.merk} ${it.tipe}".equals(transaction.cameraName, ignoreCase = true) 
                        }
                        if (camera != null) {
                            val camStatus = camera.status.uppercase()
                            if (camStatus == "DISEWA" || camStatus == "PROSES" || camStatus == "BERLANGSUNG") {
                                CameraRepository.updateCamera(context, camera, camera.copy(status = "Tersedia"))
                            }
                        }
                    }
                }
            }
        }
        if (changed) {
            saveToPrefs(context)
        }
    }

    fun addTransaction(context: Context, transaction: Transaction) {
        init(context)
        transactions.add(0, transaction)
        saveToPrefs(context)
    }

    fun updateTransactionStatus(context: Context, transactionId: String, newStatus: String) {
        init(context)
        val index = transactions.indexOfFirst { it.id == transactionId }
        if (index != -1) {
            transactions[index].status = newStatus
            saveToPrefs(context)
        }
    }

    private fun saveToPrefs(context: Context) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val json = Gson().toJson(transactions)
        prefs.edit().putString(KEY_TRANSACTIONS, json).apply()
    }

    fun getTransactions(): List<Transaction> {
        return transactions
    }
    
    fun getTransactionById(id: String): Transaction? {
        return transactions.find { it.id == id }
    }

    fun getLatestTransaction(): Transaction? = transactions.firstOrNull()
}