package com.example.ui.tile

import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.model.ClipboardHistoryEntry
import com.example.model.ClipboardSnippetComplicationConfig
import com.example.model.ClipboardSnippetIcon
import com.example.system.ComplicationDataHub
import com.example.system.ComplicationSnapshot
import com.example.ui.overlay.ClipboardSnippetComplicationCard
import com.example.ui.theme.ExpressiveTheme

private val SnippetCardTopShape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
private val SnippetCardMidShape = RoundedCornerShape(4.dp)
private val SnippetCardBottomShape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 16.dp, bottomEnd = 16.dp)
private val SnippetPillShape = RoundedCornerShape(percent = 50)

private val CLIPBOARD_ACCENT_SWATCHES: List<Pair<String, Int>> = listOf(
    "Iris" to 0xFF6750A4.toInt(),
    "Ocean" to 0xFF00639B.toInt(),
    "Teal" to 0xFF006A60.toInt(),
    "Emerald" to 0xFF2E7D32.toInt(),
    "Amber" to 0xFFEF6C00.toInt(),
    "Coral" to 0xFFD84315.toInt(),
    "Rose" to 0xFFC2185B.toInt(),
    "Sky" to 0xFF0288D1.toInt()
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ClipboardSnippetMicroContent(
    instanceId: String,
    snapshot: ComplicationSnapshot,
    onDismiss: () -> Unit,
    embeddedInCustomizer: Boolean = false
) {
    val context = LocalContext.current
    val config = snapshot.clipboardSnippetFor(instanceId)
    val history = snapshot.clipboardHistory
    val copiedIds by ComplicationDataHub.clipboardCopiedIds.collectAsState()
    val isCopied = instanceId in copiedIds

    LaunchedEffect(instanceId) {
        ComplicationDataHub.captureSystemClipboard(context)
    }

    var titleText by remember(instanceId) { mutableStateOf(config.title) }
    var draftClipText by remember(instanceId) { mutableStateOf("") }
    var captureFeedback by remember(instanceId) { mutableStateOf<String?>(null) }

    val orderedHistory = remember(history) {
        history.sortedWith(
            compareByDescending<ClipboardHistoryEntry> { it.isPinned }
                .thenByDescending { it.copiedAtMs }
        )
    }
    val latestEntry = orderedHistory.firstOrNull()
    val hasUnpinned = remember(history) { history.any { !it.isPinned } }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = ExpressiveTheme.colors.nestedElementSurface,
        unfocusedContainerColor = ExpressiveTheme.colors.nestedElementSurface,
        focusedBorderColor = ExpressiveTheme.colors.buttonPrimary,
        unfocusedBorderColor = Color.Transparent
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("clipboard_snippet_micro_content_$instanceId"),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // 1. Live Preview + Capture / Add Card
        Surface(
            shape = SnippetCardTopShape,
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
                        text = "Clipboard",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${orderedHistory.size} saved",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(ExpressiveTheme.colors.nestedElementSurface)
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    ClipboardSnippetComplicationCard(
                        tileId = instanceId,
                        config = config,
                        history = orderedHistory,
                        isCopied = isCopied,
                        cornerDp = 22f,
                        accentColor = ExpressiveTheme.colors.buttonPrimary,
                        inactiveTrackColor = ExpressiveTheme.colors.cardSurface,
                        isInteractive = true,
                        showInsideLabel = true,
                        onCopyText = { text, isSensitive ->
                            ComplicationDataHub.copyClipboardHistoryText(
                                context = context,
                                text = text,
                                instanceId = instanceId,
                                isSensitive = isSensitive
                            )
                        },
                        onCardClick = {
                            if (latestEntry != null) {
                                ComplicationDataHub.copyClipboardHistoryText(
                                    context = context,
                                    text = latestEntry.text,
                                    instanceId = instanceId,
                                    isSensitive = latestEntry.isSensitive
                                )
                            } else {
                                ComplicationDataHub.copyClipboardSnippet(context, instanceId)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(74.dp)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = {
                            val captured = ComplicationDataHub.captureSystemClipboard(context)
                            captureFeedback = if (captured) {
                                "Saved from clipboard"
                            } else {
                                val cm = runCatching {
                                    context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                }.getOrNull()
                                val hasText = cm?.primaryClip?.itemCount ?: 0 > 0
                                if (hasText) "Already in history" else "System clipboard empty"
                            }
                        },
                        shape = SnippetPillShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ExpressiveTheme.colors.buttonTertiarySubtle,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("clipboard_capture_system_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentPaste,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Save Clipboard",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (hasUnpinned) {
                        Button(
                            onClick = {
                                ComplicationDataHub.clearClipboardHistory(keepPinned = true)
                                captureFeedback = "Cleared unpinned items"
                            },
                            shape = SnippetPillShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ExpressiveTheme.colors.nestedElementSurface,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("clipboard_clear_unpinned_btn")
                        ) {
                            Text(
                                text = "Clear Unpinned",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                }

                if (captureFeedback != null) {
                    Text(
                        text = captureFeedback.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = ExpressiveTheme.colors.buttonPrimary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = draftClipText,
                        onValueChange = { next ->
                            draftClipText = next.take(ClipboardHistoryEntry.MAX_ENTRY_LENGTH)
                        },
                        label = { Text("Add Text to Clipboard") },
                        placeholder = { Text("Paste or type text to save...") },
                        minLines = 1,
                        maxLines = 3,
                        shape = RoundedCornerShape(12.dp),
                        colors = fieldColors,
                        trailingIcon = if (draftClipText.isNotEmpty()) {
                            {
                                IconButton(
                                    onClick = { draftClipText = "" },
                                    modifier = Modifier.testTag("clipboard_draft_clear_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Clear draft text",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        } else null,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("clipboard_add_entry_input")
                    )

                    Button(
                        onClick = {
                            val trimmed = draftClipText
                            if (trimmed.isNotBlank()) {
                                ComplicationDataHub.recordClipboardText(text = trimmed)
                                draftClipText = ""
                                captureFeedback = "Saved to history"
                            }
                        },
                        enabled = draftClipText.isNotBlank(),
                        shape = SnippetPillShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ExpressiveTheme.colors.buttonPrimary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("clipboard_add_entry_save_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Save text",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Save",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // 2. Saved Copied Texts History List
        Surface(
            shape = SnippetCardMidShape,
            color = ExpressiveTheme.colors.cardSurface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Saved Copied Texts",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Tap item to copy",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (orderedHistory.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ExpressiveTheme.colors.nestedElementSurface)
                            .padding(horizontal = 14.dp, vertical = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No copied texts saved yet. Copy anything on your device or save a snippet above.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    orderedHistory.forEach { entry ->
                        val maskText = config.maskPreview || entry.isSensitive
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(ExpressiveTheme.colors.nestedElementSurface)
                                .clickable {
                                    ComplicationDataHub.copyClipboardHistoryText(
                                        context = context,
                                        text = entry.text,
                                        instanceId = instanceId,
                                        isSensitive = entry.isSensitive
                                    )
                                }
                                .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)
                                .testTag("clipboard_history_item_${entry.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(vertical = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = if (maskText) "••••••••" else entry.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (entry.isPinned || entry.isSensitive) {
                                    Text(
                                        text = buildList {
                                            if (entry.isPinned) add("Pinned")
                                            if (entry.isSensitive) add("Sensitive")
                                        }.joinToString(" • "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ExpressiveTheme.colors.buttonPrimary
                                    )
                                }
                            }

                            IconButton(
                                onClick = {
                                    ComplicationDataHub.toggleClipboardHistoryPin(entry.id)
                                },
                                modifier = Modifier.testTag("clipboard_pin_${entry.id}")
                            ) {
                                Icon(
                                    imageVector = if (entry.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                    contentDescription = if (entry.isPinned) "Unpin clip" else "Pin clip",
                                    tint = if (entry.isPinned) ExpressiveTheme.colors.buttonPrimary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            IconButton(
                                onClick = {
                                    ComplicationDataHub.deleteClipboardHistoryEntry(entry.id)
                                },
                                modifier = Modifier.testTag("clipboard_delete_${entry.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = "Delete clip",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Tile Label & Privacy Settings
        Surface(
            shape = SnippetCardMidShape,
            color = ExpressiveTheme.colors.cardSurface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Tile Label & Privacy",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                OutlinedTextField(
                    value = titleText,
                    onValueChange = { next ->
                        val capped = next.take(ClipboardSnippetComplicationConfig.MAX_TITLE_LENGTH)
                        titleText = capped
                        ComplicationDataHub.setClipboardSnippetTitle(instanceId, capped)
                    },
                    label = { Text("Display Title") },
                    placeholder = { Text("Clipboard") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("clipboard_snippet_title_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ExpressiveTheme.colors.nestedElementSurface)
                        .clickable {
                            ComplicationDataHub.setClipboardSnippetMaskPreview(instanceId, !config.maskPreview)
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.VisibilityOff,
                            contentDescription = null,
                            tint = ExpressiveTheme.colors.buttonPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "Mask preview on tile",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Hides saved clipboard text in Quick Settings",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = config.maskPreview,
                        onCheckedChange = { enabled ->
                            ComplicationDataHub.setClipboardSnippetMaskPreview(instanceId, enabled)
                        },
                        modifier = Modifier.testTag("clipboard_snippet_mask_toggle")
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ExpressiveTheme.colors.nestedElementSurface)
                        .clickable {
                            ComplicationDataHub.setClipboardSnippetShowToast(instanceId, !config.showToastOnCopy)
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Show toast when copied",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Display a brief confirmation alongside tile checkmark",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = config.showToastOnCopy,
                        onCheckedChange = { enabled ->
                            ComplicationDataHub.setClipboardSnippetShowToast(instanceId, enabled)
                        },
                        modifier = Modifier.testTag("clipboard_snippet_toast_toggle")
                    )
                }
            }
        }

        // 4. Icon Selector
        Surface(
            shape = SnippetCardMidShape,
            color = ExpressiveTheme.colors.cardSurface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Tile Icon",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ClipboardSnippetIcon.entries.forEach { iconOption ->
                        val selected = config.resolvedIcon == iconOption
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(
                                    if (selected) ExpressiveTheme.colors.buttonPrimary
                                    else ExpressiveTheme.colors.nestedElementSurface
                                )
                                .clickable {
                                    ComplicationDataHub.setClipboardSnippetIcon(instanceId, iconOption.id)
                                }
                                .semantics { contentDescription = "Icon ${iconOption.label}" }
                                .testTag("clipboard_snippet_icon_${iconOption.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = QsTileIconHelper.clipboardSnippetIconVector(iconOption),
                                contentDescription = iconOption.label,
                                tint = if (selected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }
            }
        }

        // 5. Accent Color Selector
        Surface(
            shape = SnippetCardBottomShape,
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
                        text = "Accent Color",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val isDefaultMonet = config.customAccentColorArgb == null
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 36.dp)
                            .clip(SnippetPillShape)
                            .background(
                                if (isDefaultMonet) ExpressiveTheme.colors.buttonPrimary
                                else ExpressiveTheme.colors.nestedElementSurface
                            )
                            .clickable {
                                ComplicationDataHub.setClipboardSnippetAccentColor(instanceId, null)
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                            .testTag("clipboard_snippet_accent_default"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Monet Auto",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isDefaultMonet) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CLIPBOARD_ACCENT_SWATCHES.forEachIndexed { idx, (name, argb) ->
                        val selected = config.customAccentColorArgb == argb
                        val swatchColor = Color(argb)
                        val checkTint = if (swatchColor.luminance() > 0.55f) Color.Black else Color.White
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(ExpressiveTheme.colors.nestedElementSurface)
                                .clickable {
                                    ComplicationDataHub.setClipboardSnippetAccentColor(instanceId, argb)
                                }
                                .semantics { contentDescription = "Accent $name" }
                                .testTag("clipboard_snippet_accent_$idx"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                                    .then(
                                        if (selected) Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                        else Modifier
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Selected $name",
                                        tint = checkTint,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // 6. Action Buttons Row (Standalone Pill Shapes)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    if (latestEntry != null) {
                        ComplicationDataHub.copyClipboardHistoryText(
                            context = context,
                            text = latestEntry.text,
                            instanceId = instanceId,
                            isSensitive = latestEntry.isSensitive
                        )
                    } else {
                        ComplicationDataHub.copyClipboardSnippet(context, instanceId)
                    }
                },
                enabled = latestEntry != null || config.hasSnippet,
                shape = SnippetPillShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ExpressiveTheme.colors.buttonTertiarySubtle,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("clipboard_snippet_test_copy_btn")
            ) {
                Icon(
                    imageVector = if (isCopied) Icons.Default.Check else Icons.Default.ContentCopy,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isCopied) "Copied!" else "Copy Latest",
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (!embeddedInCustomizer) {
                Button(
                    onClick = onDismiss,
                    shape = SnippetPillShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ExpressiveTheme.colors.buttonPrimary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("clipboard_snippet_done_btn")
                ) {
                    Text(
                        text = "Done",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
