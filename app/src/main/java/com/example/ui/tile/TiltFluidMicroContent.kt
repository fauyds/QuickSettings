package com.example.ui.tile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.QsTileModel
import com.example.model.TileCategory
import com.example.model.TileState
import com.example.model.TiltFluidColorMode
import com.example.model.TiltFluidFillMode
import com.example.system.ComplicationDataHub
import com.example.system.ComplicationSnapshot
import com.example.ui.overlay.TiltFluidComplicationCard
import com.example.ui.theme.ExpressiveTheme
import kotlin.math.roundToInt

private val FluidCardTopShape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
private val FluidCardMidShape = RoundedCornerShape(4.dp)
private val FluidCardBottomShape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 16.dp, bottomEnd = 16.dp)
private val FluidPillShape = RoundedCornerShape(percent = 50)

private val FLUID_SOLID_SWATCHES: List<Pair<String, Int>> = listOf(
    "Ocean" to 0xFF0077B6.toInt(),
    "Cyan" to 0xFF00B4D8.toInt(),
    "Emerald" to 0xFF10B981.toInt(),
    "Iris" to 0xFF7C3AED.toInt(),
    "Rose" to 0xFFE11D48.toInt(),
    "Amber" to 0xFFF59E0B.toInt()
)

private val FLUID_GRADIENT_PRESETS: List<Triple<String, Int, Int>> = listOf(
    Triple("Lagoon", 0xFF38BDF8.toInt(), 0xFF2563EB.toInt()),
    Triple("Sunset", 0xFFFB7185.toInt(), 0xFFF59E0B.toInt()),
    Triple("Mint", 0xFF34D399.toInt(), 0xFF0D9488.toInt()),
    Triple("Nebula", 0xFFA855F7.toInt(), 0xFFEC4899.toInt())
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TiltFluidMicroContent(
    instanceId: String,
    snapshot: ComplicationSnapshot,
    onDismiss: () -> Unit,
    embeddedInCustomizer: Boolean = false
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val config = snapshot.tiltFluidFor(instanceId)

    var customLabelText by remember(instanceId) { mutableStateOf(config.customLabel) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = ExpressiveTheme.colors.nestedElementSurface,
        unfocusedContainerColor = ExpressiveTheme.colors.nestedElementSurface,
        focusedBorderColor = ExpressiveTheme.colors.buttonPrimary,
        unfocusedBorderColor = Color.Transparent
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tilt_fluid_micro_content_$instanceId"),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // 1. Live Fluid Preview Card
        Surface(
            shape = FluidCardTopShape,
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
                        text = "Live Fluid Preview",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurfaceVariant
                    )
                    Text(
                        text = "Tilt device or tap to ripple",
                        fontSize = 11.sp,
                        color = scheme.onSurfaceVariant
                    )
                }
                val previewTile = remember(instanceId) {
                    QsTileModel(
                        id = instanceId,
                        label = "Tilt Fluid",
                        subtitle = "",
                        state = TileState.ACTIVE,
                        category = TileCategory.COMPLICATION
                    )
                }
                TiltFluidComplicationCard(
                    tile = previewTile,
                    configOverride = config,
                    colSpan = 2,
                    rowSpan = 1,
                    cornerDp = 24f,
                    accentColor = com.example.ui.theme.getQsTilesElementColor(com.example.ui.theme.LocalIsDarkTheme.current),
                    inactiveTrackColor = ExpressiveTheme.colors.nestedElementSurface,
                    isInteractive = true,
                    tileWidth = 224.dp,
                    tileHeight = 76.dp,
                    shapeWidth = 224.dp,
                    shapeHeight = 76.dp
                )
            }
        }

        // 2. Fill Level Mode & Custom Percentage Slider
        Surface(
            shape = FluidCardMidShape,
            color = ExpressiveTheme.colors.cardSurface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Fill Level Mode",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface
                )
                val fillModes = TiltFluidFillMode.entries
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    fillModes.forEachIndexed { idx, mode ->
                        val selected = config.fillMode == mode
                        val shape = when {
                            selected -> FluidPillShape
                            idx == 0 -> RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp, topEnd = 4.dp, bottomEnd = 4.dp)
                            else -> RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 24.dp, bottomEnd = 24.dp)
                        }
                        Surface(
                            onClick = { ComplicationDataHub.setTiltFluidFillMode(context, instanceId, mode) },
                            shape = shape,
                            color = if (selected) ExpressiveTheme.colors.selectorSelected
                            else ExpressiveTheme.colors.nestedElementSurface,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("tilt_fluid_fill_${mode.id}")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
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

                if (config.fillMode == TiltFluidFillMode.CUSTOM) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Fixed Fill Level",
                            fontSize = 12.sp,
                            color = scheme.onSurfaceVariant
                        )
                        Text(
                            text = "${config.safeCustomFillPercent}%",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = scheme.primary
                        )
                    }
                    Slider(
                        value = config.safeCustomFillPercent.toFloat(),
                        onValueChange = { v ->
                            ComplicationDataHub.setTiltFluidCustomPercent(context, instanceId, v.roundToInt())
                        },
                        valueRange = 10f..90f,
                        modifier = Modifier.testTag("tilt_fluid_level_slider")
                    )
                }
            }
        }

        // 3. Fluid Color Mode & Swatches
        Surface(
            shape = FluidCardMidShape,
            color = ExpressiveTheme.colors.cardSurface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Fluid Color",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface
                )
                val colorModes = TiltFluidColorMode.entries
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    colorModes.forEachIndexed { idx, mode ->
                        val selected = config.colorMode == mode
                        val shape = when {
                            selected -> FluidPillShape
                            idx == 0 -> RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp, topEnd = 4.dp, bottomEnd = 4.dp)
                            idx == colorModes.lastIndex -> RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 24.dp, bottomEnd = 24.dp)
                            else -> RoundedCornerShape(4.dp)
                        }
                        Surface(
                            onClick = { ComplicationDataHub.setTiltFluidColorMode(context, instanceId, mode) },
                            shape = shape,
                            color = if (selected) ExpressiveTheme.colors.selectorSelected
                            else ExpressiveTheme.colors.nestedElementSurface,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("tilt_fluid_color_${mode.id}")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                Text(
                                    text = mode.label,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (selected) scheme.onPrimary else scheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                when (config.colorMode) {
                    TiltFluidColorMode.MONET -> {
                        Text(
                            text = "Follows your active Material You / Monet accent automatically.",
                            fontSize = 11.sp,
                            color = scheme.onSurfaceVariant
                        )
                    }
                    TiltFluidColorMode.SOLID -> {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FLUID_SOLID_SWATCHES.forEach { (name, argb) ->
                                val selected = config.solidColorArgb == argb
                                val swatchColor = Color(argb)
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(swatchColor)
                                        .border(
                                            width = if (selected) 2.5.dp else 1.dp,
                                            color = if (selected) scheme.onSurface else Color.Transparent,
                                            shape = CircleShape
                                        )
                                        .clickable {
                                            ComplicationDataHub.setTiltFluidCustomColor(context, instanceId, argb)
                                        }
                                        .semantics { contentDescription = "$name solid fluid color" },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = if (swatchColor.luminance() > 0.5f) Color.Black else Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    TiltFluidColorMode.GRADIENT -> {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FLUID_GRADIENT_PRESETS.forEach { (name, topArgb, bottomArgb) ->
                                val selected = config.gradientTopArgb == topArgb && config.gradientBottomArgb == bottomArgb
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.verticalGradient(listOf(Color(topArgb), Color(bottomArgb)))
                                        )
                                        .border(
                                            width = if (selected) 2.5.dp else 1.dp,
                                            color = if (selected) scheme.onSurface else Color.Transparent,
                                            shape = CircleShape
                                        )
                                        .clickable {
                                            ComplicationDataHub.setTiltFluidGradientColors(
                                                context,
                                                instanceId,
                                                topArgb,
                                                bottomArgb
                                            )
                                        }
                                        .semantics { contentDescription = "$name gradient fluid color" },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Physics Feel & Overlay Label
        Surface(
            shape = FluidCardBottomShape,
            color = ExpressiveTheme.colors.cardSurface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Physics Feel (Calm ↔ Bouncy)",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface
                    )
                    Text(
                        text = when {
                            config.safeSloshiness < 0.35f -> "Calm"
                            config.safeSloshiness > 0.68f -> "Bouncy"
                            else -> "Balanced"
                        },
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.primary
                    )
                }
                Slider(
                    value = config.safeSloshiness,
                    onValueChange = { v ->
                        ComplicationDataHub.setTiltFluidSloshiness(context, instanceId, v)
                    },
                    valueRange = 0f..1f,
                    modifier = Modifier.testTag("tilt_fluid_sloshiness_slider")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Water Particle Size",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface
                    )
                    Text(
                        text = config.particleSizeLabel,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.primary
                    )
                }
                Slider(
                    value = config.safeParticleSize,
                    onValueChange = { v ->
                        ComplicationDataHub.setTiltFluidParticleSize(context, instanceId, v)
                    },
                    valueRange = 0f..1f,
                    modifier = Modifier.testTag("tilt_fluid_particle_size_slider")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Show centered overlay label",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = scheme.onSurface
                    )
                    Switch(
                        checked = config.showLabel,
                        onCheckedChange = { enabled ->
                            ComplicationDataHub.setTiltFluidShowOverlayLabel(context, instanceId, enabled)
                        },
                        modifier = Modifier.testTag("tilt_fluid_overlay_label_toggle")
                    )
                }

                if (config.showLabel) {
                    OutlinedTextField(
                        value = customLabelText,
                        onValueChange = { updated ->
                            customLabelText = updated
                            ComplicationDataHub.setTiltFluidCustomLabel(context, instanceId, updated)
                        },
                        label = { Text("Custom Label (blank = percentage)") },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tilt_fluid_custom_label_input")
                    )
                }
            }
        }

        if (!embeddedInCustomizer) {
            Spacer(modifier = Modifier.height(6.dp))
            Button(
                onClick = onDismiss,
                shape = FluidPillShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ExpressiveTheme.colors.buttonPrimary,
                    contentColor = scheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("tilt_fluid_done_btn")
            ) {
                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Done", fontWeight = FontWeight.Bold)
            }
        }
    }
}
