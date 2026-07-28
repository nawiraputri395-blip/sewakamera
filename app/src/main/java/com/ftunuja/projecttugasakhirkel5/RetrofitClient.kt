package com.ftunuja.projecttugasakhirkel5

import com.google.gson.GsonBuilder
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitClient {
    // 10.0.2.2 -> Khusus untuk Emulator Android (mengarah ke localhost laptop)
    // Gunakan IP Laptop (contoh: 192.168.1.x) jika menggunakan HP Fisik (harus satu WiFi)
    // Pastikan folder 'sewa_kamera_api' ada di dalam htdocs XAMPP Anda
    private const val BASE_URL = "http://192.168.100.37/sewa_kamera_api/"

    val instance: ApiService by lazy {
        val gson = GsonBuilder()
            .setLenient()
            .create()

        val retrofit = Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
        retrofit.create(ApiService::class.java)
    }
}