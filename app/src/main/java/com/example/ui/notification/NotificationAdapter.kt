package com.example.ui.notification

import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Outline
import android.graphics.Path
import android.os.Build
import android.provider.Settings
import android.text.InputType
import android.text.format.DateFormat
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.ProgressBar
import android.widget.TextView
import android.view.animation.PathInterpolator
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.example.R
import com.example.model.NotificationActionModel
import com.example.model.NotificationItem
import com.example.service.QuickPanelNotificationListenerService
import java.util.Date

import android.graphics.drawable.GradientDrawable
import android.widget.ImageButton
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import androidx.palette.graphics.Palette
import com.example.data.NotificationCategoryManager
import com.example.data.PanelPreferences
import com.example.data.MediaNotificationStyle
import com.example.model.MediaState
import com.example.model.NotificationCategoryIcon
import com.example.service.MediaSessionManagerHelper
import com.example.ui.overlay.extractAndroidQNotificationColors
import com.example.ui.overlay.trimTopBottomBlackLines
import com.example.ui.view.WavyProgressView

sealed class ShadeListRow {
    data class CategoryHeaderRow(
        val categoryId: String,
        val title: String,
        val icon: NotificationCategoryIcon,
        val count: Int,
        val isExpanded: Boolean,
        val isUncategorized: Boolean,
        val childNotifications: List<NotificationItem>
    ) : ShadeListRow()

    data class NotificationRow(
        val item: NotificationItem,
        val isGrouped: Boolean,
        val isFirstInGroup: Boolean,
        val isLastInGroup: Boolean
    ) : ShadeListRow()
}

private sealed class AdapterEntry {
    data class Media(
        val state: MediaState,
        val isCompact: Boolean,
        val slotKey: String,
        val isFirstInGroup: Boolean,
        val isLastInGroup: Boolean
    ) : AdapterEntry()
    data class CategoryHeader(
        val row: ShadeListRow.CategoryHeaderRow,
        val isFirstInShade: Boolean = false,
        val isLastInShade: Boolean = false
    ) : AdapterEntry()
    data class Notification(
        val row: ShadeListRow.NotificationRow,
        val categoryId: String?,
        val isFirstInShade: Boolean = false,
        val isLastInShade: Boolean = false
    ) : AdapterEntry()
    data object Footer : AdapterEntry()
}

