package com.nstudio.mtoolkit

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.nstudio.mtoolkit.databinding.ItemToolBinding

class ToolAdapter(
    private var items: List<ToolItem>,
    private val onClick: (ToolItem) -> Unit
) : RecyclerView.Adapter<ToolAdapter.ViewHolder>() {

    class ViewHolder(val binding: ItemToolBinding) : RecyclerView.ViewHolder(binding.root)

    fun updateItems(newItems: List<ToolItem>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemToolBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        holder.binding.toolIcon.text = item.iconText
        holder.binding.toolTitle.text = item.title
        holder.binding.toolDescription.text = item.description
        holder.binding.root.setOnClickListener { onClick(item) }
    }

    override fun getItemCount(): Int = items.size
}
