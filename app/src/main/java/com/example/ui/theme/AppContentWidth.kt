package com.example.ui.theme

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Shared maximum content widths for readable, tablet-friendly layouts.
 *
 * These are maximums, not fixed widths: screens remain fluid on phones and
 * medium windows, while wide tablet layouts avoid stretching text indefinitely.
 */
object AppContentWidth {
    val standard: Dp = 840.dp
    val wide: Dp = 1040.dp
}
