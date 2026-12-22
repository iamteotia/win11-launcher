package app.lawnchair.ui.preferences.destinations

import android.content.Intent
import android.os.Build
import android.provider.Settings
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import app.lawnchair.winchair.WinChairStore
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WinChairPreferences(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val store = remember(context) { WinChairStore.getInstance(context) }
    val settings by store.settings.collectAsState()
    var notifListenerEnabled by remember {
        mutableStateOf(WinChairAppsRepository.isNotificationListenerEnabled(context))
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        notifListenerEnabled = WinChairAppsRepository.isNotificationListenerEnabled(context)
    }

    PreferenceLayout(
        label = "WinChair Live Tiles",
        modifier = modifier,
    ) {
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

        PreferenceGroup(heading = "Live Tiles & Notifications") {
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
                                "Live tile badges and notification snippets are active."
                            } else {
                                "Optional: enables badge counts and live message snippets. On Android 13–15 (including Nothing OS), if greyed out after sideloading, open App Info → ⋮ → Allow restricted settings first."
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
                    listOf(15 to "15s", 30 to "30s", 60 to "60s", 120 to "2m", 0 to "Off").forEach { (sec, label) ->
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
                        onClick = {
                            store.resetToDefaultTiles(emptyList())
                            store.updateSettings { it.copy(enabled = true) }
                            android.widget.Toast.makeText(
                                context,
                                "Start tiles reset — return Home to reload defaults",
                                android.widget.Toast.LENGTH_SHORT,
                            ).show()
                        },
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
}

@Composable
private fun WinChairToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
            )
        }
        Spacer(modifier = Modifier.size(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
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
