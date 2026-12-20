package com.example.ui.tile

import android.widget.Toast
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.model.BundledComplicationFont
import com.example.model.PhotoComplicationConfig
import com.example.model.PhotoComplicationScaleType
import com.example.model.TextComplicationAlignment
import com.example.model.TextComplicationBackgroundMode
import com.example.model.TextComplicationColorMode
import com.example.model.TextComplicationWeight
import com.example.model.TextNameComplicationConfig
import com.example.service.ComplicationMediaPickerActivity
import com.example.system.ComplicationDataHub
import com.example.system.ComplicationSnapshot
import com.example.system.DecorativeComplicationStorage
import com.example.ui.customizer.TwoTabColorPicker
import com.example.ui.overlay.PhotoComplicationCard
import com.example.ui.overlay.TextNameComplicationCard
import com.example.ui.theme.ExpressiveTheme
import com.example.ui.theme.isLightTileAccentColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

private val DecorativeCardTopShape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
private val DecorativeCardMidShape = RoundedCornerShape(4.dp)
private val DecorativeCardBottomShape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 16.dp, bottomEnd = 16.dp)
private val DecorativePillShape = RoundedCornerShape(percent = 50)

private val TILE_STYLER_TEXT_COLOR_SWATCHES: List<Pair<String, Int?>> = listOf(
    "Theme" to null,
    "Ocean" to 0xFF0EA5E9.toInt(),
    "Emerald" to 0xFF10B981.toInt(),
    "Amber" to 0xFFF59E0B.toInt(),
    "Coral" to 0xFFEF4444.toInt(),
    "Violet" to 0xFF8B5CF6.toInt(),
    "Rose" to 0xFFEC4899.toInt()
)

// =============================================================================
// Overlay-Safe ActivityResult / Picker Helpers
// =============================================================================

@Composable
private fun rememberOverlaySafeImagePicker(
    instanceId: String,
    isBadgeAvatar: Boolean
): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val hasRegistryOwner = LocalActivityResultRegistryOwner.current != null

    if (hasRegistryOwner) {
        val launcher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri ->
            if (uri != null) {
                scope.launch {
                    val result = withContext(Dispatchers.IO) {
                        DecorativeComplicationStorage.copyImageFromUri(
                            context = context,
                            uri = uri,
                            instanceId = instanceId,
                            isBadgeAvatar = isBadgeAvatar
                        )
                    }
                    result.onSuccess { savedPath ->
                        if (isBadgeAvatar) {
                            ComplicationDataHub.setTextNameBadgeImage(instanceId, savedPath)
                        } else {
                            ComplicationDataHub.setPhotoComplicationImage(instanceId, savedPath)
                        }
                    }.onFailure { err ->
                        Toast.makeText(
                            context,
                            err.message ?: "Unable to load selected image",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        }
        return {
            if (ComplicationMediaPickerActivity.isOverlayCurrentlyShowing()) {
                if (isBadgeAvatar) {
                    ComplicationMediaPickerActivity.launchPickBadgeAvatar(context, instanceId)
                } else {
                    ComplicationMediaPickerActivity.launchPickPhoto(context, instanceId)
                }
            } else {
                runCatching {
                    launcher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                }.onFailure {
                    if (isBadgeAvatar) {
                        ComplicationMediaPickerActivity.launchPickBadgeAvatar(context, instanceId)
                    } else {
                        ComplicationMediaPickerActivity.launchPickPhoto(context, instanceId)
                    }
                }
            }
        }
    } else {
        return {
            if (isBadgeAvatar) {
                ComplicationMediaPickerActivity.launchPickBadgeAvatar(context, instanceId)
            } else {
                ComplicationMediaPickerActivity.launchPickPhoto(context, instanceId)
            }
        }
    }
}

@Composable
private fun rememberOverlaySafeFontImporter(
    instanceId: String,
    onImported: () -> Unit
): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val hasRegistryOwner = LocalActivityResultRegistryOwner.current != null

    if (hasRegistryOwner) {
        val launcher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument()
        ) { uri ->
            if (uri != null) {
                scope.launch {
                    val result = withContext(Dispatchers.IO) {
                        DecorativeComplicationStorage.importCustomFontFromUri(
                            context = context,
                            uri = uri,
                            instanceId = instanceId
                        )
                    }
                    result.onSuccess { info ->
                        ComplicationDataHub.setTextNameCustomFont(
                            instanceId = instanceId,
                            fontPath = info.path,
                            fontName = info.displayName
                        )
                        onImported()
                    }.onFailure { err ->
                        val msg = err.message ?: "Invalid or corrupt font file (.ttf / .otf required)"
                        ComplicationDataHub.reportCustomFontImportError(instanceId, msg)
                    }
                }
            }
        }
        return {
            ComplicationDataHub.clearCustomFontImportError(instanceId)
            if (ComplicationMediaPickerActivity.isOverlayCurrentlyShowing()) {
                ComplicationMediaPickerActivity.launchImportFont(context, instanceId)
            } else {
                runCatching {
                    launcher.launch(ComplicationMediaPickerActivity.FONT_MIME_TYPES)
                }.onFailure {
                    ComplicationMediaPickerActivity.launchImportFont(context, instanceId)
                }
            }
        }
    } else {
        return {
            ComplicationDataHub.clearCustomFontImportError(instanceId)
            ComplicationMediaPickerActivity.launchImportFont(context, instanceId)
        }
    }
}

