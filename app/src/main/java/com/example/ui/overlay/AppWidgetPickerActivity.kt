package com.example.ui.overlay

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.example.AppRuntimeInitializer
import com.example.service.QuickPanelAccessibilityService
import com.example.service.QuickSettingsOverlayService
import com.example.system.InstalledWidgetProviderItem
import com.example.system.QsAppWidgetHostManager
import com.example.ui.theme.AppSettingsTheme
import com.example.ui.theme.ExpressiveTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AppWidgetPickerActivity : ComponentActivity() {

    private var pendingWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID
    private var pendingProviderInfo: AppWidgetProviderInfo? = null
    private var pendingIsNewWidget: Boolean = true
    private var reopenOverlayOnFinish: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AppRuntimeInitializer.ensureInitialized(this)
        if (!com.example.data.PanelPreferences.experimentalAdvancedEditMode.value) {
            Toast.makeText(this, "Enable Advanced Edit Mode to manage widgets", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        QsAppWidgetHostManager.startListening(this)

        reopenOverlayOnFinish = intent?.getBooleanExtra(EXTRA_REOPEN_PANEL, false) == true
        val reconfigureId = intent?.getIntExtra(
            EXTRA_RECONFIGURE_WIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (reconfigureId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            launchReconfigureFlow(reconfigureId)
            return
        }

        setContent {
            AppSettingsTheme {
                AppWidgetPickerScreen(
                    onPickWidget = { item -> handleWidgetPicked(item) },
                    onDismiss = { finishPicker() }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (com.example.ui.theme.LegacySystemAccentResolver.isLegacySystemAccentSupported()) {
            com.example.system.SystemThemeObserver.notifyLegacyAccentChanged()
        }
    }

    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        com.example.system.SystemThemeObserver.onConfigurationChanged(this, newConfig)
    }

    private fun launchReconfigureFlow(widgetId: Int) {
        val info = QsAppWidgetHostManager.getProviderInfo(this, widgetId)
        if (info == null || !QsAppWidgetHostManager.supportsReconfiguration(info)) {
            Toast.makeText(this, "This widget does not support reconfiguration", Toast.LENGTH_SHORT).show()
            finishPicker()
            return
        }
        pendingWidgetId = widgetId
        pendingProviderInfo = info
        pendingIsNewWidget = false
        val started = QsAppWidgetHostManager.startWidgetConfiguration(this, widgetId, REQ_CONFIGURE_WIDGET)
        if (!started) {
            Toast.makeText(this, "Unable to open widget settings", Toast.LENGTH_SHORT).show()
            finishPicker()
        }
    }

    private fun handleWidgetPicked(item: InstalledWidgetProviderItem) {
        val widgetId = QsAppWidgetHostManager.allocateAppWidgetId(this)
        if (widgetId == null || widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            Toast.makeText(this, "Unable to allocate widget slot", Toast.LENGTH_SHORT).show()
            return
        }
        pendingWidgetId = widgetId
        pendingProviderInfo = item.info
        pendingIsNewWidget = true

        val bound = QsAppWidgetHostManager.tryBindWidget(this, widgetId, item.info)
        if (bound) {
            proceedAfterBind(widgetId, item.info)
        } else {
            val bindIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, item.info.provider)
            }
            try {
                @Suppress("DEPRECATION")
                startActivityForResult(bindIntent, REQ_BIND_WIDGET)
            } catch (_: Throwable) {
                QsAppWidgetHostManager.deleteRawAppWidgetId(this, widgetId)
                pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
                pendingProviderInfo = null
                Toast.makeText(this, "Widget binding not permitted on this device", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun proceedAfterBind(widgetId: Int, info: AppWidgetProviderInfo) {
        if (info.configure != null && QsAppWidgetHostManager.requiresConfiguration(info)) {
            val launched = QsAppWidgetHostManager.startWidgetConfiguration(this, widgetId, REQ_CONFIGURE_WIDGET)
            if (launched) return
        }
        QsAppWidgetHostManager.registerBoundWidget(this, widgetId, info, addToActive = true)
        pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
        pendingProviderInfo = null
        finishPicker()
    }

    @Deprecated("Required for AppWidgetHost.startAppWidgetConfigureActivityForResult compatibility")
    @Suppress("DEPRECATION")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        val widgetId = data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pendingWidgetId) ?: pendingWidgetId
        val info = pendingProviderInfo ?: QsAppWidgetHostManager.getProviderInfo(this, widgetId)

        when (requestCode) {
            REQ_BIND_WIDGET -> {
                if (resultCode == Activity.RESULT_OK && widgetId != AppWidgetManager.INVALID_APPWIDGET_ID && info != null) {
                    proceedAfterBind(widgetId, info)
                } else {
                    if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                        QsAppWidgetHostManager.deleteRawAppWidgetId(this, widgetId)
                    }
                    pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
                    pendingProviderInfo = null
                }
            }
            REQ_CONFIGURE_WIDGET -> {
                if (resultCode == Activity.RESULT_OK && widgetId != AppWidgetManager.INVALID_APPWIDGET_ID && info != null) {
                    if (pendingIsNewWidget) {
                        QsAppWidgetHostManager.registerBoundWidget(this, widgetId, info, addToActive = true)
                    } else {
                        // Refresh persisted metadata / force UI rebind
                        QsAppWidgetHostManager.registerBoundWidget(this, widgetId, info, addToActive = true)
                    }
                } else if (pendingIsNewWidget && widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                    QsAppWidgetHostManager.deleteRawAppWidgetId(this, widgetId)
                }
                pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
                pendingProviderInfo = null
                if (!pendingIsNewWidget || resultCode == Activity.RESULT_OK) {
                    finishPicker()
                }
            }
        }
    }

    private fun finishPicker() {
        val shouldReopen = reopenOverlayOnFinish
        finish()
        if (shouldReopen) {
            Handler(Looper.getMainLooper()).postDelayed({
                if (QuickPanelAccessibilityService.isRunning) {
                    QuickPanelAccessibilityService.showCustomPanel(QsExpansionStage.FULL_QS)
                } else {
                    QuickSettingsOverlayService.instance?.showOverlayPanel(QsExpansionStage.FULL_QS)
                }
            }, 220L)
        }
    }

    companion object {
        private const val REQ_BIND_WIDGET = 4101
        private const val REQ_CONFIGURE_WIDGET = 4102
        private const val EXTRA_REOPEN_PANEL = "extra_reopen_panel"
        private const val EXTRA_RECONFIGURE_WIDGET_ID = "extra_reconfigure_widget_id"

        fun start(
            context: Context,
            reconfigureWidgetId: Int? = null
        ) {
            val accShowing = QuickPanelAccessibilityService.instance?.isPanelShowing == true
            val svcShowing = QuickSettingsOverlayService.instance?.isPanelShowing == true
            val reopen = accShowing || svcShowing
            if (accShowing) {
                QuickPanelAccessibilityService.hideCustomPanel()
            }
            if (svcShowing) {
                QuickSettingsOverlayService.instance?.hideOverlayPanelSmoothly()
            }
            val intent = Intent(context, AppWidgetPickerActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                putExtra(EXTRA_REOPEN_PANEL, reopen)
                if (reconfigureWidgetId != null) {
                    putExtra(EXTRA_RECONFIGURE_WIDGET_ID, reconfigureWidgetId)
                }
            }
            context.startActivity(intent)
        }
    }
}

@Composable
private fun AppWidgetPickerScreen(
    onPickWidget: (InstalledWidgetProviderItem) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val isMaterial2 = com.example.ui.theme.LocalIsMaterial2Settings.current
    var searchQuery by remember { mutableStateOf("") }

    val providers by produceState<List<InstalledWidgetProviderItem>?>(initialValue = null, context) {
        value = withContext(Dispatchers.IO) {
            QsAppWidgetHostManager.loadInstalledProviders(context)
        }
    }

    val filtered = remember(providers, searchQuery) {
        val list = providers ?: emptyList()
        val q = searchQuery.trim()
        if (q.isEmpty()) list
        else list.filter {
            it.appName.contains(q, ignoreCase = true) ||
                it.widgetLabel.contains(q, ignoreCase = true)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.56f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .padding(horizontal = 18.dp, vertical = 32.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(if (isMaterial2) 4.dp else 26.dp),
            color = if (isMaterial2) scheme.surface else ExpressiveTheme.colors.cardSurface,
            tonalElevation = if (isMaterial2) 0.dp else 6.dp,
            shadowElevation = if (isMaterial2) 8.dp else 18.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp)
                .heightIn(max = 660.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .testTag("app_widget_picker_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(com.example.ui.theme.settingsOptionIconBackground(scheme.primaryContainer)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Widgets,
                                contentDescription = null,
                                tint = com.example.ui.theme.settingsOptionIconTint(scheme.onPrimaryContainer),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "ADD APP WIDGET",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                color = scheme.primary
                            )
                            Text(
                                text = "Choose a widget for Quick Settings",
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = scheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("app_widget_picker_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close widget picker",
                            tint = scheme.onSurfaceVariant
                        )
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search apps or widgets...", fontSize = 13.sp) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(if (isMaterial2) 4.dp else 16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("app_widget_picker_search_input")
                )

                if (providers == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Loading installed widgets...",
                            fontSize = 13.sp,
                            color = scheme.onSurfaceVariant
                        )
                    }
                } else if (filtered.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No matching app widgets found",
                            fontSize = 13.sp,
                            color = scheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(if (isMaterial2) 0.dp else 8.dp),
                        contentPadding = PaddingValues(bottom = 6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                    ) {
                        items(
                            items = filtered,
                            key = { "${it.info.provider?.flattenToString()}_${it.widgetLabel}" }
                        ) { item ->
                            AppWidgetProviderRow(
                                item = item,
                                onClick = { onPickWidget(item) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppWidgetProviderRow(
    item: InstalledWidgetProviderItem,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val isMaterial2 = com.example.ui.theme.LocalIsMaterial2Settings.current
    val previewBitmap by produceState<ImageBitmap?>(initialValue = null, item.info) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val drawable = item.info.loadPreviewImage(context, 0)
                    ?: item.info.loadIcon(context, 0)
                drawable?.toBitmap(width = 140, height = 100)?.asImageBitmap()
            }.getOrNull()
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Surface(
            onClick = onClick,
            shape = if (isMaterial2) androidx.compose.ui.graphics.RectangleShape else RoundedCornerShape(18.dp),
            color = if (isMaterial2) Color.Transparent else ExpressiveTheme.colors.nestedElementSurface,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("pick_widget_${item.info.provider?.packageName ?: "unknown"}")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (isMaterial2) 4.dp else 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 72.dp, height = 52.dp)
                        .clip(RoundedCornerShape(if (isMaterial2) 4.dp else 12.dp))
                        .background(scheme.surfaceVariant.copy(alpha = 0.7f)),
                    contentAlignment = Alignment.Center
                ) {
                    val bmp = previewBitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp,
                            contentDescription = item.widgetLabel,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(4.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Widgets,
                            contentDescription = item.widgetLabel,
                            tint = scheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = item.widgetLabel,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = item.appName,
                        fontSize = 11.5.sp,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(if (isMaterial2) 4.dp else 50.dp))
                        .background(scheme.primaryContainer)
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${item.defaultSpan.colSpan}×${item.defaultSpan.rowSpan}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onPrimaryContainer
                    )
                }
            }
        }
        if (isMaterial2) {
            androidx.compose.material3.HorizontalDivider(
                thickness = 0.5.dp,
                color = scheme.outlineVariant.copy(alpha = 0.45f)
            )
        }
    }
}
