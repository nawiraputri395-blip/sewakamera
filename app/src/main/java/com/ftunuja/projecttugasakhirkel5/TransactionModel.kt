package com.ftunuja.projecttugasakhirkel5

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.google.gson.annotations.SerializedName
import java.text.SimpleDateFormat
import java.util.*

import androidx.core.content.edit
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import okhttp3.ResponseBody

data class Transaction(
    @SerializedName("id")
    val id: String?,
    
    @SerializedName(value = "customerName")
    val customerName: String? = null,
    
    @SerializedName(value = "customerPhone")
    val customerPhone: String? = null,
    
    @SerializedName(value = "customerKtp")
    val customerKtp: String? = null,
    
    @SerializedName(value = "cameraName")
    val cameraName: String? = null,
    
    @SerializedName(value = "startDate")
    val startDate: String? = null,
    
    @SerializedName(value = "endDate")
    val endDate: String? = null,
    
    @SerializedName(value = "duration")
    val duration: Any? = null, // Menggunakan Any? agar aman jika server mengirim String atau Int
    
    @SerializedName(value = "totalPayment")
    val totalPayment: String? = null,
    
    @SerializedName("status")
    var status: String? = "BERLANGSUNG"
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
            
            transactions.clear()
            if (json != null && json != "[]") {
                try {
                    val type = object : TypeToken<MutableList<Transaction>>() {}.type
                    val savedTransactions: MutableList<Transaction> = Gson().fromJson(json, type)
                    transactions.addAll(savedTransactions)
                } catch (e: Exception) {
                    transactions.clear()
                }
            }
            isInitialized = true
        }
        autoUpdateStatus(context)
    }

    // Fungsi untuk menghapus semua transaksi agar pendapatan mulai dari nol
    fun resetTransactions(context: Context) {
        transactions.clear()
        saveToPrefs(context)
    }

    private fun autoUpdateStatus(context: Context) {
        val formats = arrayOf(
            "dd/MM/yyyy", "d/M/yyyy", "dd/MM/yy", "d/M/yy",
            "dd-MM-yyyy", "d-M-yyyy", "dd-MM-yy", "d-M-yy",
            "dd MMM yyyy", "d MMM yyyy", "dd MMM yy", "d MMM yy",
            "dd MMMM yyyy", "d MMMM yyyy", "yyyy-MM-dd"
        )
        val locales = arrayOf(Locale("id", "ID"), Locale.US, Locale.getDefault())
        
        // Ambil waktu sekarang dan setel ke jam 00:00:00 untuk perbandingan tanggal murni
        val today = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.time

        var changed = false
        transactions.forEach { transaction ->
            val currentStatus = try { transaction.status?.uppercase()?.trim() ?: "" } catch(e: Exception) { "" }
            
            if (currentStatus == "BERLANGSUNG" || currentStatus == "PROSES" || currentStatus.isEmpty()) {
                var endDate: Date? = null
                val dateStr = try { transaction.endDate?.trim() ?: "" } catch(e: Exception) { "" }
                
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
                    // Normalisasi endDate ke jam 00:00:00
                    val endCal = Calendar.getInstance().apply {
                        time = endDate
                        set(Calendar.HOUR_OF_DAY, 0)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }

                    // HANYA tandai SELESAI jika tanggal sudah BENAR-BENAR LEWAT (H+1)
                    // Jika tanggal = hari ini, status tetap BERLANGSUNG
                    if (endCal.time.before(today)) {
                        transaction.status = "SELESAI"
                        changed = true
                        
                        // Sync status change to API
                        val tId = transaction.id ?: ""
                        RetrofitClient.instance.updateTransactionStatus(tId, "SELESAI")
                            .enqueue(object : Callback<SimpleResponse> {
                                override fun onResponse(call: Call<SimpleResponse>, response: Response<SimpleResponse>) {
                                    if (response.isSuccessful && response.body()?.success == true) {
                                        android.util.Log.d("API_SYNC", "Status transaksi otomatis SELESAI di server")
                                    }
                                }
                                override fun onFailure(call: Call<SimpleResponse>, t: Throwable) {}
                            })

                        CameraRepository.init(context)
                        val camera = CameraRepository.getCameras().find { 
                            val camName = transaction.cameraName ?: ""
                            (it.merk?.let { merk -> camName.contains(merk, ignoreCase = true) } == true) || 
                            "${it.merk} ${it.tipe}".equals(camName, ignoreCase = true)
                        }
                        if (camera != null) {
                            val currentStok = camera.stok?.toIntOrNull() ?: 0
                            CameraRepository.updateCamera(context, camera, camera.copy(
                                stok = (currentStok + 1).toString(),
                                status = "Tersedia"
                            ))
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
        // Tambahkan ke lokal dulu agar langsung muncul di UI
        transactions.add(0, transaction)
        saveToPrefs(context)

        // Sync ke MySQL API
        RetrofitClient.instance.addTransaction(
            transaction.id ?: "",
            transaction.customerName ?: "-",
            transaction.customerPhone ?: "-",
            transaction.customerKtp ?: "-",
            transaction.cameraName ?: "-",
            transaction.startDate ?: "-",
            transaction.endDate ?: "-",
            transaction.duration?.toString() ?: "0",
            transaction.totalPayment ?: "0",
            transaction.status ?: "BERLANGSUNG"
        ).enqueue(object : Callback<SimpleResponse> {
            override fun onResponse(call: Call<SimpleResponse>, response: Response<SimpleResponse>) {
                if (response.isSuccessful && response.body()?.success == true) {
                    android.util.Log.d("API_SYNC", "Transaksi sukses tersimpan di MySQL")
                } else {
                    val errorMsg = response.body()?.message ?: "Server Error"
                    android.util.Log.e("API_SYNC", "MySQL menolak transaksi: $errorMsg")
                }
            }
            override fun onFailure(call: Call<SimpleResponse>, t: Throwable) {
                android.util.Log.e("API_SYNC", "Gagal koneksi ke API: ${t.message}")
            }
        })
    }

    fun updateTransactionStatus(context: Context, transactionId: String, newStatus: String) {
        init(context)
        val index = transactions.indexOfFirst { it.id == transactionId }
        if (index != -1) {
            transactions[index].status = newStatus
            saveToPrefs(context)

            // Sync to API
            RetrofitClient.instance.updateTransactionStatus(transactionId, newStatus)
                .enqueue(object : Callback<SimpleResponse> {
                    override fun onResponse(call: Call<SimpleResponse>, response: Response<SimpleResponse>) {
                        if (response.isSuccessful && response.body()?.success == true) {
                            android.util.Log.d("API_SYNC", "Status transaksi berhasil diupdate di server")
                        }
                    }
                    override fun onFailure(call: Call<SimpleResponse>, t: Throwable) {}
                })
        }
    }

    fun fetchTransactionsFromApi(context: Context, onSuccess: (List<Transaction>) -> Unit) {
        RetrofitClient.instance.getTransactions().enqueue(object : Callback<ApiResponse<List<Transaction>>> {
            override fun onResponse(call: Call<ApiResponse<List<Transaction>>>, response: Response<ApiResponse<List<Transaction>>>) {
                if (response.isSuccessful) {
                    val remoteData = response.body()?.data
                    if (remoteData != null && remoteData.isNotEmpty()) {
                        // Hanya update jika server benar-benar punya data (tidak kosong)
                        transactions.clear()
                        transactions.addAll(remoteData)
                        saveToPrefs(context)
                        autoUpdateStatus(context)
                        onSuccess(transactions)
                        android.util.Log.d("API_SYNC", "Berhasil sinkron ${remoteData.size} transaksi dari server")
                    } else {
                        // Jika server kosong, jangan hapus data di HP
                        onSuccess(transactions)
                    }
                } else {
                    android.util.Log.e("API_SYNC", "Server error: ${response.code()}")
                    onSuccess(transactions) 
                }
            }
            override fun onFailure(call: Call<ApiResponse<List<Transaction>>>, t: Throwable) {
                android.util.Log.e("API_SYNC", "Gagal koneksi: ${t.message}")
                onSuccess(transactions)
            }
        })
    }

    private fun saveToPrefs(context: Context) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val json = Gson().toJson(transactions)
        prefs.edit {
            putString(KEY_TRANSACTIONS, json)
        }
    }

    fun getTransactions(): List<Transaction> {
        return transactions
    }
    
    fun getTransactionById(id: String): Transaction? {
        return transactions.find { it.id == id }
    }

    fun getLatestTransaction(): Transaction? = transactions.firstOrNull()
}
