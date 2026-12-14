package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.BookCoverView
import com.example.ui.components.CoverSize
import com.example.ui.viewmodel.JournalViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JournalEditorScreen(
    journalId: String?,
    presetBookId: String?,
    viewModel: JournalViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val existingEntry by viewModel.getJournalByIdFlow(journalId ?: "").collectAsStateWithLifecycle(initialValue = null)

    var bookId by remember { mutableStateOf(presetBookId ?: uiState.userBooks.firstOrNull()?.book?.id ?: "") }
    var title by remember { mutableStateOf("") }
    var entryType by remember { mutableStateOf("Refleksi") }
    var chapter by remember { mutableStateOf("") }
    var page by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var quoteText by remember { mutableStateOf("") }

    var bookDropdownExpanded by remember { mutableStateOf(false) }
    var showDiscardConfirmDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }

    // Load existing entry data
    LaunchedEffect(existingEntry) {
        val entry = existingEntry
        if (entry != null) {
            bookId = entry.bookId
            title = entry.title
            entryType = entry.entryType
            chapter = entry.chapter
            page = entry.page
            content = entry.content
            quoteText = entry.quoteText
        }
    }

    // Set preset book if new entry
    LaunchedEffect(presetBookId) {
        if (presetBookId != null && journalId == null) {
            bookId = presetBookId
        }
    }

    val selectedBook = uiState.userBooks.find { it.book.id == bookId }?.book

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (journalId == null) "Tulis Jurnal" else "Edit Jurnal",
                        style = MaterialTheme.typography.titleMedium
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (title.isNotBlank() || content.isNotBlank()) {
                                showDiscardConfirmDialog = true
                            } else {
                                onBack()
                            }
                        },
                        modifier = Modifier.testTag("journal_editor_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                actions = {
                    if (journalId != null) {
                        IconButton(
                            onClick = { showDeleteConfirmDialog = true },
                            modifier = Modifier.testTag("journal_editor_delete_button")
                        ) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Hapus", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                    Button(
                        onClick = {
                            viewModel.savePublishedJournal(
                                journalId = journalId,
                                bookId = bookId,
                                title = title,
                                entryType = entryType,
                                chapter = chapter,
                                page = page,
                                content = content,
                                quoteText = quoteText,
                                onSuccess = onBack
                            )
                        },
                        enabled = title.isNotBlank() && content.isNotBlank() && bookId.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.padding(end = 8.dp).testTag("save_journal_button")
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Simpan")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Book Selector
            ExposedDropdownMenuBox(
                expanded = bookDropdownExpanded,
                onExpandedChange = { bookDropdownExpanded = !bookDropdownExpanded }
            ) {
                OutlinedTextField(
                    value = selectedBook?.title ?: "Pilih Buku Bacaan...",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Buku Terkait *") },
                    leadingIcon = {
                        if (selectedBook != null) {
                            BookCoverView(
                                title = selectedBook.title,
                                author = selectedBook.author,
                                coverTheme = selectedBook.coverTheme,
                                size = CoverSize.SMALL,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = bookDropdownExpanded) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().menuAnchor().testTag("journal_book_dropdown")
                )
                ExposedDropdownMenu(
                    expanded = bookDropdownExpanded,
                    onDismissRequest = { bookDropdownExpanded = false }
                ) {
                    uiState.userBooks.forEach { ub ->
                        DropdownMenuItem(
                            text = { Text("${ub.book.title} (${ub.book.author})") },
                            onClick = {
                                bookId = ub.book.id
                                bookDropdownExpanded = false
                            }
                        )
                    }
                }
            }

            // Entry Type Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Refleksi", "Catatan Bab", "Kutipan", "Ulasan").forEach { t ->
                    val isSelected = entryType == t
                    FilterChip(
                        selected = isSelected,
                        onClick = { entryType = t },
                        label = { Text(t, fontSize = 12.sp) },
                        shape = RoundedCornerShape(50),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }
            }

            // Title
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Judul Refleksi atau Pemikiran *") },
                singleLine = true,
                textStyle = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Serif),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                ),
                modifier = Modifier.fillMaxWidth().testTag("journal_title_input")
            )

            // Chapter and Page row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = chapter,
                    onValueChange = { chapter = it },
                    label = { Text("Bab / Bagian") },
                    placeholder = { Text("mis. Bab 4", fontSize = 12.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1.2f)
                )

                OutlinedTextField(
                    value = page,
                    onValueChange = { page = it },
                    label = { Text("Halaman") },
                    placeholder = { Text("mis. 138", fontSize = 12.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(0.8f)
                )
            }

            // Optional Quote
            OutlinedTextField(
                value = quoteText,
                onValueChange = { quoteText = it },
                label = { Text("Kutipan dari Buku (Opsional)") },
                placeholder = { Text("Kutipan kalimat yang membekas di hati...", fontSize = 12.sp) },
                shape = RoundedCornerShape(14.dp),
                minLines = 2,
                maxLines = 4,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = FontFamily.Serif,
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                ),
                modifier = Modifier.fillMaxWidth()
            )

            // Main Content
            OutlinedTextField(
                value = content,
                onValueChange = { content = it },
                label = { Text("Refleksi & Catatan Pribadi *") },
                placeholder = { Text("Tuliskan apa yang Anda pelajari, renungi, dan bagaimana hal ini mengubah cara pandang Anda...", fontSize = 13.sp) },
                shape = RoundedCornerShape(16.dp),
                minLines = 8,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                ),
                modifier = Modifier.fillMaxWidth().testTag("journal_content_input")
            )

            Spacer(modifier = Modifier.height(20.dp))
        }
    }

    // Discard / Save as draft Dialog
    if (showDiscardConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardConfirmDialog = false },
            title = { Text("Simpan Draf?") },
            text = { Text("Anda memiliki perubahan yang belum disimpan. Ingin menyimpannya sebagai draf lokal agar dapat dilanjutkan nanti?") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.saveDraft(
                            journalId = journalId,
                            bookId = bookId,
                            title = title,
                            entryType = entryType,
                            chapter = chapter,
                            page = page,
                            content = content,
                            quoteText = quoteText
                        )
                        showDiscardConfirmDialog = false
                        onBack()
                    }
                ) {
                    Text("Simpan Draf")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showDiscardConfirmDialog = false
                        onBack()
                    }
                ) {
                    Text("Buang")
                }
            }
        )
    }

    // Delete Confirmation Dialog
    if (showDeleteConfirmDialog && journalId != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = { Text("Hapus Catatan Jurnal?") },
            text = { Text("Catatan ini akan dihapus secara permanen dari ruang kerja lokal Anda.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteJournal(journalId)
                        showDeleteConfirmDialog = false
                        onBack()
                    },
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }
}
