package app.lawnchair.winchair

import android.graphics.Bitmap
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WinChairAppContextSheet(
    app: WinChairAppEntry,
    isPinned: Boolean,
    accentColor: Color,
    cornerRadiusDp: Float,
    useMonochrome: Boolean = true,
    onDismiss: () -> Unit,
    onPinToggle: () -> Unit,
    onCustomizeTile: () -> Unit,
    onAddToFolder: () -> Unit,
    onAppInfo: () -> Unit,
    onToggleHide: () -> Unit,
    onUninstall: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color(0xF514161A),
        contentColor = Color.White,
        shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 14.dp),
            ) {
                val sheetBmp = if (useMonochrome && app.monoIconBitmap != null) app.monoIconBitmap else app.iconBitmap
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(cornerRadiusDp.dp))
                        .background(accentColor),
                    contentAlignment = Alignment.Center,
                ) {
                    sheetBmp?.let { bmp ->
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = app.label,
                            modifier = Modifier.size(32.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.label,
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = app.packageName,
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
            Spacer(modifier = Modifier.height(6.dp))

            SheetActionRow(
                icon = Icons.Rounded.PushPin,
                label = if (isPinned) "Unpin from Start" else "Pin to Start",
                accent = accentColor,
                onClick = {
                    onPinToggle()
                    onDismiss()
                },
            )
            SheetActionRow(
                icon = Icons.Rounded.Edit,
                label = if (isPinned) "Customize Tile" else "Pin & Customize Tile",
                accent = Color.White,
                onClick = {
                    onDismiss()
                    onCustomizeTile()
                },
            )
            SheetActionRow(
                icon = Icons.Rounded.CreateNewFolder,
                label = "Add to Start folder",
                accent = Color.White,
                onClick = {
                    onDismiss()
                    onAddToFolder()
                },
            )
            SheetActionRow(
                icon = Icons.Rounded.Info,
                label = "App info",
                accent = Color.White,
                onClick = {
                    onDismiss()
                    onAppInfo()
                },
            )
            SheetActionRow(
                icon = if (app.isHidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                label = if (app.isHidden) "Show in App list" else "Hide from App list",
                accent = Color.White,
                onClick = {
                    onToggleHide()
                    onDismiss()
                },
            )
            SheetActionRow(
                icon = Icons.Rounded.DeleteOutline,
                label = "Uninstall",
                accent = Color(0xFFFF6B6B),
                onClick = {
                    onDismiss()
                    onUninstall()
                },
            )
            HorizontalDivider(
                color = Color.White.copy(alpha = 0.10f),
                modifier = Modifier.padding(vertical = 6.dp),
            )
            SheetActionRow(
                icon = Icons.Rounded.Settings,
                label = "WinChair Settings",
                accent = Color.White.copy(alpha = 0.85f),
                onClick = {
                    onDismiss()
                    onOpenSettings()
                },
            )
        }
    }
}

@Composable
private fun SheetActionRow(
    icon: ImageVector,
    label: String,
    accent: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(22.dp),
        )
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = label,
            color = if (accent == Color(0xFFFF6B6B)) accent else Color.White,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WinChairTileCustomizeDialog(
    tile: WinChairTile,
    defaultLabel: String,
    globalAccentColor: Color,
    previewBitmap: Bitmap? = null,
    cornerRadiusDp: Float = 6f,
    onDismiss: () -> Unit,
    onSave: (size: TileSize, customLabel: String?, accentColorArgb: Long?, showLiveContent: Boolean) -> Unit,
    onUnpin: () -> Unit,
    onManageFolderApps: (() -> Unit)? = null,
) {
    var selectedSize by remember(tile.id) { mutableStateOf(tile.size) }
    var customLabel by remember(tile.id) { mutableStateOf(tile.customLabel.orEmpty()) }
    var selectedAccent by remember(tile.id) { mutableStateOf(tile.accentColorArgb) }
    var showLiveContent by remember(tile.id) { mutableStateOf(tile.showLiveContent) }

    val previewColor = selectedAccent?.let { Color(it.toInt()) } ?: globalAccentColor
    val previewLabel = customLabel.trim().ifEmpty { defaultLabel }
    val previewW by animateDpAsState(
        targetValue = when (selectedSize) {
            TileSize.SMALL -> 54.dp
            TileSize.MEDIUM -> 94.dp
            TileSize.WIDE -> 176.dp
            TileSize.LARGE -> 160.dp
        },
        label = "previewW",
    )
    val previewH by animateDpAsState(
        targetValue = when (selectedSize) {
            TileSize.SMALL -> 54.dp
            TileSize.MEDIUM -> 94.dp
            TileSize.WIDE -> 88.dp
            TileSize.LARGE -> 132.dp
        },
        label = "previewH",
    )

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = Color(0xF8181A1F),
            contentColor = Color.White,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(10.dp)),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Customize Tile",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White.copy(alpha = 0.8f))
                    }
                }

                // Live Fluent tile preview
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 96.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black.copy(alpha = 0.55f))
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .width(previewW)
                            .height(previewH)
                            .clip(RoundedCornerShape(cornerRadiusDp.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        previewColor.copy(alpha = 0.94f),
                                        previewColor.copy(alpha = 0.78f),
                                    ),
                                ),
                            )
                            .border(
                                0.9.dp,
                                Brush.linearGradient(
                                    listOf(Color.White.copy(alpha = 0.35f), Color.White.copy(alpha = 0.08f)),
                                ),
                                RoundedCornerShape(cornerRadiusDp.dp),
                            ),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(28.dp)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.White.copy(alpha = 0.14f), Color.Transparent),
                                    ),
                                ),
                        )
                        if (previewBitmap != null) {
                            Image(
                                bitmap = previewBitmap.asImageBitmap(),
                                contentDescription = previewLabel,
                                modifier = Modifier
                                    .size(if (selectedSize == TileSize.SMALL) 28.dp else 44.dp)
                                    .align(Alignment.Center),
                            )
                        } else {
                            Text(
                                text = previewLabel.take(2).uppercase(),
                                color = Color.White,
                                fontSize = if (selectedSize == TileSize.SMALL) 14.sp else 22.sp,
                                fontWeight = FontWeight.Light,
                                modifier = Modifier.align(Alignment.Center),
                            )
                        }
                        if (selectedSize != TileSize.SMALL) {
                            Text(
                                text = previewLabel,
                                color = Color.White,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                            )
                        }
                    }
                }

                // Tile size picker
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Tile size", fontSize = 12.sp, color = Color.White.copy(alpha = 0.7f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        TileSize.entries.forEach { size ->
                            val isSelected = selectedSize == size
                            val chipBg = if (isSelected) globalAccentColor else Color.White.copy(alpha = 0.09f)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(chipBg)
                                    .border(
                                        1.dp,
                                        if (isSelected) Color.White.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.12f),
                                        RoundedCornerShape(6.dp),
                                    )
                                    .clickable { selectedSize = size }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = size.shortLabel,
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                )
                            }
                        }
                    }
                }

                // Custom label
                if (tile.kind != TileKind.WIDGET) {
                    OutlinedTextField(
                        value = customLabel,
                        onValueChange = { customLabel = it },
                        label = { Text("Custom label") },
                        placeholder = { Text(defaultLabel) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = globalAccentColor,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                            focusedLabelColor = globalAccentColor,
                            unfocusedLabelColor = Color.White.copy(alpha = 0.6f),
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                // Accent color override
                if (tile.kind != TileKind.WIDGET) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Tile accent color", fontSize = 12.sp, color = Color.White.copy(alpha = 0.7f))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            // Inherit global accent option
                            val inheritSelected = selectedAccent == null
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(globalAccentColor)
                                    .border(
                                        width = if (inheritSelected) 2.dp else 1.dp,
                                        color = if (inheritSelected) Color.White else Color.White.copy(alpha = 0.25f),
                                        shape = RoundedCornerShape(6.dp),
                                    )
                                    .clickable { selectedAccent = null },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text("A", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                            WinChairAccentPresets.ALL.forEach { preset ->
                                val isSelected = selectedAccent == preset.argb
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(preset.color)
                                        .border(
                                            width = if (isSelected) 2.dp else 0.5.dp,
                                            color = if (isSelected) Color.White else Color.White.copy(alpha = 0.22f),
                                            shape = RoundedCornerShape(6.dp),
                                        )
                                        .clickable { selectedAccent = preset.argb },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            Icons.Rounded.Check,
                                            contentDescription = preset.name,
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Live content toggle
                if (tile.kind == TileKind.APP) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Live Tile updates", fontSize = 14.sp, color = Color.White)
                            Text(
                                "Rotate notifications, photos, calendar & media when permitted",
                                fontSize = 11.sp,
                                color = Color.White.copy(alpha = 0.6f),
                            )
                        }
                        Switch(
                            checked = showLiveContent,
                            onCheckedChange = { showLiveContent = it },
                        )
                    }
                }

                // Folder apps manager trigger
                if (tile.kind == TileKind.FOLDER && onManageFolderApps != null) {
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onManageFolderApps()
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Folder,
                            contentDescription = null,
                            tint = globalAccentColor,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Manage folder apps (${tile.folderAppKeys.size})",
                            color = Color.White,
                        )
                    }
                }

                // Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = {
                            onUnpin()
                            onDismiss()
                        },
                    ) {
                        Text("Unpin", color = Color(0xFFFF6B6B))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onDismiss) {
                            Text("Cancel", color = Color.White)
                        }
                        Button(
                            onClick = {
                                onSave(selectedSize, customLabel, selectedAccent, showLiveContent)
                                onDismiss()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = globalAccentColor),
                        ) {
                            Text("Save", color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WinChairAppPickerDialog(
    apps: List<WinChairAppEntry>,
    pinnedKeys: Set<String>,
    accentColor: Color,
    useMonochrome: Boolean = true,
    onDismiss: () -> Unit,
    onPick: (WinChairAppEntry) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(apps, query) {
        if (query.isBlank()) {
            apps
        } else {
            apps.filter {
                it.label.contains(query, ignoreCase = true) ||
                    it.packageName.contains(query, ignoreCase = true)
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = Color(0xFA14161A),
            contentColor = Color.White,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
                .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(10.dp)),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Pin app to Start",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(bottom = 10.dp),
                )
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search apps...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = accentColor,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                )
                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    items(filtered, key = { it.componentKey }) { app ->
                        val isPinned = app.componentKey in pinnedKeys
                        val pickerBmp = if (useMonochrome && app.monoIconBitmap != null) app.monoIconBitmap else app.iconBitmap
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    onPick(app)
                                    onDismiss()
                                }
                                .padding(horizontal = 8.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(accentColor.copy(alpha = 0.88f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                pickerBmp?.let { bmp ->
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = app.label,
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = app.label,
                                color = Color.White,
                                fontSize = 14.sp,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (isPinned) {
                                Text(
                                    text = "Pinned",
                                    fontSize = 11.sp,
                                    color = accentColor,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class BuiltInTileOption(
    val kind: TileKind,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val tint: Color,
)

@Composable
fun WinChairBuiltInTileDialog(
    accentColor: Color,
    onDismiss: () -> Unit,
    onAddTile: (TileKind) -> Unit,
) {
    val options = remember(accentColor) {
        listOf(
            BuiltInTileOption(
                kind = TileKind.FOLDER,
                title = "Folder",
                subtitle = "Medium 2×2 · group many apps inside one Live Tile",
                icon = Icons.Rounded.Folder,
                tint = accentColor,
            ),
            BuiltInTileOption(
                kind = TileKind.CLOCK,
                title = "Clock & Date",
                subtitle = "Wide 4×2 · live time, date & next alarm",
                icon = Icons.Rounded.Schedule,
                tint = accentColor,
            ),
            BuiltInTileOption(
                kind = TileKind.PHOTOS,
                title = "Photos",
                subtitle = "Wide 4×2 · cycles recent gallery photos",
                icon = Icons.Rounded.PhotoLibrary,
                tint = Color(0xFF0078D4),
            ),
            BuiltInTileOption(
                kind = TileKind.CONTACTS,
                title = "People / Contacts",
                subtitle = "Medium 2×2 · animated photo & initials mosaic",
                icon = Icons.Rounded.Contacts,
                tint = Color(0xFF00A8A8),
            ),
            BuiltInTileOption(
                kind = TileKind.CALENDAR,
                title = "Calendar & Agenda",
                subtitle = "Medium 2×2 · today's date & upcoming events",
                icon = Icons.Rounded.CalendarMonth,
                tint = Color(0xFF3A7AFE),
            ),
            BuiltInTileOption(
                kind = TileKind.MEDIA,
                title = "Now Playing",
                subtitle = "Wide 4×2 · Spotify, YMusic, Poweramp & live controls",
                icon = Icons.Rounded.MusicNote,
                tint = Color(0xFF60A917),
            ),
            BuiltInTileOption(
                kind = TileKind.DEVICE_STATUS,
                title = "Device Status",
                subtitle = "Medium 2×2 · battery, RAM, Hz & storage",
                icon = Icons.Rounded.BatteryChargingFull,
                tint = Color(0xFF4CC2FF),
            ),
            BuiltInTileOption(
                kind = TileKind.STORAGE,
                title = "Storage",
                subtitle = "Medium 2×2 · free & used space gauge",
                icon = Icons.Rounded.Storage,
                tint = Color(0xFF8FA6B2),
            ),
            BuiltInTileOption(
                kind = TileKind.FLASHLIGHT,
                title = "Flashlight",
                subtitle = "Small 1×1 · live one-tap torch toggle",
                icon = Icons.Rounded.FlashlightOn,
                tint = Color(0xFFFFC107),
            ),
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = Color(0xFA14161A),
            contentColor = Color.White,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 540.dp)
                .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(10.dp)),
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Add Live Tile", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = Color.White.copy(alpha = 0.75f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    options.forEach { option ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    onAddTile(option.kind)
                                    onDismiss()
                                }
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(option.tint.copy(alpha = 0.22f))
                                    .border(0.7.dp, option.tint.copy(alpha = 0.5f), RoundedCornerShape(6.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = option.icon,
                                    contentDescription = null,
                                    tint = option.tint,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = option.title,
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                                Text(
                                    text = option.subtitle,
                                    color = Color.White.copy(alpha = 0.62f),
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Iconic Windows 10 Mobile A–Z Jump Index overlay.
 * Active letters glow in the accent color; unavailable letters are dimmed.
 */
@Composable
fun WinChairAlphabetJumpOverlay(
    availableSections: Set<String>,
    accentColor: Color,
    cornerRadiusDp: Float,
    onSelectSection: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val allLetters = remember { listOf("#") + ('A'..'Z').map { it.toString() } }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xEE050608))
            .clickable(onClick = onDismiss)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 24.dp, vertical = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Text(
                text = "Jump to letter",
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 14.sp,
                style = MaterialTheme.typography.labelLarge,
            )
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(4.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                items(allLetters) { letter ->
                    val enabled = letter in availableSections
                    Box(
                        modifier = Modifier
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(cornerRadiusDp.dp))
                            .background(
                                if (enabled) accentColor.copy(alpha = 0.90f)
                                else Color.White.copy(alpha = 0.05f),
                            )
                            .border(
                                width = 1.dp,
                                color = if (enabled) Color.White.copy(alpha = 0.28f)
                                else Color.White.copy(alpha = 0.07f),
                                shape = RoundedCornerShape(cornerRadiusDp.dp),
                            )
                            .clickable(enabled = enabled) {
                                onSelectSection(letter)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = letter,
                            color = if (enabled) Color.White else Color.White.copy(alpha = 0.25f),
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Light,
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.12f))
                    .clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
            }
        }
    }
}

/**
 * Multi-select app picker for Windows 10 Mobile Start Live Folders.
 * Supports searching, selecting/deselecting any number of apps, and saving atomically.
 */
@Composable
fun WinChairFolderAppsDialog(
    folderTitle: String,
    apps: List<WinChairAppEntry>,
    selectedKeys: List<String>,
    accentColor: Color,
    useMonochrome: Boolean = true,
    onDismiss: () -> Unit,
    onSave: (List<String>) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var selection by remember(selectedKeys) { mutableStateOf(selectedKeys.toSet()) }
    val filtered = remember(apps, query) {
        if (query.isBlank()) {
            apps
        } else {
            apps.filter {
                it.label.contains(query, ignoreCase = true) ||
                    it.packageName.contains(query, ignoreCase = true)
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = Color(0xFA14161A),
            contentColor = Color.White,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp)
                .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(10.dp)),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = folderTitle,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${selection.size} app(s) selected",
                            fontSize = 11.sp,
                            color = accentColor,
                        )
                    }
                    if (selection.isNotEmpty()) {
                        TextButton(onClick = { selection = emptySet() }) {
                            Text("Clear", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                        }
                    }
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search apps...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = accentColor,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                )
                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    items(filtered, key = { it.componentKey }) { app ->
                        val checked = app.componentKey in selection
                        val pickerBmp = if (useMonochrome && app.monoIconBitmap != null) app.monoIconBitmap else app.iconBitmap
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (checked) accentColor.copy(alpha = 0.16f) else Color.Transparent)
                                .clickable {
                                    selection = if (checked) selection - app.componentKey else selection + app.componentKey
                                }
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { nowChecked ->
                                    selection = if (nowChecked) selection + app.componentKey else selection - app.componentKey
                                },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = accentColor,
                                    uncheckedColor = Color.White.copy(alpha = 0.5f),
                                    checkmarkColor = Color.White,
                                ),
                            )
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(accentColor.copy(alpha = 0.85f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                pickerBmp?.let { bmp ->
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = app.label,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = app.label,
                                color = Color.White,
                                fontSize = 14.sp,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(onClick = onDismiss) {
                        Text("Cancel", color = Color.White)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val ordered = selectedKeys.filter { it in selection } +
                                selection.filter { it !in selectedKeys }
                            onSave(ordered)
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                    ) {
                        Text("Save", color = Color.White)
                    }
                }
            }
        }
    }
}

/**
 * Lets the user pick an existing Start folder or create a new folder for an app.
 */
@Composable
fun WinChairChooseFolderDialog(
    app: WinChairAppEntry,
    folders: List<WinChairTile>,
    accentColor: Color,
    onDismiss: () -> Unit,
    onPickFolder: (WinChairTile) -> Unit,
    onCreateNewFolder: (String) -> Unit,
) {
    var newName by remember { mutableStateOf("Folder") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = Color(0xFA14161A),
            contentColor = Color.White,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 500.dp)
                .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(10.dp)),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Add \"${app.label}\" to folder",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (folders.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .heightIn(max = 220.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        folders.forEach { folder ->
                            val alreadyIn = app.componentKey in folder.folderAppKeys
                            val folderAccent = folder.accentColorArgb?.let { Color(it.toInt()) } ?: accentColor
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        onPickFolder(folder)
                                        onDismiss()
                                    }
                                    .padding(horizontal = 8.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Folder,
                                    contentDescription = null,
                                    tint = folderAccent,
                                    modifier = Modifier.size(22.dp),
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = folder.customLabel?.takeIf { it.isNotBlank() } ?: "Folder",
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    Text(
                                        text = "${folder.folderAppKeys.size} app(s)",
                                        color = Color.White.copy(alpha = 0.6f),
                                        fontSize = 11.sp,
                                    )
                                }
                                if (alreadyIn) {
                                    Text("Added", color = accentColor, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                }

                Text("Or create a new folder", fontSize = 12.sp, color = Color.White.copy(alpha = 0.7f))
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Folder name") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = accentColor,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                        focusedLabelColor = accentColor,
                        unfocusedLabelColor = Color.White.copy(alpha = 0.6f),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(onClick = onDismiss) {
                        Text("Cancel", color = Color.White)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            onCreateNewFolder(newName.trim().ifEmpty { "Folder" })
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                    ) {
                        Text("Create", color = Color.White)
                    }
                }
            }
        }
    }
}
