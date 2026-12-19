package com.example.ui.overlay

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.example.ui.theme.ExpressiveTheme
import com.example.ui.theme.LocalIsDarkTheme
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

internal data class ExpressiveTabItem<T>(
    val value: T,
    val label: String,
    val icon: ImageVector,
    val hasDot: Boolean = false,
    val testTag: String
)

internal data class ExpressiveCategoryItem(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val summary: String? = null,
    val hasOverride: Boolean = false,
    val testTag: String,
    val content: @Composable ColumnScope.() -> Unit
)

/**
 * Pure helper computing the target corner radius for a category icon button.
 * - Collapsed/inactive: full circle (`buttonSizeDp / 2f`, i.e., `26.dp` for a `52.dp` button)
 * - Expanded/active: `12.dp` rounded square
 */
internal fun resolveCategoryButtonCornerRadiusDp(
    isExpanded: Boolean,
    buttonSizeDp: Dp = 48.dp
): Dp = if (isExpanded) {
    if (buttonSizeDp >= 46.dp) 12.dp else 11.dp
} else (buttonSizeDp / 2f)

/**
 * Pure toggle state transition helper for single-open category selection.
 * - Tapping an inactive category opens it (and implicitly closes any other open category).
 * - Tapping the currently active category collapses it (`null`).
 */
internal fun nextExpandedCategoryId(
    currentExpandedId: String?,
    tappedCategoryId: String
): String? = if (currentExpandedId == tappedCategoryId) null else tappedCategoryId

/**
 * Resolves elevated safe bottom padding using [com.example.system.NavigationBarDetector],
 * raising bottom sheet controls even higher above navigation bars or gesture handles.
 */
@Composable
internal fun rememberSafeNavigationBarBottomPadding(extraElevationDp: Dp = 0.dp): Dp {
    return com.example.system.rememberSafeNavigationBarBottomPadding(extraElevationDp = extraElevationDp)
}

internal fun expressiveGroupedCardShape(
    index: Int,
    count: Int,
    outerDp: Dp = 16.dp,
    innerDp: Dp = 4.dp
): RoundedCornerShape {
    return when {
        count <= 1 -> RoundedCornerShape(outerDp)
        index == 0 -> RoundedCornerShape(
            topStart = outerDp,
            topEnd = outerDp,
            bottomStart = innerDp,
            bottomEnd = innerDp
        )
        index == count - 1 -> RoundedCornerShape(
            topStart = innerDp,
            topEnd = innerDp,
            bottomStart = outerDp,
            bottomEnd = outerDp
        )
        else -> RoundedCornerShape(innerDp)
    }
}

/**
 * Expressive animated switch that adds lively spring scale physics on press and state transitions
 * while preserving full standard Switch appearance, colors, and accessibility semantics.
 */
@Composable
internal fun ExpressiveAnimatedSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: SwitchColors = SwitchDefaults.colors(
        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
        checkedTrackColor = MaterialTheme.colorScheme.primary
    )
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.88f
            checked -> 1.04f
            else -> 1.0f
        },
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 460f),
        label = "switch_spring_scale"
    )
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        enabled = enabled,
        colors = colors,
        interactionSource = interactionSource,
        modifier = modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
    )
}

/**
 * Shared Material 3 Expressive bottom sheet container for both per-tile and global tile customization.
 *
 * Layout hierarchy (top to bottom):
 * 1. Swipe-to-dismiss drag handle + Editorial Header with Reset & Done pill actions
 * 2. Optional secondary header action strip (e.g., "Apply to others")
 * 3. Pinned Live Preview Stage + Segmented Tab Bar + Optional Notice Banner
 * 4. Single-open Expandable Options Panel directly above the bottom icon dock
 * 5. Fixed, horizontally scrollable Bottom Row of morphing Circular <-> 12dp Rounded Square Category Icon Buttons
 */
