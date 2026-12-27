package com.example.service

import android.app.ActivityOptions
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.example.util.SafeLog
import android.util.LruCache
import com.example.data.NotificationBlacklistManager
import com.example.data.PanelPreferences
import com.example.model.NotificationActionModel
import com.example.model.NotificationItem
import com.example.ui.overlay.QsExpansionStage
import androidx.core.app.NotificationCompat
import androidx.core.app.Person as CorePerson
import androidx.core.graphics.drawable.IconCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class QuickPanelNotificationListenerService : NotificationListenerService() {

    companion object {
        private const val TAG = "NotificationListener"
        private const val CLIENT_TAG = "notification_listener"

        var instance: QuickPanelNotificationListenerService? = null
            private set

        private val _notifications = MutableStateFlow<List<NotificationItem>>(emptyList())
        val notifications: StateFlow<List<NotificationItem>> = _notifications.asStateFlow()

        @Volatile
        var activePinnedKey: String? = null

        @Volatile
        var isAlarmOverlayActive: Boolean = false

        @Volatile
        var lastNotificationPostedTimeMs: Long = 0L

        fun resetPinnedLock(key: String? = null) {
            if (key == null || activePinnedKey == key) {
                activePinnedKey = null
                isAlarmOverlayActive = false
                HeadsUpOverlayManager.resetPinnedLock(key)
            }
        }

        fun resetAlarmLock() {
            resetPinnedLock()
        }

        val isConnected: Boolean
            get() = instance != null

        fun trimCaches() {
            instance?.let {
                try {
                    it.appNameCache.evictAll()
                    it.appIconCache.evictAll()
                } catch (_: Throwable) {}
            }
        }

        fun isPermissionGranted(context: Context): Boolean {
            val enabledListeners = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners"
            ) ?: return false
            val myComponent = ComponentName(context, QuickPanelNotificationListenerService::class.java).flattenToString()
            return enabledListeners.contains(myComponent) || enabledListeners.contains(context.packageName)
        }

        fun openPermissionSettings(context: Context) {
            val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }

        fun dismissNotification(key: String) {
            try {
                instance?.cancelNotification(key)
                _notifications.value = _notifications.value.filterNot { it.key == key }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to dismiss notification: ${e.message}")
            }
        }

        fun dismissAllNotifications() {
            try {
                instance?.cancelAllNotifications()
                _notifications.value = _notifications.value.filter { !it.isClearable }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to dismiss all notifications: ${e.message}")
            }
        }

        fun launchNotification(item: NotificationItem, context: Context): Boolean {
            return try {
                if (item.contentIntent != null) {
                    val options = android.app.ActivityOptions.makeBasic()
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        options.setPendingIntentBackgroundActivityStartMode(
                            android.app.ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                        )
                    }
                    item.contentIntent.send(context, 0, null, null, null, null, options.toBundle())
                    true
                } else {
                    val launchIntent = context.packageManager.getLaunchIntentForPackage(item.packageName)
                    if (launchIntent != null) {
                        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(launchIntent)
                        true
                    } else false
                }
            } catch (e: Exception) {
                try {
                    val launchIntent = context.packageManager.getLaunchIntentForPackage(item.packageName)
                    if (launchIntent != null) {
                        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(launchIntent)
                        true
                    } else false
                } catch (e2: Exception) {
                    Log.e(TAG, "Failed to launch notification fallback: ${e2.message}")
                    false
                }
            }
        }

        fun executeAction(action: NotificationActionModel, context: Context? = null, replyText: String? = null): Boolean {
            return try {
                if (action.actionIntent != null) {
                    val remoteInput = action.remoteInput
                    val replyIntent = if (!replyText.isNullOrEmpty() && remoteInput != null) {
                        Intent().apply {
                            val results = Bundle().apply {
                                putCharSequence(remoteInput.resultKey, replyText)
                            }
                            RemoteInput.addResultsToIntent(arrayOf(remoteInput), this, results)
                        }
                    } else null
                    if (context != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        val options = android.app.ActivityOptions.makeBasic().apply {
                            setPendingIntentBackgroundActivityStartMode(
                                android.app.ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                            )
                        }
                        action.actionIntent.send(context, 0, replyIntent, null, null, null, options.toBundle())
                    } else if (replyIntent != null && context != null) {
                        action.actionIntent.send(context, 0, replyIntent)
                    } else {
                        action.actionIntent.send()
                    }
                    true
                } else false
            } catch (e: Exception) {
                Log.e(TAG, "Failed to execute notification action: ${e.message}")
                false
            }
        }

        fun hidePackage(packageName: String, context: Context? = null) {
            NotificationBlacklistManager.hidePackage(packageName, context)
            _notifications.value = _notifications.value.filterNot { it.packageName == packageName }
            instance?.refreshActiveNotifications()
        }

        fun unhidePackage(packageName: String, context: Context? = null) {
            NotificationBlacklistManager.unhidePackage(packageName, context)
            instance?.refreshActiveNotifications()
        }

        fun hideChannel(channelId: String, context: Context? = null) {
            NotificationBlacklistManager.hideChannel(channelId, context)
            _notifications.value = _notifications.value.filterNot { it.channelId == channelId }
            instance?.refreshActiveNotifications()
        }

        fun unhideChannel(channelId: String, context: Context? = null) {
            NotificationBlacklistManager.unhideChannel(channelId, context)
            instance?.refreshActiveNotifications()
        }

        fun isMediaNotification(sbn: StatusBarNotification?, n: Notification?): Boolean {
            if (sbn == null || n == null) return false
            if (n.category == Notification.CATEGORY_TRANSPORT) return true

            val extras = n.extras
            if (extras != null) {
                if (extras.containsKey(Notification.EXTRA_MEDIA_SESSION) ||
                    extras.get("android.mediaSession") != null ||
                    extras.get(Notification.EXTRA_MEDIA_SESSION) != null
                ) {
                    return true
                }

                val template = extras.getCharSequence("android.template")?.toString()
                    ?: extras.getString("android.template")
                if (template != null && template.contains("MediaStyle", ignoreCase = true)) {
                    return true
                }
            }

            val pkg = sbn.packageName
            if (pkg.contains("spotify") || pkg.contains("youtube.music") || pkg.contains("music") || pkg.contains("audio") || pkg.contains("podcast") || pkg.contains("player")) {
                if (n.category == Notification.CATEGORY_TRANSPORT || (extras != null && extras.containsKey(Notification.EXTRA_MEDIA_SESSION))) {
                    return true
                }
            }

            return false
        }

        private fun areNotificationListsEqual(
            oldList: List<NotificationItem>,
            newList: List<NotificationItem>
        ): Boolean {
            if (oldList.size != newList.size) return false
            for (i in oldList.indices) {
                val old = oldList[i]
                val new = newList[i]
                if (old.key != new.key ||
                    old.title != new.title ||
                    old.text != new.text ||
                    old.subText != new.subText ||
                    old.appName != new.appName ||
                    old.postTime != new.postTime ||
                    old.isMessaging != new.isMessaging ||
                    old.isOngoing != new.isOngoing ||
                    old.isClearable != new.isClearable ||
                    old.progress != new.progress ||
                    old.progressMax != new.progressMax ||
                    old.isIndeterminateProgress != new.isIndeterminateProgress ||
                    old.actions.size != new.actions.size
                ) {
                    return false
                }
                for (j in old.actions.indices) {
                    if (old.actions[j].title != new.actions[j].title) return false
                }
            }
            return true
        }

        fun getAllActiveOngoingNotifications(context: Context): List<NotificationItem> {
            val sService = instance ?: return emptyList()
            val sbns = sService.activeNotifications ?: return emptyList()
            val pm = context.packageManager
            val list = mutableListOf<NotificationItem>()

            for (sbn in sbns) {
                val n = sbn.notification ?: continue
                if (isMediaNotification(sbn, n)) continue
                val extras = n.extras ?: continue

                // We only care about ongoing/persistent notifications
                val isOngoing = (n.flags and Notification.FLAG_ONGOING_EVENT != 0) ||
                        (n.flags and Notification.FLAG_NO_CLEAR != 0) ||
                        !sbn.isClearable

                if (!isOngoing) continue

                val channelId = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) n.channelId else null
                val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
                    ?: extras.getCharSequence(Notification.EXTRA_TITLE_BIG)?.toString()
                    ?: ""
                val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
                    ?: extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
                    ?: ""
                val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()

                val appName = try {
                    val appInfo = pm.getApplicationInfo(sbn.packageName, 0)
                    val label = pm.getApplicationLabel(appInfo).toString()
                    if (label.isNotBlank()) label else sbn.packageName
                } catch (e: Exception) {
                    sbn.packageName
                }

                val appIcon = try {
                    pm.getApplicationIcon(sbn.packageName)
                } catch (e: Exception) {
                    try {
                        n.smallIcon?.loadDrawable(context)
                    } catch (e2: Exception) {
                        null
                    }
                }

                val progress = extras.getInt(Notification.EXTRA_PROGRESS, -1)
                val progressMax = extras.getInt(Notification.EXTRA_PROGRESS_MAX, 0)
                val isIndeterminateProgress = extras.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE, false)

                list.add(
                    NotificationItem(
                        key = sbn.key ?: "${sbn.packageName}_${sbn.id}",
                        id = sbn.id,
                        packageName = sbn.packageName,
                        appName = appName,
                        title = if (title.isBlank()) appName else title,
                        text = text,
                        subText = subText,
                        postTime = sbn.postTime,
                        appIcon = appIcon,
                        isClearable = sbn.isClearable,
                        isOngoing = true,
                        channelId = channelId,
                        contentIntent = n.contentIntent,
                        progress = progress,
                        progressMax = progressMax,
                        isIndeterminateProgress = isIndeterminateProgress
                    )
                )
            }
            return list
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val mainHandler = Handler(Looper.getMainLooper())
    private var refreshJob: Job? = null
    private val refreshLock = Any()
    private val appNameCache = LruCache<String, String>(64)
    private val appIconCache = LruCache<String, Drawable>(48)

    override fun onCreate() {
        super.onCreate()
        com.example.AppRuntimeInitializer.ensureInitialized(this)
        try {
            android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_URGENT_DISPLAY)
        } catch (_: Throwable) {}
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        instance = this
        SafeLog.d(TAG) { "Notification listener connected" }
        com.example.AppRuntimeInitializer.ensureInitialized(this)
        MediaSessionManagerHelper.init(this, CLIENT_TAG)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                val allFilters = FLAG_FILTER_TYPE_CONVERSATIONS or
                        FLAG_FILTER_TYPE_ALERTING or
                        FLAG_FILTER_TYPE_ONGOING or
                        FLAG_FILTER_TYPE_SILENT
                migrateNotificationFilter(allFilters, null)
                SafeLog.d(TAG) { "Notification listener filter migrated for ongoing and silent notifications" }
            } catch (e: Throwable) {
                SafeLog.d(TAG) { "Filter migration note: ${e.message}" }
            }
        }

        refreshActiveNotifications()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        if (instance === this) {
            instance = null
        }
        runCatching { MediaSessionManagerHelper.unregisterClient(CLIENT_TAG) }
        SafeLog.d(TAG) { "Notification listener disconnected" }
    }

    override fun onNotificationRankingUpdate(rankingMap: RankingMap?) {
        super.onNotificationRankingUpdate(rankingMap)
        refreshActiveNotifications(debounceMs = 200L)
    }

    data class CallAlarmDetection(
        val isCall: Boolean,
        val isAlarm: Boolean,
        val isMissedCall: Boolean,
        val title: String,
        val text: String,
        val subText: String?,
        val category: String,
        val extras: Bundle
    )

    private var lastFiredFullScreenIntentKey: String? = null
    private var lastFiredFullScreenIntentTime: Long = 0L

    private fun detectCallOrAlarm(sbn: StatusBarNotification, n: Notification): CallAlarmDetection {
        val extras = n.extras ?: Bundle()
        val category = n.category ?: ""
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
            ?: extras.getCharSequence(Notification.EXTRA_TITLE_BIG)?.toString()
            ?: ""
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
            ?: extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
            ?: ""
        val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()

        val isAlarm = category == Notification.CATEGORY_ALARM ||
                sbn.packageName.contains("deskclock", ignoreCase = true) ||
                sbn.packageName.contains("clock", ignoreCase = true) ||
                sbn.packageName.contains("alarm", ignoreCase = true) ||
                title.contains("alarm", ignoreCase = true) ||
                title.contains("snooze", ignoreCase = true) ||
                title.contains("スヌーズ", ignoreCase = true) ||
                title.contains("アラーム", ignoreCase = true) ||
                subText?.contains("alarm", ignoreCase = true) == true

        val isMissedCall = category == Notification.CATEGORY_MISSED_CALL ||
                category.equals("missed_call", ignoreCase = true) ||
                title.contains("missed call", ignoreCase = true) ||
                title.contains("пропущенный", ignoreCase = true) ||
                text.contains("missed call", ignoreCase = true) ||
                text.contains("пропущенный", ignoreCase = true)

        val template = extras.getString(Notification.EXTRA_TEMPLATE) ?: ""
        val isCallStyle = template.contains("CallStyle", ignoreCase = true) ||
                extras.containsKey("android.callType")

        val hasCallPerson = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                extras.getParcelable("android.callPerson", android.app.Person::class.java) != null
            } catch (_: Throwable) {
                extras.containsKey("android.callPerson")
            }
        } else extras.containsKey("android.callPerson")

        val hasAnswerIntent = extras.containsKey("android.answerIntent") ||
                extras.containsKey("android.declineIntent")

        val isCallCategory = category == Notification.CATEGORY_CALL ||
                category.equals("call", ignoreCase = true)

        val isDialerOrPhonePkg = sbn.packageName.contains("dialer", ignoreCase = true) ||
                sbn.packageName.contains("incallui", ignoreCase = true) ||
                sbn.packageName.contains("telecom", ignoreCase = true) ||
                sbn.packageName.contains("phone", ignoreCase = true) ||
                sbn.packageName == "com.google.android.dialer" ||
                sbn.packageName == "com.samsung.android.incallui" ||
                sbn.packageName == "com.samsung.android.dialer" ||
                sbn.packageName == "com.android.phone" ||
                sbn.packageName == "com.android.server.telecom"

        val hasAnswerDeclineActions = n.actions?.any { action ->
            val at = action.title?.toString() ?: ""
            at.contains("Answer", ignoreCase = true) ||
            at.contains("Decline", ignoreCase = true) ||
            at.contains("Accept", ignoreCase = true) ||
            at.contains("Reject", ignoreCase = true) ||
            at.contains("Ответить", ignoreCase = true) ||
            at.contains("Отклонить", ignoreCase = true) ||
            at.contains("Responder", ignoreCase = true) ||
            at.contains("Rechazar", ignoreCase = true) ||
            at.contains("Répondre", ignoreCase = true) ||
            at.contains("Refuser", ignoreCase = true) ||
            at.contains("Annehmen", ignoreCase = true) ||
            at.contains("Ablehnen", ignoreCase = true) ||
            at.contains("Atender", ignoreCase = true) ||
            at.contains("Recusar", ignoreCase = true) ||
            at.contains("Rispondi", ignoreCase = true) ||
            at.contains("Rifiuta", ignoreCase = true) ||
            at.contains("接听", ignoreCase = true) ||
            at.contains("挂断", ignoreCase = true) ||
            at.contains("통화", ignoreCase = true) ||
            at.contains("응답", ignoreCase = true) ||
            at.contains("거절", ignoreCase = true) ||
            at.contains("応答", ignoreCase = true) ||
            at.contains("拒否", ignoreCase = true) ||
            at.contains("Yanıtla", ignoreCase = true) ||
            at.contains("Reddet", ignoreCase = true) ||
            at.contains("Odbierz", ignoreCase = true) ||
            at.contains("Odrzuć", ignoreCase = true) ||
            at.contains("Відповісти", ignoreCase = true) ||
            at.contains("Відхилити", ignoreCase = true)
        } == true

        val hasCallText = title.contains("incoming call", ignoreCase = true) ||
                title.contains("calling", ignoreCase = true) ||
                title.contains("звонок", ignoreCase = true) ||
                title.contains("вызов", ignoreCase = true) ||
                title.contains("llamada", ignoreCase = true) ||
                title.contains("appel", ignoreCase = true) ||
                title.contains("anruf", ignoreCase = true) ||
                title.contains("chiamata", ignoreCase = true) ||
                title.contains("着信", ignoreCase = true) ||
                title.contains("通話", ignoreCase = true) ||
                text.contains("incoming call", ignoreCase = true) ||
                text.contains("calling", ignoreCase = true) ||
                text.contains("звонок", ignoreCase = true) ||
                text.contains("вызов", ignoreCase = true) ||
                text.contains("llamada", ignoreCase = true) ||
                text.contains("appel", ignoreCase = true) ||
                text.contains("anruf", ignoreCase = true) ||
                text.contains("着信", ignoreCase = true)

        val isCall = !isMissedCall && (
                isCallStyle ||
                hasCallPerson ||
                hasAnswerIntent ||
                (isCallCategory && (hasAnswerDeclineActions || isDialerOrPhonePkg || n.fullScreenIntent != null)) ||
                hasAnswerDeclineActions ||
                (isDialerOrPhonePkg && (n.fullScreenIntent != null || hasCallText))
        )

        return CallAlarmDetection(
            isCall = isCall,
            isAlarm = isAlarm,
            isMissedCall = isMissedCall,
            title = title,
            text = text,
            subText = subText,
            category = category,
            extras = extras
        )
    }

    private fun handleIncomingCallOrAlarmWake(sbn: StatusBarNotification, n: Notification, detection: CallAlarmDetection) {
        if (!detection.isCall && !detection.isAlarm) return

        val isScreenOff = ScreenWakeHelper.isScreenOff(this)
        val isLocked = ScreenWakeHelper.isKeyguardLocked(this)

        SafeLog.d(TAG) {
            "Incoming call/alarm detected: isCall=${detection.isCall}, isAlarm=${detection.isAlarm}, screenOff=$isScreenOff, locked=$isLocked"
        }

        // 1. Automatically turn on the screen right away so the display illuminates
        ScreenWakeHelper.wakeScreen(this, if (detection.isCall) "QuickPanel:IncomingCall" else "QuickPanel:Alarm", 25000L)

        // 2. When screen is off or locked, if dialer has fullScreenIntent, immediately dispatch it so the incoming call screen appears
        if (detection.isCall && (isScreenOff || isLocked) && n.fullScreenIntent != null) {
            val now = System.currentTimeMillis()
            if (sbn.key != lastFiredFullScreenIntentKey || (now - lastFiredFullScreenIntentTime > 12000L)) {
                lastFiredFullScreenIntentKey = sbn.key
                lastFiredFullScreenIntentTime = now
                try {
                    val options = ActivityOptions.makeBasic()
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        options.setPendingIntentBackgroundActivityStartMode(
                            ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                        )
                    }
                    n.fullScreenIntent.send(this, 0, null, null, null, null, options.toBundle())
                    SafeLog.d(TAG) { "Triggered fullScreenIntent for incoming call" }
                } catch (e: Exception) {
                    Log.e(TAG, "Failed launching fullScreenIntent: ${e.message}", e)
                }
            }
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?, rankingMap: RankingMap?) {
        super.onNotificationPosted(sbn, rankingMap)
        if (sbn == null) return
        val n = sbn.notification ?: return

        // Skip 1-second ticker/progress updates from active media notifications from flooding the shade or heads-up
        if (isMediaNotification(sbn, n)) {
            return
        }

        lastNotificationPostedTimeMs = System.currentTimeMillis()

        if (sbn.packageName != packageName) {
            val isGroupSummary = (n.flags and Notification.FLAG_GROUP_SUMMARY) != 0
            val isOngoing = (n.flags and Notification.FLAG_ONGOING_EVENT) != 0 || !sbn.isClearable
            com.example.system.ComplicationDataHub.recordNotificationPosted(
                context = applicationContext,
                notificationKey = sbn.key,
                packageName = sbn.packageName,
                postTimeMs = sbn.postTime,
                isOngoing = isOngoing,
                isGroupSummary = isGroupSummary
            )
        }

        refreshActiveNotifications(debounceMs = 35L)
        val detection = detectCallOrAlarm(sbn, n)
        handleIncomingCallOrAlarmWake(sbn, n, detection)
        triggerHeadsUpIfNeeded(sbn, rankingMap, detection)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        if (sbn == null) return
        val n = sbn.notification ?: return

        // Skip 1-second ticker/progress updates from active media notifications from flooding the shade or heads-up
        if (isMediaNotification(sbn, n)) {
            return
        }

        lastNotificationPostedTimeMs = System.currentTimeMillis()

        if (sbn.packageName != packageName) {
            val isGroupSummary = (n.flags and Notification.FLAG_GROUP_SUMMARY) != 0
            val isOngoing = (n.flags and Notification.FLAG_ONGOING_EVENT) != 0 || !sbn.isClearable
            com.example.system.ComplicationDataHub.recordNotificationPosted(
                context = applicationContext,
                notificationKey = sbn.key,
                packageName = sbn.packageName,
                postTimeMs = sbn.postTime,
                isOngoing = isOngoing,
                isGroupSummary = isGroupSummary
            )
        }

        refreshActiveNotifications(debounceMs = 35L)
        val detection = detectCallOrAlarm(sbn, n)
        handleIncomingCallOrAlarmWake(sbn, n, detection)
        triggerHeadsUpIfNeeded(sbn, currentRanking, detection)
    }

    private fun triggerHeadsUpIfNeeded(
        sbn: StatusBarNotification,
        rankingMap: RankingMap? = null,
        preDetected: CallAlarmDetection? = null
    ) {
        val n = sbn.notification ?: return
        if (isMediaNotification(sbn, n)) return

        // Ignore notifications from self to prevent loops
        if (sbn.packageName == packageName) return

        val detection = preDetected ?: detectCallOrAlarm(sbn, n)
        val isCall = detection.isCall
        val isAlarm = detection.isAlarm
        val isMissedCall = detection.isMissedCall
        val category = detection.category
        val title = detection.title
        val text = detection.text
        val subText = detection.subText
        val extras = detection.extras

        if (isMissedCall) {
            HeadsUpOverlayManager.dismissIfMatching(sbn.key)
            resetPinnedLock(sbn.key)
        }

        // Allow calls and alarms to display Heads-Up overlay even if general notifications overlay is toggled off
        if (!PanelPreferences.enableHeadsUpOverlay.value && !isCall && !isAlarm) return

        val isCallOrAlarm = isAlarm || isCall

        // Check Heads-Up Snooze (App-level or Global snooze with call/alarm bypass)
        if (HeadsUpSnoozeManager.isSnoozed(sbn.packageName, isCall = isCall, isAlarm = isAlarm)) {
            SafeLog.d(TAG) { "Heads-up is temporarily snoozed - suppressing banner." }
            return
        }

        // Screen should turn on only for incoming call and alarm notifications
        if (ScreenWakeHelper.isScreenOff(this) && !isCallOrAlarm) {
            SafeLog.d(TAG) { "Screen is off and notification is not call or alarm - skipping heads-up so screen stays off." }
            return
        }

        // Ignore group summary container notifications from chat apps (e.g. Telegram, WhatsApp, Gmail).
        val isGroupSummary = (n.flags and Notification.FLAG_GROUP_SUMMARY != 0)
        if (isGroupSummary && !isCallOrAlarm) {
            SafeLog.d(TAG) { "Ignoring group summary notification for Heads-Up" }
            return
        }

        val isOngoing = (n.flags and Notification.FLAG_ONGOING_EVENT != 0) ||
                (n.flags and Notification.FLAG_NO_CLEAR != 0) ||
                !sbn.isClearable

        if (isOngoing && !isCallOrAlarm) return

        val channelId = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) n.channelId else null
        if (NotificationBlacklistManager.isBlacklisted(sbn.packageName, channelId)) return

        // Check importance or high priority or communication categories
        var isHighImportance = false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                val ranking = Ranking()
                if (rankingMap?.getRanking(sbn.key, ranking) == true || currentRanking?.getRanking(sbn.key, ranking) == true) {
                    if (ranking.importance >= NotificationManager.IMPORTANCE_HIGH) {
                        isHighImportance = true
                    }
                }
            } catch (e: Exception) {
                // Ignore ranking failure
            }
        }

        val isHighPriority = (n.priority >= Notification.PRIORITY_HIGH) ||
                (n.flags and Notification.FLAG_HIGH_PRIORITY != 0) ||
                (n.fullScreenIntent != null)

        val isKeyCategory = isCallOrAlarm ||
                category == Notification.CATEGORY_MESSAGE ||
                category == Notification.CATEGORY_CALL ||
                category == Notification.CATEGORY_ALARM ||
                category == Notification.CATEGORY_EMAIL ||
                category == Notification.CATEGORY_REMINDER ||
                category == Notification.CATEGORY_EVENT

        if (!isHighImportance && !isHighPriority && !isKeyCategory) {
            return
        }

        // Extract caller name if this is a CallStyle notification where EXTRA_TITLE is empty
        var callCallerName: String? = null
        if (isCall) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                try {
                    val person = extras.getParcelable("android.callPerson", android.app.Person::class.java)
                    callCallerName = person?.name?.toString()
                } catch (_: Throwable) {}
            }
            if (callCallerName.isNullOrBlank()) {
                callCallerName = extras.getCharSequence("android.callPerson")?.toString()
            }
        }

        // Extract latest individual message cleanly if MessagingStyle is present
        val messagingDetails = extractMessagingDetails(n, extras, sbn, title, text)
        val resolvedTitle = messagingDetails.title
        val resolvedText = messagingDetails.text

        val finalTitle = when {
            !callCallerName.isNullOrBlank() -> callCallerName
            resolvedTitle.isNotBlank() -> resolvedTitle
            else -> ""
        }

        val finalText = when {
            resolvedText.isNotBlank() -> resolvedText
            !subText.isNullOrBlank() -> subText
            isCall -> "Incoming call"
            else -> ""
        }

        if (finalTitle.isBlank() && finalText.isBlank() && n.fullScreenIntent == null) {
            return
        }

        val pm = packageManager
        val appName = try {
            val appInfo = pm.getApplicationInfo(sbn.packageName, 0)
            val label = pm.getApplicationLabel(appInfo).toString()
            if (label.isNotBlank()) label else cleanPackageName(sbn.packageName)
        } catch (e: Exception) {
            cleanPackageName(sbn.packageName)
        }

        val appIcon = try {
            pm.getApplicationIcon(sbn.packageName)
        } catch (e: Exception) {
            try {
                n.smallIcon?.loadDrawable(this)
            } catch (e2: Exception) {
                null
            }
        }

        val avatarBitmap = messagingDetails.avatarBitmap ?: extractLargeIconOrAvatar(n, extras)

        val actionsList = mutableListOf<NotificationActionModel>()
        n.actions?.take(4)?.forEach { action ->
            val remoteInput = action.remoteInputs?.firstOrNull()
            val actionTitle = action.title?.toString().takeUnless { it.isNullOrBlank() }
                ?: if (remoteInput != null) "Reply" else ""
            if (actionTitle.isNotBlank()) {
                actionsList.add(
                    NotificationActionModel(
                        title = actionTitle,
                        actionIntent = action.actionIntent,
                        remoteInput = remoteInput
                    )
                )
            }
        }

        // If CallStyle has answer/decline intents and actions are missing, populate them automatically
        if (isCall) {
            val hasAnswerInList = actionsList.any {
                it.title.contains("Answer", ignoreCase = true) ||
                it.title.contains("Accept", ignoreCase = true) ||
                it.title.contains("Ответить", ignoreCase = true) ||
                it.title.contains("Responder", ignoreCase = true) ||
                it.title.contains("接听", ignoreCase = true)
            }
            val hasDeclineInList = actionsList.any {
                it.title.contains("Decline", ignoreCase = true) ||
                it.title.contains("Reject", ignoreCase = true) ||
                it.title.contains("Отклонить", ignoreCase = true) ||
                it.title.contains("Rechazar", ignoreCase = true) ||
                it.title.contains("挂断", ignoreCase = true)
            }

            @Suppress("DEPRECATION")
            val answerPendingIntent: PendingIntent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                try {
                    extras.getParcelable("android.answerIntent", PendingIntent::class.java)
                } catch (_: Throwable) {
                    extras.getParcelable("android.answerIntent") as? PendingIntent
                }
            } else {
                extras.getParcelable("android.answerIntent") as? PendingIntent
            }

            @Suppress("DEPRECATION")
            val declinePendingIntent: PendingIntent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                try {
                    extras.getParcelable("android.declineIntent", PendingIntent::class.java)
                } catch (_: Throwable) {
                    extras.getParcelable("android.declineIntent") as? PendingIntent
                }
            } else {
                extras.getParcelable("android.declineIntent") as? PendingIntent
            }

            if (!hasAnswerInList && answerPendingIntent != null) {
                actionsList.add(0, NotificationActionModel(title = "Answer", actionIntent = answerPendingIntent))
            }
            if (!hasDeclineInList && declinePendingIntent != null) {
                actionsList.add(NotificationActionModel(title = "Decline", actionIntent = declinePendingIntent))
            }
        }

        // Generate content-specific ID so identical internal updates don't reset timers or flicker
        val contentHash = "${finalTitle.hashCode()}_${finalText.hashCode()}"
        val headsUpData = HeadsUpOverlayManager.HeadsUpData(
            id = "${sbn.key}_$contentHash",
            key = sbn.key,
            packageName = sbn.packageName,
            appName = appName,
            title = if (finalTitle.isNotBlank()) finalTitle else appName,
            text = finalText,
            subText = subText,
            appIcon = appIcon,
            avatarBitmap = avatarBitmap,
            contentIntent = n.contentIntent,
            fullScreenIntent = n.fullScreenIntent,
            actions = actionsList,
            postTime = sbn.postTime,
            isAlarm = isAlarm,
            isCall = isCall
        )

        mainHandler.post {
            HeadsUpOverlayManager.showHeadsUp(
                context = this,
                data = headsUpData,
                onTriggerQs = {
                    if (QuickPanelAccessibilityService.isRunning) {
                        QuickPanelAccessibilityService.showCustomPanel(QsExpansionStage.FULL_QS)
                    } else if (QuickSettingsOverlayService.isRunning) {
                        val expandIntent = Intent(this, QuickSettingsOverlayService::class.java).apply {
                            action = QuickSettingsOverlayService.ACTION_TOGGLE_EXPAND
                        }
                        startService(expandIntent)
                    }
                },
                onActionClick = { action ->
                    resetPinnedLock(sbn.key)
                    executeAction(action, this)
                }
            )
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
        refreshActiveNotifications(debounceMs = 35L)
        if (sbn != null) {
            if (sbn.key == lastFiredFullScreenIntentKey) {
                lastFiredFullScreenIntentKey = null
                lastFiredFullScreenIntentTime = 0L
                ScreenWakeHelper.releaseWakeLock()
            }
            resetPinnedLock(sbn.key)
            // Dismiss ONLY if the specific notification key matches (never loosely dismiss by packageName)
            HeadsUpOverlayManager.dismissIfMatching(sbn.key)
            HeadsUpOverlayManager.onNotificationKeyRemoved(sbn.key)
        }
    }

    fun refreshActiveNotifications(debounceMs: Long = 0L) {
        synchronized(refreshLock) {
            refreshJob?.cancel()
            refreshJob = scope.launch(Dispatchers.IO) {
                if (debounceMs > 0L) {
                    delay(debounceMs)
                }
                refreshActiveNotificationsInternal()
            }
        }
    }

    private fun refreshActiveNotificationsInternal() {
        try {
            NotificationBlacklistManager.init(this@QuickPanelNotificationListenerService)
            val sbns = activeNotifications ?: return
            val pm = packageManager
            val existingByKey = _notifications.value.associateBy { it.key }
            val list = mutableListOf<NotificationItem>()
            extractComplicationSignalsFromNotifications(sbns, pm)

            for (sbn in sbns) {
                    val n = sbn.notification ?: continue

                    // Skip media playback notifications from duplicating in the standard notification list
                    if (isMediaNotification(sbn, n)) {
                        continue
                    }

                    val extras = n.extras ?: continue

                    val channelId = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) n.channelId else null

                    // 1. Blacklist check: hide persistent/system notifications per package or channel
                    if (NotificationBlacklistManager.isBlacklisted(sbn.packageName, channelId)) {
                        continue
                    }

                    // 2. Keep notification history: DO NOT drop older child chat notifications!
                    // If this is a group summary wrapper and child notifications for this package exist,
                    // suppress the redundant generic group summary wrapper so individual chats remain in the shade.
                    val isGroupSummary = (n.flags and Notification.FLAG_GROUP_SUMMARY != 0)
                    val hasChildChatNotifications = sbns.any { other ->
                        other.key != sbn.key &&
                        other.packageName == sbn.packageName &&
                        (other.notification.flags and Notification.FLAG_GROUP_SUMMARY == 0)
                    }
                    if (isGroupSummary && hasChildChatNotifications) {
                        continue
                    }

                    val rawTitle = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
                        ?: extras.getCharSequence(Notification.EXTRA_TITLE_BIG)?.toString()
                        ?: ""
                    val rawText = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
                        ?: extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
                        ?: ""
                    val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()

                    val isOngoing = (n.flags and Notification.FLAG_ONGOING_EVENT != 0) ||
                            (n.flags and Notification.FLAG_NO_CLEAR != 0) ||
                            !sbn.isClearable

                    val progress = extras.getInt(Notification.EXTRA_PROGRESS, -1)
                    val progressMax = extras.getInt(Notification.EXTRA_PROGRESS_MAX, 0)
                    val isIndeterminateProgress = extras.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE, false)
                    val hasProgress = progressMax > 0 || (isIndeterminateProgress && progress >= 0) || isIndeterminateProgress

                    val infoText = extras.getCharSequence(Notification.EXTRA_INFO_TEXT)?.toString()
                    val summaryText = extras.getCharSequence(Notification.EXTRA_SUMMARY_TEXT)?.toString()

                    // Extract single latest message for MessagingStyle notifications (Telegram, WhatsApp, etc.)
                    val messagingDetails = extractMessagingDetails(n, extras, sbn, rawTitle, rawText)

                    // Skip genuinely empty notifications (never drop ongoing, progress, or messaging notifications)
                    if (messagingDetails.title.isBlank() && messagingDetails.text.isBlank() && !hasProgress && !isOngoing && !messagingDetails.isMessaging) {
                        continue
                    }

                    // 3. Resolve Human-Readable Application Name (cached per package)
                    val appName = appNameCache.get(sbn.packageName) ?: try {
                        val appInfo = pm.getApplicationInfo(sbn.packageName, 0)
                        val label = pm.getApplicationLabel(appInfo).toString()
                        if (label.isNotBlank()) label else sbn.packageName
                    } catch (e: Exception) {
                        try {
                            val substName = extras.getCharSequence("android.substName")?.toString()
                            if (!substName.isNullOrBlank()) {
                                substName
                            } else {
                                val packageContext = createPackageContext(sbn.packageName, 0)
                                val lbl = pm.getApplicationLabel(packageContext.applicationInfo).toString()
                                if (lbl.isNotBlank()) lbl else sbn.packageName
                            }
                        } catch (e2: Exception) {
                            sbn.packageName
                        }
                    }.also { resolved ->
                        appNameCache.put(sbn.packageName, resolved)
                    }

                    // 4. Load App Icon with fallback to smallIcon (cached per package)
                    val appIcon = appIconCache.get(sbn.packageName) ?: try {
                        pm.getApplicationIcon(sbn.packageName)?.also { loaded ->
                            appIconCache.put(sbn.packageName, loaded)
                        }
                    } catch (e: Exception) {
                        try {
                            n.smallIcon?.loadDrawable(this@QuickPanelNotificationListenerService)
                        } catch (e2: Exception) {
                            null
                        }
                    }

                    val resolvedTitle = when {
                        messagingDetails.isMessaging && messagingDetails.title.isNotBlank() -> messagingDetails.title
                        rawTitle.isNotBlank() -> rawTitle
                        !messagingDetails.conversationTitle.isNullOrBlank() -> messagingDetails.conversationTitle
                        !subText.isNullOrBlank() -> subText
                        !infoText.isNullOrBlank() -> infoText
                        hasProgress -> "Downloading"
                        isOngoing -> appName
                        else -> appName
                    }

                    val resolvedText = when {
                        messagingDetails.isMessaging && messagingDetails.text.isNotBlank() -> messagingDetails.text
                        rawText.isNotBlank() -> rawText
                        !infoText.isNullOrBlank() && resolvedTitle != infoText -> infoText
                        !subText.isNullOrBlank() && resolvedTitle != subText -> subText
                        !summaryText.isNullOrBlank() -> summaryText
                        hasProgress && progressMax > 0 -> "$progress / $progressMax"
                        hasProgress && isIndeterminateProgress -> "In progress"
                        isOngoing -> "Running in background"
                        else -> ""
                    }

                    // Effective timestamp: latest message time if messaging, otherwise max of postTime and when
                    val effectiveTime = when {
                        messagingDetails.timestamp != null && messagingDetails.timestamp > 0L -> messagingDetails.timestamp
                        n.`when` > 0L -> maxOf(sbn.postTime, n.`when`)
                        else -> sbn.postTime
                    }

                    val actionsList = mutableListOf<NotificationActionModel>()
                    n.actions?.take(3)?.forEach { action ->
                        val remoteInput = action.remoteInputs?.firstOrNull()
                        val actionTitle = action.title?.toString().takeUnless { it.isNullOrBlank() }
                            ?: if (remoteInput != null) "Reply" else ""
                        if (actionTitle.isNotBlank()) {
                            actionsList.add(
                                NotificationActionModel(
                                    title = actionTitle,
                                    actionIntent = action.actionIntent,
                                    remoteInput = remoteInput
                                )
                            )
                        }
                    }

                    val prevItem = existingByKey[sbn.key]
                    val canReuseBitmaps = prevItem != null &&
                        prevItem.postTime == effectiveTime &&
                        prevItem.title == resolvedTitle &&
                        prevItem.text == resolvedText &&
                        prevItem.subText == subText &&
                        prevItem.progress == progress &&
                        prevItem.progressMax == progressMax &&
                        prevItem.isIndeterminateProgress == isIndeterminateProgress &&
                        prevItem.isOngoing == isOngoing &&
                        prevItem.actions.size == actionsList.size

                    val avatarBitmap = if (canReuseBitmaps && prevItem?.avatarBitmap?.isRecycled == false) {
                        prevItem.avatarBitmap
                    } else {
                        messagingDetails.avatarBitmap ?: extractLargeIconOrAvatar(n, extras)
                    }
                    val bigPictureBitmap = if (canReuseBitmaps && prevItem?.bigPictureBitmap?.isRecycled == false) {
                        prevItem.bigPictureBitmap
                    } else {
                        extractBigPicture(extras)
                    }

                    list.add(
                        NotificationItem(
                            key = sbn.key,
                            id = sbn.id,
                            packageName = sbn.packageName,
                            appName = appName,
                            title = resolvedTitle,
                            text = resolvedText,
                            subText = subText,
                            postTime = effectiveTime,
                            appIcon = appIcon,
                            avatarBitmap = avatarBitmap,
                            bigPictureBitmap = bigPictureBitmap,
                            isClearable = sbn.isClearable,
                            isOngoing = isOngoing,
                            channelId = channelId,
                            contentIntent = n.contentIntent,
                            actions = actionsList,
                            progress = progress,
                            progressMax = progressMax,
                            isIndeterminateProgress = isIndeterminateProgress,
                            isMessaging = messagingDetails.isMessaging,
                            senderName = messagingDetails.senderName,
                            conversationTitle = messagingDetails.conversationTitle,
                            latestMessageTimestamp = messagingDetails.timestamp
                        )
                    )
                }

                // Chat ordering: Move notifications from the most recently updated chat/sender to the top
                // of the messaging section based on the latest message timestamp.
                // Keep notification history: All older existing chat notifications remain preserved in the shade.
                val sortedList = list.sortedWith(
                    compareByDescending<NotificationItem> { it.isMessaging }
                        .thenByDescending { it.postTime }
                )

                if (!areNotificationListsEqual(_notifications.value, sortedList)) {
                    _notifications.value = sortedList
                }
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing active notifications: ${e.message}")
        }
    }

    private fun extractComplicationSignalsFromNotifications(
        sbns: Array<StatusBarNotification>,
        pm: PackageManager
    ) {
        var foundTimer: com.example.system.ExternalClockTicker? = null
        var foundStopwatch: com.example.system.ExternalClockTicker? = null
        val foundDownloads = mutableListOf<com.example.system.ActiveDownloadEntry>()

        for (sbn in sbns) {
            val n = sbn.notification ?: continue
            if (isMediaNotification(sbn, n)) continue
            val extras = n.extras ?: continue

            val pkg = sbn.packageName ?: ""
            val channelId = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) n.channelId ?: "" else ""
            val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
                ?: extras.getCharSequence(Notification.EXTRA_TITLE_BIG)?.toString()
                ?: ""
            val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
                ?: extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
                ?: ""
            val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString() ?: ""
            val combinedMeta = "$pkg $channelId $title $text $subText".lowercase()

            val usesChronometer = extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER, false)
            val isCountDown = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                extras.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN, false)
            } else {
                false
            }

            val isClockPkg = pkg.contains("deskclock", ignoreCase = true) ||
                pkg.contains("clock", ignoreCase = true) ||
                pkg.contains("timer", ignoreCase = true) ||
                pkg.contains("stopwatch", ignoreCase = true)

            val isStopwatchHint = n.category == Notification.CATEGORY_STOPWATCH ||
                combinedMeta.contains("stopwatch") ||
                combinedMeta.contains("секундомер")
            val hasFinishedTimerPhrase = combinedMeta.contains("time's up") ||
                combinedMeta.contains("times up") ||
                combinedMeta.contains("timer finished") ||
                combinedMeta.contains("timer expired") ||
                combinedMeta.contains("время вышло")
            val hasPlusOneAction = n.actions?.any { act ->
                val t = act.title?.toString()?.lowercase() ?: ""
                t.contains("+1") || t.contains("+ 1") || t.contains("add 1") || t.contains("1 min")
            } == true
            val isTimerHint = isCountDown ||
                combinedMeta.contains("timer") ||
                combinedMeta.contains("таймер") ||
                combinedMeta.contains("countdown") ||
                hasFinishedTimerPhrase ||
                (n.category == Notification.CATEGORY_ALARM && hasPlusOneAction)

            val looksLikeClockTicker = (isClockPkg && (usesChronometer || isTimerHint || isStopwatchHint || parseClockTimeMs("$title $text") != null)) ||
                (usesChronometer && (isTimerHint || isStopwatchHint))

            if (looksLikeClockTicker) {
                val appName = try {
                    pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
                } catch (_: Exception) {
                    "Clock"
                }

                var togglePending: PendingIntent? = null
                var resetPending: PendingIntent? = null
                var lapPending: PendingIntent? = null
                var plusOnePending: PendingIntent? = null
                var dismissPending: PendingIntent? = null
                n.actions?.forEach { act ->
                    val actTitle = act.title?.toString()?.lowercase() ?: ""
                    when {
                        actTitle.contains("pause") || actTitle.contains("resume") ||
                            actTitle.contains("start") || actTitle.contains("пауза") -> {
                            if (togglePending == null) togglePending = act.actionIntent
                        }
                        actTitle.contains("dismiss") || actTitle.contains("close") ||
                            actTitle.contains("stop") || actTitle.contains("отключ") ||
                            actTitle.contains("закрыть") || actTitle.contains("стоп") -> {
                            if (dismissPending == null) dismissPending = act.actionIntent
                            if (resetPending == null) resetPending = act.actionIntent
                        }
                        actTitle.contains("reset") || actTitle.contains("delete") ||
                            actTitle.contains("cancel") || actTitle.contains("сброс") ||
                            actTitle.contains("отмен") -> {
                            if (resetPending == null) resetPending = act.actionIntent
                        }
                        actTitle.contains("lap") || actTitle.contains("круг") -> {
                            if (lapPending == null) lapPending = act.actionIntent
                        }
                        actTitle.contains("+1") || actTitle.contains("+ 1") ||
                            actTitle.contains("add 1") || actTitle.contains("1 min") ||
                            actTitle.contains("+1 мин") || actTitle.contains("добавить 1") -> {
                            if (plusOnePending == null) plusOnePending = act.actionIntent
                        }
                    }
                }

                val parsedMs = parseClockTimeMs("$title $text")
                val isTimer = isTimerHint && !isStopwatchHint
                val isTimerFinished = isTimer && (
                    hasFinishedTimerPhrase ||
                        combinedMeta.contains("expired") ||
                        combinedMeta.contains("finished") ||
                        (dismissPending != null && plusOnePending != null) ||
                        (isCountDown && n.`when` > 0L && n.`when` <= System.currentTimeMillis() && !combinedMeta.contains("paused") && !combinedMeta.contains("пауза")) ||
                        (isCountDown && parsedMs == 0L)
                    )
                val ticker = com.example.system.ExternalClockTicker(
                    key = sbn.key ?: "${pkg}_${sbn.id}",
                    packageName = pkg,
                    appName = appName,
                    title = title,
                    text = text,
                    isTimer = isTimer,
                    isRunning = usesChronometer && !isTimerFinished && !combinedMeta.contains("paused") && !combinedMeta.contains("пауза"),
                    isCountDown = isCountDown || isTimer,
                    baseWhenEpochMs = n.`when`,
                    parsedDisplayMs = parsedMs,
                    toggleAction = togglePending,
                    resetAction = resetPending,
                    lapAction = lapPending,
                    plusOneMinAction = plusOnePending,
                    dismissAction = dismissPending,
                    contentIntent = n.contentIntent,
                    isFinished = isTimerFinished
                )

                if (ticker.isTimer) {
                    if (foundTimer == null || ticker.isFinished || ticker.isRunning) foundTimer = ticker
                } else if (isStopwatchHint || (usesChronometer && !isCountDown)) {
                    if (foundStopwatch == null || ticker.isRunning) foundStopwatch = ticker
                }
                continue
            }

            // Detect active download / progress notifications
            val progress = extras.getInt(Notification.EXTRA_PROGRESS, -1)
            val progressMax = extras.getInt(Notification.EXTRA_PROGRESS_MAX, 0)
            val isIndet = extras.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE, false)
            val hasProgressBar = progressMax > 0 || isIndet
            val looksLikeDownload = hasProgressBar && (
                pkg.contains("download", ignoreCase = true) ||
                    pkg.contains("chrome", ignoreCase = true) ||
                    pkg.contains("opera", ignoreCase = true) ||
                    pkg.contains("firefox", ignoreCase = true) ||
                    pkg.contains("vending", ignoreCase = true) ||
                    combinedMeta.contains("download") ||
                    combinedMeta.contains("downloading") ||
                    combinedMeta.contains("mb/s") ||
                    combinedMeta.contains("kb/s") ||
                    combinedMeta.contains("install") ||
                    n.category == Notification.CATEGORY_PROGRESS
                )

            if (looksLikeDownload) {
                val frac = if (progressMax > 0 && progress >= 0) {
                    (progress.toFloat() / progressMax.toFloat()).coerceIn(0f, 1f)
                } else {
                    -1f
                }
                val parsedSpeed = parseSpeedBytesPerSec("$text $subText $title")
                val appLabel = try {
                    pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
                } catch (_: Exception) {
                    "Download"
                }
                foundDownloads.add(
                    com.example.system.ActiveDownloadEntry(
                        id = sbn.key ?: "${pkg}_${sbn.id}",
                        title = title.ifBlank { appLabel },
                        subtitle = text.ifBlank { subText.ifBlank { appLabel } },
                        progressFraction = frac.coerceAtLeast(0f),
                        isIndeterminate = isIndet || progressMax <= 0,
                        speedBytesPerSec = parsedSpeed,
                        speedText = if (parsedSpeed > 0L) com.example.system.ComplicationDataHub.formatCompactSpeed(parsedSpeed) else "",
                        contentIntent = n.contentIntent,
                        packageName = pkg,
                        isFromDownloadManager = false
                    )
                )
            }
        }

        com.example.system.ComplicationDataHub.updateExternalClockTickers(foundTimer, foundStopwatch)
        com.example.system.ComplicationDataHub.updateNotificationDownloads(foundDownloads)
    }

    private fun parseClockTimeMs(raw: String): Long? {
        if (raw.isBlank()) return null
        val hms = Regex("""(\d{1,2}):(\d{2}):(\d{2})""").find(raw)
        if (hms != null) {
            val h = hms.groupValues[1].toLongOrNull() ?: 0L
            val m = hms.groupValues[2].toLongOrNull() ?: 0L
            val s = hms.groupValues[3].toLongOrNull() ?: 0L
            return ((h * 3600L) + (m * 60L) + s) * 1000L
        }
        val ms = Regex("""(\d{1,3}):(\d{2})""").find(raw)
        if (ms != null) {
            val m = ms.groupValues[1].toLongOrNull() ?: 0L
            val s = ms.groupValues[2].toLongOrNull() ?: 0L
            return ((m * 60L) + s) * 1000L
        }
        return null
    }

    private fun parseSpeedBytesPerSec(raw: String): Long {
        if (raw.isBlank()) return 0L
        val m = Regex("""(\d+(?:\.\d+)?)\s*([KMG]?B)/s""", RegexOption.IGNORE_CASE).find(raw) ?: return 0L
        val num = m.groupValues[1].toDoubleOrNull() ?: return 0L
        val unit = m.groupValues[2].uppercase()
        return when (unit) {
            "GB" -> (num * 1024.0 * 1024.0 * 1024.0).toLong()
            "MB" -> (num * 1024.0 * 1024.0).toLong()
            "KB" -> (num * 1024.0).toLong()
            else -> num.toLong()
        }
    }

    private fun cleanPackageName(packageName: String): String {
        val lastSegment = packageName.substringAfterLast('.')
        return if (lastSegment.length > 2) {
            lastSegment.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        } else {
            packageName
        }
    }

    private fun extractLargeIconOrAvatar(n: Notification, extras: Bundle): Bitmap? {
        // 1. Try Notification.EXTRA_LARGE_ICON_BIG ("android.largeIcon.big")
        try {
            val bigIconObj = extras.get(Notification.EXTRA_LARGE_ICON_BIG)
            val bmp = parseBitmapOrIcon(bigIconObj)
            if (bmp != null) return bmp
        } catch (e: Throwable) {
            // Ignore
        }

        // 2. Try Notification.EXTRA_LARGE_ICON ("android.largeIcon")
        try {
            val largeIconObj = extras.get(Notification.EXTRA_LARGE_ICON)
            val bmp = parseBitmapOrIcon(largeIconObj)
            if (bmp != null) return bmp
        } catch (e: Throwable) {
            // Ignore
        }

        // 3. Try MessagingStyle person icons (most recent message sender)
        try {
            val messages = extras.getParcelableArray(Notification.EXTRA_MESSAGES)
            if (messages != null && messages.isNotEmpty()) {
                for (i in messages.indices.reversed()) {
                    val msgBundle = messages[i] as? Bundle ?: continue
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        try {
                            val person = msgBundle.getParcelable("sender_person", android.app.Person::class.java)
                            val icon = person?.icon
                            val bmp = parseBitmapOrIcon(icon)
                            if (bmp != null) return bmp
                        } catch (e: Throwable) {}
                    }
                    val senderPerson = msgBundle.get("sender_person")
                    val bmp = parseBitmapOrIcon(senderPerson)
                    if (bmp != null) return bmp
                }
            }
        } catch (e: Throwable) {
            // Ignore
        }

        // 4. Try Notification.EXTRA_MESSAGING_PERSON (API 28+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                val person = extras.getParcelable(Notification.EXTRA_MESSAGING_PERSON, android.app.Person::class.java)
                val icon = person?.icon
                val bmp = parseBitmapOrIcon(icon)
                if (bmp != null) return bmp
            } catch (e: Throwable) {}
        }

        // 5. Try Notification.getLargeIcon()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                val icon = n.largeIcon
                val bmp = parseBitmapOrIcon(icon)
                if (bmp != null) return bmp
            } catch (e: Throwable) {}
        }

        return null
    }

    private fun extractBigPicture(extras: Bundle): Bitmap? {
        // 1. Try Notification.EXTRA_PICTURE ("android.picture")
        try {
            val pictureObj = extras.get(Notification.EXTRA_PICTURE)
            val bmp = parseBitmapOrIcon(pictureObj)
            if (bmp != null) return bmp
        } catch (e: Throwable) {
            // Ignore
        }

        // 2. Try Notification.EXTRA_BIG_PICTURE_BITMAP or android.bigPictureBitmap
        try {
            val bigPictureBmp = extras.get("android.bigPictureBitmap") ?: extras.get("android.pictureIcon")
            val bmp = parseBitmapOrIcon(bigPictureBmp)
            if (bmp != null) return bmp
        } catch (e: Throwable) {
            // Ignore
        }

        // 3. Try BigPicture / Image attachment in messages
        try {
            val messages = extras.getParcelableArray(Notification.EXTRA_MESSAGES)
            if (messages != null) {
                for (i in messages.indices.reversed()) {
                    val msgBundle = messages[i] as? Bundle ?: continue
                    val dataUri = msgBundle.getParcelable<Uri>("data_uri")
                    val dataType = msgBundle.getString("data_type")
                    if (dataUri != null && dataType?.startsWith("image/") == true) {
                        val bmp = parseBitmapOrIcon(dataUri)
                        if (bmp != null) return bmp
                    }
                }
            }
        } catch (e: Throwable) {}

        return null
    }

    data class MessagingDetails(
        val isMessaging: Boolean,
        val title: String,
        val text: String,
        val senderName: String?,
        val conversationTitle: String?,
        val timestamp: Long?,
        val avatarBitmap: Bitmap?
    )

    /**
     * Extracts the single latest incoming message from a MessagingStyle notification (Telegram, WhatsApp, etc.).
     * Returns the newest individual message content, sender name, timestamp, and avatar.
     */
    private fun extractMessagingDetails(
        n: Notification,
        extras: Bundle,
        sbn: StatusBarNotification,
        fallbackTitle: String,
        fallbackText: String
    ): MessagingDetails {
        val messagingStyle = try {
            NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(n)
        } catch (_: Throwable) {
            null
        }

        var latestMessageText: String? = null
        var latestMessageTime: Long? = null
        var senderName: String? = null
        val convTitle: String? = messagingStyle?.conversationTitle?.toString()
            ?: extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString()
        var avatarBmp: Bitmap? = null
        var isMessaging = messagingStyle != null

        // 1. Primary: Extract latest message from NotificationCompat.MessagingStyle (including historic messages sorted by timestamp)
        if (messagingStyle != null && (messagingStyle.messages.isNotEmpty() || messagingStyle.historicMessages.isNotEmpty())) {
            val allMsgs = messagingStyle.messages + messagingStyle.historicMessages
            val lastMsg = allMsgs.maxByOrNull { if (it.timestamp > 0L) it.timestamp else Long.MIN_VALUE }
                ?: messagingStyle.messages.lastOrNull()
            if (lastMsg != null) {
                val textCandidate = lastMsg.text?.toString()
                if (!textCandidate.isNullOrBlank()) {
                    latestMessageText = textCandidate
                } else if (!lastMsg.dataMimeType.isNullOrBlank()) {
                    latestMessageText = when {
                        lastMsg.dataMimeType?.startsWith("image/") == true -> "Photo"
                        lastMsg.dataMimeType?.startsWith("audio/") == true -> "Voice message"
                        lastMsg.dataMimeType?.startsWith("video/") == true -> "Video"
                        else -> "Media attachment"
                    }
                }
                if (lastMsg.timestamp > 0L) {
                    latestMessageTime = lastMsg.timestamp
                }
                val person = lastMsg.person
                senderName = person?.name?.toString() ?: lastMsg.sender?.toString()
                if (person?.icon != null) {
                    avatarBmp = parseBitmapOrIcon(person.icon)
                }
            }
        }

        // 2. Secondary: Fallback to Notification.EXTRA_MESSAGES bundle array (sorted by time)
        if (latestMessageText == null) {
            try {
                val rawMessages = when (val raw = extras.get(Notification.EXTRA_MESSAGES)) {
                    is Array<*> -> raw.toList()
                    is List<*> -> raw
                    else -> null
                }
                if (!rawMessages.isNullOrEmpty()) {
                    isMessaging = true
                    val lastMsgBundle = rawMessages.filterIsInstance<Bundle>()
                        .maxByOrNull { it.getLong("time", 0L) }
                        ?: rawMessages.filterIsInstance<Bundle>().lastOrNull()
                    if (lastMsgBundle != null) {
                        val textCandidate = lastMsgBundle.getCharSequence("text")?.toString()
                        val type = lastMsgBundle.getString("type")
                        if (!textCandidate.isNullOrBlank()) {
                            latestMessageText = textCandidate
                        } else if (!type.isNullOrBlank()) {
                            latestMessageText = when {
                                type.startsWith("image/") -> "Photo"
                                type.startsWith("audio/") -> "Voice message"
                                type.startsWith("video/") -> "Video"
                                else -> "Media attachment"
                            }
                        }
                        val time = lastMsgBundle.getLong("time", 0L)
                        if (time > 0L) {
                            latestMessageTime = time
                        }
                        val senderPerson = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                            try {
                                lastMsgBundle.getParcelable("sender_person", android.app.Person::class.java)
                            } catch (_: Throwable) { null }
                        } else null

                        senderName = senderPerson?.name?.toString()
                            ?: lastMsgBundle.getCharSequence("sender")?.toString()

                        if (avatarBmp == null) {
                            avatarBmp = parseBitmapOrIcon(senderPerson)
                                ?: parseBitmapOrIcon(lastMsgBundle.get("sender_person"))
                        }
                    }
                }
            } catch (_: Throwable) {}
        }

        // 3. Fallback check for InboxStyle lines or multi-line text
        if (latestMessageText == null) {
            val lines = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
            if (!lines.isNullOrEmpty()) {
                val lastLine = lines.lastOrNull { !it.isNullOrBlank() }?.toString()
                if (!lastLine.isNullOrBlank()) {
                    latestMessageText = lastLine
                }
            }
        }
        if (latestMessageText == null && fallbackText.contains("\n")) {
            val lastLine = fallbackText.lines().lastOrNull { it.isNotBlank() }
            if (!lastLine.isNullOrBlank()) {
                latestMessageText = lastLine
            }
        }

        // 3. Fallback check for template, category, or messaging packages
        val template = extras.getString(Notification.EXTRA_TEMPLATE) ?: ""
        val isCategoryMessage = n.category == Notification.CATEGORY_MESSAGE
        val isTemplateMessaging = template.contains("MessagingStyle", ignoreCase = true)
        val isMessagingPackage = sbn.packageName.contains("telegram", ignoreCase = true) ||
                sbn.packageName.contains("whatsapp", ignoreCase = true) ||
                sbn.packageName.contains("signal", ignoreCase = true) ||
                sbn.packageName.contains("messaging", ignoreCase = true) ||
                sbn.packageName.contains("viber", ignoreCase = true) ||
                sbn.packageName.contains("discord", ignoreCase = true)

        if (isCategoryMessage || isTemplateMessaging || (isMessagingPackage && !convTitle.isNullOrBlank())) {
            isMessaging = true
        }

        // 4. Resolve Title (clean away generic summary counts like "(2 messages)")
        val cleanFallbackTitle = fallbackTitle.replace(
            Regex("\\s*\\(\\d+\\s*(?:messages?|msgs?|новы[хe]\\s*сообщен[ияй]+|сообщен[ияй]+)?\\)", RegexOption.IGNORE_CASE),
            ""
        ).trim()

        val resolvedTitle = when {
            !convTitle.isNullOrBlank() && !senderName.isNullOrBlank() && convTitle != senderName -> "$convTitle ($senderName)"
            !convTitle.isNullOrBlank() -> convTitle
            !senderName.isNullOrBlank() -> senderName
            cleanFallbackTitle.isNotBlank() -> cleanFallbackTitle
            else -> fallbackTitle
        }

        val resolvedText = when {
            !latestMessageText.isNullOrBlank() -> latestMessageText
            fallbackText.isNotBlank() -> fallbackText
            else -> ""
        }

        return MessagingDetails(
            isMessaging = isMessaging,
            title = resolvedTitle,
            text = resolvedText,
            senderName = senderName,
            conversationTitle = convTitle,
            timestamp = latestMessageTime,
            avatarBitmap = avatarBmp
        )
    }

    private fun parseBitmapOrIcon(obj: Any?): Bitmap? {
        if (obj == null) return null
        if (obj is Bitmap) {
            return try {
                if (!obj.isRecycled) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && obj.config == Bitmap.Config.HARDWARE) {
                        obj.copy(Bitmap.Config.ARGB_8888, false)
                    } else {
                        obj
                    }
                } else null
            } catch (_: Throwable) {
                null
            }
        }
        if (obj is Icon) {
            try {
                val drawable = obj.loadDrawable(this)
                if (drawable != null) {
                    return drawableToBitmap(drawable)
                }
            } catch (e: Throwable) {
                SafeLog.d(TAG) { "Failed loading Icon drawable: ${e.message}" }
            }
        }
        if (obj is IconCompat) {
            try {
                val drawable = obj.loadDrawable(this)
                if (drawable != null) {
                    return drawableToBitmap(drawable)
                }
            } catch (_: Throwable) {}
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && obj is android.app.Person) {
            try {
                val icon = obj.icon
                if (icon != null) {
                    return parseBitmapOrIcon(icon)
                }
            } catch (e: Throwable) {}
        }
        if (obj is CorePerson) {
            try {
                val icon = obj.icon
                if (icon != null) {
                    return parseBitmapOrIcon(icon)
                }
            } catch (_: Throwable) {}
        }
        if (obj is Bundle) {
            try {
                val icon = obj.get("icon") ?: obj.get("uri") ?: obj.get("key_icon")
                if (icon != null) {
                    return parseBitmapOrIcon(icon)
                }
            } catch (e: Throwable) {}
        }
        if (obj is Drawable) {
            return drawableToBitmap(obj)
        }
        if (obj is Uri) {
            try {
                contentResolver.openInputStream(obj)?.use { stream ->
                    val opts = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    val bytes = stream.readBytes()
                    android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
                    var scale = 1
                    while ((opts.outWidth / scale) > 512 || (opts.outHeight / scale) > 512) {
                        scale *= 2
                    }
                    val decodeOpts = android.graphics.BitmapFactory.Options().apply { inSampleSize = scale }
                    return android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
                }
            } catch (e: Throwable) {}
        }
        if (obj is String && (obj.startsWith("content://") || obj.startsWith("file://"))) {
            try {
                val uri = Uri.parse(obj)
                contentResolver.openInputStream(uri)?.use { stream ->
                    val bytes = stream.readBytes()
                    val opts = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
                    var scale = 1
                    while ((opts.outWidth / scale) > 512 || (opts.outHeight / scale) > 512) {
                        scale *= 2
                    }
                    val decodeOpts = android.graphics.BitmapFactory.Options().apply { inSampleSize = scale }
                    return android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
                }
            } catch (e: Throwable) {}
        }
        return null
    }

    private fun drawableToBitmap(drawable: Drawable): Bitmap? {
        return try {
            if (drawable is android.graphics.drawable.BitmapDrawable && drawable.bitmap != null && !drawable.bitmap.isRecycled) {
                val b = drawable.bitmap
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && b.config == Bitmap.Config.HARDWARE) {
                    try {
                        b.copy(Bitmap.Config.ARGB_8888, false)
                    } catch (_: Throwable) {
                        null
                    }
                } else {
                    b
                }
            } else {
                val width = if (drawable.intrinsicWidth in 1..512) drawable.intrinsicWidth else 128
                val height = if (drawable.intrinsicHeight in 1..512) drawable.intrinsicHeight else 128
                val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                val canvas = android.graphics.Canvas(bitmap)
                drawable.setBounds(0, 0, canvas.width, canvas.height)
                drawable.draw(canvas)
                bitmap
            }
        } catch (_: Throwable) {
            null
        }
    }

    override fun onDestroy() {
        if (instance === this) {
            instance = null
        }
        runCatching { MediaSessionManagerHelper.unregisterClient(CLIENT_TAG) }
        runCatching { refreshJob?.cancel() }
        runCatching { appNameCache.evictAll() }
        runCatching { appIconCache.evictAll() }
        runCatching { scope.cancel() }
        super.onDestroy()
    }
}
