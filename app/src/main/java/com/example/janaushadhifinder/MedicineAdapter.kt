package com.example.janaushadhifinder

import android.graphics.Paint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView

class MedicineAdapter(
    private var filteredList: List<Medicine> = emptyList(),
    private val onAddToSavings: (Medicine) -> Unit,
    private val onAddToRefill: (Medicine) -> Unit,
    private val onStockCheck: (Medicine) -> Unit
) : RecyclerView.Adapter<MedicineAdapter.MedicineViewHolder>() {

    class MedicineViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvBrandName: TextView = itemView.findViewById(R.id.tvBrandName)
        val tvGenericName: TextView = itemView.findViewById(R.id.tvGenericName)
        val tvBrandPrice: TextView = itemView.findViewById(R.id.tvBrandPrice)
        val tvGenericPrice: TextView = itemView.findViewById(R.id.tvGenericPrice)
        val tvDosage: TextView = itemView.findViewById(R.id.tvDosage)
        val btnAddSavings: Button = itemView.findViewById(R.id.btnAddSavings)
        val btnStockCheck: Button = itemView.findViewById(R.id.btnStockCheck)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MedicineViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_medicine, parent, false)
        return MedicineViewHolder(view)
    }

    override fun onBindViewHolder(holder: MedicineViewHolder, position: Int) {
        val medicine = filteredList[position]
        holder.tvBrandName.text = medicine.brandName.uppercase()
        holder.tvGenericName.text = medicine.genericName.uppercase()
        
        holder.tvBrandPrice.text = "₹%.2f".format(medicine.brandPrice)
        holder.tvBrandPrice.paintFlags = holder.tvBrandPrice.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
        
        holder.tvGenericPrice.text = "₹%.0f".format(medicine.genericPrice)
        holder.tvDosage.text = "DOSAGE: 500MG"

        holder.btnAddSavings.setOnClickListener { onAddToSavings(medicine) }
        holder.btnStockCheck.setOnClickListener { onStockCheck(medicine) }
        
        holder.itemView.setOnLongClickListener {
            onAddToRefill(medicine)
            true
        }
    }

    override fun getItemCount(): Int = filteredList.size

    fun updateList(newList: List<Medicine>) {
        val diffResult = DiffUtil.calculateDiff(object : DiffUtil.Callback() {
            override fun getOldListSize(): Int = filteredList.size
            override fun getNewListSize(): Int = newList.size
            override fun areItemsTheSame(oldPos: Int, newPos: Int): Boolean = filteredList[oldPos].id == newList[newPos].id
            override fun areContentsTheSame(oldPos: Int, newPos: Int): Boolean = filteredList[oldPos] == newList[newPos]
        })
        this.filteredList = newList
        diffResult.dispatchUpdatesTo(this)
    }
}
