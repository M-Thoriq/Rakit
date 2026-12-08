package com.thoriiiq.rakit.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.vector.toPath
import com.thoriiiq.rakit.ui.theme.RakitColors
import kotlin.math.ceil
import kotlin.math.floor

/**
 * Background Intro: pola puzzle yang di-tile ke seluruh layar.
 *
 * Meniru PATTERN fill Figma: tile 655dp, scale 1, spacing -0.09, alignment CENTER di tengah layar.
 * Digambar langsung dengan [PathParser] sehingga tetap tajam di semua density dan tanpa aset bitmap.
 */
@Composable
fun PuzzleBackground(
    modifier: Modifier = Modifier,
    color: Color = RakitColors.PuzzleTile,
) {
    val pieces = remember {
        listOf(PuzzleTile.PieceA, PuzzleTile.PieceB).map { PathParser().parsePathString(it).toPath() }
    }

    Canvas(modifier = modifier) {
        val dp = density
        val tile = PuzzleTile.SizeDp * dp
        val pitch = tile * (1f + PuzzleTile.Spacing)
        val originX = size.width / 2f - tile / 2f
        val originY = size.height / 2f - tile / 2f

        val firstCol = ceil((-tile - originX) / pitch).toInt()
        val lastCol = floor((size.width - originX) / pitch).toInt()
        val firstRow = ceil((-tile - originY) / pitch).toInt()
        val lastRow = floor((size.height - originY) / pitch).toInt()

        for (row in firstRow..lastRow) {
            for (col in firstCol..lastCol) {
                withTransform({
                    translate(left = originX + col * pitch, top = originY + row * pitch)
                    scale(scaleX = dp, scaleY = dp, pivot = Offset.Zero)
                }) {
                    pieces.forEach { drawPath(it, color) }
                }
            }
        }
    }
}
