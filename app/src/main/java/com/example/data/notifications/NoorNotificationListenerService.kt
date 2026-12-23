package com.example.data.notifications

import android.app.Notification
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class LiveNotificationCounts(
    val totalCount: Int = 0,
    val mailCount: Int = 0,
    val whatsappCount: Int = 0,
)

class NoorNotificationListenerService : NotificationListenerService() {

    @Volatile private var lastRankingRecountMs: Long = 0L

    override fun onListenerConnected() {
        super.onListenerConnected()
        activeInstance = this
        recountActiveNotifications(currentRanking)
    }

    override fun onListenerDisconnected() {
        if (activeInstance === this) {
            activeInstance = null
        }
        super.onListenerDisconnected()
    }

    override fun onDestroy() {
        if (activeInstance === this) {
            activeInstance = null
        }
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        recountActiveNotifications(currentRanking)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
        recountActiveNotifications(currentRanking)
    }

    override fun onNotificationRankingUpdate(rankingMap: RankingMap?) {
        super.onNotificationRankingUpdate(rankingMap)
        val nowMs = android.os.SystemClock.elapsedRealtime()
        if (nowMs - lastRankingRecountMs < 500L) return
        lastRankingRecountMs = nowMs
        recountActiveNotifications(rankingMap ?: currentRanking)
    }

    fun recountActiveNotifications(rankingMap: RankingMap? = runCatching { currentRanking }.getOrNull()) {
        val active = runCatching { activeNotifications }.getOrNull() ?: return
        val ownPkg = packageName.lowercase()
        val seenKeys = mutableSetOf<String>()
        val tempRanking = Ranking()

        // Filter out launcher's own, duplicate, ongoing, non-clearable, system/transport, ambient/min, and blank entries
        val relevant = active.filter { sbn ->
            val key = sbn.key
            if (key.isNullOrEmpty() || !seenKeys.add(key)) return@filter false

            val pkg = sbn.packageName.orEmpty().lowercase()
            if (pkg.isEmpty() || pkg == ownPkg) return@filter false

            val notification = sbn.notification ?: return@filter false
            val flags = notification.flags
            val isOngoingOrPersistent = sbn.isOngoing ||
                !sbn.isClearable ||
                (flags and Notification.FLAG_ONGOING_EVENT) != 0 ||
                (flags and Notification.FLAG_FOREGROUND_SERVICE) != 0 ||
                (flags and Notification.FLAG_NO_CLEAR) != 0
            if (isOngoingOrPersistent) return@filter false

            if (shouldIgnoreCategory(notification.category)) return@filter false

            val isSummary = (flags and Notification.FLAG_GROUP_SUMMARY) != 0
            if (!isSummary && !hasVisibleContent(notification)) return@filter false

            if (rankingMap != null && rankingMap.getRanking(key, tempRanking)) {
                if (tempRanking.isAmbient) return@filter false
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N &&
                    tempRanking.importance < NotificationManager.IMPORTANCE_LOW
                ) {
                    return@filter false
                }
            }
            true
        }

        // Skip FLAG_GROUP_SUMMARY notifications when real child notifications exist in the same group
        val groupsWithChildren = relevant
            .filter { (it.notification.flags and Notification.FLAG_GROUP_SUMMARY) == 0 }
            .flatMap { sbn ->
                buildList {
                    sbn.groupKey?.let { add(it) }
                    val group = sbn.notification.group
                    if (!group.isNullOrBlank()) {
                        add("${sbn.packageName.orEmpty().lowercase()}|$group")
                    }
                }
            }
            .toSet()

        var total = 0
        var mail = 0
        var whatsapp = 0

        for (sbn in relevant) {
            val notification = sbn.notification
            val isSummary = (notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0
            val pkg = sbn.packageName.orEmpty().lowercase()
            if (isSummary) {
                val fallbackGroupKey = notification.group?.takeIf { it.isNotBlank() }?.let { "$pkg|$it" }
                val hasChildren = (sbn.groupKey != null && sbn.groupKey in groupsWithChildren) ||
                    (fallbackGroupKey != null && fallbackGroupKey in groupsWithChildren)
                if (hasChildren || !hasVisibleContent(notification)) {
                    continue
                }
            }

            total += 1
            val notifCategory = notification.category

            when {
                isMailPackageOrCategory(pkg, notifCategory) -> mail += 1
                isWhatsAppPackage(pkg) -> whatsapp += 1
            }
        }

        _counts.value = LiveNotificationCounts(
            totalCount = total,
            mailCount = mail,
            whatsappCount = whatsapp,
        )
    }

