package com.example.janaushadhifinder

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton

class StoreAdapter(
    private var stores: List<Store>,
    private val onDirectionsClick: (Store) -> Unit
) : RecyclerView.Adapter<StoreAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvName: TextView = view.findViewById(R.id.tvStoreName)
        val tvAddress: TextView = view.findViewById(R.id.tvStoreAddress)
        val tvDistance: TextView = view.findViewById(R.id.tvDistance)
        val tvStatus: TextView = view.findViewById(R.id.tvStatus)
        val btnDirections: MaterialButton = view.findViewById(R.id.btnDirections)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_store, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val store = stores[position]
        holder.tvName.text = store.name
        holder.tvAddress.text = store.address
        holder.tvDistance.text = store.distance
        holder.tvStatus.text = if (store.isOpen) "OPEN NOW" else "CLOSED"
        holder.tvStatus.setTextColor(if (store.isOpen) 0xFF22C55E.toInt() else 0xFFEF4444.toInt())
        
        holder.btnDirections.setOnClickListener { onDirectionsClick(store) }
    }

    override fun getItemCount() = stores.size

    fun updateList(newList: List<Store>) {
        val diffResult = DiffUtil.calculateDiff(StoreDiffCallback(this.stores, newList))
        this.stores = newList
        diffResult.dispatchUpdatesTo(this)
    }
}

class StoreDiffCallback(
    private val oldList: List<Store>,
    private val newList: List<Store>
) : DiffUtil.Callback() {
    override fun getOldListSize(): Int = oldList.size
    override fun getNewListSize(): Int = newList.size
    override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
        return oldList[oldItemPosition].id == newList[newItemPosition].id
    }
    override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
        return oldList[oldItemPosition] == newList[newItemPosition]
    }
}
