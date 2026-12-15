package com.example.presentation.common

import android.os.Bundle
import androidx.annotation.IdRes
import androidx.navigation.NavController

fun NavController.safeNavigate(
    @IdRes destinationId: Int,
    args: Bundle? = null,
    @IdRes expectedCurrentId: Int? = null
) {
    val currentId = currentDestination?.id ?: return
    if (expectedCurrentId != null && currentId != expectedCurrentId) return
    if (currentId == destinationId) return
    try {
        navigate(destinationId, args)
    } catch (_: IllegalArgumentException) {
        // Guard against rapid duplicate taps while transition is already in flight
    }
}
