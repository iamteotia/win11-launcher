package app.lawnchair.winchair

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.drawable.AdaptiveIconDrawable
import android.os.Build
import android.os.Process
import android.provider.Settings
import android.service.notification.StatusBarNotification
import android.util.LruCache
import androidx.core.net.toUri
import app.lawnchair.NotificationManager
import app.lawnchair.preferences2.PreferenceManager2
import com.android.launcher3.Launcher
import com.android.launcher3.allapps.AllAppsStore
import com.android.launcher3.icons.BitmapInfo
import com.android.launcher3.model.data.AppInfo
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Bridges Lawnchair's AllAppsStore (icon packs, themed icons, labels, work profile),
 * NotificationManager (NotificationListenerService), and hidden apps preferences into WinChair.
 * Also extracts Android 13+ monochrome vector glyphs off the main thread for smooth 120Hz scrolling.
 */
class WinChairAppsRepository(
    private val launcher: Launcher,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val prefs2 = PreferenceManager2.getInstance(launcher)
    private val notificationManager = NotificationManager.INSTANCE.get(launcher)
    private val cacheLock = Any()
    private val iconCache = LruCache<String, Bitmap>(220)
    private val monoCache = LruCache<String, Bitmap>(220)
    private val monoChecked = mutableSetOf<String>()
    private val installTimeCache = mutableMapOf<String, Long>()
    private var refreshJob: Job? = null
    private var lastRefreshMs = 0L

    private val _apps = MutableStateFlow<List<WinChairAppEntry>>(emptyList())
    val apps: StateFlow<List<WinChairAppEntry>> = _apps.asStateFlow()

    private val _hiddenKeys = MutableStateFlow<Set<String>>(emptySet())
    val hiddenKeys: StateFlow<Set<String>> = _hiddenKeys.asStateFlow()

    private val _notifications = MutableStateFlow<Map<String, PackageNotificationSummary>>(emptyMap())
    val notifications: StateFlow<Map<String, PackageNotificationSummary>> = _notifications.asStateFlow()

    private val appsStoreListener = AllAppsStore.OnUpdateListener {
        refreshApps(force = true)
    }

    fun start() {
        launcher.appsView?.appsStore?.addUpdateListener(appsStoreListener)

        scope.launch {
            prefs2.hiddenApps.get().collectLatest { hidden ->
                if (_hiddenKeys.value != hidden) {
                    _hiddenKeys.value = hidden
                    refreshApps(force = true)
                }
            }
        }

        scope.launch {
            notificationManager.notifications.collectLatest { sbns ->
                val summary = withContext(Dispatchers.Default) {
                    summarizeNotifications(sbns)
                }
                if (summary != _notifications.value) {
                    _notifications.value = summary
                }
            }
        }

        refreshApps(force = true)
    }

    fun stop() {
        launcher.appsView?.appsStore?.removeUpdateListener(appsStoreListener)
        refreshJob?.cancel()
        scope.cancel()
    }

    fun refreshApps(force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!force && _apps.value.isNotEmpty() && now - lastRefreshMs < 15_000L) return
        val rawSnapshot = launcher.appsView?.appsStore?.apps?.toList() ?: return
        val hidden = _hiddenKeys.value
        val myUser = Process.myUserHandle()
        lastRefreshMs = now

        refreshJob?.cancel()
        refreshJob = scope.launch {
            val entries = withContext(Dispatchers.Default) {
                val pm = launcher.packageManager
                // Load any missing install times in the same background pass so we only emit once.
                val missingPackages = rawSnapshot
                    .mapNotNull { it.componentName?.packageName }
                    .distinct()
                    .filter { pkg -> synchronized(cacheLock) { pkg !in installTimeCache } }
                if (missingPackages.isNotEmpty()) {
                    val loaded = HashMap<String, Long>(missingPackages.size)
                    for (pkg in missingPackages) {
                        loaded[pkg] = runCatching {
                            pm.getPackageInfo(pkg, 0).firstInstallTime
                        }.getOrDefault(0L)
                    }
                    synchronized(cacheLock) {
                        installTimeCache.putAll(loaded)
                    }
                }

                rawSnapshot.mapNotNull { info ->
                    val component = info.componentName ?: return@mapNotNull null
                    val key = info.toComponentKey().toString()
                    val label = (info.title?.toString()?.trim()).takeUnless { it.isNullOrEmpty() }
                        ?: component.packageName
                    val section = computeSectionKey(label)
                    val bitmap = resolveIconBitmap(info, key)
                    val monoBitmap = resolveMonochromeGlyph(component, key)
                    val installTime = synchronized(cacheLock) { installTimeCache[component.packageName] ?: 0L }

                    WinChairAppEntry(
                        componentKey = key,
                        packageName = component.packageName,
                        className = component.className,
                        label = label,
                        sectionKey = section,
                        iconBitmap = bitmap,
                        monoIconBitmap = monoBitmap,
                        firstInstallTime = installTime,
                        isHidden = key in hidden,
                        isWorkProfile = info.user != myUser,
                        itemInfoRef = info,
                    )
                }.sortedWith(
                    compareBy<WinChairAppEntry>(
                        { if (it.sectionKey == "#") 0 else 1 },
                        { it.sectionKey },
                        { it.label.lowercase(Locale.getDefault()) },
                    ),
                )
            }

            if (entries != _apps.value) {
                _apps.value = entries
            }

            // Seed Start layout once Lawnchair's AllAppsStore emits real apps.
            WinChairStore.getInstance(launcher).seedDefaultTilesIfNeeded(entries)
        }
    }

    fun launchApp(entry: WinChairAppEntry) {
        val intent = entry.itemInfoRef?.intent ?: Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            component = ComponentName(entry.packageName, entry.className)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
        }
        runCatching {
            launcher.startActivitySafely(null, intent, entry.itemInfoRef)
            WinChairStore.getInstance(launcher).recordLaunch(entry.componentKey)
        }.onFailure {
            runCatching {
                launcher.packageManager.getLaunchIntentForPackage(entry.packageName)?.let { fallback ->
                    fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    launcher.startActivity(fallback)
                    WinChairStore.getInstance(launcher).recordLaunch(entry.componentKey)
                }
            }
        }
    }

    fun launchPackage(packageName: String) {
        val match = _apps.value.firstOrNull { it.packageName == packageName && !it.isWorkProfile }
            ?: _apps.value.firstOrNull { it.packageName == packageName }
        if (match != null) {
            launchApp(match)
            return
        }
        runCatching {
            launcher.packageManager.getLaunchIntentForPackage(packageName)?.let { intent ->
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                launcher.startActivity(intent)
            }
        }
    }

    fun openAppInfo(entry: WinChairAppEntry) {
        runCatching {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = "package:${entry.packageName}".toUri()
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            launcher.startActivity(intent)
        }
    }

    fun uninstallApp(entry: WinChairAppEntry) {
        runCatching {
            val intent = Intent(Intent.ACTION_DELETE).apply {
                data = "package:${entry.packageName}".toUri()
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            launcher.startActivity(intent)
        }
    }

    fun toggleHidden(entry: WinChairAppEntry) {
        scope.launch {
            val current = runCatching { prefs2.hiddenApps.get().first() }.getOrDefault(emptySet()).toMutableSet()
            if (entry.componentKey in current) {
                current.remove(entry.componentKey)
            } else {
                current.add(entry.componentKey)
            }
            prefs2.hiddenApps.set(current)
        }
    }

    private fun resolveIconBitmap(info: AppInfo, key: String): Bitmap? {
        val isLowRes = info.bitmap === BitmapInfo.LOW_RES_INFO || info.bitmap.icon.width <= 1
        if (!isLowRes) {
            synchronized(cacheLock) { iconCache.get(key) }?.let { return it }
        }
        val bmp = runCatching {
            val drawable = info.newIcon(launcher)
            val width = drawable.intrinsicWidth.takeIf { it > 0 } ?: 144
            val height = drawable.intrinsicHeight.takeIf { it > 0 } ?: 144
            val targetW = width.coerceIn(64, 192)
            val targetH = height.coerceIn(64, 192)
            val out = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            drawable.setBounds(0, 0, targetW, targetH)
            drawable.draw(canvas)
            out
        }.getOrElse {
            runCatching {
                val pkgName = info.componentName?.packageName ?: return@runCatching null
                val fallbackDrawable = launcher.packageManager.getApplicationIcon(pkgName)
                val out = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(out)
                fallbackDrawable.setBounds(0, 0, 128, 128)
                fallbackDrawable.draw(canvas)
                out
            }.getOrNull()
        }
        if (bmp != null && !isLowRes) {
            synchronized(cacheLock) { iconCache.put(key, bmp) }
        }
        return bmp
    }

    /**
     * Extracts Android 13+ AdaptiveIconDrawable.monochrome and renders it crisp pure white,
     * cropped past the ~20% adaptive safe-zone padding so Metro/Fluent tiles show bold silhouettes.
     */
    private fun resolveMonochromeGlyph(component: ComponentName, key: String): Bitmap? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
        synchronized(cacheLock) {
            monoCache.get(key)?.let { return it }
            if (key in monoChecked) return null
            monoChecked.add(key)
        }

        val bmp = runCatching {
            val pm = launcher.packageManager
            val raw = runCatching { pm.getActivityIcon(component) }.getOrNull()
                ?: pm.getApplicationIcon(component.packageName)
            val adaptive = raw as? AdaptiveIconDrawable ?: return@runCatching null
            val mono = adaptive.monochrome?.mutate() ?: return@runCatching null
            val size = 192
            val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            // Expand bounds past AdaptiveIconDrawable's outer safe-zone padding so glyph fills cleanly.
            val bleed = (size * 0.24f).toInt()
            mono.colorFilter = PorterDuffColorFilter(AndroidColor.WHITE, PorterDuff.Mode.SRC_IN)
            mono.setBounds(-bleed, -bleed, size + bleed, size + bleed)
            mono.draw(canvas)
            out
        }.getOrNull()

        if (bmp != null) {
            synchronized(cacheLock) { monoCache.put(key, bmp) }
        }
        return bmp
    }

    private fun summarizeNotifications(sbns: List<StatusBarNotification>): Map<String, PackageNotificationSummary> {
        if (sbns.isEmpty()) return emptyMap()
        val grouped = mutableMapOf<String, MutableList<StatusBarNotification>>()
        for (sbn in sbns) {
            val n = sbn.notification ?: continue
            if ((n.flags and Notification.FLAG_GROUP_SUMMARY) != 0) continue
            if ((n.flags and Notification.FLAG_ONGOING_EVENT) != 0) continue
            if (sbn.packageName == launcher.packageName) continue
            grouped.getOrPut(sbn.packageName) { mutableListOf() }.add(sbn)
        }
        return grouped.mapValues { (pkg, items) ->
            val latest = items.maxByOrNull { it.postTime }
            val extras = latest?.notification?.extras
            val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim()?.takeIf { it.isNotEmpty() }
            val text = (extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)
                ?: extras?.getCharSequence(Notification.EXTRA_TEXT))
                ?.toString()?.trim()?.takeIf { it.isNotEmpty() }
            val totalCount = items.sumOf { sbn ->
                val num = sbn.notification.number
                if (num > 0) num else 1
            }.coerceAtLeast(items.size)
            PackageNotificationSummary(
                packageName = pkg,
                count = totalCount,
                latestTitle = title,
                latestText = text,
                latestPostTime = latest?.postTime ?: 0L,
            )
        }
    }

    companion object {
        fun computeSectionKey(label: String): String {
            val first = label.trim().firstOrNull() ?: return "#"
            val upper = first.uppercaseChar()
            return if (upper in 'A'..'Z') upper.toString() else "#"
        }

        fun isNotificationListenerEnabled(context: Context): Boolean {
            val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
                ?: return false
            val pkg = context.packageName
            return flat.split(':').any { entry ->
                ComponentName.unflattenFromString(entry)?.packageName == pkg
            }
        }

        fun openNotificationListenerSettings(context: Context) {
            runCatching {
                val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }
        }
    }
}
