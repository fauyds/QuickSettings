package com.example.ui.overlay

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppLauncherComplicationConfig
import com.example.model.AppLauncherShortcut
import com.example.model.ChecklistComplicationConfig
import com.example.model.GoalProgressComplicationConfig
import com.example.model.HabitCounterComplicationConfig
import com.example.model.LargeTileCustomStyle
import com.example.model.NotesComplicationConfig
import com.example.model.QsTileModel
import com.example.model.TileGridComplicationStyle
import com.example.system.ComplicationDataHub
import com.example.system.ComplicationMicroWindowType
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.tile.qsTilePressAnimation
import com.example.ui.tile.qsTileRippleEffect

@Composable
fun MultiInstanceComplicationWidgetCell(
    kind: RichComplicationWidgetKind,
    tile: QsTileModel,
    colSpan: Int,
    rowSpan: Int,
    cornerDp: Float,
    accentColor: Color,
    inactiveTrackColor: Color,
    isInteractive: Boolean,
    largeTileStyle: LargeTileCustomStyle? = null,
    tileWidth: Dp,
    tileHeight: Dp,
    shapeWidth: Dp,
    shapeHeight: Dp,
    onClick: () -> Unit = {},
    onLongClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val layoutMode = resolveComplicationWidgetLayoutMode(colSpan, rowSpan)
    val isExtraLarge = colSpan > 2 || rowSpan > 2
    val snapshot by ComplicationDataHub.snapshot.collectAsState()

    val notesCfg = snapshot.notesFor(tile.id)
    val checklistCfg = snapshot.checklistFor(tile.id)
    val launcherCfg = snapshot.appLauncherFor(tile.id)
    val habitCfg = snapshot.habitCounterFor(tile.id)
    val goalCfg = snapshot.goalProgressFor(tile.id)
    val photoCfg = snapshot.photoFor(tile.id)
    val textNameCfg = snapshot.textNameFor(tile.id)
    val clipboardCfg = snapshot.clipboardSnippetFor(tile.id)
    val clipboardHistory = snapshot.clipboardHistory
    val clipboardCopiedIds by ComplicationDataHub.clipboardCopiedIds.collectAsState()
    val isClipboardCopied = tile.id in clipboardCopiedIds
    val clipboardHasAny = clipboardHistory.isNotEmpty() || clipboardCfg.hasSnippet
    val clipboardSub = when {
        !clipboardHasAny -> "Empty"
        clipboardCfg.maskPreview -> "••••••••"
        clipboardHistory.isNotEmpty() -> clipboardHistory.first().previewLine
        else -> clipboardCfg.previewLine
    }

    val (fallbackLabel, outsideSub) = when (kind) {
        RichComplicationWidgetKind.NOTES -> notesCfg.resolvedTitle to notesCfg.previewLine
        RichComplicationWidgetKind.CHECKLIST -> checklistCfg.resolvedTitle to checklistCfg.compactSubline
        RichComplicationWidgetKind.APP_LAUNCHER -> launcherCfg.resolvedTitle to launcherCfg.compactSubline
        RichComplicationWidgetKind.HABIT_COUNTER -> habitCfg.resolvedTitle to habitCfg.formattedValue
        RichComplicationWidgetKind.GOAL_PROGRESS -> goalCfg.resolvedTitle to goalCfg.formattedRatio
        RichComplicationWidgetKind.PHOTO -> "Photo" to photoCfg.compactSubline
        RichComplicationWidgetKind.TEXT_NAME -> textNameCfg.resolvedText to textNameCfg.compactSubline
        RichComplicationWidgetKind.CLIPBOARD_SNIPPET ->
            (if (isClipboardCopied) "Copied!" else clipboardCfg.resolvedTitle) to clipboardSub
        else -> tile.label to tile.subtitle
    }

    ComplicationWidgetGridCellWrapper(
        tile = tile,
        fallbackLabel = fallbackLabel,
        subtitleOverride = outsideSub,
        accentColor = accentColor,
        tileWidth = tileWidth,
        tileHeight = tileHeight,
        shapeWidth = shapeWidth,
        shapeHeight = shapeHeight,
        modifier = modifier
    ) { cardW, cardH, showInsideLabel ->
        val cardMod = Modifier.size(width = cardW, height = cardH)
        when (kind) {
            RichComplicationWidgetKind.NOTES -> NotesComplicationCard(
                tileId = tile.id,
                config = notesCfg,
                layoutMode = layoutMode,
                cornerDp = cornerDp,
                accentColor = accentColor,
                inactiveTrackColor = inactiveTrackColor,
                isInteractive = isInteractive,
                showInsideLabel = showInsideLabel,
                largeTileStyle = largeTileStyle,
                isExtraLarge = isExtraLarge,
                onClearNote = {
                    if (isInteractive) ComplicationDataHub.clearNoteBody(tile.id) else onClick()
                },
                onCardClick = {
                    if (isInteractive) ComplicationDataHub.openMicroWindow(ComplicationMicroWindowType.NOTES, tile.id) else onClick()
                },
                onLongClick = onLongClick,
                modifier = cardMod
            )
            RichComplicationWidgetKind.CHECKLIST -> ChecklistComplicationCard(
                tileId = tile.id,
                config = checklistCfg,
                layoutMode = layoutMode,
                cornerDp = cornerDp,
                accentColor = accentColor,
                inactiveTrackColor = inactiveTrackColor,
                isInteractive = isInteractive,
                showInsideLabel = showInsideLabel,
                largeTileStyle = largeTileStyle,
                isExtraLarge = isExtraLarge,
                onToggleItem = { itemId ->
                    if (isInteractive) ComplicationDataHub.toggleChecklistItem(tile.id, itemId) else onClick()
                },
                onClearDone = {
                    if (isInteractive) ComplicationDataHub.clearCompletedChecklistItems(tile.id) else onClick()
                },
                onUncheckAll = {
                    if (isInteractive) ComplicationDataHub.uncheckAllChecklistItems(tile.id) else onClick()
                },
                onCardClick = {
                    if (isInteractive) ComplicationDataHub.openMicroWindow(ComplicationMicroWindowType.CHECKLIST, tile.id) else onClick()
                },
                onLongClick = onLongClick,
                modifier = cardMod
            )
            RichComplicationWidgetKind.APP_LAUNCHER -> AppLauncherComplicationCard(
                tileId = tile.id,
                config = launcherCfg,
                layoutMode = layoutMode,
                cornerDp = cornerDp,
                accentColor = accentColor,
                inactiveTrackColor = inactiveTrackColor,
                isInteractive = isInteractive,
                showInsideLabel = showInsideLabel,
                largeTileStyle = largeTileStyle,
                isExtraLarge = isExtraLarge,
                onLaunchApp = { shortcut ->
                    if (isInteractive) ComplicationDataHub.launchAppShortcut(context, shortcut) else onClick()
                },
                onCardClick = {
                    if (isInteractive) ComplicationDataHub.openMicroWindow(ComplicationMicroWindowType.APP_LAUNCHER, tile.id) else onClick()
                },
                onLongClick = onLongClick,
                modifier = cardMod
            )
            RichComplicationWidgetKind.HABIT_COUNTER -> HabitCounterComplicationCard(
                tileId = tile.id,
                config = habitCfg,
                layoutMode = layoutMode,
                cornerDp = cornerDp,
                accentColor = accentColor,
                inactiveTrackColor = inactiveTrackColor,
                isInteractive = isInteractive,
                showInsideLabel = showInsideLabel,
                largeTileStyle = largeTileStyle,
                isExtraLarge = isExtraLarge,
                onIncrement = {
                    if (isInteractive) ComplicationDataHub.incrementHabitCounter(tile.id) else onClick()
                },
                onDecrement = {
                    if (isInteractive) ComplicationDataHub.decrementHabitCounter(tile.id) else onClick()
                },
                onIncrementBy5 = {
                    if (isInteractive) ComplicationDataHub.incrementHabitCounter(tile.id, habitCfg.safeStep * 5) else onClick()
                },
                onReset = {
                    if (isInteractive) ComplicationDataHub.resetHabitCounter(tile.id) else onClick()
                },
                onCardClick = {
                    if (isInteractive) ComplicationDataHub.openMicroWindow(ComplicationMicroWindowType.HABIT_COUNTER, tile.id) else onClick()
                },
                onLongClick = onLongClick,
                modifier = cardMod
            )
            RichComplicationWidgetKind.GOAL_PROGRESS -> GoalProgressComplicationCard(
                tileId = tile.id,
                config = goalCfg,
                layoutMode = layoutMode,
                cornerDp = cornerDp,
                accentColor = accentColor,
                inactiveTrackColor = inactiveTrackColor,
                isInteractive = isInteractive,
                showInsideLabel = showInsideLabel,
                largeTileStyle = largeTileStyle,
                isExtraLarge = isExtraLarge,
                onIncrement = {
                    if (isInteractive) ComplicationDataHub.incrementGoalProgress(tile.id) else onClick()
                },
                onDecrement = {
                    if (isInteractive) ComplicationDataHub.decrementGoalProgress(tile.id) else onClick()
                },
                onIncrementBy5 = {
                    if (isInteractive) ComplicationDataHub.adjustGoalProgress(tile.id, goalCfg.safeStep * 5) else onClick()
                },
                onReset = {
                    if (isInteractive) ComplicationDataHub.resetGoalProgress(tile.id) else onClick()
                },
                onCardClick = {
                    if (isInteractive) ComplicationDataHub.openMicroWindow(ComplicationMicroWindowType.GOAL_PROGRESS, tile.id) else onClick()
                },
                onLongClick = onLongClick,
                modifier = cardMod
            )
            RichComplicationWidgetKind.PHOTO -> PhotoComplicationCard(
                tileId = tile.id,
                config = photoCfg,
                cornerDp = cornerDp,
                accentColor = accentColor,
                inactiveTrackColor = inactiveTrackColor,
                isInteractive = isInteractive,
                showInsideLabel = showInsideLabel,
                largeTileStyle = largeTileStyle,
                onCardClick = {
                    if (isInteractive) ComplicationDataHub.openMicroWindow(ComplicationMicroWindowType.PHOTO, tile.id) else onClick()
                },
                onLongClick = onLongClick,
                modifier = cardMod
            )
            RichComplicationWidgetKind.TEXT_NAME -> TextNameComplicationCard(
                tileId = tile.id,
                config = textNameCfg,
                cornerDp = cornerDp,
                accentColor = accentColor,
                inactiveTrackColor = inactiveTrackColor,
                isInteractive = isInteractive,
                largeTileStyle = largeTileStyle,
                onCardClick = {
                    if (isInteractive) ComplicationDataHub.openMicroWindow(ComplicationMicroWindowType.TEXT_NAME, tile.id) else onClick()
                },
                onLongClick = onLongClick,
                modifier = cardMod
            )
            RichComplicationWidgetKind.CLIPBOARD_SNIPPET -> ClipboardSnippetComplicationCard(
                tileId = tile.id,
                config = clipboardCfg,
                history = clipboardHistory,
                isCopied = isClipboardCopied,
                cornerDp = cornerDp,
                accentColor = accentColor,
                inactiveTrackColor = inactiveTrackColor,
                isInteractive = isInteractive,
                showInsideLabel = showInsideLabel,
                largeTileStyle = largeTileStyle,
                isExtraLarge = isExtraLarge,
                onCopyText = { txt, sensitive ->
                    if (isInteractive) {
                        ComplicationDataHub.copyClipboardHistoryText(context, txt, tile.id, sensitive)
                    } else {
                        onClick()
                    }
                },
                onCardClick = {
                    if (isInteractive) {
                        ComplicationDataHub.openMicroWindow(ComplicationMicroWindowType.CLIPBOARD_SNIPPET, tile.id)
                    } else {
                        onClick()
                    }
                },
                onLongClick = onLongClick,
                modifier = cardMod
            )
            else -> Unit
        }
    }
}

