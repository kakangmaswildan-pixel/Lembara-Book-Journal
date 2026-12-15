package com.example.presentation.calendar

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
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.LembaraApplication
import com.example.R
import com.example.databinding.FragmentReadingCalendarBinding
import com.example.presentation.bookdetail.ReadingSessionAdapter
import com.example.presentation.common.LembaraViewModelFactory
import com.example.presentation.common.NavArgs
import com.example.presentation.common.safeNavigate
import com.example.presentation.journal.JournalListAdapter
import com.example.utils.DateUtils
import kotlinx.coroutines.launch

class ReadingCalendarFragment : Fragment() {

    private var _binding: FragmentReadingCalendarBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CalendarViewModel by viewModels {
        val app = requireActivity().application as LembaraApplication
        LembaraViewModelFactory {
            CalendarViewModel(
                authRepository = app.authRepository,
                readingSessionRepository = app.readingSessionRepository,
                journalRepository = app.journalRepository
            )
        }
    }

    private lateinit var sessionAdapter: ReadingSessionAdapter
    private lateinit var journalAdapter: JournalListAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentReadingCalendarBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerViews()
        setupCalendarControls()
        observeUiState()
    }

    private fun setupRecyclerViews() {
        sessionAdapter = ReadingSessionAdapter(showBookTitle = true)
        binding.rvCalendarSessions.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = sessionAdapter
        }

        journalAdapter = JournalListAdapter(
            onJournalClick = { item ->
                findNavController().safeNavigate(
                    R.id.journalDetailFragment,
                    bundleOf(NavArgs.ARG_JOURNAL_ID to item.journal.id),
                    expectedCurrentId = R.id.readingCalendarFragment
                )
            },
            onFavoriteToggle = { item ->
                viewModel.toggleJournalFavorite(item)
            }
        )
        binding.rvCalendarJournals.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = journalAdapter
        }
    }

    private fun setupCalendarControls() {
        binding.calendarViewReading.date = viewModel.selectedDateMillis.value
        binding.calendarViewReading.setOnDateChangeListener { _, year, month, dayOfMonth ->
            viewModel.selectDate(year, month, dayOfMonth)
        }

        binding.btnCalendarToday.setOnClickListener {
            binding.calendarViewReading.date = System.currentTimeMillis()
            viewModel.selectToday()
        }
    }

    private fun observeUiState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { activity ->
                    binding.tvCalendarSelectedDate.text = getString(
                        R.string.calendar_selected_date_format,
                        DateUtils.formatDate(activity.selectedDateMillis)
                    )

                    val hasSessions = activity.sessions.isNotEmpty()
                    val hasJournals = activity.journals.isNotEmpty()

                    binding.cardCalendarEmpty.isVisible = !hasSessions && !hasJournals

                    binding.tvCalendarSessionsHeader.isVisible = hasSessions
                    binding.rvCalendarSessions.isVisible = hasSessions
                    sessionAdapter.submitList(activity.sessions)

                    binding.tvCalendarJournalsHeader.isVisible = hasJournals
                    binding.rvCalendarJournals.isVisible = hasJournals
                    journalAdapter.submitList(activity.journals)
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
