package com.example.presentation.achievements

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.R
import com.example.databinding.ItemAchievementBinding
import com.example.domain.model.RoyalAchievement
import com.example.presentation.common.StatusLabelMapper

class AchievementAdapter(
    private val onAchievementClick: (RoyalAchievement) -> Unit = {}
) : ListAdapter<RoyalAchievement, AchievementAdapter.AchievementViewHolder>(AchievementDiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AchievementViewHolder {
        val binding = ItemAchievementBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return AchievementViewHolder(binding, onAchievementClick)
    }

    override fun onBindViewHolder(holder: AchievementViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class AchievementViewHolder(
        private val binding: ItemAchievementBinding,
        private val onAchievementClick: (RoyalAchievement) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(achievement: RoyalAchievement) {
            val context = binding.root.context
            binding.tvAchievementTitle.text = achievement.title
            binding.tvAchievementRoyalTitle.text = achievement.royalTitle
            binding.tvAchievementDescription.text = achievement.description
            binding.tvAchievementProgress.text = achievement.progressLabel
            binding.progressAchievement.progress = achievement.progressPercent

            binding.ivAchievementIcon.setImageResource(
                StatusLabelMapper.achievementIconRes(achievement.iconKey, achievement.isUnlocked)
            )

            binding.tvAchievementStatus.text = context.getString(
                if (achievement.isUnlocked) R.string.achievement_unlocked else R.string.achievement_locked
            )
            binding.tvAchievementStatus.setTextColor(
                ContextCompat.getColor(
                    context,
                    if (achievement.isUnlocked) R.color.lembara_success else R.color.lembara_muted_ink
                )
            )
            binding.root.alpha = if (achievement.isUnlocked) 1.0f else 0.78f
            binding.root.setOnClickListener { onAchievementClick(achievement) }
        }
    }

    private object AchievementDiffCallback : DiffUtil.ItemCallback<RoyalAchievement>() {
        override fun areItemsTheSame(
            oldItem: RoyalAchievement,
            newItem: RoyalAchievement
        ): Boolean = oldItem.id == newItem.id

        override fun areContentsTheSame(
            oldItem: RoyalAchievement,
            newItem: RoyalAchievement
        ): Boolean = oldItem == newItem
    }
}
