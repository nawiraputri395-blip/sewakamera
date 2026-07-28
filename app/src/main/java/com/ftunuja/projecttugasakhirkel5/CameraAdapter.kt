package com.ftunuja.projecttugasakhirkel5

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class CameraAdapter(
    private var cameras: MutableList<Camera>,
    private val onDelete: (Camera) -> Unit,
    private val onEdit: (Camera) -> Unit
) : RecyclerView.Adapter<CameraAdapter.CameraViewHolder>() {

    class CameraViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvStatus: TextView = view.findViewById(R.id.tvStatusTag)
        val tvName: TextView = view.findViewById(R.id.tvCameraName)
        val tvType: TextView = view.findViewById(R.id.tvCameraType)
        val tvPrice: TextView = view.findViewById(R.id.tvCameraPrice)
        val tvStock: TextView = view.findViewById(R.id.tvCameraStock)
        val tvRenterName: TextView = view.findViewById(R.id.tvRenterName)
        val btnDelete: ImageView = view.findViewById(R.id.btnDelete)
        val btnEdit: ImageView = view.findViewById(R.id.btnEdit)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CameraViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_camera, parent, false)
        return CameraViewHolder(view)
    }

    override fun onBindViewHolder(holder: CameraViewHolder, position: Int) {
        val camera = cameras[position]
        holder.tvStatus.text = camera.status ?: "-"
        holder.tvName.text = camera.merk ?: "-"
        holder.tvType.text = camera.tipe ?: "-"
        
        val harga = camera.harga ?: "0"
        // Format harga jika berupa angka murni
        val displayPrice = if (harga.isNotEmpty() && harga.all { it.isDigit() }) {
            try {
                val priceLong = harga.toLong()
                val localeID = java.util.Locale("id", "ID")
                val format = java.text.NumberFormat.getNumberInstance(localeID)
                "Rp ${format.format(priceLong)}"
            } catch (e: Exception) {
                "Rp $harga"
            }
        } else if (!harga.startsWith("Rp")) {
            "Rp $harga"
        } else {
            harga
        }
        
        holder.tvPrice.text = displayPrice
        holder.tvStock.text = camera.stok ?: "0"

        // Color status tag
        if (camera.status?.equals("Disewa", ignoreCase = true) == true) {
            holder.tvStatus.setBackgroundResource(R.drawable.bg_status_tag_disewa)
            holder.tvStatus.setTextColor(android.graphics.Color.RED)
        } else {
            holder.tvStatus.setBackgroundResource(R.drawable.bg_status_tag)
            holder.tvStatus.setTextColor(android.graphics.Color.parseColor("#1A73E8"))
        }
        
        // Sembunyikan info penyewa (kembali ke desain awal)
        holder.tvRenterName.visibility = View.GONE

        holder.btnDelete.setOnClickListener { onDelete(camera) }
        holder.btnEdit.setOnClickListener { onEdit(camera) }
    }

    override fun getItemCount() = cameras.size

    fun updateData(newCameras: List<Camera>) {
        cameras = newCameras.toMutableList()
        notifyDataSetChanged()
    }
}