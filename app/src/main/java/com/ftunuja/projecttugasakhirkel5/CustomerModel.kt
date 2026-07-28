package com.ftunuja.projecttugasakhirkel5

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.google.gson.annotations.SerializedName
import androidx.core.content.edit
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

data class Customer(
    @SerializedName("id") val id: String? = "",
    @SerializedName(value = "name", alternate = ["nama"]) val nama: String? = null,
    @SerializedName(value = "phone", alternate = ["telepon"]) val telepon: String? = null,
    @SerializedName(value = "id_card", alternate = ["ktp"]) val ktp: String? = null,
    @SerializedName(value = "address", alternate = ["alamat"]) val alamat: String? = null
) {
    val initials: String
        get() {
            val nameToUse = (nama ?: "??").trim()
            return if (nameToUse.isNotEmpty()) {
                if (nameToUse.contains(" ")) {
                    val parts = nameToUse.split("\\s+".toRegex())
                    if (parts.size >= 2) {
                        (parts[0].take(1) + parts[1].take(1)).uppercase()
                    } else {
                        nameToUse.take(2).uppercase()
                    }
                } else {
                    nameToUse.take(2).uppercase()
                }
            } else {
                "?"
            }
        }
}

object CustomerRepository {
    private const val PREF_NAME = "customer_prefs"
    private const val KEY_CUSTOMERS = "customers_list"
    private val customers = mutableListOf<Customer>()
    private var isInitialized = false

    fun init(context: Context) {
        if (isInitialized) return
        
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val gson = Gson()
        val json = prefs.getString(KEY_CUSTOMERS, null)
        
        if (json != null) {
            try {
                val type = object : TypeToken<MutableList<Customer>>() {}.type
                val savedCustomers: MutableList<Customer> = gson.fromJson(json, type)
                
                var hasMigration = false
                val migratedCustomers = savedCustomers.map { 
                    val currentId = try { (it.id as String?) } catch (e: Exception) { null }
                    if (currentId.isNullOrEmpty()) {
                        hasMigration = true
                        it.copy(id = System.currentTimeMillis().toString() + (0..1000).random())
                    } else {
                        it
                    }
                }
                
                customers.clear()
                customers.addAll(migratedCustomers)
                
                if (hasMigration) {
                    saveToPrefs(context)
                }
            } catch (e: Exception) {
                customers.clear()
            }
        } else {
            customers.clear()
        }
        isInitialized = true
    }

    fun addCustomer(context: Context, customer: Customer) {
        init(context)
        customers.add(0, customer)
        saveToPrefs(context)

        RetrofitClient.instance.addCustomer(
            customer.id ?: "", 
            customer.nama ?: "-", 
            customer.telepon ?: "-", 
            customer.ktp ?: "-", 
            customer.alamat ?: "-"
        ).enqueue(object : Callback<SimpleResponse> {
            override fun onResponse(call: Call<SimpleResponse>, response: Response<SimpleResponse>) {
                if (response.isSuccessful && response.body()?.success == true) {
                    android.util.Log.d("API_SYNC", "Customer berhasil disimpan ke DB: ${response.body()?.message}")
                } else {
                    val errorMsg = response.body()?.message ?: response.errorBody()?.string()
                    android.util.Log.e("API_SYNC", "Gagal simpan ke DB: $errorMsg")
                }
            }
            override fun onFailure(call: Call<SimpleResponse>, t: Throwable) {
                android.util.Log.e("API_SYNC", "Koneksi Error (Customer): ${t.message}")
            }
        })
    }

    fun deleteCustomer(context: Context, customer: Customer) {
        init(context)
        val index = customers.indexOfFirst { it.id == customer.id }
        if (index != -1) {
            customers.removeAt(index)
            saveToPrefs(context)

            RetrofitClient.instance.deleteCustomer(customer.id ?: "").enqueue(object : Callback<SimpleResponse> {
                override fun onResponse(call: Call<SimpleResponse>, response: Response<SimpleResponse>) {
                    if (response.isSuccessful && response.body()?.success == true) {
                        android.util.Log.d("API_SYNC", "Customer berhasil dihapus di server")
                    } else {
                        android.util.Log.e("API_SYNC", "Gagal hapus Customer: ${response.body()?.message}")
                    }
                }
                override fun onFailure(call: Call<SimpleResponse>, t: Throwable) {
                    android.util.Log.e("API_SYNC", "Koneksi Error (Delete Customer): ${t.message}")
                }
            })
        }
    }

    fun updateCustomer(context: Context, oldCustomer: Customer, newCustomer: Customer) {
        init(context)
        val index = customers.indexOfFirst { it.id == oldCustomer.id }
        if (index != -1) {
            customers[index] = newCustomer
            saveToPrefs(context)

            RetrofitClient.instance.updateCustomer(
                newCustomer.id ?: "", 
                newCustomer.nama ?: "-", 
                newCustomer.telepon ?: "-", 
                newCustomer.ktp ?: "-", 
                newCustomer.alamat ?: "-"
            ).enqueue(object : Callback<SimpleResponse> {
                override fun onResponse(call: Call<SimpleResponse>, response: Response<SimpleResponse>) {
                    if (response.isSuccessful && response.body()?.success == true) {
                        android.util.Log.d("API_SYNC", "Customer berhasil diupdate di server")
                    } else {
                        android.util.Log.e("API_SYNC", "Gagal update Customer: ${response.body()?.message}")
                    }
                }
                override fun onFailure(call: Call<SimpleResponse>, t: Throwable) {
                    android.util.Log.e("API_SYNC", "Koneksi Error (Update Customer): ${t.message}")
                }
            })
        }
    }

    fun fetchCustomersFromApi(context: Context, onSuccess: (List<Customer>) -> Unit) {
        RetrofitClient.instance.getCustomers().enqueue(object : Callback<ApiResponse<List<Customer>>> {
            override fun onResponse(
                call: Call<ApiResponse<List<Customer>>>,
                response: Response<ApiResponse<List<Customer>>>
            ) {
                if (response.isSuccessful && response.body()?.success == true) {
                    val remoteCustomers = response.body()?.data
                    if (remoteCustomers != null) {
                        customers.clear()
                        customers.addAll(remoteCustomers)
                        saveToPrefs(context)
                        onSuccess(customers)
                    } else {
                        onSuccess(customers)
                    }
                } else {
                    onSuccess(customers)
                }
            }

            override fun onFailure(call: Call<ApiResponse<List<Customer>>>, t: Throwable) {
                android.util.Log.e("API_SYNC", "Gagal fetch Customer: ${t.message}")
                onSuccess(customers)
            }
        })
    }

    private fun saveToPrefs(context: Context) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val json = Gson().toJson(customers)
        prefs.edit {
            putString(KEY_CUSTOMERS, json)
        }
    }

    fun getCustomers(): List<Customer> = customers
}
