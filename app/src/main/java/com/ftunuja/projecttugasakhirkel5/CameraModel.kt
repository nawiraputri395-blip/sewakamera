package com.ftunuja.projecttugasakhirkel5

import com.google.gson.annotations.SerializedName
import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import androidx.core.content.edit

data class Camera(
    @SerializedName("id") val id: String? = "",
    @SerializedName(value = "brand", alternate = ["merk"]) val merk: String? = null,
    @SerializedName(value = "type", alternate = ["tipe"]) val tipe: String? = null,
    @SerializedName(value = "price", alternate = ["harga"]) val harga: String? = null,
    @SerializedName(value = "stock", alternate = ["stok"]) val stok: String? = null,
    @SerializedName("status") val status: String? = "Tersedia"
)

object CameraRepository {
    private const val PREF_NAME = "camera_prefs"
    private const val KEY_CAMERAS = "cameras_list"
    private val cameras = mutableListOf<Camera>()
    private var isInitialized = false

    fun init(context: Context) {
        if (isInitialized) return

        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val gson = Gson()
        val json = prefs.getString(KEY_CAMERAS, null)

        if (json != null) {
            try {
                val type = object : TypeToken<MutableList<Camera>>() {}.type
                val savedCameras: MutableList<Camera> = gson.fromJson(json, type)

                // MIGRASI: Menangani data lama yang tidak memiliki ID atau field null
                var hasMigration = false
                val migratedCameras = savedCameras.map { camera ->
                    var updatedCamera = camera

                    // Generate ID jika kosong
                    val currentId = try { (camera.id as String?) } catch (_: Exception) { null }
                    if (currentId.isNullOrEmpty()) {
                        hasMigration = true
                        updatedCamera = updatedCamera.copy(id = System.currentTimeMillis().toString() + (0..1000).random())
                    }

                    updatedCamera
                }

                cameras.clear()
                cameras.addAll(migratedCameras)

                // Simpan perubahan jika ada migrasi data
                if (hasMigration) {
                    saveToPrefs(context)
                }
            } catch (_: Exception) {
                cameras.clear()
            }
        } else {
            cameras.clear()
        }
        isInitialized = true
    }

    fun addCamera(context: Context, camera: Camera) {
        init(context)
        cameras.add(0, camera)
        saveToPrefs(context)
        
        // Kirim ke API PHP
        RetrofitClient.instance.addCamera(
            camera.id ?: "", 
            camera.merk ?: "-", 
            camera.tipe ?: "-", 
            camera.harga ?: "0", 
            camera.stok ?: "0", 
            camera.status ?: "Tersedia"
        ).enqueue(object : Callback<SimpleResponse> {
            override fun onResponse(call: Call<SimpleResponse>, response: Response<SimpleResponse>) {
                if (response.isSuccessful && response.body()?.success == true) {
                    android.util.Log.d("API_SYNC", "Camera berhasil disinkronkan: ${response.body()?.message}")
                } else {
                    val errorMsg = response.body()?.message ?: response.errorBody()?.string()
                    android.util.Log.e("API_SYNC", "Gagal sinkron Camera: $errorMsg")
                }
            }
            override fun onFailure(call: Call<SimpleResponse>, t: Throwable) {
                android.util.Log.e("API_SYNC", "Koneksi Error (Camera): ${t.message}")
            }
        })
    }

    fun deleteCamera(context: Context, camera: Camera) {
        init(context)
        val index = cameras.indexOfFirst { it.id == camera.id }
        if (index != -1) {
            cameras.removeAt(index)
            saveToPrefs(context)

            // Sync to API
            RetrofitClient.instance.deleteCamera(camera.id ?: "").enqueue(object : Callback<SimpleResponse> {
                override fun onResponse(call: Call<SimpleResponse>, response: Response<SimpleResponse>) {
                    if (response.isSuccessful && response.body()?.success == true) {
                        android.util.Log.d("API_SYNC", "Camera berhasil dihapus dari server")
                    }
                }
                override fun onFailure(call: Call<SimpleResponse>, t: Throwable) {}
            })
        }
    }

    fun updateCamera(context: Context, oldCamera: Camera, newCamera: Camera) {
        init(context)
        val index = cameras.indexOfFirst { it.id == oldCamera.id }
        if (index != -1) {
            cameras[index] = newCamera
            saveToPrefs(context)

            // Update ke API PHP
            RetrofitClient.instance.updateCamera(
                newCamera.id ?: "", 
                newCamera.merk ?: "-", 
                newCamera.tipe ?: "-", 
                newCamera.harga ?: "0", 
                newCamera.stok ?: "0", 
                newCamera.status ?: "Tersedia"
            ).enqueue(object : Callback<SimpleResponse> {
                override fun onResponse(call: Call<SimpleResponse>, response: Response<SimpleResponse>) {
                    if (response.isSuccessful && response.body()?.success == true) {
                        android.util.Log.d("API_SYNC", "Camera berhasil diupdate di server")
                    }
                }
                override fun onFailure(call: Call<SimpleResponse>, t: Throwable) {}
            })
        }
    }

    fun fetchCamerasFromApi(context: Context, onSuccess: (List<Camera>) -> Unit) {
        RetrofitClient.instance.getCameras().enqueue(object : Callback<ApiResponse<List<Camera>>> {
            override fun onResponse(call: Call<ApiResponse<List<Camera>>>, response: Response<ApiResponse<List<Camera>>>) {
                if (response.isSuccessful) {
                    val remoteCameras = response.body()?.data
                    if (remoteCameras != null && remoteCameras.isNotEmpty()) {
                        android.util.Log.d("API_SYNC", "Berhasil ambil ${remoteCameras.size} kamera dari server")
                        cameras.clear()
                        cameras.addAll(remoteCameras)
                        saveToPrefs(context)
                        onSuccess(cameras)
                    } else {
                        // Jika server kosong, tetap gunakan data lokal yang ada di HP agar tidak hilang
                        onSuccess(cameras)
                    }
                } else {
                    onSuccess(cameras)
                }
            }
            override fun onFailure(call: Call<ApiResponse<List<Camera>>>, t: Throwable) {
                onSuccess(cameras)
            }
        })
    }

    private fun saveToPrefs(context: Context) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val json = Gson().toJson(cameras)
        prefs.edit {
            putString(KEY_CAMERAS, json)
        }
    }

    fun getCameras(): List<Camera> = cameras
    fun getTotalUnits(): Int = cameras.sumOf { (it.stok ?: "0").toIntOrNull() ?: 0 }
    fun getAvailableUnits(): Int = cameras.filter { (it.status ?: "").contains("Tersedia", ignoreCase = true) }.sumOf { (it.stok ?: "0").toIntOrNull() ?: 0 }
    fun getRentedUnits(): Int = cameras.filter { (it.status ?: "").contains("Disewa", ignoreCase = true) }.sumOf { (it.stok ?: "0").toIntOrNull() ?: 0 }
}