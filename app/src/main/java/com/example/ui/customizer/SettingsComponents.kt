package com.example.ui.customizer

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Indication
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.util.lerp
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalIsMaterial2Settings
import com.example.ui.theme.rememberExpressivePressProgress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.layout.RowScope
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PanelPreferences
import com.example.ui.customizer.CustomizeCategory

object SettingsTypographyDefaults {
    val TitleDescriptionSpacing: Dp = 1.dp

    val CompactPlatformStyle = PlatformTextStyle(includeFontPadding = false)

    val CompactLineHeightStyle = LineHeightStyle(
        alignment = LineHeightStyle.Alignment.Center,
        trim = LineHeightStyle.Trim.Both
    )

    val CompactTextStyle = TextStyle(
        platformStyle = CompactPlatformStyle,
        lineHeightStyle = CompactLineHeightStyle
    )

    fun compactLineHeight(fontSize: TextUnit): TextUnit {
        val sp = fontSize.value
        return when {
            sp <= 10f -> 13.sp
            sp <= 11.5f -> 14.sp
            sp <= 12f -> 15.sp
            sp <= 13.5f -> 16.sp
            sp <= 14f -> 17.sp
            sp <= 15f -> 18.sp
            sp <= 16f -> 19.sp
            sp <= 17f -> 21.sp
            sp <= 18f -> 22.sp
            sp <= 20f -> 24.sp
            else -> (sp + 3f).sp
        }
    }

    fun textStyle(
        fontSize: TextUnit,
        lineHeight: TextUnit = compactLineHeight(fontSize),
        letterSpacing: TextUnit = TextUnit.Unspecified
    ): TextStyle = TextStyle(
        lineHeight = lineHeight,
        letterSpacing = letterSpacing,
        platformStyle = CompactPlatformStyle,
        lineHeightStyle = CompactLineHeightStyle
    )
}

@Composable
fun SettingsTitleDescription(
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    titleFontSize: TextUnit = 14.sp,
    titleFontWeight: FontWeight = FontWeight.Bold,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    titleMaxLines: Int = Int.MAX_VALUE,
    titleOverflow: TextOverflow = TextOverflow.Clip,
    descriptionFontSize: TextUnit = 11.sp,
    descriptionFontWeight: FontWeight = FontWeight.Normal,
    descriptionColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    descriptionMaxLines: Int = Int.MAX_VALUE,
    descriptionOverflow: TextOverflow = TextOverflow.Clip,
    verticalSpacing: Dp = SettingsTypographyDefaults.TitleDescriptionSpacing,
    titleTrailingContent: (@Composable RowScope.() -> Unit)? = null
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(verticalSpacing)
    ) {
        if (titleTrailingContent != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = title,
                    fontSize = titleFontSize,
                    fontWeight = titleFontWeight,
                    lineHeight = SettingsTypographyDefaults.compactLineHeight(titleFontSize),
                    maxLines = titleMaxLines,
                    overflow = titleOverflow,
                    style = SettingsTypographyDefaults.CompactTextStyle,
                    color = titleColor,
                    modifier = Modifier.weight(1f, fill = false)
                )
                titleTrailingContent()
            }
        } else {
            Text(
                text = title,
                fontSize = titleFontSize,
                fontWeight = titleFontWeight,
                lineHeight = SettingsTypographyDefaults.compactLineHeight(titleFontSize),
                maxLines = titleMaxLines,
                overflow = titleOverflow,
                style = SettingsTypographyDefaults.CompactTextStyle,
                color = titleColor
            )
        }
        Text(
            text = description,
            fontSize = descriptionFontSize,
            fontWeight = descriptionFontWeight,
            lineHeight = SettingsTypographyDefaults.compactLineHeight(descriptionFontSize),
            maxLines = descriptionMaxLines,
            overflow = descriptionOverflow,
            style = SettingsTypographyDefaults.CompactTextStyle,
            color = descriptionColor
        )
    }
}

val LocalPinnableCardId = staticCompositionLocalOf<String?> { null }
val LocalPinnableCategory = staticCompositionLocalOf<CustomizeCategory?> { null }
val LocalPinnableCardTitle = staticCompositionLocalOf<String?> { null }
val LocalPinnableCardOnLongClick = staticCompositionLocalOf<(() -> Unit)?> { null }

