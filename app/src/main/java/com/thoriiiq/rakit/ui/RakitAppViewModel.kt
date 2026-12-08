package com.thoriiiq.rakit.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.thoriiiq.rakit.data.OnboardingRepository
import com.thoriiiq.rakit.data.OnboardingState
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** State awal aplikasi: menunggu DataStore terbaca, lalu siap dengan status onboarding. */
sealed interface RakitUiState {
    /** Belum terbaca (beberapa milidetik saat cold start). Jangan tampilkan Intro dulu. */
    data object Loading : RakitUiState

    data class Ready(val onboarding: OnboardingState) : RakitUiState
}

class RakitAppViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = OnboardingRepository.from(application)

    val uiState: StateFlow<RakitUiState> = repository.state
        .map<OnboardingState, RakitUiState> { RakitUiState.Ready(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, RakitUiState.Loading)

    fun onIntroFinished() {
        viewModelScope.launch { repository.markIntroSeen() }
    }

    fun onShowcaseCompleted() {
        viewModelScope.launch { repository.markShowcaseCompleted() }
    }
}
