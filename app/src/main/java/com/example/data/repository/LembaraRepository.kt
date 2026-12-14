package com.example.data.repository

import com.example.data.local.LembaraDatabase
import com.example.data.local.entity.Book
import com.example.data.local.entity.BookQuote
import com.example.data.local.entity.JournalEntry
import com.example.data.local.entity.LocalProfile
import com.example.data.local.entity.ReadingSession
import com.example.data.local.entity.UserBook
import com.example.data.local.entity.UserBookWithBook
import com.example.data.local.entity.UserPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID

class LembaraRepository(private val database: LembaraDatabase) {

    private val profileDao = database.localProfileDao()
    private val bookDao = database.bookDao()
    private val userBookDao = database.userBookDao()
    private val readingSessionDao = database.readingSessionDao()
    private val journalDao = database.journalEntryDao()
    private val quoteDao = database.bookQuoteDao()
    private val preferencesDao = database.userPreferencesDao()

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

    suspend fun updateReadingProgress(
        userId: String,
        bookId: String,
        newPage: Int,
        totalPages: Int,
        notes: String = ""
    ) = withContext(Dispatchers.IO) {
        val existing = userBookDao.getUserBookOnce(userId, bookId)
        val validPage = newPage.coerceIn(0, totalPages)
        val newStatus = when {
            validPage >= totalPages -> "Selesai"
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

        // Record a reading session if progress increased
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
        bookDao.insertBook(book)
        val userBook = UserBook(
            userId = userId,
            bookId = book.id,
            status = status,
            currentPage = currentPage,
            startDate = if (currentPage > 0) System.currentTimeMillis() else null,
            updatedAt = System.currentTimeMillis()
        )
        userBookDao.insertUserBook(userBook)
    }

    suspend fun removeBookFromLibrary(userId: String, bookId: String) = withContext(Dispatchers.IO) {
        userBookDao.deleteUserBook(userId, bookId)
    }

    // -------------------------------------------------------------
    // JOURNALS & DRAFTS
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
            baseFlow.map { list -> list.filter { it.entryType == typeFilter } }
        }
    }

    fun getJournalById(id: String): Flow<JournalEntry?> = journalDao.getJournalById(id)

    fun getLatestDraft(userId: String): Flow<JournalEntry?> = journalDao.getLatestDraft(userId)

    fun getJournalCount(userId: String): Flow<Int> = journalDao.getJournalCount(userId)

    suspend fun saveJournal(journal: JournalEntry) = withContext(Dispatchers.IO) {
        val exists = journalDao.getJournalByIdOnce(journal.id)
        if (exists != null) {
            journalDao.updateJournal(journal.copy(updatedAt = System.currentTimeMillis()))
        } else {
            journalDao.insertJournal(journal)
        }
    }

    suspend fun deleteJournal(id: String) = withContext(Dispatchers.IO) {
        journalDao.deleteJournalById(id)
    }

    suspend fun discardDrafts(userId: String) = withContext(Dispatchers.IO) {
        journalDao.discardDrafts(userId)
    }

    // -------------------------------------------------------------
    // QUOTES
    // -------------------------------------------------------------
    fun getQuotes(userId: String, bookIdFilter: String = "Semua"): Flow<List<BookQuote>> {
        return if (bookIdFilter == "Semua") {
            quoteDao.getQuotesForUser(userId)
        } else {
            quoteDao.getQuotesForBook(userId, bookIdFilter)
        }
    }

    fun getQuoteCount(userId: String): Flow<Int> = quoteDao.getQuoteCount(userId)

    suspend fun saveQuote(quote: BookQuote) = withContext(Dispatchers.IO) {
        quoteDao.insertQuote(quote)
    }

    suspend fun deleteQuote(id: String) = withContext(Dispatchers.IO) {
        quoteDao.deleteQuoteById(id)
    }

    // -------------------------------------------------------------
    // SEED INITIAL WORKSPACE
    // -------------------------------------------------------------
    suspend fun seedWorkspaceIfEmpty(userId: String, defaultName: String = "Pembaca Lembara") = withContext(Dispatchers.IO) {
        val existingProfile = profileDao.getProfileOnce(userId)
        if (existingProfile != null) return@withContext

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

        // 5. Seed Journals
        val j1 = JournalEntry(
            id = UUID.randomUUID().toString(),
            userId = userId,
            bookId = b1.id,
            title = "Belajar Memilah Hal yang Ada di Bawah Kendali",
            entryType = "Refleksi",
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
            entryType = "Refleksi",
            chapter = "Bab 2 — Cara Kebiasaan Membentuk Identitas",
            page = "41",
            content = "Alih-alih berkata 'saya ingin menamatkan 20 buku tahun ini', jauh lebih bermakna jika menggeser cara pandang menjadi 'saya adalah seorang pembaca yang meluangkan 20 menit setiap malam'. Perubahan kecil satu persen setiap hari benar-benar terasa efek majemuknya.",
            createdAt = System.currentTimeMillis() - (10L * 86400000L),
            updatedAt = System.currentTimeMillis() - (10L * 86400000L)
        )

        journalDao.insertJournals(listOf(j1, j2, j3))

        // 6. Seed Quotes
        val q1 = BookQuote(
            id = UUID.randomUUID().toString(),
            userId = userId,
            bookId = b1.id,
            page = "74",
            quote = "Bukan peristiwanya yang mengguncang ketenangan batin kita, melainkan penilaian dan tafsir kita sendiri terhadap peristiwa tersebut.",
            reflection = "Pengingat lembut setiap kali rencana harian tidak berjalan mulus; kita selalu punya jeda untuk memilih cara memaknainya.",
            createdAt = System.currentTimeMillis() - (2L * 86400000L)
        )
        val q2 = BookQuote(
            id = UUID.randomUUID().toString(),
            userId = userId,
            bookId = b2.id,
            page = "27",
            quote = "Kita tidak pernah naik setinggi harapan kita, melainkan turun ke tingkat sistem dan kebiasaan harian yang kita bangun.",
            reflection = "Menyiapkan buku di atas meja sejak pagi terbukti jauh lebih efektif daripada sekadar berniat membaca.",
            createdAt = System.currentTimeMillis() - (12L * 86400000L)
        )
        val q3 = BookQuote(
            id = UUID.randomUUID().toString(),
            userId = userId,
            bookId = b3.id,
            page = "87",
            quote = "Hal-hal paling berharga dalam hidup sering kali tak tampak oleh mata, melainkan hanya bisa dirasakan oleh hati yang jernih.",
            reflection = "Catatan dari percakapan bersama rubah tentang kesetiaan dan tanggung jawab atas apa yang telah kita sayangi.",
            createdAt = System.currentTimeMillis() - (25L * 86400000L)
        )

        quoteDao.insertQuotes(listOf(q1, q2, q3))
    }
}
