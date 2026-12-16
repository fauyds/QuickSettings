package com.example.ui.overlay

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import com.example.system.ComplicationDataHub
import com.example.system.ComplicationMicroWindowType
import com.example.ui.theme.LocalIsDarkTheme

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
    val snapshot by ComplicationDataHub.snapshot.collectAsState()

    val notesCfg = snapshot.notesFor(tile.id)
    val checklistCfg = snapshot.checklistFor(tile.id)
    val launcherCfg = snapshot.appLauncherFor(tile.id)
    val habitCfg = snapshot.habitCounterFor(tile.id)
    val goalCfg = snapshot.goalProgressFor(tile.id)

    val (fallbackLabel, outsideSub) = when (kind) {
        RichComplicationWidgetKind.NOTES -> notesCfg.resolvedTitle to notesCfg.previewLine
        RichComplicationWidgetKind.CHECKLIST -> checklistCfg.resolvedTitle to checklistCfg.compactSubline
        RichComplicationWidgetKind.APP_LAUNCHER -> launcherCfg.resolvedTitle to launcherCfg.compactSubline
        RichComplicationWidgetKind.HABIT_COUNTER -> habitCfg.resolvedTitle to habitCfg.formattedValue
        RichComplicationWidgetKind.GOAL_PROGRESS -> goalCfg.resolvedTitle to goalCfg.formattedRatio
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
                onToggleItem = { itemId ->
                    if (isInteractive) ComplicationDataHub.toggleChecklistItem(tile.id, itemId) else onClick()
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
                onIncrement = {
                    if (isInteractive) ComplicationDataHub.incrementHabitCounter(tile.id) else onClick()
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
                onIncrement = {
                    if (isInteractive) ComplicationDataHub.incrementGoalProgress(tile.id) else onClick()
                },
                onDecrement = {
                    if (isInteractive) ComplicationDataHub.decrementGoalProgress(tile.id) else onClick()
                },
                onCardClick = {
                    if (isInteractive) ComplicationDataHub.openMicroWindow(ComplicationMicroWindowType.GOAL_PROGRESS, tile.id) else onClick()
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
    onCardClick: () -> Unit = {},
    onLongClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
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
        when (layoutMode) {
            ComplicationWidgetLayoutMode.HORIZONTAL -> {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp, vertical = if (compact) 6.dp else 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (compact) 28.dp else 32.dp)
                            .clip(CircleShape)
                            .background(palette.iconContainerBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Description,
                            contentDescription = null,
                            tint = palette.primaryFill,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (showInsideLabel) {
                            Text(
                                text = config.resolvedTitle,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.titleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                            )
                        }
                        Text(
                            text = config.previewLine,
                            fontSize = if (compact) 11.sp else 12.sp,
                            fontWeight = if (config.hasContent) FontWeight.Medium else FontWeight.Normal,
                            color = palette.subtitleColor,
                            maxLines = if (compact) 1 else 2,
                            overflow = TextOverflow.Ellipsis,
                            lineHeight = 14.sp
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit note",
                        tint = palette.subtitleColor.copy(alpha = 0.7f),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            ComplicationWidgetLayoutMode.VERTICAL -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(palette.iconContainerBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Description,
                            contentDescription = null,
                            tint = palette.primaryFill,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f).padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (showInsideLabel) {
                            Text(
                                text = config.resolvedTitle,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.titleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                        }
                        Text(
                            text = config.previewLine,
                            fontSize = 10.5.sp,
                            color = palette.subtitleColor,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            lineHeight = 13.sp
                        )
                    }
                    Text(
                        text = if (config.hasContent) "Edit" else "Write",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.primaryFill
                    )
                }
            }

            ComplicationWidgetLayoutMode.EXPANDED -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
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
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(palette.iconContainerBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Description,
                                    contentDescription = null,
                                    tint = palette.primaryFill,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            if (showInsideLabel) {
                                Text(
                                    text = config.resolvedTitle,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.titleColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit note",
                            tint = palette.primaryFill,
                            modifier = Modifier.size(14.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(top = 6.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.trackFill.copy(alpha = 0.45f))
                            .padding(8.dp),
                        contentAlignment = Alignment.TopStart
                    ) {
                        Text(
                            text = config.body.trim().ifEmpty { "Tap to jot down a quick note..." },
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            color = if (config.hasContent) palette.titleColor else palette.subtitleColor,
                            maxLines = 5,
                            overflow = TextOverflow.Ellipsis
                        )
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
    onToggleItem: (String) -> Unit = {},
    onCardClick: () -> Unit = {},
    onLongClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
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
        when (layoutMode) {
            ComplicationWidgetLayoutMode.HORIZONTAL -> {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp, vertical = if (compact) 6.dp else 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (compact) 28.dp else 32.dp)
                            .clip(CircleShape)
                            .background(palette.iconContainerBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Checklist,
                            contentDescription = null,
                            tint = palette.primaryFill,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            if (showInsideLabel) {
                                Text(
                                    text = config.resolvedTitle,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.titleColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Text(
                                text = config.compactSubline,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.primaryFill
                            )
                        }
                        val nextItem = config.items.firstOrNull { !it.isChecked } ?: config.items.firstOrNull()
                        if (nextItem != null) {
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
                                    fontSize = 11.sp,
                                    color = palette.subtitleColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textDecoration = if (nextItem.isChecked) TextDecoration.LineThrough else TextDecoration.None
                                )
                            }
                        } else {
                            LinearMetricBar(
                                progress = config.progress,
                                fillColor = palette.primaryFill,
                                trackColor = palette.trackFill,
                                modifier = Modifier.fillMaxWidth().height(5.dp)
                            )
                        }
                    }
                }
            }

            ComplicationWidgetLayoutMode.VERTICAL -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(palette.iconContainerBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Checklist,
                            contentDescription = null,
                            tint = palette.primaryFill,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = config.compactSubline,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.titleColor
                        )
                        if (showInsideLabel) {
                            Text(
                                text = config.resolvedTitle,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.subtitleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    LinearMetricBar(
                        progress = config.progress,
                        fillColor = palette.primaryFill,
                        trackColor = palette.trackFill,
                        modifier = Modifier.fillMaxWidth().height(6.dp)
                    )
                }
            }

            ComplicationWidgetLayoutMode.EXPANDED -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(11.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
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
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(palette.iconContainerBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Checklist,
                                    contentDescription = null,
                                    tint = palette.primaryFill,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            if (showInsideLabel) {
                                Text(
                                    text = config.resolvedTitle,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.titleColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Text(
                            text = config.compactSubline,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.primaryFill
                        )
                    }

                    LinearMetricBar(
                        progress = config.progress,
                        fillColor = palette.primaryFill,
                        trackColor = palette.trackFill,
                        modifier = Modifier.fillMaxWidth().height(5.dp)
                    )

                    if (config.items.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Tap to add tasks",
                                fontSize = 11.5.sp,
                                color = palette.subtitleColor
                            )
                        }
                    } else {
                        val visibleItems = config.items.take(3)
                        Column(
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            visibleItems.forEach { item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(palette.trackFill.copy(alpha = 0.35f))
                                        .then(
                                            if (isInteractive) {
                                                Modifier.clickable(
                                                    interactionSource = remember { MutableInteractionSource() },
                                                    indication = null
                                                ) { onToggleItem(item.id) }
                                            } else Modifier
                                        )
                                        .padding(horizontal = 7.dp, vertical = 4.dp)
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
                                        fontSize = 11.sp,
                                        color = if (item.isChecked) palette.subtitleColor.copy(alpha = 0.7f) else palette.titleColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textDecoration = if (item.isChecked) TextDecoration.LineThrough else TextDecoration.None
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
// 3. App Launcher Complication Card
// =============================================================================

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
    onLaunchApp: (AppLauncherShortcut) -> Unit = {},
    onCardClick: () -> Unit = {},
    onLongClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val apps = config.normalizedApps
    val palette = rememberComplicationWidgetPalette(
        accentColor = accentColor,
        inactiveTrackColor = inactiveTrackColor,
        largeTileStyle = largeTileStyle,
        isDark = isDark,
        isActive = apps.isNotEmpty()
    )

    ComplicationWidgetCardSurface(
        palette = palette,
        cornerDp = cornerDp,
        isInteractive = isInteractive,
        semanticDescription = "App Launcher ${config.resolvedTitle} ${config.compactSubline}",
        tag = "app_launcher_complication_$tileId",
        onClick = onCardClick,
        onLongClick = onLongClick,
        modifier = modifier
    ) {
        if (apps.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(palette.iconContainerBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Apps,
                        contentDescription = null,
                        tint = palette.primaryFill,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (showInsideLabel) config.resolvedTitle else "Apps",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Tap to pick apps",
                    fontSize = 10.sp,
                    color = palette.subtitleColor,
                    maxLines = 1
                )
            }
        } else {
            when (layoutMode) {
                ComplicationWidgetLayoutMode.HORIZONTAL -> {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        apps.forEach { app ->
                            AppShortcutTileButton(
                                app = app,
                                showLabel = false,
                                isInteractive = isInteractive,
                                palette = palette,
                                onClick = { onLaunchApp(app) },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .testTag("app_launcher_btn_${tileId}_${app.packageName}")
                            )
                        }
                    }
                }

                ComplicationWidgetLayoutMode.VERTICAL -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 6.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        apps.take(3).forEach { app ->
                            AppShortcutTileButton(
                                app = app,
                                showLabel = false,
                                isInteractive = isInteractive,
                                palette = palette,
                                onClick = { onLaunchApp(app) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .testTag("app_launcher_btn_${tileId}_${app.packageName}")
                            )
                        }
                    }
                }

                ComplicationWidgetLayoutMode.EXPANDED -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (showInsideLabel) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = config.resolvedTitle,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.titleColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.Default.Apps,
                                    contentDescription = null,
                                    tint = palette.primaryFill,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                        val topRow = apps.take(2)
                        val bottomRow = apps.drop(2).take(2)
                        Row(
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            topRow.forEach { app ->
                                AppShortcutTileButton(
                                    app = app,
                                    showLabel = true,
                                    isInteractive = isInteractive,
                                    palette = palette,
                                    onClick = { onLaunchApp(app) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .testTag("app_launcher_btn_${tileId}_${app.packageName}")
                                )
                            }
                        }
                        if (bottomRow.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                bottomRow.forEach { app ->
                                    AppShortcutTileButton(
                                        app = app,
                                        showLabel = true,
                                        isInteractive = isInteractive,
                                        palette = palette,
                                        onClick = { onLaunchApp(app) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .testTag("app_launcher_btn_${tileId}_${app.packageName}")
                                    )
                                }
                                if (bottomRow.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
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
private fun AppShortcutTileButton(
    app: AppLauncherShortcut,
    showLabel: Boolean,
    isInteractive: Boolean,
    palette: ComplicationWidgetPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appIconBitmap: ImageBitmap? = remember(app.packageName) {
        runCatching {
            val drawable = context.packageManager.getApplicationIcon(app.packageName)
            drawableToImageBitmap(drawable, 72)
        }.getOrNull()
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(palette.trackFill.copy(alpha = 0.45f))
            .then(
                if (isInteractive) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onClick
                    )
                } else Modifier
            )
            .semantics { contentDescription = "Launch ${app.label}" }
            .padding(horizontal = 4.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (appIconBitmap != null) {
            Image(
                bitmap = appIconBitmap,
                contentDescription = app.label,
                modifier = Modifier
                    .size(if (showLabel) 24.dp else 26.dp)
                    .clip(RoundedCornerShape(7.dp))
            )
        } else {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(palette.iconContainerBg),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = app.label.take(1).uppercase(),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.primaryFill
                )
            }
        }
        if (showLabel) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = app.label,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Medium,
                color = palette.titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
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
    onIncrement: () -> Unit = {},
    onReset: () -> Unit = {},
    onCardClick: () -> Unit = {},
    onLongClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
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
        when (layoutMode) {
            ComplicationWidgetLayoutMode.HORIZONTAL -> {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp, vertical = if (compact) 6.dp else 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (showInsideLabel) {
                            Text(
                                text = config.resolvedTitle,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.subtitleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = config.formattedValue,
                            fontSize = if (compact) 16.sp else 19.sp,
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

            ComplicationWidgetLayoutMode.VERTICAL -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (showInsideLabel) {
                        Text(
                            text = config.resolvedTitle,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.subtitleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                    Text(
                        text = config.formattedValue,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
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

            ComplicationWidgetLayoutMode.EXPANDED -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(palette.iconContainerBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Repeat,
                                contentDescription = null,
                                tint = palette.primaryFill,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        if (showInsideLabel) {
                            Text(
                                text = config.resolvedTitle,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.titleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Text(
                        text = config.formattedValue,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(
                            fontFeatureSettings = "tnum",
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        )
                    )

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
    onIncrement: () -> Unit = {},
    onDecrement: () -> Unit = {},
    onCardClick: () -> Unit = {},
    onLongClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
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
        when (layoutMode) {
            ComplicationWidgetLayoutMode.HORIZONTAL -> {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp, vertical = if (compact) 6.dp else 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            if (showInsideLabel) {
                                Text(
                                    text = config.resolvedTitle,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.titleColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Text(
                                text = config.formattedRatio,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.primaryFill,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                        }
                        LinearMetricBar(
                            progress = config.progress,
                            fillColor = palette.primaryFill,
                            trackColor = palette.trackFill,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (compact) 6.dp else 7.dp)
                        )
                    }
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

            ComplicationWidgetLayoutMode.VERTICAL -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (showInsideLabel) {
                        Text(
                            text = config.resolvedTitle,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.subtitleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "${config.percent}%",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.titleColor,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                        Text(
                            text = config.formattedRatio,
                            fontSize = 10.sp,
                            color = palette.subtitleColor,
                            maxLines = 1
                        )
                    }
                    LinearMetricBar(
                        progress = config.progress,
                        fillColor = palette.primaryFill,
                        trackColor = palette.trackFill,
                        modifier = Modifier.fillMaxWidth().height(6.dp)
                    )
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

            ComplicationWidgetLayoutMode.EXPANDED -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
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
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(palette.iconContainerBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Flag,
                                    contentDescription = null,
                                    tint = palette.primaryFill,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            if (showInsideLabel) {
                                Text(
                                    text = config.resolvedTitle,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.titleColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Text(
                            text = "${config.percent}%",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.primaryFill,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            text = config.formattedRatio,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.titleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                        LinearMetricBar(
                            progress = config.progress,
                            fillColor = palette.primaryFill,
                            trackColor = palette.trackFill,
                            modifier = Modifier.fillMaxWidth().height(8.dp)
                        )
                    }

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