@Composable
internal fun <T> ExpressiveCustomizeBottomSheetShell(
    animationKey: Any,
    tabKey: Any,
    title: String,
    subtitle: String,
    isEdited: Boolean,
    editedBadgeTestTag: String,
    sheetTestTag: String,
    dragHandleTestTag: String,
    optionsPanelTestTag: String,
    categoryBarTestTag: String,
    showReset: Boolean,
    resetLabel: String = "Reset",
    resetBtnTestTag: String,
    doneBtnTestTag: String,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
    categories: List<ExpressiveCategoryItem>,
    headerSecondaryAction: (@Composable RowScope.() -> Unit)? = null,
    topNotice: (@Composable () -> Unit)? = null,
    pinnedPreview: @Composable (adaptivePreviewMaxHeightDp: Dp) -> Unit,
    pinnedTabs: @Composable () -> Unit = {},
    tabs: List<ExpressiveTabItem<T>> = emptyList(),
    selectedTab: T? = null,
    onSelectTab: ((T) -> Unit)? = null,
    tabBarTestTag: String = "",
    embeddedInSplitPane: Boolean = false,
    landscapePreviewCategory: ExpressiveCategoryItem? = null,
    openTrigger: Int = 0,
    expandCategoryTrigger: Int = 0
) {
    val scheme = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val entranceOffsetPx = remember(animationKey) { Animatable(84f) }
    val dragOffsetPx = remember(animationKey) { Animatable(0f) }
    val dismissThresholdPx = with(density) { 92.dp.toPx() }

    val effectiveCategories = remember(embeddedInSplitPane, landscapePreviewCategory, categories) {
        if (embeddedInSplitPane && landscapePreviewCategory != null) {
            listOf(landscapePreviewCategory) + categories
        } else {
            categories
        }
    }

    val defaultSplitCategoryId = remember(effectiveCategories) {
        effectiveCategories.firstOrNull { it.id != "preview" }?.id
            ?: effectiveCategories.firstOrNull()?.id
    }

    var expandedCategoryId by remember(animationKey, tabKey, embeddedInSplitPane) {
        mutableStateOf(if (embeddedInSplitPane) defaultSplitCategoryId else null)
    }

    LaunchedEffect(openTrigger, embeddedInSplitPane) {
        if (embeddedInSplitPane && openTrigger > 0) {
            expandedCategoryId = defaultSplitCategoryId
        }
    }

    LaunchedEffect(expandCategoryTrigger) {
        if (expandCategoryTrigger > 0) {
            expandedCategoryId = defaultSplitCategoryId
        }
    }

    // Clear active category if the category list changes and no longer contains it
    LaunchedEffect(effectiveCategories) {
        if (expandedCategoryId != null && effectiveCategories.none { it.id == expandedCategoryId }) {
            expandedCategoryId = if (embeddedInSplitPane) defaultSplitCategoryId else null
        }
    }

    LaunchedEffect(animationKey, embeddedInSplitPane) {
        if (!embeddedInSplitPane) {
            entranceOffsetPx.animateTo(
                targetValue = 0f,
                animationSpec = spring(dampingRatio = 0.86f, stiffness = 420f)
            )
        }
    }

    val activeCategory = remember(effectiveCategories, expandedCategoryId) {
        expandedCategoryId?.let { id -> effectiveCategories.firstOrNull { it.id == id } }
    }

    if (embeddedInSplitPane) {
        ExpressiveLandscapeSplitCustomizerContent(
            animationKey = animationKey,
            tabKey = tabKey,
            title = title,
            subtitle = subtitle,
            isEdited = isEdited,
            editedBadgeTestTag = editedBadgeTestTag,
            sheetTestTag = sheetTestTag,
            optionsPanelTestTag = optionsPanelTestTag,
            categoryBarTestTag = categoryBarTestTag,
            showReset = showReset,
            resetLabel = resetLabel,
            resetBtnTestTag = resetBtnTestTag,
            doneBtnTestTag = doneBtnTestTag,
            onReset = onReset,
            onDismiss = onDismiss,
            categories = effectiveCategories,
            expandedCategoryId = expandedCategoryId,
            activeCategory = activeCategory,
            onSelectCategory = { nextId ->
                expandedCategoryId = nextId
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            },
            headerSecondaryAction = headerSecondaryAction,
            topNotice = topNotice,
            tabs = tabs,
            selectedTab = selectedTab,
            onSelectTab = onSelectTab,
            tabBarTestTag = tabBarTestTag
        )
        return
    }

    val hostView = LocalView.current
    val configuration = LocalConfiguration.current
    val rootView = hostView.rootView

    var hostSizePx by remember(rootView, configuration) {
        mutableStateOf(
            if (rootView.width > 0 && rootView.height > 0) {
                IntSize(rootView.width, rootView.height)
            } else {
                with(density) {
                    IntSize(
                        configuration.screenWidthDp.dp.roundToPx().coerceAtLeast(1),
                        configuration.screenHeightDp.dp.roundToPx().coerceAtLeast(1)
                    )
                }
            }
        )
    }
    DisposableEffect(rootView) {
        if (rootView.width > 0 && rootView.height > 0) {
            val current = IntSize(rootView.width, rootView.height)
            if (hostSizePx != current) hostSizePx = current
        }
        val listener = View.OnLayoutChangeListener { _, left, top, right, bottom, _, _, _, _ ->
            val w = right - left
            val h = bottom - top
            if (w > 0 && h > 0) {
                val next = IntSize(w, h)
                if (hostSizePx != next) hostSizePx = next
            }
        }
        rootView.addOnLayoutChangeListener(listener)
        onDispose { rootView.removeOnLayoutChangeListener(listener) }
    }

    val hostWidthDp = with(density) { hostSizePx.width.coerceAtLeast(1).toDp() }
    val hostHeightDp = with(density) { hostSizePx.height.coerceAtLeast(1).toDp() }
    val fullWindowPopupPositionProvider = remember {
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize
            ): IntOffset = IntOffset.Zero
        }
    }

    Popup(
        popupPositionProvider = fullWindowPopupPositionProvider,
        onDismissRequest = onDismiss,
        properties = PopupProperties(
            focusable = true,
            clippingEnabled = false
        )
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .width(hostWidthDp)
                .height(hostHeightDp),
            contentAlignment = Alignment.BottomCenter
        ) {
            val dragFadeFraction = (1f - (dragOffsetPx.value / (dismissThresholdPx * 2f)).coerceIn(0f, 0.7f))
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.54f * dragFadeFraction))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
            )
            val sheetMaxHeightDp = (maxHeight * 0.90f).coerceAtLeast(380.dp)
            val adaptivePreviewMaxHeightDp = ((maxHeight - 28.dp).coerceAtLeast(320.dp) * 0.22f).coerceIn(88.dp, 184.dp)
            val optionsPanelMaxHeightDp = (sheetMaxHeightDp * 0.44f).coerceIn(190.dp, 360.dp)

            val tightInsetTextStyle = LocalTextStyle.current.copy(
                platformStyle = PlatformTextStyle(includeFontPadding = false),
                lineHeightStyle = LineHeightStyle(
                    alignment = LineHeightStyle.Alignment.Center,
                    trim = LineHeightStyle.Trim.Both
                )
            )

            Surface(
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = ExpressiveTheme.colors.appBackground,
                shadowElevation = 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 540.dp)
                    .heightIn(max = sheetMaxHeightDp)
                    .offset {
                        IntOffset(
                            x = 0,
                            y = (entranceOffsetPx.value + dragOffsetPx.value).roundToInt().coerceAtLeast(0)
                        )
                    }
                    .pointerInput(Unit) { detectTapGestures {} }
                    .testTag(sheetTestTag)
            ) {
                CompositionLocalProvider(LocalTextStyle provides tightInsetTextStyle) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize(
                            animationSpec = spring(dampingRatio = 0.86f, stiffness = 440f)
                        )
                ) {
                    // 1. Swipeable Drag Handle + Editorial Header + Compact Reset/Done Pill Actions
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pointerInput(onDismiss, dismissThresholdPx) {
                                detectVerticalDragGestures(
                                    onDragEnd = {
                                        scope.launch {
                                            if (dragOffsetPx.value > dismissThresholdPx) {
                                                onDismiss()
                                            } else {
                                                dragOffsetPx.animateTo(
                                                    targetValue = 0f,
                                                    animationSpec = spring(dampingRatio = 0.82f, stiffness = 460f)
                                                )
                                            }
                                        }
                                    },
                                    onDragCancel = {
                                        scope.launch {
                                            dragOffsetPx.animateTo(
                                                targetValue = 0f,
                                                animationSpec = spring(dampingRatio = 0.82f, stiffness = 460f)
                                            )
                                        }
                                    },
                                    onVerticalDrag = { change, dragAmount ->
                                        change.consume()
                                        scope.launch {
                                            val next = (dragOffsetPx.value + dragAmount).coerceAtLeast(0f)
                                            dragOffsetPx.snapTo(next)
                                        }
                                    }
                                )
                            }
                            .padding(start = 10.dp, end = 8.dp, top = 4.dp, bottom = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .size(width = 40.dp, height = 4.dp)
                                .clip(RoundedCornerShape(percent = 50))
                                .background(scheme.onSurfaceVariant.copy(alpha = 0.35f))
                                .testTag(dragHandleTestTag)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                Text(
                                    text = title,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.3).sp,
                                    color = scheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = subtitle,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = scheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (isEdited) {
                                        Surface(
                                            shape = RoundedCornerShape(percent = 50),
                                            color = scheme.primary.copy(alpha = 0.14f),
                                            modifier = Modifier.testTag(editedBadgeTestTag)
                                        ) {
                                            Text(
                                                text = "Edited",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = scheme.primary,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (showReset) {
                                    val resetInteractionSource = remember { MutableInteractionSource() }
                                    val isResetPressed by resetInteractionSource.collectIsPressedAsState()
                                    val resetScale by animateFloatAsState(
                                        targetValue = if (isResetPressed) 0.92f else 1.0f,
                                        animationSpec = spring(dampingRatio = 0.72f, stiffness = 480f),
                                        label = "reset_scale_portrait"
                                    )
                                    Surface(
                                        onClick = onReset,
                                        shape = RoundedCornerShape(percent = 50),
                                        color = ExpressiveTheme.colors.buttonTertiarySubtle,
                                        interactionSource = resetInteractionSource,
                                        modifier = Modifier
                                            .heightIn(min = 36.dp)
                                            .graphicsLayer {
                                                scaleX = resetScale
                                                scaleY = resetScale
                                            }
                                            .semantics { contentDescription = resetLabel }
                                            .testTag(resetBtnTestTag)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Refresh,
                                                contentDescription = null,
                                                tint = scheme.onTertiaryContainer,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text(
                                                text = "Reset",
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = scheme.onTertiaryContainer,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                                val doneInteractionSource = remember { MutableInteractionSource() }
                                val isDonePressed by doneInteractionSource.collectIsPressedAsState()
                                val doneScale by animateFloatAsState(
                                    targetValue = if (isDonePressed) 0.92f else 1.0f,
                                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 480f),
                                    label = "done_scale_portrait"
                                )
                                Button(
                                    onClick = onDismiss,
                                    shape = RoundedCornerShape(percent = 50),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ExpressiveTheme.colors.buttonPrimary
                                    ),
                                    interactionSource = doneInteractionSource,
                                    modifier = Modifier
                                        .heightIn(min = 36.dp)
                                        .graphicsLayer {
                                            scaleX = doneScale
                                            scaleY = doneScale
                                        }
                                        .testTag(doneBtnTestTag)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text("Done", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }

                        if (headerSecondaryAction != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.End,
                                content = headerSecondaryAction
                            )
                        }
                    }

                    // 2. Pinned Live Preview + Tabs + Notice + Single-Open Expandable Options Panel
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .padding(horizontal = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        pinnedPreview(adaptivePreviewMaxHeightDp)
                        pinnedTabs()
                        if (tabs.isNotEmpty() && selectedTab != null && onSelectTab != null) {
                            ExpressiveSegmentedTabBar(
                                tabs = tabs,
                                selectedTab = selectedTab,
                                onSelectTab = onSelectTab,
                                modifier = if (tabBarTestTag.isNotEmpty()) {
                                    Modifier.testTag(tabBarTestTag)
                                } else Modifier
                            )
                        }
                        topNotice?.invoke()

                        // 3. Single-Open Expandable Options Panel (directly above the bottom icon dock)
                        AnimatedVisibility(
                            visible = activeCategory != null,
                            enter = expandVertically(
                                animationSpec = spring(dampingRatio = 0.84f, stiffness = 420f),
                                expandFrom = Alignment.Bottom
                            ) + fadeIn(animationSpec = tween(180)),
                            exit = shrinkVertically(
                                animationSpec = spring(dampingRatio = 0.88f, stiffness = 460f),
                                shrinkTowards = Alignment.Bottom
                            ) + fadeOut(animationSpec = tween(140))
                        ) {
                            activeCategory?.let { currentCat ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = ExpressiveTheme.colors.cardSurface,
                                    border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.22f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 2.dp)
                                        .testTag(optionsPanelTestTag)
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        // Options Panel Header
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 10.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(30.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(scheme.primaryContainer.copy(alpha = 0.72f)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = currentCat.icon,
                                                        contentDescription = null,
                                                        tint = scheme.onPrimaryContainer,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = currentCat.label,
                                                        fontSize = 13.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = scheme.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    if (!currentCat.summary.isNullOrBlank()) {
                                                        Text(
                                                            text = currentCat.summary,
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Medium,
                                                            color = scheme.primary,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                            IconButton(
                                                onClick = {
                                                    expandedCategoryId = null
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                },
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .testTag("${optionsPanelTestTag}_collapse_btn")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.KeyboardArrowDown,
                                                    contentDescription = "Collapse options",
                                                    tint = scheme.onSurfaceVariant,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }

                                        HorizontalDivider(
                                            color = scheme.outlineVariant.copy(alpha = 0.25f)
                                        )

                                        // Smoothly swapped category controls body
                                        AnimatedContent(
                                            targetState = currentCat,
                                            contentKey = { it.id },
                                            transitionSpec = {
                                                fadeIn(animationSpec = tween(180)) togetherWith
                                                    fadeOut(animationSpec = tween(120))
                                            },
                                            label = "options_panel_content"
                                        ) { category ->
                                            val panelScrollState = rememberScrollState()
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(max = optionsPanelMaxHeightDp)
                                                    .verticalScroll(panelScrollState)
                                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                                                    .testTag("${optionsPanelTestTag}_body_${category.id}"),
                                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                                content = category.content
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (activeCategory == null) {
                            Spacer(modifier = Modifier.size(2.dp))
                        }
                    }

                    // 4. Fixed, Horizontally Scrollable Bottom Row of Morphing Circular <-> 11dp Square Icon Buttons
                    Surface(
                        color = ExpressiveTheme.colors.cardSurface,
                        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                        shadowElevation = 0.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ExpressiveTheme.colors.cardSurface)
                        ) {
                            ExpressiveBottomCategoryIconBar(
                                categories = categories,
                                expandedCategoryId = expandedCategoryId,
                                onCategoryClick = { tappedId ->
                                    expandedCategoryId = nextExpandedCategoryId(expandedCategoryId, tappedId)
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                },
                                barTestTag = categoryBarTestTag
                            )
                        }
                    }
                }
                }
            }
        }
    }
}

/**
 * Side-by-side landscape customizer docked inside the right-hand pane of the Landscape Layout Editor:
 * - Left/main area: compact header, segmented tabs, and a horizontally sliding options drawer
 *   (expanding from right -> left strictly within the right pane without covering the QS editor).
 * - Far-right vertical rail: morphing Circle <-> 11dp rounded-square category icon buttons
 *   (including the Tile Preview trigger replacing the top pinned preview stage card).
 */
@Composable
private fun <T> ExpressiveLandscapeSplitCustomizerContent(
    animationKey: Any,
    tabKey: Any,
    title: String,
    subtitle: String,
    isEdited: Boolean,
    editedBadgeTestTag: String,
    sheetTestTag: String,
    optionsPanelTestTag: String,
    categoryBarTestTag: String,
    showReset: Boolean,
    resetLabel: String,
    resetBtnTestTag: String,
    doneBtnTestTag: String,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
    categories: List<ExpressiveCategoryItem>,
    expandedCategoryId: String?,
    activeCategory: ExpressiveCategoryItem?,
    onSelectCategory: (String?) -> Unit,
    headerSecondaryAction: (@Composable RowScope.() -> Unit)?,
    topNotice: (@Composable () -> Unit)?,
    tabs: List<ExpressiveTabItem<T>> = emptyList(),
    selectedTab: T? = null,
    onSelectTab: ((T) -> Unit)? = null,
    tabBarTestTag: String = ""
) {
    val scheme = MaterialTheme.colorScheme
    val tightInsetTextStyle = LocalTextStyle.current.copy(
        platformStyle = PlatformTextStyle(includeFontPadding = false),
        lineHeightStyle = LineHeightStyle(
            alignment = LineHeightStyle.Alignment.Center,
            trim = LineHeightStyle.Trim.Both
        )
    )
    var cachedActiveCategory by remember(animationKey, tabKey) {
        mutableStateOf(activeCategory)
    }
    if (activeCategory != null) {
        cachedActiveCategory = activeCategory
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ExpressiveTheme.colors.appBackground)
            .clipToBounds()
            .testTag(sheetTestTag)
    ) {
        CompositionLocalProvider(LocalTextStyle provides tightInsetTextStyle) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("landscape_customizer_split_container")
            ) {
                // Left/main section of right pane: Header, Tabs, and Right-to-Left Sliding Panel
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 10.dp, end = 6.dp, top = 4.dp, bottom = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                Text(
                                    text = title,
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.2).sp,
                                    color = scheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = subtitle,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = scheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (isEdited) {
                                        Surface(
                                            shape = RoundedCornerShape(percent = 50),
                                            color = scheme.primary.copy(alpha = 0.14f),
                                            modifier = Modifier.testTag(editedBadgeTestTag)
                                        ) {
                                            Text(
                                                text = "Edited",
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = scheme.primary,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (showReset) {
                                    val resetInteractionSource = remember { MutableInteractionSource() }
                                    val isResetPressed by resetInteractionSource.collectIsPressedAsState()
                                    val resetScale by animateFloatAsState(
                                        targetValue = if (isResetPressed) 0.92f else 1.0f,
                                        animationSpec = spring(dampingRatio = 0.72f, stiffness = 480f),
                                        label = "reset_scale_landscape"
                                    )
                                    Surface(
                                        onClick = onReset,
                                        shape = RoundedCornerShape(percent = 50),
                                        color = ExpressiveTheme.colors.buttonTertiarySubtle,
                                        interactionSource = resetInteractionSource,
                                        modifier = Modifier
                                            .heightIn(min = 36.dp)
                                            .graphicsLayer {
                                                scaleX = resetScale
                                                scaleY = resetScale
                                            }
                                            .semantics { contentDescription = resetLabel }
                                            .testTag(resetBtnTestTag)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Refresh,
                                                contentDescription = null,
                                                tint = scheme.onTertiaryContainer,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text(
                                                text = "Reset",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = scheme.onTertiaryContainer,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                                val doneInteractionSource = remember { MutableInteractionSource() }
                                val isDonePressed by doneInteractionSource.collectIsPressedAsState()
                                val doneScale by animateFloatAsState(
                                    targetValue = if (isDonePressed) 0.92f else 1.0f,
                                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 480f),
                                    label = "done_scale_landscape"
                                )
                                Button(
                                    onClick = onDismiss,
                                    shape = RoundedCornerShape(percent = 50),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ExpressiveTheme.colors.buttonPrimary
                                    ),
                                    interactionSource = doneInteractionSource,
                                    modifier = Modifier
                                        .heightIn(min = 36.dp)
                                        .graphicsLayer {
                                            scaleX = doneScale
                                            scaleY = doneScale
                                        }
                                        .testTag(doneBtnTestTag)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text("Done", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }

                        if (headerSecondaryAction != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.End,
                                content = headerSecondaryAction
                            )
                        }
                    }

                    if (topNotice != null) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            topNotice.invoke()
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clipToBounds()
                            .padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 8.dp),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        if (activeCategory == null) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = ExpressiveTheme.colors.cardSurface.copy(alpha = 0.72f),
                                border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.18f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.Center)
                                    .testTag("landscape_customizer_empty_hint")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Select a tool on the right rail",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = scheme.onSurface,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "Tap Preview or any category to slide controls out here.",
                                        fontSize = 11.sp,
                                        color = scheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }

                        androidx.compose.animation.AnimatedVisibility(
                            visible = activeCategory != null,
                            enter = expandHorizontally(
                                animationSpec = spring(dampingRatio = 0.84f, stiffness = 420f),
                                expandFrom = Alignment.End
                            ) + fadeIn(animationSpec = tween(180)),
                            exit = shrinkHorizontally(
                                animationSpec = spring(dampingRatio = 0.88f, stiffness = 460f),
                                shrinkTowards = Alignment.End
                            ) + fadeOut(animationSpec = tween(140)),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            val currentCat = activeCategory ?: cachedActiveCategory
                            if (currentCat != null) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = ExpressiveTheme.colors.cardSurface,
                                    border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.22f)),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .testTag(optionsPanelTestTag)
                                ) {
                                    Column(modifier = Modifier.fillMaxSize()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 10.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(28.dp)
                                                        .clip(RoundedCornerShape(9.dp))
                                                        .background(scheme.primaryContainer.copy(alpha = 0.72f)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = currentCat.icon,
                                                        contentDescription = null,
                                                        tint = scheme.onPrimaryContainer,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = currentCat.label,
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = scheme.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    if (!currentCat.summary.isNullOrBlank()) {
                                                        Text(
                                                            text = currentCat.summary,
                                                            fontSize = 10.5.sp,
                                                            fontWeight = FontWeight.Medium,
                                                            color = scheme.primary,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                            IconButton(
                                                onClick = { onSelectCategory(null) },
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .testTag("${optionsPanelTestTag}_collapse_btn")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.KeyboardArrowRight,
                                                    contentDescription = "Collapse options",
                                                    tint = scheme.onSurfaceVariant,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }

                                        HorizontalDivider(
                                            color = scheme.outlineVariant.copy(alpha = 0.25f)
                                        )

                                        AnimatedContent(
                                            targetState = currentCat,
                                            contentKey = { it.id },
                                            transitionSpec = {
                                                fadeIn(animationSpec = tween(180)) togetherWith
                                                    fadeOut(animationSpec = tween(120))
                                            },
                                            label = "landscape_options_panel_content",
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxWidth()
                                        ) { category ->
                                            val panelScrollState = rememberScrollState()
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .verticalScroll(panelScrollState)
                                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                                                    .testTag("${optionsPanelTestTag}_body_${category.id}"),
                                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                                content = category.content
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Right-side vertical icon rails (Category icons + Far-right Tab icons for Shape, Style, Inside, etc.)
                val hasRightTabIcons = tabs.isNotEmpty() && selectedTab != null && onSelectTab != null
                Surface(
                    color = ExpressiveTheme.colors.cardSurface,
                    shape = RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp),
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .fillMaxHeight()
                        .testTag("landscape_right_side_rails")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        ExpressiveVerticalCategoryIconRail(
                            categories = categories,
                            expandedCategoryId = expandedCategoryId,
                            onCategoryClick = { tappedId ->
                                onSelectCategory(nextExpandedCategoryId(expandedCategoryId, tappedId))
                            },
                            barTestTag = categoryBarTestTag,
                            modifier = Modifier
                                .width(46.dp)
                                .fillMaxHeight()
                                .testTag("landscape_category_rail")
                        )

                        if (hasRightTabIcons && selectedTab != null && onSelectTab != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .padding(vertical = 12.dp)
                                    .width(1.dp)
                                    .background(scheme.outlineVariant.copy(alpha = 0.25f))
                            )
                            ExpressiveVerticalTabIconRail(
                                tabs = tabs,
                                selectedTab = selectedTab,
                                onSelectTab = onSelectTab,
                                barTestTag = tabBarTestTag,
                                modifier = Modifier
                                    .width(46.dp)
                                    .fillMaxHeight()
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Vertical rail of category buttons pinned along the right side in landscape mode.
 * Thin (28dp width), full-height (weight-distributed), with rich animations:
 * - Animated weight expanding the chosen category (1.35f vs 1.0f).
 * - Animated corner shape morphing between segmented positions and pill shape (50%).
 * - Animated container and content colors.
 * - Tactile press/interaction spring scale animation.
 * - Smoothly animated vertical rotated text label appearing when chosen.
 */
/**
 * Vertical rail of category buttons pinned along the right side in landscape mode.
 * Thin (28dp width), scrollable, with dynamic height scaling with label name:
 * - Dynamic height: chosen button expands vertically to fit its specific label text length
 *   (e.g., ~106dp for 5 chars up to ~180dp+ for long labels), unselected buttons are sleek ~52dp.
 * - Smooth vertical scrolling so all categories remain accessible regardless of count/height.
 * - Animated corner shape morphing between segmented positions and pill shape (50%).
 * - Animated container and content colors with tactile spring feedback.
 */
@Composable
internal fun ExpressiveVerticalCategoryIconRail(
    categories: List<ExpressiveCategoryItem>,
    expandedCategoryId: String?,
    onCategoryClick: (String) -> Unit,
    barTestTag: String,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val scrollState = rememberScrollState()
    Box(
        modifier = modifier
            .fillMaxHeight()
            .let { base -> if (barTestTag.isNotEmpty()) base.testTag(barTestTag) else base },
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .verticalScroll(scrollState)
                .padding(vertical = 4.dp, horizontal = 2.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.Top),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            categories.forEachIndexed { idx, category ->
                val isSelected = expandedCategoryId == category.id
                val interactionSource = remember { MutableInteractionSource() }
                val isPressed by interactionSource.collectIsPressedAsState()

                val targetTopStart = when {
                    isSelected || categories.size == 1 || idx == 0 -> 16.dp
                    else -> 6.dp
                }
                val targetTopEnd = when {
                    isSelected || categories.size == 1 || idx == 0 -> 16.dp
                    else -> 6.dp
                }
                val targetBottomStart = when {
                    isSelected || categories.size == 1 || idx == categories.lastIndex -> 16.dp
                    else -> 6.dp
                }
                val targetBottomEnd = when {
                    isSelected || categories.size == 1 || idx == categories.lastIndex -> 16.dp
                    else -> 6.dp
                }

                val topStartRadius by animateDpAsState(
                    targetValue = targetTopStart,
                    animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
                    label = "cat_corner_ts_${category.id}"
                )
                val topEndRadius by animateDpAsState(
                    targetValue = targetTopEnd,
                    animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
                    label = "cat_corner_te_${category.id}"
                )
                val bottomStartRadius by animateDpAsState(
                    targetValue = targetBottomStart,
                    animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
                    label = "cat_corner_bs_${category.id}"
                )
                val bottomEndRadius by animateDpAsState(
                    targetValue = targetBottomEnd,
                    animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
                    label = "cat_corner_be_${category.id}"
                )

                val containerColor by animateColorAsState(
                    targetValue = if (isSelected) {
                        ExpressiveTheme.colors.selectorSelected
                    } else {
                        ExpressiveTheme.colors.nestedElementSurface
                    },
                    animationSpec = tween(durationMillis = 220),
                    label = "cat_bg_${category.id}"
                )
                val contentColor by animateColorAsState(
                    targetValue = if (isSelected) scheme.onPrimary else scheme.onSurfaceVariant,
                    animationSpec = tween(durationMillis = 220),
                    label = "cat_fg_${category.id}"
                )

                val dynamicTextLengthDp = (category.label.length * 8.5f).dp
                val targetHeight = if (isSelected) (70.dp + dynamicTextLengthDp).coerceAtLeast(96.dp) else 56.dp
                val animatedHeight by animateDpAsState(
                    targetValue = targetHeight,
                    animationSpec = spring(dampingRatio = 0.80f, stiffness = 380f),
                    label = "cat_height_${category.id}"
                )

                val scale by animateFloatAsState(
                    targetValue = when {
                        isPressed -> 0.92f
                        isSelected -> 1.0f
                        else -> 0.98f
                    },
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 500f),
                    label = "cat_scale_${category.id}"
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(animatedHeight),
                    contentAlignment = Alignment.TopEnd
                ) {
                    Surface(
                        onClick = { onCategoryClick(category.id) },
                        shape = RoundedCornerShape(
                            topStart = topStartRadius,
                            topEnd = topEndRadius,
                            bottomEnd = bottomEndRadius,
                            bottomStart = bottomStartRadius
                        ),
                        color = containerColor,
                        interactionSource = interactionSource,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            }
                            .semantics {
                                selected = isSelected
                                contentDescription = category.label
                            }
                            .testTag(category.testTag)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(vertical = 4.dp, horizontal = 2.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = category.icon,
                                contentDescription = null,
                                tint = contentColor,
                                modifier = Modifier.size(19.dp)
                            )
                            AnimatedVisibility(
                                visible = isSelected,
                                enter = expandVertically(
                                    animationSpec = spring(dampingRatio = 0.82f, stiffness = 400f)
                                ) + fadeIn(animationSpec = tween(180)),
                                exit = shrinkVertically(
                                    animationSpec = spring(dampingRatio = 0.86f, stiffness = 420f)
                                ) + fadeOut(animationSpec = tween(120))
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    VerticalRotatedText(
                                        text = category.label,
                                        color = contentColor,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.5.sp
                                    )
                                }
                            }
                        }
                    }
                    androidx.compose.animation.AnimatedVisibility(
                        visible = category.hasOverride && !isSelected,
                        enter = scaleIn(spring(dampingRatio = 0.72f)) + fadeIn(),
                        exit = scaleOut(spring(dampingRatio = 0.72f)) + fadeOut()
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 5.dp, end = 4.dp)
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(scheme.primary)
                                .border(1.dp, ExpressiveTheme.colors.cardSurface, CircleShape)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Vertical rotated text that flows top-to-bottom for thin vertical tab buttons.
 */
@Composable
internal fun VerticalRotatedText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    maxLines: Int = 1
) {
    Text(
        text = text,
        color = color,
        fontSize = fontSize,
        fontWeight = fontWeight,
        letterSpacing = letterSpacing,
        maxLines = maxLines,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .layout { measurable, constraints ->
                val placeable = measurable.measure(
                    Constraints(
                        minWidth = 0,
                        maxWidth = if (constraints.hasBoundedHeight) constraints.maxHeight else Constraints.Infinity,
                        minHeight = 0,
                        maxHeight = if (constraints.hasBoundedWidth) constraints.maxWidth else Constraints.Infinity
                    )
                )
                layout(placeable.height, placeable.width) {
                    placeable.placeRelativeWithLayer(x = placeable.height, y = 0) {
                        rotationZ = 90f
                        transformOrigin = TransformOrigin(0f, 0f)
                    }
                }
            }
    )
}

/**
 * Vertical segmented rail on the far-right edge for top-level tabs
 * (Shape, Style, Inside, Slider, Media).
 * Thin (28dp width), scrollable, with dynamic height scaling with label name:
 * - Dynamic height: chosen tab expands vertically to fit its specific label text length
 *   (e.g., ~106dp for 5 chars up to ~115dp+ for 6 chars), unselected tabs are sleek ~52dp.
 * - Smooth vertical scrolling so tabs are never clipped.
 * - Animated corner shape morphing between segmented positions and pill shape (50%).
 * - Animated container and content colors with tactile spring feedback.
 */
@Composable
internal fun <T> ExpressiveVerticalTabIconRail(
    tabs: List<ExpressiveTabItem<T>>,
    selectedTab: T,
    onSelectTab: (T) -> Unit,
    barTestTag: String,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val scrollState = rememberScrollState()
    Box(
        modifier = modifier
            .fillMaxHeight()
            .let { base -> if (barTestTag.isNotEmpty()) base.testTag(barTestTag) else base },
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .verticalScroll(scrollState)
                .padding(vertical = 4.dp, horizontal = 2.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.Top),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            tabs.forEachIndexed { idx, tab ->
                val isSelected = selectedTab == tab.value
                val interactionSource = remember { MutableInteractionSource() }
                val isPressed by interactionSource.collectIsPressedAsState()

                val targetTopStart = when {
                    isSelected || tabs.size == 1 || idx == 0 -> 16.dp
                    else -> 6.dp
                }
                val targetTopEnd = when {
                    isSelected || tabs.size == 1 || idx == 0 -> 16.dp
                    else -> 6.dp
                }
                val targetBottomStart = when {
                    isSelected || tabs.size == 1 || idx == tabs.lastIndex -> 16.dp
                    else -> 6.dp
                }
                val targetBottomEnd = when {
                    isSelected || tabs.size == 1 || idx == tabs.lastIndex -> 16.dp
                    else -> 6.dp
                }

                val topStartRadius by animateDpAsState(
                    targetValue = targetTopStart,
                    animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
                    label = "tab_corner_ts_${tab.label}"
                )
                val topEndRadius by animateDpAsState(
                    targetValue = targetTopEnd,
                    animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
                    label = "tab_corner_te_${tab.label}"
                )
                val bottomStartRadius by animateDpAsState(
                    targetValue = targetBottomStart,
                    animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
                    label = "tab_corner_bs_${tab.label}"
                )
                val bottomEndRadius by animateDpAsState(
                    targetValue = targetBottomEnd,
                    animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
                    label = "tab_corner_be_${tab.label}"
                )

                val containerColor by animateColorAsState(
                    targetValue = if (isSelected) {
                        ExpressiveTheme.colors.selectorSelected
                    } else {
                        ExpressiveTheme.colors.nestedElementSurface
                    },
                    animationSpec = tween(durationMillis = 220),
                    label = "tab_bg_${tab.label}"
                )
                val contentColor by animateColorAsState(
                    targetValue = if (isSelected) scheme.onPrimary else scheme.onSurfaceVariant,
                    animationSpec = tween(durationMillis = 220),
                    label = "tab_fg_${tab.label}"
                )

                val dynamicTextLengthDp = (tab.label.length * 8.5f).dp
                val targetHeight = if (isSelected) (70.dp + dynamicTextLengthDp).coerceAtLeast(96.dp) else 56.dp
                val animatedHeight by animateDpAsState(
                    targetValue = targetHeight,
                    animationSpec = spring(dampingRatio = 0.80f, stiffness = 380f),
                    label = "tab_height_${tab.label}"
                )

                val scale by animateFloatAsState(
                    targetValue = when {
                        isPressed -> 0.92f
                        isSelected -> 1.0f
                        else -> 0.98f
                    },
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 500f),
                    label = "tab_scale_${tab.label}"
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(animatedHeight),
                    contentAlignment = Alignment.TopEnd
                ) {
                    Surface(
                        onClick = { onSelectTab(tab.value) },
                        shape = RoundedCornerShape(
                            topStart = topStartRadius,
                            topEnd = topEndRadius,
                            bottomEnd = bottomEndRadius,
                            bottomStart = bottomStartRadius
                        ),
                        color = containerColor,
                        interactionSource = interactionSource,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            }
                            .semantics {
                                selected = isSelected
                                contentDescription = tab.label
                            }
                            .testTag(tab.testTag)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(vertical = 4.dp, horizontal = 2.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = null,
                                tint = contentColor,
                                modifier = Modifier.size(19.dp)
                            )
                            AnimatedVisibility(
                                visible = isSelected,
                                enter = expandVertically(
                                    animationSpec = spring(dampingRatio = 0.82f, stiffness = 400f)
                                ) + fadeIn(animationSpec = tween(180)),
                                exit = shrinkVertically(
                                    animationSpec = spring(dampingRatio = 0.86f, stiffness = 420f)
                                ) + fadeOut(animationSpec = tween(120))
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    VerticalRotatedText(
                                        text = tab.label,
                                        color = contentColor,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.5.sp
                                    )
                                }
                            }
                        }
                    }
                    androidx.compose.animation.AnimatedVisibility(
                        visible = tab.hasDot && !isSelected,
                        enter = scaleIn(spring(dampingRatio = 0.72f)) + fadeIn(),
                        exit = scaleOut(spring(dampingRatio = 0.72f)) + fadeOut()
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 5.dp, end = 4.dp)
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(scheme.primary)
                                .border(1.dp, ExpressiveTheme.colors.cardSurface, CircleShape)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Fixed bottom row of category icon buttons with horizontal scrolling on overflow
 * and smooth shape morphing between Circle (collapsed) and 11dp Rounded Square (expanded).
 */
@Composable
internal fun ExpressiveBottomCategoryIconBar(
    categories: List<ExpressiveCategoryItem>,
    expandedCategoryId: String?,
    onCategoryClick: (String) -> Unit,
    barTestTag: String,
    modifier: Modifier = Modifier,
    safeBottomPadding: Dp = rememberSafeNavigationBarBottomPadding()
) {
    val scrollState = rememberScrollState()
    Box(
        modifier = modifier
            .fillMaxWidth()
            .testTag(barTestTag),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .horizontalScroll(scrollState)
                .padding(
                    start = 10.dp,
                    end = 10.dp,
                    top = 8.dp,
                    bottom = safeBottomPadding
                ),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            categories.forEach { category ->
                val isExpanded = expandedCategoryId == category.id
                ExpressiveMorphingCategoryIconButton(
                    item = category,
                    isExpanded = isExpanded,
                    onClick = { onCategoryClick(category.id) }
                )
            }
        }
    }
}

@Composable
internal fun ExpressiveMorphingCategoryIconButton(
    item: ExpressiveCategoryItem,
    isExpanded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showLabel: Boolean = true,
    buttonSize: Dp = 44.dp
) {
    val scheme = MaterialTheme.colorScheme

    // Smooth shape morph: Circle <-> 11/12dp Rounded Square
    val cornerRadius by animateDpAsState(
        targetValue = resolveCategoryButtonCornerRadiusDp(isExpanded = isExpanded, buttonSizeDp = buttonSize),
        animationSpec = spring(dampingRatio = 0.70f, stiffness = 420f),
        label = "category_corner_${item.id}"
    )
    val containerColor by animateColorAsState(
        targetValue = if (isExpanded) {
            ExpressiveTheme.colors.buttonPrimary
        } else {
            ExpressiveTheme.colors.nestedElementSurface
        },
        animationSpec = tween(durationMillis = 200),
        label = "category_bg_${item.id}"
    )
    val iconTint by animateColorAsState(
        targetValue = if (isExpanded) {
            scheme.onPrimary
        } else {
            scheme.onSurface
        },
        animationSpec = tween(durationMillis = 200),
        label = "category_tint_${item.id}"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isExpanded -> scheme.primary
            item.hasOverride -> scheme.primary.copy(alpha = 0.45f)
            else -> Color.Transparent
        },
        animationSpec = tween(durationMillis = 200),
        label = "category_border_${item.id}"
    )
    val labelColor by animateColorAsState(
        targetValue = if (isExpanded) scheme.primary else scheme.onSurfaceVariant,
        animationSpec = tween(durationMillis = 200),
        label = "category_label_${item.id}"
    )

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.90f
            isExpanded -> 1.0f
            else -> 0.98f
        },
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 500f),
        label = "category_scale_${item.id}"
    )

    val morphShape = RoundedCornerShape(cornerRadius)

    Column(
        modifier = modifier.let { base -> if (showLabel) base.width(56.dp) else base },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Surface(
                onClick = onClick,
                shape = morphShape,
                color = containerColor,
                border = if (borderColor != Color.Transparent) BorderStroke(1.5.dp, borderColor) else null,
                interactionSource = interactionSource,
                modifier = Modifier
                    .size(buttonSize)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .semantics {
                        selected = isExpanded
                        contentDescription = "${item.label}${if (isExpanded) ", expanded" else ""}"
                    }
                    .testTag(item.testTag)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(if (showLabel) 20.dp else 19.dp)
                    )
                }
            }
            androidx.compose.animation.AnimatedVisibility(
                visible = item.hasOverride && !isExpanded,
                enter = scaleIn() + fadeIn(),
                exit = scaleOut() + fadeOut()
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 1.dp, end = 1.dp)
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(scheme.primary)
                        .border(1.5.dp, ExpressiveTheme.colors.cardSurface, CircleShape)
                )
            }
        }
        if (showLabel) {
            Text(
                text = item.label,
                fontSize = 10.sp,
                fontWeight = if (isExpanded) FontWeight.Bold else FontWeight.SemiBold,
                color = labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
internal fun ExpressivePreviewStageCard(
    title: String,
    subtitle: String,
    isExpanded: Boolean,
    onToggleExpanded: () -> Unit,
    cardTestTag: String,
    bodyTestTag: String,
    collapseBtnTestTag: String,
    headerTrailingAction: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ExpressiveTheme.colors.cardSurface,
        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.22f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(cardTestTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 3.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onToggleExpanded
                        )
                        .padding(end = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(
                        text = title,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        fontSize = 11.5.sp,
                        color = scheme.onSurfaceVariant,
                        maxLines = if (isExpanded) 2 else 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    headerTrailingAction?.invoke(this)
                    Surface(
                        onClick = onToggleExpanded,
                        shape = RoundedCornerShape(percent = 50),
                        color = ExpressiveTheme.colors.nestedElementSurface,
                        modifier = Modifier
                            .heightIn(min = 36.dp)
                            .testTag(collapseBtnTestTag)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (isExpanded) "Hide" else "Show",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = scheme.onSurfaceVariant
                            )
                            Icon(
                                imageVector = if (isExpanded) {
                                    Icons.Default.KeyboardArrowUp
                                } else {
                                    Icons.Default.KeyboardArrowDown
                                },
                                contentDescription = if (isExpanded) "Collapse preview" else "Expand preview",
                                tint = scheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            val stageGlowColor = scheme.primary.copy(alpha = if (isDark) 0.14f else 0.09f)
            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ExpressiveTheme.colors.nestedElementSurface)
                        .drawBehind {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(stageGlowColor, Color.Transparent),
                                    center = center,
                                    radius = (size.minDimension * 0.78f).coerceAtLeast(1f)
                                ),
                                center = center,
                                radius = (size.minDimension * 0.78f).coerceAtLeast(1f)
                            )
                        }
                        .padding(horizontal = 6.dp, vertical = 8.dp)
                        .testTag(bodyTestTag),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    content = content
                )
            }
        }
    }
}

