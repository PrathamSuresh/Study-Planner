package com.example.batch_18_cie

import android.graphics.Paint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.ImageButton
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.card.MaterialCardView

class SlotAdapter(
    private var items: List<Slot>,
    private val onToggle: (Slot, Boolean, View) -> Unit,
    private val onMore: (Slot, View) -> Unit
) : RecyclerView.Adapter<SlotAdapter.SlotViewHolder>() {

    class SlotViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val card: MaterialCardView = view.findViewById(R.id.card)
        val vPriority: View = view.findViewById(R.id.vPriority)
        val tvTime: TextView = view.findViewById(R.id.tvTime)
        val tvSubject: TextView = view.findViewById(R.id.tvSubject)
        val tvTopic: TextView = view.findViewById(R.id.tvTopic)
        val tvPriority: TextView = view.findViewById(R.id.tvPriority)
        val cbDone: CheckBox = view.findViewById(R.id.cbDone)
        val btnMore: ImageButton = view.findViewById(R.id.btnMore)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SlotViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_slot, parent, false)
        return SlotViewHolder(view)
    }

    override fun onBindViewHolder(holder: SlotViewHolder, position: Int) {
        val slot = items[position]
        val context = holder.itemView.context

        holder.tvTime.text = slot.time
        holder.tvSubject.text = slot.subject
        holder.tvTopic.text = slot.topic
        holder.tvPriority.text = slot.priority.uppercase()

        // Priority colour for the side strip and label
        val colorRes = when (slot.priority) {
            "High" -> R.color.high
            "Low" -> R.color.low
            else -> R.color.medium
        }
        val color = ContextCompat.getColor(context, colorRes)
        holder.vPriority.setBackgroundColor(color)
        holder.tvPriority.setTextColor(color)

        // Done slots: faded card + strike-through subject
        if (slot.done) {
            holder.card.alpha = 0.55f
            holder.tvSubject.paintFlags = holder.tvSubject.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
        } else {
            holder.card.alpha = 1f
            holder.tvSubject.paintFlags = holder.tvSubject.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
        }

        // Remove old listener first, so setting isChecked does not fire it (rows are recycled)
        holder.cbDone.setOnCheckedChangeListener(null)
        holder.cbDone.isChecked = slot.done
        holder.cbDone.setOnCheckedChangeListener { _, isChecked ->
            onToggle(slot, isChecked, holder.itemView)
        }

        holder.btnMore.setOnClickListener { onMore(slot, it) }
    }

    override fun getItemCount(): Int = items.size

    fun update(newItems: List<Slot>) {
        items = newItems
        notifyDataSetChanged()
    }
}
