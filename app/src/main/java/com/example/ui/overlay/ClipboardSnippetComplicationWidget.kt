package com.example.ui.overlay

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ClipboardHistoryEntry
import com.example.model.ClipboardSnippetComplicationConfig
import com.example.model.LargeTileCustomStyle
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.tile.QsTileIconHelper

@Composable
fun ClipboardSnippetComplicationCard(
    tileId: String,
    config: ClipboardSnippetComplicationConfig,
    history: List<ClipboardHistoryEntry> = emptyList(),
    isCopied: Boolean,
    cornerDp: Float,
    accentColor: Color,
    inactiveTrackColor: Color,
    isInteractive: Boolean,
    showInsideLabel: Boolean = true,
    largeTileStyle: LargeTileCustomStyle? = null,
    isExtraLarge: Boolean = false,
    onCopyText: (String, Boolean) -> Unit = { _, _ -> },
    onCardClick: () -> Unit = {},
    onLongClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val compElements = remember(largeTileStyle) {
        resolveComplicationElementsConfig(largeTileStyle, null)
    }
    val s = compElements.innerScale
    val showTitleEff = showInsideLabel && compElements.showTitle
    val showValueEff = compElements.showValue

    val customAccent = remember(config.customAccentColorArgb) {
        config.customAccentColorArgb?.let { Color(it) }
    }
    val effectiveAccent = customAccent ?: accentColor

    val effectiveEntries = remember(history, config.snippetText, config.maskPreview) {
        if (history.isNotEmpty()) {
            history
        } else if (config.snippetText.isNotBlank()) {
            listOf(
                ClipboardHistoryEntry(
                    id = "fallback_snippet",
                    text = config.snippetText,
                    copiedAtMs = 0L,
                    isPinned = false,
                    isSensitive = config.maskPreview
                )
            )
        } else {
            emptyList()
        }
    }
    val latestEntry = effectiveEntries.firstOrNull()
    val hasAnyClips = effectiveEntries.isNotEmpty()
    val savedCountLabel = "${effectiveEntries.size} saved"

    val palette = rememberComplicationWidgetPalette(
        accentColor = effectiveAccent,
        inactiveTrackColor = inactiveTrackColor,
        largeTileStyle = largeTileStyle,
        isDark = isDark,
        isActive = isCopied || hasAnyClips,
        semanticAccentOverride = customAccent
    )

    val badgeBg by animateColorAsState(
        targetValue = if (isCopied) palette.primaryFill else palette.iconContainerBg,
        animationSpec = tween(durationMillis = 200),
        label = "clipboardBadgeBg"
    )
    val badgeIconTint by animateColorAsState(
        targetValue = if (isCopied) palette.onFillColor else palette.primaryFill,
        animationSpec = tween(durationMillis = 200),
        label = "clipboardBadgeTint"
    )
    val titleColor by animateColorAsState(
        targetValue = if (isCopied) palette.primaryFill else palette.titleColor,
        animationSpec = tween(durationMillis = 200),
        label = "clipboardTitleColor"
    )

    val baseIcon = remember(config.iconId) {
        QsTileIconHelper.clipboardSnippetIconVector(config.resolvedIcon)
    }
    val semanticText = when {
        isCopied -> "${config.resolvedTitle}, Copied!"
        config.maskPreview && hasAnyClips -> "${config.resolvedTitle}, $savedCountLabel, masked"
        hasAnyClips -> "${config.resolvedTitle}, $savedCountLabel, tap to open clipboard"
        else -> "${config.resolvedTitle}, empty clipboard"
    }

    ComplicationWidgetCardSurface(
        palette = palette,
        cornerDp = cornerDp,
        isInteractive = isInteractive,
        semanticDescription = semanticText,
        tag = "clipboard_snippet_complication_$tileId",
        onClick = onCardClick,
        onLongClick = onLongClick,
        modifier = modifier
    ) {
        val isSquareCompact = maxWidth < 116.dp && maxHeight < 116.dp
        val isHorizontal = maxWidth >= 116.dp && maxHeight < 116.dp
        val isVertical = maxWidth < 116.dp && maxHeight >= 116.dp
        val extraLargeEff = isExtraLarge || maxWidth >= 230.dp || maxHeight >= 230.dp

        when {
            isSquareCompact -> {
                val tight = maxHeight < 74.dp || maxWidth < 74.dp
                val badgeSize = (if (tight) 34f else 38f * s).coerceIn(28f, 46f).dp
                val iconSize = (if (tight) 18f else 20f * s).coerceIn(15f, 26f).dp

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    if (compElements.showIcon) {
                        ClipboardAnimatedIconBadge(
                            isCopied = isCopied,
                            baseIcon = baseIcon,
                            badgeBg = if (compElements.showSecondaryMeta || isCopied) badgeBg else Color.Transparent,
                            iconTint = badgeIconTint,
                            badgeSize = badgeSize,
                            iconSize = iconSize,
                            tileId = tileId
                        )
                    }
                    if (showTitleEff && (!tight || isCopied)) {
                        Spacer(modifier = Modifier.height(if (tight) 2.dp else 4.dp))
                        ClipboardAnimatedTitle(
                            isCopied = isCopied,
                            title = config.resolvedTitle,
                            color = titleColor,
                            fontSizeSp = (if (tight) 10f else 11.5f * s).coerceIn(9.5f, 14f),
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    }
                }
            }

            isHorizontal -> {
                val compact = maxHeight < 70.dp
                val showTrailingIndicator = maxWidth >= 164.dp && compElements.showSecondaryMeta && latestEntry != null
                val badgeSize = (if (compact) 30f else 36f * s).coerceIn(26f, 44f).dp
                val iconSize = (if (compact) 16f else 19f * s).coerceIn(14f, 24f).dp

                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = if (compact) 10.dp else 12.dp, vertical = if (compact) 6.dp else 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (compElements.showIcon) {
                        ClipboardAnimatedIconBadge(
                            isCopied = isCopied,
                            baseIcon = baseIcon,
                            badgeBg = if (compElements.showSecondaryMeta || isCopied) badgeBg else Color.Transparent,
                            iconTint = badgeIconTint,
                            badgeSize = badgeSize,
                            iconSize = iconSize,
                            tileId = tileId
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (showTitleEff || isCopied) {
                            ClipboardAnimatedTitle(
                                isCopied = isCopied,
                                title = config.resolvedTitle,
                                color = titleColor,
                                fontSizeSp = (if (compact) 12.5f else 13.5f * s).coerceIn(11f, 17f),
                                textAlign = TextAlign.Start,
                                maxLines = 1
                            )
                        }
                        if (showValueEff) {
                            Spacer(modifier = Modifier.height(1.dp))
                            ClipboardPreviewRow(
                                latestEntry = latestEntry,
                                savedCount = effectiveEntries.size,
                                maskPreview = config.maskPreview,
                                isCopied = isCopied,
                                subtitleColor = palette.subtitleColor,
                                accentColor = palette.primaryFill,
                                fontSizeSp = (if (compact) 10.5f else 11.5f * s).coerceIn(9.5f, 14.5f),
                                maxLines = 1
                            )
                        }
                    }

                    if (showTrailingIndicator && latestEntry != null) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isCopied) palette.primaryFill.copy(alpha = 0.2f)
                                    else palette.trackFill.copy(alpha = 0.72f)
                                )
                                .then(
                                    if (isInteractive) {
                                        Modifier.clickable {
                                            onCopyText(latestEntry.text, latestEntry.isSensitive)
                                        }
                                    } else {
                                        Modifier
                                    }
                                )
                                .semantics { contentDescription = "Copy latest clip" }
                                .testTag("clipboard_quick_copy_latest_$tileId"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isCopied) Icons.Default.Check else Icons.Default.ContentCopy,
                                contentDescription = null,
                                tint = if (isCopied) palette.primaryFill else palette.subtitleColor,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            isVertical -> {
                val badgeSize = (36f * s).coerceIn(28f, 44f).dp
                val iconSize = (19f * s).coerceIn(15f, 24f).dp
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    if (compElements.showIcon) {
                        ClipboardAnimatedIconBadge(
                            isCopied = isCopied,
                            baseIcon = baseIcon,
                            badgeBg = if (compElements.showSecondaryMeta || isCopied) badgeBg else Color.Transparent,
                            iconTint = badgeIconTint,
                            badgeSize = badgeSize,
                            iconSize = iconSize,
                            tileId = tileId
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (showTitleEff || isCopied) {
                            ClipboardAnimatedTitle(
                                isCopied = isCopied,
                                title = config.resolvedTitle,
                                color = titleColor,
                                fontSizeSp = (12f * s).coerceIn(10.5f, 15f),
                                textAlign = TextAlign.Center,
                                maxLines = 2
                            )
                        }
                        if (showValueEff) {
                            Text(
                                text = when {
                                    isCopied -> "Copied"
                                    config.maskPreview && hasAnyClips -> "••••••••"
                                    latestEntry != null -> latestEntry.previewLine
                                    else -> "Empty"
                                },
                                color = if (isCopied) palette.primaryFill else palette.subtitleColor,
                                fontSize = (10f * s).coerceIn(9f, 13f).sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                lineHeight = 12.sp
                            )
                        }
                    }

                    if (compElements.showSecondaryMeta) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(percent = 50))
                                .background(
                                    if (isCopied) palette.primaryFill
                                    else palette.trackFill.copy(alpha = 0.78f)
                                )
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = if (isCopied) "Copied!" else savedCountLabel,
                                color = if (isCopied) palette.onFillColor else palette.subtitleColor,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            else -> {
                // Expanded 2x2 or larger: shows saved copied texts ready to tap & copy
                val badgeSize = (if (extraLargeEff) 40f else 34f * s).coerceIn(28f, 46f).dp
                val iconSize = (if (extraLargeEff) 20f else 18f * s).coerceIn(15f, 24f).dp
                val maxVisibleEntries = if (extraLargeEff) 4 else 2
                val orderedEntries = remember(effectiveEntries) {
                    effectiveEntries.sortedWith(
                        compareByDescending<ClipboardHistoryEntry> { it.isPinned }
                            .thenByDescending { it.copiedAtMs }
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(if (extraLargeEff) 14.dp else 11.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (compElements.showIcon) {
                            ClipboardAnimatedIconBadge(
                                isCopied = isCopied,
                                baseIcon = baseIcon,
                                badgeBg = if (compElements.showSecondaryMeta || isCopied) badgeBg else Color.Transparent,
                                iconTint = badgeIconTint,
                                badgeSize = badgeSize,
                                iconSize = iconSize,
                                tileId = tileId
                            )
                        }
                        if (showTitleEff || isCopied) {
                            Box(modifier = Modifier.weight(1f)) {
                                ClipboardAnimatedTitle(
                                    isCopied = isCopied,
                                    title = config.resolvedTitle,
                                    color = titleColor,
                                    fontSizeSp = (if (extraLargeEff) 15f else 13.5f * s).coerceIn(11.5f, 18f),
                                    textAlign = TextAlign.Start,
                                    maxLines = 1
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }

                        if (compElements.showSecondaryMeta) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(percent = 50))
                                    .background(
                                        if (isCopied) palette.primaryFill
                                        else palette.trackFill.copy(alpha = 0.78f)
                                    )
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (isCopied) Icons.Default.Check else Icons.Default.ContentCopy,
                                    contentDescription = null,
                                    tint = if (isCopied) palette.onFillColor else palette.subtitleColor,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = if (isCopied) "Copied!" else savedCountLabel,
                                    color = if (isCopied) palette.onFillColor else palette.subtitleColor,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    if (showValueEff) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.trackFill.copy(alpha = 0.45f))
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            verticalArrangement = if (!hasAnyClips) Arrangement.Center else Arrangement.spacedBy(4.dp)
                        ) {
                            when {
                                !hasAnyClips -> {
                                    Text(
                                        text = "Copied texts appear here — tap to open Clipboard",
                                        color = palette.subtitleColor.copy(alpha = 0.8f),
                                        fontSize = (11.5f * s).coerceIn(10f, 14f).sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 4.dp)
                                    )
                                }
                                config.maskPreview -> {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.VisibilityOff,
                                                contentDescription = "Hidden clipboard",
                                                tint = palette.subtitleColor,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = "•••••••• ($savedCountLabel)",
                                                color = palette.subtitleColor,
                                                fontSize = (12f * s).coerceIn(10.5f, 15f).sp,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                                else -> {
                                    orderedEntries.take(maxVisibleEntries).forEach { entry ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(palette.trackFill.copy(alpha = 0.55f))
                                                .then(
                                                    if (isInteractive) {
                                                        Modifier.clickable {
                                                            onCopyText(entry.text, entry.isSensitive)
                                                        }
                                                    } else {
                                                        Modifier
                                                    }
                                                )
                                                .padding(horizontal = 8.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            if (entry.isPinned) {
                                                Icon(
                                                    imageVector = Icons.Default.PushPin,
                                                    contentDescription = "Pinned",
                                                    tint = palette.primaryFill,
                                                    modifier = Modifier.size(11.dp)
                                                )
                                            }
                                            Text(
                                                text = entry.previewLine,
                                                color = palette.titleColor,
                                                fontSize = (if (extraLargeEff) 12f else 11f * s).coerceIn(9.5f, 14f).sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Icon(
                                                imageVector = Icons.Default.ContentCopy,
                                                contentDescription = "Copy item",
                                                tint = palette.subtitleColor,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClipboardAnimatedIconBadge(
    isCopied: Boolean,
    baseIcon: androidx.compose.ui.graphics.vector.ImageVector,
    badgeBg: Color,
    iconTint: Color,
    badgeSize: androidx.compose.ui.unit.Dp,
    iconSize: androidx.compose.ui.unit.Dp,
    tileId: String
) {
    Box(
        modifier = Modifier
            .size(badgeSize)
            .clip(CircleShape)
            .background(badgeBg)
            .testTag("clipboard_snippet_badge_$tileId"),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = isCopied,
            transitionSpec = {
                (scaleIn(
                    initialScale = 0.65f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                ) + fadeIn(tween(140))) togetherWith (scaleOut(targetScale = 0.7f, animationSpec = tween(120)) + fadeOut(tween(120)))
            },
            label = "clipboardIconSwap"
        ) { copied ->
            Icon(
                imageVector = if (copied) Icons.Default.Check else baseIcon,
                contentDescription = if (copied) "Copied" else null,
                tint = iconTint,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

@Composable
private fun ClipboardAnimatedTitle(
    isCopied: Boolean,
    title: String,
    color: Color,
    fontSizeSp: Float,
    textAlign: TextAlign,
    maxLines: Int
) {
    AnimatedContent(
        targetState = isCopied,
        transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(120)) },
        label = "clipboardTitleSwap"
    ) { copied ->
        Text(
            text = if (copied) "Copied!" else title,
            color = color,
            fontSize = fontSizeSp.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            textAlign = textAlign,
            lineHeight = (fontSizeSp * 1.18f).sp
        )
    }
}

@Composable
private fun ClipboardPreviewRow(
    latestEntry: ClipboardHistoryEntry?,
    savedCount: Int,
    maskPreview: Boolean,
    isCopied: Boolean,
    subtitleColor: Color,
    accentColor: Color,
    fontSizeSp: Float,
    maxLines: Int
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (!isCopied && maskPreview && latestEntry != null) {
            Icon(
                imageVector = Icons.Default.VisibilityOff,
                contentDescription = null,
                tint = subtitleColor.copy(alpha = 0.85f),
                modifier = Modifier.size((fontSizeSp + 1f).dp)
            )
        }
        Text(
            text = when {
                isCopied -> "Copied to clipboard"
                latestEntry == null -> "Tap to open clipboard"
                maskPreview -> "•••••••• ($savedCount)"
                else -> latestEntry.previewLine
            },
            color = if (isCopied) accentColor else subtitleColor,
            fontSize = fontSizeSp.sp,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis
        )
    }
}
