package com.thoriiiq.rakit.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.thoriiiq.rakit.R

/** Ukuran lockup logo sesuai Figma. */
enum class RakitLogoSize(val mark: DpSize, val wordmark: DpSize, val gap: Dp) {
    /** Layar Intro. */
    Large(DpSize(118.dp, 115.dp), DpSize(150.932.dp, 55.656.dp), 9.dp),

    /** Top bar Home. */
    Compact(DpSize(40.017.dp, 39.dp), DpSize(51.186.dp, 18.875.dp), 3.052.dp),
}

/** Lockup: keping puzzle (raster) + wordmark "Rakit" (vector). Dibaca TalkBack sebagai satu elemen. */
@Composable
fun RakitLogo(
    size: RakitLogoSize,
    modifier: Modifier = Modifier,
) {
    val brand = stringResource(R.string.brand_name)
    Row(
        modifier = modifier.semantics(mergeDescendants = true) { contentDescription = brand },
        horizontalArrangement = Arrangement.spacedBy(size.gap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            painter = painterResource(R.drawable.rakit_logo_mark),
            contentDescription = null,
            modifier = Modifier.size(size.mark),
        )
        Image(
            painter = painterResource(R.drawable.rakit_wordmark),
            contentDescription = null,
            modifier = Modifier.size(size.wordmark),
        )
    }
}
