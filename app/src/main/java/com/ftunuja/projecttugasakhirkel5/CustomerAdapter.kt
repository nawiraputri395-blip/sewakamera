package com.ftunuja.projecttugasakhirkel5

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class CustomerAdapter(
    private var customers: MutableList<Customer>,
    private val onDelete: (Customer) -> Unit,
    private val onEdit: (Customer) -> Unit
) : RecyclerView.Adapter<CustomerAdapter.CustomerViewHolder>() {

    class CustomerViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvInitials: TextView = view.findViewById(R.id.tvInitials)
        val tvName: TextView = view.findViewById(R.id.tvCustomerName)
        val tvPhone: TextView = view.findViewById(R.id.tvCustomerPhone)
        val tvKtp: TextView = view.findViewById(R.id.tvCustomerKtp)
        val tvAddress: TextView = view.findViewById(R.id.tvCustomerAddress)
        val btnDelete: ImageView = view.findViewById(R.id.btnDelete)
        val btnEdit: ImageView = view.findViewById(R.id.btnEdit)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CustomerViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_customer, parent, false)
        return CustomerViewHolder(view)
    }

    override fun onBindViewHolder(holder: CustomerViewHolder, position: Int) {
        val customer = customers[position]
        holder.tvInitials.text = customer.initials
        holder.tvName.text = customer.nama
        holder.tvPhone.text = customer.telepon
        holder.tvKtp.text = customer.ktp
        holder.tvAddress.text = customer.alamat

        holder.btnDelete.setOnClickListener { onDelete(customer) }
        holder.btnEdit.setOnClickListener { onEdit(customer) }
    }

    override fun getItemCount() = customers.size

    fun updateData(newCustomers: List<Customer>) {
        customers = newCustomers.toMutableList()
        notifyDataSetChanged()
    }
}