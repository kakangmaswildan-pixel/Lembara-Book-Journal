package com.example.presentation.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.JournalWithBook
import com.example.data.local.entity.ReadingSessionWithBook
import com.example.data.repository.AuthRepository
import com.example.data.repository.JournalRepository
import com.example.data.repository.ReadingSessionRepository
import com.example.utils.DateUtils
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

data class CalendarDayActivity(
    val selectedDateMillis: Long = System.currentTimeMillis(),
    val sessions: List<ReadingSessionWithBook> = emptyList(),
    val journals: List<JournalWithBook> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
class CalendarViewModel(
    private val authRepository: AuthRepository,
    private val readingSessionRepository: ReadingSessionRepository,
    private val journalRepository: JournalRepository
) : ViewModel() {

    private val _selectedDateMillis = MutableStateFlow(DateUtils.startOfDayMillis(System.currentTimeMillis()))
    val selectedDateMillis: StateFlow<Long> = _selectedDateMillis.asStateFlow()

    val uiState: StateFlow<CalendarDayActivity> = authRepository.sessionFlow
        .flatMapLatest { session ->
            val userId = session.userId
            if (userId.isNullOrBlank()) {
                flowOf(CalendarDayActivity(_selectedDateMillis.value))
            } else {
                _selectedDateMillis.flatMapLatest { selectedMillis ->
                    val startMillis = DateUtils.startOfDayMillis(selectedMillis)
                    val endMillis = DateUtils.endOfDayExclusiveMillis(selectedMillis)
                    combine(
                        readingSessionRepository.observeSessionsByDateRange(userId, startMillis, endMillis),
                        journalRepository.observeJournalsByDateRange(userId, startMillis, endMillis)
                    ) { sessions, journals ->
                        CalendarDayActivity(
                            selectedDateMillis = startMillis,
                            sessions = sessions,
                            journals = journals
                        )
                    }
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = CalendarDayActivity()
        )

    fun selectDate(year: Int, monthZeroBased: Int, dayOfMonth: Int) {
        val cal = Calendar.getInstance().apply {
            set(year, monthZeroBased, dayOfMonth, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        _selectedDateMillis.value = DateUtils.startOfDayMillis(cal.timeInMillis)
    }

    fun selectDateMillis(timestampMillis: Long) {
        _selectedDateMillis.value = DateUtils.startOfDayMillis(timestampMillis)
    }

    fun selectToday() {
        _selectedDateMillis.value = DateUtils.startOfDayMillis(System.currentTimeMillis())
    }

    fun toggleJournalFavorite(item: JournalWithBook) {
        viewModelScope.launch {
            journalRepository.toggleFavorite(
                journalId = item.journal.id,
                userId = item.journal.userId,
                isFavorite = !item.journal.isFavorite
            )
        }
    }
}
