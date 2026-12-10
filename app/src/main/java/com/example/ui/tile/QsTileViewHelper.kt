package com.example.ui.tile

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.view.HapticFeedbackConstants
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.example.R
import com.example.data.PanelPreferences
import com.example.data.TileShape
import com.example.model.ComplicationLayoutMode
import com.example.model.ComplicationSublinePlacement
import com.example.model.QsTileModel
import com.example.model.TileState
import androidx.compose.ui.graphics.toArgb
import com.example.ui.notification.MonetThemeHelper

object QsTileViewHelper {

    fun bindTile(
        view: View,
        tile: QsTileModel,
        isDark: Boolean,
        activeSquareShape: Boolean = false,
        circleSizePx: Int = -1,
        iconSizePx: Int = -1,
        showSubtitle: Boolean = true,
        showBadge: Boolean = false,
        isBadgeRemove: Boolean = true,
        tileIndex: Int = -1,
        onBadgeClick: ((QsTileModel) -> Unit)? = null,
        onClick: ((QsTileModel) -> Unit)? = null,
        onLongClick: ((QsTileModel) -> Unit)? = null
    ) {
        val context = view.context
        val density = context.resources.displayMetrics.density

        val flIconBg: FrameLayout = view.findViewById(R.id.fl_tile_icon_bg)
        val ivIcon: ImageView = view.findViewById(R.id.iv_tile_icon)
        val complicationView: ComplicationTile? = view.findViewById(R.id.complication_tile_view)
        val ivBadge: ImageView = view.findViewById(R.id.iv_tile_badge)
        val tvLabel: TextView = view.findViewById(R.id.tv_tile_label)
        val tvSubtitle: TextView = view.findViewById(R.id.tv_tile_subtitle)

        val isActive = tile.state == TileState.ACTIVE
        val isUnavailable = tile.state == TileState.UNAVAILABLE

        // 1. Resolve Monet Dynamic Colors
        val primaryAccent = MonetThemeHelper.getPrimaryAccent(context, isDark)
        val onPrimary = MonetThemeHelper.getOnPrimaryText(context, isDark)
        val inactiveTilesTertiary = PanelPreferences.getInactiveTilesColorTertiary(isDark).value
        val baseInactiveBg = if (inactiveTilesTertiary) {
            MonetThemeHelper.getTertiaryAccent(context, isDark)
        } else {
            MonetThemeHelper.getActionBackground(context, isDark)
        }
        val hue = PanelPreferences.getInactiveTilesHue(isDark).value
        val sat = PanelPreferences.getInactiveTilesSat(isDark).value
        val valFactor = PanelPreferences.getInactiveTilesVal(isDark).value
        val inactiveBg = if (hue != 0f || sat != 1f || valFactor != 1f) {
            val composeColor = androidx.compose.ui.graphics.Color(baseInactiveBg)
            val adjusted = com.example.ui.theme.applyHsvAdjustments(composeColor, hue, sat, valFactor)
            android.graphics.Color.argb(
                (adjusted.alpha * 255).toInt().coerceIn(0, 255),
                (adjusted.red * 255).toInt().coerceIn(0, 255),
                (adjusted.green * 255).toInt().coerceIn(0, 255),
                (adjusted.blue * 255).toInt().coerceIn(0, 255)
            )
        } else {
            baseInactiveBg
        }
        val textPrimary = MonetThemeHelper.getTextPrimary(context, isDark)
        val textSecondary = MonetThemeHelper.getTextSecondary(context, isDark)

        val bgColor = when (tile.state) {
            TileState.ACTIVE -> primaryAccent
            TileState.INACTIVE -> inactiveBg
            TileState.UNAVAILABLE -> {
                val alpha = (Color.alpha(inactiveBg) * 0.5f).toInt()
                Color.argb(alpha, Color.red(inactiveBg), Color.green(inactiveBg), Color.blue(inactiveBg))
            }
        }

        val isOutlineEnabled = PanelPreferences.tileOutlineEnabled.value
        val isClassicStyle = PanelPreferences.isClassicStyle(context)
        val enableLegacyTileShapes = PanelPreferences.enableLegacyTileShapes.value
        val isOreoOrMarshmallow = PanelPreferences.isAndroidOreoStyle(context) || PanelPreferences.isAndroidMarshmallowStyle(context)
        val isBareIconStyle = isClassicStyle

        val fgColor = if (isBareIconStyle) {
            when (tile.state) {
                TileState.ACTIVE -> primaryAccent
                TileState.INACTIVE -> if (isDark) Color.parseColor("#CCCCCC") else Color.parseColor("#555555")
                TileState.UNAVAILABLE -> Color.argb(100, 150, 150, 150)
            }
        } else {
            when (tile.state) {
                TileState.ACTIVE -> if (isOutlineEnabled) primaryAccent else onPrimary
                TileState.INACTIVE -> textPrimary
                TileState.UNAVAILABLE -> {
                    val alpha = 100
                    Color.argb(alpha, Color.red(textSecondary), Color.green(textSecondary), Color.blue(textSecondary))
                }
            }
        }

        // 2. Tile Size and Shape (Circle vs Rounded Rectangle)
        val targetCircleSize = if (circleSizePx > 0) circleSizePx else (56 * density).toInt()
        val targetIconSize = if (iconSizePx > 0) iconSizePx else (26 * density).toInt()

        flIconBg.layoutParams = (flIconBg.layoutParams ?: LinearLayout.LayoutParams(targetCircleSize, targetCircleSize)).apply {
            width = targetCircleSize
            height = targetCircleSize
        }
        ivIcon.layoutParams = (ivIcon.layoutParams ?: FrameLayout.LayoutParams(targetIconSize, targetIconSize)).apply {
            width = targetIconSize
            height = targetIconSize
        }

        val enabledShapeId = PanelPreferences.enabledTileShapeId.value
        val disabledShapeId = PanelPreferences.disabledTileShapeId.value
        val chosenShapeId = if (isActive) enabledShapeId else disabledShapeId
        val showQsTileGradient = PanelPreferences.showQsTileGradient.value
        val tertiaryAccent = MonetThemeHelper.getTertiaryAccent(context, isDark)

        val rippleColor = if (isDark) Color.parseColor("#44FFFFFF") else Color.parseColor("#33000000")

        val spec = tile.complicationSpec
        if (spec != null && complicationView != null) {
            val useLegacyBareTile = isOreoOrMarshmallow && !enableLegacyTileShapes
            ivIcon.visibility = View.GONE
            flIconBg.background = null
            complicationView.visibility = View.VISIBLE
            complicationView.setDarkTheme(isDark)
            complicationView.setShowGridCardContainer(false)
            complicationView.setShowTitle(false)
            complicationView.setShowBelowSubline(false)
            complicationView.setShowRingBackground(!useLegacyBareTile)
            complicationView.setShowInsideSubline(true)
            complicationView.setInteractive(false)
            complicationView.bind(
                spec.copy(
                    layoutMode = if (showSubtitle) ComplicationLayoutMode.GRID_TILE else ComplicationLayoutMode.HEADER_ROW,
                    sublinePlacement = if ((useLegacyBareTile || !showSubtitle) && spec.sublinePlacement == ComplicationSublinePlacement.BELOW_RING) {
                        ComplicationSublinePlacement.INSIDE_RING
                    } else {
                        spec.sublinePlacement
                    }
                )
            )
        } else {
            complicationView?.visibility = View.GONE
            ivIcon.visibility = View.VISIBLE

            if (isBareIconStyle) {
                flIconBg.background = RippleDrawable(ColorStateList.valueOf(rippleColor), null, null)
            } else {
                val shapeDrawable = if (showQsTileGradient && isActive && !isOutlineEnabled) {
                    com.example.ui.shape.QsShapeManager.createGradientDrawable(
                        chosenShapeId,
                        primaryAccent,
                        tertiaryAccent
                    )
                } else {
                    com.example.ui.shape.QsShapeManager.createDrawable(
                        chosenShapeId,
                        if (isOutlineEnabled) Color.TRANSPARENT else bgColor
                    )
                }
                if (isOutlineEnabled) {
                    val outlineColor = when (tile.state) {
                        TileState.ACTIVE -> primaryAccent
                        TileState.INACTIVE -> if (isDark) Color.argb(255, 38, 43, 48) else Color.WHITE
                        TileState.UNAVAILABLE -> if (isDark) Color.argb((255 * 0.4f).toInt(), 38, 43, 48) else Color.argb((255 * 0.5f).toInt(), 255, 255, 255)
                    }
                    shapeDrawable.setColor(Color.TRANSPARENT)
                    shapeDrawable.strokeWidth = PanelPreferences.tileOutlineThicknessDp.value * density
                    shapeDrawable.strokeColor = outlineColor
                    if (showQsTileGradient && isActive) {
                        shapeDrawable.gradientColors = intArrayOf(primaryAccent, tertiaryAccent)
                    }
                }
                shapeDrawable.enableTopRim = PanelPreferences.enableTileTopRim.value
                shapeDrawable.topRimAlpha = PanelPreferences.topRimAlpha.value
                shapeDrawable.topRimStrokeWidthPx = (1f * density).coerceAtLeast(1f)
                val maskDrawable = com.example.ui.shape.QsShapeManager.createDrawable(chosenShapeId, Color.WHITE)
                flIconBg.background = RippleDrawable(ColorStateList.valueOf(rippleColor), shapeDrawable, maskDrawable)
            }

            // 3. Tile Icon
            val drawable = QsTileIconHelper.getTileDrawable(context, tile)
            ivIcon.setImageDrawable(drawable)
            ivIcon.setColorFilter(fgColor)
        }

        // 4. Texts and Clipping Prevention
        (view as? android.view.ViewGroup)?.let { vg ->
            vg.clipChildren = false
            vg.clipToPadding = false
        }
        flIconBg.clipChildren = false
        flIconBg.clipToPadding = false

        android.util.Log.d("TileDebug", "QsTileViewHelper.bindTile: tile='${tile.label}', subtitle='${tile.subtitle}', tvSubtitle=$tvSubtitle")

        val isMarshmallow = PanelPreferences.isAndroidMarshmallowStyle(context)

        val labelFontSize = PanelPreferences.qsTileLabelFontSize.value
        val subtitleFontSize = PanelPreferences.qsTileSubtitleFontSize.value

        view.isEnabled = !isUnavailable
        view.alpha = if (isUnavailable) 0.55f else 1f
        val unavailableLabelColor = Color.argb(120, Color.red(textSecondary), Color.green(textSecondary), Color.blue(textSecondary))

        tvLabel.includeFontPadding = false
        tvLabel.text = tile.label
        tvLabel.setTextColor(if (isUnavailable) unavailableLabelColor else textPrimary)
        tvLabel.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, labelFontSize)
        if (!isMarshmallow && tileIndex == 1) {
            tvLabel.translationY = -8f * density
        } else {
            tvLabel.translationY = 0f
        }

