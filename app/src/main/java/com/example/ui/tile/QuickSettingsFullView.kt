package com.example.ui.tile

import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.provider.Settings
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RelativeLayout
import android.widget.SeekBar
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.PagerSnapHelper
import androidx.recyclerview.widget.RecyclerView
import com.example.R
import com.example.model.QsGridLayout
import com.example.model.QsTileModel
import com.example.ui.notification.MonetThemeHelper

class QuickSettingsFullView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr) {

    private val llTopBrightnessRow: LinearLayout
    private val flTopBrightnessIconPill: FrameLayout
    private val ivTopBrightnessIcon: ImageView
    private val sbTopBrightness: SeekBar
    private val tvTopBrightnessPercentage: TextView

    private val rvTiles: RecyclerView
    private val tileLayoutManager: LinearLayoutManager
    private val snapHelper: PagerSnapHelper

    private val llBottomBrightnessRow: LinearLayout
    private val flBottomBrightnessIconPill: FrameLayout
    private val ivBottomBrightnessIcon: ImageView
    private val sbBottomBrightness: SeekBar
    private val tvBottomBrightnessPercentage: TextView

    private val rlFooterRow: RelativeLayout
    private val btnCollapse: ImageView
    private val llPageIndicators: LinearLayout
    private val btnEditMode: ImageView
    private val btnSettings: ImageView
    private val btnPower: ImageView

    private val pageAdapter: QsPageAdapter

    private var tvOreoHeaderDate: TextView? = null
    private var tvOreoFooterDate: TextView? = null
    private var tvOreoWeatherText: TextView? = null
    private var ivOreoWeatherIcon: ImageView? = null

    private var tvOreoTopCarrier: TextView? = null
    private var tvOreoTopBatteryText: TextView? = null
    private var ivOreoTopBatteryIcon: ImageView? = null
    private var tvOreoTopTime: TextView? = null

    var onTileClick: ((QsTileModel) -> Unit)? = null
    var onTileLongClick: ((QsTileModel) -> Unit)? = null
    var onBrightnessChange: ((Int) -> Unit)? = null
    var onCollapseToQqs: (() -> Unit)? = null
    var onToggleEditMode: (() -> Unit)? = null
    var onClosePanel: (() -> Unit)? = null

    private var isDark: Boolean = true
    private var currentPageIndex: Int = 0
    private var lastPagesSignature: String? = null
    private var lastBrightnessStyleSignature: String? = null
    private var lastPageIndicatorSignature: String? = null

    init {
        val isOreo = com.example.data.PanelPreferences.isAndroidOreoStyle(context)
        val isMarshmallow = com.example.data.PanelPreferences.isAndroidMarshmallowStyle(context)
        val layoutRes = when {
            isMarshmallow -> R.layout.layout_full_qs_panel_marshmallow
            isOreo -> R.layout.layout_full_qs_panel_oreo
            else -> R.layout.layout_full_qs_panel
        }
        val root = LayoutInflater.from(context).inflate(layoutRes, this, true)

        tvOreoHeaderDate = root.findViewById(R.id.tv_qs_oreo_header_date)
        tvOreoFooterDate = root.findViewById(R.id.tv_qs_oreo_footer_date)
        tvOreoWeatherText = root.findViewById(R.id.tv_qs_oreo_weather_text)
        ivOreoWeatherIcon = root.findViewById(R.id.iv_qs_oreo_weather_icon)

        tvOreoTopCarrier = root.findViewById(R.id.tv_oreo_top_carrier)
        tvOreoTopBatteryText = root.findViewById(R.id.tv_oreo_top_battery_text)
        ivOreoTopBatteryIcon = root.findViewById(R.id.iv_oreo_top_battery_icon)
        tvOreoTopTime = root.findViewById(R.id.tv_oreo_top_time)

        llTopBrightnessRow = root.findViewById(R.id.ll_qs_top_brightness_row)
        flTopBrightnessIconPill = root.findViewById(R.id.fl_qs_top_brightness_icon_pill)
        ivTopBrightnessIcon = root.findViewById(R.id.iv_qs_top_brightness_icon)
        sbTopBrightness = root.findViewById(R.id.sb_qs_top_brightness)
        tvTopBrightnessPercentage = root.findViewById(R.id.tv_qs_top_brightness_percentage)

        rvTiles = root.findViewById(R.id.rv_qs_tiles)
        tileLayoutManager = LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false)
        rvTiles.layoutManager = tileLayoutManager
        snapHelper = PagerSnapHelper()
        snapHelper.attachToRecyclerView(rvTiles)

