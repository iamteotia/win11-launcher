package app.lawnchair.winchair

import android.Manifest
import android.app.Notification
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.CalendarContract
import android.provider.ContactsContract
import android.provider.MediaStore
import android.service.notification.StatusBarNotification
import android.text.format.DateFormat
import android.util.Size
import androidx.core.content.ContextCompat
import app.lawnchair.NotificationManager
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

/**
 * Loads real on-device content for WinChair Live Tiles on Dispatchers.IO:
 * - Recent photos from MediaStore (READ_MEDIA_IMAGES / READ_MEDIA_VISUAL_USER_SELECTED)
 * - Starred/recent contacts & avatars from ContactsContract (READ_CONTACTS)
 * - Upcoming calendar events from CalendarContract (READ_CALENDAR)
 * - Live Now Playing media metadata/album art from active NotificationListener sessions
 * - Live Flashlight torch state via CameraManager.TorchCallback
 */
class WinChairLiveContentProvider(
    private val context: Context,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val notificationManager = NotificationManager.INSTANCE.get(context)
    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager

    private val _snapshot = MutableStateFlow(
        LiveContentSnapshot(
            hasPhotosPermission = hasPhotosPermission(context),
            hasContactsPermission = hasContactsPermission(context),
            hasCalendarPermission = hasCalendarPermission(context),
        ),
    )
    val snapshot: StateFlow<LiveContentSnapshot> = _snapshot.asStateFlow()

    private val _media = MutableStateFlow<LiveMediaInfo?>(null)
    val media: StateFlow<LiveMediaInfo?> = _media.asStateFlow()

    private val _torchEnabled = MutableStateFlow(false)
    val torchEnabled: StateFlow<Boolean> = _torchEnabled.asStateFlow()

    private var torchCameraId: String? = null
    private var lastRefreshMs = 0L

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == torchCameraId) {
                _torchEnabled.value = enabled
            }
        }
    }

    fun start() {
        torchCameraId = findTorchCameraId()
        runCatching {
            cameraManager?.registerTorchCallback(torchCallback, Handler(Looper.getMainLooper()))
        }

        scope.launch {
            notificationManager.notifications.collectLatest { sbns ->
                val info = withContext(Dispatchers.Default) {
                    extractMediaInfo(context, sbns)
                }
                _media.value = info
            }
        }

        refreshAll(force = true)
    }

    fun stop() {
        runCatching { cameraManager?.unregisterTorchCallback(torchCallback) }
        scope.cancel()
    }

    fun refreshAll(force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!force && now - lastRefreshMs < 8_000L) return
        lastRefreshMs = now

        scope.launch {
            val hasPhotos = hasPhotosPermission(context)
            val hasContacts = hasContactsPermission(context)
            val hasCalendar = hasCalendarPermission(context)

            val nextSnapshot = withContext(Dispatchers.IO) {
                val photos = if (hasPhotos) loadRecentPhotos(context, maxCount = 12) else emptyList()
                val contacts = if (hasContacts) loadPeopleContacts(context, maxCount = 12) else emptyList()
                val events = if (hasCalendar) loadUpcomingEvents(context, maxCount = 6) else emptyList()
                LiveContentSnapshot(
                    photos = photos,
                    contacts = contacts,
                    events = events,
                    hasPhotosPermission = hasPhotos,
                    hasContactsPermission = hasContacts,
                    hasCalendarPermission = hasCalendar,
                )
            }
            _snapshot.value = nextSnapshot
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
                        )
                    }
                }
            }
            return result
        }

        private fun isSameDay(a: Calendar, b: Calendar): Boolean =
            a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
                a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)

        private fun extractMediaInfo(context: Context, sbns: List<StatusBarNotification>): LiveMediaInfo? {
            if (sbns.isEmpty()) return null
            val sorted = sbns.sortedByDescending { it.postTime }
            for (sbn in sorted) {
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
                        val meta = controller.metadata
                        val pbState = controller.playbackState?.state
                        val isPlaying = pbState == PlaybackState.STATE_PLAYING
                        val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)
                            ?: extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
                        if (title.isNullOrBlank()) return@runCatching null
                        val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
                            ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
                            ?: extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
                        val art = meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                            ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ART)
                            ?: extractNotificationIconBitmap(context, n)
                        LiveMediaInfo(
                            packageName = sbn.packageName,
                            title = title.trim(),
                            artist = artist?.trim()?.takeIf { it.isNotEmpty() },
                            albumArt = art,
                            isPlaying = isPlaying,
                        )
                    }.getOrNull()
                    if (info != null) return info
                } else if (n.category == Notification.CATEGORY_TRANSPORT) {
                    val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim()
                    if (!title.isNullOrEmpty()) {
                        val artist = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim()
                        val art = extractNotificationIconBitmap(context, n)
                        return LiveMediaInfo(
                            packageName = sbn.packageName,
                            title = title,
                            artist = artist?.takeIf { it.isNotEmpty() },
                            albumArt = art,
                            isPlaying = true,
                        )
                    }
                }
            }
            return null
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
