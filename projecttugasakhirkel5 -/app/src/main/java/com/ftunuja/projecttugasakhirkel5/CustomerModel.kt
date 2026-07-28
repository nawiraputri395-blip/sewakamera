package com.ftunuja.projecttugasakhirkel5

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

data class Customer(
    val id: String = "",
    val nama: String,
    val telepon: String,
    val ktp: String,
    val alamat: String
) {
    val initials: String
        get() = if (nama.contains(" ")) {
            val parts = nama.split(" ")
            (parts[0].take(1) + parts[1].take(1)).uppercase()
        } else {
            nama.take(2).uppercase()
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
                
                // Migrasi: Jika data lama tidak ada ID-nya, buatkan secara otomatis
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
                
                // Simpan format baru jika terdeteksi ada migrasi
                if (hasMigration) {
                    saveToPrefs(context)
                }
            } catch (e: Exception) {
                customers.clear()
            }
        } else {
            if (customers.isEmpty()) {
                customers.add(Customer("1", "Andi Saputra", "0812-3456-7890", "3275012304950001", "Jl. Melati No. 45, Kebayoran Baru, Jakarta Selatan"))
                customers.add(Customer("2", "Rina Wijaya", "0856-9876-5432", "3174092108880003", "Apartemen Kalibata City, Tower Lotus Lt. 12, Jakarta"))
                customers.add(Customer("3", "Budi Kusuma", "0877-1122-3344", "3271051507920002", "Jl. Mangga No. 10, Tangerang"))
                saveToPrefs(context)
            }
        }
        isInitialized = true
    }

    fun addCustomer(context: Context, customer: Customer) {
        init(context)
        customers.add(0, customer)
        saveToPrefs(context)
    }

    fun deleteCustomer(context: Context, customer: Customer) {
        init(context)
        val index = customers.indexOfFirst { it.id == customer.id }
        if (index != -1) {
            customers.removeAt(index)
            saveToPrefs(context)
        }
    }

    fun updateCustomer(context: Context, oldCustomer: Customer, newCustomer: Customer) {
        init(context)
        val index = customers.indexOfFirst { it.id == oldCustomer.id }
        if (index != -1) {
            customers[index] = newCustomer
            saveToPrefs(context)
        }
    }

    private fun saveToPrefs(context: Context) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val json = Gson().toJson(customers)
        prefs.edit().putString(KEY_CUSTOMERS, json).apply()
    }

    fun getCustomers(): List<Customer> = customers
}