        llBottomBrightnessRow = root.findViewById(R.id.ll_qs_bottom_brightness_row)
        flBottomBrightnessIconPill = root.findViewById(R.id.fl_qs_bottom_brightness_icon_pill)
        ivBottomBrightnessIcon = root.findViewById(R.id.iv_qs_bottom_brightness_icon)
        sbBottomBrightness = root.findViewById(R.id.sb_qs_bottom_brightness)
        tvBottomBrightnessPercentage = root.findViewById(R.id.tv_qs_bottom_brightness_percentage)

        rlFooterRow = root.findViewById(R.id.rl_qs_footer_row)
        btnCollapse = root.findViewById(R.id.btn_qs_collapse)
        llPageIndicators = root.findViewById(R.id.ll_qs_page_indicators)
        btnEditMode = root.findViewById(R.id.btn_qs_edit_mode)
        btnSettings = root.findViewById(R.id.btn_qs_settings)
        btnPower = root.findViewById(R.id.btn_qs_power)

        pageAdapter = QsPageAdapter(
            onTileClick = { onTileClick?.invoke(it) },
            onTileLongClick = { onTileLongClick?.invoke(it) }
        )
        rvTiles.adapter = pageAdapter

        rvTiles.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                if (newState == RecyclerView.SCROLL_STATE_IDLE) {
                    val centerView = snapHelper.findSnapView(tileLayoutManager)
                    if (centerView != null) {
                        val pos = tileLayoutManager.getPosition(centerView)
                        if (pos != RecyclerView.NO_POSITION && pos != currentPageIndex) {
                            currentPageIndex = pos
                            updatePageIndicators(pos, pageAdapter.pages.size)
                        }
                    }
                }
            }
        })

        val brightnessListener = object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val clamped = progress.coerceIn(5, 255)
                val pct = ((clamped / 255f) * 100).toInt()
                tvTopBrightnessPercentage.text = "$pct%"
                tvBottomBrightnessPercentage.text = "$pct%"
                val iconRes = if (clamped > 128) R.drawable.ic_qs_brightness_high else R.drawable.ic_qs_brightness_low
                ivTopBrightnessIcon.setImageResource(iconRes)
                ivBottomBrightnessIcon.setImageResource(iconRes)
                if (fromUser) {
                    onBrightnessChange?.invoke(clamped)
                }
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        }
        sbTopBrightness.setOnSeekBarChangeListener(brightnessListener)
        sbBottomBrightness.setOnSeekBarChangeListener(brightnessListener)

        btnCollapse.setOnClickListener {
            onCollapseToQqs?.invoke()
        }

        btnEditMode.setOnClickListener {
            onToggleEditMode?.invoke()
        }

        btnSettings.setOnClickListener {
            try {
                val intent = Intent(Settings.ACTION_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            } catch (_: Throwable) {}
            onClosePanel?.invoke()
        }

        btnPower.setOnClickListener {
            val accessibilityService = com.example.service.QuickPanelAccessibilityService.instance
            if (accessibilityService != null) {
                accessibilityService.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_POWER_DIALOG)
            } else {
                try {
                    val intent = Intent("android.intent.action.ACTION_POWER_MENU").apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                } catch (_: Throwable) {}
            }
            onClosePanel?.invoke()
        }
    }

    fun updateData(
        tiles: List<QsTileModel>,
        gridLayout: QsGridLayout,
        brightness: Int,
        brightnessAtBottom: Boolean,
        activeSquareShape: Boolean,
        isDark: Boolean
    ) {
        this.isDark = isDark
        val density = context.resources.displayMetrics.density

        // 1. Resolve Monet Theme Colors
        val primaryAccent = MonetThemeHelper.getPrimaryAccent(context, isDark)
        val textPrimary = MonetThemeHelper.getTextPrimary(context, isDark)
        val textSecondary = MonetThemeHelper.getTextSecondary(context, isDark)
        val cardOutline = MonetThemeHelper.getCardOutline(context, isDark)

        val pillColor = Color.argb(
            (0.15f * 255).toInt(),
            Color.red(primaryAccent),
            Color.green(primaryAccent),
            Color.blue(primaryAccent)
        )

        // 2. Brightness Sliders Setup
        if (com.example.data.PanelPreferences.hideBrightnessSlider.value) {
            llTopBrightnessRow.visibility = View.GONE
            llBottomBrightnessRow.visibility = View.GONE
        } else {
            val clampedBrightness = brightness.coerceIn(5, 255)
            val pct = ((clampedBrightness / 255f) * 100).toInt()
            val iconRes = if (clampedBrightness > 128) R.drawable.ic_qs_brightness_high else R.drawable.ic_qs_brightness_low

            if (brightnessAtBottom) {
                llTopBrightnessRow.visibility = View.GONE
                llBottomBrightnessRow.visibility = View.VISIBLE
                if (sbBottomBrightness.progress != clampedBrightness) {
                    sbBottomBrightness.progress = clampedBrightness
                }
                tvBottomBrightnessPercentage.text = "$pct%"
                val bKey = "bottom|$primaryAccent|$textPrimary|$cardOutline"
                if (bKey != lastBrightnessStyleSignature) {
                    lastBrightnessStyleSignature = bKey
                    tvBottomBrightnessPercentage.setTextColor(textPrimary)
                    flBottomBrightnessIconPill.background = GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setColor(pillColor)
                    }
                    ivBottomBrightnessIcon.setColorFilter(primaryAccent)
                    sbBottomBrightness.thumbTintList = ColorStateList.valueOf(primaryAccent)
                    sbBottomBrightness.progressTintList = ColorStateList.valueOf(primaryAccent)
                    sbBottomBrightness.progressBackgroundTintList = ColorStateList.valueOf(cardOutline)
                }
                ivBottomBrightnessIcon.setImageResource(iconRes)
            } else {
                llTopBrightnessRow.visibility = View.VISIBLE
                llBottomBrightnessRow.visibility = View.GONE
                if (sbTopBrightness.progress != clampedBrightness) {
                    sbTopBrightness.progress = clampedBrightness
                }
                tvTopBrightnessPercentage.text = "$pct%"
                val bKey = "top|$primaryAccent|$textPrimary|$cardOutline"
                if (bKey != lastBrightnessStyleSignature) {
                    lastBrightnessStyleSignature = bKey
                    tvTopBrightnessPercentage.setTextColor(textPrimary)
                    flTopBrightnessIconPill.background = GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setColor(pillColor)
                    }
                    ivTopBrightnessIcon.setColorFilter(primaryAccent)
                    sbTopBrightness.thumbTintList = ColorStateList.valueOf(primaryAccent)
                    sbTopBrightness.progressTintList = ColorStateList.valueOf(primaryAccent)
                    sbTopBrightness.progressBackgroundTintList = ColorStateList.valueOf(cardOutline)
                }
                ivTopBrightnessIcon.setImageResource(iconRes)
            }
        }

        // 3. Tile Pages Chunking
        val activeTiles = tiles.filter { it.isVisible }
        val tilesPerPage = (gridLayout.columns * gridLayout.rows).coerceAtLeast(1)
        val pages = activeTiles.chunked(tilesPerPage)
        val finalPages = if (pages.isEmpty()) listOf(emptyList()) else pages

        val pagesSig = buildString {
            append(gridLayout.columns).append('x').append(gridLayout.rows)
            append('|').append(isDark).append('|').append(activeSquareShape)
            for (t in activeTiles) {
                append(';').append(t.id).append(':').append(t.state).append(':').append(t.label).append(':').append(t.subtitle)
            }
        }
        if (pagesSig != lastPagesSignature) {
            lastPagesSignature = pagesSig
            pageAdapter.pages = finalPages
            pageAdapter.gridLayout = gridLayout
            pageAdapter.isDark = isDark
            pageAdapter.activeSquareShape = activeSquareShape
            pageAdapter.notifyDataSetChanged()
        }

        // 4. Page Indicators Setup
        if (currentPageIndex >= finalPages.size) {
            currentPageIndex = 0
        }
        updatePageIndicators(currentPageIndex, finalPages.size)

        // 5. Footer Buttons Tinting
        btnCollapse.setColorFilter(textSecondary)
        btnEditMode.setColorFilter(textSecondary)
        btnSettings.setColorFilter(textSecondary)
        btnPower.setColorFilter(textSecondary)

        // 6. Style Specific Formatting
        val isOreo = com.example.data.PanelPreferences.isAndroidOreoStyle(context)
        val isMarshmallow = com.example.data.PanelPreferences.isAndroidMarshmallowStyle(context)
        if (isMarshmallow) {
            val now = java.util.Date()
            val timeFormatter = java.text.SimpleDateFormat("h:mm a", java.util.Locale.getDefault())
            val dateFormatter = java.text.SimpleDateFormat("EEEE, MMMM d", java.util.Locale.getDefault())
            val headerBg = if (isDark) Color.parseColor("#263238") else Color.parseColor("#E0E5E8")
            val bodyBg = if (isDark) Color.parseColor("#37474F") else Color.parseColor("#F4F6F8")
            val textPrimary = if (isDark) Color.WHITE else Color.parseColor("#263238")
            val textSecondary = if (isDark) Color.parseColor("#FFB0BEC5") else Color.parseColor("#FF546E7A")
            tvOreoTopTime?.text = timeFormatter.format(now)
            tvOreoTopTime?.setTextColor(textPrimary)
            tvOreoHeaderDate?.text = dateFormatter.format(now)
            tvOreoHeaderDate?.setTextColor(textSecondary)
            tvOreoTopCarrier?.text = "Emergency calls only"
            tvOreoTopCarrier?.setTextColor(textSecondary)
            tvOreoTopBatteryText?.text = "100%"
            tvOreoTopBatteryText?.setTextColor(textPrimary)
            ivOreoTopBatteryIcon?.setColorFilter(textPrimary)
            findViewById<View>(R.id.ll_marshmallow_top_header)?.setBackgroundColor(headerBg)
            findViewById<View>(R.id.ll_marshmallow_qs_body)?.setBackgroundColor(bodyBg)
        } else if (isOreo) {
            val now = java.util.Date()
            val headerDateFormatter = java.text.SimpleDateFormat("EEEE, d MMM", java.util.Locale.getDefault())
            val footerDateFormatter = java.text.SimpleDateFormat("EEE, d MMM", java.util.Locale.getDefault())
            val timeFormatter = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
            findViewById<View>(R.id.ll_qs_oreo_header_bar)?.visibility = View.GONE
            tvOreoFooterDate?.text = footerDateFormatter.format(now)
            tvOreoFooterDate?.setTextColor(textSecondary)
            tvOreoTopTime?.text = timeFormatter.format(now)
            tvOreoTopTime?.setTextColor(textSecondary)
            tvOreoTopCarrier?.setTextColor(textSecondary)
            tvOreoTopBatteryText?.setTextColor(textSecondary)
            ivOreoTopBatteryIcon?.setColorFilter(textSecondary)
            tvOreoWeatherText?.visibility = View.GONE
            ivOreoWeatherIcon?.visibility = View.GONE
            findViewById<View>(R.id.tv_qs_oreo_header_divider)?.visibility = View.GONE

            val solidBg = MonetThemeHelper.getSurfaceBackground(context, isDark)
            findViewById<View>(R.id.ll_full_qs_container)?.setBackgroundColor(solidBg)
        }
    }

    private fun updatePageIndicators(selectedIndex: Int, totalPages: Int) {
        val density = context.resources.displayMetrics.density
        if (totalPages <= 1) {
            if (lastPageIndicatorSignature != "hidden") {
                lastPageIndicatorSignature = "hidden"
                llPageIndicators.removeAllViews()
                llPageIndicators.visibility = View.GONE
            }
            return
        }

        val primaryAccent = MonetThemeHelper.getPrimaryAccent(context, isDark)
        val inactiveDotColor = if (isDark) Color.parseColor("#44FFFFFF") else Color.parseColor("#44000000")
        val style = com.example.data.PanelPreferences.qsPageIndicatorStyle.value
        val activeLineT = com.example.data.PanelPreferences.piActiveLineThickness.value
        val inactiveLineT = com.example.data.PanelPreferences.piInactiveLineThickness.value
        val activeLineW = com.example.data.PanelPreferences.piActiveLineWidth.value
        val inactiveLineW = com.example.data.PanelPreferences.piInactiveLineWidth.value
        val activeDotR = com.example.data.PanelPreferences.piActiveDotRadius.value
        val inactiveDotR = com.example.data.PanelPreferences.piInactiveDotRadius.value
        val activeSlideT = com.example.data.PanelPreferences.piActiveSlidingThickness.value
        val inactiveSlideT = com.example.data.PanelPreferences.piInactiveSlidingThickness.value

        val sig = "$selectedIndex|$totalPages|$primaryAccent|$isDark|$style|$activeLineT|$inactiveLineT|$activeLineW|$inactiveLineW|$activeDotR|$inactiveDotR|$activeSlideT|$inactiveSlideT"
        if (sig == lastPageIndicatorSignature) {
            return
        }
        lastPageIndicatorSignature = sig

        llPageIndicators.removeAllViews()
        llPageIndicators.visibility = View.VISIBLE

        if (style == com.example.data.QsPageIndicatorStyle.SLIDING_TRACK) {
            val segWidthPx = ((if (totalPages <= 4) 22 else (88 / totalPages).coerceAtLeast(12)) * density).toInt()
            val trackWidthPx = segWidthPx * totalPages
            val activeHeightPx = (activeSlideT * density).toInt().coerceAtLeast(1)
            val inactiveHeightPx = (inactiveSlideT * density).toInt().coerceAtLeast(1)
            val containerHeightPx = maxOf(activeHeightPx, inactiveHeightPx)
            val trackContainer = FrameLayout(context).apply {
                layoutParams = LinearLayout.LayoutParams(trackWidthPx, containerHeightPx)
            }
            val bgTrack = View(context).apply {
                layoutParams = FrameLayout.LayoutParams(trackWidthPx, inactiveHeightPx, android.view.Gravity.CENTER_VERTICAL)
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = (inactiveSlideT / 2f) * density
                    setColor(inactiveDotColor)
                }
            }
            val thumb = View(context).apply {
                layoutParams = FrameLayout.LayoutParams(segWidthPx, activeHeightPx, android.view.Gravity.CENTER_VERTICAL).apply {
                    marginStart = selectedIndex.coerceIn(0, totalPages - 1) * segWidthPx
                }
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = (activeSlideT / 2f) * density
                    setColor(primaryAccent)
                }
            }
            trackContainer.addView(bgTrack)
            trackContainer.addView(thumb)
            llPageIndicators.addView(trackContainer)
            return
        }

        for (i in 0 until totalPages) {
            val isSelected = i == selectedIndex
            val (dotWidth, dotHeight, cornerDp) = when (style) {
                com.example.data.QsPageIndicatorStyle.HORIZONTAL_LINES -> Triple(
                    ((if (isSelected) activeLineW else inactiveLineW) * density).toInt().coerceAtLeast(1),
                    ((if (isSelected) activeLineT else inactiveLineT) * density).toInt().coerceAtLeast(1),
                    if (isSelected) activeLineT / 2f else inactiveLineT / 2f
                )
                com.example.data.QsPageIndicatorStyle.DOTS_WITH_ACTIVE_LINE -> Triple(
                    ((if (isSelected) activeLineW else inactiveDotR * 2f) * density).toInt().coerceAtLeast(1),
                    ((if (isSelected) activeLineT else inactiveDotR * 2f) * density).toInt().coerceAtLeast(1),
                    if (isSelected) activeLineT / 2f else inactiveDotR
                )
                else -> Triple(
                    ((if (isSelected) activeDotR * 2f else inactiveDotR * 2f) * density).toInt().coerceAtLeast(1),
                    ((if (isSelected) activeDotR * 2f else inactiveDotR * 2f) * density).toInt().coerceAtLeast(1),
                    if (isSelected) activeDotR else inactiveDotR
                )
            }
            val dot = View(context).apply {
                val lp = LinearLayout.LayoutParams(dotWidth, dotHeight).apply {
                    marginEnd = if (i < totalPages - 1) (5 * density).toInt() else 0
                }
                layoutParams = lp
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = cornerDp * density
                    setColor(if (isSelected) primaryAccent else inactiveDotColor)
                }
            }
            llPageIndicators.addView(dot)
        }
    }
}
