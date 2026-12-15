package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.model.LiteracyBadge
import com.example.ui.theme.RoyalBurgundy
import com.example.ui.theme.RoyalBurgundyDark
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalGoldLight
import com.example.ui.theme.RoyalInk
import com.example.ui.theme.RoyalIvory
import com.example.ui.theme.RoyalLocked
import com.example.ui.theme.RoyalMuted
import com.example.ui.theme.RoyalParchment

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AchievementShelf(
    badges: List<LiteracyBadge>,
    modifier: Modifier = Modifier
) {
    var selectedBadge by remember { mutableStateOf<LiteracyBadge?>(null) }
    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val shelfSurface = if (isDarkTheme) Color(0xFF24201C) else RoyalIvory
    val shelfBorder = if (isDarkTheme) RoyalGold.copy(alpha = 0.42f) else RoyalGold.copy(alpha = 0.72f)
    val unlockedCount = badges.count { it.isUnlocked }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = shelfSurface),
        border = BorderStroke(1.2.dp, shelfBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("achievement_shelf_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header with Royal Laurel Ornament
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Jejak Literasi",
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        color = if (isDarkTheme) RoyalGoldLight else RoyalInk
                    )
                    Text(
                        text = "Perjalananmu di Perpustakaan Kerajaan",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isDarkTheme) MaterialTheme.colorScheme.onSurfaceVariant else RoyalMuted
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RoyalIcon(
                        icon = RoyalAssets.LAUREL,
                        description = "Ornamen Laurel Kerajaan",
                        size = 24.dp
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isDarkTheme) RoyalBurgundyDark else RoyalParchment
                    ) {
                        Text(
                            text = "$unlockedCount/${badges.size}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDarkTheme) RoyalGoldLight else RoyalBurgundy,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // Horizontal Row of 4 Royal Badges
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                badges.forEach { badge ->
                    RoyalBadgeItem(
                        badge = badge,
                        isDarkTheme = isDarkTheme,
                        onClick = { selectedBadge = badge },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    val activeBadge = selectedBadge
    if (activeBadge != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { selectedBadge = null },
            sheetState = sheetState,
            containerColor = if (isDarkTheme) Color(0xFF28231E) else RoyalIvory,
            contentColor = if (isDarkTheme) RoyalIvory else RoyalInk,
            modifier = Modifier.testTag("achievement_bottom_sheet")
        ) {
            AchievementDetailSheetContent(
                badge = activeBadge,
                isDarkTheme = isDarkTheme,
                onDismiss = { selectedBadge = null }
            )
        }
    }
}

@Composable
private fun RoyalBadgeItem(
    badge: LiteracyBadge,
    isDarkTheme: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "badge_press_scale"
    )

    val tileBorder by animateColorAsState(
        targetValue = if (badge.isUnlocked) {
            RoyalGold
        } else {
            RoyalLocked.copy(alpha = if (isDarkTheme) 0.4f else 0.7f)
        },
        animationSpec = tween(350),
        label = "badge_tile_border"
    )

    val tileBg by animateColorAsState(
        targetValue = if (badge.isUnlocked) {
            if (isDarkTheme) RoyalBurgundyDark.copy(alpha = 0.55f) else RoyalParchment.copy(alpha = 0.65f)
        } else {
            if (isDarkTheme) Color(0xFF1E1B18) else MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
        },
        animationSpec = tween(350),
        label = "badge_tile_bg"
    )

    Column(
        modifier = modifier
            .defaultMinSize(minHeight = 96.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(16.dp))
            .background(tileBg)
            .border(1.dp, tileBorder, RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple()
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = 6.dp, vertical = 10.dp)
            .semantics(mergeDescendants = true) {}
            .testTag("achievement_badge_${badge.id}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier.size(46.dp),
            contentAlignment = Alignment.Center
        ) {
            // Circular Medal Frame
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(
                        if (badge.isUnlocked) {
                            Brush.radialGradient(
                                colors = listOf(RoyalGoldLight, RoyalGold)
                            )
                        } else {
                            Brush.radialGradient(
                                colors = listOf(
                                    RoyalLocked.copy(alpha = 0.2f),
                                    RoyalLocked.copy(alpha = 0.1f)
                                )
                            )
                        }
                    )
                    .border(
                        width = 1.5.dp,
                        color = if (badge.isUnlocked) RoyalBurgundy else RoyalLocked,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (badge.isUnlocked) {
                    RoyalIcon(
                        icon = badge.iconResource,
                        description = "${badge.title} Terbuka",
                        size = 26.dp
                    )
                } else {
                    RoyalIcon(
                        icon = RoyalAssets.LOCKED,
                        description = "${badge.title} Terkunci",
                        tint = RoyalLocked,
                        size = 24.dp
                    )
                }
            }
        }

        Text(
            text = badge.title,
            fontSize = 10.sp,
            fontWeight = if (badge.isUnlocked) FontWeight.Bold else FontWeight.Medium,
            color = if (badge.isUnlocked) {
                if (isDarkTheme) RoyalGoldLight else RoyalInk
            } else {
                if (isDarkTheme) RoyalLocked else RoyalMuted
            },
            textAlign = TextAlign.Center,
            maxLines = 2,
            lineHeight = 13.sp,
            overflow = TextOverflow.Ellipsis
        )

        Text(
            text = if (badge.isUnlocked) "Terbuka" else badge.progressLabel,
            fontSize = 9.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (badge.isUnlocked) {
                if (isDarkTheme) RoyalGold else RoyalBurgundy
            } else {
                RoyalMuted
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AchievementDetailSheetContent(
    badge: LiteracyBadge,
    isDarkTheme: Boolean,
    onDismiss: () -> Unit
) {
    val animatedProgress by animateFloatAsState(
        targetValue = badge.progressFraction.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 450),
        label = "royal_badge_progress"
    )
    val percent = (badge.progressFraction * 100f).toInt().coerceIn(0, 100)

    val parchmentBoxColor = if (isDarkTheme) {
        Color(0xFF332C25)
    } else {
        RoyalParchment.copy(alpha = 0.65f)
    }
    val headingColor = if (isDarkTheme) RoyalGoldLight else RoyalInk
    val subTextColor = if (isDarkTheme) RoyalIvory.copy(alpha = 0.8f) else RoyalInk.copy(alpha = 0.8f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp)
            .padding(bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Royal Medal + Optional Secondary Ornament
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(
                    if (badge.isUnlocked) {
                        Brush.radialGradient(listOf(RoyalGoldLight, RoyalGold))
                    } else {
                        Brush.radialGradient(
                            listOf(RoyalLocked.copy(alpha = 0.28f), RoyalLocked.copy(alpha = 0.14f))
                        )
                    }
                )
                .border(
                    width = 2.dp,
                    color = if (badge.isUnlocked) RoyalBurgundy else RoyalLocked,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (badge.isUnlocked) {
                RoyalIcon(
                    icon = badge.iconResource,
                    description = badge.title,
                    size = 42.dp
                )
            } else {
                RoyalIcon(
                    icon = RoyalAssets.LOCKED,
                    description = "Lencana Terkunci",
                    tint = RoyalMuted,
                    size = 36.dp
                )
            }
        }

        // Status Pill
        Surface(
            shape = RoundedCornerShape(50),
            color = if (badge.isUnlocked) {
                if (isDarkTheme) RoyalBurgundyDark else RoyalBurgundy
            } else {
                RoyalLocked.copy(alpha = 0.25f)
            },
            border = BorderStroke(
                width = 1.dp,
                color = if (badge.isUnlocked) RoyalGold else RoyalLocked
            )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = if (badge.isUnlocked) Icons.Default.CheckCircle else Icons.Default.Lock,
                    contentDescription = null,
                    tint = if (badge.isUnlocked) RoyalGoldLight else RoyalMuted,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = if (badge.isUnlocked) "Terbuka • ${badge.royalTitle}" else "Terkunci • ${badge.royalTitle}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (badge.isUnlocked) RoyalIvory else RoyalMuted
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = badge.title,
                style = MaterialTheme.typography.headlineSmall,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                color = headingColor,
                textAlign = TextAlign.Center
            )
            Text(
                text = badge.description,
                style = MaterialTheme.typography.bodyMedium,
                color = subTextColor,
                textAlign = TextAlign.Center
            )
        }

        // Parchment Requirement & Progress Card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = parchmentBoxColor,
            border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Persyaratan",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isDarkTheme) RoyalGoldLight else RoyalBurgundy
                    )
                    if (badge.secondaryIconResource != null) {
                        RoyalIcon(
                            icon = badge.secondaryIconResource,
                            description = null,
                            tint = if (badge.isUnlocked) null else RoyalMuted,
                            size = 20.dp
                        )
                    }
                }

                Text(
                    text = badge.requirementText,
                    style = MaterialTheme.typography.bodySmall,
                    fontStyle = FontStyle.Italic,
                    color = subTextColor
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Progres: ${badge.progressLabel}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = headingColor
                    )
                    Text(
                        text = "$percent%",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (badge.isUnlocked) RoyalGold else RoyalMuted
                    )
                }

                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(50)),
                    color = if (badge.isUnlocked) RoyalGold else RoyalBurgundy,
                    trackColor = RoyalLocked.copy(alpha = 0.35f),
                    strokeCap = StrokeCap.Round
                )
            }
        }

        Spacer(modifier = Modifier.height(2.dp))

        Button(
            onClick = onDismiss,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isDarkTheme) RoyalGold else RoyalBurgundy,
                contentColor = if (isDarkTheme) RoyalInk else RoyalIvory
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("close_achievement_sheet_button")
        ) {
            Text(
                text = "Tutup",
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
