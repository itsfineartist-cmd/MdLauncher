package com.example.data.audio

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.KeyEvent
import com.example.data.notifications.NoorNotificationListenerService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class ExternalMediaSnapshot(
    val isActive: Boolean = false,
    val isPlaying: Boolean = false,
    val appName: String = "Media Player",
    val packageName: String? = null,
    val trackTitle: String = "Tap to open music app",
    val volumePercent: Int = 50,
)

class RealMediaControllerTracker(
    private val context: Context,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val sessionManager = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager

    private val _mediaState = MutableStateFlow(
        ExternalMediaSnapshot(
            volumePercent = readMediaVolumePercent(),
        ),
    )
    val mediaState: StateFlow<ExternalMediaSnapshot> = _mediaState.asStateFlow()

    private var pollingJob: Job? = null
    private var activeController: MediaController? = null
    private var lastKnownMediaPackage: String? = null
    private var cachedPreferredPkg: String? = null
    private var cachedPreferredPkgCheckedAtMs: Long = 0L
    private val appLabelCache = mutableMapOf<String, String>()
    private var cachedHasAccess: Boolean = false
    private var cachedHasAccessCheckedAtMs: Long = 0L
    private var sessionsListenerRegistered = false
    @Volatile private var pendingPlayStateOverride: Boolean? = null
    @Volatile private var pendingOverrideUntilMs: Long = 0L

    private val controllerCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            refreshState()
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            refreshState()
        }
    }

    private val sessionsChangedListener = MediaSessionManager.OnActiveSessionsChangedListener {
        refreshState()
    }

    fun start() {
        cachedHasAccessCheckedAtMs = 0L
        registerSessionListenerIfPossible()
        refreshState()
        if (pollingJob?.isActive == true) return
        pollingJob = scope.launch {
            while (isActive) {
                val intervalMs = if (sessionsListenerRegistered) 3_000L else 1_500L
                delay(intervalMs)
                if (!sessionsListenerRegistered) {
                    registerSessionListenerIfPossible()
                }
                refreshState()
            }
        }
    }

    fun stop() {
        runCatching { activeController?.unregisterCallback(controllerCallback) }
        activeController = null
        if (sessionsListenerRegistered) {
            runCatching { sessionManager?.removeOnActiveSessionsChangedListener(sessionsChangedListener) }
            sessionsListenerRegistered = false
        }
        pollingJob?.cancel()
        pollingJob = null
    }

    fun refreshState() {
        val volPercent = readMediaVolumePercent()
        val controller = findActiveController()

        if (controller?.sessionToken != activeController?.sessionToken) {
            runCatching { activeController?.unregisterCallback(controllerCallback) }
            activeController = controller
            runCatching { controller?.registerCallback(controllerCallback, mainHandler) }
        } else {
            activeController = controller
        }

        val hasAccess = hasNotificationAccessCached()
        val audioMusicActive = audioManager?.isMusicActive == true
        val nowMs = SystemClock.elapsedRealtime()
        val override = pendingPlayStateOverride?.takeIf { nowMs < pendingOverrideUntilMs }
        if (nowMs >= pendingOverrideUntilMs) {
            pendingPlayStateOverride = null
        }

        if (controller != null) {
            val pkg = controller.packageName
            lastKnownMediaPackage = pkg
            val appName = resolveAppLabel(pkg)
            val meta = controller.metadata
            val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)
                ?.takeIf { it.isNotBlank() }
                ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
                    ?.takeIf { it.isNotBlank() }
                ?: "Ready to play"
            val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST).orEmpty()
            val fullTitle = if (artist.isNotBlank() && !title.contains(artist, ignoreCase = true)) {
                "$title \u2022 $artist"
            } else {
                title
            }
            val rawPlaying = resolvePlaybackIsPlaying(
                playbackState = controller.playbackState?.state,
                hasActiveController = true,
                hasNotificationAccess = hasAccess,
                isAudioManagerMusicActive = audioMusicActive,
            )
            val playing = if (override != null) {
                if (rawPlaying == override) {
                    pendingPlayStateOverride = null
                    rawPlaying
                } else {
                    override
                }
            } else {
                rawPlaying
            }

            _mediaState.value = ExternalMediaSnapshot(
                isActive = true,
                isPlaying = playing,
                appName = appName,
                packageName = pkg,
                trackTitle = fullTitle,
                volumePercent = volPercent,
            )
            return
        }

        val preferredPkg = lastKnownMediaPackage ?: getPreferredMediaPackageCached()
        val preferredName = preferredPkg?.let { resolveAppLabel(it) }
        val rawPlaying = resolvePlaybackIsPlaying(
            playbackState = null,
            hasActiveController = false,
            hasNotificationAccess = hasAccess,
            isAudioManagerMusicActive = audioMusicActive,
        )
        val musicPlaying = if (override != null) {
            if (rawPlaying == override) {
                pendingPlayStateOverride = null
                rawPlaying
            } else {
                override
            }
        } else {
            rawPlaying
        }

        if (musicPlaying) {
            _mediaState.value = ExternalMediaSnapshot(
                isActive = true,
                isPlaying = true,
                appName = preferredName ?: "Media Audio",
                packageName = preferredPkg,
                trackTitle = if (hasAccess) "Playing audio" else "Playing (enable access for title)",
                volumePercent = volPercent,
            )
        } else {
            _mediaState.value = ExternalMediaSnapshot(
                isActive = false,
                isPlaying = false,
                appName = preferredName ?: "Media Player",
                packageName = preferredPkg,
                trackTitle = when {
                    preferredName != null && !hasAccess -> "Tap to open or enable media access"
                    preferredName != null -> "Paused \u2022 Tap play or open app"
                    else -> "Open a music app to play"
                },
                volumePercent = volPercent,
            )
        }
    }

    fun togglePlayPause(): Boolean {
        refreshState()
        val ctrl = activeController
        if (ctrl != null) {
            val isCurrentlyPlaying = resolvePlaybackIsPlaying(
                playbackState = ctrl.playbackState?.state,
                hasActiveController = true,
                hasNotificationAccess = true,
                isAudioManagerMusicActive = audioManager?.isMusicActive == true,
            )
            val targetPlaying = !isCurrentlyPlaying
            pendingPlayStateOverride = targetPlaying
            pendingOverrideUntilMs = SystemClock.elapsedRealtime() + 1200L
            _mediaState.value = _mediaState.value.copy(isPlaying = targetPlaying)

            if (isCurrentlyPlaying) {
                ctrl.transportControls.pause()
            } else {
                ctrl.transportControls.play()
            }
            scope.launch {
                delay(350L)
                refreshState()
            }
            return true
        }

        val wasPlaying = _mediaState.value.isPlaying
        val targetPlaying = !wasPlaying
        pendingPlayStateOverride = targetPlaying
        pendingOverrideUntilMs = SystemClock.elapsedRealtime() + 1000L
        _mediaState.value = _mediaState.value.copy(isPlaying = targetPlaying)
        dispatchMediaKey(
            if (wasPlaying) KeyEvent.KEYCODE_MEDIA_PAUSE else KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
        )
        scope.launch {
            delay(350L)
            refreshState()
            if (!wasPlaying && activeController == null && audioManager?.isMusicActive != true) {
                pendingPlayStateOverride = null
                _mediaState.value = _mediaState.value.copy(isPlaying = false)
                openActiveMediaApp(context)
            }
        }
        return true
    }

    fun skipToNext(): Boolean {
        refreshState()
        val ctrl = activeController
        if (ctrl != null) {
            ctrl.transportControls.skipToNext()
            scope.launch {
                delay(150L)
                refreshState()
            }
            return true
        }
        dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
        scope.launch {
            delay(180L)
            refreshState()
        }
        return true
    }

    fun skipToPrevious(): Boolean {
        refreshState()
        val ctrl = activeController
        if (ctrl != null) {
            ctrl.transportControls.skipToPrevious()
            scope.launch {
                delay(150L)
                refreshState()
            }
            return true
        }
        dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
        scope.launch {
            delay(180L)
            refreshState()
        }
        return true
    }

    fun adjustVolumeStep(stepDelta: Int): Int {
        val am = audioManager ?: return 50
        val direction = when {
            stepDelta > 0 -> AudioManager.ADJUST_RAISE
            stepDelta < 0 -> AudioManager.ADJUST_LOWER
            else -> AudioManager.ADJUST_SAME
        }
        runCatching {
            am.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, 0)
        }
        val pct = readMediaVolumePercent()
        _mediaState.value = _mediaState.value.copy(volumePercent = pct)
        return pct
    }

    fun readMediaVolumePercent(): Int {
        val am = audioManager ?: return 50
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val current = am.getStreamVolume(AudioManager.STREAM_MUSIC).coerceIn(0, max)
        return (current * 100) / max
    }

    fun openActiveMediaApp(launchContext: Context = context): Boolean {
        val pkg = activeController?.packageName
            ?: _mediaState.value.packageName
            ?: lastKnownMediaPackage
            ?: getPreferredMediaPackageCached()

        if (pkg != null) {
            val intent = launchContext.packageManager.getLaunchIntentForPackage(pkg)
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (runCatching { launchContext.startActivity(intent); true }.getOrDefault(false)) {
                    return true
                }
            }
        }

        val musicIntent = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MUSIC)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            launchContext.startActivity(musicIntent)
            true
        }.getOrDefault(false)
    }

    private fun hasNotificationAccessCached(): Boolean {
        val nowMs = SystemClock.elapsedRealtime()
        if (cachedHasAccessCheckedAtMs != 0L && nowMs - cachedHasAccessCheckedAtMs < 10_000L) {
            return cachedHasAccess
        }
        cachedHasAccessCheckedAtMs = nowMs
        cachedHasAccess = NoorNotificationListenerService.isAccessGranted(context)
        return cachedHasAccess
    }

    private fun getPreferredMediaPackageCached(): String? {
        val nowMs = SystemClock.elapsedRealtime()
        if (cachedPreferredPkgCheckedAtMs != 0L && nowMs - cachedPreferredPkgCheckedAtMs < 30_000L) {
            return cachedPreferredPkg
        }
        cachedPreferredPkgCheckedAtMs = nowMs
        cachedPreferredPkg = findPreferredMediaPackage()
        return cachedPreferredPkg
    }

    private fun registerSessionListenerIfPossible() {
        if (sessionsListenerRegistered) return
        if (!hasNotificationAccessCached()) return
        val component = ComponentName(context, NoorNotificationListenerService::class.java)
        runCatching {
            sessionManager?.addOnActiveSessionsChangedListener(sessionsChangedListener, component, mainHandler)
            sessionsListenerRegistered = true
        }
    }

    private fun findActiveController(): MediaController? {
        if (!hasNotificationAccessCached()) return null
        val component = ComponentName(context, NoorNotificationListenerService::class.java)
        val sessions = runCatching {
            sessionManager?.getActiveSessions(component)
        }.getOrNull().orEmpty()
        return sessions.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
            ?: sessions.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PAUSED }
            ?: sessions.firstOrNull()
    }

    private fun findPreferredMediaPackage(): String? {
        val pm = context.packageManager
        val knownMediaPackages = listOf(
            "com.spotify.music",
            "com.google.android.apps.youtube.music",
            "com.apple.android.music",
            "com.sec.android.app.music",
            "com.amazon.mp3",
            "com.soundcloud.android",
            "org.videolan.vlc",
            "com.mxtech.videoplayer.ad",
            "com.google.android.youtube",
        )
        knownMediaPackages.forEach { pkg ->
            if (pm.getLaunchIntentForPackage(pkg) != null) return pkg
        }
        val musicSelector = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MUSIC)
        val resolved = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.resolveActivity(musicSelector, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.resolveActivity(musicSelector, PackageManager.MATCH_DEFAULT_ONLY)
            }
        }.getOrNull()
        val resolvedPkg = resolved?.activityInfo?.packageName
        if (!resolvedPkg.isNullOrBlank() && resolvedPkg != "android" && resolvedPkg != context.packageName) {
            return resolvedPkg
        }
        return null
    }

    private fun dispatchMediaKey(keyCode: Int) {
        val am = audioManager ?: return
        runCatching {
            am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
            am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
        }
    }

    private fun resolveAppLabel(packageName: String): String {
        appLabelCache[packageName]?.let { return it }
        val resolved = runCatching {
            val pm = context.packageManager
            val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.getApplicationInfo(packageName, 0)
            }
            pm.getApplicationLabel(appInfo).toString()
        }.getOrElse { packageName.substringAfterLast('.').replaceFirstChar { ch -> ch.uppercase() } }
        appLabelCache[packageName] = resolved
        return resolved
    }

    companion object {
        /**
         * Determines whether the media deck should display as playing.
         * When a real MediaController exists, its PlaybackState is the sole source of truth
         * so sticky AudioManager.isMusicActive (UI clicks, chimes, lingering audio focus after pause)
         * never leaves the deck stuck on the Pause icon.
         */
        internal fun resolvePlaybackIsPlaying(
            playbackState: Int?,
            hasActiveController: Boolean,
            hasNotificationAccess: Boolean,
            isAudioManagerMusicActive: Boolean,
        ): Boolean {
            if (hasActiveController) {
                return playbackState == PlaybackState.STATE_PLAYING
            }
            return if (hasNotificationAccess) {
                false
            } else {
                isAudioManagerMusicActive
            }
        }
    }
}
