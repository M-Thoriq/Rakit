package com.thoriiiq.rakit.ui.intro

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.thoriiiq.rakit.R
import com.thoriiiq.rakit.ui.components.PuzzleBackground
import com.thoriiiq.rakit.ui.components.RakitLogo
import com.thoriiiq.rakit.ui.components.RakitLogoSize
import com.thoriiiq.rakit.ui.theme.RakitColors
import com.thoriiiq.rakit.ui.theme.RakitTheme
import com.thoriiiq.rakit.ui.util.rememberEdgePadding

@Composable
fun IntroScreen(
    onGetStarted: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val edge = rememberEdgePadding()

    Box(modifier.fillMaxSize().background(RakitColors.Cream)) {
        PuzzleBackground(Modifier.fillMaxSize())

        RakitLogo(
            size = RakitLogoSize.Large,
            modifier = Modifier.align(Alignment.Center),
        )

        GetStartedButton(
            onClick = onGetStarted,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 32.dp)
                .padding(bottom = edge.calculateBottomPadding()),
        )
    }
}

/** Pill "Get Started": ring peach 2dp → rim krem 2dp → fill peach (Figma "Button Wrapper"). */
@Composable
private fun GetStartedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val gradientColorStrokeBrush = remember {
        Brush.verticalGradient(
            listOf(
                RakitColors.Cream,
                RakitColors.Peach,
            )
        )
    }
    Surface(
        onClick = onClick,
        modifier = modifier.height(44.dp),
        shape = CircleShape,
        color = RakitColors.Peach,
        border = BorderStroke(2.dp, RakitColors.Peach),
        shadowElevation = 1.dp,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(2.dp)
                .border(2.dp, gradientColorStrokeBrush, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.get_started),
                    style = MaterialTheme.typography.labelLarge,
                    color = RakitColors.Brown,
                )
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_up_right),
                    contentDescription = null,
                    tint = Color.Unspecified,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun IntroScreenPreview() {
    RakitTheme { IntroScreen(onGetStarted = {}) }
}
