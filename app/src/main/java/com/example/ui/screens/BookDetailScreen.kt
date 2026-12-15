package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.BookCoverView
import com.example.ui.components.BookStatusBadge
import com.example.ui.components.CoverSize
import com.example.ui.components.RoyalStatusChip
import com.example.ui.viewmodel.LibraryViewModel
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookDetailScreen(
    bookId: String,
    viewModel: LibraryViewModel,
    onBack: () -> Unit,
    onOpenJournalEditor: (String?, String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val bookDetail by viewModel.getBookDetailFlow(bookId).collectAsStateWithLifecycle(initialValue = null)
    val journals by viewModel.getJournalsForBook(bookId).collectAsStateWithLifecycle(initialValue = emptyList())
    val quotes by viewModel.getQuotesForBook(bookId).collectAsStateWithLifecycle(initialValue = emptyList())

    var selectedSectionTab by remember { mutableIntStateOf(0) } // 0: Jurnal, 1: Kutipan, 2: Info Buku
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var hasTimedOutMissing by remember(bookId) { mutableStateOf(false) }

    val currentItem = bookDetail

    LaunchedEffect(bookId, currentItem) {
        if (currentItem != null) {
            hasTimedOutMissing = false
        } else {
            delay(400)
            hasTimedOutMissing = true
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = "Detail Buku", style = MaterialTheme.typography.titleMedium) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("book_detail_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                actions = {
                    if (currentItem != null) {
                        IconButton(
                            onClick = { showDeleteConfirmDialog = true },
                            modifier = Modifier.testTag("book_detail_delete_button")
                        ) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Hapus dari koleksi", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        modifier = modifier
    ) { innerPadding ->
        if (currentItem == null) {
            Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding).padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                if (hasTimedOutMissing) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Buku tidak ditemukan di koleksi.",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Button(onClick = onBack) {
                            Text("Kembali")
                        }
                    }
                } else {
                    Text("Memuat data buku...")
                }
            }
        } else {
            val book = currentItem.book
            val userBook = currentItem.userBook
            val totalPages = book.totalPages.coerceAtLeast(1)

            var currentPageSlider by remember(userBook.currentPage) {
                mutableFloatStateOf(userBook.currentPage.toFloat())
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Header Cover & Title
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Spacer(modifier = Modifier.height(8.dp))
                        BookCoverView(
                            title = book.title,
                            author = book.author,
                            coverTheme = book.coverTheme,
                            size = CoverSize.LARGE,
                            readStatus = userBook.status
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = book.title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )

                        Text(
                            text = book.author,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = book.category,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            RoyalStatusChip(status = userBook.status)
                        }
                    }
                }

                // Reading Progress Interactive Card
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                        modifier = Modifier.fillMaxWidth().testTag("book_detail_progress_card")
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Progres Membaca",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${((currentPageSlider / totalPages) * 100).toInt().coerceIn(0, 100)}%",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            AnimatedContent(
                                targetState = currentPageSlider.toInt(),
                                transitionSpec = {
                                    (slideInHorizontally { width -> width } + fadeIn()).togetherWith(
                                        slideOutHorizontally { width -> -width } + fadeOut()
                                    )
                                },
                                label = "page_slide_animation"
                            ) { page ->
                                Text(
                                    text = "Halaman $page dari $totalPages",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            BookStatusBadge(
                                status = userBook.status,
                                currentPage = currentPageSlider.toInt(),
                                totalPages = totalPages,
                                showStatusChip = false
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Slider(
                                value = currentPageSlider,
                                onValueChange = { currentPageSlider = it },
                                onValueChangeFinished = {
                                    viewModel.updateProgress(book.id, currentPageSlider.toInt(), totalPages)
                                },
                                valueRange = 0f..totalPages.toFloat(),
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.primary,
                                    activeTrackColor = MaterialTheme.colorScheme.primary
                                )
                            )

                            // Quick bump row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                listOf(5, 10, 25).forEach { bump ->
                                    Surface(
                                        onClick = {
                                            val newP = (currentPageSlider + bump).coerceAtMost(totalPages.toFloat())
                                            currentPageSlider = newP
                                            viewModel.updateProgress(book.id, newP.toInt(), totalPages)
                                        },
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Text(
                                            text = "+$bump Hal",
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }

                                Surface(
                                    onClick = {
                                        currentPageSlider = totalPages.toFloat()
                                        viewModel.updateProgress(book.id, totalPages, totalPages)
                                    },
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.primary
                                ) {
                                    Text(
                                        text = "Tamat",
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                        }
                    }
                }

                // Section Tabs: Jurnal / Kutipan / Info
                item {
                    TabRow(
                        selectedTabIndex = selectedSectionTab,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.clip(RoundedCornerShape(12.dp))
                    ) {
                        Tab(
                            selected = selectedSectionTab == 0,
                            onClick = { selectedSectionTab = 0 },
                            text = { Text("Jurnal (${journals.size})", fontSize = 12.sp) }
                        )
                        Tab(
                            selected = selectedSectionTab == 1,
                            onClick = { selectedSectionTab = 1 },
                            text = { Text("Kutipan (${quotes.size})", fontSize = 12.sp) }
                        )
                        Tab(
                            selected = selectedSectionTab == 2,
                            onClick = { selectedSectionTab = 2 },
                            text = { Text("Informasi", fontSize = 12.sp) }
                        )
                    }
                }

                // Sub-sections
                when (selectedSectionTab) {
                    0 -> {
                        // Journals for this book
                        item {
                            Button(
                                onClick = { onOpenJournalEditor(null, book.id) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().testTag("add_journal_for_book_button")
                            ) {
                                Icon(Icons.Default.Create, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Tulis Jurnal untuk Buku Ini")
                            }
                        }

                        if (journals.isEmpty()) {
                            item {
                                Text(
                                    text = "Belum ada catatan refleksi untuk buku ini.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 12.dp)
                                )
                            }
                        } else {
                            items(journals, key = { it.id }) { j ->
                                JournalItemCard(
                                    journal = j,
                                    onClick = { onOpenJournalEditor(j.id, book.id) }
                                )
                            }
                        }
                    }
                    1 -> {
                        // Quotes for this book
                        if (quotes.isEmpty()) {
                            item {
                                Text(
                                    text = "Belum ada kutipan yang ditandai dari buku ini.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 12.dp)
                                )
                            }
                        } else {
                            items(quotes, key = { it.id }) { q ->
                                val quoteDisplay = q.quoteText.ifBlank { q.content }
                                val reflectionDisplay = if (q.content.isNotBlank() && q.content.trim() != quoteDisplay.trim()) {
                                    q.content
                                } else {
                                    ""
                                }
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenJournalEditor(q.id, book.id) }
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Text(
                                            text = "\"$quoteDisplay\"",
                                            fontFamily = FontFamily.Serif,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (reflectionDisplay.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = reflectionDisplay,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (q.page.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Text(
                                                text = "Hal. ${q.page}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    2 -> {
                        // Metadata Info
                        item {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    InfoRow("Penerbit", book.publisher.ifBlank { "-" })
                                    InfoRow("Tahun Terbit", book.year.ifBlank { "-" })
                                    InfoRow("ISBN", book.isbn.ifBlank { "-" })
                                    InfoRow("Total Halaman", "${book.totalPages} Halaman")
                                    InfoRow("Kategori", book.category)
                                }
                            }
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(40.dp))
                }
            }
        }
    }

    // Delete Confirmation Dialog
    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = { Text("Hapus dari Koleksi?") },
            text = {
                Text("Buku ini akan dihapus dari daftar koleksi Anda. Seluruh catatan jurnal dan kutipanmu akan tetap tersimpan dengan aman.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.removeBook(bookId)
                        showDeleteConfirmDialog = false
                        onBack()
                    },
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier.testTag("confirm_delete_book_button")
                ) {
                    Text("Hapus Buku")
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

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text = value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}
