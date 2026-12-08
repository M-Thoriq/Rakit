package com.thoriiiq.rakit.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.canopas.lib.showcase.IntroShowcase
import com.canopas.lib.showcase.component.ShowcaseStyle
import com.canopas.lib.showcase.component.rememberIntroShowcaseState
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
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

const val ShowcaseDelayMillis = 700L

/**
 * Layar Home menampilkan kartu atau empty state; navigasi dan data di-hoist melalui callback.
 *
 * @param showOnboarding true untuk pengguna yang belum menyelesaikan showcase: tombol "+" disorot
 * dan pengguna diarahkan membuat mini app pertama. Hanya menekan tombol yang disorot yang
 * menyelesaikannya, dan saat itu [onOnboardingCompleted] lalu [onCreateApp] dipanggil.
 */
@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    apps: List<MiniApp> = emptyList(),
    showOnboarding: Boolean = false,
    onOnboardingCompleted: () -> Unit = {},
    onOpenLibrary: () -> Unit = {},
    onSearch: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onRunApp: (MiniApp) -> Unit = {},
    onCreateApp: () -> Unit = {},
) {
    val edge = rememberEdgePadding()
    val stackState = rememberCyclingCardStackState()
    val showcaseState = rememberIntroShowcaseState()

    var showcaseReady by remember { mutableStateOf(false) }
    LaunchedEffect(showOnboarding) {
        if (showOnboarding) {
            delay(ShowcaseDelayMillis.milliseconds)
            showcaseReady = true
        } else {
            showcaseReady = false
        }
    }

    IntroShowcase(
        showIntroShowCase = showOnboarding && showcaseReady,
        onShowCaseCompleted = {
            onOnboardingCompleted()
            // Showcase menahan tap, jadi tombol "+" sendiri tidak terpanggil: lanjutkan aksinya di sini.
            onCreateApp()
        },
        state = showcaseState,
        dismissOnClickOutside = false,
    ) {
        Box(modifier.fillMaxSize().background(RakitColors.Cream)) {
            BottomGlow(Modifier.align(Alignment.TopCenter))

            Column(
                modifier = Modifier.fillMaxSize().padding(edge),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                HomeTopBar(onOpenLibrary, onSearch, onOpenSettings)

                if (apps.isEmpty()) {
                    EmptyMiniAppsState(Modifier.weight(1f).fillMaxWidth())
                } else {
                    CyclingCardStack(
                        items = apps,
                        itemKey = { it.id },
                        state = stackState,
                    ) { app, isTop ->
                        AppCard(app = app, isTop = isTop, onRun = { onRunApp(app) })
                    }
                }

                BevelIconButton(
                    onClick = onCreateApp,
                    icon = painterResource(R.drawable.ic_plus),
                    contentDescription = stringResource(R.string.cd_create_app),
                    modifier = Modifier.introShowCaseTarget(
                        index = 0,
                        style = ShowcaseStyle.Default.copy(
                            backgroundColor = RakitColors.Brown,
                            backgroundAlpha = 0.96f,
                            targetCircleColor = RakitColors.Peach,
                        ),
                        content = {
                            Column {
                                Text(
                                    text = stringResource(R.string.showcase_create_title),
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = RakitColors.Cream,
                                )
                                Text(
                                    text = stringResource(R.string.showcase_create_body),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = RakitColors.Peach,
                                )
                            }
                        },
                    ),
                    size = 72.dp,
                    iconSize = 32.dp,
                    containerColor = RakitColors.Brown,
                    ringColor = RakitColors.Brown,
                    shadowElevation = 3.dp,
                )
            }
        }
    }
}

@Composable
private fun EmptyMiniAppsState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Surface(
            modifier = Modifier.size(80.dp),
            shape = RoundedCornerShape(28.dp),
            color = RakitColors.Peach,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(R.drawable.ic_plus),
                    contentDescription = null,
                    tint = RakitColors.Brown,
                    modifier = Modifier.size(32.dp),
                )
            }
        }
        Spacer(Modifier.size(24.dp))
        Text(
            text = stringResource(R.string.home_empty_title),
            style = MaterialTheme.typography.headlineSmall,
            color = RakitColors.Brown,
        )
        Spacer(Modifier.size(8.dp))
        Text(
            text = stringResource(R.string.home_empty_description),
            style = MaterialTheme.typography.bodyMedium,
            color = RakitColors.Brown,
        )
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

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun HomeScreenWithAppsPreview() {
    RakitTheme { HomeScreen(apps = SampleMiniApps) }
}
