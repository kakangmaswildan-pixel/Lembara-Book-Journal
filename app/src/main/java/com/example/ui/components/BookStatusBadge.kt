package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PauseCircleOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.model.BookReadStatus
import com.example.ui.theme.LembaraSuccessDark
import com.example.ui.theme.LembaraSuccessLight
import com.example.ui.theme.RoyalBurgundy
import com.example.ui.theme.RoyalBurgundyDark
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalGoldLight
import com.example.ui.theme.RoyalIvory
import com.example.ui.theme.RoyalMuted
import com.example.ui.theme.RoyalParchment

@Composable
fun RoyalStatusChip(
    status: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val parsedStatus = BookReadStatus.fromDbValue(status)
    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val targetContainer = when (parsedStatus) {
        BookReadStatus.SEDANG_DIBACA -> if (isDarkTheme) RoyalBurgundyDark.copy(alpha = 0.7f) else RoyalIvory
        BookReadStatus.SELESAI -> if (isDarkTheme) LembaraSuccessDark.copy(alpha = 0.22f) else RoyalGoldLight.copy(alpha = 0.45f)
        BookReadStatus.INGIN_DIBACA -> MaterialTheme.colorScheme.surfaceVariant
        BookReadStatus.DITUNDA -> RoyalMuted.copy(alpha = if (isDarkTheme) 0.24f else 0.16f)
    }

    val targetBorder = when (parsedStatus) {
        BookReadStatus.SEDANG_DIBACA -> RoyalBurgundy.copy(alpha = 0.5f)
        BookReadStatus.SELESAI -> RoyalGold
        BookReadStatus.INGIN_DIBACA -> MaterialTheme.colorScheme.outline
        BookReadStatus.DITUNDA -> RoyalMuted.copy(alpha = 0.5f)
    }

    val targetTextColor = when (parsedStatus) {
        BookReadStatus.SEDANG_DIBACA -> if (isDarkTheme) RoyalGoldLight else RoyalBurgundy
        BookReadStatus.SELESAI -> if (isDarkTheme) RoyalGoldLight else LembaraSuccessLight
        BookReadStatus.INGIN_DIBACA -> MaterialTheme.colorScheme.onSurfaceVariant
        BookReadStatus.DITUNDA -> if (isDarkTheme) RoyalGoldLight.copy(alpha = 0.85f) else RoyalMuted
    }

    val containerColor by animateColorAsState(targetContainer, tween(350), label = "royal_status_bg")
    val borderColor by animateColorAsState(targetBorder, tween(350), label = "royal_status_border")
    val textColor by animateColorAsState(targetTextColor, tween(350), label = "royal_status_text")

    val iconVector = when (parsedStatus) {
        BookReadStatus.SEDANG_DIBACA -> Icons.AutoMirrored.Filled.MenuBook
        BookReadStatus.SELESAI -> Icons.Default.CheckCircle
        BookReadStatus.INGIN_DIBACA -> Icons.Default.BookmarkBorder
        BookReadStatus.DITUNDA -> Icons.Default.PauseCircleOutline
    }

    Surface(
        shape = RoundedCornerShape(50),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier.testTag("royal_status_chip")
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 7.dp else 10.dp,
                vertical = if (compact) 3.dp else 4.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = iconVector,
                contentDescription = "Status ${parsedStatus.label}",
                tint = textColor,
                modifier = Modifier.size(if (compact) 11.dp else 13.dp)
            )
            Text(
                text = parsedStatus.label,
                fontSize = if (compact) 9.sp else 11.sp,
                fontWeight = FontWeight.Bold,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun BookStatusBadge(
    status: String,
    currentPage: Int,
    totalPages: Int,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    showStatusChip: Boolean = true
) {
    val parsedStatus = BookReadStatus.fromDbValue(status)
    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val safeTotal = totalPages.coerceAtLeast(1)
    val safeCurrent = currentPage.coerceIn(0, safeTotal)
    val targetFraction = (safeCurrent.toFloat() / safeTotal.toFloat()).coerceIn(0f, 1f)
    val percent = (targetFraction * 100f).toInt().coerceIn(0, 100)

    val animatedProgress by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(durationMillis = 450),
        label = "royal_progress"
    )

    val targetRibbonStart = when (parsedStatus) {
        BookReadStatus.SELESAI -> RoyalGold
        BookReadStatus.SEDANG_DIBACA -> RoyalBurgundy
        BookReadStatus.DITUNDA -> RoyalMuted
        BookReadStatus.INGIN_DIBACA -> RoyalMuted.copy(alpha = 0.7f)
    }
    val targetRibbonEnd = when (parsedStatus) {
        BookReadStatus.SELESAI -> RoyalGoldLight
        BookReadStatus.SEDANG_DIBACA -> RoyalGold
        BookReadStatus.DITUNDA -> RoyalGoldLight.copy(alpha = 0.7f)
        BookReadStatus.INGIN_DIBACA -> RoyalGoldLight.copy(alpha = 0.55f)
    }

    val ribbonStart by animateColorAsState(targetRibbonStart, tween(350), label = "royal_color_start")
    val ribbonEnd by animateColorAsState(targetRibbonEnd, tween(350), label = "royal_color_end")

    val trackColor = if (isDarkTheme) {
        MaterialTheme.colorScheme.surfaceVariant
    } else {
        RoyalParchment.copy(alpha = 0.65f)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)
    ) {
        if (showStatusChip) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                RoyalStatusChip(status = status, compact = compact)
                Text(
                    text = "$percent%",
                    fontSize = if (compact) 10.sp else 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (parsedStatus == BookReadStatus.SELESAI) RoyalGold else MaterialTheme.colorScheme.primary
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (compact) "Hal. $safeCurrent/$safeTotal" else "Hal. $safeCurrent dari $safeTotal",
                fontSize = if (compact) 10.sp else 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!showStatusChip) {
                Text(
                    text = "$percent%",
                    fontSize = if (compact) 10.sp else 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (parsedStatus == BookReadStatus.SELESAI) RoyalGold else MaterialTheme.colorScheme.primary
                )
            } else if (!compact) {
                Text(
                    text = parsedStatus.royalSubtitle,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = RoyalMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Royal Ribbon Progress Track
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (compact) 5.dp else 7.dp)
                .clip(RoundedCornerShape(50))
                .background(trackColor)
                .testTag("royal_progress_ribbon")
        ) {
            if (animatedProgress > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedProgress.coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(ribbonStart, ribbonEnd)
                            )
                        )
                )
            }
        }
    }
}
