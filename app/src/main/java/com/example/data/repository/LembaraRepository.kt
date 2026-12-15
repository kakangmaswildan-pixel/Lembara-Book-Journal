package com.example.data.repository

import com.example.data.local.LembaraDatabase
import com.example.data.local.entity.Book
import com.example.data.local.entity.JournalEntry
import com.example.data.local.entity.LocalProfile
import com.example.data.local.entity.ReadingSession
import com.example.data.local.entity.UserBook
import com.example.data.local.entity.UserBookWithBook
import com.example.data.local.entity.UserPreferences
import com.example.ui.components.RoyalAssets
import com.example.ui.model.LiteracyBadge
import com.example.ui.model.LiteracyStatistics
import com.example.ui.model.ReadingStreak
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.TimeZone
import java.util.UUID

class LembaraRepository(private val database: LembaraDatabase) {

    private val profileDao = database.localProfileDao()
    private val bookDao = database.bookDao()
    private val userBookDao = database.userBookDao()
    private val readingSessionDao = database.readingSessionDao()
    private val journalDao = database.journalEntryDao()
    private val preferencesDao = database.userPreferencesDao()

    private fun normalizeEntryType(type: String): String {
        return when (type.trim()) {
            "Kutipan", "Kutipan Menarik" -> "Kutipan"
            else -> "Catatan Bab"
        }
    }

    private fun deriveQuoteTitle(quoteText: String): String {
        val clean = quoteText.trim()
        return if (clean.length > 48) "${clean.take(48)}..." else clean.ifBlank { "Kutipan Bacaan" }
    }

    private fun normalizedBookKey(book: Book): Pair<String, String> {
        return book.title.trim().lowercase() to book.author.trim().lowercase()
    }

    private fun mergeBookMetadata(canonical: Book, incoming: Book): Book {
        return canonical.copy(
            totalPages = maxOf(canonical.totalPages, incoming.totalPages).coerceAtLeast(1),
            year = canonical.year.ifBlank { incoming.year },
            publisher = canonical.publisher.ifBlank { incoming.publisher },
            category = if (canonical.category.isBlank() || canonical.category == "Umum") {
                incoming.category.ifBlank { canonical.category }
            } else {
                canonical.category
            },
            isbn = canonical.isbn.ifBlank { incoming.isbn },
            coverTheme = canonical.coverTheme.ifBlank { incoming.coverTheme }
        )
    }

    private fun computeSyncedStatus(currentStatus: String, currentPage: Int, totalPages: Int): String {
        val safeTotal = totalPages.coerceAtLeast(1)
        return when {
            currentPage >= safeTotal -> "Selesai"
            currentPage > 0 && currentStatus == "Ingin Dibaca" -> "Sedang Dibaca"
            currentPage > 0 && currentStatus.isBlank() -> "Sedang Dibaca"
            else -> currentStatus.ifBlank { "Ingin Dibaca" }
        }
    }

    // -------------------------------------------------------------
    // PROFILE & WORKSPACE
    // -------------------------------------------------------------
    fun getProfile(userId: String): Flow<LocalProfile?> = profileDao.getProfile(userId)

    suspend fun saveProfile(profile: LocalProfile) = withContext(Dispatchers.IO) {
        profileDao.insertOrUpdate(profile)
    }

    // -------------------------------------------------------------
    // PREFERENCES
    // -------------------------------------------------------------
    fun getPreferences(userId: String): Flow<UserPreferences?> = preferencesDao.getPreferences(userId)

    suspend fun updateThemeMode(userId: String, mode: String) = withContext(Dispatchers.IO) {
        val current = preferencesDao.getPreferencesOnce(userId)
        if (current == null) {
            preferencesDao.insertOrUpdate(UserPreferences(userId = userId, themeMode = mode))
        } else {
            preferencesDao.updateThemeMode(userId, mode)
        }
    }

    // -------------------------------------------------------------
    // BOOKS & USER BOOKS
    // -------------------------------------------------------------
    fun getAllCatalogBooks(): Flow<List<Book>> = bookDao.getAllBooks()

    fun getUserBooks(userId: String, filterStatus: String = "Semua"): Flow<List<UserBookWithBook>> {
        return if (filterStatus == "Semua") {
            userBookDao.getAllUserBooks(userId)
        } else {
            userBookDao.getUserBooksByStatus(userId, filterStatus)
        }
    }

    fun getUserBookDetail(userId: String, bookId: String): Flow<UserBookWithBook?> {
        return userBookDao.getUserBookWithBook(userId, bookId)
    }

    fun getCompletedBooksCount(userId: String): Flow<Int> = userBookDao.getCompletedBooksCount(userId)

    fun getTotalPagesRead(userId: String): Flow<Int> = userBookDao.getTotalPagesRead(userId).map { it ?: 0 }

    // -------------------------------------------------------------
    // ROYAL LIBRARY GAMIFICATION (OFFLINE-FIRST & REACTIVE)
    // -------------------------------------------------------------
    fun getReadingStreak(
        userId: String,
        timeZone: TimeZone = TimeZone.getDefault(),
        nowMillisProvider: () -> Long = { System.currentTimeMillis() }
    ): Flow<ReadingStreak> {
        return readingSessionDao.getSessionsForUser(userId).map { sessions ->
            calculateReadingStreak(
                sessions = sessions,
                timeZone = timeZone,
                nowMillis = nowMillisProvider()
            )
        }
    }

