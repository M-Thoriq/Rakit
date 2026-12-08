package com.thoriiiq.rakit.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

/**
 * Status onboarding yang disimpan permanen di DataStore (folder data aplikasi).
 * Flag ikut terhapus hanya jika pengguna menghapus data aplikasi / uninstall.
 */
data class OnboardingState(
    /** True setelah pengguna menekan "Get Started" di Intro. Intro tidak muncul lagi. */
    val introSeen: Boolean = false,
    /** True setelah pengguna menyelesaikan showcase "buat mini app pertama" di Home. */
    val showcaseCompleted: Boolean = false,
)

private val Context.rakitDataStore: DataStore<Preferences> by preferencesDataStore(name = "rakit_prefs")

class OnboardingRepository(private val dataStore: DataStore<Preferences>) {

    val state: Flow<OnboardingState> = dataStore.data
        .catch { error ->
            // File korup/IO gagal: anggap kosong daripada crash saat start.
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { prefs ->
            OnboardingState(
                introSeen = prefs[Keys.IntroSeen] ?: false,
                showcaseCompleted = prefs[Keys.ShowcaseCompleted] ?: false,
            )
        }

    suspend fun markIntroSeen() {
        dataStore.edit { it[Keys.IntroSeen] = true }
    }

    suspend fun markShowcaseCompleted() {
        dataStore.edit { it[Keys.ShowcaseCompleted] = true }
    }

    private object Keys {
        val IntroSeen = booleanPreferencesKey("intro_seen")
        val ShowcaseCompleted = booleanPreferencesKey("showcase_completed")
    }

    companion object {
        fun from(context: Context) = OnboardingRepository(context.applicationContext.rakitDataStore)
    }
}
