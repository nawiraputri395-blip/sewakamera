package com.ftunuja.projecttugasakhirkel5

import retrofit2.Call
import retrofit2.http.*

data class SimpleResponse(
    val success: Boolean,
    val message: String
)

data class ApiResponse<T>(
    val success: Boolean,
    val message: String,
    val data: T?
)

interface ApiService {
    // --- CAMERA ENDPOINTS ---
    @GET("get_kamera.php")
    fun getCameras(): Call<ApiResponse<List<Camera>>>

    @FormUrlEncoded
    @POST("insert_kamera.php")
    fun addCamera(
        @Field("id") id: String,
        @Field("merk") merk: String,
        @Field("tipe") tipe: String,
        @Field("harga") harga: String,
        @Field("stok") stok: String,
        @Field("status") status: String
    ): Call<SimpleResponse>

    @FormUrlEncoded
    @POST("update_kamera.php")
    fun updateCamera(
        @Field("id") id: String,
        @Field("merk") merk: String, // Sudah diperbaiki ke kecil
        @Field("tipe") tipe: String,
        @Field("harga") harga: String,
        @Field("stok") stok: String,
        @Field("status") status: String
    ): Call<SimpleResponse>

    @FormUrlEncoded
    @POST("delete_kamera.php")
    fun deleteCamera(
        @Field("id") id: String
    ): Call<SimpleResponse>

    // --- CUSTOMER ENDPOINTS ---
    @GET("get_customer.php")
    fun getCustomers(): Call<ApiResponse<List<Customer>>>

    @FormUrlEncoded
    @POST("insert_customer.php")
    fun addCustomer(
        @Field("id") id: String,
        @Field("nama") nama: String,
        @Field("telepon") telepon: String,
        @Field("ktp") ktp: String,
        @Field("alamat") alamat: String
    ): Call<SimpleResponse>

    @FormUrlEncoded
    @POST("update_customer.php")
    fun updateCustomer(
        @Field("id") id: String,
        @Field("nama") nama: String,    // Sudah diperbaiki ke kecil
        @Field("telepon") telepon: String,
        @Field("ktp") ktp: String,
        @Field("alamat") alamat: String
    ): Call<SimpleResponse>

    @FormUrlEncoded
    @POST("delete_customer.php")
    fun deleteCustomer(
        @Field("id") id: String
    ): Call<SimpleResponse>

    // --- TRANSACTION ENDPOINTS ---
    @GET("get_transaction.php")
    fun getTransactions(): Call<ApiResponse<List<Transaction>>>

    @FormUrlEncoded
    @POST("insert_transaction.php")
    fun addTransaction(
        @Field("id") id: String,
        @Field("nama") customerName: String,
        @Field("telepon") customerPhone: String,
        @Field("ktp") customerKtp: String,
        @Field("nama_kamera") cameraName: String,
        @Field("tanggal_mulai") startDate: String,
        @Field("tanggal_selesai") endDate: String,
        @Field("durasi") duration: String,
        @Field("total_pembayaran") totalPayment: String,
        @Field("status") status: String
    ): Call<SimpleResponse>

    @FormUrlEncoded
    @POST("update_transaction.php")
    fun updateTransactionStatus(
        @Field("id") id: String,
        @Field("status") status: String
    ): Call<SimpleResponse>
}
