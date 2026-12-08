package com.thoriiiq.rakit.ui.create

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.thoriiiq.rakit.R
import com.thoriiiq.rakit.ui.theme.RakitColors
import com.thoriiiq.rakit.ui.theme.RakitTheme
import com.thoriiiq.rakit.ui.util.rememberEdgePadding

private const val MaxMiniAppNameLength = 32

private data class MiniAppColorOption(
    val labelRes: Int,
    val color: Color,
)

private val MiniAppColors = listOf(
    MiniAppColorOption(R.string.mini_app_color_orange, Color(0xFFFAA16A)),
    MiniAppColorOption(R.string.mini_app_color_green, Color(0xFF417B4A)),
    MiniAppColorOption(R.string.mini_app_color_blue, Color(0xFF81A8CD)),
)

@Composable
fun CreateMiniAppScreen(
    onCancel: () -> Unit,
    onCreate: (name: String, color: Color) -> Unit,
    modifier: Modifier = Modifier,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var selectedColorIndex by rememberSaveable { mutableIntStateOf(0) }
    val edgePadding = rememberEdgePadding()

    BackHandler(onBack = onCancel)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(RakitColors.Cream)
            .padding(edgePadding),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onCancel) {
                Text(stringResource(R.string.create_mini_app_cancel))
            }
            Text(
                text = stringResource(R.string.create_mini_app_title),
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleLarge,
                color = RakitColors.Brown,
            )
            Spacer(Modifier.size(64.dp))
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = stringResource(R.string.create_mini_app_heading),
                style = MaterialTheme.typography.headlineSmall,
                color = RakitColors.Brown,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.create_mini_app_description),
                style = MaterialTheme.typography.bodyLarge,
                color = RakitColors.Brown,
            )
            Spacer(Modifier.height(28.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(MaxMiniAppNameLength) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.create_mini_app_name_label)) },
                placeholder = { Text(stringResource(R.string.create_mini_app_name_placeholder)) },
                supportingText = {
                    Text(
                        text = stringResource(
                            R.string.create_mini_app_name_counter,
                            name.length,
                            MaxMiniAppNameLength,
                        ),
                    )
                },
                singleLine = true,
            )
            Spacer(Modifier.height(24.dp))
            Text(
                text = stringResource(R.string.create_mini_app_color_label),
                style = MaterialTheme.typography.titleMedium,
                color = RakitColors.Brown,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .selectableGroup()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MiniAppColors.forEachIndexed { index, option ->
                    FilterChip(
                        selected = selectedColorIndex == index,
                        onClick = { selectedColorIndex = index },
                        label = { Text(stringResource(option.labelRes)) },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(option.color),
                            )
                        },
                    )
                }
            }
        }

        Button(
            onClick = { onCreate(name.trim(), MiniAppColors[selectedColorIndex].color) },
            enabled = name.isNotBlank(),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp)
                .height(56.dp),
        ) {
            Text(stringResource(R.string.create_mini_app_submit))
        }
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun CreateMiniAppScreenPreview() {
    RakitTheme {
        CreateMiniAppScreen(onCancel = {}, onCreate = { _, _ -> })
    }
}
