package com.example.ui.overlay

import android.appwidget.AppWidgetHostView
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.view.MotionEvent
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.PanelPreferences
import com.example.model.LargeTileCustomStyle
import com.example.model.QsTileModel
import com.example.system.QsAppWidgetHostManager
import com.example.ui.shape.insideShapeBorder
import com.example.ui.shape.panelTopRim
import com.example.ui.shape.panelTopRimBackground
import com.example.ui.theme.LocalIsDarkTheme
import kotlin.math.roundToInt

/**
 * Container ViewGroup that intercepts touch events when rendered in non-interactive modes
 * (Edit Mode, drag preview, customize preview) so Compose drag/tap gestures work reliably.
 */
private class TouchInterceptingWidgetContainer(context: Context) : FrameLayout(context) {
    var interceptTouches: Boolean = false

    init {
        clipChildren = false
        clipToPadding = false
    }

    override fun onInterceptTouchEvent(ev: MotionEvent?): Boolean {
        return interceptTouches
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppWidgetTileCell(
    tile: QsTileModel,
    cornerDp: Float,
    accentColor: Color,
    inactiveTrackColor: Color,
    isInteractive: Boolean,
    largeTileStyle: LargeTileCustomStyle? = null,
    tileWidth: Dp,
    tileHeight: Dp,
    shapeWidth: Dp,
    shapeHeight: Dp,
    onLongClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val appWidgetId = remember(tile.id) { extractAppWidgetId(tile.id) }
    val providerInfo = remember(appWidgetId, context) {
        if (appWidgetId != null) QsAppWidgetHostManager.getProviderInfo(context, appWidgetId) else null
    }

    LaunchedEffect(Unit) {
        QsAppWidgetHostManager.startListening(context)
    }

    val palette = rememberComplicationWidgetPalette(
        accentColor = accentColor,
        inactiveTrackColor = inactiveTrackColor,
        largeTileStyle = largeTileStyle,
        isDark = isDark,
        isActive = false
    )

    ComplicationWidgetGridCellWrapper(
        tile = tile,
        fallbackLabel = "Widget",
        subtitleOverride = tile.subtitle,
        accentColor = accentColor,
        tileWidth = tileWidth,
        tileHeight = tileHeight,
        shapeWidth = shapeWidth,
        shapeHeight = shapeHeight,
        modifier = modifier
    ) { cardW, cardH, _ ->
        val scope = currentEffectiveTileStylingScope()
        val useQqsGlobalStyling = scope == TileStylingScope.QQS
        val isLandscapeQs = scope == TileStylingScope.LANDSCAPE_QS
        val qqsGlobal by PanelPreferences.qqsGlobalTileSettings.collectAsState()
        val qsLandscapeLayout by PanelPreferences.qsLandscapeLayout.collectAsState()
        val qsGlobalRemoveBg by PanelPreferences.appWidgetRemoveBackground.collectAsState()
        val qsGlobalContentPaddingDp by PanelPreferences.appWidgetContentPaddingDp.collectAsState()
        val globalRemoveBg = when {
            useQqsGlobalStyling -> qqsGlobal.appWidgetRemoveBackground
            isLandscapeQs -> qsLandscapeLayout.globalSettings.appWidgetRemoveBackground
            else -> qsGlobalRemoveBg
        }
        val globalContentPaddingDp = when {
            useQqsGlobalStyling -> qqsGlobal.appWidgetContentPaddingDp
            isLandscapeQs -> qsLandscapeLayout.globalSettings.appWidgetContentPaddingDp
            else -> qsGlobalContentPaddingDp
        }
        val isRemoveBg = largeTileStyle?.removeBackground ?: globalRemoveBg
        val widgetPaddingDp = (largeTileStyle?.contentPaddingDp ?: globalContentPaddingDp)
            .coerceIn(
                PanelPreferences.MIN_APP_WIDGET_CONTENT_PADDING_DP,
                PanelPreferences.MAX_APP_WIDGET_CONTENT_PADDING_DP
            )
        val isOutOfBounds = widgetPaddingDp < 0f
        val shouldDrawRim = palette.topRimEnabled && !isRemoveBg
        val outerShape = RoundedCornerShape(cornerDp.coerceIn(0f, PanelPreferences.MAX_TILE_CORNER_DP).dp)
        val widthDpInt = (cardW.value - widgetPaddingDp * 2f).roundToInt().coerceAtLeast(24)
        val heightDpInt = (cardH.value - widgetPaddingDp * 2f).roundToInt().coerceAtLeast(24)

        Box(
            modifier = Modifier
                .size(width = cardW, height = cardH)
                .semantics { contentDescription = "${tile.label} app widget" }
                .then(
                    if (!isOutOfBounds && shouldDrawRim) {
                        Modifier.panelTopRim(enabled = true, shape = outerShape, baseColor = palette.rimBaseColor)
                    } else Modifier
                )
                .let { m ->
                    if (!isOutOfBounds && !isRemoveBg) {
                        when {
                            palette.containerOutlineBrush != null ->
                                m.insideShapeBorder(palette.containerOutlineWidth, palette.containerOutlineBrush, outerShape)
                            palette.containerOutlineColor != null ->
                                m.insideShapeBorder(palette.containerOutlineWidth, palette.containerOutlineColor, outerShape)
                            else -> m
                        }
                    } else m
                }
                .then(
                    if (isInteractive) {
                        Modifier.combinedClickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                            onLongClick = onLongClick
                        )
                    } else Modifier
                )
                .testTag("app_widget_cell_${tile.id}"),
            contentAlignment = Alignment.Center
        ) {
            if (!isRemoveBg) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .then(
                            if (isOutOfBounds && shouldDrawRim) {
                                Modifier.panelTopRim(enabled = true, shape = outerShape, baseColor = palette.rimBaseColor)
                            } else Modifier
                        )
                        .let { m ->
                            if (isOutOfBounds) {
                                when {
                                    palette.containerOutlineBrush != null ->
                                        m.insideShapeBorder(palette.containerOutlineWidth, palette.containerOutlineBrush, outerShape)
                                    palette.containerOutlineColor != null ->
                                        m.insideShapeBorder(palette.containerOutlineWidth, palette.containerOutlineColor, outerShape)
                                    else -> m
                                }
                            } else m
                        }
                        .clip(outerShape)
                        .let { m ->
                            if (palette.containerBrush != null) {
                                m.background(palette.containerBrush)
                            } else {
                                m.background(palette.containerBg)
                            }
                        }
                        .then(
                            if (shouldDrawRim) {
                                Modifier.panelTopRimBackground(enabled = true, baseColor = palette.rimBaseColor)
                            } else Modifier
                        )
                )
            }

            val innerBoxModifier = if (!isOutOfBounds) {
                Modifier
                    .matchParentSize()
                    .clip(outerShape)
                    .padding(widgetPaddingDp.dp)
            } else {
                val expandEachSide = (-widgetPaddingDp).dp
                Modifier.requiredSize(
                    width = cardW + expandEachSide * 2,
                    height = cardH + expandEachSide * 2
                )
            }
            Box(
                modifier = innerBoxModifier,
                contentAlignment = Alignment.Center
            ) {
                if (appWidgetId != null && providerInfo != null) {
                    AndroidView(
                        factory = { ctx ->
                            val container = TouchInterceptingWidgetContainer(ctx).apply {
                                interceptTouches = !isInteractive
                                clipChildren = !isOutOfBounds
                                clipToPadding = !isOutOfBounds
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                            }
                            val hostView = QsAppWidgetHostManager.createWidgetView(ctx, appWidgetId, providerInfo)
                            if (hostView != null) {
                                hostView.layoutParams = FrameLayout.LayoutParams(
                                    FrameLayout.LayoutParams.MATCH_PARENT,
                                    FrameLayout.LayoutParams.MATCH_PARENT
                                )
                                hostView.setPadding(0, 0, 0, 0)
                                (hostView as? ViewGroup)?.let { vg ->
                                    vg.clipChildren = !isOutOfBounds
                                    vg.clipToPadding = !isOutOfBounds
                                }
                                applyWidgetBounds(hostView, widthDpInt, heightDpInt)
                                container.addView(hostView)
                            }
                            container
                        },
                        update = { container ->
                            container.interceptTouches = !isInteractive
                            container.clipChildren = !isOutOfBounds
                            container.clipToPadding = !isOutOfBounds
                            (container.parent as? ViewGroup)?.let { parentVg ->
                                parentVg.clipChildren = !isOutOfBounds
                                parentVg.clipToPadding = !isOutOfBounds
                            }
                            val existing = container.getChildAt(0) as? AppWidgetHostView
                            if (existing != null) {
                                (existing as? ViewGroup)?.let { vg ->
                                    vg.clipChildren = !isOutOfBounds
                                    vg.clipToPadding = !isOutOfBounds
                                }
                                applyWidgetBounds(existing, widthDpInt, heightDpInt)
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Widgets,
                            contentDescription = null,
                            tint = palette.primaryFill,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = tile.label.ifBlank { "Widget unavailable" },
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.titleColor,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Suppress("DEPRECATION")
private fun applyWidgetBounds(hostView: AppWidgetHostView, widthDp: Int, heightDp: Int) {
    runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            hostView.updateAppWidgetSize(
                Bundle(),
                listOf(SizeF(widthDp.toFloat(), heightDp.toFloat()))
            )
        } else {
            hostView.updateAppWidgetSize(null, widthDp, heightDp, widthDp, heightDp)
        }
    }
}
