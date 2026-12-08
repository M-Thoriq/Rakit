package com.thoriiiq.rakit.ui.util

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.systemBars
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Padding atas/bawah layar. Desain memakai 64dp dari tepi frame 390 x 844; di perangkat dengan
 * status/navigation bar lebih tinggi, jarak dijamin minimal [systemBarExtra] di bawah system bar.
 */
@Composable
fun rememberEdgePadding(
    minimum: Dp = 64.dp,
    systemBarExtra: Dp = 24.dp,
): PaddingValues {
    val bars = WindowInsets.systemBars.asPaddingValues()
    return PaddingValues(
        top = maxOf(minimum, bars.calculateTopPadding() + systemBarExtra),
        bottom = maxOf(minimum, bars.calculateBottomPadding() + systemBarExtra),
    )
}
