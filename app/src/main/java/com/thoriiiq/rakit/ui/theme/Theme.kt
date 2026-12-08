package com.thoriiiq.rakit.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

/**
 * Figma baru memuat satu mode (light), jadi tema ini sengaja light-only.
 * Tambahkan darkColorScheme + dynamic color setelah desain dark tersedia.
 */
private val RakitColorScheme = lightColorScheme(
    primary = RakitColors.Brown,
    onPrimary = RakitColors.Cream,
    primaryContainer = RakitColors.Peach,
    onPrimaryContainer = RakitColors.Brown,
    background = RakitColors.Cream,
    onBackground = RakitColors.Brown,
    surface = RakitColors.Cream,
    onSurface = RakitColors.Brown,
)

@Composable
fun RakitTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = RakitColorScheme,
        typography = RakitTypography,
        content = content,
    )
}
