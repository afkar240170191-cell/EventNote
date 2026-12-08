package com.eventnote.app.ui.groups

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.eventnote.app.data.GroupEvent
import com.eventnote.app.databinding.ItemGroupEventBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class GroupEventAdapter(
    private val canManage: (GroupEvent) -> Boolean,
    private val onEdit: (GroupEvent) -> Unit,
    private val onCancel: (GroupEvent) -> Unit
) : ListAdapter<GroupEvent, GroupEventAdapter.VH>(DIFF) {

    private val formatter = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID"))

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemGroupEventBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(binding)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(getItem(position))
    }

    inner class VH(private val binding: ItemGroupEventBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: GroupEvent) {
            binding.tvTitle.text = item.title
            binding.tvDateTime.text = formatter.format(Date(item.dateTimeMillis))
            binding.tvLocation.text = item.location.ifBlank { "-" }
            binding.tvDescription.text = item.description.ifBlank { "-" }

            val cancelled = item.status == GroupEvent.STATUS_CANCELLED
            binding.tvStatus.isVisible = cancelled

            val allowed = !cancelled && canManage(item)
            binding.layoutOwnerActions.isVisible = allowed
            binding.btnEdit.setOnClickListener { onEdit(item) }
            binding.btnCancel.setOnClickListener { onCancel(item) }
        }
    }

    private companion object {
        val DIFF = object : DiffUtil.ItemCallback<GroupEvent>() {
            override fun areItemsTheSame(oldItem: GroupEvent, newItem: GroupEvent) = oldItem.id == newItem.id
            override fun areContentsTheSame(oldItem: GroupEvent, newItem: GroupEvent) = oldItem == newItem
        }
    }
}