/**
 * Dedicated Card Composable for Settings Sections in ui/customizer.
 *
 * Requirements:
 * - Container color is pure white (Color.White) in light theme (!isSystemInDarkTheme()).
 * - Container color is default surface (MaterialTheme.colorScheme.surface) in dark theme.
 * - By holding (long-pressing) any option card, a drop-down menu appears with a "Pin" (or "Unpin") button.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SettingsCard(
    modifier: Modifier = Modifier,
    shape: Shape = CustomizeCardShapes.SingleCard,
    colors: CardColors = CardDefaults.cardColors(
        containerColor = com.example.ui.theme.getSettingsCardBackgroundColor(LocalIsDarkTheme.current)
    ),
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    feature: FavoriteFeature? = null,
    featureId: String? = feature?.id,
    featureTitle: String? = feature?.title,
    canPin: Boolean = true,
    fillHeight: Boolean = false,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    content: @Composable ColumnScope.() -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val isMaterial2 = LocalIsMaterial2Settings.current
    val isDark = LocalIsDarkTheme.current
    var showDropdown by remember { mutableStateOf(false) }

    val localCardId = LocalPinnableCardId.current
    val localLongClick = LocalPinnableCardOnLongClick.current
    val hasStableId = featureId != null || localCardId != null || feature != null || featureTitle != null
    val effectiveCanPin = canPin && hasStableId

    val resolvedId = featureId ?: localCardId ?: feature?.id ?: featureTitle?.let { title ->
        FavoriteFeature.entries.firstOrNull { it.title.equals(title, ignoreCase = true) }?.id
            ?: ("feature_" + title.lowercase().replace("[^a-z0-9]+".toRegex(), "_").trim('_'))
    } ?: rememberSaveable { "option_" + java.util.UUID.randomUUID().toString().take(8) }

    val effectiveFeatureId = resolvedId

    val pinnedIds by PanelPreferences.pinnedFeatures.collectAsState()
    val isPinned = pinnedIds.contains(effectiveFeatureId)

    val cardLongClickHandler: (() -> Unit)? = remember(localLongClick, effectiveCanPin, onLongClick) {
        if (localLongClick != null) {
            localLongClick
        } else if (effectiveCanPin) {
            {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onLongClick?.invoke()
                showDropdown = true
            }
        } else if (onLongClick != null) {
            {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onLongClick.invoke()
            }
        } else {
            null
        }
    }

    val isCardInteractive = onClick != null || cardLongClickHandler != null
    val pressProgress = if (isCardInteractive && !isMaterial2) rememberExpressivePressProgress(interactionSource) else 0f
    val pressScale = if (isCardInteractive && !isMaterial2) lerp(1f, 0.97f, pressProgress).coerceIn(0.90f, 1.05f) else 1f
    val effectiveShape = if (isMaterial2) androidx.compose.ui.graphics.RectangleShape else shape
    val effectiveColors = if (isMaterial2) {
        CardDefaults.cardColors(
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onSurface
        )
    } else {
        colors
    }
    val cardElevation = CardDefaults.cardElevation(defaultElevation = 0.dp)

    Box(
        modifier = modifier.then(
            if (!isMaterial2) {
                Modifier.graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                }
            } else {
                Modifier
            }
        ),
        propagateMinConstraints = fillHeight
    ) {
        Card(
            modifier = (if (fillHeight) Modifier.fillMaxSize() else Modifier.fillMaxWidth())
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = LocalIndication.current,
                    onClick = { onClick?.invoke() },
                    onLongClick = cardLongClickHandler
                ),
            shape = effectiveShape,
            colors = effectiveColors,
            elevation = cardElevation,
            border = null
        ) {
            CompositionLocalProvider(
                LocalTextStyle provides LocalTextStyle.current.copy(
                    platformStyle = SettingsTypographyDefaults.CompactPlatformStyle,
                    lineHeightStyle = SettingsTypographyDefaults.CompactLineHeightStyle
                ),
                LocalPinnableCardOnLongClick provides (cardLongClickHandler ?: localLongClick)
            ) {
                content()
            }
        }

        if (isMaterial2 && !fillHeight) {
            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }

        val hiddenIds by PanelPreferences.hiddenFeatures.collectAsState()
        val isHidden = hiddenIds.contains(effectiveFeatureId)

        if (effectiveCanPin && localLongClick == null) {
            DropdownMenu(
                expanded = showDropdown,
                onDismissRequest = { showDropdown = false },
                modifier = Modifier.testTag("dropdown_menu_$effectiveFeatureId")
            ) {
                FeatureDropdownMenuItems(
                    featureId = effectiveFeatureId,
                    displayTitle = HiddenFeatureCatalog.resolveTitle(effectiveFeatureId, featureTitle),
                    isPinned = isPinned,
                    isHidden = isHidden,
                    onPinClick = {
                        showDropdown = false
                        val isNowPinned = PanelPreferences.toggleFeaturePinned(context, effectiveFeatureId)
                        val title = HiddenFeatureCatalog.resolveTitle(effectiveFeatureId, featureTitle)
                        val msg = if (isNowPinned) "$title moved to top (Pinned)" else "$title unpinned"
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    },
                    onHideClick = {
                        showDropdown = false
                        val isNowHidden = PanelPreferences.toggleFeatureHidden(context, effectiveFeatureId)
                        val title = HiddenFeatureCatalog.resolveTitle(effectiveFeatureId, featureTitle)
                        val msg = if (isNowHidden) "$title hidden" else "$title shown"
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Modifier.pinnableClickable(
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    indication: Indication? = null,
    onClick: () -> Unit
): Modifier {
    if (!enabled) return this
    val onLongClick = LocalPinnableCardOnLongClick.current
    return if (interactionSource != null) {
        this.combinedClickable(
            interactionSource = interactionSource,
            indication = indication,
            onLongClick = onLongClick,
            onClick = onClick
        )
    } else {
        this.combinedClickable(
            onLongClick = onLongClick,
            onClick = onClick
        )
    }
}

@Composable
fun settingsChipColors(
    containerColor: Color = Color.Transparent,
    labelColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    selectedContainerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    selectedLabelColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
): SelectableChipColors {
    return FilterChipDefaults.filterChipColors(
        containerColor = containerColor,
        labelColor = labelColor,
        selectedContainerColor = selectedContainerColor,
        selectedLabelColor = selectedLabelColor
    )
}

/**
 * ListSubheader component for sorting and organizing features into sub-sections.
 */
