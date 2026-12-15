package com.example.presentation.journal

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.R
import com.example.data.local.entity.JournalWithBook
import com.example.databinding.ItemJournalBinding
import com.example.presentation.common.StatusLabelMapper
import com.example.utils.DateUtils

class JournalListAdapter(
    private val onJournalClick: (JournalWithBook) -> Unit,
    private val onFavoriteToggle: (JournalWithBook) -> Unit
) : ListAdapter<JournalWithBook, JournalListAdapter.JournalViewHolder>(JournalDiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): JournalViewHolder {
        val binding = ItemJournalBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return JournalViewHolder(binding, onJournalClick, onFavoriteToggle)
    }

    override fun onBindViewHolder(holder: JournalViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class JournalViewHolder(
        private val binding: ItemJournalBinding,
        private val onJournalClick: (JournalWithBook) -> Unit,
        private val onFavoriteToggle: (JournalWithBook) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: JournalWithBook) {
            val context = binding.root.context
            val entry = item.journal

            binding.tvJournalType.text = StatusLabelMapper.journalTypeLabel(context, entry.entryType)
            binding.tvJournalTitle.text = entry.title

            val bookLabel = buildString {
                item.book?.let { append(it.title) }
                if (entry.chapter.isNotBlank()) {
                    if (isNotEmpty()) append(" • ")
                    append(entry.chapter)
                }
                entry.page?.let { p ->
                    if (isNotEmpty()) append(" • ")
                    append("Hal. $p")
                }
            }
            binding.tvJournalBook.isVisible = bookLabel.isNotBlank()
            binding.tvJournalBook.text = bookLabel

            val quote = entry.quoteText
            binding.tvJournalQuote.isVisible = !quote.isNullOrBlank()
            binding.tvJournalQuote.text = if (!quote.isNullOrBlank()) "“$quote”" else ""

            binding.tvJournalSnippet.isVisible = entry.content.isNotBlank()
            binding.tvJournalSnippet.text = entry.content

            binding.tvJournalDate.text = DateUtils.formatDate(entry.journalDate)
            binding.btnJournalFavorite.setImageResource(
                if (entry.isFavorite) R.drawable.ic_star_filled_24 else R.drawable.ic_star_outline_24
            )

            binding.btnJournalFavorite.setOnClickListener { onFavoriteToggle(item) }
            binding.root.setOnClickListener { onJournalClick(item) }
        }
    }

    private object JournalDiffCallback : DiffUtil.ItemCallback<JournalWithBook>() {
        override fun areItemsTheSame(oldItem: JournalWithBook, newItem: JournalWithBook): Boolean =
            oldItem.journal.id == newItem.journal.id

        override fun areContentsTheSame(oldItem: JournalWithBook, newItem: JournalWithBook): Boolean =
            oldItem == newItem
    }
}
