package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.model.ReadingStreak
import com.example.ui.theme.RoyalBurgundy
import com.example.ui.theme.RoyalBurgundyDark
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalGoldLight
import com.example.ui.theme.RoyalInk
import com.example.ui.theme.RoyalIvory
import com.example.ui.theme.RoyalLocked
import com.example.ui.theme.RoyalMuted
import com.example.ui.theme.RoyalParchment

@Composable
fun BookmarkStreakBadge(
    streak: ReadingStreak,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "streak_press_scale"
    )

    val targetContainerColor = when {
        streak.readToday && isDarkTheme -> Color(0xFF2D231E)
        streak.readToday -> RoyalIvory
        isDarkTheme -> MaterialTheme.colorScheme.surface
        else -> MaterialTheme.colorScheme.surface
    }
    val containerColor by animateColorAsState(
        targetValue = targetContainerColor,
        animationSpec = tween(durationMillis = 350),
        label = "royal_color_container"
    )

    val targetBorderColor = when {
        streak.readToday -> RoyalGold
        isDarkTheme -> RoyalMuted.copy(alpha = 0.45f)
        else -> RoyalLocked.copy(alpha = 0.65f)
    }
    val borderColor by animateColorAsState(
        targetValue = targetBorderColor,
        animationSpec = tween(durationMillis = 350),
        label = "royal_color_border"
    )

    val targetBadgeAccent = if (streak.readToday) RoyalGold else RoyalMuted
    val badgeAccent by animateColorAsState(
        targetValue = targetBadgeAccent,
        animationSpec = tween(durationMillis = 350),
        label = "royal_color_accent"
    )

    val primaryTextColor = if (streak.readToday && !isDarkTheme) {
        RoyalInk
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val secondaryTextColor = if (streak.readToday && !isDarkTheme) {
        RoyalBurgundy
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    val statusText = if (streak.readToday) {
        "Tercatat hari ini"
    } else if (streak.currentStreak > 0) {
        "Belum membaca hari ini"
    } else {
        "Mulai sesi baca hari ini"
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        border = BorderStroke(1.2.dp, borderColor),
        shadowElevation = if (streak.readToday) 3.dp else 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 64.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(RoundedCornerShape(20.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple()
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .semantics(mergeDescendants = true) {}
            .testTag("bookmark_streak_badge")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    if (streak.readToday) {
                        Brush.horizontalGradient(
                            colors = if (isDarkTheme) {
                                listOf(
                                    RoyalBurgundyDark.copy(alpha = 0.42f),
                                    RoyalGold.copy(alpha = 0.12f)
                                )
                            } else {
                                listOf(
                                    RoyalParchment.copy(alpha = 0.55f),
                                    RoyalGoldLight.copy(alpha = 0.25f)
                                )
                            }
                        )
                    } else {
                        Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, Color.Transparent)
                        )
                    }
                )
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Royal Bookmark Emblem
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (streak.readToday) {
                            if (isDarkTheme) RoyalBurgundyDark else RoyalBurgundy.copy(alpha = 0.10f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                RoyalIcon(
                    icon = RoyalAssets.BOOKMARK,
                    description = "Ikon Pita Pembatas Kerajaan",
                    tint = if (streak.readToday) null else RoyalLocked,
                    size = 30.dp
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${streak.currentStreak}",
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        color = if (streak.readToday) RoyalGold else primaryTextColor,
                        modifier = Modifier.testTag("streak_days_count")
                    )
                    Text(
                        text = "Hari Berturut-turut",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = primaryTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = if (streak.readToday) Icons.Default.CheckCircle else Icons.Default.Schedule,
                        contentDescription = null,
                        tint = badgeAccent,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodySmall,
                        color = secondaryTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("streak_today_status")
                    )
                }
            }

            // Status Pill (Accessible beyond color via label)
            Surface(
                shape = RoundedCornerShape(50),
                color = if (streak.readToday) {
                    RoyalGold.copy(alpha = if (isDarkTheme) 0.24f else 0.20f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
                border = BorderStroke(
                    width = 1.dp,
                    color = if (streak.readToday) RoyalGold else borderColor
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(badgeAccent)
                    )
                    Text(
                        text = if (streak.readToday) "Aktif" else "Siaga",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (streak.readToday) {
                            if (isDarkTheme) RoyalGoldLight else RoyalBurgundy
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        }
    }
}
