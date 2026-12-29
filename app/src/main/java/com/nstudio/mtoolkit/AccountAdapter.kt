package com.nstudio.mtoolkit

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.nstudio.mtoolkit.databinding.ItemAccountBinding

class AccountAdapter(
    private var items: List<FbAccount>,
    private var activeUid: String?,
    private var liveMap: Map<String, String>,
    private val onSelect: (FbAccount) -> Unit,
    private val onDelete: (FbAccount) -> Unit
) : RecyclerView.Adapter<AccountAdapter.ViewHolder>() {

    class ViewHolder(val binding: ItemAccountBinding) : RecyclerView.ViewHolder(binding.root)

    fun update(newItems: List<FbAccount>, newActiveUid: String?, newLiveMap: Map<String, String>) {
        items = newItems
        activeUid = newActiveUid
        liveMap = newLiveMap
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemAccountBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val acc = items[position]
        val isActive = acc.uid == activeUid
        val liveTag = liveMap[acc.uid]?.let { " • $it" } ?: ""
        holder.binding.accountLabel.text = "${acc.label} (${acc.uid})"
        holder.binding.accountStatus.text = (if (isActive) "ĐANG DÙNG" else "Chạm để chọn") + liveTag
        holder.binding.root.setOnClickListener { onSelect(acc) }
        holder.binding.deleteAccountButton.setOnClickListener { onDelete(acc) }
    }

    override fun getItemCount(): Int = items.size
}