@Composable
fun ListSubheader(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    color: Color = MaterialTheme.colorScheme.primary,
    isCollapsible: Boolean = false,
    isExpanded: Boolean = true,
    onToggleExpand: (() -> Unit)? = null
) {
    val isMaterial2 = LocalIsMaterial2Settings.current
    val collapseExpandSubheaders by PanelPreferences.collapseExpandSubheaders.collectAsState()
    val showExpandControls = (isCollapsible || collapseExpandSubheaders) && onToggleExpand != null

    val tag = "toggle_subheader_" + text.lowercase()
        .replace("&", "")
        .replace(",", "")
        .trim()
        .replace("\\s+".toRegex(), "_")

    Column(modifier = modifier.fillMaxWidth()) {
        if (isMaterial2) {
            HorizontalDivider(
                thickness = 0.75.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (showExpandControls) {
                        Modifier
                            .clip(RoundedCornerShape(if (isMaterial2) 4.dp else 8.dp))
                            .clickable(onClick = { onToggleExpand() })
                    } else Modifier
                )
                .padding(
                    start = if (isMaterial2) 16.dp else 12.dp,
                    end = if (isMaterial2) 16.dp else 12.dp,
                    top = if (isMaterial2) 14.dp else 14.dp,
                    bottom = if (isMaterial2) 4.dp else 4.dp
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f, fill = false)
            ) {
                if (icon != null && !isMaterial2) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = color,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = if (isMaterial2) text else text.uppercase(),
                    fontSize = if (isMaterial2) 14.sp else 11.sp,
                    fontWeight = if (isMaterial2) FontWeight.Medium else FontWeight.Bold,
                    letterSpacing = if (isMaterial2) 0.1.sp else 1.1.sp,
                    lineHeight = SettingsTypographyDefaults.compactLineHeight(if (isMaterial2) 14.sp else 11.sp),
                    color = color,
                    style = SettingsTypographyDefaults.CompactTextStyle
                )
            }

            if (showExpandControls) {
                val chevronRotation by animateFloatAsState(
                    targetValue = if (isExpanded) 180f else 0f,
                    animationSpec = ExpressiveMotion.spatialFast(),
                    label = "subheader_chevron_$text"
                )
                com.example.ui.theme.ExpressiveIconButton(
                    onClick = { onToggleExpand() },
                    modifier = Modifier
                        .size(28.dp)
                        .testTag(tag)
                ) {
                    Icon(
                        imageVector = Icons.Default.ExpandMore,
                        contentDescription = if (isExpanded) "Collapse $text" else "Expand $text",
                        tint = color,
                        modifier = Modifier
                            .size(20.dp)
                            .graphicsLayer { rotationZ = chevronRotation }
                    )
                }
            }
        }
    }
}

