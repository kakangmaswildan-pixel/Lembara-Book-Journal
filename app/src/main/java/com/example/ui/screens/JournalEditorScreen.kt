package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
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

    var bookId by rememberSaveable(journalId, presetBookId) {
        mutableStateOf(presetBookId ?: uiState.userBooks.firstOrNull()?.book?.id ?: "")
    }
    var title by rememberSaveable(journalId, presetBookId) { mutableStateOf("") }
    var entryType by rememberSaveable(journalId, presetBookId) { mutableStateOf("Catatan Bab") }
    var chapter by rememberSaveable(journalId, presetBookId) { mutableStateOf("") }
    var page by rememberSaveable(journalId, presetBookId) { mutableStateOf("") }
    var content by rememberSaveable(journalId, presetBookId) { mutableStateOf("") }
    var quoteText by rememberSaveable(journalId, presetBookId) { mutableStateOf("") }

    var bookDropdownExpanded by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var loadedJournalId by rememberSaveable(journalId) { mutableStateOf<String?>(null) }

    LaunchedEffect(existingEntry) {
        val entry = existingEntry
        if (entry != null && loadedJournalId != entry.id) {
            bookId = entry.bookId
            title = entry.title
            entryType = entry.entryType.ifBlank { "Catatan Bab" }
            chapter = entry.chapter
            page = entry.page
            content = entry.content
            quoteText = entry.quoteText
            loadedJournalId = entry.id
        }
    }

    LaunchedEffect(uiState.userBooks, presetBookId, journalId) {
        if (journalId == null) {
            if (presetBookId != null && bookId.isBlank()) {
                bookId = presetBookId
            } else if (bookId.isBlank()) {
                bookId = uiState.userBooks.firstOrNull()?.book?.id.orEmpty()
            }
        }
    }

    val selectedBook = uiState.userBooks.find { it.book.id == bookId }?.book
    val activeTextForCount = if (entryType == "Kutipan") {
        "${quoteText.trim()} ${content.trim()}".trim()
    } else {
        content.trim()
    }
    val wordCount = remember(activeTextForCount) {
        if (activeTextForCount.isBlank()) 0 else activeTextForCount.split(Regex("\\s+")).size
    }

    val transparentFieldColors = TextFieldDefaults.colors(
        focusedContainerColor = Color.Transparent,
        unfocusedContainerColor = Color.Transparent,
        disabledContainerColor = Color.Transparent,
        focusedIndicatorColor = Color.Transparent,
        unfocusedIndicatorColor = Color.Transparent
    )

    val pillFieldColors = TextFieldDefaults.colors(
        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
        focusedIndicatorColor = Color.Transparent,
        unfocusedIndicatorColor = Color.Transparent
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (journalId == null) "Lembar Catatan Baru" else "Ubah Catatan",
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (wordCount > 0) "$wordCount kata tertulis" else "Mulai mengetik dengan tenang",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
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
                                quoteText = if (entryType == "Kutipan") quoteText else "",
                                onSuccess = onBack
                            )
                        },
                        enabled = bookId.isNotBlank() && (
                            (entryType == "Catatan Bab" && title.isNotBlank() && content.isNotBlank()) ||
                                (entryType == "Kutipan" && quoteText.isNotBlank())
                            ),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.padding(end = 10.dp).testTag("save_journal_button")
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
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .align(Alignment.TopCenter)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Compact Book Picker + Entry Type Switcher Strip
                ExposedDropdownMenuBox(
                    expanded = bookDropdownExpanded,
                    onExpandedChange = { bookDropdownExpanded = !bookDropdownExpanded }
                ) {
                    TextField(
                        value = selectedBook?.title ?: "Pilih buku yang sedang kamu baca...",
                        onValueChange = {},
                        readOnly = true,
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
                        colors = pillFieldColors,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .testTag("journal_book_dropdown")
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

                // Entry Type Switcher (Catatan Bab & Kutipan)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    listOf("Catatan Bab", "Kutipan").forEach { t ->
                        val isSelected = entryType == t
                        FilterChip(
                            selected = isSelected,
                            onClick = { entryType = t },
                            label = { Text(t, fontSize = 13.sp, fontWeight = FontWeight.Medium) },
                            shape = RoundedCornerShape(50),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Inline Metadata Pills (Bab & Halaman)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (entryType == "Catatan Bab") {
                        TextField(
                            value = chapter,
                            onValueChange = { chapter = it },
                            placeholder = { Text("Bab / Bagian (mis. Bab 4)", fontSize = 13.sp) },
                            singleLine = true,
                            colors = pillFieldColors,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1.3f)
                        )
                    }
                    TextField(
                        value = page,
                        onValueChange = { page = it },
                        placeholder = { Text("Halaman (mis. 74)", fontSize = 13.sp) },
                        singleLine = true,
                        colors = pillFieldColors,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(0.9f)
                    )
                }

                // Stationery Paper Writing Canvas ("Seperti Mengetik")
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                    shadowElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 12.dp)
                    ) {
                        // Borderless Headline Input (typing feel)
                        TextField(
                            value = title,
                            onValueChange = { title = it },
                            placeholder = {
                                Text(
                                    text = if (entryType == "Catatan Bab") {
                                        "Tulis judul catatanmu di sini..."
                                    } else {
                                        "Topik atau tema kutipan (opsional)..."
                                    },
                                    fontFamily = FontFamily.Serif,
                                    fontSize = 20.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                                )
                            },
                            textStyle = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold,
                                fontSize = 21.sp
                            ),
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                            colors = transparentFieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("journal_title_input")
                        )

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 2.dp)
                        )

                        if (entryType == "Kutipan") {
                            // Quote block with vertical serif accent line
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, top = 6.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 14.dp)
                                        .width(3.dp)
                                        .height(64.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                                TextField(
                                    value = quoteText,
                                    onValueChange = { quoteText = it },
                                    placeholder = {
                                        Text(
                                            text = "Ketik kalimat kutipan dari buku...",
                                            fontFamily = FontFamily.Serif,
                                            fontStyle = FontStyle.Italic,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                        )
                                    },
                                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                                        fontFamily = FontFamily.Serif,
                                        fontStyle = FontStyle.Italic,
                                        lineHeight = 25.sp
                                    ),
                                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                                    minLines = 3,
                                    colors = transparentFieldColors,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("journal_quote_input")
                                )
                            }

                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 2.dp)
                            )
                        }

                        // Distraction-free Typing Body Area
                        TextField(
                            value = content,
                            onValueChange = { content = it },
                            placeholder = {
                                Text(
                                    text = if (entryType == "Catatan Bab") {
                                        "Mulai mengetik poin penting, gagasan, dan perasaanmu setelah membaca bab ini..."
                                    } else {
                                        "Tambahkan refleksi pribadi mengapa kutipan ini bermakna bagimu (opsional)..."
                                    },
                                    lineHeight = 24.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                                )
                            },
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                lineHeight = 26.sp,
                                fontSize = 16.sp
                            ),
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                            minLines = if (entryType == "Catatan Bab") 12 else 7,
                            colors = transparentFieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("journal_content_input")
                        )
                    }
                }

                // Subtle Typing Status Footer
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "$wordCount kata · ${activeTextForCount.length} karakter",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (selectedBook != null) selectedBook.title else "Belum memilih buku",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showDeleteConfirmDialog && journalId != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = { Text("Hapus Catatan Ini?") },
            text = { Text("Catatan ini akan dihapus dari daftar jurnal pribadimu.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirmDialog = false
                        viewModel.deleteJournal(journalId)
                        onBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_delete_editor_journal_button")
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
