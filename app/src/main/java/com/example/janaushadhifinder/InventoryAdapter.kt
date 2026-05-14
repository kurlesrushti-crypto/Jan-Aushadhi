package com.example.janaushadhifinder

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class InventoryAdapter(
    private var items: List<MedicineEntity>,
    private val onRemove: (MedicineEntity) -> Unit
) : RecyclerView.Adapter<InventoryAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvBrandName: TextView = view.findViewById(R.id.tvBrandName)
        val tvGenericName: TextView = view.findViewById(R.id.tvGenericName)
        val tvTotalPrice: TextView = view.findViewById(R.id.tvTotalPrice)
        val btnMinus: ImageButton = view.findViewById(R.id.btnMinus)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_inventory, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        holder.tvBrandName.text = item.name.uppercase()
        holder.tvGenericName.text = item.category.uppercase()
        holder.tvTotalPrice.text = "₹%.2f".format(item.genericPrice)
        holder.btnMinus.setOnClickListener { onRemove(item) }
    }

    override fun getItemCount() = items.size

    fun updateList(newList: List<MedicineEntity>) {
        this.items = newList
        notifyDataSetChanged()
    }
}
