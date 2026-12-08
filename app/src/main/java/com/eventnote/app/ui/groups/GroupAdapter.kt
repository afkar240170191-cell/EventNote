package com.eventnote.app.ui.groups

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.eventnote.app.data.GroupItem
import com.eventnote.app.databinding.ItemGroupBinding

class GroupAdapter(
    private val onClick: (GroupItem) -> Unit
) : ListAdapter<GroupItem, GroupAdapter.VH>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemGroupBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(binding)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(getItem(position))
    }

    inner class VH(private val binding: ItemGroupBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: GroupItem) {
            binding.tvGroupName.text = item.name
            binding.tvGroupDesc.text = item.description.ifBlank { "-" }
            binding.tvInviteCode.text = "Kode: ${item.inviteCode}"
            binding.root.setOnClickListener { onClick(item) }
        }
    }

    private companion object {
        val DIFF = object : DiffUtil.ItemCallback<GroupItem>() {
            override fun areItemsTheSame(oldItem: GroupItem, newItem: GroupItem) = oldItem.id == newItem.id
            override fun areContentsTheSame(oldItem: GroupItem, newItem: GroupItem) = oldItem == newItem
        }
    }
}