// =============================================================================
// Shared M3 Expressive Segmented Selector (4dp gap, pill selected, 4dp inner)
// =============================================================================

@Composable
private fun <T> ExpressiveSegmentedSelectorRow(
    options: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit,
    tagPrefix: String,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val selectedBg = ExpressiveTheme.colors.selectorSelected
    val unselectedBg = ExpressiveTheme.colors.nestedElementSurface
    val selectedFg = scheme.onPrimary
    val unselectedFg = scheme.onSurface

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEachIndexed { index, option ->
            val isSelected = option == selected
            val isFirst = index == 0
            val isLast = index == options.lastIndex
            val shape = if (isSelected) {
                DecorativePillShape
            } else {
                RoundedCornerShape(
                    topStart = if (isFirst) 24.dp else 4.dp,
                    bottomStart = if (isFirst) 24.dp else 4.dp,
                    topEnd = if (isLast) 24.dp else 4.dp,
                    bottomEnd = if (isLast) 24.dp else 4.dp
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(shape)
                    .background(if (isSelected) selectedBg else unselectedBg, shape)
                    .clickable { onSelect(option) }
                    .padding(horizontal = 8.dp, vertical = 10.dp)
                    .testTag("${tagPrefix}_$index"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = labelOf(option),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) selectedFg else unselectedFg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

// =============================================================================
// 1. Image / Photo Multi-Complication Settings Sheet
// =============================================================================

@Composable
fun PhotoComplicationMicroContent(
    instanceId: String,
    snapshot: ComplicationSnapshot,
    onDismiss: () -> Unit,
    embeddedInCustomizer: Boolean = false
) {
    val config = snapshot.photoFor(instanceId)
    val scheme = MaterialTheme.colorScheme
    val accent = ExpressiveTheme.colors.buttonPrimary
    val launchPickPhoto = rememberOverlaySafeImagePicker(
        instanceId = instanceId,
        isBadgeAvatar = false
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Card 1: Live Photo Preview + Pick / Remove actions
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = DecorativeCardTopShape,
            color = ExpressiveTheme.colors.cardSurface
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (!embeddedInCustomizer) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(ExpressiveTheme.colors.nestedElementSurface)
                            .padding(14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        PhotoComplicationCard(
                            tileId = "${instanceId}_preview",
                            config = config,
                            cornerDp = 22f,
                            accentColor = accent,
                            inactiveTrackColor = scheme.surfaceContainerHigh,
                            isInteractive = false,
                            modifier = Modifier.size(width = 160.dp, height = 104.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = launchPickPhoto,
                        shape = DecorativePillShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ExpressiveTheme.colors.buttonPrimary,
                            contentColor = scheme.onPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("photo_pick_image_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.AddPhotoAlternate,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (config.hasImage) "Change Image" else "Pick Image",
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (config.hasImage) {
                        Button(
                            onClick = { ComplicationDataHub.clearPhotoComplicationImage(instanceId) },
                            shape = DecorativePillShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ExpressiveTheme.colors.buttonTertiarySubtle,
                                contentColor = scheme.onTertiaryContainer
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("photo_remove_image_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Remove image",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // Card 2: Scale Type
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = DecorativeCardMidShape,
            color = ExpressiveTheme.colors.cardSurface
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Scale Type",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurface
                )
                ExpressiveSegmentedSelectorRow(
                    options = PhotoComplicationScaleType.entries,
                    selected = config.scaleType,
                    labelOf = { it.label },
                    onSelect = { ComplicationDataHub.setPhotoComplicationScaleType(instanceId, it) },
                    tagPrefix = "photo_scale_seg"
                )
            }
        }

        // Card 3: Tint Overlay & Border Overlay
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = DecorativeCardBottomShape,
            color = ExpressiveTheme.colors.cardSurface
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
                        text = "Tint Overlay",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onSurface
                    )
                    Text(
                        text = "${(config.safeTintAlpha * 100f).roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                }
                Slider(
                    value = config.safeTintAlpha,
                    onValueChange = { ComplicationDataHub.setPhotoComplicationTintAlpha(instanceId, it) },
                    valueRange = 0f..PhotoComplicationConfig.MAX_TINT_ALPHA,
                    colors = SliderDefaults.colors(
                        thumbColor = accent,
                        activeTrackColor = accent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("photo_tint_slider")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ExpressiveTheme.colors.nestedElementSurface)
                        .clickable {
                            ComplicationDataHub.setPhotoComplicationBorderOverlay(
                                instanceId,
                                !config.showBorderOverlay
                            )
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("photo_border_toggle_row"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Border Overlay",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onSurface
                        )
                        Text(
                            text = "Subtle accent frame around photo",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = config.showBorderOverlay,
                        onCheckedChange = {
                            ComplicationDataHub.setPhotoComplicationBorderOverlay(instanceId, it)
                        }
                    )
                }
            }
        }

        if (!embeddedInCustomizer) {
            Spacer(modifier = Modifier.height(6.dp))

            Button(
                onClick = onDismiss,
                shape = DecorativePillShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ExpressiveTheme.colors.buttonPrimary,
                    contentColor = scheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("photo_done_button")
            ) {
                Text(text = "Done", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

// =============================================================================
// 2. Text / Name (+ Combined Badge Mode) Settings Sheet
// =============================================================================

@Composable
fun TextNameComplicationMicroContent(
    instanceId: String,
    snapshot: ComplicationSnapshot,
    onDismiss: () -> Unit,
    embeddedInCustomizer: Boolean = false
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val accent = ExpressiveTheme.colors.buttonPrimary
    val config = snapshot.textNameFor(instanceId)
    val importErrorPair by ComplicationDataHub.customFontImportError.collectAsState()
    val importErrorMsg = importErrorPair?.takeIf { it.first == instanceId }?.second

    var textDraft by remember(instanceId) { mutableStateOf(config.text) }
    var fontListRefreshTick by remember(instanceId) { mutableIntStateOf(0) }
    val importedFonts = remember(fontListRefreshTick, config.customFontPath) {
        DecorativeComplicationStorage.listImportedFonts(context)
    }

    val launchPickBadgeAvatar = rememberOverlaySafeImagePicker(
        instanceId = instanceId,
        isBadgeAvatar = true
    )
    val launchImportFont = rememberOverlaySafeFontImporter(
        instanceId = instanceId,
        onImported = { fontListRefreshTick++ }
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Card 1: Live Preview + Custom Text Input
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = DecorativeCardTopShape,
            color = ExpressiveTheme.colors.cardSurface
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!embeddedInCustomizer) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(ExpressiveTheme.colors.nestedElementSurface)
                            .padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        TextNameComplicationCard(
                            tileId = "${instanceId}_preview",
                            config = config,
                            cornerDp = 20f,
                            accentColor = accent,
                            inactiveTrackColor = scheme.surfaceContainerHigh,
                            isInteractive = false,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (config.badgeModeEnabled) 76.dp else 68.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = textDraft,
                    onValueChange = { updated ->
                        textDraft = updated
                        ComplicationDataHub.setTextNameText(instanceId, updated)
                    },
                    label = { Text("Display Text") },
                    placeholder = { Text("Nickname, status, or label") },
                    singleLine = false,
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = scheme.onSurface,
                        unfocusedTextColor = scheme.onSurface,
                        cursorColor = accent,
                        focusedBorderColor = accent,
                        unfocusedBorderColor = scheme.outlineVariant,
                        focusedLabelColor = accent,
                        unfocusedLabelColor = scheme.onSurfaceVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("text_name_input_field")
                )
            }
        }

        // Card 2: Combined Badge Mode (Image/Avatar + Text)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = DecorativeCardMidShape,
            color = ExpressiveTheme.colors.cardSurface
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ExpressiveTheme.colors.nestedElementSurface)
                        .clickable {
                            ComplicationDataHub.setTextNameBadgeModeEnabled(
                                instanceId,
                                !config.badgeModeEnabled
                            )
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("text_name_badge_toggle_row"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Combined Badge Mode",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onSurface
                        )
                        Text(
                            text = "Pair a circular image/avatar with your text",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = config.badgeModeEnabled,
                        onCheckedChange = {
                            ComplicationDataHub.setTextNameBadgeModeEnabled(instanceId, it)
                        }
                    )
                }

                if (config.badgeModeEnabled) {
                    val badgeFile = remember(config.badgeImagePath, config.badgeImageVersion) {
                        config.badgeImagePath?.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(ExpressiveTheme.colors.nestedElementSurface)
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (badgeFile != null) {
                                val req = remember(badgeFile.absolutePath, config.badgeImageVersion) {
                                    ImageRequest.Builder(context)
                                        .data(badgeFile)
                                        .memoryCacheKey("${badgeFile.absolutePath}_${config.badgeImageVersion}")
                                        .diskCacheKey("${badgeFile.absolutePath}_${config.badgeImageVersion}")
                                        .crossfade(true)
                                        .build()
                                }
                                AsyncImage(
                                    model = req,
                                    contentDescription = "Selected badge avatar",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        Button(
                            onClick = launchPickBadgeAvatar,
                            shape = DecorativePillShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ExpressiveTheme.colors.buttonPrimary,
                                contentColor = scheme.onPrimary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("text_name_pick_badge_avatar_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.AddPhotoAlternate,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (config.hasBadgeImage) "Change Avatar" else "Pick Avatar",
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (config.hasBadgeImage) {
                            IconButton(
                                onClick = { ComplicationDataHub.clearTextNameBadgeImage(instanceId) },
                                modifier = Modifier.testTag("text_name_clear_badge_avatar_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = "Remove badge avatar",
                                    tint = scheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Card 3: Font Family Selector (Default + 10 Clean Google Fonts + Custom Import)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = DecorativeCardMidShape,
            color = ExpressiveTheme.colors.cardSurface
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
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Font Family",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onSurface
                        )
                        Text(
                            text = "Active: ${config.activeFontDisplayName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Button(
                    onClick = launchImportFont,
                    shape = DecorativePillShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ExpressiveTheme.colors.buttonTertiarySubtle,
                        contentColor = scheme.onTertiaryContainer
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("text_name_import_font_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.UploadFile,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Import Font (.ttf / .otf)",
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (!importErrorMsg.isNullOrBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(scheme.errorContainer)
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("text_name_font_error_banner"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ErrorOutline,
                            contentDescription = null,
                            tint = scheme.onErrorContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = importErrorMsg,
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { ComplicationDataHub.clearCustomFontImportError(instanceId) }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Dismiss error",
                                tint = scheme.onErrorContainer,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // Imported Custom Font(s) Section
                val activeCustomPath = config.customFontPath?.takeIf { it.isNotBlank() }
                val customEntries = remember(importedFonts, activeCustomPath, config.customFontName) {
                    buildList {
                        if (activeCustomPath != null && File(activeCustomPath).exists()) {
                            add(
                                com.example.system.ImportedCustomFontInfo(
                                    path = activeCustomPath,
                                    displayName = config.customFontName?.takeIf { it.isNotBlank() }
                                        ?: File(activeCustomPath).name
                                )
                            )
                        }
                        importedFonts.forEach { info ->
                            if (none { it.path == info.path }) add(info)
                        }
                    }
                }
                if (customEntries.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Imported Fonts",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onSurfaceVariant
                        )
                        customEntries.forEachIndexed { idx, fontInfo ->
                            val isSelected = config.usingCustomFont && config.customFontPath == fontInfo.path
                            val customPreviewFamily = remember(fontInfo.path) {
                                DecorativeComplicationStorage.resolveFontFamily(
                                    TextNameComplicationConfig(
                                        fontId = BundledComplicationFont.CUSTOM_FONT_ID,
                                        customFontPath = fontInfo.path,
                                        customFontName = fontInfo.displayName
                                    )
                                )
                            }
                            val itemShape = expressiveGroupedItemShape(idx, customEntries.size)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(itemShape)
                                    .background(
                                        if (isSelected) accent.copy(alpha = 0.16f)
                                        else ExpressiveTheme.colors.nestedElementSurface
                                    )
                                    .clickable {
                                        ComplicationDataHub.setTextNameCustomFont(
                                            instanceId = instanceId,
                                            fontPath = fontInfo.path,
                                            fontName = fontInfo.displayName
                                        )
                                    }
                                    .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                                    .testTag("text_name_custom_font_row_$idx"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FontDownload,
                                    contentDescription = null,
                                    tint = if (isSelected) accent else scheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = fontInfo.displayName,
                                        fontFamily = customPreviewFamily,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (isSelected) accent else scheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Imported custom font",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = scheme.onSurfaceVariant
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Selected",
                                        tint = accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    IconButton(
                                        onClick = {
                                            ComplicationDataHub.clearTextNameCustomFont(instanceId)
                                            fontListRefreshTick++
                                        },
                                        modifier = Modifier.testTag("text_name_remove_custom_font_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteOutline,
                                            contentDescription = "Remove custom font",
                                            tint = scheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Default + 10 Clean Bundled Google Fonts (previewed in their own real typefaces)
                val bundledFonts = BundledComplicationFont.entries
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    bundledFonts.forEachIndexed { idx, font ->
                        val isSelected = !config.usingCustomFont &&
                            BundledComplicationFont.fromId(config.fontId) == font
                        val previewFamily = remember(font, config.fontWeight) {
                            DecorativeComplicationStorage.resolveBundledFontFamily(font, config.fontWeight)
                        }
                        val itemShape = expressiveGroupedItemShape(idx, bundledFonts.size)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(itemShape)
                                .background(
                                    if (isSelected) accent.copy(alpha = 0.16f)
                                    else ExpressiveTheme.colors.nestedElementSurface
                                )
                                .clickable {
                                    ComplicationDataHub.setTextNameBundledFont(instanceId, font)
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("text_name_font_option_${font.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = font.label,
                                    fontFamily = previewFamily,
                                    fontWeight = DecorativeComplicationStorage.resolveComposeFontWeight(config.fontWeight),
                                    fontSize = 15.sp,
                                    color = if (isSelected) accent else scheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = font.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = scheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Selected font",
                                    tint = accent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Card 4: Typography & Styling (Weight, Size, Alignment, Color, Background)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = DecorativeCardBottomShape,
            color = ExpressiveTheme.colors.cardSurface
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Font Weight",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurface
                )
                ExpressiveSegmentedSelectorRow(
                    options = TextComplicationWeight.entries,
                    selected = config.fontWeight,
                    labelOf = { it.label },
                    onSelect = { ComplicationDataHub.setTextNameFontWeight(instanceId, it) },
                    tagPrefix = "text_name_weight_seg"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Font Size",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onSurface
                    )
                    Text(
                        text = "${config.safeFontSizeSp} sp",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                }
                Slider(
                    value = config.safeFontSizeSp.toFloat(),
                    onValueChange = {
                        ComplicationDataHub.setTextNameFontSizeSp(instanceId, it.roundToInt())
                    },
                    valueRange = TextNameComplicationConfig.MIN_FONT_SIZE_SP.toFloat()..TextNameComplicationConfig.MAX_FONT_SIZE_SP.toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = accent,
                        activeTrackColor = accent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("text_name_font_size_slider")
                )

                Text(
                    text = "Text Alignment",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurface
                )
                ExpressiveSegmentedSelectorRow(
                    options = TextComplicationAlignment.entries,
                    selected = config.alignment,
                    labelOf = { it.label },
                    onSelect = { ComplicationDataHub.setTextNameAlignment(instanceId, it) },
                    tagPrefix = "text_name_align_seg"
                )

                Text(
                    text = "Text Color",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurface
                )
                ExpressiveSegmentedSelectorRow(
                    options = TextComplicationColorMode.entries,
                    selected = config.colorMode,
                    labelOf = { it.label },
                    onSelect = { ComplicationDataHub.setTextNameColorMode(instanceId, it) },
                    tagPrefix = "text_name_color_mode_seg"
                )

                if (config.colorMode == TextComplicationColorMode.CUSTOM) {
                    var showCustomColorPicker by remember(instanceId) { mutableStateOf(false) }

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TILE_STYLER_TEXT_COLOR_SWATCHES.forEachIndexed { idx, (label, argb) ->
                                val isChosen = if (argb == null) {
                                    false
                                } else {
                                    config.customColorArgb == argb
                                }
                                val dotColor = argb?.let { Color(it) } ?: scheme.primary
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isChosen) dotColor.copy(alpha = 0.22f)
                                            else Color.Transparent
                                        )
                                        .clickable {
                                            if (argb == null) {
                                                ComplicationDataHub.setTextNameColorMode(
                                                    instanceId,
                                                    TextComplicationColorMode.DEFAULT_TEXT
                                                )
                                                showCustomColorPicker = false
                                            } else {
                                                ComplicationDataHub.setTextNameCustomColor(instanceId, argb)
                                            }
                                        }
                                        .semantics { contentDescription = "Text color $label" }
                                        .testTag("text_name_color_swatch_$idx"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(dotColor)
                                            .border(
                                                width = if (isChosen) 2.dp else 1.dp,
                                                color = if (isChosen) scheme.onSurface else Color.White.copy(alpha = 0.35f),
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (argb == null) {
                                            Text(
                                                text = "A",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = scheme.onPrimary
                                            )
                                        } else if (isChosen) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = label,
                                                tint = if (isLightTileAccentColor(dotColor)) Color.Black else Color.White,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            val isCustomChosen = TILE_STYLER_TEXT_COLOR_SWATCHES.none { it.second == config.customColorArgb }
                            val customDotColor = if (isCustomChosen) Color(config.customColorArgb) else scheme.primary

                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isCustomChosen) customDotColor.copy(alpha = 0.22f)
                                        else Color.Transparent
                                    )
                                    .clickable {
                                        showCustomColorPicker = !showCustomColorPicker
                                    }
                                    .testTag("text_name_custom_color_picker"),
                                contentAlignment = Alignment.Center
                            ) {
                                val dotBgModifier = if (isCustomChosen) {
                                    Modifier.background(customDotColor)
                                } else {
                                    Modifier.background(
                                        Brush.sweepGradient(
                                            listOf(
                                                Color(0xFFEF4444),
                                                Color(0xFFF59E0B),
                                                Color(0xFF10B981),
                                                Color(0xFF0EA5E9),
                                                Color(0xFF8B5CF6),
                                                Color(0xFFEC4899),
                                                Color(0xFFEF4444)
                                            )
                                        )
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .then(dotBgModifier)
                                        .border(
                                            width = if (isCustomChosen) 2.dp else 1.dp,
                                            color = if (isCustomChosen) scheme.onSurface else Color.White.copy(alpha = 0.35f),
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isCustomChosen) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Custom Text Color",
                                            tint = if (isLightTileAccentColor(customDotColor)) Color.Black else Color.White,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Palette,
                                            contentDescription = "Pick Custom Text Color",
                                            tint = Color.White,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                            }
                        }

                        AnimatedVisibility(visible = showCustomColorPicker) {
                            var pendingColor by remember(showCustomColorPicker, config.customColorArgb) {
                                mutableIntStateOf(config.customColorArgb)
                            }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = ExpressiveTheme.colors.nestedElementSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("text_name_two_tab_color_picker_card")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Custom Text Color",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = scheme.onSurface
                                        )
                                        IconButton(
                                            onClick = { showCustomColorPicker = false },
                                            modifier = Modifier.testTag("text_name_color_picker_close_btn")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Close color picker",
                                                tint = scheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    TwoTabColorPicker(
                                        selectedColor = pendingColor,
                                        onColorSelected = { pendingColor = it },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedButton(
                                            onClick = { showCustomColorPicker = false },
                                            shape = DecorativePillShape,
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("text_name_color_picker_cancel_btn")
                                        ) {
                                            Text("Cancel", fontSize = 12.5.sp)
                                        }
                                        Button(
                                            onClick = {
                                                ComplicationDataHub.setTextNameCustomColor(instanceId, pendingColor)
                                                showCustomColorPicker = false
                                            },
                                            shape = DecorativePillShape,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = ExpressiveTheme.colors.buttonPrimary,
                                                contentColor = scheme.onPrimary
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("text_name_color_picker_confirm_btn")
                                        ) {
                                            Text("Apply", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Text(
                    text = "Background Card",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurface
                )
                ExpressiveSegmentedSelectorRow(
                    options = TextComplicationBackgroundMode.entries,
                    selected = config.backgroundMode,
                    labelOf = { it.label },
                    onSelect = { ComplicationDataHub.setTextNameBackgroundMode(instanceId, it) },
                    tagPrefix = "text_name_bg_seg"
                )
            }
        }

        if (!embeddedInCustomizer) {
            Spacer(modifier = Modifier.height(6.dp))

            Button(
                onClick = onDismiss,
                shape = DecorativePillShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ExpressiveTheme.colors.buttonPrimary,
                    contentColor = scheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("text_name_done_button")
            ) {
                Text(text = "Done", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

private fun expressiveGroupedItemShape(index: Int, count: Int): RoundedCornerShape {
    if (count <= 1) return RoundedCornerShape(16.dp)
    return when (index) {
        0 -> DecorativeCardTopShape
        count - 1 -> DecorativeCardBottomShape
        else -> DecorativeCardMidShape
    }
}