    fun getLiteracyStatistics(
        userId: String,
        timeZone: TimeZone = TimeZone.getDefault(),
        nowMillisProvider: () -> Long = { System.currentTimeMillis() }
    ): Flow<LiteracyStatistics> {
        return combine(
            getReadingStreak(userId, timeZone, nowMillisProvider),
            userBookDao.getCompletedBooksCount(userId),
            journalDao.getPublishedJournals(userId)
        ) { streak, completedCount, publishedJournals ->
            val validEntriesCount = publishedJournals.count { entry ->
                !entry.isDraft && (
                    entry.title.isNotBlank() ||
                        entry.content.isNotBlank() ||
                        entry.quoteText.isNotBlank()
                    )
            }
            LiteracyStatistics(
                readingStreak = streak,
                totalSessions = streak.totalSessions,
                consecutiveDays = streak.currentStreak,
                completedBooksCount = completedCount,
                validJournalEntriesCount = validEntriesCount
            )
        }
    }

    fun getLiteracyBadges(
        userId: String,
        timeZone: TimeZone = TimeZone.getDefault(),
        nowMillisProvider: () -> Long = { System.currentTimeMillis() }
    ): Flow<List<LiteracyBadge>> {
        return getLiteracyStatistics(userId, timeZone, nowMillisProvider).map { stats ->
            buildRoyalBadges(stats)
        }
    }