/**
 * Wraps a ListSubheader and its child cards with collapsible AnimatedVisibility
 * controlled by PanelPreferences.collapseExpandSubheaders.
 */
@Composable
fun CollapsibleSubheaderSection(
    title: String,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    defaultExpanded: Boolean = true,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    val isMaterial2 = LocalIsMaterial2Settings.current
    val spacing = if (isMaterial2) 0.dp else CustomizeCardShapes.CardSpacing
    val collapseExpandSubheaders by PanelPreferences.collapseExpandSubheaders.collectAsState()
    var isExpanded by rememberSaveable(title) { mutableStateOf(defaultExpanded) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing)
    ) {
        ListSubheader(
            text = title,
            icon = icon,
            color = color,
            isCollapsible = collapseExpandSubheaders,
            isExpanded = isExpanded,
            onToggleExpand = { isExpanded = !isExpanded }
        )

        AnimatedVisibility(
            visible = !collapseExpandSubheaders || isExpanded,
            enter = expandVertically(animationSpec = ExpressiveMotion.spatialDefault()) + fadeIn(animationSpec = ExpressiveMotion.effectsDefault()),
            exit = shrinkVertically(animationSpec = ExpressiveMotion.spatialDefault()) + fadeOut(animationSpec = ExpressiveMotion.effectsFast())
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(spacing),
                content = content
            )
        }
    }
}
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PinnableCardWrapper(
    cardId: String,
    category: CustomizeCategory,
    cardTitle: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var showDropdown by remember { mutableStateOf(false) }

    val pinnedIds by PinnedCardsManager.getPinnedCardIds(category, context).collectAsState()
    val isPinned = pinnedIds.contains(cardId)

    val triggerLongPress: () -> Unit = {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        showDropdown = true
    }

    val hiddenIds by PinnedCardsManager.getHiddenCardIds().collectAsState()
    val isHidden = hiddenIds.contains(cardId)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(cardId) {
                detectTapGestures(
                    onLongPress = {
                        triggerLongPress()
                    }
                )
            }
    ) {
        CompositionLocalProvider(
            LocalPinnableCardId provides cardId,
            LocalPinnableCategory provides category,
            LocalPinnableCardTitle provides cardTitle,
            LocalPinnableCardOnLongClick provides triggerLongPress
        ) {
            content()
        }

        DropdownMenu(
            expanded = showDropdown,
            onDismissRequest = { showDropdown = false },
            modifier = Modifier.testTag("dropdown_menu_$cardId")
        ) {
            val displayTitle = HiddenFeatureCatalog.resolveTitle(cardId, cardTitle)
            FeatureDropdownMenuItems(
                featureId = cardId,
                displayTitle = displayTitle,
                isPinned = isPinned,
                isHidden = isHidden,
                onPinClick = {
                    showDropdown = false
                    val isNowPinned = PinnedCardsManager.togglePin(cardId, category, context)
                    val msg = if (isNowPinned) "$displayTitle moved to top (Pinned)" else "$displayTitle unpinned"
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                },
                onHideClick = {
                    showDropdown = false
                    val isNowHidden = PinnedCardsManager.toggleHide(cardId, context)
                    val msg = if (isNowHidden) "$displayTitle hidden" else "$displayTitle shown"
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            )
        }
    }
}

@Composable
private fun FeatureDropdownMenuItems(
    featureId: String,
    displayTitle: String,
    isPinned: Boolean,
    isHidden: Boolean,
    onPinClick: () -> Unit,
    onHideClick: () -> Unit
) {
    DropdownMenuItem(
        text = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (isPinned) "Unpin" else "Pin",
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp
                )
                if (isPinned) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "PINNED",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }
            }
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Default.PushPin,
                contentDescription = if (isPinned) "Unpin" else "Pin",
                tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        },
        onClick = onPinClick,
        modifier = Modifier.testTag("dropdown_pin_button")
    )

    DropdownMenuItem(
        text = {
            Text(
                text = if (isHidden) "Unhide" else "Hide",
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp
            )
        },
        leadingIcon = {
            Icon(
                imageVector = if (isHidden) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                contentDescription = if (isHidden) "Unhide $displayTitle" else "Hide $displayTitle",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        },
        onClick = onHideClick,
        modifier = Modifier.testTag("dropdown_hide_button")
    )
}

