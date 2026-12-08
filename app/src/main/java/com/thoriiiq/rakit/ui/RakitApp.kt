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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thoriiiq.rakit.ui.home.HomeScreen
import com.thoriiiq.rakit.ui.intro.IntroScreen
import com.thoriiiq.rakit.ui.theme.RakitColors
import androidx.lifecycle.viewmodel.compose.viewModel

private enum class Screen { Intro, Home }

/**
 * Root UI. Layar awal ditentukan dari status yang tersimpan (DataStore):
 *  - install baru        → Intro → (Get Started) → Home + showcase "buat mini app pertama"
 *  - Intro sudah dilihat → langsung Home; showcase tampil lagi hanya jika belum diselesaikan
 *
 * Sumber kebenarannya persisten, jadi tidak ada flag `rememberSaveable` yang bisa hilang.
 */
@Composable
fun RakitApp(viewModel: RakitAppViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    when (val state = uiState) {
        // Window background sudah krem, jadi tidak ada kedip saat menunggu state terbaca.
        RakitUiState.Loading -> Box(Modifier.fillMaxSize().background(RakitColors.Cream))

        is RakitUiState.Ready -> {
            val screen = if (state.onboarding.introSeen) Screen.Home else Screen.Intro

            AnimatedContent(
                targetState = screen,
                modifier = Modifier.fillMaxSize(),
                transitionSpec = { fadeIn(tween(350)) togetherWith fadeOut(tween(250)) },
                label = "rootScreen",
            ) { target ->
                when (target) {
                    Screen.Intro -> IntroScreen(onGetStarted = viewModel::onIntroFinished)
                    Screen.Home -> HomeScreen(
                        showOnboarding = !state.onboarding.showcaseCompleted,
                        onOnboardingCompleted = viewModel::onShowcaseCompleted,
                    )
                }
            }
        }
    }
}