    private fun hasVisibleContent(notification: Notification): Boolean {
        val extras = notification.extras
        if (extras != null) {
            val textKeys = arrayOf(
                Notification.EXTRA_TITLE,
                Notification.EXTRA_TEXT,
                Notification.EXTRA_BIG_TEXT,
                Notification.EXTRA_SUB_TEXT,
                Notification.EXTRA_TITLE_BIG,
                Notification.EXTRA_SUMMARY_TEXT,
            )
            for (k in textKeys) {
                if (!extras.getCharSequence(k).isNullOrBlank()) return true
            }
            val lines = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
            if (lines != null && lines.any { !it.isNullOrBlank() }) return true
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                @Suppress("DEPRECATION")
                val messages = extras.getParcelableArray(Notification.EXTRA_MESSAGES)
                if (messages != null && messages.isNotEmpty()) return true
            }
        }
        return !notification.tickerText.isNullOrBlank()
    }

    companion object {
        @Volatile
        private var activeInstance: NoorNotificationListenerService? = null

        private val _counts = MutableStateFlow(LiveNotificationCounts())
        val counts: StateFlow<LiveNotificationCounts> = _counts.asStateFlow()

        private val IGNORED_CATEGORIES = setOf(
            Notification.CATEGORY_SERVICE,
            Notification.CATEGORY_TRANSPORT,
            Notification.CATEGORY_SYSTEM,
            Notification.CATEGORY_PROGRESS,
            Notification.CATEGORY_STATUS,
            Notification.CATEGORY_NAVIGATION,
        )

        private val NON_MAIL_PACKAGE_TOKENS = listOf(
            "vpn",
            "weather",
            "finance",
            "voicemail",
            "calendar",
            "sports",
            "news",
            "drive",
            "cloud",
            "wallet",
            "maps",
            "music",
            "video",
            "store",
            "browser",
            "launcher",
            "pass",
            "authenticator",
        )

        private val KNOWN_MAIL_PACKAGES = setOf(
            "com.google.android.gm",
            "com.google.android.apps.inbox",
            "com.microsoft.office.outlook",
            "com.yahoo.mobile.client.android.mail",
            "ch.protonmail.android",
            "me.proton.android.mail",
            "com.samsung.android.email.provider",
            "com.android.email",
            "com.fsck.k9",
            "net.thunderbird.android",
            "com.readdle.spark",
            "com.fastmail.app",
            "me.bluemail.mail",
            "org.kman.AquaMail",
            "eu.faircode.email",
            "io.canarymail.android",
            "com.easilydo.mail",
            "com.zoho.mail",
        )

        fun isAccessGranted(context: Context): Boolean {
            val component = ComponentName(context, NoorNotificationListenerService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                if (nm != null) {
                    val granted = runCatching { nm.isNotificationListenerAccessGranted(component) }.getOrNull()
                    if (granted == true) return true
                }
            }
            val enabled = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners",
            ).orEmpty()
            val flat = component.flattenToString()
            val shortFlat = component.flattenToShortString()
            return enabled.split(':').any {
                it.equals(flat, ignoreCase = true) ||
                    it.equals(shortFlat, ignoreCase = true) ||
                    it.startsWith("${context.packageName}/")
            }
        }

        fun refreshCounts(context: Context) {
            if (!isAccessGranted(context)) {
                _counts.value = LiveNotificationCounts()
                return
            }
            val instance = activeInstance
            if (instance != null) {
                instance.recountActiveNotifications()
            } else {
                runCatching {
                    requestRebind(ComponentName(context, NoorNotificationListenerService::class.java))
                }
            }
        }

        internal fun shouldIgnoreCategory(category: String?): Boolean {
            return category != null && category in IGNORED_CATEGORIES
        }

        internal fun isMailPackageOrCategory(pkgLower: String, category: String?): Boolean {
            val pkg = pkgLower.lowercase()
            if (NON_MAIL_PACKAGE_TOKENS.any { pkg.contains(it) }) return false
            if (category == Notification.CATEGORY_EMAIL) return true
            if (pkg in KNOWN_MAIL_PACKAGES) return true
            return pkg.endsWith(".gm") ||
                pkg.endsWith(".email") ||
                pkg.endsWith(".mail") ||
                pkg.contains(".email.") ||
                pkg.contains(".mail.") ||
                pkg.contains("gmail") ||
                pkg.contains("outlook") ||
                pkg.contains("protonmail") ||
                pkg.contains("thunderbird") ||
                pkg.contains("fastmail") ||
                pkg.contains("bluemail") ||
                pkg.contains("aquamail") ||
                pkg.contains("fairemail")
        }

        internal fun isWhatsAppPackage(pkgLower: String): Boolean {
            val pkg = pkgLower.lowercase()
            return pkg == "com.whatsapp" ||
                pkg == "com.whatsapp.w4b" ||
                pkg.startsWith("com.whatsapp.") ||
                pkg.contains(".whatsapp")
        }
    }
}
