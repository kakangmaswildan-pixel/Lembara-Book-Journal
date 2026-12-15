package com.example.presentation.home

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
import com.example.databinding.FragmentHomeBinding
import com.example.domain.model.RoyalAchievement
import com.example.presentation.achievements.AchievementAdapter
import com.example.presentation.collection.BookListAdapter
import com.example.presentation.common.LembaraViewModelFactory
import com.example.presentation.common.NavArgs
import com.example.presentation.common.UiState
import com.example.presentation.common.safeNavigate
import com.example.presentation.journal.JournalListAdapter
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    private val viewModel: HomeViewModel by viewModels {
        val app = requireActivity().application as LembaraApplication
        LembaraViewModelFactory {
            HomeViewModel(
                authRepository = app.authRepository,
                userRepository = app.userRepository,
                bookRepository = app.bookRepository,
                journalRepository = app.journalRepository,
                readingSessionRepository = app.readingSessionRepository
            )
        }
    }

    private lateinit var readingAdapter: BookListAdapter
    private lateinit var recentJournalAdapter: JournalListAdapter
    private lateinit var achievementAdapter: AchievementAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerViews()
        setupQuickActions()
        observeUiState()
    }

    private fun setupRecyclerViews() {
        readingAdapter = BookListAdapter { book ->
            findNavController().safeNavigate(
                R.id.bookDetailFragment,
                bundleOf(NavArgs.ARG_BOOK_ID to book.id),
                expectedCurrentId = R.id.homeFragment
            )
        }
        binding.rvHomeCurrentlyReading.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = readingAdapter
        }

        recentJournalAdapter = JournalListAdapter(
            onJournalClick = { item ->
                findNavController().safeNavigate(
                    R.id.journalDetailFragment,
                    bundleOf(NavArgs.ARG_JOURNAL_ID to item.journal.id),
                    expectedCurrentId = R.id.homeFragment
                )
            },
            onFavoriteToggle = { item ->
                viewModel.toggleJournalFavorite(item)
            }
        )
        binding.rvHomeRecentJournals.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = recentJournalAdapter
        }

        achievementAdapter = AchievementAdapter { achievement ->
            showAchievementDetailDialog(achievement)
        }
        binding.rvHomeAchievements.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = achievementAdapter
        }
    }

    private fun setupQuickActions() {
        binding.btnQuickAddBook.setOnClickListener {
            findNavController().safeNavigate(
                R.id.bookFormFragment,
                expectedCurrentId = R.id.homeFragment
            )
        }
        binding.btnQuickWriteJournal.setOnClickListener {
            findNavController().safeNavigate(
                R.id.journalEditorFragment,
                expectedCurrentId = R.id.homeFragment
            )
        }
        binding.btnQuickCalendar.setOnClickListener {
            findNavController().safeNavigate(
                R.id.readingCalendarFragment,
                expectedCurrentId = R.id.homeFragment
            )
        }
    }

    private fun observeUiState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    when (state) {
                        is UiState.Loading -> {
                            binding.progressHome.isVisible = true
                        }
                        is UiState.Success -> {
                            binding.progressHome.isVisible = false
                            bindContent(state.data)
                        }
                        is UiState.Empty -> {
                            binding.progressHome.isVisible = false
                        }
                        is UiState.Error -> {
                            binding.progressHome.isVisible = false
                            Snackbar.make(binding.root, state.message, Snackbar.LENGTH_LONG).show()
                        }
                    }
                }
            }
        }
    }

    private fun bindContent(content: HomeContent) {
        binding.tvHomeGreeting.text = getString(
            R.string.home_greeting_format,
            content.greetingPeriod,
            content.displayName
        )

        val stats = content.stats
        val level = stats.libraryLevel
        binding.tvHomeRoyalLevel.text = getString(
            R.string.home_level_tier_format,
            level.tierNumber,
            level.royalTitle
        )
        binding.tvHomeLevelPoints.text = if (level.nextLevelTitle != null && level.nextLevelPoints != null) {
            getString(
                R.string.home_level_points_format,
                level.currentPoints,
                level.nextLevelTitle,
                level.nextLevelPoints
            )
        } else {
            getString(R.string.home_level_max_format, level.currentPoints)
        }
        binding.progressRoyalLevel.progress = (level.progressFraction * 100f).toInt().coerceIn(0, 100)

        val streak = stats.readingStreak
        binding.tvHomeStreakDays.text = getString(R.string.home_streak_format, streak.currentStreak)
        binding.tvHomeStreakStatus.text = if (streak.readToday) {
            getString(R.string.home_streak_read_today)
        } else {
            getString(R.string.home_streak_keep_going)
        }

        binding.tvStatTotalBooks.text = stats.totalBooks.toString()
        binding.tvStatCompletedBooks.text = stats.completedBooksCount.toString()
        binding.tvStatPagesRead.text = stats.totalPagesRead.toString()
        binding.tvStatTotalJournals.text = stats.totalJournalsCount.toString()

        readingAdapter.submitList(content.currentlyReadingBooks)
        binding.rvHomeCurrentlyReading.isVisible = content.currentlyReadingBooks.isNotEmpty()
        binding.cardHomeEmptyReading.isVisible = content.currentlyReadingBooks.isEmpty()

        recentJournalAdapter.submitList(content.recentJournals)
        binding.rvHomeRecentJournals.isVisible = content.recentJournals.isNotEmpty()
        binding.cardHomeEmptyJournals.isVisible = content.recentJournals.isEmpty()

        achievementAdapter.submitList(stats.achievements)
    }

    private fun showAchievementDetailDialog(achievement: RoyalAchievement) {
        val statusText = getString(
            if (achievement.isUnlocked) R.string.achievement_unlocked else R.string.achievement_locked
        )
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("${achievement.title} (${achievement.royalTitle})")
            .setMessage("${achievement.description}\n\n$statusText • ${achievement.progressLabel}")
            .setPositiveButton(R.string.action_close, null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
