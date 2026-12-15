package com.example.presentation.bookdetail

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import coil.load
import com.example.LembaraApplication
import com.example.R
import com.example.data.local.entity.BookEntity
import com.example.databinding.DialogLogProgressBinding
import com.example.databinding.FragmentBookDetailBinding
import com.example.domain.model.ReadingStatus
import com.example.presentation.common.LembaraViewModelFactory
import com.example.presentation.common.NavArgs
import com.example.presentation.common.StatusLabelMapper
import com.example.presentation.common.safeNavigate
import com.example.presentation.journal.JournalListAdapter
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class BookDetailFragment : Fragment() {

    private var _binding: FragmentBookDetailBinding? = null
    private val binding get() = _binding!!

    private val bookId: Long by lazy {
        arguments?.getLong(NavArgs.ARG_BOOK_ID, -1L) ?: -1L
    }

    private val viewModel: BookDetailViewModel by viewModels {
        val app = requireActivity().application as LembaraApplication
        LembaraViewModelFactory {
            BookDetailViewModel(
                bookId = bookId,
                authRepository = app.authRepository,
                bookRepository = app.bookRepository,
                readingSessionRepository = app.readingSessionRepository,
                journalRepository = app.journalRepository
            )
        }
    }

    private lateinit var journalAdapter: JournalListAdapter
    private lateinit var sessionAdapter: ReadingSessionAdapter
    private var currentBook: BookEntity? = null
    private var isUpdatingStatusChips = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentBookDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerViews()
        setupActions()
        observeUiState()
    }

    private fun setupRecyclerViews() {
        journalAdapter = JournalListAdapter(
            onJournalClick = { item ->
                findNavController().safeNavigate(
                    R.id.journalDetailFragment,
                    bundleOf(NavArgs.ARG_JOURNAL_ID to item.journal.id),
                    expectedCurrentId = R.id.bookDetailFragment
                )
            },
            onFavoriteToggle = { item ->
                viewModel.toggleJournalFavorite(item)
            }
        )
        binding.rvDetailJournals.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = journalAdapter
        }

        sessionAdapter = ReadingSessionAdapter(showBookTitle = false)
        binding.rvDetailSessions.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = sessionAdapter
        }
    }

    private fun setupActions() {
        binding.btnLogProgress.setOnClickListener {
            currentBook?.let { showLogProgressDialog(it) }
        }

        binding.btnDetailWriteJournal.setOnClickListener {
            findNavController().safeNavigate(
                R.id.journalEditorFragment,
                bundleOf(NavArgs.ARG_PRESET_BOOK_ID to bookId),
                expectedCurrentId = R.id.bookDetailFragment
            )
        }

        binding.btnEditBook.setOnClickListener {
            findNavController().safeNavigate(
                R.id.bookFormFragment,
                bundleOf(NavArgs.ARG_BOOK_ID to bookId),
                expectedCurrentId = R.id.bookDetailFragment
            )
        }

        binding.btnDeleteBook.setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.book_detail_delete_title)
                .setMessage(R.string.book_detail_delete_message)
                .setPositiveButton(R.string.action_delete) { _, _ ->
                    viewModel.deleteBook()
                }
                .setNegativeButton(R.string.action_cancel, null)
                .show()
        }

        binding.chipGroupDetailStatus.setOnCheckedStateChangeListener { _, checkedIds ->
            if (isUpdatingStatusChips) return@setOnCheckedStateChangeListener
            val status = when (checkedIds.firstOrNull()) {
                R.id.chip_detail_want -> ReadingStatus.WANT_TO_READ
                R.id.chip_detail_reading -> ReadingStatus.CURRENTLY_READING
                R.id.chip_detail_completed -> ReadingStatus.COMPLETED
                R.id.chip_detail_paused -> ReadingStatus.PAUSED
                else -> return@setOnCheckedStateChangeListener
            }
            viewModel.updateStatus(status)
        }
    }

    private fun observeUiState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.uiState.collect { state ->
                        when (state) {
                            is BookDetailUiState.Loading -> {
                                binding.progressBookDetail.isVisible = true
                                binding.layoutBookDetailContent.isVisible = false
                                binding.tvBookDetailError.isVisible = false
                            }
                            is BookDetailUiState.Content -> {
                                binding.progressBookDetail.isVisible = false
                                binding.tvBookDetailError.isVisible = false
                                binding.layoutBookDetailContent.isVisible = true
                                bindContent(state)
                            }
                            is BookDetailUiState.Error -> {
                                binding.progressBookDetail.isVisible = false
                                binding.layoutBookDetailContent.isVisible = false
                                binding.tvBookDetailError.isVisible = true
                                binding.tvBookDetailError.text = state.message
                            }
                        }
                    }
                }
                launch {
                    viewModel.messageEvent.collect { message ->
                        if (message != null) {
                            Snackbar.make(binding.root, message, Snackbar.LENGTH_SHORT).show()
                            viewModel.consumeMessageEvent()
                        }
                    }
                }
                launch {
                    viewModel.deletedEvent.collect { deleted ->
                        if (deleted) {
                            Snackbar.make(binding.root, R.string.book_detail_deleted, Snackbar.LENGTH_SHORT).show()
                            findNavController().popBackStack()
                        }
                    }
                }
            }
        }
    }

    private fun bindContent(content: BookDetailUiState.Content) {
        val book = content.details.book
        currentBook = book

        binding.tvDetailTitle.text = book.title
        binding.tvDetailAuthor.text = book.author
        binding.tvDetailPublisher.text = if (book.publisher.isNotBlank()) {
            getString(R.string.book_detail_publisher_format, book.publisher)
        } else {
            getString(R.string.book_detail_no_publisher)
        }
        binding.tvDetailDescription.text = book.description.ifBlank {
            getString(R.string.book_detail_no_description)
        }

        if (!book.coverUri.isNullOrBlank()) {
            binding.ivDetailCover.load(book.coverUri) {
                placeholder(R.drawable.ic_book_placeholder_24)
                error(R.drawable.ic_book_placeholder_24)
            }
        } else {
            binding.ivDetailCover.setImageResource(R.drawable.ic_book_placeholder_24)
        }

        binding.tvDetailStatusBadge.text =
            StatusLabelMapper.readingStatusLabel(requireContext(), book.readingStatus)
        val badgeColor = when (book.readingStatus) {
            ReadingStatus.COMPLETED -> R.color.lembara_success
            ReadingStatus.CURRENTLY_READING -> R.color.lembara_olive
            ReadingStatus.PAUSED -> R.color.lembara_gold
            ReadingStatus.WANT_TO_READ -> R.color.lembara_muted_ink
        }
        binding.tvDetailStatusBadge.setTextColor(ContextCompat.getColor(requireContext(), badgeColor))

        val percent = if (book.totalPages > 0) {
            ((book.currentPage.toFloat() / book.totalPages) * 100f).toInt().coerceIn(0, 100)
        } else {
            0
        }
        binding.progressDetailPages.progress = percent
        binding.tvDetailProgress.text = getString(
            R.string.book_progress_format,
            book.currentPage,
            book.totalPages,
            percent
        )

        val targetChipId = when (book.readingStatus) {
            ReadingStatus.WANT_TO_READ -> R.id.chip_detail_want
            ReadingStatus.CURRENTLY_READING -> R.id.chip_detail_reading
            ReadingStatus.COMPLETED -> R.id.chip_detail_completed
            ReadingStatus.PAUSED -> R.id.chip_detail_paused
        }
        if (binding.chipGroupDetailStatus.checkedChipId != targetChipId) {
            isUpdatingStatusChips = true
            binding.chipGroupDetailStatus.check(targetChipId)
            isUpdatingStatusChips = false
        }

        journalAdapter.submitList(content.journalItems)
        binding.rvDetailJournals.isVisible = content.journalItems.isNotEmpty()
        binding.tvDetailNoJournals.isVisible = content.journalItems.isEmpty()

        sessionAdapter.submitList(content.sessionItems)
        binding.rvDetailSessions.isVisible = content.sessionItems.isNotEmpty()
        binding.tvDetailNoSessions.isVisible = content.sessionItems.isEmpty()
    }

    private fun showLogProgressDialog(book: BookEntity) {
        val dialogBinding = DialogLogProgressBinding.inflate(layoutInflater)
        dialogBinding.tilDialogCurrentPage.hint =
            getString(R.string.book_detail_progress_current_hint, book.totalPages)
        dialogBinding.etDialogCurrentPage.setText(book.currentPage.toString())
        dialogBinding.etDialogDuration.setText("20")

        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.book_detail_progress_dialog_title)
            .setView(dialogBinding.root)
            .setPositiveButton(R.string.action_save, null)
            .setNegativeButton(R.string.action_cancel, null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val page = dialogBinding.etDialogCurrentPage.text?.toString()?.trim()?.toIntOrNull()
                val duration = dialogBinding.etDialogDuration.text?.toString()?.trim()?.toIntOrNull()

                var hasError = false
                if (page == null || page !in 0..book.totalPages) {
                    dialogBinding.tilDialogCurrentPage.error =
                        getString(R.string.book_detail_progress_invalid_page, book.totalPages)
                    hasError = true
                } else {
                    dialogBinding.tilDialogCurrentPage.error = null
                }

                if (duration == null || duration <= 0) {
                    dialogBinding.tilDialogDuration.error =
                        getString(R.string.book_detail_progress_invalid_duration)
                    hasError = true
                } else {
                    dialogBinding.tilDialogDuration.error = null
                }

                if (!hasError && page != null && duration != null) {
                    viewModel.recordReadingProgress(page, duration)
                    dialog.dismiss()
                }
            }
        }
        dialog.show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
