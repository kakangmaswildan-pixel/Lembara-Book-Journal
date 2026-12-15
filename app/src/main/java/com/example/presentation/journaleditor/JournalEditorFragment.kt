package com.example.presentation.journaleditor

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.example.LembaraApplication
import com.example.R
import com.example.data.local.entity.BookEntity
import com.example.databinding.FragmentJournalEditorBinding
import com.example.domain.model.JournalEntryType
import com.example.presentation.common.LembaraViewModelFactory
import com.example.presentation.common.NavArgs
import com.example.utils.DateUtils
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.TimeZone

class JournalEditorFragment : Fragment() {

    private var _binding: FragmentJournalEditorBinding? = null
    private val binding get() = _binding!!

    private val viewModel: JournalEditorViewModel by viewModels {
        val app = requireActivity().application as LembaraApplication
        LembaraViewModelFactory {
            JournalEditorViewModel(
                authRepository = app.authRepository,
                journalRepository = app.journalRepository,
                bookRepository = app.bookRepository
            )
        }
    }

    private var populatedFromLoaded = false
    private var isUpdatingTypeChips = false
    private var cachedBooks: List<BookEntity> = emptyList()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentJournalEditorBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        populatedFromLoaded = savedInstanceState?.getBoolean(KEY_POPULATED, false) ?: false

        val journalId = arguments?.getLong(NavArgs.ARG_JOURNAL_ID, -1L) ?: -1L
        val presetBookId = arguments?.getLong(NavArgs.ARG_PRESET_BOOK_ID, -1L) ?: -1L

        (requireActivity() as? AppCompatActivity)?.supportActionBar?.title = getString(
            if (journalId > 0L) R.string.title_edit_journal else R.string.title_journal_editor
        )

