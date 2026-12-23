package com.example.data.apps

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import android.util.LruCache
import com.example.ui.home.AppIconId
import com.example.ui.home.DrawerAppItem
import com.example.ui.home.DrawerFilter
import com.example.ui.home.defaultDrawerApps
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object InstalledAppsLoader {

    private val iconCache = LruCache<String, Bitmap>(128)

    fun getCachedIconBitmap(packageName: String): Bitmap? = iconCache.get(packageName)

    fun evictIcon(packageName: String) {
        iconCache.remove(packageName)
    }

    fun clearIconCache() {
        iconCache.evictAll()
    }

    suspend fun loadInstalledAndCuratedApps(context: Context): List<DrawerAppItem> =
        withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val mainIntent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            val resolveInfos: List<ResolveInfo> = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.queryIntentActivities(
                        mainIntent,
                        PackageManager.ResolveInfoFlags.of(0L),
                    )
                } else {
                    @Suppress("DEPRECATION")
                    pm.queryIntentActivities(mainIntent, 0)
                }
            }.getOrDefault(emptyList())

            val selfPackage = context.packageName
            val installedByPkg = linkedMapOf<String, String>()
            for (info in resolveInfos) {
                val pkg = info.activityInfo?.packageName ?: continue
                if (pkg == selfPackage || installedByPkg.containsKey(pkg)) continue
                val activityLabel = runCatching { info.loadLabel(pm)?.toString()?.trim() }.getOrNull()
                val appLabel = runCatching {
                    info.activityInfo?.applicationInfo?.loadLabel(pm)?.toString()?.trim()
                }.getOrNull()
                val label = activityLabel?.takeIf { it.isNotEmpty() }
                    ?: appLabel?.takeIf { it.isNotEmpty() }
                    ?: pkg.substringAfterLast('.')
                if (label.isNotEmpty()) {
                    installedByPkg[pkg] = label
                }
            }

            val curated = defaultDrawerApps()
            val matchedPackages = mutableSetOf<String>()
            val resolvedCuratedByKey = mutableMapOf<String, DrawerAppItem>()

            // Pass 1: Match strictly by known package hints so clone/unrelated apps don't hijack curated icons.
            for (item in curated) {
                val hintPkg = item.packageHints.firstOrNull { hint ->
                    hint !in matchedPackages && installedByPkg.containsKey(hint)
                }
                if (hintPkg != null) {
                    matchedPackages.add(hintPkg)
                    resolvedCuratedByKey[item.key] = item.copy(resolvedPackage = hintPkg)
                }
            }

            // Pass 2: For any unmatched curated item, match only by exact case-insensitive app label.
            for (item in curated) {
                if (resolvedCuratedByKey.containsKey(item.key)) continue
                val labelPkg = installedByPkg.entries.firstOrNull { (pkg, label) ->
                    pkg !in matchedPackages && label.equals(item.name, ignoreCase = true)
                }?.key
                if (labelPkg != null) {
                    matchedPackages.add(labelPkg)
                    resolvedCuratedByKey[item.key] = item.copy(resolvedPackage = labelPkg)
                }
            }

            // Ensure Android's own Settings app is always present in the app drawer list
            val settingsItem = curated.firstOrNull { it.id == AppIconId.SETTINGS }
            if (settingsItem != null && !resolvedCuratedByKey.containsKey(settingsItem.key)) {
                val settingsPkg = runCatching {
                    pm.resolveActivity(Intent(Settings.ACTION_SETTINGS), 0)?.activityInfo?.packageName
                }.getOrNull() ?: "com.android.settings"
                matchedPackages.add(settingsPkg)
                resolvedCuratedByKey[settingsItem.key] = settingsItem.copy(resolvedPackage = settingsPkg)
            }

            val updatedCurated = curated.mapNotNull { resolvedCuratedByKey[it.key] }

            val extraInstalled = installedByPkg
                .filterKeys { pkg -> pkg !in matchedPackages }
                .map { (pkg, label) ->
                    val category = inferCategory(pkg, label)
                    DrawerAppItem(
                        id = null,
                        name = label,
                        category = category,
                        isLimeAccent = false,
                        packageHints = listOf(pkg),
                        key = "pkg:$pkg",
                        resolvedPackage = pkg,
                    )
                }

            (updatedCurated + extraInstalled).sortedBy { it.name.lowercase() }
        }

    fun launchApp(context: Context, app: DrawerAppItem): Boolean {
        val pm = context.packageManager
        val directPkg = app.resolvedPackage
        if (directPkg != null) {
            val intent = pm.getLaunchIntentForPackage(directPkg)
            if (intent != null) {
                return startActivitySafe(context, intent)
            }
        }
        for (pkg in app.packageHints) {
            val intent = pm.getLaunchIntentForPackage(pkg)
            if (intent != null) {
                return startActivitySafe(context, intent)
            }
        }
        val fallback: Intent? = when (app.id) {
            AppIconId.BROWSER, AppIconId.CHROME ->
                Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_BROWSER)
            AppIconId.CALCULATOR ->
                Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALCULATOR)
            AppIconId.CALENDAR ->
                Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR)
            AppIconId.CAMERA ->
                Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
            AppIconId.CLOCK ->
                Intent(AlarmClock.ACTION_SHOW_ALARMS)
            AppIconId.CONTACTS ->
                Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CONTACTS)
            AppIconId.FILES ->
                Intent(Intent.ACTION_GET_CONTENT).apply { type = "*/*" }
            AppIconId.GMAIL ->
                Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_EMAIL)
            AppIconId.MAPS ->
                Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MAPS)
            AppIconId.MESSAGES ->
                Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MESSAGING)
            AppIconId.PHONE ->
                Intent(Intent.ACTION_DIAL)
            AppIconId.PHOTOS ->
                Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_GALLERY)
            AppIconId.SEARCH ->
                Intent(Intent.ACTION_WEB_SEARCH)
            AppIconId.SETTINGS ->
                Intent(Settings.ACTION_SETTINGS)
            else -> null
        }
        if (fallback != null && startActivitySafe(context, fallback)) {
            return true
        }
        return false
    }

    fun loadAppIconBitmap(context: Context, packageName: String): Bitmap? {
        iconCache.get(packageName)?.let { return it }
        return runCatching {
            val drawable = context.packageManager.getApplicationIcon(packageName)
            drawableToBitmap(drawable).also { bmp ->
                iconCache.put(packageName, bmp)
            }
        }.getOrNull()
    }

    private fun drawableToBitmap(drawable: Drawable): Bitmap {
        val targetMax = 96
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            val src = drawable.bitmap
            if (src.width <= targetMax && src.height <= targetMax) return src
            return Bitmap.createScaledBitmap(src, targetMax, targetMax, true)
        }
        val width = (drawable.intrinsicWidth.takeIf { it > 0 } ?: targetMax).coerceAtMost(targetMax)
        val height = (drawable.intrinsicHeight.takeIf { it > 0 } ?: targetMax).coerceAtMost(targetMax)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }

    private fun startActivitySafe(context: Context, intent: Intent): Boolean {
        return runCatching {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    private fun inferCategory(pkg: String, label: String): DrawerFilter {
        val text = "$pkg $label".lowercase()
        return when {
            listOf("docs", "slack", "teams", "meet", "zoom", "mail", "calendar", "office", "sheets", "slides", "keep", "note", "work")
                .any { text.contains(it) } -> DrawerFilter.WORK
            listOf("calc", "clock", "setting", "file", "camera", "browser", "chrome", "map", "tool", "store", "terminal")
                .any { text.contains(it) } -> DrawerFilter.TOOLS
            else -> DrawerFilter.PERSONAL
        }
    }
}