    companion object {
        private fun toLocalDayKey(epochMillis: Long, timeZone: TimeZone): Int {
            val cal = Calendar.getInstance(timeZone).apply { timeInMillis = epochMillis }
            return cal.get(Calendar.YEAR) * 10000 +
                (cal.get(Calendar.MONTH) + 1) * 100 +
                cal.get(Calendar.DAY_OF_MONTH)
        }

        private fun calendarToDayKey(cal: Calendar): Int {
            return cal.get(Calendar.YEAR) * 10000 +
                (cal.get(Calendar.MONTH) + 1) * 100 +
                cal.get(Calendar.DAY_OF_MONTH)
        }

        fun calculateReadingStreak(
            sessions: List<ReadingSession>,
            timeZone: TimeZone = TimeZone.getDefault(),
            nowMillis: Long = System.currentTimeMillis()
        ): ReadingStreak {
            if (sessions.isEmpty()) {
                return ReadingStreak(
                    totalSessions = 0,
                    uniqueReadingDays = 0,
                    currentStreak = 0,
                    readToday = false,
                    lastSessionDate = null
                )
            }

            val uniqueDayKeys = sessions.map { toLocalDayKey(it.sessionDate, timeZone) }.toSet()
            val lastSessionDate = sessions.maxOfOrNull { it.sessionDate }

            val anchorCal = Calendar.getInstance(timeZone).apply { timeInMillis = nowMillis }
            val todayKey = calendarToDayKey(anchorCal)
            val readToday = todayKey in uniqueDayKeys

            val yesterdayCal = (anchorCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
            val yesterdayKey = calendarToDayKey(yesterdayCal)

            val streakCount = when {
                readToday -> {
                    var count = 0
                    val cursor = anchorCal.clone() as Calendar
                    while (calendarToDayKey(cursor) in uniqueDayKeys) {
                        count++
                        cursor.add(Calendar.DAY_OF_YEAR, -1)
                    }
                    count
                }
                yesterdayKey in uniqueDayKeys -> {
                    var count = 0
                    val cursor = yesterdayCal.clone() as Calendar
                    while (calendarToDayKey(cursor) in uniqueDayKeys) {
                        count++
                        cursor.add(Calendar.DAY_OF_YEAR, -1)
                    }
                    count
                }
                else -> 0
            }

            return ReadingStreak(
                totalSessions = sessions.size,
                uniqueReadingDays = uniqueDayKeys.size,
                currentStreak = streakCount,
                readToday = readToday,
                lastSessionDate = lastSessionDate
            )
        }

        fun buildRoyalBadges(stats: LiteracyStatistics): List<LiteracyBadge> {
            val sessionsProgress = (stats.totalSessions.toFloat() / 1f).coerceIn(0f, 1f)
            val streakProgress = (stats.consecutiveDays.toFloat() / 7f).coerceIn(0f, 1f)
            val booksProgress = (stats.completedBooksCount.toFloat() / 1f).coerceIn(0f, 1f)
            val journalProgress = (stats.validJournalEntriesCount.toFloat() / 5f).coerceIn(0f, 1f)

            return listOf(
                LiteracyBadge(
                    id = "lembar_pertama",
                    title = "Lembar Pertama",
                    royalTitle = "The Royal Scribe",
                    description = "Langkah awal menapaki ruang baca Perpustakaan Kerajaan dengan mencatat sesi membaca perdana.",
                    requirementText = "Catat minimal 1 sesi membaca.",
                    progressLabel = "${stats.totalSessions.coerceAtMost(1)}/1 sesi",
                    progressFraction = sessionsProgress,
                    isUnlocked = stats.totalSessions >= 1,
                    iconResource = RoyalAssets.SCROLL
                ),
                LiteracyBadge(
                    id = "penjaga_ritme",
                    title = "Penjaga Ritme",
                    royalTitle = "The Royal Guardian",
                    description = "Kesetiaan menjaga nyala lentera literasi tanpa putus selama tujuh hari beruntun.",
                    requirementText = "Membaca selama 7 hari berturut-turut.",
                    progressLabel = "${stats.consecutiveDays.coerceAtMost(7)}/7 hari",
                    progressFraction = streakProgress,
                    isUnlocked = stats.consecutiveDays >= 7,
                    iconResource = RoyalAssets.CROWN,
                    secondaryIconResource = RoyalAssets.BOOKMARK
                ),
                LiteracyBadge(
                    id = "penuntas_kisah",
                    title = "Penuntas Kisah",
                    royalTitle = "The Master of Tales",
                    description = "Menyelesaikan sebuah kitab hingga halaman pemungkas dengan penuh ketekunan.",
                    requirementText = "Selesaikan minimal 1 buku hingga status Selesai.",
                    progressLabel = "${stats.completedBooksCount.coerceAtMost(1)}/1 buku",
                    progressFraction = booksProgress,
                    isUnlocked = stats.completedBooksCount >= 1,
                    iconResource = RoyalAssets.BOOK_SHIELD
                ),
                LiteracyBadge(
                    id = "perangkai_refleksi",
                    title = "Perangkai Refleksi",
                    royalTitle = "The Royal Chronicler",
                    description = "Mengabadikan pemikiran, catatan bab, dan kutipan berharga dalam kronik kerajaan.",
                    requirementText = "Tulis minimal 5 entri jurnal atau kutipan valid (draf tidak dihitung).",
                    progressLabel = "${stats.validJournalEntriesCount.coerceAtMost(5)}/5 entri",
                    progressFraction = journalProgress,
                    isUnlocked = stats.validJournalEntriesCount >= 5,
                    iconResource = RoyalAssets.SCROLL,
                    secondaryIconResource = RoyalAssets.LAUREL
                )
            )
        }
    }

    suspend fun updateReadingProgress(
        userId: String,
        bookId: String,
        newPage: Int,
        totalPages: Int,
        notes: String = ""
    ) = withContext(Dispatchers.IO) {
        val existing = userBookDao.getUserBookOnce(userId, bookId)
        val safeTotal = totalPages.coerceAtLeast(1)
        val validPage = newPage.coerceIn(0, safeTotal)
        val newStatus = when {
            validPage >= safeTotal -> "Selesai"
            validPage > 0 -> "Sedang Dibaca"
            else -> existing?.status ?: "Ingin Dibaca"
        }

        userBookDao.updateProgress(
            userId = userId,
            bookId = bookId,
            currentPage = validPage,
            status = newStatus,
            updatedAt = System.currentTimeMillis()
        )

        val prevPage = existing?.currentPage ?: 0
        if (validPage > prevPage) {
            readingSessionDao.insertSession(
                ReadingSession(
                    userId = userId,
                    bookId = bookId,
                    startPage = prevPage,
                    endPage = validPage,
                    durationMinutes = ((validPage - prevPage) * 1.5).toInt().coerceAtLeast(5),
                    notes = notes
                )
            )
        }
    }

    suspend fun addBookToUserLibrary(
        userId: String,
        book: Book,
        status: String = "Sedang Dibaca",
        currentPage: Int = 0
    ) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val incomingKey = normalizedBookKey(book)
        val allBooks = bookDao.getAllBooksOnce()
        val matchedBook = allBooks.firstOrNull { normalizedBookKey(it) == incomingKey }
            ?: bookDao.getBookByIdOnce(book.id)

        val canonicalBook = if (matchedBook != null) {
            val merged = mergeBookMetadata(matchedBook, book)
            if (merged != matchedBook) {
                bookDao.updateBook(merged)
            }
            merged
        } else {
            val sanitized = book.copy(
                title = book.title.trim(),
                author = book.author.trim(),
                totalPages = book.totalPages.coerceAtLeast(1),
                category = book.category.trim().ifBlank { "Umum" }
            )
            bookDao.insertBook(sanitized)
            sanitized
        }

        val existingUserBook = userBookDao.getUserBookOnce(userId, canonicalBook.id)
        val clampedIncomingPage = currentPage.coerceIn(0, canonicalBook.totalPages.coerceAtLeast(1))

        if (existingUserBook == null) {
            val finalStatus = computeSyncedStatus(status, clampedIncomingPage, canonicalBook.totalPages)
            userBookDao.insertUserBook(
                UserBook(
                    userId = userId,
                    bookId = canonicalBook.id,
                    status = finalStatus,
                    currentPage = clampedIncomingPage,
                    startDate = if (clampedIncomingPage > 0 || finalStatus == "Sedang Dibaca") now else null,
                    finishDate = if (finalStatus == "Selesai") now else null,
                    updatedAt = now
                )
            )
        } else {
            val mergedPage = maxOf(existingUserBook.currentPage, clampedIncomingPage)
                .coerceIn(0, canonicalBook.totalPages.coerceAtLeast(1))
            val baseStatus = if (existingUserBook.status == "Ingin Dibaca" && status != "Ingin Dibaca") {
                status
            } else {
                existingUserBook.status
            }
            val mergedStatus = computeSyncedStatus(baseStatus, mergedPage, canonicalBook.totalPages)
            userBookDao.updateUserBook(
                existingUserBook.copy(
                    currentPage = mergedPage,
                    status = mergedStatus,
                    startDate = existingUserBook.startDate ?: if (mergedPage > 0) now else null,
                    finishDate = existingUserBook.finishDate ?: if (mergedStatus == "Selesai") now else null,
                    updatedAt = now
                )
            )
        }
    }

