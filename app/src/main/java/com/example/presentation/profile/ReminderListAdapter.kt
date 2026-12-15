package com.example.presentation.profile

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.data.local.entity.ReminderEntity
import com.example.databinding.ItemReminderBinding
import com.example.notifications.ReminderWeekday

class ReminderListAdapter(
    private val onReminderClick: (ReminderEntity) -> Unit,
    private val onToggleEnabled: (ReminderEntity, Boolean) -> Unit,
    private val onDeleteClick: (ReminderEntity) -> Unit
) : ListAdapter<ReminderEntity, ReminderListAdapter.ReminderViewHolder>(ReminderDiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ReminderViewHolder {
        val binding = ItemReminderBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ReminderViewHolder(binding, onReminderClick, onToggleEnabled, onDeleteClick)
    }

    override fun onBindViewHolder(holder: ReminderViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class ReminderViewHolder(
        private val binding: ItemReminderBinding,
        private val onReminderClick: (ReminderEntity) -> Unit,
        private val onToggleEnabled: (ReminderEntity, Boolean) -> Unit,
        private val onDeleteClick: (ReminderEntity) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(reminder: ReminderEntity) {
            binding.tvReminderTime.text = reminder.reminderTime
            binding.tvReminderDays.text =
                ReminderWeekday.formatRepeatDaysSummary(reminder.repeatDays)

            binding.switchReminderItem.setOnCheckedChangeListener(null)
            binding.switchReminderItem.isChecked = reminder.isEnabled
            binding.switchReminderItem.setOnCheckedChangeListener { _, isChecked ->
                onToggleEnabled(reminder, isChecked)
            }

            binding.btnDeleteReminder.setOnClickListener {
                onDeleteClick(reminder)
            }
            binding.root.setOnClickListener {
                onReminderClick(reminder)
            }
        }
    }

    private object ReminderDiffCallback : DiffUtil.ItemCallback<ReminderEntity>() {
        override fun areItemsTheSame(oldItem: ReminderEntity, newItem: ReminderEntity): Boolean =
            oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: ReminderEntity, newItem: ReminderEntity): Boolean =
            oldItem == newItem
    }
}
