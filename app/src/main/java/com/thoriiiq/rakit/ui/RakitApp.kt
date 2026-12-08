package com.thoriiiq.rakit.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.thoriiiq.rakit.ui.home.HomeScreen
import com.thoriiiq.rakit.ui.intro.IntroScreen

private enum class Screen { Intro, Home }

/**
 * Root UI. Dua layar saja untuk saat ini, jadi navigasi cukup berbasis state.
 * Ganti ke Navigation Compose saat layar bertambah (editor blok, library, settings).
 */
@Composable
fun RakitApp() {
    var screen by rememberSaveable { mutableStateOf(Screen.Intro) }

    AnimatedContent(
        targetState = screen,
        modifier = Modifier.fillMaxSize(),
        transitionSpec = { fadeIn(tween(350)) togetherWith fadeOut(tween(250)) },
        label = "rootScreen",
    ) { target ->
        when (target) {
            Screen.Intro -> IntroScreen(onGetStarted = { screen = Screen.Home })
            Screen.Home -> HomeScreen()
        }
    }
}
