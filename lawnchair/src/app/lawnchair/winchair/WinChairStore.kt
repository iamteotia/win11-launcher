package app.lawnchair.winchair

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

/**
 * Persistent store for WinChair Start tiles, Fluent appearance settings, and recent launches.
 * Backed by `winchair_prefs.xml` so Android Auto Backup and LawnchairBackup include it safely.
 */
class WinChairStore private constructor(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val ioDispatcher = Dispatchers.IO.limitedParallelism(1)
    private val ioScope = CoroutineScope(SupervisorJob() + ioDispatcher)

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val _settings = MutableStateFlow(readSettings())
    val settings: StateFlow<WinChairSettings> = _settings.asStateFlow()

    private val _tiles = MutableStateFlow(readTiles())
    val tiles: StateFlow<List<WinChairTile>> = _tiles.asStateFlow()

    private val _recentLaunches = MutableStateFlow(readRecentLaunches())
    val recentLaunches: StateFlow<Map<String, Long>> = _recentLaunches.asStateFlow()

    fun updateSettings(transform: (WinChairSettings) -> WinChairSettings) {
        val current = _settings.value
        val next = transform(current)
        if (next == current) return
        _settings.value = next
        ioScope.launch {
            val encoded = json.encodeToString(next)
            prefs.edit { putString(KEY_SETTINGS, encoded) }
        }
    }

    fun isTilePinned(componentKey: String): Boolean =
        _tiles.value.any { it.kind == TileKind.APP && it.componentKey == componentKey }

    fun findTileByComponentKey(componentKey: String): WinChairTile? =
        _tiles.value.firstOrNull { it.kind == TileKind.APP && it.componentKey == componentKey }

    fun pinApp(
        app: WinChairAppEntry,
        size: TileSize = TileSize.MEDIUM,
        accentColorArgb: Long? = null,
        customLabel: String? = null,
        showLiveContent: Boolean = true,
    ): WinChairTile {
        val existing = findTileByComponentKey(app.componentKey)
        if (existing != null) {
            return existing
        }
        val nextOrder = (_tiles.value.maxOfOrNull { it.order } ?: -1) + 1
        val newTile = WinChairTile(
            id = UUID.randomUUID().toString(),
            kind = TileKind.APP,
            componentKey = app.componentKey,
            packageName = app.packageName,
            customLabel = customLabel?.takeIf { it.isNotBlank() },
            size = size,
            order = nextOrder,
            accentColorArgb = accentColorArgb,
            showLiveContent = showLiveContent,
            pinnedAtMs = System.currentTimeMillis(),
        )
        saveTiles(_tiles.value + newTile)
        return newTile
    }

    fun unpinByComponentKey(componentKey: String) {
        val filtered = _tiles.value.filterNot { it.kind == TileKind.APP && it.componentKey == componentKey }
        if (filtered.size != _tiles.value.size) {
            saveTiles(normalizeOrders(filtered))
        }
    }

    fun unpinTile(tileId: String): WinChairTile? {
        val target = _tiles.value.firstOrNull { it.id == tileId } ?: return null
        val filtered = _tiles.value.filterNot { it.id == tileId }
        saveTiles(normalizeOrders(filtered))
        return target
    }

    fun resizeTile(tileId: String, newSize: TileSize) {
        val updated = _tiles.value.map { tile ->
            if (tile.id == tileId) tile.copy(size = newSize) else tile
        }
        saveTiles(updated)
    }

    fun cycleTileSize(tileId: String) {
        val updated = _tiles.value.map { tile ->
            if (tile.id == tileId) tile.copy(size = tile.size.next()) else tile
        }
        saveTiles(updated)
    }

    fun customizeTile(
        tileId: String,
        size: TileSize,
        customLabel: String?,
        accentColorArgb: Long?,
        showLiveContent: Boolean,
    ) {
        val updated = _tiles.value.map { tile ->
            if (tile.id == tileId) {
                tile.copy(
                    size = size,
                    customLabel = customLabel?.takeIf { it.isNotBlank() },
                    accentColorArgb = accentColorArgb,
                    showLiveContent = showLiveContent,
                )
            } else {
                tile
            }
        }
        saveTiles(updated)
    }

    fun addWidgetTile(
        appWidgetId: Int,
        providerName: String?,
        label: String?,
        size: TileSize = TileSize.WIDE,
    ): WinChairTile {
        val nextOrder = (_tiles.value.maxOfOrNull { it.order } ?: -1) + 1
        val tile = WinChairTile(
            id = UUID.randomUUID().toString(),
            kind = TileKind.WIDGET,
            customLabel = label,
            size = size,
            order = nextOrder,
            appWidgetId = appWidgetId,
            widgetProvider = providerName,
            showLiveContent = true,
            pinnedAtMs = System.currentTimeMillis(),
        )
        saveTiles(_tiles.value + tile)
        return tile
    }

    fun addBuiltInTile(
        kind: TileKind,
        size: TileSize = when (kind) {
            TileKind.CLOCK, TileKind.PHOTOS, TileKind.MEDIA -> TileSize.WIDE
            TileKind.FLASHLIGHT -> TileSize.SMALL
            else -> TileSize.MEDIUM
        },
    ) {
        val nextOrder = (_tiles.value.maxOfOrNull { it.order } ?: -1) + 1
        val (label, accent) = when (kind) {
            TileKind.CLOCK -> "Clock & Date" to null
            TileKind.DEVICE_STATUS -> "Device Status" to 0xFF2B2D31L
            TileKind.PHOTOS -> "Photos" to 0xFF0078D4L
            TileKind.CONTACTS -> "People" to 0xFF008A8CL
            TileKind.CALENDAR -> "Calendar" to 0xFF0050EFL
            TileKind.MEDIA -> "Now Playing" to 0xFF60A917L
            TileKind.STORAGE -> "Storage" to 0xFF546E7AL
            TileKind.FLASHLIGHT -> "Flashlight" to 0xFF2B2D31L
            TileKind.FOLDER -> "Folder" to 0xFF2B2D31L
            else -> null to null
        }
        val tile = WinChairTile(
            id = UUID.randomUUID().toString(),
            kind = kind,
            customLabel = label,
            size = size,
            order = nextOrder,
            accentColorArgb = accent,
            showLiveContent = true,
            pinnedAtMs = System.currentTimeMillis(),
        )
        saveTiles(_tiles.value + tile)
    }

    fun createFolder(
        label: String = "Folder",
        initialAppKeys: List<String> = emptyList(),
        size: TileSize = TileSize.MEDIUM,
        accentColorArgb: Long? = null,
    ): WinChairTile {
        val nextOrder = (_tiles.value.maxOfOrNull { it.order } ?: -1) + 1
        val tile = WinChairTile(
            id = UUID.randomUUID().toString(),
            kind = TileKind.FOLDER,
            customLabel = label.trim().ifEmpty { "Folder" },
            size = size,
            order = nextOrder,
            accentColorArgb = accentColorArgb,
            showLiveContent = true,
            pinnedAtMs = System.currentTimeMillis(),
            folderAppKeys = initialAppKeys.distinct(),
        )
        saveTiles(_tiles.value + tile)
        return tile
    }

    fun addAppToFolder(folderId: String, componentKey: String) {
        val updated = _tiles.value.map { tile ->
            if (tile.id == folderId && tile.kind == TileKind.FOLDER && componentKey !in tile.folderAppKeys) {
                tile.copy(folderAppKeys = tile.folderAppKeys + componentKey)
            } else {
                tile
            }
        }
        saveTiles(updated)
    }

    fun removeAppFromFolder(folderId: String, componentKey: String) {
        val updated = _tiles.value.map { tile ->
            if (tile.id == folderId && tile.kind == TileKind.FOLDER) {
                tile.copy(folderAppKeys = tile.folderAppKeys.filterNot { it == componentKey })
            } else {
                tile
            }
        }
        saveTiles(updated)
    }

    fun updateFolderApps(folderId: String, appKeys: List<String>) {
        val deduped = appKeys.distinct()
        val updated = _tiles.value.map { tile ->
            if (tile.id == folderId && tile.kind == TileKind.FOLDER) {
                tile.copy(folderAppKeys = deduped)
            } else {
                tile
            }
        }
        saveTiles(updated)
    }

    fun commitTileOrder(orderedTiles: List<WinChairTile>) {
        saveTiles(normalizeOrders(orderedTiles))
    }

    fun swapTiles(firstId: String, secondId: String) {
        if (firstId == secondId) return
        val current = _tiles.value.sortedBy { it.order }.toMutableList()
        val firstIndex = current.indexOfFirst { it.id == firstId }
        val secondIndex = current.indexOfFirst { it.id == secondId }
        if (firstIndex < 0 || secondIndex < 0) return
        val moved = current.removeAt(firstIndex)
        current.add(secondIndex, moved)
        saveTiles(normalizeOrders(current))
    }

    fun restoreTile(tile: WinChairTile) {
        if (_tiles.value.any { it.id == tile.id }) return
        val list = _tiles.value.sortedBy { it.order }.toMutableList()
        val insertIndex = tile.order.coerceIn(0, list.size)
        list.add(insertIndex, tile)
        saveTiles(list)
    }

    fun recordLaunch(componentKey: String) {
        val now = System.currentTimeMillis()
        val updated = _recentLaunches.value.toMutableMap()
        updated[componentKey] = now
        // Cap map size to keep prefs compact
        val trimmed = if (updated.size > 60) {
            updated.entries.sortedByDescending { it.value }.take(60).associate { it.key to it.value }
        } else {
            updated
        }
        _recentLaunches.value = trimmed
        ioScope.launch {
            val encoded = json.encodeToString(trimmed)
            prefs.edit { putString(KEY_RECENTS, encoded) }
        }
    }

    fun seedDefaultTilesIfNeeded(apps: List<WinChairAppEntry>) {
        if (prefs.getBoolean(KEY_SEEDED_V1, false) && _tiles.value.isNotEmpty()) return
        if (apps.isEmpty()) return
        if (_tiles.value.isEmpty()) {
            saveTiles(buildDefaultTiles(apps))
        }
        prefs.edit { putBoolean(KEY_SEEDED_V1, true) }
    }

    fun resetToDefaultTiles(apps: List<WinChairAppEntry>) {
        saveTiles(buildDefaultTiles(apps))
        prefs.edit { putBoolean(KEY_SEEDED_V1, apps.isNotEmpty()) }
    }

    private fun buildDefaultTiles(apps: List<WinChairAppEntry>): List<WinChairTile> {
        val result = mutableListOf<WinChairTile>()
        val usedKeys = mutableSetOf<String>()
        var order = 0
        val now = System.currentTimeMillis()

        // 1. Wide live Clock & Date hero tile (classic Windows 10/11 Mobile anchor)
        result += WinChairTile(
            id = "builtin_clock_${UUID.randomUUID().toString().take(8)}",
            kind = TileKind.CLOCK,
            customLabel = "Clock & Date",
            size = TileSize.WIDE,
            order = order++,
            showLiveContent = true,
            pinnedAtMs = now,
        )

        fun pickApp(vararg hints: String): WinChairAppEntry? {
            for (hint in hints) {
                val match = apps.firstOrNull { app ->
                    !app.isHidden &&
                        app.componentKey !in usedKeys &&
                        (app.packageName.contains(hint, ignoreCase = true) ||
                            app.label.contains(hint, ignoreCase = true))
                }
                if (match != null) return match
            }
            return null
        }

        val desiredSpecs: List<Triple<List<String>, TileSize, Long?>> = listOf(
            Triple(listOf("dialer", "phone", "telecom"), TileSize.MEDIUM, null),
            Triple(listOf("messaging", "sms", "messages", "whatsapp"), TileSize.MEDIUM, 0xFF008A00L),
            Triple(listOf("camera"), TileSize.MEDIUM, 0xFF2B2D31L),
            Triple(listOf("chrome", "browser", "firefox", "edge", "brave"), TileSize.MEDIUM, 0xFF00A4EFL),
            Triple(listOf("photos", "gallery"), TileSize.WIDE, 0xFF0078D4L),
            Triple(listOf("vending", "play store", "store"), TileSize.SMALL, 0xFF008A8CL),
            Triple(listOf("settings"), TileSize.SMALL, 0xFF546E7AL),
            Triple(listOf("calculator"), TileSize.SMALL, 0xFF2B2D31L),
            Triple(listOf("calendar"), TileSize.SMALL, 0xFF0050EFL),
            Triple(listOf("gmail", "mail", "outlook"), TileSize.MEDIUM, 0xFFD13438L),
            Triple(listOf("spotify", "music", "ytmusic", "youtube music"), TileSize.MEDIUM, 0xFF60A917L),
            Triple(listOf("youtube"), TileSize.MEDIUM, 0xFFD71921L),
            Triple(listOf("maps"), TileSize.MEDIUM, 0xFF008A8CL),
        )

        for ((hints, size, accent) in desiredSpecs) {
            val found = pickApp(*hints.toTypedArray()) ?: continue
            usedKeys += found.componentKey
            result += WinChairTile(
                id = UUID.randomUUID().toString(),
                kind = TileKind.APP,
                componentKey = found.componentKey,
                packageName = found.packageName,
                size = size,
                order = order++,
                accentColorArgb = accent,
                showLiveContent = true,
                pinnedAtMs = now,
            )
            // Slip in Device Status tile mid-grid for instant live battery/device metrics
            if (result.size == 5) {
                result += WinChairTile(
                    id = "builtin_status_${UUID.randomUUID().toString().take(8)}",
                    kind = TileKind.DEVICE_STATUS,
                    customLabel = "Device Status",
                    size = TileSize.MEDIUM,
                    order = order++,
                    accentColorArgb = 0xFF2B2D31L,
                    showLiveContent = true,
                    pinnedAtMs = now,
                )
            }
        }

        if (result.none { it.kind == TileKind.DEVICE_STATUS }) {
            result += WinChairTile(
                id = "builtin_status_${UUID.randomUUID().toString().take(8)}",
                kind = TileKind.DEVICE_STATUS,
                customLabel = "Device Status",
                size = TileSize.MEDIUM,
                order = order++,
                accentColorArgb = 0xFF2B2D31L,
                showLiveContent = true,
                pinnedAtMs = now,
            )
        }

        // Fill up to 10 tiles if device has minimal matched apps
        if (result.size < 8) {
            val extras = apps.filter { !it.isHidden && it.componentKey !in usedKeys }.take(8 - result.size)
            for (extra in extras) {
                usedKeys += extra.componentKey
                result += WinChairTile(
                    id = UUID.randomUUID().toString(),
                    kind = TileKind.APP,
                    componentKey = extra.componentKey,
                    packageName = extra.packageName,
                    size = TileSize.MEDIUM,
                    order = order++,
                    showLiveContent = true,
                    pinnedAtMs = now,
                )
            }
        }

        return normalizeOrders(result)
    }

    private fun normalizeOrders(list: List<WinChairTile>): List<WinChairTile> =
        list.mapIndexed { index, tile -> tile.copy(order = index) }

    private fun saveTiles(list: List<WinChairTile>) {
        val normalized = normalizeOrders(list)
        _tiles.value = normalized
        ioScope.launch {
            val encoded = json.encodeToString(normalized)
            prefs.edit { putString(KEY_TILES, encoded) }
        }
    }

    private fun readSettings(): WinChairSettings {
        val raw = prefs.getString(KEY_SETTINGS, null) ?: return WinChairSettings()
        return runCatching { json.decodeFromString<WinChairSettings>(raw) }
            .getOrDefault(WinChairSettings())
    }

    private fun readTiles(): List<WinChairTile> {
        val raw = prefs.getString(KEY_TILES, null) ?: return emptyList()
        return runCatching { json.decodeFromString<List<WinChairTile>>(raw) }
            .getOrDefault(emptyList())
    }

    private fun readRecentLaunches(): Map<String, Long> {
        val raw = prefs.getString(KEY_RECENTS, null) ?: return emptyMap()
        return runCatching { json.decodeFromString<Map<String, Long>>(raw) }
            .getOrDefault(emptyMap())
    }

    companion object {
        const val PREFS_NAME = "winchair_prefs"
        const val PREFS_FILE_NAME = "$PREFS_NAME.xml"

        private const val KEY_SETTINGS = "settings_json"
        private const val KEY_TILES = "tiles_json"
        private const val KEY_RECENTS = "recent_launches_json"
        private const val KEY_SEEDED_V1 = "seeded_v1"

        @Volatile
        private var instance: WinChairStore? = null

        fun getInstance(context: Context): WinChairStore {
            return instance ?: synchronized(this) {
                instance ?: WinChairStore(context).also { instance = it }
            }
        }
    }
}
