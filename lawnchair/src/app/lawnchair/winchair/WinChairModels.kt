package app.lawnchair.winchair

import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import kotlinx.serialization.Serializable

/**
 * Windows 10/11 Mobile (Metro/Fluent) tile sizes on a 4-column Start grid.
 */
@Serializable
enum class TileSize(
    val spanX: Int,
    val spanY: Int,
    val label: String,
    val shortLabel: String,
) {
    SMALL(1, 1, "Small (1×1)", "1×1"),
    MEDIUM(2, 2, "Medium (2×2)", "2×2"),
    WIDE(4, 2, "Wide (4×2)", "4×2"),
    LARGE(4, 4, "Large (4×4)", "4×4"),
    ;

    fun next(): TileSize = when (this) {
        SMALL -> MEDIUM
        MEDIUM -> WIDE
        WIDE -> LARGE
        LARGE -> SMALL
    }
}

@Serializable
enum class TileKind {
    APP,
    WIDGET,
    CLOCK,
    DEVICE_STATUS,
    PHOTOS,
    CONTACTS,
    CALENDAR,
    MEDIA,
    STORAGE,
    FLASHLIGHT,
    FOLDER,
}

@Serializable
enum class AccentSource(val label: String) {
    PRESET("Preset"),
    WALLPAPER("Wallpaper"),
    SYSTEM("System"),
}

@Serializable
data class WinChairTile(
    val id: String,
    val kind: TileKind = TileKind.APP,
    val componentKey: String? = null,
    val packageName: String? = null,
    val customLabel: String? = null,
    val size: TileSize = TileSize.MEDIUM,
    val order: Int = 0,
    val accentColorArgb: Long? = null,
    val showLiveContent: Boolean = true,
    val appWidgetId: Int = -1,
    val widgetProvider: String? = null,
    val pinnedAtMs: Long = 0L,
    val folderAppKeys: List<String> = emptyList(),
)

@Serializable
data class WinChairSettings(
    val enabled: Boolean = true,
    val columns: Int = 4,
    val accentSource: AccentSource = AccentSource.PRESET,
    val accentColorArgb: Long = 0xFF0078D4L,
    val acrylicEnabled: Boolean = true,
    val tileOpacity: Float = 0.78f,
    val cornerRadiusDp: Float = 6f,
    val tileGapDp: Float = 6f,
    val showWallpaperBackdrop: Boolean = true,
    val startBackdropDim: Float = 0.42f,
    val oledBlackWhenOpaque: Boolean = true,
    val tileWallpaperEnabled: Boolean = false,
    val tileWallpaperPath: String? = null,
    val tileWallpaperVersion: Long = 0L,
    val tileWallpaperTintOpacity: Float = 0.28f,
    val tileWallpaperParallax: Boolean = true,
    val showStartHeader: Boolean = true,
    val showNotificationBadges: Boolean = true,
    val showLiveTileSnippets: Boolean = true,
    val autoLiveContentForApps: Boolean = true,
    val liveRefreshIntervalSeconds: Int = 10,
    val showAppListAlphabetBadges: Boolean = true,
    val showRecentAppsSection: Boolean = true,
    val showHiddenAppsInAppList: Boolean = false,
    val fluentBorderHighlight: Boolean = true,
    val monochromeTileIcons: Boolean = true,
)

data class WinChairAccentPreset(
    val name: String,
    val argb: Long,
) {
    val color: Color get() = Color(argb.toInt())
}

object WinChairAccentPresets {
    val ALL: List<WinChairAccentPreset> = listOf(
        WinChairAccentPreset("Fluent Blue", 0xFF0078D4L),
        WinChairAccentPreset("Cobalt", 0xFF0050EFL),
        WinChairAccentPreset("Cyan", 0xFF00A4EFL),
        WinChairAccentPreset("Teal", 0xFF008A8CL),
        WinChairAccentPreset("Emerald", 0xFF008A00L),
        WinChairAccentPreset("Lime", 0xFF60A917L),
        WinChairAccentPreset("Amber", 0xFFD99000L),
        WinChairAccentPreset("Orange", 0xFFE85D04L),
        WinChairAccentPreset("Crimson", 0xFFD13438L),
        WinChairAccentPreset("Nothing Red", 0xFFD71921L),
        WinChairAccentPreset("Magenta", 0xFFD80073L),
        WinChairAccentPreset("Violet", 0xFF7B2CBF),
        WinChairAccentPreset("Indigo", 0xFF4B0082L),
        WinChairAccentPreset("Steel", 0xFF546E7AL),
        WinChairAccentPreset("Graphite", 0xFF2B2D31L),
    )
}

data class WinChairAppEntry(
    val componentKey: String,
    val packageName: String,
    val className: String,
    val label: String,
    val sectionKey: String,
    val iconBitmap: Bitmap?,
    val monoIconBitmap: Bitmap? = null,
    val firstInstallTime: Long = 0L,
    val isHidden: Boolean = false,
    val isWorkProfile: Boolean = false,
    val itemInfoRef: com.android.launcher3.model.data.AppInfo? = null,
)

data class PackageNotificationSummary(
    val packageName: String,
    val count: Int,
    val latestTitle: String?,
    val latestText: String?,
    val latestPostTime: Long,
)

data class LivePhotoItem(
    val id: Long,
    val uriString: String,
    val thumbnail: Bitmap,
)

data class LiveContactItem(
    val id: Long,
    val displayName: String,
    val initials: String,
    val colorArgb: Long,
    val photoBitmap: Bitmap?,
    val lookupUri: String?,
)

data class LiveCalendarEvent(
    val id: Long,
    val title: String,
    val timeLabel: String,
    val colorArgb: Long,
    val isAllDay: Boolean,
    val beginTimeMs: Long = 0L,
)

data class LiveMediaInfo(
    val packageName: String,
    val title: String,
    val artist: String?,
    val album: String? = null,
    val albumArt: Bitmap? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val updatedAtMs: Long = System.currentTimeMillis(),
    val isLastPlayed: Boolean = false,
    val canSkipNext: Boolean = true,
    val canSkipPrev: Boolean = true,
)

data class LiveContentSnapshot(
    val photos: List<LivePhotoItem> = emptyList(),
    val contacts: List<LiveContactItem> = emptyList(),
    val events: List<LiveCalendarEvent> = emptyList(),
    val hasPhotosPermission: Boolean = false,
    val hasContactsPermission: Boolean = false,
    val hasCalendarPermission: Boolean = false,
)

data class DeviceLiveStatus(
    val timeText: String = "12:00",
    val amPmText: String = "",
    val dayOfWeek: String = "Monday",
    val dayShort: String = "MON",
    val dayNumber: String = "1",
    val dateText: String = "Jan 1",
    val batteryPercent: Int = -1,
    val isCharging: Boolean = false,
    val batteryTempC: Float? = null,
    val ramUsedPercent: Int = -1,
    val ramSummary: String = "",
    val storageUsedPercent: Int = -1,
    val storageSummary: String = "",
    val refreshRateHz: Int = 0,
    val nextAlarmText: String? = null,
    val tickCount: Long = 0L,
)
