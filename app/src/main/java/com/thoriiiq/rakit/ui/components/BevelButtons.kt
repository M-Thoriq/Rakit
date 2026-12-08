package com.thoriiiq.rakit.ui.components

import android.graphics.drawable.Icon
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.thoriiiq.rakit.R
import com.thoriiiq.rakit.ui.theme.RakitColors

/*
 * Tombol "bevel" khas Rakit: ring 1dp di luar (Figma stroke outside), lalu rim krem 3dp,
 * lalu fill. Semua tombol di Home (grid/search, settings, play, plus) memakai bentuk ini.
 */
private val RingWidth = 1.dp
private val RimWidth = 3.dp
private val CornerRadius = 12.dp

/**
 * Tombol ikon bevel.
 *
 * @param size ukuran area fill (di luar ring). Total ukuran = size + 2 * ring (1dp).
 */
@Composable
fun BevelIconButton(
    onClick: () -> Unit,
    icon: Painter,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    iconSize: Dp = 24.dp,
    containerColor: Color = RakitColors.Peach,
    ringColor: Color = RakitColors.Peach,
    rimColor: Color = RakitColors.Cream,
    shadowElevation: Dp = 0.dp,
    enabled: Boolean = true,
) {
    val gradientColorStrokeBrush = remember {
        Brush.verticalGradient(
            listOf(
                rimColor,
                ringColor,
                ringColor,
//                RakitColors.Cream,
            )
        )
    }
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .size(size + RingWidth * 2)
            .semantics { role = Role.Button },
        shape = RoundedCornerShape(CornerRadius + RingWidth),
        color = containerColor,
        border = BorderStroke(RingWidth, ringColor),
        shadowElevation = shadowElevation,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(RingWidth)
                .border(RimWidth, gradientColorStrokeBrush, RoundedCornerShape(CornerRadius)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = icon,
                contentDescription = contentDescription,
                tint = Color.Unspecified,
                modifier = Modifier.size(iconSize),
            )
        }
    }
}

/**
 * Dua tombol ikon dalam satu pill (grid | search di top bar Home), dipisah garis gradient tipis.
 */
@Composable
fun BevelSegmentedIconButton(
    leadingIcon: Painter,
    leadingDescription: String,
    onLeadingClick: () -> Unit,
    trailingIcon: Painter,
    trailingDescription: String,
    onTrailingClick: () -> Unit,
    modifier: Modifier = Modifier,
    segmentSize: Dp = 40.dp,
    iconSize: Dp = 24.dp,
    containerColor: Color = RakitColors.Peach,
    rimColor: Color = RakitColors.Cream,
) {
    val gradientColorStrokeBrush = remember {
        Brush.verticalGradient(
            listOf(
                rimColor,
                containerColor,
                containerColor
            )
        )
    }
    Surface(
        modifier = modifier.size(width = segmentSize * 2 + RingWidth * 2, height = segmentSize + RingWidth * 2),
        shape = RoundedCornerShape(CornerRadius + RingWidth),
        color = containerColor,
        border = BorderStroke(RingWidth, containerColor),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(RingWidth)
                .border(RimWidth, gradientColorStrokeBrush, RoundedCornerShape(CornerRadius)),
        ) {
            Row(Modifier.fillMaxSize()) {
                BevelSegment(leadingIcon, leadingDescription, onLeadingClick, iconSize, Modifier.weight(1f))
                BevelSegment(trailingIcon, trailingDescription, onTrailingClick, iconSize, Modifier.weight(1f))
            }
            // Pemisah: garis 1dp, memudar di kedua ujung (Figma "Line 1").
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .width(1.dp)
                    .fillMaxHeight()
                    .background(
                        Brush.verticalGradient(
                            listOf(rimColor.copy(alpha = 0f), rimColor, rimColor.copy(alpha = 0f)),
                        ),
                    ),
            )
        }
    }
}

@Composable
private fun BevelSegment(
    icon: Painter,
    description: String,
    onClick: () -> Unit,
    iconSize: Dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxHeight()
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = icon,
            contentDescription = description,
            tint = Color.Unspecified,
            modifier = Modifier.size(iconSize),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun BevelButtonPreview() {
    BevelIconButton(
        onClick = {},
        icon = painterResource(R.drawable.ic_plus),
        contentDescription = ""
    )
}