package com.example.presentation.collection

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
import com.example.databinding.FragmentCollectionBinding
import com.example.domain.model.ReadingStatus
import com.example.presentation.common.LembaraViewModelFactory
import com.example.presentation.common.NavArgs
import com.example.presentation.common.safeNavigate
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class CollectionFragment : Fragment() {

    private var _binding: FragmentCollectionBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CollectionViewModel by viewModels {
        val app = requireActivity().application as LembaraApplication
        LembaraViewModelFactory {
            CollectionViewModel(
                authRepository = app.authRepository,
                bookRepository = app.bookRepository
            )
        }
    }

    private lateinit var bookAdapter: BookListAdapter
    private var isRestoringFilterChips = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCollectionBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerView()
        setupSearchAndFilters()
        observeUiState()
    }

    private fun setupRecyclerView() {
        bookAdapter = BookListAdapter { book ->
            findNavController().safeNavigate(
                R.id.bookDetailFragment,
                bundleOf(NavArgs.ARG_BOOK_ID to book.id),
                expectedCurrentId = R.id.collectionFragment
            )
        }
        binding.rvCollectionBooks.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = bookAdapter
        }
        binding.btnCollectionEmptyAdd.setOnClickListener {
            findNavController().safeNavigate(
                R.id.bookFormFragment,
                expectedCurrentId = R.id.collectionFragment
            )
        }
    }

    private fun setupSearchAndFilters() {
        binding.etCollectionSearch.doAfterTextChanged { text ->
            viewModel.updateSearchQuery(text?.toString().orEmpty())
        }

        val initialChipId = when (viewModel.selectedStatus.value) {
            ReadingStatus.CURRENTLY_READING -> R.id.chip_status_reading
            ReadingStatus.WANT_TO_READ -> R.id.chip_status_want
            ReadingStatus.COMPLETED -> R.id.chip_status_completed
            ReadingStatus.PAUSED -> R.id.chip_status_paused
            null -> R.id.chip_status_all
        }
        if (binding.chipGroupCollectionStatus.checkedChipId != initialChipId) {
            isRestoringFilterChips = true
            binding.chipGroupCollectionStatus.check(initialChipId)
            isRestoringFilterChips = false
        }

        binding.chipGroupCollectionStatus.setOnCheckedStateChangeListener { _, checkedIds ->
            if (isRestoringFilterChips) return@setOnCheckedStateChangeListener
            val checkedId = checkedIds.firstOrNull() ?: R.id.chip_status_all
            val status = when (checkedId) {
                R.id.chip_status_reading -> ReadingStatus.CURRENTLY_READING
                R.id.chip_status_want -> ReadingStatus.WANT_TO_READ
                R.id.chip_status_completed -> ReadingStatus.COMPLETED
                R.id.chip_status_paused -> ReadingStatus.PAUSED
                else -> null
            }
            viewModel.selectStatusFilter(status)
        }
    }

    private fun observeUiState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    when (state) {
                        is CollectionUiState.Loading -> {
                            binding.progressCollection.isVisible = true
                            binding.rvCollectionBooks.isVisible = false
                            binding.cardCollectionEmpty.isVisible = false
                        }
                        is CollectionUiState.EmptyLibrary -> {
                            binding.progressCollection.isVisible = false
                            binding.rvCollectionBooks.isVisible = false
                            binding.cardCollectionEmpty.isVisible = true
                            binding.tvCollectionEmptyTitle.setText(R.string.collection_empty_title)
                            binding.tvCollectionEmptySubtitle.setText(R.string.collection_empty_subtitle)
                            binding.btnCollectionEmptyAdd.isVisible = true
                        }
                        is CollectionUiState.NoSearchResults -> {
                            binding.progressCollection.isVisible = false
                            binding.rvCollectionBooks.isVisible = false
                            binding.cardCollectionEmpty.isVisible = true
                            binding.tvCollectionEmptyTitle.setText(R.string.collection_no_results_title)
                            binding.tvCollectionEmptySubtitle.setText(R.string.collection_no_results_subtitle)
                            binding.btnCollectionEmptyAdd.isVisible = false
                        }
                        is CollectionUiState.Content -> {
                            binding.progressCollection.isVisible = false
                            binding.cardCollectionEmpty.isVisible = false
                            binding.rvCollectionBooks.isVisible = true
                            bookAdapter.submitList(state.books)
                        }
                        is CollectionUiState.Error -> {
                            binding.progressCollection.isVisible = false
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
