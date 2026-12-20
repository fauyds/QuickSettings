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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.VisibilityOff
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    val copiedIds by ComplicationDataHub.clipboardCopiedIds.collectAsState()
    val isCopied = instanceId in copiedIds

    var titleText by remember(instanceId) { mutableStateOf(config.title) }
    var snippetText by remember(instanceId) { mutableStateOf(config.snippetText) }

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
        // 1. Live Preview Card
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
                        text = "Live Tile Preview",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Tap preview to test copy",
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
                        isCopied = isCopied,
                        cornerDp = 22f,
                        accentColor = ExpressiveTheme.colors.buttonPrimary,
                        inactiveTrackColor = ExpressiveTheme.colors.cardSurface,
                        isInteractive = true,
                        showInsideLabel = true,
                        onCardClick = {
                            ComplicationDataHub.copyClipboardSnippet(context, instanceId)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(74.dp)
                    )
                }
            }
        }

        // 2. Title & Multi-line Snippet Text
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
                    text = "Label & Snippet",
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
                    placeholder = { Text("e.g. Work Email, Home Address") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("clipboard_snippet_title_input")
                )

                OutlinedTextField(
                    value = snippetText,
                    onValueChange = { next ->
                        val capped = next.take(ClipboardSnippetComplicationConfig.MAX_SNIPPET_LENGTH)
                        snippetText = capped
                        ComplicationDataHub.setClipboardSnippetText(instanceId, capped)
                    },
                    label = { Text("Snippet Text to Copy") },
                    placeholder = { Text("Email, address, promo code, or quick reply...") },
                    minLines = 3,
                    maxLines = 6,
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                    trailingIcon = if (snippetText.isNotEmpty()) {
                        {
                            IconButton(
                                onClick = {
                                    snippetText = ""
                                    ComplicationDataHub.setClipboardSnippetText(instanceId, "")
                                },
                                modifier = Modifier.testTag("clipboard_snippet_clear_text_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Clear snippet text",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    } else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("clipboard_snippet_text_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Text(
                        text = "${snippetText.length} / ${ClipboardSnippetComplicationConfig.MAX_SNIPPET_LENGTH}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 3. Privacy Masking & Copy Feedback Toggles
        Surface(
            shape = SnippetCardMidShape,
            color = ExpressiveTheme.colors.cardSurface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Privacy & Feedback",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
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
                                text = "Hides snippet text in Quick Settings",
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
                onClick = { ComplicationDataHub.copyClipboardSnippet(context, instanceId) },
                enabled = config.hasSnippet,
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
                    text = if (isCopied) "Copied!" else "Copy Now",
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
