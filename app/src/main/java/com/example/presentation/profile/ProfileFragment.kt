package com.example.presentation.profile

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import coil.load
import com.example.LembaraApplication
import com.example.R
import com.example.data.local.entity.ReminderEntity
import com.example.databinding.DialogEditNameBinding
import com.example.databinding.DialogReminderBinding
import com.example.databinding.FragmentProfileBinding
import com.example.domain.model.RoyalAchievement
import com.example.domain.model.ThemePreference
import com.example.notifications.ReminderNotificationHelper
import com.example.notifications.ReminderTimeCalculator
import com.example.notifications.ReminderWeekday
import com.example.presentation.achievements.AchievementAdapter
import com.example.presentation.common.LembaraViewModelFactory
import com.example.presentation.common.SessionViewModel
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.timepicker.MaterialTimePicker
import com.google.android.material.timepicker.TimeFormat
import kotlinx.coroutines.launch

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!

    private val sessionViewModel: SessionViewModel by activityViewModels {
        val app = requireActivity().application as LembaraApplication
        LembaraViewModelFactory { SessionViewModel(app.authRepository) }
    }

    private val profileViewModel: ProfileViewModel by viewModels {
        val app = requireActivity().application as LembaraApplication
        LembaraViewModelFactory {
            ProfileViewModel(
                authRepository = app.authRepository,
                userRepository = app.userRepository,
                bookRepository = app.bookRepository,
                journalRepository = app.journalRepository,
                readingSessionRepository = app.readingSessionRepository,
                reminderRepository = app.reminderRepository,
                reminderScheduler = app.readingReminderScheduler
            )
        }
    }

    private lateinit var achievementAdapter: AchievementAdapter
    private lateinit var reminderAdapter: ReminderListAdapter
    private var isUpdatingThemeChips = false
    private var isUpdatingNotificationSwitch = false

    private val pickAvatarLauncher = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            try {
                requireContext().contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
                // Keep URI for current session if persistable grant isn't supported
            }
            profileViewModel.updateProfilePhoto(uri.toString())
        }
    }

    private val requestNotificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            profileViewModel.setNotificationsEnabled(true)
        } else {
            isUpdatingNotificationSwitch = true
            binding.switchProfileNotifications.isChecked = false
            isUpdatingNotificationSwitch = false
            profileViewModel.setNotificationsEnabled(false)
            Snackbar.make(binding.root, R.string.reminder_permission_denied, Snackbar.LENGTH_LONG).show()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerViews()
        setupActions()
        observeStates()
    }

    private fun setupRecyclerViews() {
        achievementAdapter = AchievementAdapter { achievement ->
            showAchievementDetailDialog(achievement)
        }
        binding.rvProfileAchievements.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = achievementAdapter
        }

        reminderAdapter = ReminderListAdapter(
            onReminderClick = { reminder ->
                showReminderDialog(reminder)
            },
            onToggleEnabled = { reminder, enabled ->
                profileViewModel.toggleReminderItem(reminder, enabled)
            },
            onDeleteClick = { reminder ->
                profileViewModel.deleteReminder(reminder)
            }
        )
        binding.rvProfileReminders.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = reminderAdapter
        }
    }

    private fun setupActions() {
        binding.btnProfileEditName.setOnClickListener {
            showEditNameDialog()
        }

        binding.btnProfileChangePhoto.setOnClickListener {
            pickAvatarLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }

        binding.chipGroupProfileTheme.setOnCheckedStateChangeListener { _, checkedIds ->
            if (isUpdatingThemeChips) return@setOnCheckedStateChangeListener
            val pref = when (checkedIds.firstOrNull()) {
                R.id.chip_theme_light -> ThemePreference.LIGHT
                R.id.chip_theme_dark -> ThemePreference.DARK
                else -> ThemePreference.SYSTEM
            }
            profileViewModel.updateThemePreference(pref)
        }

        binding.switchProfileNotifications.setOnCheckedChangeListener { _, isChecked ->
            if (isUpdatingNotificationSwitch) return@setOnCheckedChangeListener
            if (isChecked) {
                enableRemindersWithPermissionCheck()
            } else {
                profileViewModel.setNotificationsEnabled(false)
            }
        }

        binding.btnAddReminder.setOnClickListener {
            showReminderDialog(null)
        }

        binding.btnLogout.setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.auth_logout_confirm_title)
                .setMessage(R.string.auth_logout_confirm_message)
                .setPositiveButton(R.string.auth_action_logout) { _, _ ->
                    sessionViewModel.logout()
                }
                .setNegativeButton(R.string.action_cancel, null)
                .show()
        }
    }

    private fun enableRemindersWithPermissionCheck() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !ReminderNotificationHelper.hasNotificationPermission(requireContext())
        ) {
            if (shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)) {
                MaterialAlertDialogBuilder(requireContext())
                    .setTitle(R.string.reminder_permission_rationale_title)
                    .setMessage(R.string.reminder_permission_rationale_message)
                    .setPositiveButton(R.string.reminder_permission_grant) { _, _ ->
                        requestNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    .setNegativeButton(R.string.action_cancel) { _, _ ->
                        isUpdatingNotificationSwitch = true
                        binding.switchProfileNotifications.isChecked = false
                        isUpdatingNotificationSwitch = false
                    }
                    .show()
            } else {
                requestNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            profileViewModel.setNotificationsEnabled(true)
        }
    }

    private fun observeStates() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    profileViewModel.uiState.collect { state ->
                        binding.tvProfileDisplayName.text = state.displayName
                        binding.tvProfileEmail.text = state.email

                        val level = state.stats.libraryLevel
                        binding.tvProfileRoyalTitle.text = getString(
                            R.string.home_level_tier_format,
                            level.tierNumber,
                            level.royalTitle
                        )

                        if (!state.profileImageUri.isNullOrBlank()) {
                            binding.ivProfileAvatar.load(state.profileImageUri) {
                                placeholder(R.drawable.ic_royal_crown)
                                error(R.drawable.ic_royal_crown)
                            }
                        } else {
                            binding.ivProfileAvatar.setImageResource(R.drawable.ic_royal_crown)
                        }

                        binding.tvProfileStatBooks.text = state.stats.totalBooks.toString()
                        binding.tvProfileStatPages.text = state.stats.totalPagesRead.toString()
                        binding.tvProfileStatSessions.text = state.stats.readingStreak.totalSessions.toString()
                        binding.tvProfileLongestStreak.text = getString(
                            R.string.home_streak_longest_format,
                            state.stats.readingStreak.longestStreak
                        )

                        achievementAdapter.submitList(state.stats.achievements)

                        if (binding.switchProfileNotifications.isChecked != state.notificationEnabled) {
                            isUpdatingNotificationSwitch = true
                            binding.switchProfileNotifications.isChecked = state.notificationEnabled
                            isUpdatingNotificationSwitch = false
                        }

                        binding.tvProfileNotificationStatus.setText(
                            if (state.notificationEnabled) {
                                R.string.profile_notifications_status_on
                            } else {
                                R.string.profile_notifications_status_off
                            }
                        )

                        reminderAdapter.submitList(state.reminders)
                        binding.rvProfileReminders.isVisible = state.reminders.isNotEmpty()
                        binding.tvRemindersEmpty.isVisible = state.reminders.isEmpty()

                        val targetThemeChipId = when (state.themePreference) {
                            ThemePreference.SYSTEM -> R.id.chip_theme_system
                            ThemePreference.LIGHT -> R.id.chip_theme_light
                            ThemePreference.DARK -> R.id.chip_theme_dark
                        }
                        if (binding.chipGroupProfileTheme.checkedChipId != targetThemeChipId) {
                            isUpdatingThemeChips = true
                            binding.chipGroupProfileTheme.check(targetThemeChipId)
                            isUpdatingThemeChips = false
                        }
                    }
                }

                launch {
                    profileViewModel.messageEvent.collect { message ->
                        if (message != null) {
                            Snackbar.make(binding.root, message, Snackbar.LENGTH_SHORT).show()
                            profileViewModel.consumeMessageEvent()
                        }
                    }
                }
            }
        }
    }

    private fun showReminderDialog(existing: ReminderEntity?) {
        val dialogBinding = DialogReminderBinding.inflate(layoutInflater)
        val parsed = existing?.let { ReminderTimeCalculator.parseHourMinute(it.reminderTime) }
        var selectedHour = parsed?.first ?: 20
        var selectedMinute = parsed?.second ?: 0

        dialogBinding.btnDialogPickTime.text =
            ReminderTimeCalculator.formatTime(selectedHour, selectedMinute)

        val initialDays = existing?.let { ReminderWeekday.parseRepeatDays(it.repeatDays) }
            ?: ReminderWeekday.entries.toSet()

        val dayChips = mapOf(
            ReminderWeekday.MON to dialogBinding.chipDayMon,
            ReminderWeekday.TUE to dialogBinding.chipDayTue,
            ReminderWeekday.WED to dialogBinding.chipDayWed,
            ReminderWeekday.THU to dialogBinding.chipDayThu,
            ReminderWeekday.FRI to dialogBinding.chipDayFri,
            ReminderWeekday.SAT to dialogBinding.chipDaySat,
            ReminderWeekday.SUN to dialogBinding.chipDaySun
        )
        dayChips.forEach { (weekday, chip) ->
            chip.isChecked = weekday in initialDays
        }

        dialogBinding.btnDialogPickTime.setOnClickListener {
            val picker = MaterialTimePicker.Builder()
                .setTimeFormat(TimeFormat.CLOCK_24H)
                .setHour(selectedHour)
                .setMinute(selectedMinute)
                .setTitleText(R.string.reminder_dialog_time_label)
                .build()
            picker.addOnPositiveButtonClickListener {
                selectedHour = picker.hour
                selectedMinute = picker.minute
                dialogBinding.btnDialogPickTime.text =
                    ReminderTimeCalculator.formatTime(selectedHour, selectedMinute)
            }
            picker.show(parentFragmentManager, "reminder_time_picker")
        }

        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle(
                if (existing == null) R.string.reminder_dialog_add_title else R.string.reminder_dialog_edit_title
            )
            .setView(dialogBinding.root)
            .setPositiveButton(R.string.action_save, null)
            .setNegativeButton(R.string.action_cancel, null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val chosenDays = dayChips.filterValues { it.isChecked }.keys
                if (chosenDays.isEmpty()) {
                    dialogBinding.tvDialogReminderError.setText(R.string.reminder_dialog_days_error)
                    dialogBinding.tvDialogReminderError.isVisible = true
                } else {
                    dialogBinding.tvDialogReminderError.isVisible = false
                    profileViewModel.saveReminder(
                        existingId = existing?.id ?: 0L,
                        reminderTime = ReminderTimeCalculator.formatTime(selectedHour, selectedMinute),
                        repeatDaysCsv = ReminderWeekday.toCsv(chosenDays),
                        isEnabled = existing?.isEnabled ?: true
                    )
                    dialog.dismiss()
                }
            }
        }
        dialog.show()
    }

    private fun showEditNameDialog() {
        val dialogBinding = DialogEditNameBinding.inflate(layoutInflater)
        dialogBinding.etDialogDisplayName.setText(profileViewModel.uiState.value.displayName)

        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.profile_edit_name_title)
            .setView(dialogBinding.root)
            .setPositiveButton(R.string.action_save, null)
            .setNegativeButton(R.string.action_cancel, null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val input = dialogBinding.etDialogDisplayName.text?.toString().orEmpty().trim()
                if (input.isEmpty()) {
                    dialogBinding.tilDialogDisplayName.error =
                        getString(R.string.profile_name_empty_error)
                } else {
                    dialogBinding.tilDialogDisplayName.error = null
                    profileViewModel.updateDisplayName(input)
                    dialog.dismiss()
                }
            }
        }
        dialog.show()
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
