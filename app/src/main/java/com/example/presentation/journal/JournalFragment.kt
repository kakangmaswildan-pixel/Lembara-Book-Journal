package com.example.presentation.journal

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.LembaraApplication
import com.example.R
import com.example.databinding.FragmentJournalBinding
import com.example.presentation.common.LembaraViewModelFactory
import com.example.presentation.common.NavArgs
import com.example.presentation.common.safeNavigate
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class JournalFragment : Fragment() {

    private var _binding: FragmentJournalBinding? = null
    private val binding get() = _binding!!

    private val viewModel: JournalViewModel by viewModels {
        val app = requireActivity().application as LembaraApplication
        LembaraViewModelFactory {
            JournalViewModel(
                authRepository = app.authRepository,
                journalRepository = app.journalRepository
            )
        }
    }

    private lateinit var journalAdapter: JournalListAdapter
    private var isRestoringFilterChips = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentJournalBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerView()
        setupSearchAndFilters()
        observeUiState()
    }

    private fun setupRecyclerView() {
        journalAdapter = JournalListAdapter(
            onJournalClick = { item ->
                findNavController().safeNavigate(
                    R.id.journalDetailFragment,
                    bundleOf(NavArgs.ARG_JOURNAL_ID to item.journal.id),
                    expectedCurrentId = R.id.journalFragment
                )
            },
            onFavoriteToggle = { item ->
                viewModel.toggleFavorite(item)
            }
        )
        binding.rvJournalEntries.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = journalAdapter
        }

        binding.btnJournalCalendar.setOnClickListener {
            findNavController().safeNavigate(
                R.id.readingCalendarFragment,
                expectedCurrentId = R.id.journalFragment
            )
        }
        binding.btnJournalEmptyWrite.setOnClickListener {
            findNavController().safeNavigate(
                R.id.journalEditorFragment,
                expectedCurrentId = R.id.journalFragment
            )
        }
    }

    private fun setupSearchAndFilters() {
        binding.etJournalSearch.doAfterTextChanged { text ->
            viewModel.updateSearchQuery(text?.toString().orEmpty())
        }

        val initialChipId = when (viewModel.filterOption.value) {
            JournalFilterOption.FAVORITES -> R.id.chip_journal_favorites
            JournalFilterOption.REFLECTION -> R.id.chip_journal_reflection
            JournalFilterOption.BOOK_NOTES -> R.id.chip_journal_notes
            JournalFilterOption.FAVORITE_QUOTE -> R.id.chip_journal_quote
            JournalFilterOption.READING_SUMMARY -> R.id.chip_journal_summary
            JournalFilterOption.ALL -> R.id.chip_journal_all
        }
        if (binding.chipGroupJournalFilter.checkedChipId != initialChipId) {
            isRestoringFilterChips = true
            binding.chipGroupJournalFilter.check(initialChipId)
            isRestoringFilterChips = false
        }

        binding.chipGroupJournalFilter.setOnCheckedStateChangeListener { _, checkedIds ->
            if (isRestoringFilterChips) return@setOnCheckedStateChangeListener
            val option = when (checkedIds.firstOrNull()) {
                R.id.chip_journal_favorites -> JournalFilterOption.FAVORITES
                R.id.chip_journal_reflection -> JournalFilterOption.REFLECTION
                R.id.chip_journal_notes -> JournalFilterOption.BOOK_NOTES
                R.id.chip_journal_quote -> JournalFilterOption.FAVORITE_QUOTE
                R.id.chip_journal_summary -> JournalFilterOption.READING_SUMMARY
                else -> JournalFilterOption.ALL
            }
            viewModel.selectFilter(option)
        }
    }

    private fun observeUiState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    when (state) {
                        is JournalListUiState.Loading -> {
                            binding.progressJournal.isVisible = true
                            binding.rvJournalEntries.isVisible = false
                            binding.cardJournalEmpty.isVisible = false
                        }
                        is JournalListUiState.EmptyAll -> {
                            binding.progressJournal.isVisible = false
                            binding.rvJournalEntries.isVisible = false
                            binding.cardJournalEmpty.isVisible = true
                            binding.tvJournalEmptyTitle.setText(R.string.journal_empty_title)
                            binding.tvJournalEmptySubtitle.setText(R.string.journal_empty_subtitle)
                            binding.btnJournalEmptyWrite.isVisible = true
                        }
                        is JournalListUiState.NoSearchResults -> {
                            binding.progressJournal.isVisible = false
                            binding.rvJournalEntries.isVisible = false
                            binding.cardJournalEmpty.isVisible = true
                            binding.tvJournalEmptyTitle.setText(R.string.journal_no_results_title)
                            binding.tvJournalEmptySubtitle.setText(R.string.journal_no_results_subtitle)
                            binding.btnJournalEmptyWrite.isVisible = false
                        }
                        is JournalListUiState.Content -> {
                            binding.progressJournal.isVisible = false
                            binding.cardJournalEmpty.isVisible = false
                            binding.rvJournalEntries.isVisible = true
                            journalAdapter.submitList(state.journals)
                        }
                        is JournalListUiState.Error -> {
                            binding.progressJournal.isVisible = false
                            Snackbar.make(binding.root, state.message, Snackbar.LENGTH_LONG).show()
                        }
                    }
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
