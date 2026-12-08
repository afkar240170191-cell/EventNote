package com.eventnote.app.ui.main

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.eventnote.app.data.Event
import com.eventnote.app.databinding.ItemEventBinding
import com.eventnote.app.util.DateUtils

class EventAdapter(private val onClick: (Event) -> Unit) :
    ListAdapter<Event, EventAdapter.ViewHolder>(Diff) {

    class ViewHolder(val binding: ItemEventBinding) : RecyclerView.ViewHolder(binding.root)

    /** Posisi tertinggi yang sudah dianimasikan, agar item tidak beranimasi ulang saat di-scroll. */
    private var lastAnimated = -1

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        ViewHolder(ItemEventBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val event = getItem(position)
        with(holder.binding) {
            tvTitle.text = event.title
            tvCategory.text = event.category
            tvDateTime.text = DateUtils.formatDateTime(event.dateTime)
            tvLocation.text = event.location
            ivReminder.isVisible = event.reminder
            root.setOnClickListener { onClick(event) }
        }
        animateEntrance(holder.itemView, position)
    }

    override fun onViewRecycled(holder: ViewHolder) {
        resetView(holder.itemView)
    }

    /**
     * Efek 3D: kartu "jatuh" miring dari atas lalu mendatar. Hanya memakai properti
     * alpha, translationY, dan rotationX yang dirender langsung oleh GPU (RenderThread),
     * sehingga tetap mulus di 60 fps atau lebih.
     */
    private fun animateEntrance(v: View, position: Int) {
        v.animate().cancel()
        if (position <= lastAnimated) {
            resetView(v)
            return
        }
        lastAnimated = position

        val density = v.resources.displayMetrics.density
        v.cameraDistance = 8000f * density
        v.pivotY = 0f
        v.alpha = 0f
        v.translationY = 28f * density
        v.rotationX = -18f
        v.animate()
            .alpha(1f)
            .translationY(0f)
            .rotationX(0f)
            .setStartDelay(minOf(position, 6) * 45L)
            .setDuration(380L)
            .setInterpolator(DecelerateInterpolator(1.6f))
            .withLayer()
            .withEndAction { v.pivotY = v.height / 2f }
            .start()
    }

    private fun resetView(v: View) {
        v.animate().cancel()
        v.alpha = 1f
        v.translationY = 0f
        v.rotationX = 0f
        v.pivotY = v.height / 2f
    }

    private object Diff : DiffUtil.ItemCallback<Event>() {
        override fun areItemsTheSame(a: Event, b: Event) = a.id == b.id
        override fun areContentsTheSame(a: Event, b: Event) = a == b
    }
}
