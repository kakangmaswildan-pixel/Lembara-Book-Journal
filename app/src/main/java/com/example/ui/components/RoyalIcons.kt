package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R

@Composable
fun RoyalIcon(
    @DrawableRes icon: Int,
    modifier: Modifier = Modifier,
    description: String? = null,
    tint: Color? = null,
    size: Dp = 24.dp
) {
    Image(
        painter = painterResource(id = icon),
        contentDescription = description,
        contentScale = ContentScale.Fit,
        colorFilter = tint?.let { ColorFilter.tint(it) },
        modifier = modifier.size(size)
    )
}

object RoyalAssets {
    val CROWN = R.drawable.ic_royal_crown
    val BOOKMARK = R.drawable.ic_royal_bookmark
    val BOOK_SHIELD = R.drawable.ic_royal_book_shield
    val MEDAL = R.drawable.ic_royal_medal
    val SCROLL = R.drawable.ic_royal_scroll
    val LIBRARY = R.drawable.ic_royal_library
    val LAUREL = R.drawable.ic_royal_laurel
    val LOCKED = R.drawable.ic_royal_locked
}
