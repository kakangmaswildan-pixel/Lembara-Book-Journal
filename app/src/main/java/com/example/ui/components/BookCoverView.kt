package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CoverAmberAccent
import com.example.ui.theme.CoverAmberBg
import com.example.ui.theme.CoverCharcoalAccent
import com.example.ui.theme.CoverCharcoalBg
import com.example.ui.theme.CoverNavyAccent
import com.example.ui.theme.CoverNavyBg
import com.example.ui.theme.CoverOceanAccent
import com.example.ui.theme.CoverOceanBg
import com.example.ui.theme.CoverSageAccent
import com.example.ui.theme.CoverSageBg
import com.example.ui.theme.CoverTerracottaAccent
import com.example.ui.theme.CoverTerracottaBg

enum class CoverSize {
    SMALL, MEDIUM, GRID, LARGE
}

data class CoverPalette(
    val bg: Color,
    val accent: Color,
    val text: Color = Color.White
)

fun getCoverPalette(theme: String): CoverPalette {
    return when (theme.lowercase()) {
        "navy" -> CoverPalette(CoverNavyBg, CoverNavyAccent)
        "sage" -> CoverPalette(CoverSageBg, CoverSageAccent)
        "ocean" -> CoverPalette(CoverOceanBg, CoverOceanAccent)
        "amber" -> CoverPalette(CoverAmberBg, CoverAmberAccent)
        "charcoal" -> CoverPalette(CoverCharcoalBg, CoverCharcoalAccent)
        else -> CoverPalette(CoverTerracottaBg, CoverTerracottaAccent)
    }
}

@Composable
fun BookCoverView(
    title: String,
    author: String,
    coverTheme: String = "terracotta",
    size: CoverSize = CoverSize.MEDIUM,
    modifier: Modifier = Modifier,
    readStatus: String? = null
) {
    val palette = getCoverPalette(coverTheme)

    val (widthDp, heightDp, cornerRadius, elevationDp) = when (size) {
        CoverSize.SMALL -> Quad(52.dp, 76.dp, 8.dp, 3.dp)
        CoverSize.MEDIUM -> Quad(78.dp, 114.dp, 10.dp, 6.dp)
        CoverSize.GRID -> Quad(0.dp, 0.dp, 12.dp, 6.dp) // fills grid width with 2:3 aspect ratio
        CoverSize.LARGE -> Quad(136.dp, 196.dp, 14.dp, 10.dp)
    }

    val boxModifier = if (size == CoverSize.GRID) {
        modifier
            .fillMaxWidth()
            .aspectRatio(2f / 3f)
            .shadow(elevationDp, RoundedCornerShape(cornerRadius))
            .clip(RoundedCornerShape(cornerRadius))
            .background(palette.bg)
    } else {
        modifier
            .width(widthDp)
            .height(heightDp)
            .shadow(elevationDp, RoundedCornerShape(cornerRadius))
            .clip(RoundedCornerShape(cornerRadius))
            .background(palette.bg)
    }

    Box(modifier = boxModifier) {
        // Decorative background geometric motif
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val accentColor = palette.accent.copy(alpha = 0.22f)

            when (coverTheme.lowercase()) {
                "sage" -> {
                    drawCircle(color = accentColor, radius = w * 0.35f, center = Offset(w * 0.5f, h * 0.5f), style = Stroke(width = 2.dp.toPx()))
                    drawCircle(color = accentColor.copy(alpha = 0.15f), radius = w * 0.18f, center = Offset(w * 0.5f, h * 0.5f))
                }
                "navy", "charcoal" -> {
                    drawLine(color = accentColor, start = Offset(w * 0.15f, h * 0.3f), end = Offset(w * 0.85f, h * 0.3f), strokeWidth = 1.5.dp.toPx())
                    drawLine(color = accentColor, start = Offset(w * 0.15f, h * 0.4f), end = Offset(w * 0.65f, h * 0.4f), strokeWidth = 1.5.dp.toPx())
                    drawRect(color = accentColor, topLeft = Offset(w * 0.15f, h * 0.55f), size = Size(w * 0.7f, h * 0.3f), style = Stroke(width = 1.5.dp.toPx()))
                }
                "amber" -> {
                    drawRect(color = accentColor, topLeft = Offset(w * 0.12f, h * 0.12f), size = Size(w * 0.76f, h * 0.76f), style = Stroke(width = 1.5.dp.toPx()))
                }
                else -> {
                    // Terracotta arch motif
                    drawCircle(color = accentColor, radius = w * 0.28f, center = Offset(w * 0.5f, h * 0.45f), style = Stroke(width = 2.dp.toPx()))
                    drawLine(color = accentColor, start = Offset(w * 0.22f, h * 0.45f), end = Offset(w * 0.22f, h * 0.9f), strokeWidth = 2.dp.toPx())
                    drawLine(color = accentColor, start = Offset(w * 0.78f, h * 0.45f), end = Offset(w * 0.78f, h * 0.9f), strokeWidth = 2.dp.toPx())
                }
            }
        }

        // Spine shading effect along left edge
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(if (size == CoverSize.LARGE) 14.dp else 9.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.20f),
                            Color.Black.copy(alpha = 0.22f),
                            Color.Transparent
                        )
                    )
                )
        )

        if (readStatus.equals("Selesai", ignoreCase = true) && size != CoverSize.SMALL) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
            ) {
                RoyalIcon(
                    icon = RoyalAssets.CROWN,
                    description = "Buku Selesai",
                    size = if (size == CoverSize.LARGE) 18.dp else 13.dp
                )
            }
        }

        // Book Content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = if (size == CoverSize.LARGE) 16.dp else 10.dp,
                    end = if (size == CoverSize.LARGE) 12.dp else 8.dp,
                    top = if (size == CoverSize.LARGE) 14.dp else 8.dp,
                    bottom = if (size == CoverSize.LARGE) 12.dp else 6.dp
                )
        ) {
            if (size != CoverSize.SMALL) {
                Text(
                    text = author.uppercase(),
                    color = palette.accent,
                    fontSize = if (size == CoverSize.LARGE) 9.sp else 7.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.8.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
            }

            Text(
                text = title,
                color = palette.text,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = when (size) {
                    CoverSize.LARGE -> 16.sp
                    CoverSize.GRID -> 13.sp
                    CoverSize.MEDIUM -> 11.sp
                    CoverSize.SMALL -> 8.sp
                },
                lineHeight = when (size) {
                    CoverSize.LARGE -> 20.sp
                    CoverSize.GRID -> 16.sp
                    CoverSize.MEDIUM -> 13.sp
                    CoverSize.SMALL -> 10.sp
                },
                maxLines = if (size == CoverSize.SMALL) 2 else 3,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.weight(1f))

            if (size == CoverSize.LARGE || size == CoverSize.GRID) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Lembara",
                        color = palette.text.copy(alpha = 0.65f),
                        fontFamily = FontFamily.Serif,
                        fontSize = 8.sp,
                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .background(palette.accent, RoundedCornerShape(50))
                    )
                }
            }
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
