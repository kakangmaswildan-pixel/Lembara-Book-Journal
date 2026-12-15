package com.example.presentation.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.ReminderEntity
import com.example.data.local.entity.UserProfileEntity
import com.example.data.repository.AuthRepository
import com.example.data.repository.BookRepository
import com.example.data.repository.JournalRepository
import com.example.data.repository.ReadingSessionRepository
import com.example.data.repository.ReminderRepository
import com.example.data.repository.UserRepository
import com.example.domain.model.LibraryStats
import com.example.domain.model.ThemePreference
import com.example.domain.usecase.CalculateReadingStatsUseCase
import com.example.notifications.ReadingReminderScheduler
import com.example.presentation.common.ThemeManager
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ProfileUiState(
    val isLoading: Boolean = true,
    val displayName: String = "Pembaca Lembara",
    val email: String = "",
    val profileImageUri: String? = null,
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val notificationEnabled: Boolean = false,
    val reminders: List<ReminderEntity> = emptyList(),
    val stats: LibraryStats = LibraryStats()
)

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModel(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
    private val bookRepository: BookRepository,
    private val journalRepository: JournalRepository,
    private val readingSessionRepository: ReadingSessionRepository,
    private val reminderRepository: ReminderRepository,
    private val reminderScheduler: ReadingReminderScheduler,
    private val calculateReadingStatsUseCase: CalculateReadingStatsUseCase = CalculateReadingStatsUseCase()
) : ViewModel() {

    val uiState: StateFlow<ProfileUiState> = authRepository.sessionFlow
        .flatMapLatest { session ->
            val userId = session.userId
            if (userId.isNullOrBlank()) {
                flowOf(ProfileUiState(isLoading = false))
            } else {
                val contentFlow = combine(
                    userRepository.observeProfile(userId),
                    userRepository.observeSettings(userId),
                    bookRepository.observeBooks(userId),
                    journalRepository.observeJournalsWithBook(userId),
                    readingSessionRepository.observeSessionsWithBook(userId)
                ) { profile, settings, books, journals, sessions ->
                    val stats = calculateReadingStatsUseCase.calculate(
                        books = books,
                        journals = journals.map { it.journal },
                        sessions = sessions.map { it.session }
                    )
                    Triple(profile, settings, stats)
                }

                combine(contentFlow, reminderRepository.observeReminders(userId)) { (profile, settings, stats), reminders ->
                    ProfileUiState(
                        isLoading = false,
                        displayName = profile?.displayName?.takeIf { it.isNotBlank() }
                            ?: session.displayName?.takeIf { it.isNotBlank() }
                            ?: "Pembaca Lembara",
                        email = profile?.email?.takeIf { it.isNotBlank() }
                            ?: session.email.orEmpty(),
                        profileImageUri = profile?.profileImageUri,
                        themePreference = settings?.themePreference ?: session.themePreference,
                        notificationEnabled = settings?.notificationEnabled ?: false,
                        reminders = reminders,
                        stats = stats
                    )
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ProfileUiState()
        )

    private val _messageEvent = MutableStateFlow<String?>(null)
    val messageEvent: StateFlow<String?> = _messageEvent.asStateFlow()

    fun updateDisplayName(newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            val session = authRepository.sessionFlow.first()
            val userId = session.userId ?: return@launch
            val existing = userRepository.observeProfile(userId).first()
            if (existing != null) {
                userRepository.updateProfile(existing.copy(displayName = trimmed))
            } else {
                userRepository.updateProfile(
                    UserProfileEntity(
                        id = userId,
                        firebaseUid = userId,
                        displayName = trimmed,
                        email = session.email.orEmpty()
                    )
                )
            }
            authRepository.updateSessionDisplayName(trimmed)
            _messageEvent.value = "Nama profil berhasil diperbarui."
        }
    }

    fun updateProfilePhoto(photoUri: String?) {
        viewModelScope.launch {
            val session = authRepository.sessionFlow.first()
            val userId = session.userId ?: return@launch
            val existing = userRepository.observeProfile(userId).first() ?: return@launch
            userRepository.updateProfile(existing.copy(profileImageUri = photoUri))
            _messageEvent.value = "Foto profil berhasil diperbarui."
        }
    }

    fun updateThemePreference(preference: ThemePreference) {
        viewModelScope.launch {
            val userId = authRepository.sessionFlow.first().userId
            if (!userId.isNullOrBlank()) {
                userRepository.updateThemePreference(userId, preference)
            }
            authRepository.updateThemePreference(preference)
            ThemeManager.applyTheme(preference)
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            val userId = authRepository.sessionFlow.first().userId ?: return@launch
            userRepository.updateNotificationEnabled(userId, enabled)
            val reminders = reminderRepository.observeReminders(userId).first()
            reminderScheduler.syncReminders(userId, enabled, reminders)
        }
    }

    fun saveReminder(existingId: Long, reminderTime: String, repeatDaysCsv: String, isEnabled: Boolean = true) {
        viewModelScope.launch {
            try {
                val userId = authRepository.sessionFlow.first().userId ?: return@launch
                val savedId = reminderRepository.saveReminder(
                    ReminderEntity(
                        id = existingId,
                        userId = userId,
                        reminderTime = reminderTime,
                        repeatDays = repeatDaysCsv,
                        isEnabled = isEnabled
                    )
                )
                val notificationsEnabled = userRepository.observeSettings(userId).first()?.notificationEnabled ?: false
                if (notificationsEnabled) {
                    val savedEntity = ReminderEntity(
                        id = savedId,
                        userId = userId,
                        reminderTime = reminderTime,
                        repeatDays = repeatDaysCsv,
                        isEnabled = isEnabled
                    )
                    reminderScheduler.scheduleReminder(userId, savedEntity)
                }
                _messageEvent.value = "Jadwal pengingat membaca disimpan."
            } catch (e: Exception) {
                _messageEvent.value = e.message ?: "Gagal menyimpan jadwal pengingat."
            }
        }
    }

    fun toggleReminderItem(reminder: ReminderEntity, enabled: Boolean) {
        viewModelScope.launch {
            val userId = authRepository.sessionFlow.first().userId ?: return@launch
            val updated = reminder.copy(isEnabled = enabled)
            reminderRepository.saveReminder(updated)
            val notificationsEnabled = userRepository.observeSettings(userId).first()?.notificationEnabled ?: false
            if (notificationsEnabled && enabled) {
                reminderScheduler.scheduleReminder(userId, updated)
            } else {
                reminderScheduler.cancelReminder(updated.id)
            }
        }
    }

    fun deleteReminder(reminder: ReminderEntity) {
        viewModelScope.launch {
            val userId = authRepository.sessionFlow.first().userId ?: return@launch
            reminderRepository.deleteReminder(reminder.id, userId)
            reminderScheduler.cancelReminder(reminder.id)
            _messageEvent.value = "Jadwal pengingat dihapus."
        }
    }

    fun consumeMessageEvent() {
        _messageEvent.value = null
    }
}
