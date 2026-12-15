package com.example.presentation.journaldetail

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.example.LembaraApplication
import com.example.R
import com.example.data.local.entity.JournalWithBook
import com.example.databinding.FragmentJournalDetailBinding
import com.example.presentation.common.LembaraViewModelFactory
import com.example.presentation.common.NavArgs
import com.example.presentation.common.StatusLabelMapper
import com.example.presentation.common.safeNavigate
import com.example.utils.DateUtils
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class JournalDetailFragment : Fragment() {

    private var _binding: FragmentJournalDetailBinding? = null
    private val binding get() = _binding!!

    private val journalId: Long by lazy {
        arguments?.getLong(NavArgs.ARG_JOURNAL_ID, -1L) ?: -1L
    }

    private val viewModel: JournalDetailViewModel by viewModels {
        val app = requireActivity().application as LembaraApplication
        LembaraViewModelFactory {
            JournalDetailViewModel(
                journalId = journalId,
                authRepository = app.authRepository,
                journalRepository = app.journalRepository
            )
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentJournalDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnJournalDetailFavorite.setOnClickListener {
            viewModel.toggleFavorite()
        }

        binding.btnEditJournal.setOnClickListener {
            findNavController().safeNavigate(
                R.id.journalEditorFragment,
                bundleOf(NavArgs.ARG_JOURNAL_ID to journalId),
                expectedCurrentId = R.id.journalDetailFragment
            )
        }

        binding.btnDeleteJournal.setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.journal_delete_title)
                .setMessage(R.string.journal_delete_message)
                .setPositiveButton(R.string.action_delete) { _, _ ->
                    viewModel.deleteJournal()
                }
                .setNegativeButton(R.string.action_cancel, null)
                .show()
        }

        observeUiState()
    }

    private fun observeUiState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.uiState.collect { state ->
                        when (state) {
                            is JournalDetailUiState.Loading -> {
                                binding.progressJournalDetail.isVisible = true
                                binding.layoutJournalDetailContent.isVisible = false
                                binding.tvJournalDetailError.isVisible = false
                            }
                            is JournalDetailUiState.Content -> {
                                binding.progressJournalDetail.isVisible = false
                                binding.tvJournalDetailError.isVisible = false
                                binding.layoutJournalDetailContent.isVisible = true
                                bindItem(state.item)
                            }
                            is JournalDetailUiState.Error -> {
                                binding.progressJournalDetail.isVisible = false
                                binding.layoutJournalDetailContent.isVisible = false
                                binding.tvJournalDetailError.isVisible = true
                                binding.tvJournalDetailError.text = state.message
                            }
                        }
                    }
                }
                launch {
                    viewModel.deletedEvent.collect { deleted ->
                        if (deleted) {
                            Snackbar.make(binding.root, R.string.journal_deleted, Snackbar.LENGTH_SHORT).show()
                            findNavController().popBackStack()
                        }
                    }
                }
            }
        }
    }

    private fun bindItem(item: JournalWithBook) {
        val entry = item.journal
        binding.tvJournalDetailType.text =
            StatusLabelMapper.journalTypeLabel(requireContext(), entry.entryType)
        binding.tvJournalDetailTitle.text = entry.title
        binding.btnJournalDetailFavorite.setImageResource(
            if (entry.isFavorite) R.drawable.ic_star_filled_24 else R.drawable.ic_star_outline_24
        )

        val metaParts = mutableListOf<String>()
        metaParts.add(item.book?.title ?: getString(R.string.journal_detail_no_book))
        if (entry.chapter.isNotBlank()) metaParts.add(entry.chapter)
        entry.page?.let { metaParts.add(getString(R.string.journal_detail_page_only_format, it)) }
        metaParts.add(DateUtils.formatDate(entry.journalDate))
        binding.tvJournalDetailMeta.text = metaParts.joinToString(" • ")

        val quote = entry.quoteText
        binding.cardJournalDetailQuote.isVisible = !quote.isNullOrBlank()
        binding.tvJournalDetailQuote.text = if (!quote.isNullOrBlank()) "“$quote”" else ""

        binding.tvJournalDetailBody.isVisible = entry.content.isNotBlank()
        binding.tvJournalDetailBody.text = entry.content
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