@Composable
internal fun <T> ExpressiveSegmentedTabBar(
    tabs: List<ExpressiveTabItem<T>>,
    selectedTab: T,
    onSelectTab: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        tabs.forEachIndexed { idx, tab ->
            val isSelected = selectedTab == tab.value
            val interactionSource = remember { MutableInteractionSource() }
            val isPressed by interactionSource.collectIsPressedAsState()

            val targetTopStart = when {
                isSelected || tabs.size == 1 || idx == 0 -> 18.dp
                else -> 4.dp
            }
            val targetBottomStart = when {
                isSelected || tabs.size == 1 || idx == 0 -> 18.dp
                else -> 4.dp
            }
            val targetTopEnd = when {
                isSelected || tabs.size == 1 || idx == tabs.lastIndex -> 18.dp
                else -> 4.dp
            }
            val targetBottomEnd = when {
                isSelected || tabs.size == 1 || idx == tabs.lastIndex -> 18.dp
                else -> 4.dp
            }

            val topStartRadius by animateDpAsState(
                targetValue = targetTopStart,
                animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
                label = "seg_tab_ts_${tab.label}"
            )
            val bottomStartRadius by animateDpAsState(
                targetValue = targetBottomStart,
                animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
                label = "seg_tab_bs_${tab.label}"
            )
            val topEndRadius by animateDpAsState(
                targetValue = targetTopEnd,
                animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
                label = "seg_tab_te_${tab.label}"
            )
            val bottomEndRadius by animateDpAsState(
                targetValue = targetBottomEnd,
                animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
                label = "seg_tab_be_${tab.label}"
            )

            val containerColor by animateColorAsState(
                targetValue = if (isSelected) {
                    ExpressiveTheme.colors.selectorSelected
                } else {
                    ExpressiveTheme.colors.selectorUnselected
                },
                animationSpec = tween(durationMillis = 220),
                label = "seg_tab_bg_${tab.label}"
            )
            val contentColor by animateColorAsState(
                targetValue = if (isSelected) scheme.onPrimary else scheme.onSurfaceVariant,
                animationSpec = tween(durationMillis = 220),
                label = "seg_tab_fg_${tab.label}"
            )
            val animatedWeight by animateFloatAsState(
                targetValue = if (isSelected) 1.22f else 1.0f,
                animationSpec = spring(dampingRatio = 0.82f, stiffness = 380f),
                label = "seg_tab_weight_${tab.label}"
            )
            val scale by animateFloatAsState(
                targetValue = when {
                    isPressed -> 0.94f
                    isSelected -> 1.0f
                    else -> 0.98f
                },
                animationSpec = spring(dampingRatio = 0.72f, stiffness = 500f),
                label = "seg_tab_scale_${tab.label}"
            )

            Surface(
                onClick = { onSelectTab(tab.value) },
                shape = RoundedCornerShape(
                    topStart = topStartRadius,
                    topEnd = topEndRadius,
                    bottomEnd = bottomEndRadius,
                    bottomStart = bottomStartRadius
                ),
                color = containerColor,
                interactionSource = interactionSource,
                modifier = Modifier
                    .weight(animatedWeight)
                    .heightIn(min = 36.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .testTag(tab.testTag)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = tab.label,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (tab.hasDot) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) scheme.onPrimary else scheme.primary)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun ExpressiveSectionHeaderRow(
    icon: ImageVector,
    title: String,
    isExpanded: Boolean? = null,
    summaryValue: String? = null,
    onClick: (() -> Unit)? = null
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .then(
                if (onClick != null) {
                    Modifier
                        .heightIn(min = 48.dp)
                        .clickable(role = Role.Button, onClick = onClick)
                } else {
                    Modifier
                }
            )
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f, fill = false)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(scheme.primaryContainer.copy(alpha = 0.65f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = scheme.onPrimaryContainer,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = title,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (!summaryValue.isNullOrBlank()) {
                Text(
                    text = summaryValue,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (isExpanded != null) {
                Icon(
                    imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = if (isExpanded) "Collapse" else "Expand",
                    tint = scheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