    suspend fun removeBookFromLibrary(userId: String, bookId: String) = withContext(Dispatchers.IO) {
        userBookDao.deleteUserBook(userId, bookId)
    }

    // -------------------------------------------------------------
    // UNIFIED JOURNALS, QUOTES & DRAFTS
    // -------------------------------------------------------------
    fun getPublishedJournals(
        userId: String,
        bookIdFilter: String = "Semua",
        typeFilter: String = "Semua"
    ): Flow<List<JournalEntry>> {
        val baseFlow = if (bookIdFilter == "Semua") {
            journalDao.getPublishedJournals(userId)
        } else {
            journalDao.getJournalsForBook(userId, bookIdFilter)
        }

        return if (typeFilter == "Semua") {
            baseFlow
        } else {
            val normalizedType = normalizeEntryType(typeFilter)
            baseFlow.map { list -> list.filter { normalizeEntryType(it.entryType) == normalizedType } }
        }
    }

    fun getJournalById(id: String): Flow<JournalEntry?> = journalDao.getJournalById(id)

    fun getLatestDraft(userId: String): Flow<JournalEntry?> = journalDao.getLatestDraft(userId)

    fun getJournalCount(userId: String): Flow<Int> = journalDao.getJournalCount(userId)

    suspend fun saveJournal(journal: JournalEntry) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val normalizedType = normalizeEntryType(journal.entryType)
        val cleanQuote = if (normalizedType == "Kutipan") {
            journal.quoteText.trim().ifBlank { journal.content.trim() }
        } else {
            journal.quoteText.trim()
        }
        val cleanTitle = if (normalizedType == "Kutipan") {
            journal.title.trim().ifBlank { deriveQuoteTitle(cleanQuote) }
        } else {
            journal.title.trim()
        }
        val cleanContent = if (normalizedType == "Kutipan") {
            journal.content.trim().ifBlank { cleanQuote }
        } else {
            journal.content.trim()
        }

        val normalizedJournal = journal.copy(
            title = cleanTitle,
            entryType = normalizedType,
            chapter = journal.chapter.trim(),
            page = journal.page.trim(),
            content = cleanContent,
            quoteText = cleanQuote,
            updatedAt = now
        )

        val existsById = journalDao.getJournalByIdOnce(normalizedJournal.id)
        if (existsById != null) {
            journalDao.updateJournal(normalizedJournal)
            return@withContext
        }

        if (!normalizedJournal.isDraft) {
            val existingUserJournals = journalDao.getAllJournalsForUserOnce(normalizedJournal.userId)
                .filter { !it.isDraft && it.bookId == normalizedJournal.bookId && normalizeEntryType(it.entryType) == normalizedType }
            val duplicate = existingUserJournals.firstOrNull { existing ->
                if (normalizedType == "Kutipan") {
                    existing.quoteText.trim().ifBlank { existing.content.trim() }
                        .equals(cleanQuote, ignoreCase = true)
                } else {
                    existing.title.trim().equals(cleanTitle, ignoreCase = true) &&
                        existing.content.trim().equals(cleanContent, ignoreCase = true)
                }
            }
            if (duplicate != null) {
                journalDao.updateJournal(
                    duplicate.copy(
                        title = cleanTitle.ifBlank { duplicate.title },
                        entryType = normalizedType,
                        chapter = normalizedJournal.chapter.ifBlank { duplicate.chapter },
                        page = normalizedJournal.page.ifBlank { duplicate.page },
                        content = cleanContent.ifBlank { duplicate.content },
                        quoteText = cleanQuote.ifBlank { duplicate.quoteText },
                        updatedAt = now
                    )
                )
                return@withContext
            }
        }

