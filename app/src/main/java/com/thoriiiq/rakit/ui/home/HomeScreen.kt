package com.thoriiiq.rakit.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.thoriiiq.rakit.ui.home.SampleMiniApps
import com.thoriiiq.rakit.R
import com.thoriiiq.rakit.ui.components.BevelIconButton
import com.thoriiiq.rakit.ui.components.BevelSegmentedIconButton
import com.thoriiiq.rakit.ui.components.CyclingCardStack
import com.thoriiiq.rakit.ui.components.RakitLogo
import com.thoriiiq.rakit.ui.components.RakitLogoSize
import com.thoriiiq.rakit.ui.components.rememberCyclingCardStackState
import com.thoriiiq.rakit.ui.theme.RakitColors
import com.thoriiiq.rakit.ui.theme.RakitTheme
import com.thoriiiq.rakit.ui.util.rememberEdgePadding

/**
 * Layar Home. Semua aksi di-hoist sebagai callback; untuk sekarang default-nya no-op (UI saja).
 */
@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    apps: List<MiniApp> = SampleMiniApps,
    onOpenLibrary: () -> Unit = {},
    onSearch: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onRunApp: (MiniApp) -> Unit = {},
    onCreateApp: () -> Unit = {},
) {
    val edge = rememberEdgePadding()
    val stackState = rememberCyclingCardStackState()

    Box(modifier.fillMaxSize().background(RakitColors.Cream)) {
//        BottomGlow(Modifier.align(Alignment.BottomCenter))
        BottomGlow(Modifier.align(Alignment.TopCenter))

        Column(
            modifier = Modifier.fillMaxSize().padding(edge),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            HomeTopBar(onOpenLibrary, onSearch, onOpenSettings)

            CyclingCardStack(
                items = apps,
                itemKey = { it.id },
                state = stackState,
            ) { app, isTop ->
                AppCard(app = app, isTop = isTop, onRun = { onRunApp(app) })
            }

            BevelIconButton(
                onClick = onCreateApp,
                icon = painterResource(R.drawable.ic_plus),
                contentDescription = stringResource(R.string.cd_create_app),
                size = 72.dp,
                iconSize = 32.dp,
                containerColor = RakitColors.Brown,
                ringColor = RakitColors.Brown,
                shadowElevation = 3.dp,
            )
        }
    }
}

@Composable
private fun HomeTopBar(
    onOpenLibrary: () -> Unit,
    onSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 32.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BevelSegmentedIconButton(
            leadingIcon = painterResource(R.drawable.ic_grid),
            leadingDescription = stringResource(R.string.cd_open_library),
            onLeadingClick = onOpenLibrary,
            trailingIcon = painterResource(R.drawable.ic_search),
            trailingDescription = stringResource(R.string.cd_search),
            onTrailingClick = onSearch,
        )
        RakitLogo(RakitLogoSize.Compact)
        Box(Modifier.width(80.dp), contentAlignment = Alignment.CenterEnd) {
            BevelIconButton(
                onClick = onOpenSettings,
                icon = painterResource(R.drawable.ic_settings),
                contentDescription = stringResource(R.string.cd_settings),
            )
        }
    }
}

/**
 * Glow peach di bawah layar (Figma "Ellipse 1": 455 x 285, blur 40 ≈ sigma 20).
 * Di bawah API 31 blur tidak tersedia; gradient transparan di sisi atas tetap terlihat halus.
 */
@Composable
private fun BottomGlow(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .requiredSize(455.dp, 285.dp)
            .offset(y = 68.dp)
            .blur(20.dp, BlurredEdgeTreatment.Unbounded)
            .drawBehind {
                drawOval(
                    brush = Brush.verticalGradient(
                        colors = listOf(RakitColors.Cream.copy(alpha = 0f), RakitColors.GlowPeach),
                        startY = 0f,
                        endY = 179.35.dp.toPx(),
                    ),
                    size = size,
                )
            },
    )
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun HomeScreenPreview() {
    RakitTheme { HomeScreen() }
}
