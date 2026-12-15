package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.BookCoverView
import com.example.ui.components.CoverSize
import com.example.ui.theme.CoverAmberAccent
import com.example.ui.theme.CoverSageBg
import com.example.ui.theme.CoverTerracottaBg
import com.example.ui.theme.LembaraSuccessLight
import kotlinx.coroutines.launch

private data class WelcomeSlideData(
    val title: String,
    val subtitle: String,
    val auraColorPrimary: Color,
    val auraColorSecondary: Color
)

@Composable
fun WelcomeScreen(
    onGetStarted: () -> Unit,
    onLogin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val primaryContainerColor = MaterialTheme.colorScheme.primaryContainer
    val backgroundColor = MaterialTheme.colorScheme.background

    val slides = listOf(
        WelcomeSlideData(
            title = stringResource(R.string.welcome_title),
            subtitle = stringResource(R.string.welcome_subtitle),
            auraColorPrimary = primaryContainerColor,
            auraColorSecondary = CoverSageBg.copy(alpha = 0.22f)
        ),
        WelcomeSlideData(
            title = "Jurnal & Kutipan",
            subtitle = "Tuangkan refleksi tiap bab dan simpan kalimat paling berkesan dari buku favoritmu.",
            auraColorPrimary = CoverTerracottaBg.copy(alpha = 0.20f),
            auraColorSecondary = primaryContainerColor
        ),
        WelcomeSlideData(
            title = "Jejak Literasi Pribadi",
            subtitle = "Bangun kebiasaan membaca harian, kumpulkan lencana, dan rawat arsip bacamu.",
            auraColorPrimary = CoverAmberAccent.copy(alpha = 0.22f),
            auraColorSecondary = CoverSageBg.copy(alpha = 0.20f)
        )
    )

    val pagerState = rememberPagerState(pageCount = { slides.size })
    val coroutineScope = rememberCoroutineScope()
    val isLastPage = pagerState.currentPage == slides.lastIndex

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundColor)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        val collageHeight = (maxHeight * 0.54f).coerceIn(280.dp, 430.dp)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.Center)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Subtle Brand Lockup at Top
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(primaryColor),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "L",
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
                Text(
                    text = "LEMBARA",
                    style = MaterialTheme.typography.labelMedium,
                    letterSpacing = 1.8.sp,
                    fontWeight = FontWeight.Bold,
                    color = primaryColor
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Multi-slide Visual Collage + Headline/Subtitle Pager
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { page ->
                val slide = slides[page]
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Upper Visual Collage (~54% of screen)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(collageHeight),
                        contentAlignment = Alignment.Center
                    ) {
                        WelcomeSlideCollage(
                            page = page,
                            auraPrimary = slide.auraColorPrimary,
                            auraSecondary = slide.auraColorSecondary
                        )
                    }

                    // Title & 2-Line Reader-Friendly Subtitle
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = slide.title,
                            style = MaterialTheme.typography.headlineMedium,
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag(if (page == pagerState.currentPage) "welcome_title" else "welcome_title_$page")
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = slide.subtitle,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            lineHeight = 23.sp,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Horizontal Dot Pager Indicator
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.testTag("welcome_pager_dots")
            ) {
                repeat(slides.size) { index ->
                    val selected = pagerState.currentPage == index
                    val dotWidth by animateDpAsState(
                        targetValue = if (selected) 22.dp else 8.dp,
                        label = "dot_width_$index"
                    )
                    val dotColor by animateColorAsState(
                        targetValue = if (selected) primaryColor else MaterialTheme.colorScheme.outlineVariant,
                        label = "dot_color_$index"
                    )
                    Box(
                        modifier = Modifier
                            .height(8.dp)
                            .width(dotWidth)
                            .clip(CircleShape)
                            .background(dotColor)
                            .clickable {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(index)
                                }
                            }
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Bottom Dual Pill Action Row: [Lewati] [Lanjut / Mulai]
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onLogin,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("welcome_login_button")
                ) {
                    Text(
                        text = stringResource(R.string.welcome_cta_skip),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Button(
                    onClick = {
                        if (!isLastPage) {
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(pagerState.currentPage + 1)
                            }
                        } else {
                            onGetStarted()
                        }
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = primaryColor,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("welcome_get_started_button")
                ) {
                    Text(
                        text = if (isLastPage) {
                            stringResource(R.string.welcome_cta_start)
                        } else {
                            stringResource(R.string.welcome_cta_next)
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun WelcomeSlideCollage(
    page: Int,
    auraPrimary: Color,
    auraSecondary: Color
) {
    val surfaceColor = MaterialTheme.colorScheme.surface
    val surfaceVariantColor = MaterialTheme.colorScheme.surfaceVariant
    val outlineColor = MaterialTheme.colorScheme.outlineVariant
    val primaryColor = MaterialTheme.colorScheme.primary
    val primaryContainerColor = MaterialTheme.colorScheme.primaryContainer

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        // Organic Pastel Aura Shapes Behind Collage (matching screenshot aesthetic)
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            drawCircle(
                color = auraPrimary,
                radius = w * 0.34f,
                center = Offset(w * 0.38f, h * 0.44f)
            )
            drawCircle(
                color = auraSecondary,
                radius = w * 0.29f,
                center = Offset(w * 0.66f, h * 0.58f)
            )
            drawCircle(
                color = primaryColor.copy(alpha = 0.06f),
                radius = w * 0.14f,
                center = Offset(w * 0.24f, h * 0.72f)
            )
        }

        when (page) {
            0 -> {
                // Slide 1: Overlapping Reading Tracker + Shelf Collage
                // Back Left Tilted Sheet: Book Shelf Preview
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = surfaceColor,
                    border = BorderStroke(1.dp, outlineColor.copy(alpha = 0.75f)),
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .offset(x = 12.dp, y = (-12).dp)
                        .rotate(-3f)
                        .size(width = 166.dp, height = 212.dp)
                        .shadow(10.dp, RoundedCornerShape(20.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Rak Bacaanku",
                            style = MaterialTheme.typography.labelLarge,
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BookCoverView(
                                title = "Filosofi Teras",
                                author = "Henry M.",
                                coverTheme = "terracotta",
                                size = CoverSize.SMALL
                            )
                            BookCoverView(
                                title = "Laut Bercerita",
                                author = "Leila S.",
                                coverTheme = "ocean",
                                size = CoverSize.SMALL
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50))
                                .background(surfaceVariantColor)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.72f)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(LembaraSuccessLight)
                            )
                        }
                    }
                }

                // Front Right Sheet: Active Progress Tablet Card
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = surfaceColor,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.onBackground.copy(alpha = 0.14f)),
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .offset(x = (-10).dp, y = 14.dp)
                        .size(width = 192.dp, height = 228.dp)
                        .shadow(14.dp, RoundedCornerShape(22.dp))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            BookCoverView(
                                title = "Bumi Manusia",
                                author = "Pramoedya",
                                coverTheme = "amber",
                                size = CoverSize.SMALL
                            )
                            Column {
                                Text(
                                    text = "Bumi Manusia",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontFamily = FontFamily.Serif,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2
                                )
                                Text(
                                    text = "Sedang Dibaca",
                                    fontSize = 10.sp,
                                    color = primaryColor,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        LinearProgressIndicator(
                            progress = { 0.64f },
                            color = primaryColor,
                            trackColor = surfaceVariantColor,
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier.fillMaxWidth().height(7.dp)
                        )

                        Text(
                            text = "Hal. 342 dari 535",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.weight(1f))

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = primaryContainerColor.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "+15 Halaman hari ini",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = primaryColor,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 6.dp)
                            )
                        }
                    }
                }

                // 3 Floating Feature Pill Tags
                WelcomeFloatingTag(
                    icon = Icons.AutoMirrored.Filled.MenuBook,
                    label = "Rak Buku",
                    pillColor = Color(0xFFF6E7DF),
                    iconTint = CoverTerracottaBg,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(x = 8.dp, y = 16.dp)
                )
                WelcomeFloatingTag(
                    icon = Icons.AutoMirrored.Filled.TrendingUp,
                    label = "Progres",
                    pillColor = Color(0xFFE7EFE8),
                    iconTint = Color(0xFF476B50),
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .offset(x = (-2).dp, y = (-42).dp)
                )
                WelcomeFloatingTag(
                    icon = Icons.Default.BookmarkAdded,
                    label = "Target Baca",
                    pillColor = Color(0xFFF4ECDA),
                    iconTint = Color(0xFF8B6318),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .offset(x = (-10).dp, y = (-4).dp)
                )
            }

            1 -> {
                // Slide 2: Overlapping Journal Stationery & Quote Card Collage
                // Back Card: Quote Snippet
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = surfaceColor,
                    border = BorderStroke(1.dp, outlineColor.copy(alpha = 0.75f)),
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .offset(x = 12.dp, y = (-14).dp)
                        .rotate(-3f)
                        .size(width = 172.dp, height = 204.dp)
                        .shadow(10.dp, RoundedCornerShape(20.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.FormatQuote,
                            contentDescription = null,
                            tint = primaryColor,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "\"Yang paling penting bukan seberapa cepat kita menamatkan halaman, melainkan maknanya.\"",
                            fontFamily = FontFamily.Serif,
                            fontStyle = FontStyle.Italic,
                            fontSize = 11.sp,
                            lineHeight = 16.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Hal. 74",
                            fontSize = 10.sp,
                            color = primaryColor,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Front Card: Clean Ruled Typing Paper
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = surfaceColor,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.onBackground.copy(alpha = 0.14f)),
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .offset(x = (-8).dp, y = 14.dp)
                        .size(width = 196.dp, height = 228.dp)
                        .shadow(14.dp, RoundedCornerShape(22.dp))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Bab 4 · Dikotomi Kendali",
                            fontSize = 10.sp,
                            color = primaryColor,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Belajar Memilah Fokus",
                            style = MaterialTheme.typography.titleSmall,
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(outlineColor.copy(alpha = 0.5f))
                        )
                        Text(
                            text = "Hari ini terasa begitu menenangkan saat menyadari hal-hal yang ada di dalam kendali kita sendiri...",
                            fontSize = 11.sp,
                            lineHeight = 16.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        Text(
                            text = "24 kata · Tersimpan",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }

                WelcomeFloatingTag(
                    icon = Icons.Default.EditNote,
                    label = "Catatan Bab",
                    pillColor = Color(0xFFF6E7DF),
                    iconTint = CoverTerracottaBg,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(x = 8.dp, y = 14.dp)
                )
                WelcomeFloatingTag(
                    icon = Icons.Default.FormatQuote,
                    label = "Kutipan",
                    pillColor = Color(0xFFF4ECDA),
                    iconTint = Color(0xFF8B6318),
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .offset(x = (-2).dp, y = (-40).dp)
                )
                WelcomeFloatingTag(
                    icon = Icons.Default.Create,
                    label = "Menulis Bebas",
                    pillColor = Color(0xFFE7EFE8),
                    iconTint = Color(0xFF476B50),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .offset(x = 18.dp, y = (-8).dp)
                )
            }

            else -> {
                // Slide 3: Royal Library Literacy Trail & Privacy Collage
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = surfaceColor,
                    border = BorderStroke(1.dp, outlineColor.copy(alpha = 0.75f)),
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .offset(x = 14.dp, y = (-12).dp)
                        .rotate(-2.5f)
                        .size(width = 172.dp, height = 200.dp)
                        .shadow(10.dp, RoundedCornerShape(20.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Jejak Literasi",
                            style = MaterialTheme.typography.titleSmall,
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFF6EFE2),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "Lembar Pertama",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF6A4816)
                                )
                                Text(
                                    text = "Sesi membaca perdana tercatat",
                                    fontSize = 10.sp,
                                    color = Color(0xFF836841)
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = surfaceVariantColor.copy(alpha = 0.6f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "Penjaga Ritme",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "7 hari berturut-turut",
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = surfaceColor,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.onBackground.copy(alpha = 0.14f)),
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .offset(x = (-10).dp, y = 14.dp)
                        .size(width = 188.dp, height = 216.dp)
                        .shadow(14.dp, RoundedCornerShape(22.dp))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = primaryContainerColor,
                            modifier = Modifier.size(54.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.WorkspacePremium,
                                    contentDescription = null,
                                    tint = primaryColor,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                        Text(
                            text = "7 Hari Beruntun",
                            style = MaterialTheme.typography.titleSmall,
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Ritme membaca konsisten menjaga nyala inspirasimu tetap hidup.",
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                WelcomeFloatingTag(
                    icon = Icons.Default.AutoStories,
                    label = "Ritme Baca",
                    pillColor = Color(0xFFF4ECDA),
                    iconTint = Color(0xFF8B6318),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(x = 12.dp, y = 16.dp)
                )
                WelcomeFloatingTag(
                    icon = Icons.Default.WorkspacePremium,
                    label = "Lencana",
                    pillColor = Color(0xFFF6E7DF),
                    iconTint = CoverTerracottaBg,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .offset(x = (-4).dp, y = (-38).dp)
                )
                WelcomeFloatingTag(
                    icon = Icons.Default.Shield,
                    label = "Arsip Pribadi",
                    pillColor = Color(0xFFE7EFE8),
                    iconTint = Color(0xFF476B50),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .offset(x = (-8).dp, y = (-4).dp)
                )
            }
        }
    }
}

@Composable
private fun WelcomeFloatingTag(
    icon: ImageVector,
    label: String,
    pillColor: Color,
    iconTint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = pillColor,
        shadowElevation = 6.dp,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(9.dp),
                color = Color.White.copy(alpha = 0.92f),
                modifier = Modifier.size(26.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF2B2118)
            )
        }
    }
}
