package app.lawnchair.ui.preferences.destinations

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import app.lawnchair.ui.preferences.components.layout.PreferenceGroup
import app.lawnchair.ui.preferences.components.layout.PreferenceLayout
import app.lawnchair.winchair.AccentSource
import app.lawnchair.winchair.WinChairAccentPresets
import app.lawnchair.winchair.WinChairAppsRepository
import app.lawnchair.winchair.WinChairLiveContentProvider
import app.lawnchair.winchair.WinChairStore
import app.lawnchair.winchair.WinChairTileWallpaper
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WinChairPreferences(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember(context) { WinChairStore.getInstance(context) }
    val settings by store.settings.collectAsState()
    var notifListenerEnabled by remember {
        mutableStateOf(WinChairAppsRepository.isNotificationListenerEnabled(context))
    }
    var photosGranted by remember {
        mutableStateOf(WinChairLiveContentProvider.hasPhotosPermission(context))
    }
    var contactsGranted by remember {
        mutableStateOf(WinChairLiveContentProvider.hasContactsPermission(context))
    }
    var calendarGranted by remember {
        mutableStateOf(WinChairLiveContentProvider.hasCalendarPermission(context))
    }
    var showResetConfirm by remember { mutableStateOf(false) }
    var tileWpPreview by remember { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(settings.tileWallpaperPath, settings.tileWallpaperVersion, settings.tileWallpaperEnabled) {
        tileWpPreview = if (settings.tileWallpaperEnabled) {
            WinChairTileWallpaper.loadImageBitmap(settings.tileWallpaperPath, settings.tileWallpaperVersion)
        } else {
            null
        }
    }

    val wallpaperPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val savedPath = WinChairTileWallpaper.saveFromUri(context, uri)
                if (savedPath != null) {
                    store.updateSettings {
                        it.copy(
                            tileWallpaperEnabled = true,
                            tileWallpaperPath = savedPath,
                            tileWallpaperVersion = System.currentTimeMillis(),
                            showWallpaperBackdrop = false,
                        )
                    }
                    android.widget.Toast.makeText(
                        context,
                        "Tile wallpaper saved (AMOLED black background enabled)",
                        android.widget.Toast.LENGTH_SHORT,
                    ).show()
                } else {
                    android.widget.Toast.makeText(
                        context,
                        "Couldn't load selected image",
                        android.widget.Toast.LENGTH_SHORT,
                    ).show()
                }
            }
        }
    }

    fun refreshPermissions() {
        notifListenerEnabled = WinChairAppsRepository.isNotificationListenerEnabled(context)
        photosGranted = WinChairLiveContentProvider.hasPhotosPermission(context)
        contactsGranted = WinChairLiveContentProvider.hasContactsPermission(context)
        calendarGranted = WinChairLiveContentProvider.hasCalendarPermission(context)
    }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        refreshPermissions()
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        refreshPermissions()
    }

    val previewAccent = Color(settings.accentColorArgb.toInt())
    val previewAlpha = if (settings.tileWallpaperEnabled && tileWpPreview != null) {
        settings.tileWallpaperTintOpacity.coerceIn(0f, 0.85f)
    } else if (settings.acrylicEnabled) {
        settings.tileOpacity.coerceIn(0.25f, 1f)
    } else {
        1f
    }
    val previewRadius = settings.cornerRadiusDp.dp
    val previewGap = settings.tileGapDp.dp
    val previewBorder = if (settings.fluentBorderHighlight) {
        Brush.linearGradient(listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.06f)))
    } else {
        Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
    }

    PreferenceLayout(
        label = "WinChair Live Tiles",
        modifier = modifier,
    ) {
        PreferenceGroup(heading = "Live Preview") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (settings.tileWallpaperEnabled || !settings.showWallpaperBackdrop) {
                            Brush.linearGradient(listOf(Color.Black, Color.Black))
                        } else {
                            Brush.linearGradient(
                                listOf(
                                    Color(0xFF1A233A).copy(alpha = 1f - (settings.startBackdropDim * 0.65f)),
                                    Color(0xFF0A0D14),
                                ),
                            )
                        },
                    )
                    .padding(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(previewGap),
                ) {
                    // Mini Clock 2x1 preview
                    Box(
                        modifier = Modifier
                            .weight(2f)
                            .height(74.dp)
                            .clip(RoundedCornerShape(previewRadius))
                            .background(previewAccent.copy(alpha = if (tileWpPreview != null) 0f else previewAlpha))
                            .border(0.9.dp, previewBorder, RoundedCornerShape(previewRadius)),
                    ) {
                        tileWpPreview?.let { wp ->
                            Image(
                                bitmap = wp,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(previewAccent.copy(alpha = previewAlpha)),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(10.dp),
                        ) {
                            Column(modifier = Modifier.align(Alignment.CenterStart)) {
                                Text("10:08", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Light)
                                Text(
                                    if (tileWpPreview != null) "AMOLED Tile Wallpaper" else "Fluent Live Tile",
                                    color = Color.White.copy(alpha = 0.85f),
                                    fontSize = 10.sp,
                                )
                            }
                            Icon(
                                Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.75f),
                                modifier = Modifier
                                    .size(14.dp)
                                    .align(Alignment.TopEnd),
                            )
                        }
                    }
                    // Mini App tile
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(74.dp)
                            .clip(RoundedCornerShape(previewRadius))
                            .background(Color(0xFF008A8C).copy(alpha = if (tileWpPreview != null) 0f else previewAlpha))
                            .border(0.9.dp, previewBorder, RoundedCornerShape(previewRadius)),
                        contentAlignment = Alignment.Center,
                    ) {
                        tileWpPreview?.let { wp ->
                            Image(
                                bitmap = wp,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color(0xFF008A8C).copy(alpha = previewAlpha)),
                            )
                        }
                        Icon(Icons.Rounded.Apps, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
                    }
                    // Mini Battery tile
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(74.dp)
                            .clip(RoundedCornerShape(previewRadius))
                            .background(Color(0xFF2B2D31).copy(alpha = if (tileWpPreview != null) 0f else previewAlpha))
                            .border(0.9.dp, previewBorder, RoundedCornerShape(previewRadius)),
                        contentAlignment = Alignment.Center,
                    ) {
                        tileWpPreview?.let { wp ->
                            Image(
                                bitmap = wp,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color(0xFF2B2D31).copy(alpha = previewAlpha)),
                            )
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(8.dp),
                        ) {
                            Icon(
                                Icons.Rounded.BatteryChargingFull,
                                contentDescription = null,
                                tint = Color(0xFF7EE787),
                                modifier = Modifier.size(20.dp),
                            )
                            Text("84%", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Light)
                        }
                    }
                }
            }
        }

        PreferenceGroup(heading = "Quick Style Presets") {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = settings.cornerRadiusDp <= 0.5f && !settings.showWallpaperBackdrop && !settings.tileWallpaperEnabled,
                    onClick = {
                        store.updateSettings {
                            it.copy(
                                cornerRadiusDp = 0f,
                                tileGapDp = 4f,
                                acrylicEnabled = false,
                                tileOpacity = 1f,
                                fluentBorderHighlight = false,
                                monochromeTileIcons = true,
                                showWallpaperBackdrop = false,
                                oledBlackWhenOpaque = true,
                                tileWallpaperEnabled = false,
                            )
                        }
                    },
                    label = { Text("Lumia AMOLED") },
                )
                FilterChip(
                    selected = settings.cornerRadiusDp >= 7f && settings.acrylicEnabled && settings.showWallpaperBackdrop && !settings.tileWallpaperEnabled,
                    onClick = {
                        store.updateSettings {
                            it.copy(
                                cornerRadiusDp = 8f,
                                tileGapDp = 6f,
                                acrylicEnabled = true,
                                tileOpacity = 0.72f,
                                fluentBorderHighlight = true,
                                monochromeTileIcons = true,
                                showWallpaperBackdrop = true,
                                tileWallpaperEnabled = false,
                            )
                        }
                    },
                    label = { Text("Fluent Glass") },
                )
                FilterChip(
                    selected = settings.tileWallpaperEnabled && settings.cornerRadiusDp in 1f..4f,
                    onClick = {
                        store.updateSettings {
                            it.copy(
                                cornerRadiusDp = 2f,
                                tileGapDp = 5f,
                                fluentBorderHighlight = true,
                                monochromeTileIcons = true,
                                showWallpaperBackdrop = false,
                                oledBlackWhenOpaque = true,
                                tileWallpaperEnabled = true,
                                tileWallpaperTintOpacity = 0.26f,
                                tileWallpaperParallax = true,
                            )
                        }
                        if (settings.tileWallpaperPath == null) {
                            android.widget.Toast.makeText(
                                context,
                                "Pick a photo below to activate the cutout wallpaper",
                                android.widget.Toast.LENGTH_SHORT,
                            ).show()
                        }
                    },
                    label = { Text("Cutout Classic") },
                )
            }
        }

        PreferenceGroup(heading = "Home Experience") {
            WinChairToggleRow(
                title = "Enable Windows 10/11 Start screen",
                subtitle = "Turn off anytime to switch back to classic Lawnchair workspace",
                checked = settings.enabled,
                onCheckedChange = { enabled ->
                    store.updateSettings { it.copy(enabled = enabled) }
                },
            )
            WinChairToggleRow(
                title = "Show Start header bar",
                subtitle = "Date, quick search, tile edit, and settings icons at top",
                checked = settings.showStartHeader,
                onCheckedChange = { checked ->
                    store.updateSettings { it.copy(showStartHeader = checked) }
                },
            )
        }

        PreferenceGroup(heading = "Tile Wallpaper (AMOLED Cutout)") {
            WinChairToggleRow(
                title = "Show wallpaper inside tiles only",
                subtitle = "Windows 10 Mobile look: wallpaper gleams through tiles while Start background stays pure AMOLED black",
                checked = settings.tileWallpaperEnabled,
                onCheckedChange = { checked ->
                    store.updateSettings {
                        if (checked) {
                            it.copy(tileWallpaperEnabled = true, showWallpaperBackdrop = false)
                        } else {
                            it.copy(tileWallpaperEnabled = false)
                        }
                    }
                },
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Wallpaper,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = if (settings.tileWallpaperPath != null) {
                            "Custom tile wallpaper active"
                        } else {
                            "Pick any photo or import your system wallpaper"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(onClick = { wallpaperPicker.launch("image/*") }) {
                        Text(if (settings.tileWallpaperPath != null) "Change image" else "Choose image")
                    }
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val savedPath = WinChairTileWallpaper.saveFromSystemWallpaper(context)
                                if (savedPath != null) {
                                    store.updateSettings {
                                        it.copy(
                                            tileWallpaperEnabled = true,
                                            tileWallpaperPath = savedPath,
                                            tileWallpaperVersion = System.currentTimeMillis(),
                                            showWallpaperBackdrop = false,
                                        )
                                    }
                                    android.widget.Toast.makeText(
                                        context,
                                        "System wallpaper applied inside tiles",
                                        android.widget.Toast.LENGTH_SHORT,
                                    ).show()
                                } else {
                                    android.widget.Toast.makeText(
                                        context,
                                        "Couldn't read system wallpaper (try Choose image)",
                                        android.widget.Toast.LENGTH_SHORT,
                                    ).show()
                                }
                            }
                        },
                    ) {
                        Text("Use system wallpaper")
                    }
                    if (settings.tileWallpaperPath != null) {
                        TextButton(
                            onClick = {
                                WinChairTileWallpaper.clear(context)
                                store.updateSettings {
                                    it.copy(
                                        tileWallpaperEnabled = false,
                                        tileWallpaperPath = null,
                                        tileWallpaperVersion = System.currentTimeMillis(),
                                    )
                                }
                                android.widget.Toast.makeText(
                                    context,
                                    "Tile wallpaper cleared",
                                    android.widget.Toast.LENGTH_SHORT,
                                ).show()
                            },
                        ) {
                            Text("Clear", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
            WinChairSliderRow(
                title = "Tile color tint over wallpaper",
                valueText = "${(settings.tileWallpaperTintOpacity * 100).roundToInt()}%",
                value = settings.tileWallpaperTintOpacity,
                range = 0f..0.75f,
                enabled = settings.tileWallpaperEnabled,
                onValueChange = { v -> store.updateSettings { it.copy(tileWallpaperTintOpacity = v) } },
            )
            WinChairToggleRow(
                title = "Gentle scroll parallax",
                subtitle = "Slide the wallpaper smoothly behind the tiles as you scroll (GPU draw-phase, 120Hz friendly)",
                checked = settings.tileWallpaperParallax,
                enabled = settings.tileWallpaperEnabled,
                onCheckedChange = { checked ->
                    store.updateSettings { it.copy(tileWallpaperParallax = checked) }
                },
            )
        }

        PreferenceGroup(heading = "Acrylic / Fluent Material & Accent") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Accent color source",
                    style = MaterialTheme.typography.titleSmall,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AccentSource.entries.forEach { source ->
                        FilterChip(
                            selected = settings.accentSource == source,
                            onClick = { store.updateSettings { it.copy(accentSource = source) } },
                            label = { Text(source.label) },
                        )
                    }
                }
                if (settings.accentSource == AccentSource.PRESET) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        WinChairAccentPresets.ALL.forEach { preset ->
                            val selected = settings.accentColorArgb == preset.argb
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(preset.color)
                                    .border(
                                        width = if (selected) 2.5.dp else 0.8.dp,
                                        color = if (selected) MaterialTheme.colorScheme.onSurface else Color.White.copy(alpha = 0.25f),
                                        shape = RoundedCornerShape(8.dp),
                                    )
                                    .clickable {
                                        store.updateSettings { it.copy(accentColorArgb = preset.argb) }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (selected) {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = preset.name,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            WinChairToggleRow(
                title = "Windows-style monochrome tile glyphs",
                subtitle = "Render crisp white Android 13+ themed silhouettes inside tiles (falls back to full-color icon if unavailable)",
                checked = settings.monochromeTileIcons,
                onCheckedChange = { checked ->
                    store.updateSettings { it.copy(monochromeTileIcons = checked) }
                },
            )
            WinChairToggleRow(
                title = "Acrylic / Fluent translucency",
                subtitle = "Let your wallpaper shine through semi-transparent tiles",
                checked = settings.acrylicEnabled,
                onCheckedChange = { checked ->
                    store.updateSettings { it.copy(acrylicEnabled = checked) }
                },
            )
            WinChairSliderRow(
                title = "Tile opacity",
                valueText = "${(settings.tileOpacity * 100).roundToInt()}%",
                value = settings.tileOpacity,
                range = 0.25f..1.0f,
                enabled = settings.acrylicEnabled,
                onValueChange = { v -> store.updateSettings { it.copy(tileOpacity = v) } },
            )
            WinChairToggleRow(
                title = "Fluent specular border highlight",
                subtitle = "Subtle light edge around tiles (Windows 11 style)",
                checked = settings.fluentBorderHighlight,
                onCheckedChange = { checked ->
                    store.updateSettings { it.copy(fluentBorderHighlight = checked) }
                },
            )
            WinChairSliderRow(
                title = "Tile corner radius",
                valueText = "${settings.cornerRadiusDp.roundToInt()} dp",
                value = settings.cornerRadiusDp,
                range = 0f..16f,
                onValueChange = { v -> store.updateSettings { it.copy(cornerRadiusDp = v) } },
            )
            WinChairSliderRow(
                title = "Tile spacing",
                valueText = "${settings.tileGapDp.roundToInt()} dp",
                value = settings.tileGapDp,
                range = 3f..12f,
                onValueChange = { v -> store.updateSettings { it.copy(tileGapDp = v) } },
            )
            WinChairToggleRow(
                title = "Show wallpaper backdrop",
                subtitle = "Disable for pure OLED black (great on Nothing Phone 1)",
                checked = settings.showWallpaperBackdrop,
                onCheckedChange = { checked ->
                    store.updateSettings { it.copy(showWallpaperBackdrop = checked) }
                },
            )
            WinChairSliderRow(
                title = "Backdrop dim",
                valueText = "${(settings.startBackdropDim * 100).roundToInt()}%",
                value = settings.startBackdropDim,
                range = 0f..0.88f,
                enabled = settings.showWallpaperBackdrop,
                onValueChange = { v -> store.updateSettings { it.copy(startBackdropDim = v) } },
            )
        }

        PreferenceGroup(heading = "Live Tile Sources & Permissions") {
            WinChairPermissionRow(
                icon = Icons.Rounded.PhotoLibrary,
                title = "Photos",
                subtitle = if (photosGranted) {
                    "Granted · recent gallery photos cycle inside Photos tiles"
                } else {
                    "Allow gallery access so Photos tiles display real photos"
                },
                granted = photosGranted,
                onRequest = { permLauncher.launch(WinChairLiveContentProvider.photosPermissions()) },
            )
            WinChairPermissionRow(
                icon = Icons.Rounded.Contacts,
                title = "People / Contacts",
                subtitle = if (contactsGranted) {
                    "Granted · animated photo & initials mosaic active"
                } else {
                    "Allow contacts access for the Windows Phone People Hub tile"
                },
                granted = contactsGranted,
                onRequest = { permLauncher.launch(arrayOf(Manifest.permission.READ_CONTACTS)) },
            )
            WinChairPermissionRow(
                icon = Icons.Rounded.CalendarMonth,
                title = "Calendar & Agenda",
                subtitle = if (calendarGranted) {
                    "Granted · upcoming 14-day events shown on Calendar tiles"
                } else {
                    "Allow calendar access to show upcoming events on Calendar tiles"
                },
                granted = calendarGranted,
                onRequest = { permLauncher.launch(arrayOf(Manifest.permission.READ_CALENDAR)) },
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = if (notifListenerEnabled) Color(0xFF4CAF50) else MaterialTheme.colorScheme.primary,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (notifListenerEnabled) {
                                "Notification Access: Enabled"
                            } else {
                                "Notification Access: Not enabled"
                            },
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = if (notifListenerEnabled) {
                                "Badges, notification snippets, and Now Playing media tiles are active."
                            } else {
                                "Powers badge counts, live message snippets, and Now Playing media album art. On Android 13–15 (Nothing OS), if greyed out after sideloading, open App Info → ⋮ → Allow restricted settings first."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Button(
                    onClick = { WinChairAppsRepository.openNotificationListenerSettings(context) },
                ) {
                    Text(if (notifListenerEnabled) "Manage Notification Access" else "Enable Notification Access")
                }
            }
        }

        PreferenceGroup(heading = "Live Tile Behavior") {
            WinChairToggleRow(
                title = "Auto-animate pinned app tiles",
                subtitle = "Bring pinned Photos, Calendar, Contacts & active Music tiles to life automatically",
                checked = settings.autoLiveContentForApps,
                onCheckedChange = { checked ->
                    store.updateSettings { it.copy(autoLiveContentForApps = checked) }
                },
            )
            WinChairToggleRow(
                title = "Notification badge counts",
                subtitle = "Display unread badge counters on pinned tiles and AppList",
                checked = settings.showNotificationBadges,
                onCheckedChange = { checked ->
                    store.updateSettings { it.copy(showNotificationBadges = checked) }
                },
            )
            WinChairToggleRow(
                title = "Live tile notification snippets",
                subtitle = "Rotate latest message title/text on medium, wide, and large tiles",
                checked = settings.showLiveTileSnippets,
                onCheckedChange = { checked ->
                    store.updateSettings { it.copy(showLiveTileSnippets = checked) }
                },
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text("Live refresh interval (battery-friendly, pauses in background)", style = MaterialTheme.typography.bodyMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5 to "5s", 10 to "10s", 15 to "15s", 30 to "30s", 60 to "60s", 0 to "Off").forEach { (sec, label) ->
                        FilterChip(
                            selected = settings.liveRefreshIntervalSeconds == sec,
                            onClick = { store.updateSettings { it.copy(liveRefreshIntervalSeconds = sec) } },
                            label = { Text(label) },
                        )
                    }
                }
            }
        }

        PreferenceGroup(heading = "All-Apps List (AppList)") {
            WinChairToggleRow(
                title = "Square/rounded accent icon tiles",
                subtitle = "Classic Windows 10 Mobile icon badges in AppList",
                checked = settings.showAppListAlphabetBadges,
                onCheckedChange = { checked ->
                    store.updateSettings { it.copy(showAppListAlphabetBadges = checked) }
                },
            )
            WinChairToggleRow(
                title = "Show recently used & installed",
                subtitle = "Pin a quick horizontal strip at the top of AppList",
                checked = settings.showRecentAppsSection,
                onCheckedChange = { checked ->
                    store.updateSettings { it.copy(showRecentAppsSection = checked) }
                },
            )
            WinChairToggleRow(
                title = "Show hidden apps",
                subtitle = "Synced with Lawnchair's Hidden Apps list",
                checked = settings.showHiddenAppsInAppList,
                onCheckedChange = { checked ->
                    store.updateSettings { it.copy(showHiddenAppsInAppList = checked) }
                },
            )
        }

        PreferenceGroup(heading = "Compatibility & Reset") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Device & Quickstep note",
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = "Running on Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT}). " +
                        "WinChair works as a standard home launcher on Nothing Phone (1) / Nothing OS without root. " +
                        "Full Quickstep Recents integration (smooth app-closing animations & custom Recents provider) " +
                        "still requires root + QuickSwitch because Android restricts config_recentsComponentName to system apps.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            context.startActivity(
                                Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                            )
                        },
                    ) {
                        Text("Default home app")
                    }
                    Button(
                        onClick = { showResetConfirm = true },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.errorContainer, contentColor = MaterialTheme.colorScheme.onErrorContainer),
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("Reset tiles")
                    }
                }
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset Start tiles?") },
            text = { Text("Your pinned tiles and custom colors will be replaced with the default WinChair layout. Your installed apps and Lawnchair settings stay intact.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetConfirm = false
                        store.resetToDefaultTiles(emptyList())
                        store.updateSettings { it.copy(enabled = true) }
                        android.widget.Toast.makeText(
                            context,
                            "Start tiles reset — return Home to reload defaults",
                            android.widget.Toast.LENGTH_SHORT,
                        ).show()
                    },
                ) {
                    Text("Reset", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun WinChairToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
            )
        }
        Spacer(modifier = Modifier.size(12.dp))
        Switch(checked = checked, enabled = enabled, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun WinChairSliderRow(
    title: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    enabled: Boolean = true,
    onValueChange: (Float) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
            )
        }
        Slider(
            value = value.coerceIn(range),
            onValueChange = onValueChange,
            valueRange = range,
            enabled = enabled,
        )
    }
}

@Composable
private fun WinChairPermissionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    onRequest: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !granted, onClick = onRequest)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (granted) Color(0xFF4CAF50) else MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (granted) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF4CAF50).copy(alpha = 0.16f))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Granted",
                    tint = Color(0xFF4CAF50),
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = "On",
                    color = Color(0xFF4CAF50),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        } else {
            OutlinedButton(onClick = onRequest) {
                Text("Allow")
            }
        }
    }
}
