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
        holder.tvStatus.text = camera.status
        holder.tvName.text = camera.merk
        holder.tvType.text = camera.tipe
        holder.tvPrice.text = "Rp ${camera.harga}"
        holder.tvStock.text = camera.stok

        // Color status tag and show/hide renter info
        if (camera.status.equals("Disewa", ignoreCase = true)) {
            holder.tvStatus.setBackgroundResource(R.drawable.bg_status_tag_disewa)
            holder.tvStatus.setTextColor(android.graphics.Color.RED)
            
            // Cari data penyewa dari transaksi yang masih berlangsung
            val transaction = TransactionRepository.getTransactions().find { 
                it.cameraName.equals("${camera.merk} ${camera.tipe}", ignoreCase = true) && 
                it.status.equals("BERLANGSUNG", ignoreCase = true)
            }
            
            if (transaction != null) {
                holder.tvRenterName.text = "Penyewa: ${transaction.customerName}"
                holder.tvRenterName.visibility = View.VISIBLE
            } else {
                holder.tvRenterName.visibility = View.GONE
            }
        } else {
            holder.tvStatus.setBackgroundResource(R.drawable.bg_status_tag)
            holder.tvStatus.setTextColor(android.graphics.Color.parseColor("#1A73E8"))
            holder.tvRenterName.visibility = View.GONE
        }

        holder.btnDelete.setOnClickListener { onDelete(camera) }
        holder.btnEdit.setOnClickListener { onEdit(camera) }
    }

    override fun getItemCount() = cameras.size

    fun updateData(newCameras: List<Camera>) {
        cameras = newCameras.toMutableList()
        notifyDataSetChanged()
    }
}