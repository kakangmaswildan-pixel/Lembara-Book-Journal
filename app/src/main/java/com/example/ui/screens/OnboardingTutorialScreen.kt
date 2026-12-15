package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.Book
import com.example.ui.components.BookCoverView
import com.example.ui.components.CoverSize
import com.example.ui.components.getCoverPalette
import com.example.ui.viewmodel.JournalViewModel
import com.example.ui.viewmodel.LibraryViewModel

private val TUTORIAL_STARTER_BOOKS = listOf(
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
        id = "lembara-book-5",
        title = "Bumi Manusia",
        author = "Pramoedya Ananta Toer",
        totalPages = 535,
        year = "1980",
        publisher = "Lentera Dipantara",
        category = "Sastra Indonesia",
        isbn = "978-979-97312-3-4",
        coverTheme = "amber"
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
)

@Composable
fun OnboardingTutorialScreen(
    userName: String,
    libraryViewModel: LibraryViewModel,
    journalViewModel: JournalViewModel,
    onTutorialFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val libraryState by libraryViewModel.uiState.collectAsStateWithLifecycle()

    var currentStep by rememberSaveable { mutableIntStateOf(1) } // 1 = Add Book, 2 = Write First Journal
    var selectedBookTitle by rememberSaveable { mutableStateOf("") }
    var selectedBookId by rememberSaveable { mutableStateOf("") }

    // Step 1 states
    var bookInputTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Starter picks, 1 = Manual
    var manualTitle by rememberSaveable { mutableStateOf("") }
    var manualAuthor by rememberSaveable { mutableStateOf("") }
    var manualPagesStr by rememberSaveable { mutableStateOf("") }
    var manualCategory by rememberSaveable { mutableStateOf("Fiksi") }
    var manualCoverTheme by rememberSaveable { mutableStateOf("terracotta") }
    val themes = listOf("terracotta", "navy", "sage", "ocean", "amber", "charcoal")
    val parsedPages = manualPagesStr.toIntOrNull() ?: 0
    val isManualValid = manualTitle.isNotBlank() && manualAuthor.isNotBlank() && parsedPages > 0

    // Step 2 states
    var entryType by rememberSaveable { mutableStateOf("Catatan Bab") }
    var journalTitle by rememberSaveable { mutableStateOf("") }
    var journalChapter by rememberSaveable { mutableStateOf("") }
    var journalPage by rememberSaveable { mutableStateOf("") }
    var journalContent by rememberSaveable { mutableStateOf("") }
    var quoteText by rememberSaveable { mutableStateOf("") }

    val firstName = userName.trim().split(" ").firstOrNull()?.ifBlank { "Pembaca" } ?: "Pembaca"

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Tutorial Progress Header
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "Panduan Awal · Langkah $currentStep dari 2",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                    Text(
                        text = if (currentStep == 1) "50%" else "100%",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                LinearProgressIndicator(
                    progress = { if (currentStep == 1) 0.5f else 1f },
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                )
            }

            AnimatedContent(
                targetState = currentStep,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "tutorial_step_transition"
            ) { step ->
                if (step == 1) {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Halo, $firstName! Mari Isi Rak Bukumu",
                                style = MaterialTheme.typography.headlineSmall,
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("tutorial_step1_title")
                            )
                            Text(
                                text = "Tambahkan buku pertamamu supaya Lembara bisa membantumu mencatat halaman dan kesan membaca.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 21.sp
                            )
                        }

                        TabRow(
                            selectedTabIndex = bookInputTab,
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.clip(RoundedCornerShape(14.dp))
                        ) {
                            Tab(
                                selected = bookInputTab == 0,
                                onClick = { bookInputTab = 0 },
                                text = { Text("Pilih Buku Populer", fontSize = 13.sp) },
                                modifier = Modifier.testTag("tutorial_tab_preset")
                            )
                            Tab(
                                selected = bookInputTab == 1,
                                onClick = { bookInputTab = 1 },
                                text = { Text("Tulis Sendiri", fontSize = 13.sp) },
                                modifier = Modifier.testTag("tutorial_tab_manual")
                            )
                        }

                        if (bookInputTab == 0) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                TUTORIAL_STARTER_BOOKS.forEach { book ->
                                    Card(
                                        shape = RoundedCornerShape(18.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            BookCoverView(
                                                title = book.title,
                                                author = book.author,
                                                coverTheme = book.coverTheme,
                                                size = CoverSize.SMALL
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = book.title,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontFamily = FontFamily.Serif,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = "${book.author} · ${book.totalPages} hal",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Button(
                                                onClick = {
                                                    libraryViewModel.addPresetBook(book)
                                                    selectedBookId = book.id
                                                    selectedBookTitle = book.title
                                                    currentStep = 2
                                                },
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.testTag("tutorial_pick_${book.id}")
                                            ) {
                                                Text("Pilih", fontSize = 13.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "Pratinjau Sampul Buku",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    BookCoverView(
                                        title = manualTitle.ifBlank { "Judul Bukumu" },
                                        author = manualAuthor.ifBlank { "Nama Penulis" },
                                        coverTheme = manualCoverTheme,
                                        size = CoverSize.MEDIUM
                                    )

                                    OutlinedTextField(
                                        value = manualTitle,
                                        onValueChange = { manualTitle = it },
                                        label = { Text("Judul Buku *") },
                                        placeholder = { Text("mis. Perahu Kertas") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("tutorial_book_title_input")
                                    )

                                    OutlinedTextField(
                                        value = manualAuthor,
                                        onValueChange = { manualAuthor = it },
                                        label = { Text("Penulis *") },
                                        placeholder = { Text("mis. Dee Lestari") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("tutorial_book_author_input")
                                    )

                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        OutlinedTextField(
                                            value = manualPagesStr,
                                            onValueChange = { manualPagesStr = it.filter(Char::isDigit).take(5) },
                                            label = { Text("Jumlah Halaman *") },
                                            placeholder = { Text("mis. 320") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("tutorial_book_pages_input")
                                        )
                                        OutlinedTextField(
                                            value = manualCategory,
                                            onValueChange = { manualCategory = it },
                                            label = { Text("Kategori") },
                                            singleLine = true,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        themes.forEach { t ->
                                            val palette = getCoverPalette(t)
                                            val selected = manualCoverTheme == t
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(CircleShape)
                                                    .background(palette.bg)
                                                    .border(
                                                        width = if (selected) 3.dp else 1.dp,
                                                        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                                        shape = CircleShape
                                                    )
                                                    .clickable { manualCoverTheme = t },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (selected) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(8.dp)
                                                            .clip(CircleShape)
                                                            .background(Color.White)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Button(
                                        onClick = {
                                            if (isManualValid) {
                                                libraryViewModel.addBook(
                                                    title = manualTitle,
                                                    author = manualAuthor,
                                                    totalPages = parsedPages,
                                                    category = manualCategory,
                                                    coverTheme = manualCoverTheme,
                                                    status = "Sedang Dibaca",
                                                    currentPage = 1
                                                )
                                                selectedBookTitle = manualTitle.trim()
                                                selectedBookId = ""
                                                currentStep = 2
                                            }
                                        },
                                        enabled = isManualValid,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("tutorial_save_book_button")
                                    ) {
                                        Text("Simpan Buku & Lanjut")
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Step 2: Write First Journal (Typing-like stationery experience)
                    val resolvedBook = libraryState.books.firstOrNull {
                        it.book.id == selectedBookId || it.book.title.equals(selectedBookTitle, ignoreCase = true)
                    } ?: libraryState.books.firstOrNull()
                    val resolvedBookId = resolvedBook?.book?.id ?: selectedBookId
                    val resolvedTitle = resolvedBook?.book?.title ?: selectedBookTitle.ifBlank { "Buku Pertamamu" }

                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Sekarang, Tulis Jurnal Pertamamu",
                                style = MaterialTheme.typography.headlineSmall,
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("tutorial_step2_title")
                            )
                            Text(
                                text = "Catat pemikiran awal atau kalimat berkesan dari buku \"$resolvedTitle\". Rasakan mudahnya menulis di lembaran catatan.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 21.sp
                            )
                        }

                        // Book badge & Entry Type Pill
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = resolvedTitle,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            listOf("Catatan Bab", "Kutipan").forEach { t ->
                                FilterChip(
                                    selected = entryType == t,
                                    onClick = { entryType = t },
                                    label = { Text(t, fontWeight = FontWeight.Medium) },
                                    shape = RoundedCornerShape(50),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.primary
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        // Typing-like Paper Sheet
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (entryType == "Catatan Bab") {
                                        TextField(
                                            value = journalChapter,
                                            onValueChange = { journalChapter = it },
                                            placeholder = { Text("Bab (mis. Bab 1)", fontSize = 12.sp) },
                                            singleLine = true,
                                            colors = TextFieldDefaults.colors(
                                                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                                focusedIndicatorColor = Color.Transparent,
                                                unfocusedIndicatorColor = Color.Transparent
                                            ),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.weight(1.2f)
                                        )
                                    }
                                    TextField(
                                        value = journalPage,
                                        onValueChange = { journalPage = it },
                                        placeholder = { Text("Halaman", fontSize = 12.sp) },
                                        singleLine = true,
                                        colors = TextFieldDefaults.colors(
                                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                            focusedIndicatorColor = Color.Transparent,
                                            unfocusedIndicatorColor = Color.Transparent
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(0.8f)
                                    )
                                }

                                TextField(
                                    value = journalTitle,
                                    onValueChange = { journalTitle = it },
                                    placeholder = {
                                        Text(
                                            text = if (entryType == "Catatan Bab") "Tulis judul catatanmu..." else "Topik kutipan (opsional)",
                                            fontFamily = FontFamily.Serif,
                                            fontSize = 19.sp
                                        )
                                    },
                                    textStyle = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = FontFamily.Serif,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    singleLine = true,
                                    colors = TextFieldDefaults.colors(
                                        focusedContainerColor = Color.Transparent,
                                        unfocusedContainerColor = Color.Transparent,
                                        focusedIndicatorColor = Color.Transparent,
                                        unfocusedIndicatorColor = Color.Transparent
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("tutorial_journal_title_input")
                                )

                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                )

                                if (entryType == "Kutipan") {
                                    TextField(
                                        value = quoteText,
                                        onValueChange = { quoteText = it },
                                        placeholder = {
                                            Text(
                                                "Ketik kalimat kutipan dari buku di sini...",
                                                fontFamily = FontFamily.Serif,
                                                fontStyle = FontStyle.Italic
                                            )
                                        },
                                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                                            fontFamily = FontFamily.Serif,
                                            fontStyle = FontStyle.Italic,
                                            lineHeight = 24.sp
                                        ),
                                        minLines = 3,
                                        colors = TextFieldDefaults.colors(
                                            focusedContainerColor = Color.Transparent,
                                            unfocusedContainerColor = Color.Transparent,
                                            focusedIndicatorColor = Color.Transparent,
                                            unfocusedIndicatorColor = Color.Transparent
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("tutorial_quote_input")
                                    )
                                }

                                TextField(
                                    value = journalContent,
                                    onValueChange = { journalContent = it },
                                    placeholder = {
                                        Text(
                                            text = if (entryType == "Catatan Bab") {
                                                "Mulai mengetik kesan atau poin penting dari bacaanmu hari ini..."
                                            } else {
                                                "Mengapa kalimat ini berkesan bagimu? (opsional)"
                                            }
                                        )
                                    },
                                    textStyle = MaterialTheme.typography.bodyLarge.copy(lineHeight = 25.sp),
                                    minLines = 5,
                                    colors = TextFieldDefaults.colors(
                                        focusedContainerColor = Color.Transparent,
                                        unfocusedContainerColor = Color.Transparent,
                                        focusedIndicatorColor = Color.Transparent,
                                        unfocusedIndicatorColor = Color.Transparent
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("tutorial_journal_content_input")
                                )
                            }
                        }

                        val canSaveJournal = resolvedBookId.isNotBlank() && (
                            (entryType == "Catatan Bab" && journalTitle.isNotBlank() && journalContent.isNotBlank()) ||
                                (entryType == "Kutipan" && quoteText.isNotBlank())
                            )

                        Button(
                            onClick = {
                                journalViewModel.savePublishedJournal(
                                    journalId = null,
                                    bookId = resolvedBookId,
                                    title = journalTitle,
                                    entryType = entryType,
                                    chapter = journalChapter,
                                    page = journalPage,
                                    content = journalContent,
                                    quoteText = if (entryType == "Kutipan") quoteText else "",
                                    onSuccess = onTutorialFinished
                                )
                            },
                            enabled = canSaveJournal,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("tutorial_finish_button")
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Simpan Jurnal & Mulai Membaca", fontWeight = FontWeight.SemiBold)
                        }

                        TextButton(
                            onClick = onTutorialFinished,
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .testTag("tutorial_skip_journal_button")
                        ) {
                            Icon(Icons.Default.EditNote, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Nanti saja, langsung buka Beranda")
                        }
                    }
                }
            }
        }
    }
}
