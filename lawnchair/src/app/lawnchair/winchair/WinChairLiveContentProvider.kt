package app.lawnchair.winchair

import android.Manifest
import android.app.Notification
import android.content.ComponentName
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.CalendarContract
import android.provider.ContactsContract
import android.provider.MediaStore
import android.service.notification.StatusBarNotification
import android.text.format.DateFormat
import android.util.Size
import android.view.KeyEvent
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import app.lawnchair.NotificationManager
import com.android.launcher3.notification.NotificationListener
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Loads real on-device content for WinChair Live Tiles:
 * - Recent photos from MediaStore (READ_MEDIA_IMAGES / READ_MEDIA_VISUAL_USER_SELECTED)
 * - Starred/recent contacts & avatars from ContactsContract (READ_CONTACTS)
 * - Upcoming calendar events from CalendarContract (READ_CALENDAR)
 * - Real-time Now Playing & per-app media sessions via MediaSessionManager + NotificationListener fallback
 * - Persistent last-played metadata cache + Play/Pause/Prev/Next transport controls
 * - Live Flashlight torch state via CameraManager.TorchCallback
 */
class WinChairLiveContentProvider(
    private val context: Context,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val notificationManager = NotificationManager.INSTANCE.get(context)
    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
    private val mediaSessionManager = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val listenerComponent = ComponentName(context, NotificationListener::class.java)
    private val mediaCachePrefs = context.applicationContext.getSharedPreferences(MEDIA_CACHE_PREFS, Context.MODE_PRIVATE)

    private val _snapshot = MutableStateFlow(
        LiveContentSnapshot(
            hasPhotosPermission = hasPhotosPermission(context),
            hasContactsPermission = hasContactsPermission(context),
            hasCalendarPermission = hasCalendarPermission(context),
        ),
    )
    val snapshot: StateFlow<LiveContentSnapshot> = _snapshot.asStateFlow()

    private val _hasNotificationAccess = MutableStateFlow(WinChairAppsRepository.isNotificationListenerEnabled(context))
    val hasNotificationAccess: StateFlow<Boolean> = _hasNotificationAccess.asStateFlow()

    private val _media = MutableStateFlow<LiveMediaInfo?>(null)
    val media: StateFlow<LiveMediaInfo?> = _media.asStateFlow()

    private val _mediaByPackage = MutableStateFlow<Map<String, LiveMediaInfo>>(emptyMap())
    val mediaByPackage: StateFlow<Map<String, LiveMediaInfo>> = _mediaByPackage.asStateFlow()

    private val _torchEnabled = MutableStateFlow(false)
    val torchEnabled: StateFlow<Boolean> = _torchEnabled.asStateFlow()

    private var torchCameraId: String? = null
    private var lastRefreshMs = 0L
    private var sessionsListenerRegistered = false
    private var lastPhotosSig: String? = null
    private var lastContactsSig: String? = null
    private var lastEventsSig: String? = null
    private val albumArtCache = mutableMapOf<String, Pair<String, Bitmap?>>()

    private val activeControllers = mutableMapOf<String, MediaController>()
    private val controllerCallbacks = mutableMapOf<String, MediaController.Callback>()
    private var sessionMediaMap = mutableMapOf<String, LiveMediaInfo>()
    private var notifMediaMap = mutableMapOf<String, LiveMediaInfo>()
    private val lastPlayedMap = mutableMapOf<String, LiveMediaInfo>()

    private val activeSessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        syncActiveControllers(controllers ?: emptyList())
    }

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == torchCameraId && _torchEnabled.value != enabled) {
                _torchEnabled.value = enabled
            }
        }
    }

    fun start() {
        loadLastPlayedCache()
        publishMergedMedia()

        torchCameraId = findTorchCameraId()
        runCatching {
            cameraManager?.registerTorchCallback(torchCallback, mainHandler)
        }

        ensureMediaSessionListener()

        scope.launch {
            notificationManager.notifications.collectLatest { sbns ->
                val map = withContext(Dispatchers.Default) {
                    extractMediaByPackage(context, sbns)
                }
                if (!mediaMapsMeaningfullyEqual(notifMediaMap, map)) {
                    notifMediaMap = map.toMutableMap()
                    map.values.forEach { recordLastPlayed(it) }
                    publishMergedMedia()
                }
            }
        }

        refreshAll(force = true)
    }

    fun stop() {
        runCatching { cameraManager?.unregisterTorchCallback(torchCallback) }
        if (sessionsListenerRegistered) {
            runCatching { mediaSessionManager?.removeOnActiveSessionsChangedListener(activeSessionsListener) }
            sessionsListenerRegistered = false
        }
        clearControllers()
        albumArtCache.clear()
        scope.cancel()
    }

    fun refreshAll(force: Boolean = false) {
        val now = System.currentTimeMillis()
        val notifAccess = WinChairAppsRepository.isNotificationListenerEnabled(context)
        if (_hasNotificationAccess.value != notifAccess) {
            _hasNotificationAccess.value = notifAccess
        }
        if (notifAccess) {
            ensureMediaSessionListener()
            if (force || now - lastRefreshMs >= 30_000L) {
                runCatching { notificationManager.onNotificationFullRefresh() }
            }
        } else if (sessionsListenerRegistered) {
            runCatching { mediaSessionManager?.removeOnActiveSessionsChangedListener(activeSessionsListener) }
            sessionsListenerRegistered = false
            clearControllers()
            sessionMediaMap.clear()
            publishMergedMedia()
        }

        if (!force && now - lastRefreshMs < 20_000L) return
        lastRefreshMs = now

        scope.launch {
            val hasPhotos = hasPhotosPermission(context)
            val hasContacts = hasContactsPermission(context)
            val hasCalendar = hasCalendarPermission(context)
            val current = _snapshot.value

            val nextSnapshot = withContext(Dispatchers.IO) {
                val photos = if (hasPhotos) {
                    val sig = computePhotosSignature(context, maxCount = 12)
                    if (!force && sig != null && sig == lastPhotosSig && current.photos.isNotEmpty()) {
                        current.photos
                    } else {
                        lastPhotosSig = sig
                        loadRecentPhotos(context, maxCount = 12)
                    }
                } else {
                    lastPhotosSig = null
                    emptyList()
                }

                val contacts = if (hasContacts) {
                    val sig = computeContactsSignature(context, maxScan = 80)
                    if (!force && sig != null && sig == lastContactsSig && current.contacts.isNotEmpty()) {
                        current.contacts
                    } else {
                        lastContactsSig = sig
                        loadPeopleContacts(context, maxCount = 12)
                    }
                } else {
                    lastContactsSig = null
                    emptyList()
                }

                val events = if (hasCalendar) {
                    val sig = computeEventsSignature(context, maxCount = 6)
                    if (!force && sig != null && sig == lastEventsSig && current.events.isNotEmpty()) {
                        current.events
                    } else {
                        lastEventsSig = sig
                        loadUpcomingEvents(context, maxCount = 6)
                    }
                } else {
                    lastEventsSig = null
                    emptyList()
                }

                LiveContentSnapshot(
                    photos = photos,
                    contacts = contacts,
                    events = events,
                    hasPhotosPermission = hasPhotos,
                    hasContactsPermission = hasContacts,
                    hasCalendarPermission = hasCalendar,
                )
            }
            if (nextSnapshot != current) {
                _snapshot.value = nextSnapshot
            }
        }
    }

    fun togglePlayPause(packageName: String? = null) {
        val controller = findController(packageName)
        if (controller != null) {
            val state = controller.playbackState?.state
            val handled = runCatching {
                if (state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING) {
                    controller.transportControls.pause()
                } else {
                    controller.transportControls.play()
                }
            }.isSuccess
            if (handled) return
        }
        dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
    }

    fun skipToNext(packageName: String? = null) {
        val controller = findController(packageName)
        if (controller != null && runCatching { controller.transportControls.skipToNext() }.isSuccess) {
            return
        }
        dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
    }

    fun skipToPrevious(packageName: String? = null) {
        val controller = findController(packageName)
        if (controller != null && runCatching { controller.transportControls.skipToPrevious() }.isSuccess) {
            return
        }
        dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
    }

    private fun findController(packageName: String?): MediaController? {
        if (!packageName.isNullOrBlank()) {
            activeControllers[packageName]?.let { return it }
        }
        val activePkg = _media.value?.packageName
        if (!activePkg.isNullOrBlank()) {
            activeControllers[activePkg]?.let { return it }
        }
        return activeControllers.values.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_PLAYING
        } ?: activeControllers.values.firstOrNull()
    }

    private fun dispatchMediaKey(keyCode: Int) {
        val am = audioManager ?: return
        val now = SystemClock.uptimeMillis()
        runCatching {
            am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
            am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0))
        }
    }

    private fun ensureMediaSessionListener() {
        val msm = mediaSessionManager ?: return
        if (!WinChairAppsRepository.isNotificationListenerEnabled(context)) return
        if (!sessionsListenerRegistered) {
            val registered = runCatching {
                msm.addOnActiveSessionsChangedListener(activeSessionsListener, listenerComponent, mainHandler)
            }.isSuccess
            sessionsListenerRegistered = registered
        }
        val active = runCatching { msm.getActiveSessions(listenerComponent) }.getOrNull() ?: return
        syncActiveControllers(active)
    }

    private fun syncActiveControllers(controllers: List<MediaController>) {
        val nextPackages = controllers.map { it.packageName }.toSet()
        // Unregister callbacks for destroyed/removed sessions
        val toRemove = activeControllers.keys.filter { it !in nextPackages }
        for (pkg in toRemove) {
            val oldCtrl = activeControllers.remove(pkg)
            val oldCb = controllerCallbacks.remove(pkg)
            if (oldCtrl != null && oldCb != null) {
                runCatching { oldCtrl.unregisterCallback(oldCb) }
            }
            sessionMediaMap.remove(pkg)
        }

        // Register callbacks & extract fresh metadata for active controllers
        for (ctrl in controllers) {
            val pkg = ctrl.packageName ?: continue
            val existing = activeControllers[pkg]
            if (existing?.sessionToken != ctrl.sessionToken) {
                controllerCallbacks.remove(pkg)?.let { cb ->
                    runCatching { existing?.unregisterCallback(cb) }
                }
                val callback = object : MediaController.Callback() {
                    override fun onMetadataChanged(metadata: MediaMetadata?) {
                        updateFromController(ctrl)
                    }

                    override fun onPlaybackStateChanged(state: PlaybackState?) {
                        updateFromController(ctrl)
                    }

                    override fun onSessionDestroyed() {
                        activeControllers.remove(pkg)
                        controllerCallbacks.remove(pkg)
                        sessionMediaMap.remove(pkg)
                        publishMergedMedia()
                    }
                }
                runCatching { ctrl.registerCallback(callback, mainHandler) }
                activeControllers[pkg] = ctrl
                controllerCallbacks[pkg] = callback
            }
            updateFromController(ctrl)
        }
        publishMergedMedia()
    }

    private fun updateFromController(controller: MediaController) {
        val pkg = controller.packageName ?: return
        val meta = runCatching { controller.metadata }.getOrNull()
        val trackTitle = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)?.trim().orEmpty()
        val trackArtist = (meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST))?.trim().orEmpty()
        val trackKey = "$trackTitle|$trackArtist"
        val cachedEntry = albumArtCache[pkg]
        val hasCachedArtForTrack = cachedEntry != null && cachedEntry.first == trackKey
        val cachedArt = if (hasCachedArtForTrack) cachedEntry?.second else lastPlayedMap[pkg]?.albumArt

        if (hasCachedArtForTrack) {
            // Fast path: playback state/position changed on the same track — skip Binder bitmap extraction!
            val info = extractFromController(
                packageName = pkg,
                controller = controller,
                fallbackArt = cachedArt,
                skipBitmapExtraction = true,
            )
            if (info != null) {
                val prev = sessionMediaMap[pkg]
                if (prev == null || !mediaInfoMeaningfullyEqual(prev, info)) {
                    sessionMediaMap[pkg] = info
                    recordLastPlayed(info)
                    publishMergedMedia()
                }
            } else if (sessionMediaMap.remove(pkg) != null) {
                publishMergedMedia()
            }
            return
        }

        scope.launch {
            val info = withContext(Dispatchers.Default) {
                extractFromController(
                    packageName = pkg,
                    controller = controller,
                    fallbackArt = lastPlayedMap[pkg]?.albumArt,
                    skipBitmapExtraction = false,
                )
            }
            val expectedToken = controller.sessionToken
            if (activeControllers[pkg]?.sessionToken != expectedToken) return@launch
            if (info != null) {
                albumArtCache[pkg] = trackKey to info.albumArt
                if (albumArtCache.size > 10) {
                    albumArtCache.keys.firstOrNull { it != pkg }?.let { albumArtCache.remove(it) }
                }
                sessionMediaMap[pkg] = info
                recordLastPlayed(info)
            } else {
                sessionMediaMap.remove(pkg)
            }
            publishMergedMedia()
        }
    }

    private fun clearControllers() {
        for ((pkg, ctrl) in activeControllers) {
            controllerCallbacks[pkg]?.let { cb ->
                runCatching { ctrl.unregisterCallback(cb) }
            }
        }
        activeControllers.clear()
        controllerCallbacks.clear()
    }

    private fun recordLastPlayed(info: LiveMediaInfo) {
        if (info.title.isBlank()) return
        val prev = lastPlayedMap[info.packageName]
        val changed = prev == null ||
            prev.title != info.title ||
            prev.artist != info.artist ||
            prev.album != info.album ||
            prev.durationMs != info.durationMs
        val cached = info.copy(
            albumArt = info.albumArt ?: prev?.albumArt,
            isPlaying = false,
            isLastPlayed = true,
            updatedAtMs = if (changed) System.currentTimeMillis() else prev.updatedAtMs,
        )
        lastPlayedMap[info.packageName] = cached
        if (lastPlayedMap.size > 8) {
            val oldest = lastPlayedMap.entries.minByOrNull { it.value.updatedAtMs }?.key
            if (oldest != null) lastPlayedMap.remove(oldest)
        }
        if (changed) {
            val snapshotList = lastPlayedMap.values
                .sortedByDescending { it.updatedAtMs }
                .take(6)
            scope.launch(Dispatchers.IO) {
                persistLastPlayedCache(snapshotList)
            }
        }
    }

    private fun publishMergedMedia() {
        val merged = mutableMapOf<String, LiveMediaInfo>()
        // Layer 1: last played (lowest priority)
        for ((pkg, info) in lastPlayedMap) {
            merged[pkg] = info
        }
        // Layer 2: notification fallback (preserves cached album art if notif omits it)
        for ((pkg, info) in notifMediaMap) {
            val art = info.albumArt ?: merged[pkg]?.albumArt
            merged[pkg] = info.copy(albumArt = art, isLastPlayed = false)
        }
        // Layer 3: live MediaSessionManager controllers (highest priority)
        for ((pkg, info) in sessionMediaMap) {
            val art = info.albumArt ?: merged[pkg]?.albumArt
            merged[pkg] = info.copy(albumArt = art, isLastPlayed = false)
        }

        if (!mediaMapsMeaningfullyEqual(_mediaByPackage.value, merged)) {
            _mediaByPackage.value = merged
        }
        val nextPrimary = merged.values.sortedWith(
            compareByDescending<LiveMediaInfo> { it.isPlaying }
                .thenByDescending { !it.isLastPlayed }
                .thenByDescending { it.updatedAtMs },
        ).firstOrNull()
        val prevPrimary = _media.value
        val primaryChanged = (prevPrimary == null) != (nextPrimary == null) ||
            (prevPrimary != null && nextPrimary != null && !mediaInfoMeaningfullyEqual(prevPrimary, nextPrimary))
        if (primaryChanged) {
            _media.value = nextPrimary
        }
    }

    private fun mediaInfoMeaningfullyEqual(a: LiveMediaInfo, b: LiveMediaInfo): Boolean =
        a.packageName == b.packageName &&
            a.title == b.title &&
            a.artist == b.artist &&
            a.album == b.album &&
            a.isPlaying == b.isPlaying &&
            a.isLastPlayed == b.isLastPlayed &&
            a.durationMs == b.durationMs &&
            a.albumArt === b.albumArt &&
            a.canSkipNext == b.canSkipNext &&
            a.canSkipPrev == b.canSkipPrev &&
            kotlin.math.abs(a.positionMs - b.positionMs) < 2_500L

    private fun mediaMapsMeaningfullyEqual(
        a: Map<String, LiveMediaInfo>,
        b: Map<String, LiveMediaInfo>,
    ): Boolean {
        if (a.size != b.size) return false
        for ((pkg, infoA) in a) {
            val infoB = b[pkg] ?: return false
            if (!mediaInfoMeaningfullyEqual(infoA, infoB)) return false
        }
        return true
    }

    private fun loadLastPlayedCache() {
        val raw = mediaCachePrefs.getString(KEY_LAST_PLAYED, null) ?: return
        runCatching {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val pkg = obj.optString("packageName")
                val title = obj.optString("title")
                if (pkg.isBlank() || title.isBlank()) continue
                lastPlayedMap[pkg] = LiveMediaInfo(
                    packageName = pkg,
                    title = title,
                    artist = obj.optString("artist").takeIf { it.isNotBlank() },
                    album = obj.optString("album").takeIf { it.isNotBlank() },
                    albumArt = null,
                    isPlaying = false,
                    positionMs = obj.optLong("positionMs", 0L),
                    durationMs = obj.optLong("durationMs", 0L),
                    updatedAtMs = obj.optLong("updatedAtMs", 0L),
                    isLastPlayed = true,
                )
            }
        }
    }

    private fun persistLastPlayedCache(items: List<LiveMediaInfo>) {
        runCatching {
            val arr = JSONArray()
            items.forEach { info ->
                arr.put(
                    JSONObject().apply {
                        put("packageName", info.packageName)
                        put("title", info.title)
                        put("artist", info.artist ?: "")
                        put("album", info.album ?: "")
                        put("positionMs", info.positionMs)
                        put("durationMs", info.durationMs)
                        put("updatedAtMs", info.updatedAtMs)
                    },
                )
            }
            mediaCachePrefs.edit { putString(KEY_LAST_PLAYED, arr.toString()) }
        }
    }

    fun toggleFlashlight(): Boolean {
        val camId = torchCameraId ?: findTorchCameraId().also { torchCameraId = it } ?: return false
        val next = !_torchEnabled.value
        val ok = runCatching {
            cameraManager?.setTorchMode(camId, next)
        }.isSuccess
        if (ok) {
            _torchEnabled.value = next
        }
        return ok
    }

    private fun findTorchCameraId(): String? {
        val cm = cameraManager ?: return null
        return runCatching {
            cm.cameraIdList.firstOrNull { id ->
                val chars = cm.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val isBack = chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
                hasFlash && isBack
            } ?: cm.cameraIdList.firstOrNull { id ->
                cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        }.getOrNull()
    }

    companion object {
        private val PEOPLE_COLORS = longArrayOf(
            0xFF0078D4L,
            0xFF008A8CL,
            0xFF008A00L,
            0xFFD13438L,
            0xFF7B2CBFL,
            0xFFE85D04L,
            0xFFD80073L,
            0xFF0050EFL,
            0xFF546E7AL,
        )

        fun photosPermissions(): Array<String> = when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> arrayOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
            )
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> arrayOf(
                Manifest.permission.READ_MEDIA_IMAGES,
            )
            else -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }

        fun hasPhotosPermission(context: Context): Boolean = when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> {
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_IMAGES) ==
                    PackageManager.PERMISSION_GRANTED ||
                    ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) ==
                    PackageManager.PERMISSION_GRANTED
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_IMAGES) ==
                    PackageManager.PERMISSION_GRANTED
            }
            else -> {
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) ==
                    PackageManager.PERMISSION_GRANTED
            }
        }

        fun hasContactsPermission(context: Context): Boolean =
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
                PackageManager.PERMISSION_GRANTED

        fun hasCalendarPermission(context: Context): Boolean =
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) ==
                PackageManager.PERMISSION_GRANTED

        private fun computePhotosSignature(context: Context, maxCount: Int): String? = runCatching {
            val sb = StringBuilder()
            context.contentResolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                arrayOf(MediaStore.Images.Media._ID, MediaStore.Images.Media.DATE_MODIFIED),
                null,
                null,
                "${MediaStore.Images.Media.DATE_MODIFIED} DESC",
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                val modCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_MODIFIED)
                var count = 0
                while (cursor.moveToNext() && count < maxCount) {
                    sb.append(cursor.getLong(idCol)).append(':').append(cursor.getLong(modCol)).append(',')
                    count++
                }
            }
            sb.toString()
        }.getOrNull()

        private fun computeContactsSignature(context: Context, maxScan: Int): String? = runCatching {
            val sb = StringBuilder()
            context.contentResolver.query(
                ContactsContract.Contacts.CONTENT_URI,
                arrayOf(
                    ContactsContract.Contacts._ID,
                    ContactsContract.Contacts.PHOTO_URI,
                    ContactsContract.Contacts.STARRED,
                ),
                null,
                null,
                "${ContactsContract.Contacts.STARRED} DESC, ${ContactsContract.Contacts.DISPLAY_NAME_PRIMARY} ASC",
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(ContactsContract.Contacts._ID)
                val photoCol = cursor.getColumnIndexOrThrow(ContactsContract.Contacts.PHOTO_URI)
                val starCol = cursor.getColumnIndexOrThrow(ContactsContract.Contacts.STARRED)
                var count = 0
                while (cursor.moveToNext() && count < maxScan) {
                    sb.append(cursor.getLong(idCol))
                        .append(':')
                        .append(cursor.getInt(starCol))
                        .append(':')
                        .append(cursor.getString(photoCol)?.hashCode() ?: 0)
                        .append(',')
                    count++
                }
            }
            sb.toString()
        }.getOrNull()

        private fun computeEventsSignature(context: Context, maxCount: Int): String? = runCatching {
            val now = System.currentTimeMillis()
            val end = now + 14L * 24L * 60L * 60L * 1000L
            val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
            ContentUris.appendId(builder, now)
            ContentUris.appendId(builder, end)
            val sb = StringBuilder()
            // Bucket by minute so identical events don't bust cache every second while staying accurate.
            sb.append(now / 60_000L).append('|')
            context.contentResolver.query(
                builder.build(),
                arrayOf(
                    CalendarContract.Instances.EVENT_ID,
                    CalendarContract.Instances.BEGIN,
                    CalendarContract.Instances.TITLE,
                ),
                "(${CalendarContract.Instances.SELF_ATTENDEE_STATUS} IS NULL OR ${CalendarContract.Instances.SELF_ATTENDEE_STATUS} != ?)",
                arrayOf(CalendarContract.Attendees.ATTENDEE_STATUS_DECLINED.toString()),
                "${CalendarContract.Instances.BEGIN} ASC",
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(CalendarContract.Instances.EVENT_ID)
                val beginCol = cursor.getColumnIndexOrThrow(CalendarContract.Instances.BEGIN)
                val titleCol = cursor.getColumnIndexOrThrow(CalendarContract.Instances.TITLE)
                var count = 0
                while (cursor.moveToNext() && count < maxCount) {
                    sb.append(cursor.getLong(idCol))
                        .append(':')
                        .append(cursor.getLong(beginCol))
                        .append(':')
                        .append(cursor.getString(titleCol)?.hashCode() ?: 0)
                        .append(',')
                    count++
                }
            }
            sb.toString()
        }.getOrNull()

        private fun loadRecentPhotos(context: Context, maxCount: Int): List<LivePhotoItem> {
            val result = mutableListOf<LivePhotoItem>()
            val cr = context.contentResolver
            val projection = arrayOf(
                MediaStore.Images.Media._ID,
                MediaStore.Images.Media.DATE_MODIFIED,
            )
            val sortOrder = "${MediaStore.Images.Media.DATE_MODIFIED} DESC"
            runCatching {
                cr.query(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    projection,
                    null,
                    null,
                    sortOrder,
                )?.use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                    while (cursor.moveToNext() && result.size < maxCount) {
                        val id = cursor.getLong(idCol)
                        val uri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id)
                        val thumb = runCatching {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                cr.loadThumbnail(uri, Size(512, 512), null)
                            } else {
                                decodeSampledBitmap(context, uri, 512)
                            }
                        }.getOrNull() ?: continue
                        result += LivePhotoItem(id = id, uriString = uri.toString(), thumbnail = thumb)
                    }
                }
            }
            return result
        }

        private fun decodeSampledBitmap(context: Context, uri: android.net.Uri, maxPx: Int): Bitmap? {
            val cr = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            var sample = 1
            while (bounds.outWidth / sample > maxPx * 2 || bounds.outHeight / sample > maxPx * 2) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            return cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
        }

        private fun loadPeopleContacts(context: Context, maxCount: Int): List<LiveContactItem> {
            val result = mutableListOf<LiveContactItem>()
            val cr = context.contentResolver
            val projection = arrayOf(
                ContactsContract.Contacts._ID,
                ContactsContract.Contacts.DISPLAY_NAME_PRIMARY,
                ContactsContract.Contacts.LOOKUP_KEY,
                ContactsContract.Contacts.PHOTO_URI,
                ContactsContract.Contacts.STARRED,
            )
            // Prioritize starred contacts first, then alphabetical.
            val sortOrder = "${ContactsContract.Contacts.STARRED} DESC, ${ContactsContract.Contacts.DISPLAY_NAME_PRIMARY} ASC"
            val candidates = mutableListOf<LiveContactItem>()
            runCatching {
                cr.query(
                    ContactsContract.Contacts.CONTENT_URI,
                    projection,
                    null,
                    null,
                    sortOrder,
                )?.use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow(ContactsContract.Contacts._ID)
                    val nameCol = cursor.getColumnIndexOrThrow(ContactsContract.Contacts.DISPLAY_NAME_PRIMARY)
                    val lookupCol = cursor.getColumnIndexOrThrow(ContactsContract.Contacts.LOOKUP_KEY)
                    val photoCol = cursor.getColumnIndexOrThrow(ContactsContract.Contacts.PHOTO_URI)
                    var scanned = 0
                    while (cursor.moveToNext() && scanned < 80) {
                        scanned++
                        val id = cursor.getLong(idCol)
                        val name = cursor.getString(nameCol)?.trim().takeUnless { it.isNullOrEmpty() } ?: continue
                        val lookupKey = cursor.getString(lookupCol)
                        val photoUriStr = cursor.getString(photoCol)
                        val photo = if (!photoUriStr.isNullOrEmpty()) {
                            runCatching {
                                val contactUri = ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, id)
                                ContactsContract.Contacts.openContactPhotoInputStream(cr, contactUri, false)?.use { stream ->
                                    BitmapFactory.decodeStream(stream)
                                }
                            }.getOrNull()
                        } else {
                            null
                        }
                        val lookupUri = if (!lookupKey.isNullOrEmpty()) {
                            ContactsContract.Contacts.getLookupUri(id, lookupKey)?.toString()
                        } else {
                            null
                        }
                        val color = PEOPLE_COLORS[(kotlin.math.abs(name.hashCode()) % PEOPLE_COLORS.size)]
                        candidates += LiveContactItem(
                            id = id,
                            displayName = name,
                            initials = buildInitials(name),
                            colorArgb = color,
                            photoBitmap = photo,
                            lookupUri = lookupUri,
                        )
                    }
                }
            }
            // Prefer contacts with photos so the People Hub mosaic looks vibrant immediately.
            val withPhotos = candidates.filter { it.photoBitmap != null }
            val withoutPhotos = candidates.filter { it.photoBitmap == null }
            result.addAll((withPhotos + withoutPhotos).take(maxCount))
            return result
        }

        private fun buildInitials(name: String): String {
            val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
            return when {
                parts.size >= 2 -> "${parts[0].first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
                parts.isNotEmpty() -> parts[0].take(2).uppercase(Locale.getDefault())
                else -> "?"
            }
        }

        private fun loadUpcomingEvents(context: Context, maxCount: Int): List<LiveCalendarEvent> {
            val result = mutableListOf<LiveCalendarEvent>()
            val cr = context.contentResolver
            val now = System.currentTimeMillis()
            val end = now + 14L * 24L * 60L * 60L * 1000L
            val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
            ContentUris.appendId(builder, now)
            ContentUris.appendId(builder, end)

            val projection = arrayOf(
                CalendarContract.Instances.EVENT_ID,
                CalendarContract.Instances.TITLE,
                CalendarContract.Instances.BEGIN,
                CalendarContract.Instances.ALL_DAY,
                CalendarContract.Instances.DISPLAY_COLOR,
            )
            val is24Hour = DateFormat.is24HourFormat(context)
            val locale = Locale.getDefault()
            val timeFmt = SimpleDateFormat(if (is24Hour) "HH:mm" else "h:mm a", locale)
            val dayFmt = SimpleDateFormat("EEE", locale)

            val todayCal = Calendar.getInstance()
            val tomorrowCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1) }

            runCatching {
                cr.query(
                    builder.build(),
                    projection,
                    "(${CalendarContract.Instances.SELF_ATTENDEE_STATUS} IS NULL OR ${CalendarContract.Instances.SELF_ATTENDEE_STATUS} != ?)",
                    arrayOf(CalendarContract.Attendees.ATTENDEE_STATUS_DECLINED.toString()),
                    "${CalendarContract.Instances.BEGIN} ASC",
                )?.use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow(CalendarContract.Instances.EVENT_ID)
                    val titleCol = cursor.getColumnIndexOrThrow(CalendarContract.Instances.TITLE)
                    val beginCol = cursor.getColumnIndexOrThrow(CalendarContract.Instances.BEGIN)
                    val allDayCol = cursor.getColumnIndexOrThrow(CalendarContract.Instances.ALL_DAY)
                    val colorCol = cursor.getColumnIndexOrThrow(CalendarContract.Instances.DISPLAY_COLOR)

                    while (cursor.moveToNext() && result.size < maxCount) {
                        val id = cursor.getLong(idCol)
                        val title = cursor.getString(titleCol)?.trim().takeUnless { it.isNullOrEmpty() } ?: "Event"
                        val beginMs = cursor.getLong(beginCol)
                        val isAllDay = cursor.getInt(allDayCol) == 1
                        val colorInt = cursor.getInt(colorCol)
                        val colorArgb = if (colorInt != 0) (colorInt.toLong() or 0xFF000000L) else 0xFF0078D4L

                        val evCal = Calendar.getInstance().apply { timeInMillis = beginMs }
                        val dayPrefix = when {
                            isSameDay(evCal, todayCal) -> "Today"
                            isSameDay(evCal, tomorrowCal) -> "Tomorrow"
                            else -> dayFmt.format(Date(beginMs))
                        }
                        val timeLabel = if (isAllDay) "$dayPrefix · All day" else "$dayPrefix · ${timeFmt.format(Date(beginMs))}"
                        result += LiveCalendarEvent(
                            id = id,
                            title = title,
                            timeLabel = timeLabel,
                            colorArgb = colorArgb,
                            isAllDay = isAllDay,
                            beginTimeMs = beginMs,
                        )
                    }
                }
            }
            return result
        }

        private fun isSameDay(a: Calendar, b: Calendar): Boolean =
            a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
                a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)

        private const val MEDIA_CACHE_PREFS = "winchair_media_cache"
        private const val KEY_LAST_PLAYED = "last_played_json"

        private fun extractFromController(
            packageName: String,
            controller: MediaController,
            fallbackArt: Bitmap? = null,
            fallbackTitle: String? = null,
            fallbackArtist: String? = null,
            skipBitmapExtraction: Boolean = false,
        ): LiveMediaInfo? = runCatching {
            val meta = controller.metadata
            val pb = controller.playbackState
            val pbState = pb?.state
            val isPlaying = pbState == PlaybackState.STATE_PLAYING || pbState == PlaybackState.STATE_BUFFERING
            val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)
                ?.trim()?.takeIf { it.isNotEmpty() }
                ?: fallbackTitle?.trim()?.takeIf { it.isNotEmpty() }
                ?: return@runCatching null
            val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
                ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
                ?: fallbackArtist
            val album = meta?.getString(MediaMetadata.METADATA_KEY_ALBUM)
            val art = if (skipBitmapExtraction) {
                fallbackArt
            } else {
                val rawArt = meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                    ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ART)
                    ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
                    ?: fallbackArt
                rawArt?.let { scaleDownIfNeeded(it, 512) }
            }
            val durationMs = meta?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.coerceAtLeast(0L) ?: 0L
            val positionMs = pb?.position?.coerceAtLeast(0L) ?: 0L
            val actions = pb?.actions ?: 0L
            val canSkipNext = actions == 0L || (actions and PlaybackState.ACTION_SKIP_TO_NEXT) != 0L
            val canSkipPrev = actions == 0L || (actions and PlaybackState.ACTION_SKIP_TO_PREVIOUS) != 0L

            LiveMediaInfo(
                packageName = packageName,
                title = title,
                artist = artist?.trim()?.takeIf { it.isNotEmpty() },
                album = album?.trim()?.takeIf { it.isNotEmpty() },
                albumArt = art,
                isPlaying = isPlaying,
                positionMs = positionMs,
                durationMs = durationMs,
                updatedAtMs = System.currentTimeMillis(),
                isLastPlayed = false,
                canSkipNext = canSkipNext,
                canSkipPrev = canSkipPrev,
            )
        }.getOrNull()

        private fun extractMediaByPackage(
            context: Context,
            sbns: List<StatusBarNotification>,
        ): Map<String, LiveMediaInfo> {
            if (sbns.isEmpty()) return emptyMap()
            val result = mutableMapOf<String, LiveMediaInfo>()
            val sorted = sbns.sortedByDescending { it.postTime }
            for (sbn in sorted) {
                val pkg = sbn.packageName ?: continue
                if (pkg in result) continue
                val n = sbn.notification ?: continue
                val extras = n.extras ?: continue
                val token = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    extras.getParcelable(Notification.EXTRA_MEDIA_SESSION, MediaSession.Token::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    extras.getParcelable(Notification.EXTRA_MEDIA_SESSION) as? MediaSession.Token
                }

                if (token != null) {
                    val info = runCatching {
                        val controller = MediaController(context, token)
                        extractFromController(
                            packageName = pkg,
                            controller = controller,
                            fallbackArt = extractNotificationIconBitmap(context, n),
                            fallbackTitle = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString(),
                            fallbackArtist = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString(),
                        )
                    }.getOrNull()
                    if (info != null) {
                        result[pkg] = info
                        continue
                    }
                }

                val template = extras.getString(Notification.EXTRA_TEMPLATE) ?: ""
                val isMediaNotif = n.category == Notification.CATEGORY_TRANSPORT ||
                    template.contains("MediaStyle", ignoreCase = true)
                if (isMediaNotif) {
                    val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim()
                    if (!title.isNullOrEmpty()) {
                        val artist = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim()
                        val album = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()?.trim()
                        val art = extractNotificationIconBitmap(context, n)?.let { scaleDownIfNeeded(it, 512) }
                        result[pkg] = LiveMediaInfo(
                            packageName = pkg,
                            title = title,
                            artist = artist?.takeIf { it.isNotEmpty() },
                            album = album?.takeIf { it.isNotEmpty() },
                            albumArt = art,
                            isPlaying = true,
                            updatedAtMs = sbn.postTime,
                            isLastPlayed = false,
                        )
                    }
                }
            }
            return result
        }

        private fun scaleDownIfNeeded(bitmap: Bitmap, maxPx: Int): Bitmap {
            val maxDim = maxOf(bitmap.width, bitmap.height)
            if (maxDim <= maxPx || bitmap.width <= 0 || bitmap.height <= 0) return bitmap
            val scale = maxPx.toFloat() / maxDim.toFloat()
            val w = (bitmap.width * scale).toInt().coerceAtLeast(1)
            val h = (bitmap.height * scale).toInt().coerceAtLeast(1)
            return runCatching { Bitmap.createScaledBitmap(bitmap, w, h, true) }.getOrDefault(bitmap)
        }

        private fun extractNotificationIconBitmap(context: Context, n: Notification): Bitmap? {
            return runCatching {
                val icon = n.getLargeIcon() ?: return null
                val drawable = icon.loadDrawable(context) ?: return null
                if (drawable is BitmapDrawable && drawable.bitmap != null) {
                    drawable.bitmap
                } else {
                    val w = drawable.intrinsicWidth.coerceIn(64, 384)
                    val h = drawable.intrinsicHeight.coerceIn(64, 384)
                    val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                    val canvas = android.graphics.Canvas(out)
                    drawable.setBounds(0, 0, w, h)
                    drawable.draw(canvas)
                    out
                }
            }.getOrNull()
        }
    }
}
