package com.example.presentation.bookform

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import coil.load
import com.example.LembaraApplication
import com.example.R
import com.example.databinding.FragmentBookFormBinding
import com.example.domain.model.ReadingStatus
import com.example.presentation.common.LembaraViewModelFactory
import com.example.presentation.common.NavArgs
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class BookFormFragment : Fragment() {

    private var _binding: FragmentBookFormBinding? = null
    private val binding get() = _binding!!

    private val viewModel: BookFormViewModel by viewModels {
        val app = requireActivity().application as LembaraApplication
        LembaraViewModelFactory {
            BookFormViewModel(
                authRepository = app.authRepository,
                bookRepository = app.bookRepository
            )
        }
    }

    private var populatedFromLoadedBook = false
    private var isUpdatingStatusChips = false

    private val pickCoverLauncher = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            try {
                requireContext().contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
                // Non-persistable URI can still be used during current lifecycle
            }
            viewModel.setCoverUri(uri.toString())
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentBookFormBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        populatedFromLoadedBook = savedInstanceState?.getBoolean(KEY_POPULATED, false) ?: false

        val bookId = arguments?.getLong(NavArgs.ARG_BOOK_ID, -1L) ?: -1L
        if (bookId > 0L) {
            (requireActivity() as? AppCompatActivity)?.supportActionBar?.title =
                getString(R.string.title_edit_book)
            viewModel.loadBookIfNeeded(bookId)
        } else {
            (requireActivity() as? AppCompatActivity)?.supportActionBar?.title =
                getString(R.string.title_add_book)
        }

        setupInputs()
        observeUiState()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_POPULATED, populatedFromLoadedBook)
    }

    private fun setupInputs() {
        binding.etBookTitle.doAfterTextChanged { binding.tilBookTitle.error = null }
        binding.etBookAuthor.doAfterTextChanged { binding.tilBookAuthor.error = null }
        binding.etBookTotalPages.doAfterTextChanged { binding.tilBookTotalPages.error = null }
        binding.etBookCurrentPage.doAfterTextChanged { binding.tilBookCurrentPage.error = null }

        binding.btnPickCover.setOnClickListener {
            pickCoverLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }
        binding.btnClearCover.setOnClickListener {
            viewModel.setCoverUri(null)
        }

        binding.chipGroupBookFormStatus.setOnCheckedStateChangeListener { _, checkedIds ->
            if (isUpdatingStatusChips) return@setOnCheckedStateChangeListener
            val status = when (checkedIds.firstOrNull()) {
                R.id.chip_form_reading -> ReadingStatus.CURRENTLY_READING
                R.id.chip_form_completed -> ReadingStatus.COMPLETED
                R.id.chip_form_paused -> ReadingStatus.PAUSED
                else -> ReadingStatus.WANT_TO_READ
            }
            viewModel.setSelectedStatus(status)
        }

        binding.btnSaveBook.setOnClickListener {
            viewModel.saveBook(
                title = binding.etBookTitle.text?.toString().orEmpty(),
                author = binding.etBookAuthor.text?.toString().orEmpty(),
                publisher = binding.etBookPublisher.text?.toString().orEmpty(),
                totalPagesText = binding.etBookTotalPages.text?.toString().orEmpty(),
                currentPageText = binding.etBookCurrentPage.text?.toString().orEmpty(),
                description = binding.etBookDescription.text?.toString().orEmpty()
            )
        }
    }

    private fun observeUiState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    binding.progressBookForm.isVisible = state.isLoading
                    binding.btnSaveBook.isEnabled = !state.isSaving && !state.isLoading

                    binding.tilBookTitle.error = state.titleError
                    binding.tilBookAuthor.error = state.authorError
                    binding.tilBookTotalPages.error = state.totalPagesError
                    binding.tilBookCurrentPage.error = state.currentPageError

                    binding.tvBookFormError.isVisible = state.generalError != null
                    binding.tvBookFormError.text = state.generalError

                    bindCoverPreview(state.coverUri)
                    bindStatusChip(state.selectedStatus)

                    val book = state.loadedBook
                    if (book != null && !populatedFromLoadedBook) {
                        populatedFromLoadedBook = true
                        binding.etBookTitle.setText(book.title)
                        binding.etBookAuthor.setText(book.author)
                        binding.etBookPublisher.setText(book.publisher)
                        binding.etBookTotalPages.setText(book.totalPages.toString())
                        binding.etBookCurrentPage.setText(book.currentPage.toString())
                        binding.etBookDescription.setText(book.description)
                    }

                    if (state.savedBookId != null) {
                        Snackbar.make(binding.root, R.string.book_saved_message, Snackbar.LENGTH_SHORT).show()
                        findNavController().popBackStack()
                    }
                }
            }
        }
    }

    private fun bindCoverPreview(coverUri: String?) {
        binding.btnClearCover.isVisible = !coverUri.isNullOrBlank()
        if (!coverUri.isNullOrBlank()) {
            binding.ivBookFormCover.load(coverUri) {
                placeholder(R.drawable.ic_book_placeholder_24)
                error(R.drawable.ic_book_placeholder_24)
            }
        } else {
            binding.ivBookFormCover.setImageResource(R.drawable.ic_book_placeholder_24)
        }
    }

    private fun bindStatusChip(status: ReadingStatus) {
        val targetId = when (status) {
            ReadingStatus.WANT_TO_READ -> R.id.chip_form_want
            ReadingStatus.CURRENTLY_READING -> R.id.chip_form_reading
            ReadingStatus.COMPLETED -> R.id.chip_form_completed
            ReadingStatus.PAUSED -> R.id.chip_form_paused
        }
        if (binding.chipGroupBookFormStatus.checkedChipId != targetId) {
            isUpdatingStatusChips = true
            binding.chipGroupBookFormStatus.check(targetId)
            isUpdatingStatusChips = false
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val KEY_POPULATED = "key_book_form_populated"
    }
}
