package com.example.domain.usecase

import com.example.domain.model.JournalEntryType

data class BookFormValidationResult(
    val isValid: Boolean,
    val titleError: String? = null,
    val authorError: String? = null,
    val totalPagesError: String? = null,
    val currentPageError: String? = null
)

data class JournalFormValidationResult(
    val isValid: Boolean,
    val contentError: String? = null,
    val quoteError: String? = null,
    val pageError: String? = null
)

class ValidateContentInputUseCase {

    fun validateBookForm(
        title: String,
        author: String,
        totalPagesText: String,
        currentPageText: String
    ): BookFormValidationResult {
        val titleError = if (title.trim().isEmpty()) "Judul buku wajib diisi." else null
        val authorError = if (author.trim().isEmpty()) "Nama penulis wajib diisi." else null

        val totalPages = totalPagesText.trim().toIntOrNull()
        val totalPagesError = when {
            totalPagesText.trim().isEmpty() -> "Total halaman wajib diisi."
            totalPages == null || totalPages <= 0 -> "Total halaman harus lebih dari 0."
            else -> null
        }

        val currentPage = if (currentPageText.trim().isEmpty()) 0 else currentPageText.trim().toIntOrNull()
        val currentPageError = when {
            currentPage == null || currentPage < 0 -> "Halaman saat ini tidak valid."
            totalPages != null && totalPages > 0 && currentPage > totalPages ->
                "Halaman saat ini tidak boleh melebihi total halaman ($totalPages)."
            else -> null
        }

        return BookFormValidationResult(
            isValid = titleError == null &&
                authorError == null &&
                totalPagesError == null &&
                currentPageError == null,
            titleError = titleError,
            authorError = authorError,
            totalPagesError = totalPagesError,
            currentPageError = currentPageError
        )
    }

    fun validateJournalForm(
        entryType: JournalEntryType,
        content: String,
        quoteText: String,
        pageText: String
    ): JournalFormValidationResult {
        val quoteError = if (entryType == JournalEntryType.FAVORITE_QUOTE && quoteText.trim().isEmpty()) {
            "Teks kutipan wajib diisi untuk entri kutipan favorit."
        } else {
            null
        }

        val contentError = if (content.trim().isEmpty() && quoteText.trim().isEmpty()) {
            "Isi catatan jurnal tidak boleh kosong."
        } else {
            null
        }

        val pageTrimmed = pageText.trim()
        val pageError = if (pageTrimmed.isNotEmpty()) {
            val parsed = pageTrimmed.toIntOrNull()
            if (parsed == null || parsed <= 0) "Nomor halaman harus berupa angka positif." else null
        } else {
            null
        }

        return JournalFormValidationResult(
            isValid = contentError == null && quoteError == null && pageError == null,
            contentError = contentError,
            quoteError = quoteError,
            pageError = pageError
        )
    }
}
