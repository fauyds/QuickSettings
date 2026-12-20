package com.example.ui.tile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.QsTileModel
import com.example.model.RandomizerMode
import com.example.model.TileCategory
import com.example.model.TileState
import com.example.system.ComplicationDataHub
import com.example.system.ComplicationSnapshot
import com.example.ui.overlay.RandomizerComplicationCard
import com.example.ui.theme.ExpressiveTheme

private val RngCardTopShape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
private val RngCardMidShape = RoundedCornerShape(4.dp)
private val RngCardBottomShape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 16.dp, bottomEnd = 16.dp)
private val RngPillShape = RoundedCornerShape(percent = 50)

@Composable
fun RandomizerMicroContent(
    instanceId: String,
    snapshot: ComplicationSnapshot,
    onDismiss: () -> Unit,
    embeddedInCustomizer: Boolean = false
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val config = snapshot.randomizerFor(instanceId)

    var titleText by remember(instanceId) { mutableStateOf(config.title) }
    var minText by remember(instanceId, config.minValue) { mutableStateOf(config.minValue.toString()) }
    var maxText by remember(instanceId, config.maxValue) { mutableStateOf(config.maxValue.toString()) }
    var customListText by remember(instanceId) { mutableStateOf(config.customItemsRaw) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = ExpressiveTheme.colors.nestedElementSurface,
        unfocusedContainerColor = ExpressiveTheme.colors.nestedElementSurface,
        focusedBorderColor = ExpressiveTheme.colors.buttonPrimary,
        unfocusedBorderColor = Color.Transparent
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("randomizer_micro_content_$instanceId"),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // 1. Live Preview Card
        Surface(
            shape = RngCardTopShape,
            color = ExpressiveTheme.colors.cardSurface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Live Preview",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurfaceVariant
                    )
                    Text(
                        text = "Tap tile to test roll",
                        fontSize = 11.sp,
                        color = scheme.onSurfaceVariant
                    )
                }
                val previewTile = remember(instanceId, config.resolvedTitle) {
                    QsTileModel(
                        id = instanceId,
                        label = config.resolvedTitle,
                        subtitle = "",
                        state = TileState.ACTIVE,
                        category = TileCategory.COMPLICATION
                    )
                }
                RandomizerComplicationCard(
                    tile = previewTile,
                    configOverride = config,
                    colSpan = 2,
                    rowSpan = 1,
                    cornerDp = 22f,
                    accentColor = scheme.primary,
                    inactiveTrackColor = ExpressiveTheme.colors.nestedElementSurface,
                    isInteractive = true,
                    tileWidth = 220.dp,
                    tileHeight = 76.dp,
                    shapeWidth = 220.dp,
                    shapeHeight = 76.dp
                )
            }
        }

        // 2. Mode Segmented Selector
        Surface(
            shape = RngCardMidShape,
            color = ExpressiveTheme.colors.cardSurface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Randomizer Mode",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface
                )
                val modes = RandomizerMode.entries
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    modes.forEachIndexed { idx, mode ->
                        val selected = config.mode == mode
                        val segShape = when {
                            selected -> RngPillShape
                            idx == 0 -> RoundedCornerShape(
                                topStart = 24.dp, bottomStart = 24.dp,
                                topEnd = 4.dp, bottomEnd = 4.dp
                            )
                            idx == modes.lastIndex -> RoundedCornerShape(
                                topStart = 4.dp, bottomStart = 4.dp,
                                topEnd = 24.dp, bottomEnd = 24.dp
                            )
                            else -> RoundedCornerShape(4.dp)
                        }
                        Surface(
                            onClick = {
                                ComplicationDataHub.setRandomizerMode(context, instanceId, mode)
                            },
                            shape = segShape,
                            color = if (selected) ExpressiveTheme.colors.selectorSelected
                            else ExpressiveTheme.colors.nestedElementSurface,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("randomizer_mode_${mode.id}")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                                Text(
                                    text = mode.label,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (selected) scheme.onPrimary else scheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Mode-specific controls
                when (config.mode) {
                    RandomizerMode.COIN_FLIP -> {
                        Text(
                            text = "Flips fairly between \"Heads\" and \"Tails\" on every tap.",
                            fontSize = 11.5.sp,
                            color = scheme.onSurfaceVariant
                        )
                    }

                    RandomizerMode.RANDOM_NUMBER -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = minText,
                                onValueChange = { raw ->
                                    minText = raw.filter { it.isDigit() || it == '-' }.take(6)
                                    val parsedMin = minText.toIntOrNull()
                                    val parsedMax = maxText.toIntOrNull() ?: config.maxValue
                                    if (parsedMin != null) {
                                        ComplicationDataHub.setRandomizerBounds(context, instanceId, parsedMin, parsedMax)
                                    }
                                },
                                label = { Text("Min") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                colors = fieldColors,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("randomizer_min_input")
                            )
                            OutlinedTextField(
                                value = maxText,
                                onValueChange = { raw ->
                                    maxText = raw.filter { it.isDigit() || it == '-' }.take(6)
                                    val parsedMin = minText.toIntOrNull() ?: config.minValue
                                    val parsedMax = maxText.toIntOrNull()
                                    if (parsedMax != null) {
                                        ComplicationDataHub.setRandomizerBounds(context, instanceId, parsedMin, parsedMax)
                                    }
                                },
                                label = { Text("Max") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                colors = fieldColors,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("randomizer_max_input")
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val presets = listOf(
                                Triple("d6", 1, 6),
                                Triple("d20", 1, 20),
                                Triple("1–100", 1, 100)
                            )
                            presets.forEach { (label, lo, hi) ->
                                val isCurrent = config.safeMin == lo && config.safeMax == hi
                                Surface(
                                    onClick = {
                                        minText = lo.toString()
                                        maxText = hi.toString()
                                        ComplicationDataHub.setRandomizerBounds(context, instanceId, lo, hi)
                                    },
                                    shape = RngPillShape,
                                    color = if (isCurrent) ExpressiveTheme.colors.selectorSelected
                                    else ExpressiveTheme.colors.nestedElementSurface,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("randomizer_preset_${lo}_${hi}")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = label,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isCurrent) scheme.onPrimary else scheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }

                    RandomizerMode.CUSTOM_LIST -> {
                        OutlinedTextField(
                            value = customListText,
                            onValueChange = { updated ->
                                customListText = updated
                                ComplicationDataHub.setRandomizerCustomItems(context, instanceId, updated)
                            },
                            label = { Text("Items (one per line or comma-separated)") },
                            placeholder = { Text("Pizza\nSushi\nTacos\nRamen") },
                            minLines = 3,
                            maxLines = 6,
                            colors = fieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("randomizer_custom_list_input")
                        )
                        val count = config.parsedCustomItems.size
                        Text(
                            text = "$count ${if (count == 1) "option" else "options"} ready",
                            fontSize = 11.sp,
                            color = scheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 3. Label & Haptic Options
        Surface(
            shape = RngCardBottomShape,
            color = ExpressiveTheme.colors.cardSurface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = titleText,
                    onValueChange = { updated ->
                        titleText = updated
                        ComplicationDataHub.setRandomizerTitle(context, instanceId, updated)
                    },
                    label = { Text("Tile Label (optional)") },
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("randomizer_title_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Show title on tile",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = scheme.onSurface
                    )
                    Switch(
                        checked = config.showTitle,
                        onCheckedChange = { enabled ->
                            ComplicationDataHub.setRandomizerShowTitle(context, instanceId, enabled)
                        },
                        modifier = Modifier.testTag("randomizer_show_title_toggle")
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Subtle haptic feedback on roll",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = scheme.onSurface
                    )
                    Switch(
                        checked = config.hapticsEnabled,
                        onCheckedChange = { enabled ->
                            ComplicationDataHub.setRandomizerHaptic(context, instanceId, enabled)
                        },
                        modifier = Modifier.testTag("randomizer_haptic_toggle")
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // 4. Standalone Pill Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { ComplicationDataHub.rollRandomizer(context, instanceId) },
                shape = RngPillShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ExpressiveTheme.colors.buttonTertiarySubtle,
                    contentColor = scheme.onTertiaryContainer
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("randomizer_roll_now_btn")
            ) {
                Icon(Icons.Default.Casino, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Roll Now", fontWeight = FontWeight.SemiBold)
            }

            if (!embeddedInCustomizer) {
                Button(
                    onClick = onDismiss,
                    shape = RngPillShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ExpressiveTheme.colors.buttonPrimary,
                        contentColor = scheme.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("randomizer_done_btn")
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Done", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
