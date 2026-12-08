package com.thoriiiq.rakit.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import com.thoriiiq.rakit.ui.home.HomeScreen
import com.thoriiiq.rakit.ui.home.MiniApp
import com.thoriiiq.rakit.ui.intro.IntroScreen
import java.util.UUID

private enum class Screen { Intro, Home, CreateMiniApp }

/**
 * Root UI untuk Intro, Home, dan pembuatan MiniApp. Navigasi masih berbasis state.
 */
@Composable
fun RakitApp() {
    var screen by rememberSaveable { mutableStateOf(Screen.Intro) }
    val miniApps = remember { mutableStateListOf<MiniApp>() }

    AnimatedContent(
        targetState = screen,
        modifier = Modifier.fillMaxSize(),
        transitionSpec = { fadeIn(tween(350)) togetherWith fadeOut(tween(250)) },
        label = "rootScreen",
    ) { target ->
        when (target) {
            Screen.Intro -> IntroScreen(onGetStarted = { screen = Screen.Home })
            Screen.Home -> HomeScreen(
                apps = miniApps,
                onCreateApp = { screen = Screen.CreateMiniApp },
            )
            Screen.CreateMiniApp -> CreateMiniAppScreen(
                onCancel = { screen = Screen.Home },
                onCreate = { name, color ->
                    miniApps.add(MiniApp(
                        id = UUID.randomUUID().toString(),
                        title = name,
                        color = color,
                    ))
                    screen = Screen.Home
                },
            )
        }
    }
}
