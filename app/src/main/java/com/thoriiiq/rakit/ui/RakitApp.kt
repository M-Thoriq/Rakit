package com.thoriiiq.rakit.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.thoriiiq.rakit.ui.create.CreateMiniAppScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thoriiiq.rakit.ui.home.HomeScreen
import com.thoriiiq.rakit.ui.home.MiniApp
import com.thoriiiq.rakit.ui.intro.IntroScreen
import com.thoriiiq.rakit.ui.theme.RakitColors
import androidx.lifecycle.viewmodel.compose.viewModel
import java.util.UUID

private enum class Screen { Intro, Home, CreateMiniApp }

/**
 * Root UI. Intro ditampilkan berdasarkan status yang tersimpan; Home juga memulai showcase
 * onboarding dan dapat membuka form pembuatan MiniApp.
 *  - install baru        → Intro → (Get Started) → Home + showcase "buat mini app pertama"
 *  - Intro sudah dilihat → langsung Home; showcase tampil lagi hanya jika belum diselesaikan
 */
@Composable
fun RakitApp(viewModel: RakitAppViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var screen by rememberSaveable { mutableStateOf(Screen.Intro) }
    val miniApps = remember { mutableStateListOf<MiniApp>() }

    when (val state = uiState) {
        // Window background sudah krem, jadi tidak ada kedip saat menunggu state terbaca.
        RakitUiState.Loading -> Box(Modifier.fillMaxSize().background(RakitColors.Cream))

        is RakitUiState.Ready -> {
            val targetScreen = when {
                screen == Screen.CreateMiniApp -> Screen.CreateMiniApp
                state.onboarding.introSeen -> Screen.Home
                else -> Screen.Intro
            }
            AnimatedContent(
                targetState = targetScreen,
                modifier = Modifier.fillMaxSize(),
                transitionSpec = { fadeIn(tween(350)) togetherWith fadeOut(tween(250)) },
                label = "rootScreen",
            ) { target ->
                when (target) {
                    Screen.Intro -> IntroScreen(onGetStarted = viewModel::onIntroFinished)
                    Screen.Home -> HomeScreen(
                        apps = miniApps,
                        showOnboarding = !state.onboarding.showcaseCompleted,
                        onOnboardingCompleted = viewModel::onShowcaseCompleted,
                        onCreateApp = { screen = Screen.CreateMiniApp },
                    )
                    Screen.CreateMiniApp -> CreateMiniAppScreen(
                        onCancel = { screen = Screen.Home },
                        onCreate = { name, color ->
                            miniApps.add(
                                MiniApp(
                                    id = UUID.randomUUID().toString(),
                                    title = name,
                                    color = color,
                                ),
                            )
                            screen = Screen.Home
                        },
                    )
                }
            }
        }
    }
}
