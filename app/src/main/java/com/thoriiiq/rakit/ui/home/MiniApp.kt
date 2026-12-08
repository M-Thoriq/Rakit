package com.thoriiiq.rakit.ui.home

import androidx.compose.ui.graphics.Color

/** Satu "mini app" buatan pengguna yang tampil sebagai kartu di Home. */
data class MiniApp(
    val id: String,
    val title: String,
    val color: Color,
)

/**
 * DATA CONTOH (sementara, UI-only). Hanya "Bensin Tracker!" yang ada di desain Figma;
 * dua lainnya placeholder agar siklus swipe terlihat. Ganti dengan data layer Rakit nanti.
 */
val SampleMiniApps = listOf(
    MiniApp("bensin-tracker", "Bensin Tracker!", Color(0xFFFAA16A)),
    MiniApp("sample-green", "Habit Tracker", Color(0xFF417B4A)),
    MiniApp("sample-blue", "Budget Planner", Color(0xFF81A8CD)),
)