class NotificationAdapter(
    private val onNotificationClick: (NotificationItem) -> Unit,
    private val onNotificationDismiss: (NotificationItem) -> Unit,
    private val onActionClick: (NotificationActionModel) -> Unit,
    var onClearAll: (() -> Unit)? = null,
    var onCategoryToggled: (() -> Unit)? = null
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    interface BlurRegionCardHolder {
        fun blurTargetView(): View
        fun blurCornerRadiiPx(): Pair<Float, Float>
    }

    var isDark: Boolean = true
    var customPrimaryColor: Int? = null
    var customCardBackgroundColor: Int? = null
    var showFooter: Boolean = false
    var disableMonetNotifText: Boolean = false
    var onRequestClearAnimation: (() -> Unit)? = null
    var isMediaCardShown: Boolean = false
    var mediaSessions: List<MediaState> = emptyList()
    var categoryItemAnimator: CategoryExpandItemAnimator? = null

    private var rawNotifications: List<NotificationItem> = emptyList()
    private var displayRows: List<ShadeListRow> = emptyList()
    private var renderedEntries: List<AdapterEntry> = emptyList()
    private val expandedStateMap = mutableMapOf<String, Boolean>()
    private var activeReplyKey: String? = null
    private var activeReplyAction: NotificationActionModel? = null

    fun submitNotifications(list: List<NotificationItem>, forceVisualRefresh: Boolean = false) {
        rawNotifications = list
        val activeKeys = list.map { it.key }.toSet()
        expandedStateMap.keys.retainAll(activeKeys)
        if (activeReplyKey != null && activeReplyKey !in activeKeys) {
            activeReplyKey = null
            activeReplyAction = null
        }
        rebuildAndDispatchDiff(forceVisualRefresh = forceVisualRefresh)
    }

    fun rebuildDisplayRows() {
        rebuildAndDispatchDiff(forceVisualRefresh = false)
    }

    private fun buildRowsAndEntries(): Pair<List<ShadeListRow>, List<AdapterEntry>> {
        val sections = NotificationCategoryManager.buildGroupedSections(rawNotifications)
        val rows = mutableListOf<ShadeListRow>()
        val entries = mutableListOf<AdapterEntry>()

        val isCompactMedia = PanelPreferences.mediaNotificationStyle.value == MediaNotificationStyle.COMPACT
        mediaSessions.forEachIndexed { idx, media ->
            val slotKey = "${media.packageName}_$idx"
            entries.add(
                AdapterEntry.Media(
                    state = media,
                    isCompact = isCompactMedia,
                    slotKey = slotKey,
                    isFirstInGroup = false,
                    isLastInGroup = false
                )
            )
        }

        if (sections.isNotEmpty()) {
            sections.forEach { section ->
                val headerRow = ShadeListRow.CategoryHeaderRow(
                    categoryId = section.categoryId,
                    title = section.title,
                    icon = section.icon,
                    count = section.notifications.size,
                    isExpanded = section.isExpanded,
                    isUncategorized = section.isUncategorized,
                    childNotifications = section.notifications
                )
                rows.add(headerRow)
                entries.add(AdapterEntry.CategoryHeader(headerRow))
                if (section.isExpanded) {
                    val children = section.notifications
                    children.forEachIndexed { idx, notif ->
                        val notifRow = ShadeListRow.NotificationRow(
                            item = notif,
                            isGrouped = true,
                            isFirstInGroup = (idx == 0),
                            isLastInGroup = (idx == children.lastIndex)
                        )
                        rows.add(notifRow)
                        entries.add(AdapterEntry.Notification(row = notifRow, categoryId = section.categoryId))
                    }
                }
            }
        } else {
            rawNotifications.forEachIndexed { idx, notif ->
                val notifRow = ShadeListRow.NotificationRow(
                    item = notif,
                    isGrouped = false,
                    isFirstInGroup = (idx == 0 && mediaSessions.isEmpty()),
                    isLastInGroup = (idx == rawNotifications.lastIndex)
                )
                rows.add(notifRow)
                entries.add(AdapterEntry.Notification(row = notifRow, categoryId = null))
            }
        }

        val lastCardIndex = entries.lastIndex
        for (i in 0..lastCardIndex) {
            val isFirst = (i == 0)
            val isLast = (i == lastCardIndex)
            entries[i] = when (val item = entries[i]) {
                is AdapterEntry.Media -> item.copy(isFirstInGroup = isFirst, isLastInGroup = isLast)
                is AdapterEntry.CategoryHeader -> item.copy(isFirstInShade = isFirst, isLastInShade = isLast)
                is AdapterEntry.Notification -> item.copy(isFirstInShade = isFirst, isLastInShade = isLast)
                is AdapterEntry.Footer -> item
            }
        }

        val isKitKatStyle = attachedRecyclerView?.context?.let { PanelPreferences.isAndroidKitKatStyle(it) } ?: false
        if (showFooter && rawNotifications.isNotEmpty() && !isKitKatStyle) {
            entries.add(AdapterEntry.Footer)
        }

        return rows to entries
    }

    private fun rebuildAndDispatchDiff(
        toggledCategoryId: String? = null,
        forceVisualRefresh: Boolean = false
    ) {
        val oldEntries = renderedEntries
        val (newRows, newEntries) = buildRowsAndEntries()

        val oldHeaderStates = oldEntries.filterIsInstance<AdapterEntry.CategoryHeader>()
            .associate { it.row.categoryId to it.row.isExpanded }
        val newHeaderStates = newEntries.filterIsInstance<AdapterEntry.CategoryHeader>()
            .associate { it.row.categoryId to it.row.isExpanded }

        val expandingCatIds = buildSet {
            newHeaderStates.forEach { (catId, isExpanded) ->
                if (isExpanded && oldHeaderStates[catId] == false) {
                    add(catId)
                }
            }
            if (toggledCategoryId != null && newHeaderStates[toggledCategoryId] == true) {
                add(toggledCategoryId)
            }
        }
        val collapsingCatIds = buildSet {
            newHeaderStates.forEach { (catId, isExpanded) ->
                if (!isExpanded && oldHeaderStates[catId] == true) {
                    add(catId)
                }
            }
            if (toggledCategoryId != null && newHeaderStates[toggledCategoryId] == false) {
                add(toggledCategoryId)
            }
        }

        val oldKeys = oldEntries.filterIsInstance<AdapterEntry.Notification>().map { it.row.item.key }.toSet()
        val newKeys = newEntries.filterIsInstance<AdapterEntry.Notification>().map { it.row.item.key }.toSet()

        val expandingChildIndexByKey = mutableMapOf<String, Int>()
        if (expandingCatIds.isNotEmpty()) {
            val counters = mutableMapOf<String, Int>()
            newEntries.filterIsInstance<AdapterEntry.Notification>().forEach { entry ->
                val catId = entry.categoryId
                if (catId != null && catId in expandingCatIds && entry.row.item.key !in oldKeys) {
                    val idx = counters[catId] ?: 0
                    expandingChildIndexByKey[entry.row.item.key] = idx
                    counters[catId] = idx + 1
                }
            }
        }

        val collapsingKeys = mutableSetOf<String>()
        if (collapsingCatIds.isNotEmpty()) {
            oldEntries.filterIsInstance<AdapterEntry.Notification>().forEach { entry ->
                val catId = entry.categoryId
                if (catId != null && catId in collapsingCatIds && entry.row.item.key !in newKeys) {
                    collapsingKeys.add(entry.row.item.key)
                }
            }
        }

        categoryItemAnimator?.let { anim ->
            anim.pendingExpandingChildIndexByKey = expandingChildIndexByKey
            anim.pendingCollapsingKeys = collapsingKeys
        }

        val diffResult = DiffUtil.calculateDiff(object : DiffUtil.Callback() {
            override fun getOldListSize(): Int = oldEntries.size
            override fun getNewListSize(): Int = newEntries.size

            override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
                val oldItem = oldEntries[oldItemPosition]
                val newItem = newEntries[newItemPosition]
                return when {
                    oldItem is AdapterEntry.Media && newItem is AdapterEntry.Media ->
                        oldItem.slotKey == newItem.slotKey && oldItem.isCompact == newItem.isCompact
                    oldItem is AdapterEntry.CategoryHeader && newItem is AdapterEntry.CategoryHeader ->
                        oldItem.row.categoryId == newItem.row.categoryId
                    oldItem is AdapterEntry.Notification && newItem is AdapterEntry.Notification ->
                        oldItem.row.item.key == newItem.row.item.key
                    oldItem is AdapterEntry.Footer && newItem is AdapterEntry.Footer -> true
                    else -> false
                }
            }

            override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
                if (forceVisualRefresh) return false
                val oldItem = oldEntries[oldItemPosition]
                val newItem = newEntries[newItemPosition]
                return when {
                    oldItem is AdapterEntry.Media && newItem is AdapterEntry.Media ->
                        oldItem.state == newItem.state &&
                            oldItem.isCompact == newItem.isCompact &&
                            oldItem.isFirstInGroup == newItem.isFirstInGroup &&
                            oldItem.isLastInGroup == newItem.isLastInGroup
                    oldItem is AdapterEntry.CategoryHeader && newItem is AdapterEntry.CategoryHeader ->
                        oldItem.row.title == newItem.row.title &&
                            oldItem.row.icon.id == newItem.row.icon.id &&
                            oldItem.row.count == newItem.row.count &&
                            oldItem.row.isExpanded == newItem.row.isExpanded &&
                            oldItem.row.isUncategorized == newItem.row.isUncategorized &&
                            oldItem.isFirstInShade == newItem.isFirstInShade &&
                            oldItem.isLastInShade == newItem.isLastInShade
                    oldItem is AdapterEntry.Notification && newItem is AdapterEntry.Notification ->
                        oldItem.row == newItem.row &&
                            oldItem.isFirstInShade == newItem.isFirstInShade &&
                            oldItem.isLastInShade == newItem.isLastInShade
                    oldItem is AdapterEntry.Footer && newItem is AdapterEntry.Footer -> true
                    else -> false
                }
            }

            override fun getChangePayload(oldItemPosition: Int, newItemPosition: Int): Any? {
                val oldItem = oldEntries[oldItemPosition]
                val newItem = newEntries[newItemPosition]
                return when {
                    oldItem is AdapterEntry.CategoryHeader && newItem is AdapterEntry.CategoryHeader ->
                        if (oldItem.row.isExpanded != newItem.row.isExpanded) PAYLOAD_CATEGORY_EXPAND_CHANGE
                        else PAYLOAD_IN_PLACE
                    oldItem is AdapterEntry.Media && newItem is AdapterEntry.Media -> PAYLOAD_IN_PLACE
                    oldItem is AdapterEntry.Notification && newItem is AdapterEntry.Notification ->
                        if (forceVisualRefresh || oldItem.row.item == newItem.row.item) PAYLOAD_IN_PLACE else null
                    else -> null
                }
            }
        })

        displayRows = newRows
        renderedEntries = newEntries
        diffResult.dispatchUpdatesTo(this)
    }

    fun isItemExpanded(item: NotificationItem): Boolean {
        return expandedStateMap[item.key] ?: false
    }

    /**
     * Safely retrieves the [NotificationItem] at the given adapter position,
     * strictly accounting for media player cards and category headers.
     */
    fun getNotificationItem(position: Int): NotificationItem? {
        if (position == RecyclerView.NO_POSITION) return null
        return (renderedEntries.getOrNull(position) as? AdapterEntry.Notification)?.row?.item
    }

    /**
     * Safely retrieves the [NotificationItem] by its unique notification key ID.
     */
    fun getNotificationItemByKey(key: String): NotificationItem? {
        return rawNotifications.firstOrNull { it.key == key }
    }

    companion object {
        private const val TYPE_MEDIA_PLAYER = 0
        private const val TYPE_NOTIFICATION = 1
        private const val TYPE_FOOTER = 2
        private const val TYPE_MEDIA_PLAYER_COMPACT = 3
        private const val TYPE_CATEGORY_HEADER = 4
        private const val PAYLOAD_CATEGORY_EXPAND_CHANGE = "payload_category_expand_change"
        private const val PAYLOAD_IN_PLACE = "payload_in_place"
    }

    private var attachedRecyclerView: RecyclerView? = null

    override fun onAttachedToRecyclerView(recyclerView: RecyclerView) {
        super.onAttachedToRecyclerView(recyclerView)
        attachedRecyclerView = recyclerView
    }

    override fun onDetachedFromRecyclerView(recyclerView: RecyclerView) {
        super.onDetachedFromRecyclerView(recyclerView)
        attachedRecyclerView = null
    }

    override fun onViewRecycled(holder: RecyclerView.ViewHolder) {
        super.onViewRecycled(holder)
        try {
            if (holder is NotificationViewHolder) {
                holder.resetHeightAnimation()
            }
        } catch (_: Throwable) {}
    }

    override fun getItemCount(): Int = renderedEntries.size

    override fun getItemViewType(position: Int): Int {
        return when (val entry = renderedEntries[position]) {
            is AdapterEntry.Media -> if (entry.isCompact) TYPE_MEDIA_PLAYER_COMPACT else TYPE_MEDIA_PLAYER
            is AdapterEntry.CategoryHeader -> TYPE_CATEGORY_HEADER
            is AdapterEntry.Notification -> TYPE_NOTIFICATION
            is AdapterEntry.Footer -> TYPE_FOOTER
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return when (viewType) {
            TYPE_MEDIA_PLAYER_COMPACT -> {
                val view = LayoutInflater.from(parent.context).inflate(R.layout.item_media_player_compact, parent, false)
                CompactMediaPlayerViewHolder(view)
            }
            TYPE_MEDIA_PLAYER -> {
                val view = LayoutInflater.from(parent.context).inflate(R.layout.item_media_player_android_q, parent, false)
                MediaPlayerViewHolder(view)
            }
            TYPE_CATEGORY_HEADER -> {
                val view = LayoutInflater.from(parent.context).inflate(R.layout.item_notification_category_header, parent, false)
                CategoryHeaderViewHolder(view)
            }
            TYPE_FOOTER -> {
                val view = LayoutInflater.from(parent.context).inflate(R.layout.item_notification_footer, parent, false)
                FooterViewHolder(view)
            }
            else -> {
                val view = LayoutInflater.from(parent.context).inflate(R.layout.item_notification_card, parent, false)
                NotificationViewHolder(view)
            }
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        onBindViewHolder(holder, position, mutableListOf())
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int, payloads: MutableList<Any>) {
        val entry = renderedEntries.getOrNull(position) ?: return
        if (holder is MediaPlayerViewHolder && entry is AdapterEntry.Media) {
            holder.bind(entry.state, entry.isFirstInGroup, entry.isLastInGroup)
        } else if (holder is CompactMediaPlayerViewHolder && entry is AdapterEntry.Media) {
            holder.bind(entry.state, entry.isFirstInGroup, entry.isLastInGroup)
        } else if (holder is CategoryHeaderViewHolder && entry is AdapterEntry.CategoryHeader) {
            val isExpandPayload = payloads.contains(PAYLOAD_CATEGORY_EXPAND_CHANGE)
            holder.bind(
                row = entry.row,
                isFirstInShade = entry.isFirstInShade,
                isLastInShade = entry.isLastInShade,
                animateExpandChange = isExpandPayload
            )
        } else if (holder is NotificationViewHolder && entry is AdapterEntry.Notification) {
            holder.bind(
                row = entry.row,
                isFirstInShade = entry.isFirstInShade,
                isLastInShade = entry.isLastInShade
            )
        } else if (holder is FooterViewHolder && entry is AdapterEntry.Footer) {
            holder.bind()
        }
    }

    inner class CategoryHeaderViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView), BlurRegionCardHolder {
        private val flRoot: FrameLayout = itemView.findViewById(R.id.fl_cat_header_root)
        private val flIconBg: FrameLayout = itemView.findViewById(R.id.fl_cat_icon_bg)
        private val ivIcon: ImageView = itemView.findViewById(R.id.iv_cat_icon)
        private val tvTitle: TextView = itemView.findViewById(R.id.tv_cat_title)
        private val tvCount: TextView = itemView.findViewById(R.id.tv_cat_count)
        private val ivExpand: ImageView = itemView.findViewById(R.id.iv_cat_expand)
        private var lastBlurRadiiPx: Pair<Float, Float> = 0f to 0f

        override fun blurTargetView(): View = flRoot
        override fun blurCornerRadiiPx(): Pair<Float, Float> = lastBlurRadiiPx

        fun bind(
            row: ShadeListRow.CategoryHeaderRow,
            isFirstInShade: Boolean = false,
            isLastInShade: Boolean = false,
            animateExpandChange: Boolean = false
        ) {
            val context = itemView.context
            val density = context.resources.displayMetrics.density
            val isOreoStyle = PanelPreferences.isAndroidOreoStyle(context)
            val isKitKatStyle = PanelPreferences.isAndroidKitKatStyle(context)
            val disableMonet = disableMonetNotifText

            val primaryColor = customPrimaryColor ?: MonetThemeHelper.getPrimaryAccent(context, isDark)
            val textPrimary = if (disableMonet) {
                if (isDark) Color.WHITE else Color.BLACK
            } else {
                MonetThemeHelper.getTextPrimary(context, isDark)
            }
            val textSecondary = if (disableMonet) {
                if (isDark) Color.parseColor("#CCCCCC") else Color.parseColor("#555555")
            } else {
                MonetThemeHelper.getTextSecondary(context, isDark)
            }

            val joinNotifications = PanelPreferences.removeNotificationSpacing.value && !isOreoStyle && !isKitKatStyle
            val panelGlobalCornerEnabled = PanelPreferences.panelGlobalCornerEnabled.value
            val panelOuterCorner = PanelPreferences.panelOuterCorner.value
            val panelInnerCorner = PanelPreferences.panelInnerCorner.value
            val outerCornerPx = panelOuterCorner * density
            val innerCornerPx = (if (panelGlobalCornerEnabled) panelOuterCorner else panelInnerCorner) * density

            val topRadius = if (joinNotifications) {
                if (isFirstInShade) outerCornerPx else 0f
            } else {
                if (isFirstInShade) outerCornerPx else innerCornerPx
            }
            val bottomRadius = if (joinNotifications) {
                if (isLastInShade) outerCornerPx else 0f
            } else {
                if (isLastInShade) outerCornerPx else innerCornerPx
            }
            lastBlurRadiiPx = if (isOreoStyle) (0f to 0f) else (topRadius to bottomRadius)
            val radii = if (isOreoStyle) {
                FloatArray(8) { 0f }
            } else {
                floatArrayOf(
                    topRadius, topRadius,
                    topRadius, topRadius,
                    bottomRadius, bottomRadius,
                    bottomRadius, bottomRadius
                )
            }

            val enableContainerBlur = PanelPreferences.enableContainerBlur.value && com.example.ui.overlay.isAndroid16FrostedGlassSupported()
            val enableNotificationBlur = PanelPreferences.enableNotificationBlur.value
            val notificationTransparency = PanelPreferences.notificationTransparency.value
            val frostedAlpha = 1f - notificationTransparency.coerceIn(0f, 1f)

            val rawCardBg = if (isOreoStyle) {
                if (isDark) Color.parseColor("#282828") else Color.parseColor("#F5F5F5")
            } else {
                customCardBackgroundColor ?: MonetThemeHelper.getCardBackground(context, isDark)
            }
            val cardBg = if (enableContainerBlur || notificationTransparency > 0f) {
                ColorUtils.setAlphaComponent(rawCardBg, (frostedAlpha * 255).toInt())
            } else {
                rawCardBg
            }

            val contentDrawable = if (isOreoStyle && !enableContainerBlur) {
                val strokeColor = if (isDark) Color.parseColor("#33FFFFFF") else Color.parseColor("#33000000")
                val strokePx = (1 * density).toInt().coerceAtLeast(1)
                val baseDrawable = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    setColor(cardBg)
                }
                val strokeDrawable = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    setStroke(strokePx, strokeColor)
                    setColor(Color.TRANSPARENT)
                }
                android.graphics.drawable.LayerDrawable(arrayOf(baseDrawable, strokeDrawable)).apply {
                    setLayerInset(1, -strokePx, 0, -strokePx, 0)
                }
            } else {
                MonetThemeHelper.createMonetCardDrawable(context, isDark, radii, showStroke = false, customBgColor = cardBg)
            }

            val enablePanelShadows = PanelPreferences.enablePanelShadows.value
            val shadowElevation = PanelPreferences.panelShadowElevation.value
            val panelShadowAlpha = PanelPreferences.panelShadowAlpha.value
            val panelShadowOffsetY = PanelPreferences.panelShadowOffsetY.value
            val effectiveTopRim = PanelPreferences.enablePanelTopRim.value && !isKitKatStyle && (!joinNotifications || isFirstInShade)
            val joinDividerColor = if (joinNotifications && !isLastInShade) {
                if (isDark) Color.parseColor("#29FFFFFF") else Color.parseColor("#1F000000")
            } else null

            CustomShadowHelper.applyCustomShadowBackground(
                view = flRoot,
                contentDrawable = contentDrawable,
                radii = radii,
                elevation = if (enablePanelShadows && !isOreoStyle && !isKitKatStyle) shadowElevation else 0f,
                isDark = isDark,
                customAlpha = panelShadowAlpha,
                customOffsetY = panelShadowOffsetY,
                enableTopRimBackground = effectiveTopRim,
                enableFrostedGlass = enableContainerBlur && enableNotificationBlur,
                frostedTransparency = notificationTransparency,
                enableGlassRefraction = PanelPreferences.isLiquidGlassActive(),
                glassRefractionSensitivity = PanelPreferences.glassRefractionSensitivity.value,
                glassBevelSensitivity = PanelPreferences.glassBevelSensitivity.value,
                bottomDividerColor = joinDividerColor
            )
            CustomShadowHelper.applyPanelTopRimForeground(
                view = flRoot,
                enabled = effectiveTopRim,
                radii = radii
            )
            flRoot.elevation = 0f
            flRoot.translationY = 0f
            flRoot.clipChildren = false
            flRoot.clipToPadding = false
            flRoot.clipToOutline = false
            flRoot.outlineProvider = null

            val lp = flRoot.layoutParams as? ViewGroup.MarginLayoutParams
            if (lp != null) {
                val targetBottomMargin = if (isOreoStyle || joinNotifications) 0 else (4f * density).toInt()
                val targetTopMargin = if (isOreoStyle || joinNotifications) 0 else lp.topMargin
                if (lp.bottomMargin != targetBottomMargin || lp.topMargin != targetTopMargin) {
                    lp.bottomMargin = targetBottomMargin
                    lp.topMargin = targetTopMargin
                    flRoot.layoutParams = lp
                }
            }

            // Icon circle badge
            val badgeBgColor = if (row.isUncategorized) {
                ColorUtils.setAlphaComponent(textSecondary, 36)
            } else {
                ColorUtils.setAlphaComponent(primaryColor, 42)
            }
            flIconBg.background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(badgeBgColor)
            }
            val iconDrawableRes = row.icon.drawableRes
            if (iconDrawableRes != null) {
                ivIcon.setImageResource(iconDrawableRes)
            } else {
                ivIcon.setImageDrawable(ImageVectorDrawable(row.icon.imageVector))
            }
            ivIcon.setColorFilter(if (row.isUncategorized) textSecondary else primaryColor)

            tvTitle.text = row.title
            tvTitle.setTextColor(textPrimary)

            tvCount.text = row.count.toString()
            tvCount.setTextColor(if (row.isUncategorized) textSecondary else primaryColor)
            tvCount.background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 999f * density
                setColor(
                    if (row.isUncategorized) ColorUtils.setAlphaComponent(textSecondary, 30)
                    else ColorUtils.setAlphaComponent(primaryColor, 36)
                )
            }

            ivExpand.setImageResource(R.drawable.ic_notif_chevron_down)
            ivExpand.setColorFilter(textSecondary)
            ivExpand.contentDescription = if (row.isExpanded) "Collapse ${row.title}" else "Expand ${row.title}"
            val targetRotation = if (row.isExpanded) 180f else 0f
            ivExpand.animate().cancel()
            if (animateExpandChange) {
                ivExpand.animate()
                    .rotation(targetRotation)
                    .setDuration(240L)
                    .setInterpolator(PathInterpolator(0.4f, 0f, 0.2f, 1f))
                    .start()
            } else {
                ivExpand.rotation = targetRotation
            }

            flRoot.setOnClickListener {
                val pos = bindingAdapterPosition
                val latestRow = (if (pos != RecyclerView.NO_POSITION) {
                    (renderedEntries.getOrNull(pos) as? AdapterEntry.CategoryHeader)?.row
                } else null) ?: row

                NotificationCategoryManager.toggleCategoryExpanded(
                    context = context,
                    categoryId = latestRow.categoryId,
                    defaultExpanded = true
                )
                rebuildAndDispatchDiff(toggledCategoryId = latestRow.categoryId)
                onCategoryToggled?.invoke()
            }
        }
    }

    inner class FooterViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val llFooterRoot: LinearLayout = itemView.findViewById(R.id.ll_notif_footer_root)
        private val btnClearAll: LinearLayout = itemView.findViewById(R.id.btn_notif_clear_all)
        private val tvClearAllText: TextView = itemView.findViewById(R.id.tv_notif_clear_all_text)
        private val ivClearAllIcon: ImageView = itemView.findViewById(R.id.iv_notif_clear_all_icon)

        fun bind() {
            val context = itemView.context
            val density = context.resources.displayMetrics.density
            val isDarkTheme = isDark

            val disableBg = com.example.data.PanelPreferences.disableClearAllBackground.value
            val useFab = com.example.data.PanelPreferences.useClearAllFab.value
            val fabPos = com.example.data.PanelPreferences.clearAllFabPosition.value
            val fabShapeId = com.example.data.PanelPreferences.clearAllFabShapeId.value
            val fabIcon = com.example.data.PanelPreferences.clearAllFabIcon.value
            val disableClearAllLabel = com.example.data.PanelPreferences.disableClearAllLabel.value
            val clearAllIconSize = com.example.data.PanelPreferences.clearAllIconSize.value
            val showMonetSurface = com.example.data.PanelPreferences.showMonetSurfaceBackground.value

            llFooterRoot.clipChildren = false
            llFooterRoot.clipToPadding = false
            llFooterRoot.clipToOutline = false
            llFooterRoot.outlineProvider = null
            btnClearAll.clipChildren = false
            btnClearAll.clipToPadding = false
            btnClearAll.clipToOutline = false
            btnClearAll.outlineProvider = null

            if (!useFab) {
                // When FAB button is disabled: "Clear All" button remains on right side anyway
                llFooterRoot.gravity = android.view.Gravity.END or android.view.Gravity.CENTER_VERTICAL

                val params = btnClearAll.layoutParams as ViewGroup.MarginLayoutParams
                params.width = ViewGroup.LayoutParams.WRAP_CONTENT
                params.height = ViewGroup.LayoutParams.WRAP_CONTENT
                btnClearAll.layoutParams = params

                if (disableClearAllLabel) {
                    tvClearAllText.visibility = View.GONE
                    llFooterRoot.setPadding(0, (6 * density).toInt(), (12 * density).toInt(), (12 * density).toInt())
                    btnClearAll.setPadding((8 * density).toInt(), (8 * density).toInt(), (8 * density).toInt(), (8 * density).toInt())
                } else {
                    tvClearAllText.visibility = View.VISIBLE
                    llFooterRoot.setPadding(0, (10 * density).toInt(), (12 * density).toInt(), (20 * density).toInt())
                    btnClearAll.setPadding((16 * density).toInt(), (8 * density).toInt(), (16 * density).toInt(), (8 * density).toInt())
                }
                btnClearAll.gravity = android.view.Gravity.CENTER_VERTICAL

                val iconParams = ivClearAllIcon.layoutParams as ViewGroup.MarginLayoutParams
                val iconSizePx = if (disableClearAllLabel) (clearAllIconSize * density).toInt() else (16 * density).toInt()
                iconParams.width = iconSizePx
                iconParams.height = iconSizePx
                iconParams.marginStart = 0
                ivClearAllIcon.layoutParams = iconParams
                ivClearAllIcon.setImageResource(fabIcon.drawableRes)

                val clearAllAccent = MonetThemeHelper.getClearAllAccent(context, isDarkTheme)
                val clearAllTextColor = if (disableClearAllLabel) {
                    if (showMonetSurface) {
                        clearAllAccent
                    } else {
                        android.graphics.Color.WHITE
                    }
                } else if (disableBg) {
                    clearAllAccent
                } else {
                    if (isDarkTheme) android.graphics.Color.BLACK else android.graphics.Color.WHITE
                }
                tvClearAllText.setTextColor(clearAllTextColor)
                ivClearAllIcon.setColorFilter(clearAllTextColor)

                val enablePanelShadows = com.example.data.PanelPreferences.enablePanelShadows.value
                val shadowElevation = com.example.data.PanelPreferences.panelShadowElevation.value
                val panelShadowAlpha = com.example.data.PanelPreferences.panelShadowAlpha.value
                val panelShadowOffsetY = com.example.data.PanelPreferences.panelShadowOffsetY.value
                val effectiveButtonElevation = if (enablePanelShadows) (if (shadowElevation > 0f) shadowElevation else 6f) else 6f

                if (disableClearAllLabel || disableBg) {
                    btnClearAll.background = null
                    btnClearAll.elevation = 0f
                    btnClearAll.translationY = 0f
                } else {
                    btnClearAll.elevation = 0f
                    btnClearAll.translationY = 0f
                    btnClearAll.clipChildren = false
                    btnClearAll.clipToPadding = false
                    btnClearAll.clipToOutline = false
                    btnClearAll.outlineProvider = null
                    val pillDrawable = MonetThemeHelper.createMonetPrimaryPillDrawable(context, isDarkTheme, 999f * density, customBgColor = clearAllAccent)
                    CustomShadowHelper.applyCustomShadowBackground(
                        view = btnClearAll,
                        contentDrawable = pillDrawable,
                        isPill = true,
                        elevation = effectiveButtonElevation,
                        isDark = isDarkTheme,
                        customAlpha = panelShadowAlpha,
                        customOffsetY = panelShadowOffsetY
                    )
                }
                llFooterRoot.clipChildren = false
                llFooterRoot.clipToPadding = false
            } else {
                // When FAB button is enabled: positioned according to fabPos and bigger (64dp)
                llFooterRoot.gravity = when (fabPos) {
                    com.example.data.ClearAllFabPosition.LEFT -> android.view.Gravity.START or android.view.Gravity.CENTER_VERTICAL
                    com.example.data.ClearAllFabPosition.RIGHT -> android.view.Gravity.END or android.view.Gravity.CENTER_VERTICAL
                    com.example.data.ClearAllFabPosition.CENTER -> android.view.Gravity.CENTER
                }

                tvClearAllText.visibility = View.GONE
                val fabSize = com.example.data.PanelPreferences.clearAllFabSize.value
                val params = btnClearAll.layoutParams as ViewGroup.MarginLayoutParams
                params.width = (fabSize * density).toInt()
                params.height = (fabSize * density).toInt()
                btnClearAll.layoutParams = params
                btnClearAll.setPadding(0, 0, 0, 0)
                btnClearAll.gravity = android.view.Gravity.CENTER

                val iconParams = ivClearAllIcon.layoutParams as ViewGroup.MarginLayoutParams
                val iconSize = (fabSize * (30f / 64f) * density).toInt()
                iconParams.width = iconSize
                iconParams.height = iconSize
                iconParams.marginStart = 0
                ivClearAllIcon.layoutParams = iconParams
                ivClearAllIcon.setImageResource(fabIcon.drawableRes)

                val clearAllAccent = MonetThemeHelper.getClearAllAccent(context, isDarkTheme)
                val tintColor = if (disableClearAllLabel) {
                    if (showMonetSurface) clearAllAccent else android.graphics.Color.WHITE
                } else if (disableBg) {
                    MonetThemeHelper.getPrimaryAccent(context, isDarkTheme)
                } else {
                    if (isDarkTheme) android.graphics.Color.BLACK else android.graphics.Color.WHITE
                }
                ivClearAllIcon.setColorFilter(tintColor)

                val enablePanelShadows = com.example.data.PanelPreferences.enablePanelShadows.value
                val shadowElevation = com.example.data.PanelPreferences.panelShadowElevation.value
                val panelShadowAlpha = com.example.data.PanelPreferences.panelShadowAlpha.value
                val panelShadowOffsetY = com.example.data.PanelPreferences.panelShadowOffsetY.value
                if (disableBg) {
                    btnClearAll.background = null
                    btnClearAll.elevation = 0f
                    btnClearAll.translationY = 0f
                } else {
                    btnClearAll.elevation = 0f
                    btnClearAll.translationY = 0f
                    btnClearAll.clipChildren = false
                    btnClearAll.clipToPadding = false
                    btnClearAll.clipToOutline = false
                    btnClearAll.outlineProvider = null
                    val primaryColor = MonetThemeHelper.getPrimaryAccent(context, isDarkTheme)
                    val shapeDrawable = com.example.ui.shape.QsShapeManager.createDrawable(fabShapeId, primaryColor)
                    val maskDrawable = com.example.ui.shape.QsShapeManager.createDrawable(fabShapeId, android.graphics.Color.WHITE)
                    val rippleColor = if (isDarkTheme) android.graphics.Color.parseColor("#44FFFFFF") else android.graphics.Color.parseColor("#33000000")
                    val rippleDrawable = android.graphics.drawable.RippleDrawable(
                        android.content.res.ColorStateList.valueOf(rippleColor),
                        shapeDrawable,
                        maskDrawable
                    )
                    val shapeItem = com.example.ui.shape.QsShapeManager.getShapeItem(fabShapeId)
                    val effectiveFabElevation = if (enablePanelShadows) (if (shadowElevation > 0f) shadowElevation else 6f) else 6f
                    CustomShadowHelper.applyCustomShadowBackground(
                        btnClearAll,
                        rippleDrawable,
                        pathData = shapeItem.pathData,
                        viewportWidth = shapeItem.viewportWidth,
                        viewportHeight = shapeItem.viewportHeight,
                        elevation = effectiveFabElevation,
                        isDark = isDarkTheme,
                        customAlpha = panelShadowAlpha,
                        customOffsetY = panelShadowOffsetY
                    )
                }
                llFooterRoot.clipChildren = false
                llFooterRoot.clipToPadding = false
            }

            btnClearAll.setOnClickListener {
                val shouldRotate = useFab && !disableClearAllLabel
                val anim = btnClearAll.animate()
                    .scaleX(0.85f)
                    .scaleY(0.85f)
                if (shouldRotate) {
                    anim.rotationBy(180f)
                }
                anim.setDuration(180)
                    .withEndAction {
                        btnClearAll.scaleX = 1f
                        btnClearAll.scaleY = 1f
                        btnClearAll.rotation = 0f
                    }
                    .start()
                if (onRequestClearAnimation != null) {
                    onRequestClearAnimation?.invoke()
                } else {
                    onClearAll?.invoke()
                }
            }
        }
    }

    inner class MediaPlayerViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView), BlurRegionCardHolder {
        private val flRoot: FrameLayout = itemView.findViewById(R.id.media_card_root)
        private var lastBlurRadiiPx: Pair<Float, Float> = 0f to 0f

        override fun blurTargetView(): View = flRoot
        override fun blurCornerRadiiPx(): Pair<Float, Float> = lastBlurRadiiPx
        private val ivArtwork: ImageView = itemView.findViewById(R.id.iv_media_artwork)
        private val vArtworkGradient: View = itemView.findViewById(R.id.v_media_artwork_gradient)
        private val flArtworkFallback: View = itemView.findViewById(R.id.fl_media_artwork_fallback)
        private val ivArtworkFallback: ImageView = itemView.findViewById(R.id.iv_media_artwork_fallback)
        private val ivAppIcon: ImageView = itemView.findViewById(R.id.iv_media_app_icon)
        private val tvAppName: TextView = itemView.findViewById(R.id.tv_media_app_name)
        private val btnToggleSeekBar: ImageButton = itemView.findViewById(R.id.btn_media_toggle_seekbar)
        private val btnClose: ImageButton = itemView.findViewById(R.id.btn_media_close)
        private val tvTitle: TextView = itemView.findViewById(R.id.tv_media_title)
        private val tvArtist: TextView = itemView.findViewById(R.id.tv_media_artist)
        private val btnShuffle: ImageButton = itemView.findViewById(R.id.btn_media_shuffle)
        private val btnPrevious: ImageButton = itemView.findViewById(R.id.btn_media_previous)
        private val btnPlayPause: ImageButton = itemView.findViewById(R.id.btn_media_play_pause)
        private val btnNext: ImageButton = itemView.findViewById(R.id.btn_media_next)
        private val btnRepeat: ImageButton = itemView.findViewById(R.id.btn_media_repeat)
        private val btnFavorite: ImageButton = itemView.findViewById(R.id.btn_media_favorite)
        private val llSeekbarContainer: LinearLayout = itemView.findViewById(R.id.ll_media_seekbar_container)
        private val wavySeekBar: WavyProgressView = itemView.findViewById(R.id.v_media_wavy_seekbar)
        private val tvCurrTime: TextView = itemView.findViewById(R.id.tv_media_curr_time)
        private val tvTotalTime: TextView = itemView.findViewById(R.id.tv_media_total_time)

        private var isSeekBarVisible = true
        private var lastRawArtwork: Bitmap? = null
        private var lastTrimmedArtwork: Bitmap? = null
        private var lastColorsArtwork: Bitmap? = null
        private var lastExtractedColors: com.example.ui.overlay.MediaNotificationColors? = null
        private var lastBgSignature: String? = null
        private var lastArtworkVisualSignature: String? = null
        private var lastMediaPkg: String? = null
        private var cachedAppLabel: String? = null
        private var cachedAppIconDrawable: android.graphics.drawable.Drawable? = null

        fun bind(mediaState: MediaState, isFirstInGroup: Boolean, isLastInGroup: Boolean) {
            val context = itemView.context
            val density = context.resources.displayMetrics.density

            val artwork = mediaState.artworkBitmap?.takeIf { !it.isRecycled }
            if (artwork != null) {
                if (artwork !== lastRawArtwork || lastTrimmedArtwork?.isRecycled == true) {
                    lastRawArtwork = artwork
                    lastTrimmedArtwork = trimTopBottomBlackLines(artwork)
                }
            } else {
                lastRawArtwork = null
                lastTrimmedArtwork = null
                lastColorsArtwork = null
                lastExtractedColors = null
            }
            val displayBitmap = lastTrimmedArtwork?.takeIf { !it.isRecycled } ?: artwork

            val useMediaArtworkColors = PanelPreferences.useMediaArtworkColors.value
            val isPanelCustomized = PanelPreferences.qsPanelBackgroundColor.value != null ||
                PanelPreferences.getPanelContainerColorTertiary(isDark).value ||
                PanelPreferences.getPanelContainerHue(isDark).value != 0f ||
                PanelPreferences.getPanelContainerSat(isDark).value != 1f ||
                PanelPreferences.getPanelContainerVal(isDark).value != 1f ||
                PanelPreferences.showMonetSurfaceBackground.value

            val fallbackBg = customCardBackgroundColor ?: if (isDark) Color.parseColor("#25262B") else Color.parseColor("#EAEBEF")
            val fallbackAccent = customPrimaryColor ?: MonetThemeHelper.getPrimaryAccent(context, isDark)

            val enableContainerBlur = PanelPreferences.enableContainerBlur.value && com.example.ui.overlay.isAndroid16FrostedGlassSupported()
            val enableNotificationBlur = PanelPreferences.enableNotificationBlur.value
            val notificationTransparency = PanelPreferences.notificationTransparency.value
            val frostedAlpha = 1f - notificationTransparency.coerceIn(0f, 1f)

            val rawCardBgColorInt: Int
            val accentColorInt: Int
            if (useMediaArtworkColors && displayBitmap != null && !isPanelCustomized) {
                val extractedColors = if (displayBitmap === lastColorsArtwork && lastExtractedColors != null) {
                    lastExtractedColors!!
                } else {
                    val palette = Palette.from(displayBitmap)
                        .maximumColorCount(32)
                        .clearFilters()
                        .generate()
                    extractAndroidQNotificationColors(displayBitmap, palette).also {
                        lastColorsArtwork = displayBitmap
                        lastExtractedColors = it
                    }
                }
                rawCardBgColorInt = extractedColors.backgroundColor.toArgb()
                accentColorInt = extractedColors.accentColor.toArgb()
            } else {
                rawCardBgColorInt = fallbackBg
                accentColorInt = fallbackAccent
            }
            val cardBgColorInt = if (enableContainerBlur || notificationTransparency > 0f) {
                ColorUtils.setAlphaComponent(rawCardBgColorInt, (frostedAlpha * 255).toInt())
            } else {
                rawCardBgColorInt
            }
            val subTextColorInt = ColorUtils.setAlphaComponent(accentColorInt, (255 * 0.80f).toInt())
            val dimAccentColorInt = ColorUtils.setAlphaComponent(accentColorInt, (255 * 0.45f).toInt())

            // 1. Dynamic Shape & Corner Radii following panel preferences
            val panelGlobalCornerEnabled = PanelPreferences.panelGlobalCornerEnabled.value
            val panelOuterCorner = PanelPreferences.panelOuterCorner.value
            val panelInnerCorner = PanelPreferences.panelInnerCorner.value

            val isOreoStyle = PanelPreferences.isAndroidOreoStyle(context)
            val isKitKatStyle = PanelPreferences.isAndroidKitKatStyle(context)
            val joinNotifications = PanelPreferences.removeNotificationSpacing.value && !isOreoStyle && !isKitKatStyle
            val outerCornerPx = panelOuterCorner * density
            val innerCornerPx = (if (panelGlobalCornerEnabled) panelOuterCorner else panelInnerCorner) * density

            val topRadius = if (joinNotifications) {
                if (isFirstInGroup) outerCornerPx else 0f
            } else {
                if (isFirstInGroup) outerCornerPx else innerCornerPx
            }
            val bottomRadius = if (joinNotifications) {
                if (isLastInGroup) outerCornerPx else 0f
            } else {
                if (isLastInGroup) outerCornerPx else innerCornerPx
            }
            lastBlurRadiiPx = if (isOreoStyle) (0f to 0f) else (topRadius to bottomRadius)
            val radii = if (isOreoStyle) {
                FloatArray(8) { 0f }
            } else {
                floatArrayOf(
                    topRadius, topRadius,
                    topRadius, topRadius,
                    bottomRadius, bottomRadius,
                    bottomRadius, bottomRadius
                )
            }

            val enablePanelShadows = PanelPreferences.enablePanelShadows.value
            val shadowElevation = PanelPreferences.panelShadowElevation.value
            val panelShadowAlpha = PanelPreferences.panelShadowAlpha.value
            val panelShadowOffsetY = PanelPreferences.panelShadowOffsetY.value
            val enableTopRim = PanelPreferences.enablePanelTopRim.value
            val effectiveTopRim = enableTopRim && !isKitKatStyle && (!joinNotifications || isFirstInGroup)
            val joinDividerColor = if (joinNotifications && !isLastInGroup) {
                if (isDark) Color.parseColor("#29FFFFFF") else Color.parseColor("#1F000000")
            } else null
            val liquidActive = PanelPreferences.isLiquidGlassActive()
            val refractionSensitivity = PanelPreferences.glassRefractionSensitivity.value
            val bevelSensitivity = PanelPreferences.glassBevelSensitivity.value

            val bgSig = "$isOreoStyle|$joinNotifications|$isFirstInGroup|$isLastInGroup|$joinDividerColor|$isDark|$cardBgColorInt|$topRadius|$bottomRadius|$enableContainerBlur|$enableNotificationBlur|$notificationTransparency|$enablePanelShadows|$shadowElevation|$panelShadowAlpha|$panelShadowOffsetY|$effectiveTopRim|$liquidActive|$refractionSensitivity|$bevelSensitivity"
            if (bgSig != lastBgSignature) {
                lastBgSignature = bgSig
                val contentDrawable = if (isOreoStyle && !enableContainerBlur) {
                    val strokeColor = if (isDark) Color.parseColor("#33FFFFFF") else Color.parseColor("#33000000")
                    val strokePx = (1 * density).toInt().coerceAtLeast(1)
                    val baseDrawable = GradientDrawable().apply {
                        shape = GradientDrawable.RECTANGLE
                        setColor(cardBgColorInt)
                    }
                    val strokeDrawable = GradientDrawable().apply {
                        shape = GradientDrawable.RECTANGLE
                        setStroke(strokePx, strokeColor)
                        setColor(Color.TRANSPARENT)
                    }
                    android.graphics.drawable.LayerDrawable(arrayOf(baseDrawable, strokeDrawable)).apply {
                        setLayerInset(1, -strokePx, 0, -strokePx, 0)
                    }
                } else {
                    GradientDrawable().apply {
                        shape = GradientDrawable.RECTANGLE
                        cornerRadii = radii
                        setColor(cardBgColorInt)
                    }
                }

                CustomShadowHelper.applyCustomShadowBackground(
                    view = flRoot,
                    contentDrawable = contentDrawable,
                    radii = radii,
                    elevation = if (enablePanelShadows && !isOreoStyle) shadowElevation else 0f,
                    isDark = isDark,
                    customAlpha = panelShadowAlpha,
                    customOffsetY = panelShadowOffsetY,
                    enableTopRimBackground = effectiveTopRim,
                    enableFrostedGlass = enableContainerBlur && enableNotificationBlur,
                    frostedTransparency = notificationTransparency,
                    enableGlassRefraction = liquidActive,
                    glassRefractionSensitivity = refractionSensitivity,
                    glassBevelSensitivity = bevelSensitivity,
                    bottomDividerColor = joinDividerColor
                )
                CustomShadowHelper.applyPanelTopRimForeground(
                    view = flRoot,
                    enabled = effectiveTopRim,
                    radii = radii
                )
            }
            flRoot.elevation = 0f
            flRoot.translationY = 0f
            flRoot.clipChildren = false
            flRoot.clipToPadding = false
            flRoot.clipToOutline = false
            flRoot.outlineProvider = null

            // Distance between notification & media items: 4dp (0dp when joined or Oreo style)
            val lp = flRoot.layoutParams as? ViewGroup.MarginLayoutParams
            if (lp != null) {
                val targetBottomMargin = if (isOreoStyle || joinNotifications) 0 else (4f * density).toInt()
                val targetTopMargin = if (isOreoStyle || joinNotifications) 0 else lp.topMargin
                if (lp.bottomMargin != targetBottomMargin || lp.topMargin != targetTopMargin) {
                    lp.bottomMargin = targetBottomMargin
                    lp.topMargin = targetTopMargin
                    flRoot.layoutParams = lp
                }
            }

            // 2. Right-side Artwork & Gradient
            val artSig = "${System.identityHashCode(displayBitmap)}|$cardBgColorInt|$accentColorInt|$topRadius|$bottomRadius|$isDark"
            if (artSig != lastArtworkVisualSignature) {
                lastArtworkVisualSignature = artSig
                if (displayBitmap != null) {
                    ivArtwork.visibility = View.VISIBLE
                    ivArtwork.setImageBitmap(displayBitmap)
                    flArtworkFallback.visibility = View.GONE

                    val gradient = GradientDrawable(
                        GradientDrawable.Orientation.LEFT_RIGHT,
                        intArrayOf(
                            cardBgColorInt,
                            ColorUtils.setAlphaComponent(cardBgColorInt, (255 * 0.92f).toInt()),
                            ColorUtils.setAlphaComponent(cardBgColorInt, (255 * 0.50f).toInt()),
                            Color.TRANSPARENT
                        )
                    )
                    vArtworkGradient.background = gradient
                    vArtworkGradient.visibility = View.VISIBLE

                    val artworkOutlineProvider = object : ViewOutlineProvider() {
                        override fun getOutline(view: View, outline: Outline) {
                            val path = Path().apply {
                                addRoundRect(
                                    0f, 0f, view.width.toFloat(), view.height.toFloat(),
                                    radii,
                                    Path.Direction.CW
                                )
                            }
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                outline.setPath(path)
                            } else {
                                @Suppress("DEPRECATION")
                                outline.setConvexPath(path)
                            }
                        }
                    }
                    ivArtwork.outlineProvider = artworkOutlineProvider
                    ivArtwork.clipToOutline = true
                    vArtworkGradient.outlineProvider = artworkOutlineProvider
                    vArtworkGradient.clipToOutline = true
                } else {
                    ivArtwork.setImageDrawable(null)
                    ivArtwork.visibility = View.GONE
                    vArtworkGradient.visibility = View.GONE
                    flArtworkFallback.visibility = View.VISIBLE

                    val neutralBadgeColor = if (isDark) Color.parseColor("#34363C") else Color.parseColor("#DCDFE6")
                    val badgeDrawable = GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setColor(neutralBadgeColor)
                    }
                    ivArtworkFallback.background = badgeDrawable
                    val pad = (10 * density).toInt()
                    ivArtworkFallback.setPadding(pad, pad, pad, pad)
                    ivArtworkFallback.setColorFilter(accentColorInt)
                }
            }

            // 3. App Title & Icon (cached by packageName)
            if (mediaState.packageName != lastMediaPkg) {
                lastMediaPkg = mediaState.packageName
                cachedAppLabel = if (mediaState.packageName.isNotBlank()) {
                    try {
                        val pm = context.packageManager
                        val info = pm.getApplicationInfo(mediaState.packageName, 0)
                        pm.getApplicationLabel(info).toString()
                    } catch (_: Exception) {
                        "Music Player"
                    }
                } else {
                    "Music Player"
                }
                cachedAppIconDrawable = if (mediaState.packageName.isNotBlank()) {
                    try {
                        context.packageManager.getApplicationIcon(mediaState.packageName)
                    } catch (_: Exception) {
                        null
                    }
                } else {
                    null
                }
            }
            val displayAppName = if (mediaState.appName.isNotBlank() && mediaState.appName != "MUSER") {
                mediaState.appName
            } else {
                cachedAppLabel ?: "Music Player"
            }
            tvAppName.text = displayAppName
            tvAppName.setTextColor(accentColorInt)

            val resolvedIcon = cachedAppIconDrawable
            if (resolvedIcon != null) {
                ivAppIcon.setImageDrawable(resolvedIcon)
                ivAppIcon.colorFilter = null
                ivAppIcon.visibility = View.VISIBLE
            } else {
                ivAppIcon.setImageResource(R.drawable.ic_media_play)
                ivAppIcon.setColorFilter(accentColorInt)
                ivAppIcon.visibility = View.VISIBLE
            }

            btnToggleSeekBar.setColorFilter(accentColorInt)
            btnToggleSeekBar.setImageResource(
                if (isSeekBarVisible) R.drawable.ic_notif_chevron_up else R.drawable.ic_notif_chevron_down
            )
            btnToggleSeekBar.setOnClickListener {
                isSeekBarVisible = !isSeekBarVisible
                llSeekbarContainer.visibility = if (isSeekBarVisible) View.VISIBLE else View.GONE
                btnToggleSeekBar.setImageResource(
                    if (isSeekBarVisible) R.drawable.ic_notif_chevron_up else R.drawable.ic_notif_chevron_down
                )
            }

            btnClose.setColorFilter(accentColorInt)
            btnClose.setOnClickListener {
                MediaSessionManagerHelper.stopAndDismissSession(mediaState.sessionIndex)
            }

            // 4. Track Info
            tvTitle.text = mediaState.title.ifBlank { "Track Title" }
            tvTitle.setTextColor(accentColorInt)

            val artist = mediaState.artist.ifBlank { "" }
            if (artist.isNotBlank()) {
                tvArtist.text = artist
                tvArtist.setTextColor(subTextColorInt)
                tvArtist.visibility = View.VISIBLE
            } else {
                tvArtist.visibility = View.GONE
            }

            // 5. Playback Buttons
            if (mediaState.supportsShuffle) {
                btnShuffle.visibility = View.VISIBLE
                val isShuffleActive = mediaState.shuffleMode != 0 && mediaState.shuffleMode != -1
                btnShuffle.setColorFilter(if (isShuffleActive) accentColorInt else dimAccentColorInt)
                btnShuffle.setOnClickListener {
                    MediaSessionManagerHelper.toggleShuffleForSession(mediaState.sessionIndex)
                }
            } else {
                btnShuffle.visibility = View.GONE
            }

            btnPrevious.setColorFilter(accentColorInt)
            btnPrevious.setOnClickListener {
                MediaSessionManagerHelper.previousForSession(mediaState.sessionIndex)
            }

            btnPlayPause.setColorFilter(accentColorInt)
            btnPlayPause.setImageResource(
                if (mediaState.isPlaying) R.drawable.ic_media_pause else R.drawable.ic_media_play
            )
            btnPlayPause.setOnClickListener {
                MediaSessionManagerHelper.playPauseForSession(mediaState.sessionIndex)
            }

            btnNext.setColorFilter(accentColorInt)
            btnNext.setOnClickListener {
                MediaSessionManagerHelper.nextForSession(mediaState.sessionIndex)
            }

            if (mediaState.supportsRepeat) {
                btnRepeat.visibility = View.VISIBLE
                val isRepeatActive = mediaState.repeatMode != 0 && mediaState.repeatMode != -1
                btnRepeat.setImageResource(
                    if (mediaState.repeatMode == 1) R.drawable.ic_media_repeat_one else R.drawable.ic_media_repeat
                )
                btnRepeat.setColorFilter(if (isRepeatActive) accentColorInt else dimAccentColorInt)
                btnRepeat.setOnClickListener {
                    MediaSessionManagerHelper.toggleRepeatForSession(mediaState.sessionIndex)
                }
            } else {
                btnRepeat.visibility = View.GONE
            }

            if (mediaState.supportsFavorite) {
                btnFavorite.visibility = View.VISIBLE
                btnFavorite.setImageResource(
                    if (mediaState.isFavorite) R.drawable.ic_heart_filled else R.drawable.ic_heart_outline
                )
                btnFavorite.setColorFilter(if (mediaState.isFavorite) accentColorInt else dimAccentColorInt)
                btnFavorite.setOnClickListener {
                    MediaSessionManagerHelper.toggleFavoriteForSession(mediaState.sessionIndex)
                }
            } else {
                btnFavorite.visibility = View.GONE
            }

            flRoot.setOnClickListener {
                MediaSessionManagerHelper.openActivePlayerAppForSession(context, mediaState.sessionIndex)
            }

            // 6. Custom Wavy Progress Bar
            val sliderSyncAll = PanelPreferences.sliderSyncAll.value
            val resolvedStyle = if (sliderSyncAll) {
                PanelPreferences.progressBarStyle.value
            } else {
                PanelPreferences.mediaSliderStyle.value
            }
            wavySeekBar.sliderStyle = resolvedStyle
            wavySeekBar.isPlaying = mediaState.isPlaying
            wavySeekBar.activeColor = accentColorInt
            wavySeekBar.thumbColor = accentColorInt
            wavySeekBar.inactiveColor = dimAccentColorInt
            if (!wavySeekBar.isCurrentlyDragging) {
                wavySeekBar.progress = mediaState.progress.coerceIn(0f, 1f)
                tvCurrTime.text = MediaState.formatDuration(mediaState.currentPositionMs)
            }

            wavySeekBar.onSeekListener = { progress ->
                val currMs = (progress * mediaState.totalDurationMs).toLong()
                tvCurrTime.text = MediaState.formatDuration(currMs)
            }

            wavySeekBar.onSeekFinalizedListener = { progress ->
                MediaSessionManagerHelper.seekToForSession(mediaState.sessionIndex, progress)
            }

            tvCurrTime.setTextColor(accentColorInt)
            tvTotalTime.setTextColor(accentColorInt)
            tvTotalTime.text = if (mediaState.totalDurationMs > 0) mediaState.formattedTotalTime else "--:--"

            llSeekbarContainer.visibility = if (isSeekBarVisible) View.VISIBLE else View.GONE
        }
    }

    inner class CompactMediaPlayerViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView), BlurRegionCardHolder {
        private val flRoot: FrameLayout = itemView.findViewById(R.id.compact_media_card_root)
        private val ivArtwork: ImageView = itemView.findViewById(R.id.iv_compact_media_artwork)
        private val tvTitle: TextView = itemView.findViewById(R.id.tv_compact_media_title)
        private val tvArtist: TextView = itemView.findViewById(R.id.tv_compact_media_artist)
        private val tvAlbum: TextView = itemView.findViewById(R.id.tv_compact_media_album)
        private val btnPrevious: ImageButton = itemView.findViewById(R.id.btn_compact_media_previous)
        private val btnPlayPause: ImageButton = itemView.findViewById(R.id.btn_compact_media_play_pause)
        private val btnNext: ImageButton = itemView.findViewById(R.id.btn_compact_media_next)
        private var lastBlurRadiiPx: Pair<Float, Float> = 0f to 0f
        private var lastCompactArtworkSig: String? = null
        private var lastCompactBgSig: String? = null

        override fun blurTargetView(): View = flRoot
        override fun blurCornerRadiiPx(): Pair<Float, Float> = lastBlurRadiiPx

        fun bind(mediaState: MediaState, isFirstInGroup: Boolean, isLastInGroup: Boolean) {
            val context = itemView.context
            val density = context.resources.displayMetrics.density

            val isOreoStyle = PanelPreferences.isAndroidOreoStyle(context)
            val isDarkTheme = isDark

            // 1. Metadata: Song name, Artist name, Album name
            tvTitle.text = mediaState.title.ifBlank { "Track Title" }
            tvArtist.text = mediaState.artist.ifBlank { "Unknown Artist" }
            val albumText = mediaState.album.ifBlank {
                if (mediaState.appName.isNotBlank()) mediaState.appName else "Media Player"
            }
            tvAlbum.text = albumText

            // Colors
            val primaryTextColor = if (isDarkTheme) Color.WHITE else Color.parseColor("#1C1B1F")
            val secondaryTextColor = if (isDarkTheme) Color.parseColor("#B0B0B0") else Color.parseColor("#49454F")
            val tertiaryTextColor = if (isDarkTheme) Color.parseColor("#8E8E93") else Color.parseColor("#79747E")

            tvTitle.setTextColor(primaryTextColor)
            tvArtist.setTextColor(secondaryTextColor)
            tvAlbum.setTextColor(tertiaryTextColor)

            // 2. Play/Pause state and control buttons
            val playPauseRes = if (mediaState.isPlaying) R.drawable.ic_media_pause else R.drawable.ic_media_play
            btnPlayPause.setImageResource(playPauseRes)
            btnPlayPause.setColorFilter(primaryTextColor)
            btnPrevious.setColorFilter(primaryTextColor)
            btnNext.setColorFilter(primaryTextColor)

            // 3. Media Artwork (44x44dp matching screenshot, using outer corner radius slider)
            val panelGlobalCornerEnabled = PanelPreferences.panelGlobalCornerEnabled.value
            val panelOuterCorner = PanelPreferences.panelOuterCorner.value
            val panelInnerCorner = PanelPreferences.panelInnerCorner.value

            val outerCornerPx = panelOuterCorner * density
            val innerCornerPx = (if (panelGlobalCornerEnabled) panelOuterCorner else panelInnerCorner) * density

            val artwork = mediaState.artworkBitmap?.takeIf { !it.isRecycled }
            val compactArtSig = "${System.identityHashCode(artwork)}|$outerCornerPx|$isDarkTheme"
            if (compactArtSig != lastCompactArtworkSig) {
                lastCompactArtworkSig = compactArtSig
                ivArtwork.outlineProvider = object : ViewOutlineProvider() {
                    override fun getOutline(view: View, outline: Outline) {
                        outline.setRoundRect(0, 0, view.width, view.height, outerCornerPx)
                    }
                }
                ivArtwork.clipToOutline = true

                if (artwork != null) {
                    ivArtwork.setImageBitmap(artwork)
                    ivArtwork.background = null
                    ivArtwork.clearColorFilter()
                    ivArtwork.setPadding(0, 0, 0, 0)
                } else {
                    ivArtwork.setImageResource(R.drawable.ic_media_music_note)
                    val fallbackBg = GradientDrawable().apply {
                        shape = GradientDrawable.RECTANGLE
                        cornerRadius = outerCornerPx
                        setColor(if (isDarkTheme) Color.parseColor("#424242") else Color.parseColor("#E0E0E0"))
                    }
                    ivArtwork.background = fallbackBg
                    ivArtwork.setColorFilter(primaryTextColor)
                    val pad = (8 * density).toInt()
                    ivArtwork.setPadding(pad, pad, pad, pad)
                }
            }

            // 4. Click Actions
            btnPrevious.setOnClickListener {
                MediaSessionManagerHelper.previousForSession(mediaState.sessionIndex)
            }
            btnPlayPause.setOnClickListener {
                MediaSessionManagerHelper.playPauseForSession(mediaState.sessionIndex)
            }
            btnNext.setOnClickListener {
                MediaSessionManagerHelper.nextForSession(mediaState.sessionIndex)
            }
            flRoot.setOnClickListener {
                MediaSessionManagerHelper.openActivePlayerApp(context)
            }

            // 5. Card Background & Dynamic Corner Radii (Corner Radius Slider)
            val isKitKatStyle = PanelPreferences.isAndroidKitKatStyle(context)
            val joinNotifications = PanelPreferences.removeNotificationSpacing.value && !isOreoStyle && !isKitKatStyle
            val topRadius = if (joinNotifications) {
                if (isFirstInGroup) outerCornerPx else 0f
            } else {
                if (isFirstInGroup) outerCornerPx else innerCornerPx
            }
            val bottomRadius = if (joinNotifications) {
                if (isLastInGroup) outerCornerPx else 0f
            } else {
                if (isLastInGroup) outerCornerPx else innerCornerPx
            }
            lastBlurRadiiPx = if (isOreoStyle) (0f to 0f) else (topRadius to bottomRadius)
            val radii = if (isOreoStyle) {
                FloatArray(8) { 0f }
            } else {
                floatArrayOf(
                    topRadius, topRadius,
                    topRadius, topRadius,
                    bottomRadius, bottomRadius,
                    bottomRadius, bottomRadius
                )
            }

            val enableContainerBlur = PanelPreferences.enableContainerBlur.value && com.example.ui.overlay.isAndroid16FrostedGlassSupported()
            val enableNotificationBlur = PanelPreferences.enableNotificationBlur.value
            val notificationTransparency = PanelPreferences.notificationTransparency.value
            val frostedAlpha = 1f - notificationTransparency.coerceIn(0f, 1f)

            val rawCardBg = if (isOreoStyle) {
                if (isDarkTheme) Color.parseColor("#212121") else Color.WHITE
            } else {
                customCardBackgroundColor ?: MonetThemeHelper.getCardBackground(context, isDarkTheme)
            }
            val cardBg = if (enableContainerBlur || notificationTransparency > 0f) {
                ColorUtils.setAlphaComponent(rawCardBg, (frostedAlpha * 255).toInt())
            } else {
                rawCardBg
            }

            val enablePanelShadows = PanelPreferences.enablePanelShadows.value
            val shadowElevation = PanelPreferences.panelShadowElevation.value
            val panelShadowAlpha = PanelPreferences.panelShadowAlpha.value
            val panelShadowOffsetY = PanelPreferences.panelShadowOffsetY.value
            val enableTopRim = PanelPreferences.enablePanelTopRim.value
            val effectiveTopRim = enableTopRim && !isKitKatStyle && (!joinNotifications || isFirstInGroup)
            val joinDividerColor = if (joinNotifications && !isLastInGroup) {
                if (isDarkTheme) Color.parseColor("#29FFFFFF") else Color.parseColor("#1F000000")
            } else null
            val liquidActive = PanelPreferences.isLiquidGlassActive()
            val refractionSensitivity = PanelPreferences.glassRefractionSensitivity.value
            val bevelSensitivity = PanelPreferences.glassBevelSensitivity.value

            val compactBgSig = "$isOreoStyle|$joinNotifications|$isFirstInGroup|$isLastInGroup|$joinDividerColor|$isDarkTheme|$cardBg|$topRadius|$bottomRadius|$enableContainerBlur|$enableNotificationBlur|$notificationTransparency|$enablePanelShadows|$shadowElevation|$panelShadowAlpha|$panelShadowOffsetY|$effectiveTopRim|$liquidActive|$refractionSensitivity|$bevelSensitivity"
            if (compactBgSig != lastCompactBgSig) {
                lastCompactBgSig = compactBgSig
                val contentDrawable = if (isOreoStyle && !enableContainerBlur) {
                    val strokeColor = if (isDarkTheme) Color.parseColor("#33FFFFFF") else Color.parseColor("#33000000")
                    val strokePx = (1 * density).toInt().coerceAtLeast(1)
                    val baseDrawable = GradientDrawable().apply {
                        shape = GradientDrawable.RECTANGLE
                        setColor(cardBg)
                    }
                    val strokeDrawable = GradientDrawable().apply {
                        shape = GradientDrawable.RECTANGLE
                        setStroke(strokePx, strokeColor)
                        setColor(Color.TRANSPARENT)
                    }
                    android.graphics.drawable.LayerDrawable(arrayOf(baseDrawable, strokeDrawable)).apply {
                        setLayerInset(1, -strokePx, 0, -strokePx, 0)
                    }
                } else {
                    GradientDrawable().apply {
                        shape = GradientDrawable.RECTANGLE
                        cornerRadii = radii
                        setColor(cardBg)
                    }
                }

                CustomShadowHelper.applyCustomShadowBackground(
                    view = flRoot,
                    contentDrawable = contentDrawable,
                    radii = radii,
                    elevation = if (enablePanelShadows && !isOreoStyle) shadowElevation else 0f,
                    isDark = isDarkTheme,
                    customAlpha = panelShadowAlpha,
                    customOffsetY = panelShadowOffsetY,
                    enableTopRimBackground = effectiveTopRim,
                    enableFrostedGlass = enableContainerBlur && enableNotificationBlur,
                    frostedTransparency = notificationTransparency,
                    enableGlassRefraction = liquidActive,
                    glassRefractionSensitivity = refractionSensitivity,
                    glassBevelSensitivity = bevelSensitivity,
                    bottomDividerColor = joinDividerColor
                )
                CustomShadowHelper.applyPanelTopRimForeground(
                    view = flRoot,
                    enabled = effectiveTopRim,
                    radii = radii
                )
            }
            flRoot.elevation = 0f
            flRoot.translationY = 0f
            flRoot.clipChildren = false
            flRoot.clipToPadding = false
            flRoot.clipToOutline = false
            flRoot.outlineProvider = null

            val lp = flRoot.layoutParams as? ViewGroup.MarginLayoutParams
            if (lp != null) {
                val targetBottomMargin = if (isOreoStyle || joinNotifications) 0 else (4f * density).toInt()
                val targetTopMargin = if (isOreoStyle || joinNotifications) 0 else lp.topMargin
                if (lp.bottomMargin != targetBottomMargin || lp.topMargin != targetTopMargin) {
                    lp.bottomMargin = targetBottomMargin
                    lp.topMargin = targetTopMargin
                    flRoot.layoutParams = lp
                }
            }
        }
    }

    inner class NotificationViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView), BlurRegionCardHolder {
        var notificationItem: NotificationItem? = null
            private set
        val itemKey: String? get() = notificationItem?.key

        private val flRoot: FrameLayout = itemView.findViewById(R.id.fl_notif_root)
        private val ivAvatar: ImageView = itemView.findViewById(R.id.iv_notif_avatar)
        private val ivSubAppIcon: ImageView = itemView.findViewById(R.id.iv_notif_sub_app_icon)
        private val tvAppName: TextView = itemView.findViewById(R.id.tv_notif_app_name)
        private val tvTime: TextView = itemView.findViewById(R.id.tv_notif_time)
        private val ivExpand: ImageView = itemView.findViewById(R.id.iv_notif_expand)
        private val tvTitle: TextView = itemView.findViewById(R.id.tv_notif_title)
        private val tvText: TextView = itemView.findViewById(R.id.tv_notif_text)
        private val tvSubtext: TextView = itemView.findViewById(R.id.tv_notif_subtext)
        private val ivBigPicture: ImageView = itemView.findViewById(R.id.iv_notif_big_picture)
        private val pbProgress: ProgressBar = itemView.findViewById(R.id.pb_notif_progress)
        private val llActions: LinearLayout = itemView.findViewById(R.id.ll_notif_actions)
        private var lastBlurRadiiPx: Pair<Float, Float> = 0f to 0f

        override fun blurTargetView(): View = flRoot
        override fun blurCornerRadiiPx(): Pair<Float, Float> = lastBlurRadiiPx

        fun bind(row: ShadeListRow.NotificationRow, isFirstInShade: Boolean, isLastInShade: Boolean) {
            val item = row.item
            this.notificationItem = item
            val context = itemView.context
            val density = context.resources.displayMetrics.density
            val isExpanded = isItemExpanded(item)
            val isExpandable = item.actions.isNotEmpty() || !item.subText.isNullOrBlank() || item.text.length > 40 || item.bigPictureBitmap != null || item.hasProgress

            val isCall = item.channelId?.contains("call", ignoreCase = true) == true ||
                    item.packageName.contains("dialer", ignoreCase = true) ||
                    item.packageName.contains("telecom", ignoreCase = true) ||
                    item.actions.any { it.title.contains("Answer", ignoreCase = true) || it.title.contains("Decline", ignoreCase = true) }

            val isAlarm = item.channelId?.contains("alarm", ignoreCase = true) == true ||
                    item.channelId?.contains("timer", ignoreCase = true) == true ||
                    item.packageName.contains("clock", ignoreCase = true) ||
                    item.packageName.contains("deskclock", ignoreCase = true)

            val isOngoing = item.isOngoing

            // 1. Dynamic Monet Theme Colors
            val primaryColor = customPrimaryColor ?: MonetThemeHelper.getPrimaryAccent(context, isDark)
            val secondaryColor = MonetThemeHelper.getSecondaryAccent(context, isDark)
            val tertiaryColor = MonetThemeHelper.getTertiaryAccent(context, isDark)

            val disableNotifMonet = disableMonetNotifText
            val isOreoStyle = PanelPreferences.isAndroidOreoStyle(context)
            val isMarshmallowStyle = PanelPreferences.isAndroidMarshmallowStyle(context)
            val isKitKatStyle = PanelPreferences.isAndroidKitKatStyle(context)
            val isFlatStyle = isOreoStyle || isMarshmallowStyle || isKitKatStyle

            val textPrimaryColor = if (isFlatStyle) {
                if (isDark) android.graphics.Color.WHITE else android.graphics.Color.parseColor("#222222")
            } else if (disableNotifMonet) {
                if (isDark) android.graphics.Color.WHITE else android.graphics.Color.BLACK
            } else {
                MonetThemeHelper.getTextPrimary(context, isDark)
            }

            val textSecondaryColor = if (isFlatStyle) {
                if (isDark) android.graphics.Color.parseColor("#CCCCCC") else android.graphics.Color.parseColor("#555555")
            } else if (disableNotifMonet) {
                if (isDark) android.graphics.Color.WHITE else android.graphics.Color.BLACK
            } else {
                MonetThemeHelper.getTextSecondary(context, isDark)
            }

            val headerColor = if (isOreoStyle) {
                if (isDark) android.graphics.Color.parseColor("#AAAAAA") else android.graphics.Color.parseColor("#666666")
            } else if (disableNotifMonet) {
                if (isDark) android.graphics.Color.WHITE else android.graphics.Color.BLACK
            } else {
                when {
                    isCall -> primaryColor
                    isAlarm -> tertiaryColor
                    isOngoing -> secondaryColor
                    else -> tertiaryColor
                }
            }

            val subtextColor = if (isOreoStyle) {
                if (isDark) android.graphics.Color.parseColor("#AAAAAA") else android.graphics.Color.parseColor("#666666")
            } else if (disableNotifMonet) {
                if (isDark) android.graphics.Color.WHITE else android.graphics.Color.BLACK
            } else {
                tertiaryColor
            }

            val actionTextColor = if (disableNotifMonet) {
                if (isDark) android.graphics.Color.WHITE else android.graphics.Color.BLACK
            } else {
                primaryColor
            }

            val joinNotifications = com.example.data.PanelPreferences.removeNotificationSpacing.value && !isOreoStyle && !isKitKatStyle
            val panelGlobalCornerEnabled = com.example.data.PanelPreferences.panelGlobalCornerEnabled.value
            val panelOuterCorner = com.example.data.PanelPreferences.panelOuterCorner.value
            val panelInnerCorner = com.example.data.PanelPreferences.panelInnerCorner.value

            val outerCornerPx = panelOuterCorner * density
            val innerCornerPx = (if (panelGlobalCornerEnabled) panelOuterCorner else panelInnerCorner) * density

            val topRadius = if (joinNotifications) {
                if (isFirstInShade) outerCornerPx else 0f
            } else {
                if (isFirstInShade) outerCornerPx else innerCornerPx
            }
            val bottomRadius = if (joinNotifications) {
                if (isLastInShade) outerCornerPx else 0f
            } else {
                if (isLastInShade) outerCornerPx else innerCornerPx
            }
            lastBlurRadiiPx = if (isOreoStyle) (0f to 0f) else (topRadius to bottomRadius)
            val radii = if (isOreoStyle) {
                FloatArray(8) { 0f }
            } else {
                floatArrayOf(
                    topRadius, topRadius,
                    topRadius, topRadius,
                    bottomRadius, bottomRadius,
                    bottomRadius, bottomRadius
                )
            }

            val enableContainerBlur = com.example.data.PanelPreferences.enableContainerBlur.value && com.example.ui.overlay.isAndroid16FrostedGlassSupported()
            val enableNotificationBlur = com.example.data.PanelPreferences.enableNotificationBlur.value
            val notificationTransparency = com.example.data.PanelPreferences.notificationTransparency.value
            val frostedAlpha = 1f - notificationTransparency.coerceIn(0f, 1f)

            val rawCardBg = if (isOreoStyle) {
                if (isDark) Color.parseColor("#212121") else Color.WHITE
            } else {
                customCardBackgroundColor ?: MonetThemeHelper.getCardBackground(context, isDark)
            }
            val cardBg = if (enableContainerBlur || notificationTransparency > 0f) {
                ColorUtils.setAlphaComponent(rawCardBg, (frostedAlpha * 255).toInt())
            } else {
                rawCardBg
            }
            val contentDrawable = if (isOreoStyle && !enableContainerBlur) {
                val strokeColor = if (isDark) Color.parseColor("#33FFFFFF") else Color.parseColor("#33000000")
                val strokePx = (1 * density).toInt().coerceAtLeast(1)
                val baseDrawable = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    setColor(cardBg)
                }
                val strokeDrawable = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    setStroke(strokePx, strokeColor)
                    setColor(Color.TRANSPARENT)
                }
                android.graphics.drawable.LayerDrawable(arrayOf(baseDrawable, strokeDrawable)).apply {
                    setLayerInset(1, -strokePx, 0, -strokePx, 0)
                }
            } else {
                MonetThemeHelper.createMonetCardDrawable(context, isDark, radii, showStroke = false, customBgColor = cardBg)
            }

            val enablePanelShadows = com.example.data.PanelPreferences.enablePanelShadows.value
            val shadowElevation = com.example.data.PanelPreferences.panelShadowElevation.value
            val panelShadowAlpha = com.example.data.PanelPreferences.panelShadowAlpha.value
            val panelShadowOffsetY = com.example.data.PanelPreferences.panelShadowOffsetY.value
            val effectiveTopRim = com.example.data.PanelPreferences.enablePanelTopRim.value && !isKitKatStyle && (!joinNotifications || isFirstInShade)
            val joinDividerColor = if (joinNotifications && !isLastInShade) {
                if (isDark) Color.parseColor("#29FFFFFF") else Color.parseColor("#1F000000")
            } else null

            CustomShadowHelper.applyCustomShadowBackground(
                view = flRoot,
                contentDrawable = contentDrawable,
                radii = radii,
                elevation = if (enablePanelShadows && !isOreoStyle && !isKitKatStyle) shadowElevation else 0f,
                isDark = isDark,
                customAlpha = panelShadowAlpha,
                customOffsetY = panelShadowOffsetY,
                enableTopRimBackground = effectiveTopRim,
                enableFrostedGlass = enableContainerBlur && enableNotificationBlur,
                frostedTransparency = notificationTransparency,
                enableGlassRefraction = com.example.data.PanelPreferences.isLiquidGlassActive(),
                glassRefractionSensitivity = com.example.data.PanelPreferences.glassRefractionSensitivity.value,
                glassBevelSensitivity = com.example.data.PanelPreferences.glassBevelSensitivity.value,
                bottomDividerColor = joinDividerColor
            )
            CustomShadowHelper.applyPanelTopRimForeground(
                view = flRoot,
                enabled = effectiveTopRim,
                radii = radii
            )
            flRoot.elevation = 0f
            flRoot.translationY = 0f
            flRoot.clipChildren = false
            flRoot.clipToPadding = false
            flRoot.clipToOutline = false
            flRoot.outlineProvider = null

            // Distance between notifications & media cards: 4dp (0dp when joined or Oreo style)
            val lp = flRoot.layoutParams as? ViewGroup.MarginLayoutParams
            if (lp != null) {
                val targetBottomMargin = if (isOreoStyle || joinNotifications) 0 else (4f * density).toInt()
                val targetTopMargin = if (isOreoStyle || joinNotifications) 0 else lp.topMargin
                if (lp.bottomMargin != targetBottomMargin || lp.topMargin != targetTopMargin) {
                    lp.bottomMargin = targetBottomMargin
                    lp.topMargin = targetTopMargin
                    flRoot.layoutParams = lp
                }
            }

            // 2. Root Click & Long-Click
            flRoot.setOnClickListener {
                onNotificationClick(item)
            }
            flRoot.setOnLongClickListener {
                showOptionsMenu(flRoot, item, context)
                true
            }

            // 3. Avatar / App Icon
            val avatar = item.avatarBitmap
            if (avatar != null && !avatar.isRecycled) {
                val safeBmp = try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && avatar.config == Bitmap.Config.HARDWARE) {
                        avatar.copy(Bitmap.Config.ARGB_8888, false)
                    } else avatar
                } catch (_: Throwable) {
                    null
                }
                if (safeBmp != null) {
                    ivAvatar.setImageBitmap(safeBmp)
                    if (item.appIcon != null) {
                        ivSubAppIcon.visibility = View.VISIBLE
                        ivSubAppIcon.setImageDrawable(item.appIcon)
                    } else {
                        ivSubAppIcon.visibility = View.GONE
                    }
                } else if (item.appIcon != null) {
                    ivAvatar.setImageDrawable(item.appIcon)
                    ivSubAppIcon.visibility = View.GONE
                } else {
                    ivAvatar.setImageResource(R.drawable.ic_notif_bell)
                    ivAvatar.setColorFilter(if (isCall) primaryColor else if (isAlarm) tertiaryColor else primaryColor)
                    ivSubAppIcon.visibility = View.GONE
                }
            } else if (item.appIcon != null) {
                ivAvatar.setImageDrawable(item.appIcon)
                ivSubAppIcon.visibility = View.GONE
            } else {
                ivAvatar.setImageResource(R.drawable.ic_notif_bell)
                ivAvatar.setColorFilter(if (isCall) primaryColor else if (isAlarm) tertiaryColor else primaryColor)
                ivSubAppIcon.visibility = View.GONE
            }

            // 4. Header Text & Time with Monet Colors per Notification Type
            val resolvedAppName = item.appName.ifBlank { item.packageName }
            val typeBadge = when {
                isCall -> " • CALL"
                isAlarm -> " • ALARM"
                item.hasProgress -> " • PROGRESS"
                isOngoing -> " • ONGOING"
                else -> ""
            }
            tvAppName.text = "$resolvedAppName$typeBadge"
            tvAppName.setTextColor(headerColor)

            val timeFormat = DateFormat.getTimeFormat(context)
            tvTime.text = "• ${timeFormat.format(Date(item.postTime))}"
            tvTime.setTextColor(textSecondaryColor)

            // 5. Header Icons with Monet Theme tint & 6. Expand / Collapse Icon
            val expandStyle = com.example.data.PanelPreferences.notificationExpandStyle.value
            if (isExpandable) {
                ivExpand.visibility = View.VISIBLE
                val lpExpand = ivExpand.layoutParams
                when (expandStyle) {
                    com.example.data.NotificationExpandButtonStyle.CHEVRON -> {
                        ivExpand.background = null
                        ivExpand.setColorFilter(textSecondaryColor)
                        ivExpand.setImageResource(if (isExpanded) R.drawable.ic_notif_chevron_up else R.drawable.ic_notif_chevron_down)
                        ivExpand.setPadding((6 * density).toInt(), (4 * density).toInt(), (6 * density).toInt(), (4 * density).toInt())
                        lpExpand.width = (32 * density).toInt()
                        lpExpand.height = (26 * density).toInt()
                    }
                    com.example.data.NotificationExpandButtonStyle.PILL_CIRCLE -> {
                        ivExpand.background = GradientDrawable().apply {
                            shape = GradientDrawable.OVAL
                            setColor(ColorUtils.setAlphaComponent(primaryColor, 38))
                        }
                        ivExpand.setColorFilter(primaryColor)
                        ivExpand.setImageResource(if (isExpanded) R.drawable.ic_notif_chevron_up else R.drawable.ic_notif_chevron_down)
                        ivExpand.setPadding((5 * density).toInt(), (5 * density).toInt(), (5 * density).toInt(), (5 * density).toInt())
                        lpExpand.width = (26 * density).toInt()
                        lpExpand.height = (26 * density).toInt()
                    }
                    com.example.data.NotificationExpandButtonStyle.ROUNDED_SQUARE -> {
                        ivExpand.background = GradientDrawable().apply {
                            shape = GradientDrawable.RECTANGLE
                            cornerRadius = 8f * density
                            setColor(ColorUtils.setAlphaComponent(primaryColor, 32))
                            setStroke((1f * density).toInt().coerceAtLeast(1), ColorUtils.setAlphaComponent(primaryColor, 95))
                        }
                        ivExpand.setColorFilter(primaryColor)
                        ivExpand.setImageResource(if (isExpanded) R.drawable.ic_notif_chevron_up else R.drawable.ic_notif_chevron_down)
                        ivExpand.setPadding((5 * density).toInt(), (5 * density).toInt(), (5 * density).toInt(), (5 * density).toInt())
                        lpExpand.width = (26 * density).toInt()
                        lpExpand.height = (26 * density).toInt()
                    }
                    com.example.data.NotificationExpandButtonStyle.OUTLINED_RING -> {
                        ivExpand.background = GradientDrawable().apply {
                            shape = GradientDrawable.OVAL
                            setColor(Color.TRANSPARENT)
                            setStroke((1.2f * density).toInt().coerceAtLeast(1), ColorUtils.setAlphaComponent(textSecondaryColor, 150))
                        }
                        ivExpand.setColorFilter(textSecondaryColor)
                        ivExpand.setImageResource(if (isExpanded) R.drawable.ic_notif_chevron_up else R.drawable.ic_notif_chevron_down)
                        ivExpand.setPadding((5 * density).toInt(), (5 * density).toInt(), (5 * density).toInt(), (5 * density).toInt())
                        lpExpand.width = (26 * density).toInt()
                        lpExpand.height = (26 * density).toInt()
                    }
                    com.example.data.NotificationExpandButtonStyle.LABEL_PILL -> {
                        val pillBg = GradientDrawable().apply {
                            shape = GradientDrawable.RECTANGLE
                            cornerRadius = 1000f
                            setColor(ColorUtils.setAlphaComponent(primaryColor, 36))
                        }
                        ivExpand.background = pillBg
                        ivExpand.clearColorFilter()
                        val labelText = if (isExpanded) "Less" else "More"
                        val arrowRes = if (isExpanded) R.drawable.ic_notif_chevron_up else R.drawable.ic_notif_chevron_down
                        val arrowDrw = androidx.core.content.ContextCompat.getDrawable(context, arrowRes)?.mutate()
                        arrowDrw?.setTint(primaryColor)
                        ivExpand.setImageDrawable(object : android.graphics.drawable.Drawable() {
                            private val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                                color = primaryColor
                                textSize = 10f * density
                                typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
                                textAlign = android.graphics.Paint.Align.LEFT
                            }
                            override fun draw(canvas: android.graphics.Canvas) {
                                val b = bounds
                                val textW = paint.measureText(labelText)
                                val iconSize = (12 * density).toInt()
                                val gap = (2 * density).toInt()
                                val totalW = textW + gap + iconSize
                                val startX = b.centerX() - totalW / 2f
                                val fm = paint.fontMetrics
                                val baseline = b.centerY() - (fm.ascent + fm.descent) / 2f
                                canvas.drawText(labelText, startX, baseline, paint)
                                val iconLeft = (startX + textW + gap).toInt()
                                val iconTop = b.centerY() - iconSize / 2
                                arrowDrw?.setBounds(iconLeft, iconTop, iconLeft + iconSize, iconTop + iconSize)
                                arrowDrw?.draw(canvas)
                            }
                            override fun setAlpha(alpha: Int) { paint.alpha = alpha }
                            override fun setColorFilter(colorFilter: android.graphics.ColorFilter?) { paint.colorFilter = colorFilter }
                            @Suppress("OVERRIDE_DEPRECATION")
                            override fun getOpacity(): Int = android.graphics.PixelFormat.TRANSLUCENT
                        })
                        ivExpand.setPadding(0, 0, 0, 0)
                        lpExpand.width = (54 * density).toInt()
                        lpExpand.height = (24 * density).toInt()
                    }
                    com.example.data.NotificationExpandButtonStyle.ACCENT_FILLED -> {
                        val onPrimary = if (ColorUtils.calculateLuminance(primaryColor) > 0.5) Color.BLACK else Color.WHITE
                        ivExpand.background = GradientDrawable().apply {
                            shape = GradientDrawable.OVAL
                            setColor(primaryColor)
                        }
                        ivExpand.setColorFilter(onPrimary)
                        ivExpand.setImageResource(if (isExpanded) R.drawable.ic_notif_chevron_up else R.drawable.ic_notif_chevron_down)
                        ivExpand.setPadding((5 * density).toInt(), (5 * density).toInt(), (5 * density).toInt(), (5 * density).toInt())
                        lpExpand.width = (26 * density).toInt()
                        lpExpand.height = (26 * density).toInt()
                    }
                }
                ivExpand.layoutParams = lpExpand
                ivExpand.contentDescription = if (isExpanded) "Collapse" else "Expand"
                ivExpand.setOnClickListener {
                    val currentlyExpanded = isItemExpanded(item)
                    expandedStateMap[item.key] = !currentlyExpanded
                    if (currentlyExpanded && activeReplyKey == item.key) {
                        activeReplyKey = null
                        activeReplyAction = null
                    }
                    animateRebind(bindingAdapterPosition)
                }
            } else {
                ivExpand.visibility = View.GONE
            }

            // 9. Title & Text with Monet Typographic Colors
            if (item.title.isNotBlank()) {
                tvTitle.visibility = View.VISIBLE
                tvTitle.text = item.title
                tvTitle.setTextColor(textPrimaryColor)
                tvTitle.maxLines = if (isExpanded) Int.MAX_VALUE else 1
            } else {
                tvTitle.visibility = View.GONE
            }

            if (item.text.isNotBlank()) {
                tvText.visibility = View.VISIBLE
                tvText.text = item.text
                tvText.setTextColor(textSecondaryColor)
                tvText.maxLines = if (isExpanded) Int.MAX_VALUE else 2
            } else {
                tvText.visibility = View.GONE
            }

            if (isExpanded && !item.subText.isNullOrBlank()) {
                tvSubtext.visibility = View.VISIBLE
                tvSubtext.text = item.subText
                tvSubtext.setTextColor(subtextColor)
            } else {
                tvSubtext.visibility = View.GONE
            }

            // 9.5 Download / Ongoing Task Progress Bar
            if (item.hasProgress) {
                pbProgress.visibility = View.VISIBLE
                if (item.isIndeterminateProgress) {
                    pbProgress.isIndeterminate = true
                } else {
                    pbProgress.isIndeterminate = false
                    pbProgress.max = if (item.progressMax > 0) item.progressMax else 100
                    pbProgress.progress = item.progress.coerceAtLeast(0)
                }
                pbProgress.progressTintList = ColorStateList.valueOf(primaryColor)
                pbProgress.indeterminateTintList = ColorStateList.valueOf(primaryColor)
            } else {
                pbProgress.visibility = View.GONE
            }

            // 10. BigPicture Attachment (Visible ONLY when expanded)
            val bigPicture = item.bigPictureBitmap
            if (isExpanded && bigPicture != null && !bigPicture.isRecycled) {
                val safePic = try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && bigPicture.config == Bitmap.Config.HARDWARE) {
                        bigPicture.copy(Bitmap.Config.ARGB_8888, false)
                    } else bigPicture
                } catch (_: Throwable) {
                    null
                }
                if (safePic != null) {
                    ivBigPicture.visibility = View.VISIBLE
                    ivBigPicture.setImageBitmap(safePic)
                } else {
                    ivBigPicture.visibility = View.GONE
                }
            } else {
                ivBigPicture.visibility = View.GONE
            }

            // 11. Dynamic Action Buttons (Shown when expanded, hidden when collapsed)
            llActions.removeAllViews()
            val actionsToShow = if (isExpanded) item.actions else emptyList()
            val replyTarget = if (isExpanded && activeReplyKey == item.key) activeReplyAction else null
            val quickActionStyle = com.example.data.PanelPreferences.notificationQuickActionStyle.value
            val isOreoStrip = quickActionStyle == com.example.data.NotificationQuickActionStyle.OREO_ACTION_BAR && replyTarget == null

            if (isOreoStrip && actionsToShow.isNotEmpty()) {
                val stripColor = if (isDark) Color.parseColor("#38000000") else Color.parseColor("#11000000")
                val dividerColor = if (isDark) Color.parseColor("#24FFFFFF") else Color.parseColor("#18000000")
                val stripRadii = floatArrayOf(0f, 0f, 0f, 0f, bottomRadius, bottomRadius, bottomRadius, bottomRadius)
                val stripBg = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadii = stripRadii
                    setColor(stripColor)
                }
                val topDivider = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    setColor(dividerColor)
                }
                llActions.background = if (joinDividerColor != null) {
                    val bottomDivider = GradientDrawable().apply {
                        shape = GradientDrawable.RECTANGLE
                        setColor(joinDividerColor)
                    }
                    android.graphics.drawable.LayerDrawable(arrayOf(stripBg, topDivider, bottomDivider)).apply {
                        setLayerGravity(1, android.view.Gravity.TOP or android.view.Gravity.FILL_HORIZONTAL)
                        setLayerHeight(1, (1f * density).toInt().coerceAtLeast(1))
                        setLayerGravity(2, android.view.Gravity.BOTTOM or android.view.Gravity.FILL_HORIZONTAL)
                        setLayerHeight(2, (1f * density).toInt().coerceAtLeast(1))
                    }
                } else {
                    android.graphics.drawable.LayerDrawable(arrayOf(stripBg, topDivider)).apply {
                        setLayerGravity(1, android.view.Gravity.TOP or android.view.Gravity.FILL_HORIZONTAL)
                        setLayerHeight(1, (1f * density).toInt().coerceAtLeast(1))
                    }
                }
                llActions.setPadding(
                    (14 * density).toInt(),
                    (6 * density).toInt(),
                    (14 * density).toInt(),
                    (6 * density).toInt()
                )
            } else {
                llActions.background = null
                llActions.setPadding(
                    (68 * density).toInt(),
                    0,
                    (14 * density).toInt(),
                    (12 * density).toInt()
                )
            }

            if (replyTarget != null) {
                llActions.visibility = View.VISIBLE
                val input = EditText(context).apply {
                    hint = "Reply…"
                    textSize = 12f
                    setSingleLine(true)
                    setTextColor(actionTextColor)
                    setHintTextColor(ColorUtils.setAlphaComponent(actionTextColor, 150))
                    inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.RECTANGLE
                        cornerRadius = 1000f
                        setColor(if (isDark) Color.parseColor("#26FFFFFF") else Color.parseColor("#14000000"))
                        setStroke(
                            (1 * density).toInt().coerceAtLeast(1),
                            if (isDark) Color.parseColor("#33FFFFFF") else Color.parseColor("#22000000")
                        )
                    }
                    setPadding(
                        (14 * density).toInt(),
                        (8 * density).toInt(),
                        (14 * density).toInt(),
                        (8 * density).toInt()
                    )
                }
                val send = ImageView(context).apply {
                    setImageResource(R.drawable.ic_notif_send)
                    setColorFilter(actionTextColor)
                    background = MonetThemeHelper.createMonetActionButtonDrawable(context, isDark, 1000f)
                    scaleType = ImageView.ScaleType.FIT_CENTER
                    setPadding(
                        (8 * density).toInt(),
                        (8 * density).toInt(),
                        (8 * density).toInt(),
                        (8 * density).toInt()
                    )
                    isClickable = true
                    isFocusable = true
                    setOnClickListener {
                        val reply = input.text.toString().trim()
                        if (reply.isNotEmpty()) {
                            QuickPanelNotificationListenerService.executeAction(replyTarget, context, reply)
                            activeReplyKey = null
                            activeReplyAction = null
                            animateRebind(bindingAdapterPosition)
                        }
                    }
                }
                llActions.addView(
                    input,
                    LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                        marginEnd = (6 * density).toInt()
                    }
                )
                llActions.addView(
                    send,
                    LinearLayout.LayoutParams(
                        (34 * density).toInt(),
                        (34 * density).toInt()
                    )
                )
                input.post {
                    input.requestFocus()
                    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                    imm?.showSoftInput(input, InputMethodManager.SHOW_IMPLICIT)
                }
            } else if (actionsToShow.isNotEmpty()) {
                llActions.visibility = View.VISIBLE
                val styledTextColor = MonetThemeHelper.getStyledActionTextColor(context, isDark, quickActionStyle, actionTextColor)
                val isUppercase = quickActionStyle == com.example.data.NotificationQuickActionStyle.TEXT_MINIMAL ||
                    quickActionStyle == com.example.data.NotificationQuickActionStyle.OREO_ACTION_BAR
                val isBold = quickActionStyle == com.example.data.NotificationQuickActionStyle.ACCENT_SOLID || isUppercase
                actionsToShow.forEach { action ->
                    val btn = TextView(context).apply {
                        text = if (isUppercase) action.title.uppercase() else action.title
                        textSize = if (isOreoStrip) 11.5f else 11f
                        setTypeface(typeface, if (isBold) android.graphics.Typeface.BOLD else android.graphics.Typeface.NORMAL)
                        setTextColor(styledTextColor)
                        background = MonetThemeHelper.createStyledActionButtonDrawable(context, isDark, quickActionStyle, density)
                        setPadding(
                            if (isOreoStrip) (10 * density).toInt() else (14 * density).toInt(),
                            if (isOreoStrip) (8 * density).toInt() else (7 * density).toInt(),
                            if (isOreoStrip) (10 * density).toInt() else (14 * density).toInt(),
                            if (isOreoStrip) (8 * density).toInt() else (7 * density).toInt()
                        )
                        isClickable = true
                        isFocusable = true
                        setOnClickListener {
                            if (action.isReply) {
                                activeReplyKey = item.key
                                activeReplyAction = action
                                animateRebind(bindingAdapterPosition)
                            } else {
                                onActionClick(action)
                            }
                        }
                    }
                    val params = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply {
                        marginEnd = if (isOreoStrip) (8 * density).toInt() else (6 * density).toInt()
                    }
                    llActions.addView(btn, params)
                }
            } else {
                llActions.visibility = View.GONE
            }
        }

        private var heightAnimator: android.animation.ValueAnimator? = null
        private var rebindGeneration = 0

        private fun animateRebind(position: Int) {
            if (position == RecyclerView.NO_POSITION) return
            val generation = ++rebindGeneration
            val startHeight = itemView.height
            heightAnimator?.let { previous ->
                heightAnimator = null
                previous.cancel()
            }
            if (startHeight > 0) {
                val p = itemView.layoutParams
                p.height = startHeight
                itemView.layoutParams = p
            }
            onBindViewHolder(this, position, mutableListOf())
            if (startHeight <= 0 || !itemView.isAttachedToWindow) {
                val p = itemView.layoutParams
                p.height = ViewGroup.LayoutParams.WRAP_CONTENT
                itemView.layoutParams = p
                itemView.requestLayout()
                return
            }
            itemView.post {
                if (generation != rebindGeneration) return@post
                val width = itemView.width
                if (width <= 0) {
                    itemView.requestLayout()
                    return@post
                }
                val widthSpec = View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY)
                val heightSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
                itemView.measure(widthSpec, heightSpec)
                val endHeight = itemView.measuredHeight
                if (endHeight <= 0 || endHeight == startHeight) {
                    val p = itemView.layoutParams
                    p.height = ViewGroup.LayoutParams.WRAP_CONTENT
                    itemView.layoutParams = p
                    itemView.requestLayout()
                    return@post
                }
                val lp = itemView.layoutParams
                lp.height = startHeight
                itemView.layoutParams = lp
                itemView.requestLayout()
                val animator = android.animation.ValueAnimator.ofInt(startHeight, endHeight)
                heightAnimator = animator
                animator.duration = 220L
                animator.interpolator = PathInterpolator(0.2f, 0f, 0f, 1f)
                animator.addUpdateListener { anim ->
                    val p = itemView.layoutParams
                    p.height = anim.animatedValue as Int
                    itemView.layoutParams = p
                    itemView.requestLayout()
                }
                animator.addListener(object : android.animation.AnimatorListenerAdapter() {
                    override fun onAnimationEnd(animation: android.animation.Animator) {
                        if (heightAnimator !== animation) return
                        heightAnimator = null
                        val p = itemView.layoutParams
                        p.height = ViewGroup.LayoutParams.WRAP_CONTENT
                        itemView.layoutParams = p
                        itemView.requestLayout()
                    }
                })
                animator.start()
            }
        }

        fun resetHeightAnimation() {
            heightAnimator?.let {
                heightAnimator = null
                it.cancel()
            }
            val p = itemView.layoutParams ?: return
            p.height = ViewGroup.LayoutParams.WRAP_CONTENT
            itemView.layoutParams = p
        }

        private fun showOptionsMenu(anchor: View, item: NotificationItem, context: Context) {
            val popup = PopupMenu(context, anchor)
            popup.menu.add(0, 1, 0, "Hide app: ${item.appName}")
            if (!item.channelId.isNullOrBlank()) {
                popup.menu.add(0, 2, 1, "Hide channel: ${item.channelId}")
            }
            popup.menu.add(0, 3, 2, "Notification settings")

            val categories = NotificationCategoryManager.categories.value
            val catIdMap = mutableMapOf<Int, String?>()
            if (categories.isNotEmpty()) {
                val subMenu = popup.menu.addSubMenu(0, 100, 3, "Assign to category")
                val currentCat = NotificationCategoryManager.findCategoryForPackage(item.packageName)
                var nextItemId = 1000
                categories.forEach { cat ->
                    val id = nextItemId++
                    catIdMap[id] = cat.id
                    val prefix = if (currentCat?.id == cat.id) "✓ " else ""
                    subMenu.add(1, id, id, "$prefix${cat.name}")
                }
                val uncatId = nextItemId
                catIdMap[uncatId] = null
                val uncatPrefix = if (currentCat == null) "✓ " else ""
                subMenu.add(1, uncatId, uncatId, "${uncatPrefix}Other (Uncategorized)")
            }

            popup.setOnMenuItemClickListener { menuItem ->
                when (menuItem.itemId) {
                    1 -> {
                        QuickPanelNotificationListenerService.hidePackage(item.packageName, context)
                        true
                    }
                    2 -> {
                        if (!item.channelId.isNullOrBlank()) {
                            QuickPanelNotificationListenerService.hideChannel(item.channelId, context)
                        }
                        true
                    }
                    3 -> {
                        try {
                            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                putExtra(Settings.EXTRA_APP_PACKAGE, item.packageName)
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(intent)
                        } catch (_: Exception) {}
                        true
                    }
                    else -> {
                        if (catIdMap.containsKey(menuItem.itemId)) {
                            NotificationCategoryManager.assignPackageToCategory(
                                context = context,
                                packageName = item.packageName,
                                targetCategoryId = catIdMap[menuItem.itemId]
                            )
                            rebuildAndDispatchDiff()
                            true
                        } else {
                            false
                        }
                    }
                }
            }
            popup.show()
        }
    }
}