        journalDao.insertJournal(normalizedJournal)
    }

    suspend fun deleteJournal(id: String) = withContext(Dispatchers.IO) {
        journalDao.deleteJournalById(id)
    }

    suspend fun discardDrafts(userId: String) = withContext(Dispatchers.IO) {
        journalDao.discardDrafts(userId)
    }

    // -------------------------------------------------------------
    // QUOTES (UNIFIED IN journal_entries WITH entryType = "Kutipan")
    // -------------------------------------------------------------
    fun getQuotes(userId: String, bookIdFilter: String = "Semua"): Flow<List<JournalEntry>> {
        return if (bookIdFilter == "Semua") {
            journalDao.getQuotesForUser(userId)
        } else {
            journalDao.getQuotesForBook(userId, bookIdFilter)
        }
    }

    fun getQuoteCount(userId: String): Flow<Int> = journalDao.getQuoteCount(userId)

    suspend fun saveQuote(quote: JournalEntry) = withContext(Dispatchers.IO) {
        val cleanQuote = quote.quoteText.trim().ifBlank { quote.content.trim() }
        val cleanContent = quote.content.trim().ifBlank { cleanQuote }
        val cleanTitle = quote.title.trim().ifBlank { deriveQuoteTitle(cleanQuote) }
        saveJournal(
            quote.copy(
                title = cleanTitle,
                entryType = "Kutipan",
                content = cleanContent,
                quoteText = cleanQuote,
                isDraft = false
            )
        )
    }

    suspend fun deleteQuote(id: String) = withContext(Dispatchers.IO) {
        journalDao.deleteJournalById(id)
    }

    // -------------------------------------------------------------
    // SYNCHRONIZE & DEDUPLICATE DATABASE
    // -------------------------------------------------------------
    suspend fun syncAndDeduplicateDatabase(userId: String) = withContext(Dispatchers.IO) {
        // 1. Deduplicate Books globally by (normalized title, normalized author)
        val allBooks = bookDao.getAllBooksOnce()
        val bookGroups = allBooks.groupBy { normalizedBookKey(it) }
        val duplicateBookIds = mutableListOf<String>()

        for ((_, group) in bookGroups) {
            if (group.size <= 1) continue

            val sortedGroup = group.sortedWith(
                compareBy<Book>(
                    { !it.id.startsWith("lembara-book-") },
                    { !it.id.startsWith("lembara-preset-") },
                    { it.createdAt },
                    { it.id }
                )
            )
            var canonical = sortedGroup.first()
            val duplicates = sortedGroup.drop(1)

            for (dup in duplicates) {
                canonical = mergeBookMetadata(canonical, dup)
            }
            if (canonical != sortedGroup.first()) {
                bookDao.updateBook(canonical)
            }

            for (dup in duplicates) {
                // Repoint all journal entries and reading sessions
                journalDao.repointBookId(dup.id, canonical.id)
                readingSessionDao.repointBookId(dup.id, canonical.id)

                // Merge user_books across all workspaces referencing dup.id before deleting dup
                val dupUserBooks = userBookDao.getUserBooksByBookIdOnce(dup.id)
                for (dupUb in dupUserBooks) {
                    val canonicalUb = userBookDao.getUserBookOnce(dupUb.userId, canonical.id)
                    if (canonicalUb != null) {
                        val mergedPage = maxOf(canonicalUb.currentPage, dupUb.currentPage)
                            .coerceIn(0, canonical.totalPages.coerceAtLeast(1))
                        val mergedRating = maxOf(canonicalUb.rating, dupUb.rating)
                        val mergedStart = listOfNotNull(canonicalUb.startDate, dupUb.startDate).minOrNull()
                        val mergedFinish = listOfNotNull(canonicalUb.finishDate, dupUb.finishDate).maxOrNull()
                        val mergedNotes = listOf(canonicalUb.notes.trim(), dupUb.notes.trim())
                            .filter { it.isNotBlank() }
                            .distinct()
                            .joinToString("\n")
                        val preferredStatus = if (canonicalUb.updatedAt >= dupUb.updatedAt) {
                            canonicalUb.status
                        } else {
                            dupUb.status
                        }
                        val mergedStatus = computeSyncedStatus(preferredStatus, mergedPage, canonical.totalPages)

                        userBookDao.updateUserBook(
                            canonicalUb.copy(
                                currentPage = mergedPage,
                                status = mergedStatus,
                                startDate = mergedStart,
                                finishDate = mergedFinish,
                                rating = mergedRating,
                                notes = mergedNotes,
                                updatedAt = maxOf(canonicalUb.updatedAt, dupUb.updatedAt)
                            )
                        )
                        userBookDao.deleteUserBookById(dupUb.id)
                    } else {
                        userBookDao.deleteUserBookById(dupUb.id)
                        userBookDao.insertUserBook(
                            dupUb.copy(
                                bookId = canonical.id,
                                currentPage = dupUb.currentPage.coerceIn(0, canonical.totalPages.coerceAtLeast(1))
                            )
                        )
                    }
                }
                duplicateBookIds.add(dup.id)
            }
        }

        if (duplicateBookIds.isNotEmpty()) {
            duplicateBookIds.chunked(500).forEach { chunk ->
                bookDao.deleteBooksByIds(chunk)
            }
        }

        // 2. Normalize & Deduplicate Journal Entries (including Kutipan) for this user
        val userJournals = journalDao.getAllJournalsForUserOnce(userId)
        val normalizedJournals = mutableListOf<JournalEntry>()

        for (entry in userJournals) {
            val normalizedType = normalizeEntryType(entry.entryType)
            val fixedQuoteText = if (normalizedType == "Kutipan") {
                entry.quoteText.trim().ifBlank { entry.content.trim() }
            } else {
                entry.quoteText.trim()
            }
            val fixedTitle = if (normalizedType == "Kutipan") {
                entry.title.trim().ifBlank { deriveQuoteTitle(fixedQuoteText) }
            } else {
                entry.title.trim()
            }
            val fixedContent = if (normalizedType == "Kutipan") {
                entry.content.trim().ifBlank { fixedQuoteText }
            } else {
                entry.content.trim()
            }
            val fixedEntry = entry.copy(
                title = fixedTitle,
                entryType = normalizedType,
                chapter = entry.chapter.trim(),
                page = entry.page.trim(),
                content = fixedContent,
                quoteText = fixedQuoteText
            )
            if (fixedEntry != entry) {
                journalDao.updateJournal(fixedEntry)
            }
            normalizedJournals.add(fixedEntry)
        }

        val journalIdsToDelete = mutableListOf<String>()

        // Keep only the newest draft if multiple drafts exist
        val drafts = normalizedJournals.filter { it.isDraft }.sortedByDescending { it.updatedAt }
        if (drafts.size > 1) {
            journalIdsToDelete.addAll(drafts.drop(1).map { it.id })
        }

        // Deduplicate published journals
        val published = normalizedJournals.filter { !it.isDraft }
        val journalGroups = published.groupBy { entry ->
            if (entry.entryType == "Kutipan") {
                "Q|${entry.bookId}|${entry.quoteText.trim().lowercase()}"
            } else {
                "C|${entry.bookId}|${entry.title.trim().lowercase()}|${entry.content.trim().lowercase()}"
            }
        }

        for ((_, group) in journalGroups) {
            if (group.size <= 1) continue
            val sorted = group.sortedWith(
                compareByDescending<JournalEntry> { it.content.length }
                    .thenByDescending { it.page.isNotBlank() }
                    .thenByDescending { it.chapter.isNotBlank() }
                    .thenByDescending { it.updatedAt }
            )
            var survivor = sorted.first()
            val duplicates = sorted.drop(1)
            for (dup in duplicates) {
                survivor = survivor.copy(
                    page = survivor.page.ifBlank { dup.page },
                    chapter = survivor.chapter.ifBlank { dup.chapter },
                    quoteText = survivor.quoteText.ifBlank { dup.quoteText }
                )
            }
            if (survivor != sorted.first()) {
                journalDao.updateJournal(survivor)
            }
            journalIdsToDelete.addAll(duplicates.map { it.id })
        }

        if (journalIdsToDelete.isNotEmpty()) {
            journalIdsToDelete.chunked(500).forEach { chunk ->
                journalDao.deleteJournalsByIds(chunk)
            }
        }

        // 3. Synchronize UserBook progress & status with catalog Book totalPages
        val booksById = bookDao.getAllBooksOnce().associateBy { it.id }
        val userBooks = userBookDao.getAllUserBooksRawOnce(userId)
        for (ub in userBooks) {
            val book = booksById[ub.bookId] ?: continue
            val safeTotal = book.totalPages.coerceAtLeast(1)
            val clampedPage = ub.currentPage.coerceIn(0, safeTotal)
            val syncedStatus = computeSyncedStatus(ub.status, clampedPage, safeTotal)
            if (clampedPage != ub.currentPage || syncedStatus != ub.status) {
                userBookDao.updateUserBook(
                    ub.copy(
                        currentPage = clampedPage,
                        status = syncedStatus,
                        finishDate = ub.finishDate ?: if (syncedStatus == "Selesai") System.currentTimeMillis() else null,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    // -------------------------------------------------------------
    // INITIALIZE NEW USER WORKSPACE (FOR ONBOARDING TUTORIAL)
    // -------------------------------------------------------------
    suspend fun hasAnyUserBooks(userId: String): Boolean = withContext(Dispatchers.IO) {
        userBookDao.getAllUserBooksRawOnce(userId).isNotEmpty()
    }

    suspend fun prepareWorkspaceForUser(
        userId: String,
        defaultName: String = "Pembaca Lembara"
    ): Boolean = withContext(Dispatchers.IO) {
        val existingProfile = profileDao.getProfileOnce(userId)
        val cleanName = defaultName.trim().ifBlank { "Pembaca Lembara" }
        val now = System.currentTimeMillis()

        if (existingProfile == null) {
            profileDao.insertOrUpdate(
                LocalProfile(
                    userId = userId,
                    name = cleanName,
                    bio = "Pembaca yang senang menyimpan kesan bacaan dan kutipan berharga.",
                    createdAt = now,
                    updatedAt = now
                )
            )
        } else if (existingProfile.name.isBlank()) {
            profileDao.insertOrUpdate(existingProfile.copy(name = cleanName, updatedAt = now))
        }

        if (preferencesDao.getPreferencesOnce(userId) == null) {
            preferencesDao.insertOrUpdate(
                UserPreferences(
                    userId = userId,
                    themeMode = "SYSTEM",
                    lastActiveWorkspace = userId
                )
            )
        }

        if (bookDao.getAllBooksOnce().isEmpty()) {
            bookDao.insertBooks(presetCatalogBooks())
        }

        syncAndDeduplicateDatabase(userId)
        userBookDao.getAllUserBooksRawOnce(userId).isEmpty()
    }

    private fun presetCatalogBooks(): List<Book> = listOf(
        Book(
            id = "lembara-book-1",
            title = "Filosofi Teras",
            author = "Henry Manampiring",
            totalPages = 320,
            year = "2018",
            publisher = "Penerbit Buku Kompas",
            category = "Filsafat Praktis",
            isbn = "978-602-412-518-9",
            coverTheme = "terracotta"
        ),
        Book(
            id = "lembara-book-2",
            title = "Atomic Habits",
            author = "James Clear",
            totalPages = 352,
            year = "2019",
            publisher = "Gramedia Pustaka Utama",
            category = "Pengembangan Diri",
            isbn = "978-602-06-3317-6",
            coverTheme = "navy"
        ),
        Book(
            id = "lembara-book-3",
            title = "The Little Prince",
            author = "Antoine de Saint-Exupéry",
            totalPages = 112,
            year = "1943",
            publisher = "Gramedia Pustaka Utama",
            category = "Sastra Klasik",
            isbn = "978-979-22-8410-2",
            coverTheme = "sage"
        ),
        Book(
            id = "lembara-book-4",
            title = "Laut Bercerita",
            author = "Leila S. Chudori",
            totalPages = 379,
            year = "2017",
            publisher = "Kepustakaan Populer Gramedia",
            category = "Fiksi Sejarah",
            isbn = "978-602-424-694-5",
            coverTheme = "ocean"
        ),
        Book(
            id = "lembara-book-5",
            title = "Bumi Manusia",
            author = "Pramoedya Ananta Toer",
            totalPages = 535,
            year = "1980",
            publisher = "Lentera Dipantara",
            category = "Sastra Indonesia",
            isbn = "978-979-97312-3-4",
            coverTheme = "amber"
        )
    )

    // -------------------------------------------------------------
    // SEED INITIAL WORKSPACE
    // -------------------------------------------------------------
    suspend fun seedWorkspaceIfEmpty(userId: String, defaultName: String = "Pembaca Lembara") = withContext(Dispatchers.IO) {
        val existingProfile = profileDao.getProfileOnce(userId)
        if (existingProfile != null) {
            if (preferencesDao.getPreferencesOnce(userId) == null) {
                preferencesDao.insertOrUpdate(
                    UserPreferences(
                        userId = userId,
                        themeMode = "SYSTEM",
                        lastActiveWorkspace = userId
                    )
                )
            }
            syncAndDeduplicateDatabase(userId)
            return@withContext
        }

        // 1. Create Profile
        profileDao.insertOrUpdate(
            LocalProfile(
                userId = userId,
                name = defaultName.ifBlank { "Pembaca Lembara" },
                bio = "Pembaca santai penikmat kopi tubruk, filsafat Stoa, dan sastra Nusantara.",
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
        )

        // 2. Preferences
        preferencesDao.insertOrUpdate(
            UserPreferences(
                userId = userId,
                themeMode = "SYSTEM",
                lastActiveWorkspace = userId
            )
        )

        // 3. Seed Preset Catalog Books
        val b1 = Book(
            id = "lembara-book-1",
            title = "Filosofi Teras",
            author = "Henry Manampiring",
            totalPages = 320,
            year = "2018",
            publisher = "Penerbit Buku Kompas",
            category = "Filsafat Praktis",
            isbn = "978-602-412-518-9",
            coverTheme = "terracotta"
        )
        val b2 = Book(
            id = "lembara-book-2",
            title = "Atomic Habits",
            author = "James Clear",
            totalPages = 352,
            year = "2019",
            publisher = "Gramedia Pustaka Utama",
            category = "Pengembangan Diri",
            isbn = "978-602-06-3317-6",
            coverTheme = "navy"
        )
        val b3 = Book(
            id = "lembara-book-3",
            title = "The Little Prince",
            author = "Antoine de Saint-Exupéry",
            totalPages = 112,
            year = "1943",
            publisher = "Gramedia Pustaka Utama",
            category = "Sastra Klasik",
            isbn = "978-979-22-8410-2",
            coverTheme = "sage"
        )
        val b4 = Book(
            id = "lembara-book-4",
            title = "Laut Bercerita",
            author = "Leila S. Chudori",
            totalPages = 379,
            year = "2017",
            publisher = "Kepustakaan Populer Gramedia",
            category = "Fiksi Sejarah",
            isbn = "978-602-424-694-5",
            coverTheme = "ocean"
        )
        val b5 = Book(
            id = "lembara-book-5",
            title = "Bumi Manusia",
            author = "Pramoedya Ananta Toer",
            totalPages = 535,
            year = "1980",
            publisher = "Lentera Dipantara",
            category = "Sastra Indonesia",
            isbn = "978-979-97312-3-4",
            coverTheme = "amber"
        )

        bookDao.insertBooks(listOf(b1, b2, b3, b4, b5))

        // 4. Seed User Library
        val ub1 = UserBook(
            id = UUID.randomUUID().toString(),
            userId = userId,
            bookId = b1.id,
            status = "Sedang Dibaca",
            currentPage = 142,
            startDate = System.currentTimeMillis() - (14L * 86400000L),
            updatedAt = System.currentTimeMillis()
        )
        val ub2 = UserBook(
            id = UUID.randomUUID().toString(),
            userId = userId,
            bookId = b2.id,
            status = "Selesai",
            currentPage = 352,
            startDate = System.currentTimeMillis() - (30L * 86400000L),
            finishDate = System.currentTimeMillis() - (5L * 86400000L),
            rating = 5,
            updatedAt = System.currentTimeMillis()
        )
        val ub3 = UserBook(
            id = UUID.randomUUID().toString(),
            userId = userId,
            bookId = b3.id,
            status = "Selesai",
            currentPage = 112,
            startDate = System.currentTimeMillis() - (45L * 86400000L),
            finishDate = System.currentTimeMillis() - (20L * 86400000L),
            rating = 5,
            updatedAt = System.currentTimeMillis()
        )
        val ub4 = UserBook(
            id = UUID.randomUUID().toString(),
            userId = userId,
            bookId = b4.id,
            status = "Ingin Dibaca",
            currentPage = 0,
            updatedAt = System.currentTimeMillis()
        )

        userBookDao.insertUserBooks(listOf(ub1, ub2, ub3, ub4))

        // 5. Seed Unified Journals (Catatan Bab & Kutipan)
        val j1 = JournalEntry(
            id = UUID.randomUUID().toString(),
            userId = userId,
            bookId = b1.id,
            title = "Belajar Memilah Hal yang Ada di Bawah Kendali",
            entryType = "Catatan Bab",
            chapter = "Bab 4 — Dikotomi Kendali",
            page = "138",
            content = "Hari ini membaca bagian tentang dikotomi kendali terasa begitu menenangkan. Selama ini terlalu banyak energi habis untuk mencemaskan reaksi orang lain dan cuaca keadaan yang memang tidak bisa diatur. Fokus kembali pada niat, sikap, dan respons diri sendiri memberi ruang napas yang jauh lebih lega.",
            createdAt = System.currentTimeMillis() - 86400000L,
            updatedAt = System.currentTimeMillis() - 86400000L
        )
        val j2 = JournalEntry(
            id = UUID.randomUUID().toString(),
            userId = userId,
            bookId = b1.id,
            title = "Latihan STAR untuk Meredam Emosi Sesaat",
            entryType = "Catatan Bab",
            chapter = "Bab 6 — Mengendalikan Emosi",
            page = "119",
            content = "Metode berhenti sejenak (Stop), berpikir jernih (Think), menilai apakah pikiran kita rasional (Assess), lalu merespons (Respond) sangat praktis diterapkan saat menghadapi situasi yang tidak terduga.",
            createdAt = System.currentTimeMillis() - (3L * 86400000L),
            updatedAt = System.currentTimeMillis() - (3L * 86400000L)
        )
        val j3 = JournalEntry(
            id = UUID.randomUUID().toString(),
            userId = userId,
            bookId = b2.id,
            title = "Identitas Baru Lebih Kuat dari Sekadar Target",
            entryType = "Catatan Bab",
            chapter = "Bab 2 — Cara Kebiasaan Membentuk Identitas",
            page = "41",
            content = "Alih-alih berkata 'saya ingin menamatkan 20 buku tahun ini', jauh lebih bermakna jika menggeser cara pandang menjadi 'saya adalah seorang pembaca yang meluangkan 20 menit setiap malam'. Perubahan kecil satu persen setiap hari benar-benar terasa efek majemuknya.",
            createdAt = System.currentTimeMillis() - (10L * 86400000L),
            updatedAt = System.currentTimeMillis() - (10L * 86400000L)
        )

        val q1Quote = "Bukan peristiwanya yang mengguncang ketenangan batin kita, melainkan penilaian dan tafsir kita sendiri terhadap peristiwa tersebut."
        val q1 = JournalEntry(
            id = UUID.randomUUID().toString(),
            userId = userId,
            bookId = b1.id,
            title = deriveQuoteTitle(q1Quote),
            entryType = "Kutipan",
            page = "74",
            quoteText = q1Quote,
            content = "Pengingat lembut setiap kali rencana harian tidak berjalan mulus; kita selalu punya jeda untuk memilih cara memaknainya.",
            createdAt = System.currentTimeMillis() - (2L * 86400000L),
            updatedAt = System.currentTimeMillis() - (2L * 86400000L)
        )

        val q2Quote = "Kita tidak pernah naik setinggi harapan kita, melainkan turun ke tingkat sistem dan kebiasaan harian yang kita bangun."
        val q2 = JournalEntry(
            id = UUID.randomUUID().toString(),
            userId = userId,
            bookId = b2.id,
            title = deriveQuoteTitle(q2Quote),
            entryType = "Kutipan",
            page = "27",
            quoteText = q2Quote,
            content = "Menyiapkan buku di atas meja sejak pagi terbukti jauh lebih efektif daripada sekadar berniat membaca.",
            createdAt = System.currentTimeMillis() - (12L * 86400000L),
            updatedAt = System.currentTimeMillis() - (12L * 86400000L)
        )

        val q3Quote = "Hal-hal paling berharga dalam hidup sering kali tak tampak oleh mata, melainkan hanya bisa dirasakan oleh hati yang jernih."
        val q3 = JournalEntry(
            id = UUID.randomUUID().toString(),
            userId = userId,
            bookId = b3.id,
            title = deriveQuoteTitle(q3Quote),
            entryType = "Kutipan",
            page = "87",
            quoteText = q3Quote,
            content = "Catatan dari percakapan bersama rubah tentang kesetiaan dan tanggung jawab atas apa yang telah kita sayangi.",
            createdAt = System.currentTimeMillis() - (25L * 86400000L),
            updatedAt = System.currentTimeMillis() - (25L * 86400000L)
        )

        journalDao.insertJournals(listOf(j1, j2, j3, q1, q2, q3))
        syncAndDeduplicateDatabase(userId)
    }
}