// =============================================================================
// 1. Notes Complication Card
// =============================================================================

@Composable
fun NotesComplicationCard(
    tileId: String,
    config: NotesComplicationConfig,
    layoutMode: ComplicationWidgetLayoutMode,
    cornerDp: Float,
    accentColor: Color,
    inactiveTrackColor: Color,
    isInteractive: Boolean,
    showInsideLabel: Boolean = true,
    largeTileStyle: LargeTileCustomStyle? = null,
    isExtraLarge: Boolean = false,
    onClearNote: () -> Unit = {},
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
    val palette = rememberComplicationWidgetPalette(
        accentColor = accentColor,
        inactiveTrackColor = inactiveTrackColor,
        largeTileStyle = largeTileStyle,
        isDark = isDark,
        isActive = config.hasContent
    )

    ComplicationWidgetCardSurface(
        palette = palette,
        cornerDp = cornerDp,
        isInteractive = isInteractive,
        semanticDescription = "Note ${config.resolvedTitle}: ${config.previewLine}",
        tag = "notes_complication_$tileId",
        onClick = onCardClick,
        onLongClick = onLongClick,
        modifier = modifier
    ) {
        val compact = maxHeight < 70.dp
        val extraLargeEff = isExtraLarge || maxWidth >= 230.dp || maxHeight >= 230.dp
        when (layoutMode) {
            ComplicationWidgetLayoutMode.HORIZONTAL -> {
                val iconBlock: @Composable () -> Unit = {
                    if (compElements.showIcon) {
                        Box(
                            modifier = Modifier
                                .size((if (compact) 28f else 32f * s).coerceIn(22f, 40f).dp)
                                .clip(CircleShape)
                                .background(if (compElements.showSecondaryMeta) palette.iconContainerBg else Color.Transparent),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Description,
                                contentDescription = null,
                                tint = palette.primaryFill,
                                modifier = Modifier.size((16f * s).coerceIn(13f, 22f).dp)
                            )
                        }
                    }
                }
                val textBlock: @Composable () -> Unit = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (showTitleEff) {
                            Text(
                                text = config.resolvedTitle,
                                fontSize = (11.5f * s).coerceIn(9.5f, 15f).sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.titleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                            )
                        }
                        if (compElements.showValue) {
                            Text(
                                text = config.previewLine,
                                fontSize = ((if (compact) 11f else 12f) * s).coerceIn(9.5f, 15.5f).sp,
                                fontWeight = if (config.hasContent) FontWeight.Medium else FontWeight.Normal,
                                color = palette.subtitleColor,
                                maxLines = if (compact) 1 else 2,
                                overflow = TextOverflow.Ellipsis,
                                lineHeight = (14f * s).sp
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp, vertical = if (compact) 6.dp else 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (compElements.flipArrangement) {
                        Box(modifier = Modifier.weight(1f)) { textBlock() }
                        if (compElements.showSecondaryMeta) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit note",
                                tint = palette.subtitleColor.copy(alpha = 0.7f),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        iconBlock()
                    } else {
                        iconBlock()
                        Box(modifier = Modifier.weight(1f)) { textBlock() }
                        if (compElements.showSecondaryMeta) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit note",
                                tint = palette.subtitleColor.copy(alpha = 0.7f),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            ComplicationWidgetLayoutMode.VERTICAL -> {
                val iconChip: @Composable () -> Unit = {
                    if (compElements.showIcon) {
                        Box(
                            modifier = Modifier
                                .size((28f * s).coerceIn(22f, 38f).dp)
                                .clip(CircleShape)
                                .background(if (compElements.showSecondaryMeta) palette.iconContainerBg else Color.Transparent),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Description,
                                contentDescription = null,
                                tint = palette.primaryFill,
                                modifier = Modifier.size((15f * s).coerceIn(12f, 20f).dp)
                            )
                        }
                    }
                }
                val actionCue: @Composable () -> Unit = {
                    if (compElements.showSecondaryMeta) {
                        Text(
                            text = if (config.hasContent) "Edit" else "Write",
                            fontSize = (9.5f * s).coerceIn(8.5f, 12.5f).sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.primaryFill
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (compElements.flipArrangement) actionCue() else iconChip()
                    Column(
                        modifier = Modifier.weight(1f).padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (showTitleEff) {
                            Text(
                                text = config.resolvedTitle,
                                fontSize = (11f * s).coerceIn(9.5f, 14f).sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.titleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                        }
                        if (compElements.showValue) {
                            Text(
                                text = config.previewLine,
                                fontSize = (10.5f * s).coerceIn(9f, 13.5f).sp,
                                color = palette.subtitleColor,
                                maxLines = if (extraLargeEff) 7 else 4,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                lineHeight = (13f * s).sp
                            )
                        }
                    }
                    if (compElements.flipArrangement) iconChip() else actionCue()
                }
            }

            ComplicationWidgetLayoutMode.EXPANDED -> {
                val headerRow: @Composable () -> Unit = {
                    if (compElements.showIcon || showTitleEff || compElements.showSecondaryMeta) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                if (compElements.showIcon) {
                                    Box(
                                        modifier = Modifier
                                            .size((26f * s).coerceIn(22f, 34f).dp)
                                            .clip(CircleShape)
                                            .background(if (compElements.showSecondaryMeta) palette.iconContainerBg else Color.Transparent),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Description,
                                            contentDescription = null,
                                            tint = palette.primaryFill,
                                            modifier = Modifier.size((14f * s).coerceIn(12f, 19f).dp)
                                        )
                                    }
                                }
                                if (showTitleEff) {
                                    Text(
                                        text = config.resolvedTitle,
                                        fontSize = ((if (extraLargeEff) 14f else 13f) * s).coerceIn(10.5f, 18f).sp,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.titleColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (compElements.showSecondaryMeta && !extraLargeEff) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Edit note",
                                    tint = palette.primaryFill,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
                val bodyCard: @Composable (Modifier) -> Unit = { mod ->
                    if (compElements.showValue) {
                        Box(
                            modifier = mod
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.trackFill.copy(alpha = 0.42f))
                                .padding(if (extraLargeEff) 10.dp else 8.dp),
                            contentAlignment = Alignment.TopStart
                        ) {
                            Text(
                                text = config.body.trim().ifEmpty { "Tap to jot down a quick note..." },
                                fontSize = ((if (extraLargeEff) 13f else 12f) * s).coerceIn(10f, 16.5f).sp,
                                lineHeight = ((if (extraLargeEff) 18f else 16f) * s).sp,
                                color = if (config.hasContent) palette.titleColor else palette.subtitleColor,
                                maxLines = if (extraLargeEff) 9 else 5,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        Spacer(modifier = mod)
                    }
                }
                val actionFooter: @Composable () -> Unit = {
                    if (extraLargeEff && compElements.showSecondaryMeta) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            WidgetPillTextAction(
                                label = if (config.hasContent) "Edit Note" else "Write Note",
                                icon = Icons.Default.Edit,
                                bgColor = palette.primaryFill,
                                contentColor = palette.onFillColor,
                                isInteractive = isInteractive,
                                onClick = onCardClick,
                                tag = "notes_edit_$tileId",
                                modifier = Modifier.weight(1f)
                            )
                            if (config.hasContent) {
                                WidgetPillTextAction(
                                    label = "Clear",
                                    icon = Icons.Default.DeleteOutline,
                                    bgColor = palette.trackFill,
                                    contentColor = palette.titleColor,
                                    isInteractive = isInteractive,
                                    onClick = onClearNote,
                                    tag = "notes_clear_$tileId",
                                    modifier = Modifier.weight(0.75f)
                                )
                            }
                        }
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(if (extraLargeEff) 14.dp else 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (compElements.flipArrangement) {
                        actionFooter()
                        bodyCard(Modifier.weight(1f))
                        headerRow()
                    } else {
                        headerRow()
                        bodyCard(Modifier.weight(1f))
                        actionFooter()
                    }
                }
            }
        }
    }
}

// =============================================================================
// 2. Checklist / Daily Tasks Complication Card
// =============================================================================

@Composable
fun ChecklistComplicationCard(
    tileId: String,
    config: ChecklistComplicationConfig,
    layoutMode: ComplicationWidgetLayoutMode,
    cornerDp: Float,
    accentColor: Color,
    inactiveTrackColor: Color,
    isInteractive: Boolean,
    showInsideLabel: Boolean = true,
    largeTileStyle: LargeTileCustomStyle? = null,
    isExtraLarge: Boolean = false,
    onToggleItem: (String) -> Unit = {},
    onClearDone: () -> Unit = {},
    onUncheckAll: () -> Unit = {},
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
    val barH = compElements.indicatorThickness.barHeightDp
    val palette = rememberComplicationWidgetPalette(
        accentColor = accentColor,
        inactiveTrackColor = inactiveTrackColor,
        largeTileStyle = largeTileStyle,
        isDark = isDark,
        isActive = config.isAllDone || config.completedCount > 0
    )

    ComplicationWidgetCardSurface(
        palette = palette,
        cornerDp = cornerDp,
        isInteractive = isInteractive,
        semanticDescription = "Checklist ${config.resolvedTitle} ${config.compactSubline}",
        tag = "checklist_complication_$tileId",
        onClick = onCardClick,
        onLongClick = onLongClick,
        modifier = modifier
    ) {
        val compact = maxHeight < 70.dp
        val extraLargeEff = isExtraLarge || maxWidth >= 230.dp || maxHeight >= 230.dp
        val wideTwoCol = extraLargeEff && maxWidth >= 240.dp
        when (layoutMode) {
            ComplicationWidgetLayoutMode.HORIZONTAL -> {
                val iconBlock: @Composable () -> Unit = {
                    if (compElements.showIcon) {
                        Box(
                            modifier = Modifier
                                .size((if (compact) 28f else 32f * s).coerceIn(22f, 40f).dp)
                                .clip(CircleShape)
                                .background(if (compElements.showSecondaryMeta) palette.iconContainerBg else Color.Transparent),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Checklist,
                                contentDescription = null,
                                tint = palette.primaryFill,
                                modifier = Modifier.size((16f * s).coerceIn(13f, 22f).dp)
                            )
                        }
                    }
                }
                val contentBlock: @Composable () -> Unit = {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        if (showTitleEff || compElements.showValue) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                if (showTitleEff) {
                                    Text(
                                        text = config.resolvedTitle,
                                        fontSize = (11.5f * s).coerceIn(9.5f, 15f).sp,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.titleColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (compElements.showValue) {
                                    Text(
                                        text = config.compactSubline,
                                        fontSize = (11f * s).coerceIn(9.5f, 14f).sp,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.primaryFill
                                    )
                                }
                            }
                        }
                        val nextItem = config.items.firstOrNull { !it.isChecked } ?: config.items.firstOrNull()
                        if (nextItem != null && compElements.showSecondaryMeta) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .then(
                                        if (isInteractive) {
                                            Modifier.clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null
                                            ) { onToggleItem(nextItem.id) }
                                        } else Modifier
                                    )
                            ) {
                                ChecklistDot(
                                    checked = nextItem.isChecked,
                                    fillColor = palette.primaryFill,
                                    trackColor = palette.trackFill,
                                    onFillColor = palette.onFillColor
                                )
                                Text(
                                    text = nextItem.text,
                                    fontSize = (11f * s).coerceIn(9.5f, 14f).sp,
                                    color = palette.subtitleColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textDecoration = if (nextItem.isChecked) TextDecoration.LineThrough else TextDecoration.None
                                )
                            }
                        } else if (compElements.showIndicator) {
                            LinearMetricBar(
                                progress = config.progress,
                                fillColor = palette.primaryFill,
                                trackColor = palette.trackFill,
                                modifier = Modifier.fillMaxWidth().height(barH)
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp, vertical = if (compact) 6.dp else 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (compElements.flipArrangement) {
                        Box(modifier = Modifier.weight(1f)) { contentBlock() }
                        iconBlock()
                    } else {
                        iconBlock()
                        Box(modifier = Modifier.weight(1f)) { contentBlock() }
                    }
                }
            }

            ComplicationWidgetLayoutMode.VERTICAL -> {
                val iconBlock: @Composable () -> Unit = {
                    if (compElements.showIcon) {
                        Box(
                            modifier = Modifier
                                .size((28f * s).coerceIn(22f, 38f).dp)
                                .clip(CircleShape)
                                .background(if (compElements.showSecondaryMeta) palette.iconContainerBg else Color.Transparent),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Checklist,
                                contentDescription = null,
                                tint = palette.primaryFill,
                                modifier = Modifier.size((15f * s).coerceIn(12f, 20f).dp)
                            )
                        }
                    }
                }
                val barBlock: @Composable () -> Unit = {
                    if (compElements.showIndicator) {
                        LinearMetricBar(
                            progress = config.progress,
                            fillColor = palette.primaryFill,
                            trackColor = palette.trackFill,
                            modifier = Modifier.fillMaxWidth().height(barH)
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (compElements.flipArrangement) barBlock() else iconBlock()
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (compElements.showValue) {
                            Text(
                                text = config.compactSubline,
                                fontSize = (15f * s).coerceIn(12f, 20f).sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = palette.titleColor
                            )
                        }
                        if (showTitleEff) {
                            Text(
                                text = config.resolvedTitle,
                                fontSize = (10f * s).coerceIn(8.5f, 13f).sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.subtitleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (compElements.flipArrangement) iconBlock() else barBlock()
                }
            }

            ComplicationWidgetLayoutMode.EXPANDED -> {
                val headerRow: @Composable () -> Unit = {
                    if (compElements.showIcon || showTitleEff || compElements.showValue) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                if (compElements.showIcon) {
                                    Box(
                                        modifier = Modifier
                                            .size((24f * s).coerceIn(20f, 32f).dp)
                                            .clip(CircleShape)
                                            .background(if (compElements.showSecondaryMeta) palette.iconContainerBg else Color.Transparent),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Checklist,
                                            contentDescription = null,
                                            tint = palette.primaryFill,
                                            modifier = Modifier.size((14f * s).coerceIn(12f, 19f).dp)
                                        )
                                    }
                                }
                                if (showTitleEff) {
                                    Text(
                                        text = config.resolvedTitle,
                                        fontSize = ((if (extraLargeEff) 13.5f else 12.5f) * s).coerceIn(10f, 17f).sp,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.titleColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (compElements.showValue) {
                                Text(
                                    text = config.compactSubline,
                                    fontSize = ((if (extraLargeEff) 12f else 11f) * s).coerceIn(9.5f, 15f).sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.primaryFill
                                )
                            }
                        }
                    }
                }
                val progressBarRow: @Composable () -> Unit = {
                    if (compElements.showIndicator) {
                        LinearMetricBar(
                            progress = config.progress,
                            fillColor = palette.primaryFill,
                            trackColor = palette.trackFill,
                            modifier = Modifier.fillMaxWidth().height(barH)
                        )
                    }
                }
                val actionBar: @Composable () -> Unit = {
                    if (extraLargeEff && compElements.showSecondaryMeta) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            WidgetPillTextAction(
                                label = "Add Task",
                                icon = Icons.Default.Add,
                                bgColor = palette.primaryFill,
                                contentColor = palette.onFillColor,
                                isInteractive = isInteractive,
                                onClick = onCardClick,
                                tag = "checklist_add_$tileId",
                                modifier = Modifier.weight(1f)
                            )
                            if (config.completedCount > 0) {
                                WidgetPillTextAction(
                                    label = "Reset",
                                    icon = Icons.Default.Refresh,
                                    bgColor = palette.trackFill,
                                    contentColor = palette.titleColor,
                                    isInteractive = isInteractive,
                                    onClick = onUncheckAll,
                                    tag = "checklist_uncheck_$tileId",
                                    modifier = Modifier.weight(0.75f)
                                )
                                WidgetPillTextAction(
                                    label = "Clear Done",
                                    icon = Icons.Default.DeleteOutline,
                                    bgColor = palette.trackFill,
                                    contentColor = palette.titleColor,
                                    isInteractive = isInteractive,
                                    onClick = onClearDone,
                                    tag = "checklist_clear_done_$tileId",
                                    modifier = Modifier.weight(0.9f)
                                )
                            }
                        }
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(if (extraLargeEff) 13.dp else 11.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (!compElements.flipArrangement) {
                        headerRow()
                        progressBarRow()
                    } else {
                        actionBar()
                    }

                    if (config.items.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Tap to add tasks",
                                fontSize = (11.5f * s).coerceIn(10f, 15f).sp,
                                color = palette.subtitleColor
                            )
                        }
                    } else {
                        val maxVisible = when {
                            wideTwoCol -> 6
                            extraLargeEff -> 5
                            else -> 3
                        }
                        val visibleItems = config.items.take(maxVisible)
                        if (wideTwoCol) {
                            val pairs = visibleItems.chunked(2)
                            Column(
                                modifier = Modifier.fillMaxWidth().weight(1f),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                pairs.forEach { rowItems ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        rowItems.forEach { item ->
                                            ChecklistTaskRowChip(
                                                tileId = tileId,
                                                item = item,
                                                palette = palette,
                                                fontSizeSp = (11.5f * s).coerceIn(9.5f, 15f),
                                                isInteractive = isInteractive,
                                                onToggle = { onToggleItem(item.id) },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        if (rowItems.size == 1) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        } else {
                            Column(
                                modifier = Modifier.fillMaxWidth().weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                visibleItems.forEach { item ->
                                    ChecklistTaskRowChip(
                                        tileId = tileId,
                                        item = item,
                                        palette = palette,
                                        fontSizeSp = (11f * s).coerceIn(9.5f, 14.5f),
                                        isInteractive = isInteractive,
                                        onToggle = { onToggleItem(item.id) },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }

                    if (!compElements.flipArrangement) {
                        actionBar()
                    } else {
                        progressBarRow()
                        headerRow()
                    }
                }
            }
        }
    }
}

@Composable
private fun ChecklistTaskRowChip(
    tileId: String,
    item: com.example.model.ChecklistItem,
    palette: ComplicationWidgetPalette,
    fontSizeSp: Float,
    isInteractive: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(palette.trackFill.copy(alpha = 0.35f))
            .then(
                if (isInteractive) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onToggle
                    )
                } else Modifier
            )
            .padding(horizontal = 7.dp, vertical = 5.dp)
            .testTag("checklist_card_item_${tileId}_${item.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        ChecklistDot(
            checked = item.isChecked,
            fillColor = palette.primaryFill,
            trackColor = palette.trackFill,
            onFillColor = palette.onFillColor
        )
        Text(
            text = item.text,
            fontSize = fontSizeSp.sp,
            color = if (item.isChecked) palette.subtitleColor.copy(alpha = 0.7f) else palette.titleColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textDecoration = if (item.isChecked) TextDecoration.LineThrough else TextDecoration.None
        )
    }
}

@Composable
private fun ChecklistDot(
    checked: Boolean,
    fillColor: Color,
    trackColor: Color,
    onFillColor: Color
) {
    Box(
        modifier = Modifier
            .size(16.dp)
            .clip(CircleShape)
            .background(if (checked) fillColor else trackColor),
        contentAlignment = Alignment.Center
    ) {
        if (checked) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = "Checked",
                tint = onFillColor,
                modifier = Modifier.size(11.dp)
            )
        }
    }
}

// =============================================================================
// 3. App Launcher Complication Card (4-Slot Tile Grid visual language + 2 styles)
// =============================================================================

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppLauncherComplicationCard(
    tileId: String,
    config: AppLauncherComplicationConfig,
    layoutMode: ComplicationWidgetLayoutMode,
    cornerDp: Float,
    accentColor: Color,
    inactiveTrackColor: Color,
    isInteractive: Boolean,
    showInsideLabel: Boolean = true,
    largeTileStyle: LargeTileCustomStyle? = null,
    isExtraLarge: Boolean = false,
    onLaunchApp: (AppLauncherShortcut) -> Unit = {},
    onCardClick: () -> Unit = {},
    onLongClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val compElements = remember(largeTileStyle) {
        resolveComplicationElementsConfig(largeTileStyle, null)
    }
    val s = compElements.innerScale
    val apps = config.normalizedApps
    val palette = rememberComplicationWidgetPalette(
        accentColor = accentColor,
        inactiveTrackColor = inactiveTrackColor,
        largeTileStyle = largeTileStyle,
        isDark = isDark,
        isActive = false
    )

    val isSquaredSlotsStyle = config.style == TileGridComplicationStyle.SQUARED_SLOTS_CIRCLE
    val outerCorner = if (isSquaredSlotsStyle) {
        cornerDp.coerceIn(0f, com.example.data.PanelPreferences.MAX_TILE_CORNER_DP).dp
    } else {
        rememberSplitQuadrantOuterCornerDp(
            tileId = tileId,
            isActive = false,
            fallbackCornerDp = cornerDp
        )
    }
    val innerCorner = minOf(4.dp, outerCorner)
    val slotGap = 4.dp
    val outerShape = RoundedCornerShape(outerCorner)
    val flatOuterSurface = MaterialTheme.colorScheme.surfaceContainer

    BoxWithConstraints(
        modifier = modifier
            .then(
                if (isSquaredSlotsStyle) {
                    Modifier
                        .clip(outerShape)
                        .background(flatOuterSurface, outerShape)
                } else {
                    Modifier
                }
            )
            .testTag("app_launcher_complication_$tileId")
            .semantics {
                contentDescription = "App Launcher ${config.resolvedTitle}, ${apps.size} of ${AppLauncherComplicationConfig.MAX_APPS} apps"
            }
    ) {
        val compactCell = minOf(maxWidth, maxHeight) < 116.dp
        val extraLargeEff = isExtraLarge || maxWidth >= 230.dp || maxHeight >= 230.dp
        val showSlotLabels = compElements.showTitle && (
            isSquaredSlotsStyle || (maxHeight >= 104.dp && maxWidth >= 104.dp)
        )
        val containerPad = if (compactCell) 6.dp else 8.dp
        val slotCorner = (outerCorner - containerPad).coerceIn(
            if (compactCell) 8.dp else 10.dp,
            if (compactCell) 12.dp else 16.dp
        )

        val renderSlot: @Composable (
            slotIndex: Int,
            shape: RoundedCornerShape,
            slotMod: Modifier
        ) -> Unit = { slotIndex, shape, slotMod ->
            val app = apps.getOrNull(slotIndex)
            if (isSquaredSlotsStyle) {
                AppLauncherSquaredSlotWithCircle(
                    tileId = tileId,
                    slotIndex = slotIndex,
                    app = app,
                    slotCorner = slotCorner,
                    palette = palette,
                    isDark = isDark,
                    compactCell = compactCell,
                    showIcon = compElements.showIcon,
                    showLabel = compElements.showTitle,
                    showEmptyHint = compElements.showSecondaryMeta,
                    innerScale = s,
                    isInteractive = isInteractive,
                    onLaunchApp = onLaunchApp,
                    onConfigureApps = onCardClick,
                    onCardLongClick = onLongClick,
                    modifier = slotMod
                )
            } else {
                AppLauncherQuadrantSlot(
                    tileId = tileId,
                    slotIndex = slotIndex,
                    app = app,
                    shape = shape,
                    accentColor = accentColor,
                    inactiveTrackColor = inactiveTrackColor,
                    largeTileStyle = largeTileStyle,
                    isDark = isDark,
                    compactCell = compactCell,
                    showIcon = compElements.showIcon,
                    showLabel = showSlotLabels,
                    showEmptyHint = compElements.showSecondaryMeta,
                    innerScale = s,
                    isInteractive = isInteractive,
                    onLaunchApp = onLaunchApp,
                    onConfigureApps = onCardClick,
                    onCardLongClick = onLongClick,
                    modifier = slotMod
                )
            }
        }

        when (layoutMode) {
            ComplicationWidgetLayoutMode.HORIZONTAL -> {
                val slotCount = if (maxWidth >= 176.dp) 4 else 3
                val pad = if (isSquaredSlotsStyle) containerPad else 0.dp
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(pad),
                    horizontalArrangement = Arrangement.spacedBy(slotGap)
                ) {
                    for (slotIndex in 0 until slotCount) {
                        val shape = RoundedCornerShape(
                            topStart = if (slotIndex == 0) outerCorner else innerCorner,
                            bottomStart = if (slotIndex == 0) outerCorner else innerCorner,
                            topEnd = if (slotIndex == slotCount - 1) outerCorner else innerCorner,
                            bottomEnd = if (slotIndex == slotCount - 1) outerCorner else innerCorner
                        )
                        renderSlot(
                            slotIndex,
                            shape,
                            Modifier.weight(1f).fillMaxHeight()
                        )
                    }
                }
            }

            ComplicationWidgetLayoutMode.VERTICAL -> {
                val slotCount = if (maxHeight >= 184.dp) 4 else 3
                val pad = if (isSquaredSlotsStyle) containerPad else 0.dp
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(pad),
                    verticalArrangement = Arrangement.spacedBy(slotGap)
                ) {
                    for (slotIndex in 0 until slotCount) {
                        val shape = RoundedCornerShape(
                            topStart = if (slotIndex == 0) outerCorner else innerCorner,
                            topEnd = if (slotIndex == 0) outerCorner else innerCorner,
                            bottomStart = if (slotIndex == slotCount - 1) outerCorner else innerCorner,
                            bottomEnd = if (slotIndex == slotCount - 1) outerCorner else innerCorner
                        )
                        renderSlot(
                            slotIndex,
                            shape,
                            Modifier.fillMaxWidth().weight(1f)
                        )
                    }
                }
            }

            ComplicationWidgetLayoutMode.EXPANDED -> {
                val pad = if (isSquaredSlotsStyle) containerPad else 0.dp
                val extraLargeHeader: @Composable () -> Unit = {
                    if (extraLargeEff && compElements.showSecondaryMeta) {
                        val headerShape = RoundedCornerShape(if (isSquaredSlotsStyle) slotCorner else minOf(outerCorner, 14.dp))
                        val headerSlotStyle = rememberSplitQuadrantSlotStyle(
                            state = com.example.model.TileState.INACTIVE,
                            accentColor = accentColor,
                            inactiveTrackColor = inactiveTrackColor,
                            largeTileStyle = largeTileStyle,
                            isDark = isDark,
                            isEmptySlot = false
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (isSquaredSlotsStyle) {
                                        Modifier
                                            .clip(headerShape)
                                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                    } else {
                                        Modifier.splitQuadrantTileSurface(style = headerSlotStyle, shape = headerShape)
                                    }
                                )
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                if (compElements.showIcon) {
                                    Icon(
                                        imageVector = Icons.Default.Apps,
                                        contentDescription = null,
                                        tint = if (isSquaredSlotsStyle) palette.primaryFill else headerSlotStyle.primaryAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                if (showInsideLabel && compElements.showTitle) {
                                    Text(
                                        text = config.resolvedTitle,
                                        fontSize = (12.5f * s).coerceIn(10f, 16f).sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSquaredSlotsStyle) MaterialTheme.colorScheme.onSurface else headerSlotStyle.contentColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            WidgetPillTextAction(
                                label = "Edit",
                                icon = Icons.Default.Edit,
                                bgColor = palette.primaryFill,
                                contentColor = palette.onFillColor,
                                isInteractive = isInteractive,
                                onClick = onCardClick,
                                tag = "app_launcher_edit_$tileId",
                                compact = true
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(pad),
                    verticalArrangement = Arrangement.spacedBy(slotGap)
                ) {
                    if (!compElements.flipArrangement) {
                        extraLargeHeader()
                    }
                    val rowIndices = if (compElements.flipArrangement) listOf(1, 0) else listOf(0, 1)
                    rowIndices.forEachIndexed { visualRow, dataRow ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(slotGap)
                        ) {
                            for (colIndex in 0..1) {
                                val slotIndex = dataRow * 2 + colIndex
                                val shape = appLauncherQuadrantShape(
                                    rowIndex = visualRow,
                                    colIndex = colIndex,
                                    outer = outerCorner,
                                    inner = innerCorner
                                )
                                renderSlot(
                                    slotIndex,
                                    shape,
                                    Modifier.weight(1f).fillMaxHeight()
                                )
                            }
                        }
                    }
                    if (compElements.flipArrangement) {
                        extraLargeHeader()
                    }
                }
            }
        }
    }
}

private fun appLauncherQuadrantShape(
    rowIndex: Int,
    colIndex: Int,
    outer: Dp,
    inner: Dp
): RoundedCornerShape = RoundedCornerShape(
    topStart = if (rowIndex == 0 && colIndex == 0) outer else inner,
    topEnd = if (rowIndex == 0 && colIndex == 1) outer else inner,
    bottomStart = if (rowIndex == 1 && colIndex == 0) outer else inner,
    bottomEnd = if (rowIndex == 1 && colIndex == 1) outer else inner
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppLauncherQuadrantSlot(
    tileId: String,
    slotIndex: Int,
    app: AppLauncherShortcut?,
    shape: RoundedCornerShape,
    accentColor: Color,
    inactiveTrackColor: Color,
    largeTileStyle: LargeTileCustomStyle?,
    isDark: Boolean,
    compactCell: Boolean,
    showIcon: Boolean,
    showLabel: Boolean,
    showEmptyHint: Boolean,
    innerScale: Float,
    isInteractive: Boolean,
    onLaunchApp: (AppLauncherShortcut) -> Unit,
    onConfigureApps: () -> Unit,
    onCardLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (app == null) {
        val emptyStyle = rememberSplitQuadrantSlotStyle(
            state = com.example.model.TileState.INACTIVE,
            accentColor = accentColor,
            inactiveTrackColor = inactiveTrackColor,
            largeTileStyle = largeTileStyle,
            isDark = isDark,
            isEmptySlot = true
        )
        val emptyInteractionSource = remember { MutableInteractionSource() }
        Box(
            modifier = modifier
                .qsTilePressAnimation(
                    interactionSource = emptyInteractionSource,
                    enabled = isInteractive
                )
                .splitQuadrantTileSurface(style = emptyStyle, shape = shape)
                .qsTileRippleEffect(
                    interactionSource = emptyInteractionSource,
                    enabled = isInteractive,
                    rippleShape = if (emptyStyle.renderShapeBg) shape else null,
                    rippleColor = emptyStyle.contentColor
                )
                .then(
                    if (isInteractive) {
                        Modifier.combinedClickable(
                            interactionSource = emptyInteractionSource,
                            indication = null,
                            onClick = onConfigureApps,
                            onLongClick = onCardLongClick
                        )
                    } else Modifier
                )
                .testTag("app_launcher_empty_slot_${tileId}_$slotIndex")
                .semantics {
                    contentDescription = "Empty app slot ${slotIndex + 1}, tap to pick app"
                },
            contentAlignment = Alignment.Center
        ) {
            if (showEmptyHint) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        tint = emptyStyle.contentColor,
                        modifier = Modifier.size(((if (compactCell) 16f else 20f) * innerScale).coerceIn(14f, 26f).dp)
                    )
                    if (showLabel) {
                        Text(
                            text = "App ${slotIndex + 1}",
                            fontSize = (9f * innerScale).coerceIn(8f, 12f).sp,
                            fontWeight = FontWeight.Medium,
                            color = emptyStyle.contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                        )
                    }
                }
            }
        }
        return
    }

    val slotStyle = rememberSplitQuadrantSlotStyle(
        state = com.example.model.TileState.INACTIVE,
        accentColor = accentColor,
        inactiveTrackColor = inactiveTrackColor,
        largeTileStyle = largeTileStyle,
        isDark = isDark,
        isEmptySlot = false
    )
    val slotInteractionSource = remember { MutableInteractionSource() }

    val context = LocalContext.current
    val appIconBitmap: ImageBitmap? = remember(app.packageName) {
        runCatching {
            val drawable = context.packageManager.getApplicationIcon(app.packageName)
            drawableToImageBitmap(drawable, 72)
        }.getOrNull()
    }

    Box(
        modifier = modifier
            .qsTilePressAnimation(
                interactionSource = slotInteractionSource,
                enabled = isInteractive
            )
            .splitQuadrantTileSurface(style = slotStyle, shape = shape)
            .qsTileRippleEffect(
                interactionSource = slotInteractionSource,
                enabled = isInteractive,
                rippleShape = if (slotStyle.renderShapeBg) shape else null,
                rippleColor = slotStyle.contentColor
            )
            .then(
                if (isInteractive) {
                    Modifier.combinedClickable(
                        interactionSource = slotInteractionSource,
                        indication = null,
                        onClick = { onLaunchApp(app) },
                        onLongClick = onCardLongClick
                    )
                } else Modifier
            )
            .padding(horizontal = if (compactCell) 4.dp else 6.dp, vertical = if (compactCell) 4.dp else 6.dp)
            .testTag("app_launcher_slot_${tileId}_$slotIndex")
            .semantics { contentDescription = "Launch ${app.label}" },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compactCell) 2.dp else 3.dp, Alignment.CenterVertically),
            modifier = Modifier.testTag("app_launcher_btn_${tileId}_${app.packageName}")
        ) {
            if (showIcon) {
                val iconSizeDp = ((if (compactCell) 20f else 24f) * innerScale).coerceIn(16f, 36f).dp
                if (appIconBitmap != null) {
                    Image(
                        bitmap = appIconBitmap,
                        contentDescription = app.label,
                        modifier = Modifier
                            .size(iconSizeDp)
                            .clip(RoundedCornerShape(7.dp))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(iconSizeDp)
                            .clip(CircleShape)
                            .background(slotStyle.iconContainerBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = app.label.take(1).uppercase(),
                            fontSize = (11f * innerScale).coerceIn(9f, 15f).sp,
                            fontWeight = FontWeight.Bold,
                            color = slotStyle.primaryAccent
                        )
                    }
                }
            }
            if (showLabel) {
                Text(
                    text = app.label,
                    fontSize = (9.5f * innerScale).coerceIn(8f, 12.5f).sp,
                    lineHeight = (10.5f * innerScale).sp,
                    fontWeight = FontWeight.SemiBold,
                    color = slotStyle.contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                    modifier = Modifier.testTag("app_launcher_slot_label_${tileId}_$slotIndex")
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppLauncherSquaredSlotWithCircle(
    tileId: String,
    slotIndex: Int,
    app: AppLauncherShortcut?,
    slotCorner: Dp,
    palette: ComplicationWidgetPalette,
    isDark: Boolean,
    compactCell: Boolean,
    showIcon: Boolean,
    showLabel: Boolean,
    showEmptyHint: Boolean,
    innerScale: Float,
    isInteractive: Boolean,
    onLaunchApp: (AppLauncherShortcut) -> Unit,
    onConfigureApps: () -> Unit,
    onCardLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val slotShape = RoundedCornerShape(slotCorner)
    val slotPadHorizontal = if (compactCell) 3.dp else 5.dp
    val slotPadVertical = if (compactCell) 4.dp else 5.dp

    // Pure flat Material 3 tonal surfaces (identical to TileGrid4SlotComplicationCell)
    val inactiveSlotBg = scheme.surfaceContainerHigh
    val inactiveCircleBg = if (isDark) {
        lerp(scheme.surfaceContainerHigh, scheme.onSurface, 0.11f)
    } else {
        scheme.surfaceContainerLowest
    }
    val filledSlotBg = if (palette.primaryFill == scheme.primary) {
        scheme.surfaceContainerHigh
    } else {
        lerp(scheme.surfaceContainerHigh, palette.primaryFill, if (isDark) 0.14f else 0.10f)
    }

    if (app == null) {
        BoxWithConstraints(
            modifier = modifier
                .clip(slotShape)
                .background(inactiveSlotBg)
                .then(
                    if (isInteractive) {
                        Modifier.combinedClickable(
                            onClick = onConfigureApps,
                            onLongClick = onCardLongClick
                        )
                    } else Modifier
                )
                .padding(horizontal = slotPadHorizontal, vertical = slotPadVertical)
                .testTag("app_launcher_empty_slot_${tileId}_$slotIndex")
                .semantics {
                    contentDescription = "Empty app slot ${slotIndex + 1}, tap to pick app"
                },
            contentAlignment = Alignment.Center
        ) {
            val availableCircleSpace = minOf(maxWidth, (maxHeight - if (compactCell) 12.dp else 14.dp).coerceAtLeast(18.dp))
            val circleSize = ((availableCircleSpace * 0.74f).value * innerScale).coerceIn(18f, 44f).dp
            if (showEmptyHint) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(circleSize)
                                .aspectRatio(1f)
                                .clip(CircleShape)
                                .background(inactiveCircleBg)
                                .testTag("app_launcher_circle_tile_${tileId}_$slotIndex"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                tint = scheme.onSurfaceVariant,
                                modifier = Modifier.size((circleSize.value * 0.5f).dp)
                            )
                        }
                    }
                    if (showLabel) {
                        Text(
                            text = "App ${slotIndex + 1}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = ((if (compactCell) 8f else 9.5f) * innerScale).coerceIn(7.5f, 12.5f).sp,
                                lineHeight = ((if (compactCell) 9f else 10.5f) * innerScale).sp,
                                fontWeight = FontWeight.Medium,
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            ),
                            color = scheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("app_launcher_slot_label_${tileId}_$slotIndex")
                        )
                    }
                }
            }
        }
        return
    }

    val context = LocalContext.current
    val appIconBitmap: ImageBitmap? = remember(app.packageName) {
        runCatching {
            val drawable = context.packageManager.getApplicationIcon(app.packageName)
            drawableToImageBitmap(drawable, 72)
        }.getOrNull()
    }

    BoxWithConstraints(
        modifier = modifier
            .clip(slotShape)
            .background(filledSlotBg)
            .then(
                if (isInteractive) {
                    Modifier.combinedClickable(
                        onClick = { onLaunchApp(app) },
                        onLongClick = onCardLongClick
                    )
                } else Modifier
            )
            .padding(horizontal = slotPadHorizontal, vertical = slotPadVertical)
            .testTag("app_launcher_slot_${tileId}_$slotIndex")
            .semantics { contentDescription = "Launch ${app.label}" },
        contentAlignment = Alignment.Center
    ) {
        val availableCircleSpace = minOf(maxWidth, (maxHeight - if (compactCell) 12.dp else 14.dp).coerceAtLeast(18.dp))
        val circleSize = ((availableCircleSpace * 0.78f).value * innerScale).coerceIn(20f, 46f).dp
        Column(
            modifier = Modifier
                .fillMaxSize()
                .testTag("app_launcher_btn_${tileId}_${app.packageName}"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            if (showIcon) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(circleSize)
                            .aspectRatio(1f)
                            .clip(CircleShape)
                            .background(inactiveCircleBg)
                            .testTag("app_launcher_circle_tile_${tileId}_$slotIndex"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (appIconBitmap != null) {
                            Image(
                                bitmap = appIconBitmap,
                                contentDescription = app.label,
                                modifier = Modifier
                                    .size((circleSize.value * 0.66f).dp)
                                    .clip(CircleShape)
                            )
                        } else {
                            Text(
                                text = app.label.take(1).uppercase(),
                                fontSize = (circleSize.value * 0.40f).coerceIn(10f, 18f).sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.primaryFill
                            )
                        }
                    }
                }
            }
            if (showLabel) {
                Text(
                    text = app.label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = ((if (compactCell) 8.5f else 10f) * innerScale).coerceIn(8f, 13f).sp,
                        lineHeight = ((if (compactCell) 9.5f else 11f) * innerScale).sp,
                        fontWeight = FontWeight.SemiBold,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("app_launcher_slot_label_${tileId}_$slotIndex")
                )
            }
        }
    }
}

private fun drawableToImageBitmap(drawable: Drawable, sizePx: Int): ImageBitmap {
    if (drawable is BitmapDrawable && drawable.bitmap != null) {
        return drawable.bitmap.asImageBitmap()
    }
    val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    drawable.setBounds(0, 0, canvas.width, canvas.height)
    drawable.draw(canvas)
    return bmp.asImageBitmap()
}

// =============================================================================
// 4. Repetition Counter / Habit Tracker Complication Card
// =============================================================================

@Composable
fun HabitCounterComplicationCard(
    tileId: String,
    config: HabitCounterComplicationConfig,
    layoutMode: ComplicationWidgetLayoutMode,
    cornerDp: Float,
    accentColor: Color,
    inactiveTrackColor: Color,
    isInteractive: Boolean,
    showInsideLabel: Boolean = true,
    largeTileStyle: LargeTileCustomStyle? = null,
    isExtraLarge: Boolean = false,
    onIncrement: () -> Unit = {},
    onDecrement: () -> Unit = {},
    onIncrementBy5: () -> Unit = {},
    onReset: () -> Unit = {},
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
    val palette = rememberComplicationWidgetPalette(
        accentColor = accentColor,
        inactiveTrackColor = inactiveTrackColor,
        largeTileStyle = largeTileStyle,
        isDark = isDark,
        isActive = config.safeCount > 0
    )

    ComplicationWidgetCardSurface(
        palette = palette,
        cornerDp = cornerDp,
        isInteractive = isInteractive,
        semanticDescription = "Habit ${config.resolvedTitle} ${config.formattedValue}",
        tag = "habit_counter_complication_$tileId",
        onClick = onCardClick,
        onLongClick = onLongClick,
        modifier = modifier
    ) {
        val compact = maxHeight < 70.dp
        val extraLargeEff = isExtraLarge || maxWidth >= 230.dp || maxHeight >= 230.dp
        when (layoutMode) {
            ComplicationWidgetLayoutMode.HORIZONTAL -> {
                val infoBlock: @Composable () -> Unit = {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        if (showTitleEff) {
                            Text(
                                text = config.resolvedTitle,
                                fontSize = (11f * s).coerceIn(9f, 14.5f).sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.subtitleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (compElements.showValue) {
                            Text(
                                text = config.formattedValue,
                                fontSize = ((if (compact) 16f else 19f) * s).coerceIn(13f, 25f).sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = palette.titleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = TextStyle(
                                    fontFeatureSettings = "tnum",
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                )
                            )
                        }
                    }
                }
                val controlsBlock: @Composable () -> Unit = {
                    if (compElements.showSecondaryMeta) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            WidgetRoundActionChip(
                                icon = Icons.Default.Refresh,
                                contentDesc = "Reset ${config.resolvedTitle}",
                                bgColor = palette.trackFill,
                                iconColor = palette.titleColor,
                                sizeDp = if (compact) 30.dp else 34.dp,
                                isInteractive = isInteractive,
                                onClick = onReset,
                                tag = "habit_reset_$tileId"
                            )
                            WidgetRoundActionChip(
                                icon = Icons.Default.Add,
                                contentDesc = "Increment ${config.resolvedTitle}",
                                bgColor = palette.primaryFill,
                                iconColor = palette.onFillColor,
                                sizeDp = if (compact) 32.dp else 36.dp,
                                isInteractive = isInteractive,
                                onClick = onIncrement,
                                tag = "habit_inc_$tileId"
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp, vertical = if (compact) 6.dp else 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (compElements.flipArrangement) {
                        controlsBlock()
                        Box(modifier = Modifier.weight(1f)) { infoBlock() }
                    } else {
                        Box(modifier = Modifier.weight(1f)) { infoBlock() }
                        controlsBlock()
                    }
                }
            }

            ComplicationWidgetLayoutMode.VERTICAL -> {
                val titleText: @Composable () -> Unit = {
                    if (showTitleEff) {
                        Text(
                            text = config.resolvedTitle,
                            fontSize = (10.5f * s).coerceIn(8.5f, 14f).sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.subtitleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                val controlsCol: @Composable () -> Unit = {
                    if (compElements.showSecondaryMeta) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            WidgetRoundActionChip(
                                icon = Icons.Default.Add,
                                contentDesc = "Increment ${config.resolvedTitle}",
                                bgColor = palette.primaryFill,
                                iconColor = palette.onFillColor,
                                sizeDp = 34.dp,
                                isInteractive = isInteractive,
                                onClick = onIncrement,
                                tag = "habit_inc_$tileId"
                            )
                            WidgetRoundActionChip(
                                icon = Icons.Default.Refresh,
                                contentDesc = "Reset ${config.resolvedTitle}",
                                bgColor = palette.trackFill,
                                iconColor = palette.titleColor,
                                sizeDp = 28.dp,
                                isInteractive = isInteractive,
                                onClick = onReset,
                                tag = "habit_reset_$tileId"
                            )
                        }
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (compElements.flipArrangement) controlsCol() else titleText()
                    if (compElements.showValue) {
                        Text(
                            text = config.formattedValue,
                            fontSize = (18f * s).coerceIn(14f, 24f).sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.titleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                    }
                    if (compElements.flipArrangement) titleText() else controlsCol()
                }
            }

            ComplicationWidgetLayoutMode.EXPANDED -> {
                val headerRow: @Composable () -> Unit = {
                    if (compElements.showIcon || showTitleEff) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            if (compElements.showIcon) {
                                Box(
                                    modifier = Modifier
                                        .size((26f * s).coerceIn(22f, 34f).dp)
                                        .clip(CircleShape)
                                        .background(if (compElements.showSecondaryMeta) palette.iconContainerBg else Color.Transparent),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Repeat,
                                        contentDescription = null,
                                        tint = palette.primaryFill,
                                        modifier = Modifier.size((14f * s).coerceIn(12f, 19f).dp)
                                    )
                                }
                            }
                            if (showTitleEff) {
                                Text(
                                    text = config.resolvedTitle,
                                    fontSize = ((if (extraLargeEff) 14f else 12.5f) * s).coerceIn(10f, 18f).sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.titleColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (extraLargeEff && compElements.showSecondaryMeta) {
                                Text(
                                    text = "Step +${config.safeStep}",
                                    fontSize = (11f * s).coerceIn(9.5f, 14f).sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.primaryFill
                                )
                            }
                        }
                    }
                }
                val valueBlock: @Composable () -> Unit = {
                    if (compElements.showValue) {
                        Text(
                            text = config.formattedValue,
                            fontSize = ((if (extraLargeEff) 34f else 26f) * s).coerceIn(18f, 44f).sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.titleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(
                                fontFeatureSettings = "tnum",
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            )
                        )
                    }
                }
                val controlsRow: @Composable () -> Unit = {
                    if (compElements.showSecondaryMeta) {
                        if (extraLargeEff) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                WidgetPillTextAction(
                                    label = "-${config.safeStep}",
                                    bgColor = palette.trackFill,
                                    contentColor = palette.titleColor,
                                    isInteractive = isInteractive,
                                    onClick = onDecrement,
                                    tag = "habit_dec_$tileId",
                                    modifier = Modifier.weight(0.85f)
                                )
                                WidgetPillTextAction(
                                    label = "+${config.safeStep}",
                                    bgColor = palette.primaryFill,
                                    contentColor = palette.onFillColor,
                                    isInteractive = isInteractive,
                                    onClick = onIncrement,
                                    tag = "habit_inc_$tileId",
                                    modifier = Modifier.weight(1.2f)
                                )
                                WidgetPillTextAction(
                                    label = "+${config.safeStep * 5}",
                                    bgColor = palette.iconContainerBg,
                                    contentColor = palette.primaryFill,
                                    isInteractive = isInteractive,
                                    onClick = onIncrementBy5,
                                    tag = "habit_inc5_$tileId",
                                    modifier = Modifier.weight(0.95f)
                                )
                                WidgetRoundActionChip(
                                    icon = Icons.Default.Refresh,
                                    contentDesc = "Reset ${config.resolvedTitle}",
                                    bgColor = palette.trackFill,
                                    iconColor = palette.titleColor,
                                    sizeDp = 38.dp,
                                    isInteractive = isInteractive,
                                    onClick = onReset,
                                    tag = "habit_reset_$tileId"
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(34.dp)
                                        .clip(CircleShape)
                                        .background(palette.primaryFill)
                                        .then(
                                            if (isInteractive) {
                                                Modifier.clickable(
                                                    interactionSource = remember { MutableInteractionSource() },
                                                    indication = null,
                                                    onClick = onIncrement
                                                )
                                            } else Modifier
                                        )
                                        .testTag("habit_inc_$tileId"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "+${config.safeStep}",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.onFillColor
                                    )
                                }
                                WidgetRoundActionChip(
                                    icon = Icons.Default.Refresh,
                                    contentDesc = "Reset ${config.resolvedTitle}",
                                    bgColor = palette.trackFill,
                                    iconColor = palette.titleColor,
                                    sizeDp = 34.dp,
                                    isInteractive = isInteractive,
                                    onClick = onReset,
                                    tag = "habit_reset_$tileId"
                                )
                            }
                        }
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(if (extraLargeEff) 14.dp else 12.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    if (compElements.flipArrangement) {
                        controlsRow()
                        valueBlock()
                        headerRow()
                    } else {
                        headerRow()
                        valueBlock()
                        controlsRow()
                    }
                }
            }
        }
    }
}

// =============================================================================
// 5. Progress Bar / Goal Complication Card
// =============================================================================

@Composable
fun GoalProgressComplicationCard(
    tileId: String,
    config: GoalProgressComplicationConfig,
    layoutMode: ComplicationWidgetLayoutMode,
    cornerDp: Float,
    accentColor: Color,
    inactiveTrackColor: Color,
    isInteractive: Boolean,
    showInsideLabel: Boolean = true,
    largeTileStyle: LargeTileCustomStyle? = null,
    isExtraLarge: Boolean = false,
    onIncrement: () -> Unit = {},
    onDecrement: () -> Unit = {},
    onIncrementBy5: () -> Unit = {},
    onReset: () -> Unit = {},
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
    val barH = compElements.indicatorThickness.barHeightDp
    val palette = rememberComplicationWidgetPalette(
        accentColor = accentColor,
        inactiveTrackColor = inactiveTrackColor,
        largeTileStyle = largeTileStyle,
        isDark = isDark,
        isActive = config.isCompleted || config.safeCurrent > 0
    )

    ComplicationWidgetCardSurface(
        palette = palette,
        cornerDp = cornerDp,
        isInteractive = isInteractive,
        semanticDescription = "Goal ${config.resolvedTitle} ${config.formattedRatio} ${config.percent}%",
        tag = "goal_progress_complication_$tileId",
        onClick = onCardClick,
        onLongClick = onLongClick,
        modifier = modifier
    ) {
        val compact = maxHeight < 70.dp
        val extraLargeEff = isExtraLarge || maxWidth >= 230.dp || maxHeight >= 230.dp
        when (layoutMode) {
            ComplicationWidgetLayoutMode.HORIZONTAL -> {
                val infoCol: @Composable () -> Unit = {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (showTitleEff || compElements.showValue) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                if (showTitleEff) {
                                    Text(
                                        text = config.resolvedTitle,
                                        fontSize = (11.5f * s).coerceIn(9.5f, 15f).sp,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.titleColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (compElements.showValue) {
                                    Text(
                                        text = config.formattedRatio,
                                        fontSize = (11f * s).coerceIn(9.5f, 14.5f).sp,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.primaryFill,
                                        style = TextStyle(fontFeatureSettings = "tnum")
                                    )
                                }
                            }
                        }
                        if (compElements.showIndicator) {
                            LinearMetricBar(
                                progress = config.progress,
                                fillColor = palette.primaryFill,
                                trackColor = palette.trackFill,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(if (compact) barH.coerceAtMost(7.dp) else barH)
                            )
                        }
                    }
                }
                val buttonsRow: @Composable () -> Unit = {
                    if (compElements.showSecondaryMeta) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            WidgetRoundActionChip(
                                icon = Icons.Default.Remove,
                                contentDesc = "Decrease ${config.resolvedTitle}",
                                bgColor = palette.trackFill,
                                iconColor = palette.titleColor,
                                sizeDp = if (compact) 28.dp else 32.dp,
                                isInteractive = isInteractive,
                                onClick = onDecrement,
                                tag = "goal_dec_$tileId"
                            )
                            WidgetRoundActionChip(
                                icon = Icons.Default.Add,
                                contentDesc = "Increase ${config.resolvedTitle}",
                                bgColor = palette.primaryFill,
                                iconColor = palette.onFillColor,
                                sizeDp = if (compact) 28.dp else 32.dp,
                                isInteractive = isInteractive,
                                onClick = onIncrement,
                                tag = "goal_inc_$tileId"
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp, vertical = if (compact) 6.dp else 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (compElements.flipArrangement) {
                        buttonsRow()
                        Box(modifier = Modifier.weight(1f)) { infoCol() }
                    } else {
                        Box(modifier = Modifier.weight(1f)) { infoCol() }
                        buttonsRow()
                    }
                }
            }

            ComplicationWidgetLayoutMode.VERTICAL -> {
                val titleText: @Composable () -> Unit = {
                    if (showTitleEff) {
                        Text(
                            text = config.resolvedTitle,
                            fontSize = (10f * s).coerceIn(8.5f, 13.5f).sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.subtitleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                val buttonsRow: @Composable () -> Unit = {
                    if (compElements.showSecondaryMeta) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            WidgetRoundActionChip(
                                icon = Icons.Default.Remove,
                                contentDesc = "Decrease ${config.resolvedTitle}",
                                bgColor = palette.trackFill,
                                iconColor = palette.titleColor,
                                sizeDp = 28.dp,
                                isInteractive = isInteractive,
                                onClick = onDecrement,
                                tag = "goal_dec_$tileId"
                            )
                            WidgetRoundActionChip(
                                icon = Icons.Default.Add,
                                contentDesc = "Increase ${config.resolvedTitle}",
                                bgColor = palette.primaryFill,
                                iconColor = palette.onFillColor,
                                sizeDp = 28.dp,
                                isInteractive = isInteractive,
                                onClick = onIncrement,
                                tag = "goal_inc_$tileId"
                            )
                        }
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (compElements.flipArrangement) buttonsRow() else titleText()
                    if (compElements.showValue) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "${config.percent}%",
                                fontSize = (16f * s).coerceIn(13f, 22f).sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = palette.titleColor,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                            Text(
                                text = config.formattedRatio,
                                fontSize = (10f * s).coerceIn(8.5f, 13f).sp,
                                color = palette.subtitleColor,
                                maxLines = 1
                            )
                        }
                    }
                    if (compElements.showIndicator) {
                        LinearMetricBar(
                            progress = config.progress,
                            fillColor = palette.primaryFill,
                            trackColor = palette.trackFill,
                            modifier = Modifier.fillMaxWidth().height(barH)
                        )
                    }
                    if (compElements.flipArrangement) titleText() else buttonsRow()
                }
            }

            ComplicationWidgetLayoutMode.EXPANDED -> {
                val headerRow: @Composable () -> Unit = {
                    if (compElements.showIcon || showTitleEff || compElements.showValue) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                if (compElements.showIcon) {
                                    Box(
                                        modifier = Modifier
                                            .size((26f * s).coerceIn(22f, 34f).dp)
                                            .clip(CircleShape)
                                            .background(if (compElements.showSecondaryMeta) palette.iconContainerBg else Color.Transparent),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Flag,
                                            contentDescription = null,
                                            tint = palette.primaryFill,
                                            modifier = Modifier.size((14f * s).coerceIn(12f, 19f).dp)
                                        )
                                    }
                                }
                                if (showTitleEff) {
                                    Text(
                                        text = config.resolvedTitle,
                                        fontSize = ((if (extraLargeEff) 14f else 12.5f) * s).coerceIn(10f, 18f).sp,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.titleColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (compElements.showValue) {
                                Text(
                                    text = "${config.percent}%",
                                    fontSize = ((if (extraLargeEff) 14f else 12f) * s).coerceIn(10f, 18f).sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = palette.primaryFill,
                                    style = TextStyle(fontFeatureSettings = "tnum")
                                )
                            }
                        }
                    }
                }
                val meterBlock: @Composable () -> Unit = {
                    Column(verticalArrangement = Arrangement.spacedBy(if (extraLargeEff) 8.dp else 5.dp)) {
                        if (compElements.showValue) {
                            Text(
                                text = config.formattedRatio,
                                fontSize = ((if (extraLargeEff) 26f else 20f) * s).coerceIn(15f, 34f).sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = palette.titleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                        }
                        if (compElements.showIndicator) {
                            LinearMetricBar(
                                progress = config.progress,
                                fillColor = palette.primaryFill,
                                trackColor = palette.trackFill,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(if (extraLargeEff) (barH + 2.dp) else barH)
                            )
                        }
                    }
                }
                val controlsRow: @Composable () -> Unit = {
                    if (compElements.showSecondaryMeta) {
                        if (extraLargeEff) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                WidgetPillTextAction(
                                    label = "-${config.safeStep}",
                                    bgColor = palette.trackFill,
                                    contentColor = palette.titleColor,
                                    isInteractive = isInteractive,
                                    onClick = onDecrement,
                                    tag = "goal_dec_$tileId",
                                    modifier = Modifier.weight(0.85f)
                                )
                                WidgetPillTextAction(
                                    label = "+${config.safeStep}",
                                    bgColor = palette.primaryFill,
                                    contentColor = palette.onFillColor,
                                    isInteractive = isInteractive,
                                    onClick = onIncrement,
                                    tag = "goal_inc_$tileId",
                                    modifier = Modifier.weight(1.15f)
                                )
                                WidgetPillTextAction(
                                    label = "+${config.safeStep * 5}",
                                    bgColor = palette.iconContainerBg,
                                    contentColor = palette.primaryFill,
                                    isInteractive = isInteractive,
                                    onClick = onIncrementBy5,
                                    tag = "goal_inc5_$tileId",
                                    modifier = Modifier.weight(0.95f)
                                )
                                WidgetRoundActionChip(
                                    icon = Icons.Default.Refresh,
                                    contentDesc = "Reset ${config.resolvedTitle}",
                                    bgColor = palette.trackFill,
                                    iconColor = palette.titleColor,
                                    sizeDp = 38.dp,
                                    isInteractive = isInteractive,
                                    onClick = onReset,
                                    tag = "goal_reset_$tileId"
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(32.dp)
                                        .clip(CircleShape)
                                        .background(palette.trackFill)
                                        .then(
                                            if (isInteractive) {
                                                Modifier.clickable(
                                                    interactionSource = remember { MutableInteractionSource() },
                                                    indication = null,
                                                    onClick = onDecrement
                                                )
                                            } else Modifier
                                        )
                                        .testTag("goal_dec_$tileId"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Remove,
                                        contentDescription = "Decrease ${config.resolvedTitle}",
                                        tint = palette.titleColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(32.dp)
                                        .clip(CircleShape)
                                        .background(palette.primaryFill)
                                        .then(
                                            if (isInteractive) {
                                                Modifier.clickable(
                                                    interactionSource = remember { MutableInteractionSource() },
                                                    indication = null,
                                                    onClick = onIncrement
                                                )
                                            } else Modifier
                                        )
                                        .testTag("goal_inc_$tileId"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "Increase ${config.resolvedTitle}",
                                        tint = palette.onFillColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(if (extraLargeEff) 14.dp else 12.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    if (compElements.flipArrangement) {
                        controlsRow()
                        meterBlock()
                        headerRow()
                    } else {
                        headerRow()
                        meterBlock()
                        controlsRow()
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetPillTextAction(
    label: String,
    bgColor: Color,
    contentColor: Color,
    isInteractive: Boolean,
    onClick: () -> Unit,
    tag: String,
    icon: ImageVector? = null,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(if (compact) 30.dp else 38.dp)
            .clip(CircleShape)
            .background(bgColor)
            .then(
                if (isInteractive) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onClick
                    )
                } else Modifier
            )
            .padding(horizontal = if (compact) 10.dp else 10.dp)
            .semantics { contentDescription = label }
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(if (compact) 13.dp else 15.dp)
            )
        }
        Text(
            text = label,
            fontSize = if (compact) 11.sp else 12.sp,
            fontWeight = FontWeight.Bold,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
        )
    }
}

@Composable
private fun WidgetRoundActionChip(
    icon: ImageVector,
    contentDesc: String,
    bgColor: Color,
    iconColor: Color,
    sizeDp: Dp,
    isInteractive: Boolean,
    onClick: () -> Unit,
    tag: String
) {
    Box(
        modifier = Modifier
            .size(sizeDp)
            .clip(CircleShape)
            .background(bgColor)
            .then(
                if (isInteractive) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onClick
                    )
                } else Modifier
            )
            .semantics { contentDescription = contentDesc }
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconColor,
            modifier = Modifier.size((sizeDp.value * 0.52f).dp)
        )
    }
}