        viewModel.initialize(journalId, presetBookId)
        setupInputs()
        observeUiState()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_POPULATED, populatedFromLoaded)
    }

    private fun setupInputs() {
        binding.etJournalPage.doAfterTextChanged { binding.tilJournalPage.error = null }
        binding.etJournalQuote.doAfterTextChanged { binding.tilJournalQuote.error = null }
        binding.etJournalContent.doAfterTextChanged { binding.tilJournalContent.error = null }

        binding.chipGroupEditorType.setOnCheckedStateChangeListener { _, checkedIds ->
            if (isUpdatingTypeChips) return@setOnCheckedStateChangeListener
            val type = when (checkedIds.firstOrNull()) {
                R.id.chip_type_notes -> JournalEntryType.BOOK_NOTES
                R.id.chip_type_quote -> JournalEntryType.FAVORITE_QUOTE
                R.id.chip_type_summary -> JournalEntryType.READING_SUMMARY
                else -> JournalEntryType.REFLECTION
            }
            viewModel.setEntryType(type)
        }

        binding.btnPickJournalDate.setOnClickListener {
            showDatePicker()
        }

        binding.switchJournalFavorite.setOnCheckedChangeListener { _, isChecked ->
            viewModel.setFavorite(isChecked)
        }

        binding.actvJournalBook.setOnItemClickListener { _, _, position, _ ->
            if (position == 0) {
                viewModel.setSelectedBookId(null)
            } else {
                val book = cachedBooks.getOrNull(position - 1)
                viewModel.setSelectedBookId(book?.id)
            }
        }

        binding.btnSaveJournal.setOnClickListener {
            viewModel.saveJournal(
                title = binding.etJournalTitle.text?.toString().orEmpty(),
                chapter = binding.etJournalChapter.text?.toString().orEmpty(),
                pageText = binding.etJournalPage.text?.toString().orEmpty(),
                quoteText = binding.etJournalQuote.text?.toString().orEmpty(),
                content = binding.etJournalContent.text?.toString().orEmpty()
            )
        }
    }

    private fun showDatePicker() {
        val currentMillis = viewModel.uiState.value.journalDateMillis
        val localCal = Calendar.getInstance().apply { timeInMillis = currentMillis }
        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(
                localCal.get(Calendar.YEAR),
                localCal.get(Calendar.MONTH),
                localCal.get(Calendar.DAY_OF_MONTH)
            )
        }

        val picker = MaterialDatePicker.Builder.datePicker()
            .setTitleText(R.string.journal_label_date)
            .setSelection(utcCal.timeInMillis)
            .build()

        picker.addOnPositiveButtonClickListener { selectedUtcMillis ->
            val selectedUtc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                timeInMillis = selectedUtcMillis
            }
            val selectedLocal = Calendar.getInstance().apply {
                set(
                    selectedUtc.get(Calendar.YEAR),
                    selectedUtc.get(Calendar.MONTH),
                    selectedUtc.get(Calendar.DAY_OF_MONTH),
                    12,
                    0,
                    0
                )
                set(Calendar.MILLISECOND, 0)
            }
            viewModel.setJournalDate(selectedLocal.timeInMillis)
        }
        picker.show(parentFragmentManager, "journal_date_picker")
    }

    private fun observeUiState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    binding.progressJournalEditor.isVisible = state.isLoading
                    binding.btnSaveJournal.isEnabled = !state.isLoading && !state.isSaving

                    binding.tilJournalPage.error = state.pageError
                    binding.tilJournalQuote.error = state.quoteError
                    binding.tilJournalContent.error = state.contentError
                    binding.tvJournalEditorError.isVisible = state.generalError != null
                    binding.tvJournalEditorError.text = state.generalError

                    binding.btnPickJournalDate.text =
                        "${getString(R.string.journal_label_date)}: ${DateUtils.formatDate(state.journalDateMillis)}"

                    if (binding.switchJournalFavorite.isChecked != state.isFavorite) {
                        binding.switchJournalFavorite.isChecked = state.isFavorite
                    }

                    bindTypeChip(state.selectedEntryType)
                    bindBookDropdown(state.availableBooks, state.selectedBookId)

                    val loaded = state.loadedJournal
                    if (loaded != null && !populatedFromLoaded) {
                        populatedFromLoaded = true
                        binding.etJournalTitle.setText(loaded.title)
                        binding.etJournalChapter.setText(loaded.chapter)
                        binding.etJournalPage.setText(loaded.page?.toString().orEmpty())
                        binding.etJournalQuote.setText(loaded.quoteText.orEmpty())
                        binding.etJournalContent.setText(loaded.content)
                    }

                    if (state.savedJournalId != null) {
                        Snackbar.make(binding.root, R.string.journal_saved_message, Snackbar.LENGTH_SHORT).show()
                        findNavController().popBackStack()
                    }
                }
            }
        }
    }

    private fun bindBookDropdown(books: List<BookEntity>, selectedBookId: Long?) {
        if (cachedBooks != books) {
            cachedBooks = books
            val options = mutableListOf(getString(R.string.journal_no_book_option))
            options.addAll(books.map { it.title })
            val adapter = ArrayAdapter(
                requireContext(),
                android.R.layout.simple_dropdown_item_1line,
                options
            )
            binding.actvJournalBook.setAdapter(adapter)
        }
        val selectedLabel = books.firstOrNull { it.id == selectedBookId }?.title
            ?: getString(R.string.journal_no_book_option)
        if (binding.actvJournalBook.text?.toString() != selectedLabel) {
            binding.actvJournalBook.setText(selectedLabel, false)
        }
    }

    private fun bindTypeChip(entryType: JournalEntryType) {
        val targetId = when (entryType) {
            JournalEntryType.REFLECTION -> R.id.chip_type_reflection
            JournalEntryType.BOOK_NOTES -> R.id.chip_type_notes
            JournalEntryType.FAVORITE_QUOTE -> R.id.chip_type_quote
            JournalEntryType.READING_SUMMARY -> R.id.chip_type_summary
        }
        if (binding.chipGroupEditorType.checkedChipId != targetId) {
            isUpdatingTypeChips = true
            binding.chipGroupEditorType.check(targetId)
            isUpdatingTypeChips = false
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val KEY_POPULATED = "key_journal_editor_populated"
    }
}
