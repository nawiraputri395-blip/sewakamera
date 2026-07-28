package com.ftunuja.projecttugasakhirkel5

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

data class Camera(
    val id: String = "",
    val merk: String,
    val tipe: String,
    val harga: String,
    val stok: String,
    val status: String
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
                    val currentId = try { (camera.id as String?) } catch (e: Exception) { null }
                    if (currentId.isNullOrEmpty()) {
                        hasMigration = true
                        updatedCamera = updatedCamera.copy(id = System.currentTimeMillis().toString() + (0..1000).random())
                    }
                    
                    // PAKSA Canon EOS R5 menjadi "Tersedia" jika masih "Disewa" (Sesuai permintaan user)
                    if (updatedCamera.merk == "Canon EOS R5" && updatedCamera.status.equals("Disewa", ignoreCase = true)) {
                        hasMigration = true
                        updatedCamera = updatedCamera.copy(status = "Tersedia")
                    }
                    
                    updatedCamera
                }
                
                cameras.clear()
                cameras.addAll(migratedCameras)
                
                // Simpan perubahan jika ada migrasi data
                if (hasMigration) {
                    saveToPrefs(context)
                }
            } catch (e: Exception) {
                cameras.clear()
            }
        } else {
            if (cameras.isEmpty()) {
                cameras.add(Camera("1", "Sony A7IV", "Mirrorless Full-frame", "450.000", "3", "Tersedia"))
                cameras.add(Camera("2", "Canon EOS R5", "High-Res Mirrorless", "550.000", "1", "Tersedia"))
                cameras.add(Camera("3", "FujiFilm X-T4", "APS-C Mirrorless", "250.000", "2", "Tersedia"))
                saveToPrefs(context)
            }
        }
        isInitialized = true
    }

    fun addCamera(context: Context, camera: Camera) {
        init(context)
        cameras.add(0, camera)
        saveToPrefs(context)
    }

    fun deleteCamera(context: Context, camera: Camera) {
        init(context)
        val index = cameras.indexOfFirst { it.id == camera.id }
        if (index != -1) {
            cameras.removeAt(index)
            saveToPrefs(context)
        }
    }

    fun updateCamera(context: Context, oldCamera: Camera, newCamera: Camera) {
        init(context)
        val index = cameras.indexOfFirst { it.id == oldCamera.id }
        if (index != -1) {
            cameras[index] = newCamera
            saveToPrefs(context)
        }
    }

    private fun saveToPrefs(context: Context) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val json = Gson().toJson(cameras)
        prefs.edit().putString(KEY_CAMERAS, json).apply()
    }

    fun getCameras(): List<Camera> = cameras
    fun getTotalUnits(): Int = cameras.size
    fun getAvailableUnits(): Int = cameras.count { it.status.equals("Tersedia", ignoreCase = true) }
    fun getRentedUnits(): Int = cameras.count { it.status.equals("Disewa", ignoreCase = true) }
}