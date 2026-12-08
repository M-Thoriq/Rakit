package com.thoriiiq.rakit.ui.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.thoriiiq.rakit.R
import com.thoriiiq.rakit.ui.components.BevelIconButton
import com.thoriiiq.rakit.ui.theme.RakitColors

/** Isi satu kartu: gradient tema, judul, dan tombol play. Bentuk/shadow ditangani oleh tumpukan. */
@Composable
fun AppCard(
    app: MiniApp,
    isTop: Boolean,
    onRun: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                // Gradient Figma: pusat di pojok kanan-bawah kartu, radius ≈ 266dp.
                drawRect(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0f to app.color,
                            0.25f to lerp(app.color, RakitColors.Cream, 0.25f),
                            0.5f to lerp(app.color, RakitColors.Cream, 0.5f),
                            0.75f to lerp(app.color, RakitColors.Cream, 0.75f),
                            1f to RakitColors.Cream,
                        ),
                        center = Offset(size.width - 10.8.dp.toPx(), size.height + 0.48.dp.toPx()),
                        radius = 266.dp.toPx(),
                    ),
                )
            }
            .padding(24.dp),
    ) {
        Text(
            text = app.title,
            style = MaterialTheme.typography.displaySmall,
            color = RakitColors.CardTitle,
            modifier = Modifier
                .align(Alignment.TopStart)
                .semantics { heading() },
        )
        BevelIconButton(
            onClick = onRun,
            icon = painterResource(R.drawable.ic_play),
            contentDescription = stringResource(R.string.cd_run_app, app.title),
            modifier = Modifier.align(Alignment.BottomEnd),
            size = 72.dp,
            iconSize = 32.dp,
            shadowElevation = 3.dp,
            enabled = isTop,
            containerColor = app.color,
            ringColor = app.color.copy(alpha = 0.5f)
        )
    }
}