        tvSubtitle.includeFontPadding = false
        tvSubtitle.setPadding(0, 0, 0, 0)
        tvSubtitle.setSingleLine(true)
        tvSubtitle.setLineSpacing(0f, 0.85f)
        if (showSubtitle) {
            tvSubtitle.visibility = View.VISIBLE
            tvSubtitle.text = tile.subtitle
            tvSubtitle.setTextColor(if (isUnavailable) unavailableLabelColor else textSecondary)
            tvSubtitle.maxLines = 1
            tvSubtitle.ellipsize = android.text.TextUtils.TruncateAt.END
            tvSubtitle.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, subtitleFontSize)
            if (isMarshmallow) {
                // Android 6.0 Marshmallow QS: Do not touch at all
                tvSubtitle.translationY = 0f
            } else if (tileIndex == 1) {
                tvSubtitle.translationY = -9f * density
            } else {
                tvSubtitle.translationY = -5f * density
            }
            tvSubtitle.post {
                tvSubtitle.visibility = View.VISIBLE
                tvSubtitle.includeFontPadding = false
                tvSubtitle.setPadding(0, 0, 0, 0)
                tvSubtitle.setSingleLine(true)
                tvSubtitle.setLineSpacing(0f, 0.85f)
            }
        } else {
            tvSubtitle.visibility = View.GONE
            tvSubtitle.translationY = 0f
        }

        // 5. Action Badge (for Edit Mode)
        if (showBadge) {
            ivBadge.visibility = View.VISIBLE
            if (isBadgeRemove) {
                ivBadge.setImageResource(R.drawable.ic_qs_remove)
                ivBadge.setColorFilter(Color.WHITE)
                val badgeShape = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(Color.parseColor("#E53935")) // Red remove badge
                }
                ivBadge.background = badgeShape
            } else {
                ivBadge.setImageResource(R.drawable.ic_qs_add)
                ivBadge.setColorFilter(Color.WHITE)
                val badgeShape = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(primaryAccent) // Monet Primary accent add badge
                }
                ivBadge.background = badgeShape
            }
            ivBadge.setOnClickListener {
                it.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                onBadgeClick?.invoke(tile)
            }
        } else {
            ivBadge.visibility = View.GONE
            ivBadge.setOnClickListener(null)
        }

        // 6. Click and Long Click Listeners
        val canInteract = (onClick != null || onLongClick != null) && !isUnavailable
        if (onClick != null || onLongClick != null) {
            view.setOnClickListener {
                if (!isUnavailable) {
                    it.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    onClick?.invoke(tile)
                }
            }
            view.setOnLongClickListener {
                if (!isUnavailable) {
                    it.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    onLongClick?.invoke(tile)
                    true
                } else {
                    false
                }
            }
        } else {
            view.setOnClickListener(null)
            view.setOnLongClickListener(null)
        }
        view.attachQsTilePressTouchAnimation(enabled = canInteract)
    }
}
