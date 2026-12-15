package com.example.presentation.bookdetail

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.R
import com.example.data.local.entity.ReadingSessionWithBook
import com.example.databinding.ItemReadingSessionBinding
import com.example.utils.DateUtils
import kotlin.math.max

class ReadingSessionAdapter(
    private val showBookTitle: Boolean = true
) : ListAdapter<ReadingSessionWithBook, ReadingSessionAdapter.SessionViewHolder>(SessionDiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SessionViewHolder {
        val binding = ItemReadingSessionBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return SessionViewHolder(binding, showBookTitle)
    }

    override fun onBindViewHolder(holder: SessionViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class SessionViewHolder(
        private val binding: ItemReadingSessionBinding,
        private val showBookTitle: Boolean
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: ReadingSessionWithBook) {
            val context = binding.root.context
            val session = item.session
            binding.tvSessionBookTitle.isVisible = showBookTitle
            binding.tvSessionBookTitle.text = item.book.title

            val durationMinutes = max(1L, (session.endTime - session.startTime) / 60_000L).toInt()
            binding.tvSessionSummary.text = context.getString(
                R.string.book_detail_session_format,
                session.pagesRead,
                durationMinutes
            )
            binding.tvSessionDate.text = DateUtils.formatDateTime(session.sessionDate)
        }
    }

    private object SessionDiffCallback : DiffUtil.ItemCallback<ReadingSessionWithBook>() {
        override fun areItemsTheSame(
            oldItem: ReadingSessionWithBook,
            newItem: ReadingSessionWithBook
        ): Boolean = oldItem.session.id == newItem.session.id

        override fun areContentsTheSame(
            oldItem: ReadingSessionWithBook,
            newItem: ReadingSessionWithBook
        ): Boolean = oldItem == newItem
    }
}
