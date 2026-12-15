package com.example.presentation.collection

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.example.R
import com.example.data.local.entity.BookEntity
import com.example.databinding.ItemBookBinding
import com.example.domain.model.ReadingStatus
import com.example.presentation.common.StatusLabelMapper

class BookListAdapter(
    private val onBookClick: (BookEntity) -> Unit
) : ListAdapter<BookEntity, BookListAdapter.BookViewHolder>(BookDiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BookViewHolder {
        val binding = ItemBookBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return BookViewHolder(binding, onBookClick)
    }

    override fun onBindViewHolder(holder: BookViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class BookViewHolder(
        private val binding: ItemBookBinding,
        private val onBookClick: (BookEntity) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(book: BookEntity) {
            val context = binding.root.context
            binding.tvBookTitle.text = book.title
            binding.tvBookAuthor.text = book.author
            binding.tvBookStatus.text = StatusLabelMapper.readingStatusLabel(context, book.readingStatus)

            val statusTextColor = when (book.readingStatus) {
                ReadingStatus.COMPLETED -> R.color.lembara_success
                ReadingStatus.CURRENTLY_READING -> R.color.lembara_olive
                ReadingStatus.PAUSED -> R.color.lembara_gold
                ReadingStatus.WANT_TO_READ -> R.color.lembara_muted_ink
            }
            binding.tvBookStatus.setTextColor(ContextCompat.getColor(context, statusTextColor))

            val percent = if (book.totalPages > 0) {
                ((book.currentPage.toFloat() / book.totalPages) * 100f).toInt().coerceIn(0, 100)
            } else {
                0
            }
            binding.progressBook.progress = percent
            binding.tvBookProgress.text = context.getString(
                R.string.book_progress_format,
                book.currentPage,
                book.totalPages,
                percent
            )

            if (!book.coverUri.isNullOrBlank()) {
                binding.ivBookCover.load(book.coverUri) {
                    placeholder(R.drawable.ic_book_placeholder_24)
                    error(R.drawable.ic_book_placeholder_24)
                }
            } else {
                binding.ivBookCover.setImageResource(R.drawable.ic_book_placeholder_24)
            }

            binding.root.setOnClickListener { onBookClick(book) }
        }
    }

    private object BookDiffCallback : DiffUtil.ItemCallback<BookEntity>() {
        override fun areItemsTheSame(oldItem: BookEntity, newItem: BookEntity): Boolean =
            oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: BookEntity, newItem: BookEntity): Boolean =
            oldItem == newItem
    }
}
