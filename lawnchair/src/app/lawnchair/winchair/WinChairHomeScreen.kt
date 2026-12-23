package app.lawnchair.winchair

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.provider.AlarmClock
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import app.lawnchair.theme.ThemeProvider
import app.lawnchair.theme.toAndroidColor
import app.lawnchair.ui.theme.getSystemAccent
import app.lawnchair.wallpaper.WallpaperManagerCompat
import com.android.launcher3.Launcher
import com.android.launcher3.widget.LauncherAppWidgetProviderInfo
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@Composable
fun WinChairHomeScreen(
    launcher: Launcher,
    store: WinChairStore,
    repository: WinChairAppsRepository,
    pagerState: PagerState,
    editMode: Boolean,
    onEditModeChange: (Boolean) -> Unit,
    showAlphabetJump: Boolean,
    onShowAlphabetJumpChange: (Boolean) -> Unit,
    onPickWidget: () -> Unit,
    onRemoveWidgetId: (Int) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenWinChairSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val settings by store.settings.collectAsState()
    val tiles by store.tiles.collectAsState()
    val recentLaunches by store.recentLaunches.collectAsState()
    val apps by repository.apps.collectAsState()
    val notifications by repository.notifications.collectAsState()
    val liveStatus by rememberDeviceLiveStatus(settings.liveRefreshIntervalSeconds)
    val scope = rememberCoroutineScope()

    val globalAccent = rememberResolvedAccentColor(settings)

    var contextMenuApp by remember { mutableStateOf<WinChairAppEntry?>(null) }
    var editingTile by remember { mutableStateOf<WinChairTile?>(null) }
    var showAppPicker by remember { mutableStateOf(false) }
    var showBuiltInPicker by remember { mutableStateOf(false) }
    var focusSearchTrigger by remember { mutableStateOf(0) }

    val appsByKey = remember(apps) { apps.associateBy { it.componentKey } }
    val pinnedKeys = remember(tiles) {
        tiles.filter { it.kind == TileKind.APP && it.componentKey != null }
            .mapNotNull { it.componentKey }
            .toSet()
    }

    // Dynamic translucent backdrop so Nothing Phone (1) wallpaper shines through Acrylic tiles,
    // or pure OLED black when backdrop is disabled.
    val backdropColor = if (settings.showWallpaperBackdrop) {
        Color.Black.copy(alpha = settings.startBackdropDim.coerceIn(0f, 0.92f))
    } else if (settings.oledBlackWhenOpaque) {
        Color.Black
    } else {
        Color(0xFF0C0E12)
    }

    val safeTopPadding = WindowInsets.statusBars.union(WindowInsets.displayCutout)
        .asPaddingValues()
        .calculateTopPadding()
    val safeBottomPadding = WindowInsets.navigationBars.union(WindowInsets.ime)
        .asPaddingValues()
        .calculateBottomPadding()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backdropColor),
    ) {
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            userScrollEnabled = !editMode,
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            when (page) {
                0 -> StartLiveTilePage(
                    launcher = launcher,
                    tiles = tiles,
                    appsByKey = appsByKey,
                    notifications = notifications,
                    liveStatus = liveStatus,
                    settings = settings,
                    globalAccent = globalAccent,
                    editMode = editMode,
                    topPadding = safeTopPadding,
                    bottomPadding = safeBottomPadding,
                    onEnterEditMode = { onEditModeChange(true) },
                    onExitEditMode = { onEditModeChange(false) },
                    onLaunchApp = { repository.launchApp(it) },
                    onLaunchPackage = { repository.launchPackage(it) },
                    onSwapTiles = { fromId, toId -> store.swapTiles(fromId, toId) },
                    onCycleTileSize = { store.cycleTileSize(it) },
                    onEditTile = { editingTile = it },
                    onUnpinTile = { tileId ->
                        val removed = store.unpinTile(tileId)
                        if (removed != null && removed.kind == TileKind.WIDGET && removed.appWidgetId > 0) {
                            onRemoveWidgetId(removed.appWidgetId)
                        }
                    },
                    onOpenAllApps = {
                        scope.launch { pagerState.animateScrollToPage(1) }
                    },
                    onOpenSearch = {
                        focusSearchTrigger++
                        scope.launch { pagerState.animateScrollToPage(1) }
                    },
                    onAddAppClick = { showAppPicker = true },
                    onAddWidgetClick = onPickWidget,
                    onAddBuiltInClick = { showBuiltInPicker = true },
                    onOpenSettings = onOpenSettings,
                    onOpenWinChairSettings = onOpenWinChairSettings,
                )

                else -> AppListPage(
                    apps = apps,
                    pinnedKeys = pinnedKeys,
                    recentLaunches = recentLaunches,
                    notifications = notifications,
                    settings = settings,
                    globalAccent = globalAccent,
                    topPadding = safeTopPadding,
                    bottomPadding = safeBottomPadding,
                    focusSearchTrigger = focusSearchTrigger,
                    showAlphabetJump = showAlphabetJump,
                    onShowAlphabetJumpChange = onShowAlphabetJumpChange,
                    onBackToStart = {
                        scope.launch { pagerState.animateScrollToPage(0) }
                    },
                    onToggleShowHidden = {
                        store.updateSettings { it.copy(showHiddenAppsInAppList = !it.showHiddenAppsInAppList) }
                    },
                    onLaunchApp = { repository.launchApp(it) },
                    onLongPressApp = { contextMenuApp = it },
                    onOpenSettings = onOpenWinChairSettings,
                )
            }
        }

        // Subtle bottom vignette + frosted pill indicator so dots never clash with colored tiles
        if (!editMode && pagerState.currentPage == 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.58f),
                            ),
                        ),
                    )
                    .padding(top = 18.dp, bottom = safeBottomPadding + 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.48f))
                        .border(0.6.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(2) { index ->
                        val active = pagerState.currentPage == index
                        Box(
                            modifier = Modifier
                                .size(width = if (active) 16.dp else 5.dp, height = 5.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) Color.White else Color.White.copy(alpha = 0.38f),
                                ),
                        )
                    }
                }
            }
        }
    }

    // Long-press AppList context sheet
    contextMenuApp?.let { app ->
        val pinnedTile = tiles.firstOrNull { it.kind == TileKind.APP && it.componentKey == app.componentKey }
        WinChairAppContextSheet(
            app = app,
            isPinned = pinnedTile != null,
            accentColor = globalAccent,
            cornerRadiusDp = settings.cornerRadiusDp,
            useMonochrome = settings.monochromeTileIcons,
            onDismiss = { contextMenuApp = null },
            onPinToggle = {
                if (pinnedTile != null) {
                    store.unpinTile(pinnedTile.id)
                } else {
                    store.pinApp(app)
                }
            },
            onCustomizeTile = {
                val target = pinnedTile ?: store.pinApp(app)
                editingTile = target
            },
            onAppInfo = { repository.openAppInfo(app) },
            onToggleHide = { repository.toggleHidden(app) },
            onUninstall = { repository.uninstallApp(app) },
            onOpenSettings = onOpenWinChairSettings,
        )
    }

    // Tile customize dialog
    editingTile?.let { tile ->
        val appForTile = tile.componentKey?.let { appsByKey[it] }
        val defaultLabel = when (tile.kind) {
            TileKind.CLOCK -> "Clock & Date"
            TileKind.DEVICE_STATUS -> "Device Status"
            TileKind.WIDGET -> tile.customLabel ?: "Widget"
            TileKind.APP -> appForTile?.label ?: tile.packageName ?: "App"
        }
        val previewBmp = if (settings.monochromeTileIcons && appForTile?.monoIconBitmap != null) {
            appForTile.monoIconBitmap
        } else {
            appForTile?.iconBitmap
        }
        WinChairTileCustomizeDialog(
            tile = tile,
            defaultLabel = defaultLabel,
            globalAccentColor = globalAccent,
            previewBitmap = previewBmp,
            cornerRadiusDp = settings.cornerRadiusDp,
            onDismiss = { editingTile = null },
            onSave = { size, label, accent, showLive ->
                store.customizeTile(tile.id, size, label, accent, showLive)
            },
            onUnpin = {
                val removed = store.unpinTile(tile.id)
                if (removed != null && removed.kind == TileKind.WIDGET && removed.appWidgetId > 0) {
                    onRemoveWidgetId(removed.appWidgetId)
                }
            },
        )
    }

    if (showAppPicker) {
        WinChairAppPickerDialog(
            apps = apps.filter { !it.isHidden },
            pinnedKeys = pinnedKeys,
            accentColor = globalAccent,
            useMonochrome = settings.monochromeTileIcons,
            onDismiss = { showAppPicker = false },
            onPick = { app -> store.pinApp(app) },
        )
    }

    if (showBuiltInPicker) {
        WinChairBuiltInTileDialog(
            accentColor = globalAccent,
            onDismiss = { showBuiltInPicker = false },
            onAddClock = { store.addBuiltInTile(TileKind.CLOCK, TileSize.WIDE) },
            onAddDeviceStatus = { store.addBuiltInTile(TileKind.DEVICE_STATUS, TileSize.MEDIUM) },
        )
    }
}

@Composable
private fun rememberResolvedAccentColor(settings: WinChairSettings): Color {
    val context = LocalContext.current
    var wallpaperPrimary by remember { mutableStateOf<Int?>(null) }

    DisposableEffect(context, settings.accentSource) {
        val compat = runCatching { WallpaperManagerCompat.INSTANCE.get(context) }.getOrNull()
        wallpaperPrimary = runCatching { compat?.wallpaperColors?.primaryColor }.getOrNull()
        val listener = object : WallpaperManagerCompat.OnColorsChangedListener {
            override fun onColorsChanged() {
                wallpaperPrimary = runCatching { compat?.wallpaperColors?.primaryColor }.getOrNull()
            }
        }
        if (compat != null && settings.accentSource == AccentSource.WALLPAPER) {
            compat.addOnChangeListener(listener)
        }
        onDispose {
            compat?.removeOnChangeListener(listener)
        }
    }

    return remember(settings.accentSource, settings.accentColorArgb, wallpaperPrimary) {
        when (settings.accentSource) {
            AccentSource.PRESET -> Color(settings.accentColorArgb.toInt())
            AccentSource.WALLPAPER -> {
                val wp = wallpaperPrimary
                if (wp != null && wp != 0) Color(wp) else Color(settings.accentColorArgb.toInt())
            }
            AccentSource.SYSTEM -> {
                val sys: Int? = runCatching {
                    ThemeProvider.INSTANCE.get(context).colorScheme.accent1[500]?.toAndroidColor()
                }.getOrNull() ?: runCatching {
                    context.getSystemAccent(darkTheme = true)
                }.getOrNull()
                if (sys != null && sys != 0) Color(sys) else Color(settings.accentColorArgb.toInt())
            }
        }
    }
}

@Composable
private fun StartLiveTilePage(
    launcher: Launcher,
    tiles: List<WinChairTile>,
    appsByKey: Map<String, WinChairAppEntry>,
    notifications: Map<String, PackageNotificationSummary>,
    liveStatus: DeviceLiveStatus,
    settings: WinChairSettings,
    globalAccent: Color,
    editMode: Boolean,
    topPadding: Dp,
    bottomPadding: Dp,
    onEnterEditMode: () -> Unit,
    onExitEditMode: () -> Unit,
    onLaunchApp: (WinChairAppEntry) -> Unit,
    onLaunchPackage: (String) -> Unit,
    onSwapTiles: (String, String) -> Unit,
    onCycleTileSize: (String) -> Unit,
    onEditTile: (WinChairTile) -> Unit,
    onUnpinTile: (String) -> Unit,
    onOpenAllApps: () -> Unit,
    onOpenSearch: () -> Unit,
    onAddAppClick: () -> Unit,
    onAddWidgetClick: () -> Unit,
    onAddBuiltInClick: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenWinChairSettings: () -> Unit,
) {
    val scrollState = rememberScrollState()
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val gap = settings.tileGapDp.dp
    val sidePadding = 12.dp
    val columns = settings.columns.coerceIn(4, 6)
    val packed = remember(tiles, columns) {
        WinChairTileGridEngine.pack(tiles, columns)
    }

    var draggingTileId by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    var unitPxCached by remember { mutableFloatStateOf(0f) }
    var headerHeightPx by remember { mutableFloatStateOf(0f) }

    // Gentle row-snap settle relative to the Start header so snapping never clips the header.
    LaunchedEffect(scrollState.isScrollInProgress, unitPxCached, headerHeightPx, draggingTileId) {
        if (!scrollState.isScrollInProgress && draggingTileId == null && unitPxCached > 0f) {
            val rowStep = unitPxCached + with(density) { gap.toPx() }
            if (rowStep > 1f && scrollState.value > 0 && scrollState.value < scrollState.maxValue) {
                val anchor = if (settings.showStartHeader) headerHeightPx else 0f
                val nearest = if (scrollState.value < anchor * 0.65f) {
                    0
                } else {
                    (anchor + ((scrollState.value - anchor) / rowStep).roundToInt() * rowStep)
                        .roundToInt()
                        .coerceIn(0, scrollState.maxValue)
                }
                if (kotlin.math.abs(nearest - scrollState.value) in 4..(rowStep * 0.45f).toInt()) {
                    scrollState.animateScrollTo(
                        nearest,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    )
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(editMode) {
                    if (editMode) {
                        detectTapGestures(onTap = { onExitEditMode() })
                    }
                }
                .verticalScroll(scrollState, enabled = draggingTileId == null)
                .padding(
                    start = sidePadding,
                    end = sidePadding,
                    top = topPadding + 6.dp,
                    bottom = bottomPadding + if (editMode) 96.dp else 52.dp,
                ),
        ) {
            if (settings.showStartHeader) {
                Column(
                    modifier = Modifier.onSizeChanged { headerHeightPx = it.height.toFloat() },
                ) {
                    StartHeaderBar(
                        liveStatus = liveStatus,
                        globalAccent = globalAccent,
                        editMode = editMode,
                        onSearch = onOpenSearch,
                        onToggleEdit = { if (editMode) onExitEditMode() else onEnterEditMode() },
                        onOpenSettings = onOpenWinChairSettings,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }

            if (packed.placements.isEmpty()) {
                EmptyStartPlaceholder(
                    accentColor = globalAccent,
                    onAddApp = onAddAppClick,
                    onAddBuiltIn = onAddBuiltInClick,
                    onOpenAllApps = onOpenAllApps,
                )
            } else {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val gapPx = with(density) { gap.toPx() }
                    val maxWidthPx = with(density) { maxWidth.toPx() }
                    val unitPx = ((maxWidthPx - gapPx * (columns - 1)) / columns).coerceAtLeast(36f)
                    val unitDp = with(density) { unitPx.toDp() }
                    unitPxCached = unitPx
                    val stepPx = unitPx + gapPx
                    val totalHeightDp = with(density) {
                        (packed.totalRows * unitPx + (packed.totalRows - 1).coerceAtLeast(0) * gapPx).toDp()
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(totalHeightDp),
                    ) {
                        packed.placements.forEach { placement ->
                            val tile = placement.tile
                            val isDragging = draggingTileId == tile.id
                            val baseX = placement.column * stepPx
                            val baseY = placement.row * stepPx
                            val tileW = with(density) { (placement.spanX * unitPx + (placement.spanX - 1) * gapPx).toDp() }
                            val tileH = with(density) { (placement.spanY * unitPx + (placement.spanY - 1) * gapPx).toDp() }

                            val animatedX by animateFloatAsState(
                                targetValue = baseX,
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                label = "tileX_${tile.id}",
                            )
                            val animatedY by animateFloatAsState(
                                targetValue = baseY,
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                label = "tileY_${tile.id}",
                            )
                            val scale by animateFloatAsState(
                                targetValue = when {
                                    isDragging -> 1.04f
                                    editMode -> 0.965f
                                    else -> 1f
                                },
                                label = "tileScale_${tile.id}",
                            )

                            val appEntry = tile.componentKey?.let { appsByKey[it] }
                            val notifSummary = tile.packageName?.let { notifications[it] }

                            val currentPlacements by rememberUpdatedState(packed.placements)
                            val currentPlacement by rememberUpdatedState(placement)
                            val currentBaseX by rememberUpdatedState(baseX)
                            val currentBaseY by rememberUpdatedState(baseY)

                            Box(
                                modifier = Modifier
                                    .offset {
                                        if (isDragging) {
                                            IntOffset(
                                                (baseX + dragOffset.x).roundToInt(),
                                                (baseY + dragOffset.y).roundToInt(),
                                            )
                                        } else {
                                            IntOffset(animatedX.roundToInt(), animatedY.roundToInt())
                                        }
                                    }
                                    .zIndex(if (isDragging) 20f else 1f)
                                    .width(tileW)
                                    .height(tileH)
                                    .graphicsLayer {
                                        scaleX = scale
                                        scaleY = scale
                                        alpha = if (isDragging) 0.92f else 1f
                                    }
                                    .pointerInput(editMode, tile.id) {
                                        if (!editMode) return@pointerInput
                                        detectDragGestures(
                                            onDragStart = {
                                                draggingTileId = tile.id
                                                dragOffset = Offset.Zero
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            },
                                            onDragEnd = {
                                                draggingTileId = null
                                                dragOffset = Offset.Zero
                                            },
                                            onDragCancel = {
                                                draggingTileId = null
                                                dragOffset = Offset.Zero
                                            },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                dragOffset += dragAmount
                                                val p = currentPlacement
                                                val placementsNow = currentPlacements
                                                val centerX = currentBaseX + dragOffset.x + (p.spanX * unitPx) / 2f
                                                val centerY = currentBaseY + dragOffset.y + (p.spanY * unitPx) / 2f
                                                val target = placementsNow.firstOrNull { other ->
                                                    if (other.tile.id == tile.id) return@firstOrNull false
                                                    val ox = other.column * stepPx
                                                    val oy = other.row * stepPx
                                                    val ow = other.spanX * unitPx + (other.spanX - 1) * gapPx
                                                    val oh = other.spanY * unitPx + (other.spanY - 1) * gapPx
                                                    centerX in ox..(ox + ow) && centerY in oy..(oy + oh)
                                                }
                                                if (target != null) {
                                                    dragOffset -= Offset(
                                                        (target.column - p.column) * stepPx,
                                                        (target.row - p.row) * stepPx,
                                                    )
                                                    onSwapTiles(tile.id, target.tile.id)
                                                }
                                            },
                                        )
                                    },
                            ) {
                                LiveTileCard(
                                    launcher = launcher,
                                    tile = tile,
                                    appEntry = appEntry,
                                    notifSummary = notifSummary,
                                    liveStatus = liveStatus,
                                    settings = settings,
                                    globalAccent = globalAccent,
                                    editMode = editMode,
                                    onClick = {
                                        if (editMode) {
                                            onEditTile(tile)
                                        } else {
                                            when (tile.kind) {
                                                TileKind.APP -> {
                                                    if (appEntry != null) {
                                                        onLaunchApp(appEntry)
                                                    } else if (tile.packageName != null) {
                                                        onLaunchPackage(tile.packageName)
                                                    }
                                                }
                                                TileKind.CLOCK -> {
                                                    val opened = runCatching {
                                                        launcher.startActivity(
                                                            Intent(AlarmClock.ACTION_SHOW_ALARMS)
                                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                                        )
                                                    }.isSuccess
                                                    if (!opened) {
                                                        onLaunchPackage("com.google.android.deskclock")
                                                    }
                                                }
                                                TileKind.DEVICE_STATUS -> onOpenSettings()
                                                TileKind.WIDGET -> Unit
                                            }
                                        }
                                    },
                                    onLongClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        if (!editMode) onEnterEditMode()
                                    },
                                    onUnpin = { onUnpinTile(tile.id) },
                                    onCycleSize = { onCycleTileSize(tile.id) },
                                    onCustomize = { onEditTile(tile) },
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Authentic Windows 10 Mobile "All apps →" footer button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(settings.cornerRadiusDp.dp))
                    .clickable(onClick = onOpenAllApps)
                    .padding(vertical = 12.dp, horizontal = 4.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "All apps",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Light,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .border(1.2.dp, Color.White.copy(alpha = 0.8f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "All apps",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }

        // Edit Mode floating Fluent toolbar
        AnimatedVisibility(
            visible = editMode,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 12.dp)
                .padding(bottom = bottomPadding + 12.dp),
        ) {
            Surface(
                color = Color(0xEC16191F),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(10.dp)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    EditBarButton(icon = Icons.Rounded.Add, label = "App", onClick = onAddAppClick)
                    EditBarButton(icon = Icons.Rounded.Widgets, label = "Widget", onClick = onAddWidgetClick)
                    EditBarButton(icon = Icons.Rounded.Schedule, label = "Live", onClick = onAddBuiltInClick)
                    EditBarButton(icon = Icons.Rounded.Settings, label = "Style", onClick = onOpenWinChairSettings)
                    EditBarButton(
                        icon = Icons.Rounded.Check,
                        label = "Done",
                        tint = globalAccent,
                        onClick = onExitEditMode,
                    )
                }
            }
        }
    }
}

@Composable
private fun EditBarButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color = Color.White,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = label, color = tint, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun StartHeaderBar(
    liveStatus: DeviceLiveStatus,
    globalAccent: Color,
    editMode: Boolean,
    onSearch: () -> Unit,
    onToggleEdit: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column {
            Text(
                text = if (editMode) "Arrange tiles" else "Start",
                color = Color.White,
                fontSize = 24.sp,
                fontWeight = FontWeight.Light,
                letterSpacing = (-0.5).sp,
            )
            Text(
                text = if (editMode) {
                    "Drag to reorder · Tap tile to customize"
                } else {
                    "${liveStatus.dayOfWeek}, ${liveStatus.dateText}"
                },
                color = Color.White.copy(alpha = 0.68f),
                fontSize = 12.sp,
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            HeaderIconButton(Icons.Rounded.Search, "Search apps", onClick = onSearch)
            HeaderIconButton(
                icon = if (editMode) Icons.Rounded.Check else Icons.Rounded.Edit,
                contentDescription = if (editMode) "Done editing" else "Edit tiles",
                tint = if (editMode) globalAccent else Color.White.copy(alpha = 0.9f),
                onClick = onToggleEdit,
            )
            HeaderIconButton(Icons.Rounded.Settings, "WinChair settings", onClick = onOpenSettings)
        }
    }
}

@Composable
private fun HeaderIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    tint: Color = Color.White.copy(alpha = 0.9f),
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .padding(start = 4.dp)
            .size(36.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.08f))
            .border(0.6.dp, Color.White.copy(alpha = 0.14f), CircleShape),
    ) {
        Icon(imageVector = icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun EmptyStartPlaceholder(
    accentColor: Color,
    onAddApp: () -> Unit,
    onAddBuiltIn: () -> Unit,
    onOpenAllApps: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 64.dp, horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            Icons.Rounded.PushPin,
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(40.dp),
        )
        Text("Your Start screen is empty", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Light)
        Text(
            "Pin apps, widgets, or live tiles to build your Windows-style grid.",
            color = Color.White.copy(alpha = 0.65f),
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(accentColor)
                    .clickable(onClick = onAddApp)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Text("Pin App", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.White.copy(alpha = 0.14f))
                    .clickable(onClick = onAddBuiltIn)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Text("Live Tile", color = Color.White, fontSize = 13.sp)
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.White.copy(alpha = 0.14f))
                    .clickable(onClick = onOpenAllApps)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Text("All apps", color = Color.White, fontSize = 13.sp)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LiveTileCard(
    launcher: Launcher,
    tile: WinChairTile,
    appEntry: WinChairAppEntry?,
    notifSummary: PackageNotificationSummary?,
    liveStatus: DeviceLiveStatus,
    settings: WinChairSettings,
    globalAccent: Color,
    editMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onUnpin: () -> Unit,
    onCycleSize: () -> Unit,
    onCustomize: () -> Unit,
) {
    val shape = RoundedCornerShape(settings.cornerRadiusDp.dp)
    val baseColor = tile.accentColorArgb?.let { Color(it.toInt()) } ?: globalAccent
    val effectiveAlpha = if (settings.acrylicEnabled) {
        settings.tileOpacity.coerceIn(0.22f, 1f)
    } else {
        1f
    }

    val tileBackgroundBrush = remember(baseColor, effectiveAlpha, tile.kind) {
        if (tile.kind == TileKind.WIDGET) {
            Brush.verticalGradient(
                listOf(
                    Color(0xFF1A1E24).copy(alpha = effectiveAlpha.coerceAtLeast(0.58f)),
                    Color(0xFF111419).copy(alpha = effectiveAlpha.coerceAtLeast(0.68f)),
                ),
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    baseColor.copy(alpha = (effectiveAlpha + 0.08f).coerceAtMost(1f)),
                    baseColor.copy(alpha = effectiveAlpha),
                ),
            )
        }
    }

    val borderBrush = remember(settings.fluentBorderHighlight, editMode) {
        when {
            editMode -> SolidColor(Color.White.copy(alpha = 0.65f))
            settings.fluentBorderHighlight -> Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = 0.34f),
                    Color.White.copy(alpha = 0.08f),
                ),
            )
            else -> SolidColor(Color.Transparent)
        }
    }

    val displayLabel = tile.customLabel?.takeIf { it.isNotBlank() }
        ?: appEntry?.label
        ?: when (tile.kind) {
            TileKind.CLOCK -> "Clock"
            TileKind.DEVICE_STATUS -> "Device"
            TileKind.WIDGET -> "Widget"
            TileKind.APP -> tile.packageName?.substringAfterLast('.') ?: "App"
        }

    val showNotifSnippet = tile.kind == TileKind.APP &&
        tile.showLiveContent &&
        settings.showLiveTileSnippets &&
        tile.size != TileSize.SMALL &&
        notifSummary != null &&
        (!notifSummary.latestTitle.isNullOrBlank() || !notifSummary.latestText.isNullOrBlank())

    // Stagger live tile flip phase by tile hash so tiles feel organically alive rather than robotic.
    val phaseOffset = remember(tile.id) { kotlin.math.abs(tile.id.hashCode()) % 2 }
    val showSnippetFrame = showNotifSnippet && ((liveStatus.tickCount + phaseOffset) % 2L == 1L)

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && !editMode) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessHigh),
        label = "pressScale_${tile.id}",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(shape)
            .background(tileBackgroundBrush)
            .border(
                width = if (editMode) 1.5.dp else 0.85.dp,
                brush = borderBrush,
                shape = shape,
            )
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick,
            ),
    ) {
        when (tile.kind) {
            TileKind.CLOCK -> ClockLiveTileContent(
                liveStatus = liveStatus,
                size = tile.size,
                label = displayLabel,
            )

            TileKind.DEVICE_STATUS -> DeviceStatusLiveTileContent(
                liveStatus = liveStatus,
                size = tile.size,
                label = displayLabel,
            )

            TileKind.WIDGET -> Box(modifier = Modifier.fillMaxSize()) {
                WidgetTileContent(
                    launcher = launcher,
                    appWidgetId = tile.appWidgetId,
                    label = displayLabel,
                )
                if (editMode) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.22f))
                            .combinedClickable(
                                onClick = onClick,
                                onLongClick = onLongClick,
                            ),
                    )
                }
            }

            TileKind.APP -> {
                AnimatedContent(
                    targetState = showSnippetFrame,
                    transitionSpec = {
                        (slideInVertically { height -> height } + fadeIn()) togetherWith
                            (slideOutVertically { height -> -height } + fadeOut())
                    },
                    label = "liveTile_${tile.id}",
                ) { showingSnippet ->
                    if (showingSnippet && notifSummary != null) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.9f),
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = notifSummary.latestTitle ?: displayLabel,
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = notifSummary.latestText ?: "${notifSummary.count} notification(s)",
                                color = Color.White.copy(alpha = 0.88f),
                                fontSize = if (tile.size == TileSize.LARGE) 15.sp else 12.sp,
                                maxLines = if (tile.size == TileSize.LARGE) 6 else 3,
                                overflow = TextOverflow.Ellipsis,
                                lineHeight = 16.sp,
                            )
                            Text(
                                text = displayLabel,
                                color = Color.White.copy(alpha = 0.72f),
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    } else {
                        AppTileIconContent(
                            appEntry = appEntry,
                            label = displayLabel,
                            size = tile.size,
                            useMonochrome = settings.monochromeTileIcons,
                        )
                    }
                }
            }
        }

        // Subtle Windows 11 Fluent glass sheen along top edge
        if (tile.kind != TileKind.WIDGET && settings.fluentBorderHighlight) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.13f),
                                Color.Transparent,
                            ),
                        ),
                    ),
            )
        }

        // Notification badge pill (top-right) when not in Edit Mode
        if (!editMode && settings.showNotificationBadges && notifSummary != null && notifSummary.count > 0) {
            val badgeText = if (notifSummary.count > 99) "99+" else notifSummary.count.toString()
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .background(Color.Black.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                    .border(0.8.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 6.dp, vertical = 1.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = badgeText,
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        // Edit Mode controls: unpin (top-right), resize (bottom-right), customize (bottom-left)
        if (editMode) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(Color(0xE6000000))
                    .border(1.dp, Color.White.copy(alpha = 0.8f), CircleShape)
                    .clickable(onClick = onUnpin),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Unpin", tint = Color.White, modifier = Modifier.size(14.dp))
            }

            if (tile.size != TileSize.SMALL) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(4.dp)
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(Color(0xCC000000))
                        .border(1.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                        .clickable(onClick = onCustomize),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Customize", tint = Color.White, modifier = Modifier.size(13.dp))
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(4.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xE6000000))
                    .border(1.dp, Color.White.copy(alpha = 0.8f), RoundedCornerShape(12.dp))
                    .clickable(onClick = onCycleSize)
                    .padding(horizontal = if (tile.size == TileSize.SMALL) 4.dp else 6.dp, vertical = 3.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (tile.size == TileSize.SMALL) {
                    Icon(
                        Icons.Rounded.OpenInFull,
                        contentDescription = "Resize",
                        tint = Color.White,
                        modifier = Modifier.size(12.dp),
                    )
                } else {
                    Text(
                        text = tile.size.shortLabel,
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun AppTileIconContent(
    appEntry: WinChairAppEntry?,
    label: String,
    size: TileSize,
    useMonochrome: Boolean,
) {
    val activeBitmap = if (useMonochrome && appEntry?.monoIconBitmap != null) {
        appEntry.monoIconBitmap
    } else {
        appEntry?.iconBitmap
    }
    val iconSize = when (size) {
        TileSize.SMALL -> if (useMonochrome && appEntry?.monoIconBitmap != null) 34.dp else 32.dp
        TileSize.MEDIUM -> if (useMonochrome && appEntry?.monoIconBitmap != null) 64.dp else 56.dp
        TileSize.WIDE -> if (useMonochrome && appEntry?.monoIconBitmap != null) 70.dp else 62.dp
        TileSize.LARGE -> if (useMonochrome && appEntry?.monoIconBitmap != null) 92.dp else 80.dp
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (activeBitmap != null) {
            Image(
                bitmap = activeBitmap.asImageBitmap(),
                contentDescription = label,
                modifier = Modifier
                    .size(iconSize)
                    .align(Alignment.Center)
                    .offset(y = if (size == TileSize.SMALL) 0.dp else (-8).dp),
            )
        } else {
            Text(
                text = label.take(2).uppercase(),
                color = Color.White,
                fontSize = if (size == TileSize.SMALL) 16.sp else 30.sp,
                fontWeight = FontWeight.Light,
                modifier = Modifier.align(Alignment.Center),
            )
        }

        if (size != TileSize.SMALL) {
            Text(
                text = label,
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(horizontal = 10.dp, vertical = 7.dp),
            )
        }
    }
}

@Composable
private fun ClockLiveTileContent(
    liveStatus: DeviceLiveStatus,
    size: TileSize,
    label: String,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(if (size == TileSize.SMALL) 4.dp else 12.dp),
    ) {
        if (size == TileSize.SMALL) {
            Text(
                text = liveStatus.timeText,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Light,
                modifier = Modifier.align(Alignment.Center),
            )
        } else {
            Column(modifier = Modifier.align(Alignment.CenterStart)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = liveStatus.timeText,
                        color = Color.White,
                        fontSize = when (size) {
                            TileSize.WIDE -> 48.sp
                            TileSize.LARGE -> 64.sp
                            else -> 32.sp
                        },
                        fontWeight = FontWeight.Thin,
                        lineHeight = 52.sp,
                    )
                    if (liveStatus.amPmText.isNotEmpty()) {
                        Text(
                            text = " ${liveStatus.amPmText}",
                            color = Color.White.copy(alpha = 0.78f),
                            fontSize = if (size == TileSize.MEDIUM) 12.sp else 16.sp,
                            fontWeight = FontWeight.Light,
                            modifier = Modifier.padding(bottom = 6.dp),
                        )
                    }
                }
                Text(
                    text = "${liveStatus.dayOfWeek}, ${liveStatus.dateText}",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = if (size == TileSize.MEDIUM) 12.sp else 15.sp,
                    fontWeight = FontWeight.Light,
                )
            }
            if (liveStatus.batteryPercent >= 0 && size != TileSize.MEDIUM) {
                Row(
                    modifier = Modifier.align(Alignment.TopEnd),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(
                        imageVector = if (liveStatus.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "${liveStatus.batteryPercent}%",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
            Text(
                text = label,
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 11.sp,
                modifier = Modifier.align(Alignment.BottomStart),
            )
            liveStatus.nextAlarmText?.let { alarm ->
                if (size != TileSize.MEDIUM) {
                    Row(
                        modifier = Modifier.align(Alignment.BottomEnd),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Alarm,
                            contentDescription = "Next alarm",
                            tint = Color.White.copy(alpha = 0.78f),
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = alarm,
                            color = Color.White.copy(alpha = 0.78f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DeviceStatusLiveTileContent(
    liveStatus: DeviceLiveStatus,
    size: TileSize,
    label: String,
) {
    val pct = liveStatus.batteryPercent.coerceIn(0, 100)
    val gaugeColor = when {
        liveStatus.isCharging -> Color(0xFF7EE787)
        liveStatus.batteryPercent in 0..20 -> Color(0xFFFF6B6B)
        else -> Color(0xFF4CC2FF)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(if (size == TileSize.SMALL) 4.dp else 11.dp),
    ) {
        if (size == TileSize.SMALL) {
            Text(
                text = if (liveStatus.batteryPercent >= 0) "$pct%" else "--",
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.align(Alignment.Center),
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopStart),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = if (liveStatus.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                        contentDescription = null,
                        tint = gaugeColor,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = if (liveStatus.batteryPercent >= 0) "$pct%" else "--",
                        color = Color.White,
                        fontSize = if (size == TileSize.LARGE) 40.sp else 28.sp,
                        fontWeight = FontWeight.Light,
                    )
                }
                Text(
                    text = buildString {
                        append(if (liveStatus.isCharging) "Charging" else "Battery")
                        liveStatus.batteryTempC?.let { temp ->
                            append(" · ${"%.1f".format(temp)}°C")
                        }
                    },
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 11.sp,
                )
                if (liveStatus.batteryPercent >= 0) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.14f)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(pct / 100f)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(gaugeColor),
                        )
                    }
                }
                val metrics = listOfNotNull(
                    if (liveStatus.ramUsedPercent >= 0) "RAM ${liveStatus.ramUsedPercent}%" else null,
                    if (liveStatus.refreshRateHz > 0) "${liveStatus.refreshRateHz}Hz" else null,
                ).joinToString(" · ")
                if (metrics.isNotEmpty()) {
                    Text(
                        text = metrics,
                        color = Color.White.copy(alpha = 0.80f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
                if (size != TileSize.MEDIUM && liveStatus.ramSummary.isNotEmpty()) {
                    Text(
                        text = "Memory ${liveStatus.ramSummary}",
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 11.sp,
                    )
                }
            }
            Text(
                text = label,
                color = Color.White.copy(alpha = 0.82f),
                fontSize = 12.sp,
                modifier = Modifier.align(Alignment.BottomStart),
            )
        }
    }
}

@Composable
private fun WidgetTileContent(
    launcher: Launcher,
    appWidgetId: Int,
    label: String,
) {
    val context = LocalContext.current
    val providerInfo = remember(appWidgetId) {
        if (appWidgetId <= 0) {
            null
        } else {
            runCatching {
                val awm = AppWidgetManager.getInstance(context)
                val info = awm.getAppWidgetInfo(appWidgetId)
                info?.let { LauncherAppWidgetProviderInfo.fromProviderInfo(context, it) }
            }.getOrNull()
        }
    }

    if (providerInfo == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Rounded.Widgets, contentDescription = null, tint = Color.White.copy(alpha = 0.6f))
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Widget unavailable ($label)",
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center,
                )
            }
        }
        return
    }

    AndroidView(
        factory = { ctx ->
            val container = FrameLayout(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
            }
            runCatching {
                val hostView = launcher.appWidgetHolder.createView(appWidgetId, providerInfo)
                hostView.layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT,
                )
                container.addView(hostView)
            }
            container
        },
        modifier = Modifier.fillMaxSize(),
    )
}

private sealed interface AppListItem {
    val key: String

    data class Header(val letter: String) : AppListItem {
        override val key: String = "header_$letter"
    }

    data class RowItem(val app: WinChairAppEntry) : AppListItem {
        override val key: String = "app_${app.componentKey}"
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppListPage(
    apps: List<WinChairAppEntry>,
    pinnedKeys: Set<String>,
    recentLaunches: Map<String, Long>,
    notifications: Map<String, PackageNotificationSummary>,
    settings: WinChairSettings,
    globalAccent: Color,
    topPadding: Dp,
    bottomPadding: Dp,
    focusSearchTrigger: Int,
    showAlphabetJump: Boolean,
    onShowAlphabetJumpChange: (Boolean) -> Unit,
    onBackToStart: () -> Unit,
    onToggleShowHidden: () -> Unit,
    onLaunchApp: (WinChairAppEntry) -> Unit,
    onLongPressApp: (WinChairAppEntry) -> Unit,
    onOpenSettings: () -> Unit,
) {
    var searchQuery by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    LaunchedEffect(focusSearchTrigger) {
        if (focusSearchTrigger > 0) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    val visibleApps = remember(apps, settings.showHiddenAppsInAppList, searchQuery) {
        apps.filter { entry ->
            (settings.showHiddenAppsInAppList || !entry.isHidden) &&
                (searchQuery.isBlank() ||
                    entry.label.contains(searchQuery, ignoreCase = true) ||
                    entry.packageName.contains(searchQuery, ignoreCase = true))
        }
    }

    val recentApps = remember(apps, recentLaunches, settings.showRecentAppsSection, settings.showHiddenAppsInAppList, searchQuery) {
        if (!settings.showRecentAppsSection || searchQuery.isNotBlank()) {
            emptyList()
        } else {
            val base = apps.filter { settings.showHiddenAppsInAppList || !it.isHidden }
            val byUsed = base.mapNotNull { entry ->
                val usedAt = recentLaunches[entry.componentKey]
                if (usedAt != null) entry to usedAt else null
            }.sortedByDescending { it.second }.map { it.first }
            val byInstalled = base.sortedByDescending { it.firstInstallTime }.take(6)
            (byUsed + byInstalled).distinctBy { it.componentKey }.take(8)
        }
    }

    val (listItems, sectionIndices) = remember(visibleApps) {
        val items = mutableListOf<AppListItem>()
        val indices = mutableMapOf<String, Int>()
        var lastSection: String? = null
        for (app in visibleApps) {
            if (app.sectionKey != lastSection) {
                lastSection = app.sectionKey
                indices[app.sectionKey] = items.size
                items.add(AppListItem.Header(app.sectionKey))
            }
            items.add(AppListItem.RowItem(app))
        }
        items to indices
    }

    val offsetForHeaderAndRecents = if (recentApps.isNotEmpty()) 1 else 0
    val availableSections = sectionIndices.keys

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    top = topPadding + 6.dp,
                    bottom = bottomPadding,
                ),
        ) {
            // Top bar: Back to Start + Title + Hidden toggle + Settings
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBackToStart, modifier = Modifier.size(38.dp)) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to Start",
                        tint = Color.White,
                    )
                }
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "All apps",
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Light,
                    )
                    Text(
                        text = "${visibleApps.size}",
                        color = Color.White.copy(alpha = 0.45f),
                        fontSize = 12.sp,
                        modifier = Modifier.padding(bottom = 3.dp),
                    )
                }
                IconButton(onClick = onToggleShowHidden, modifier = Modifier.size(38.dp)) {
                    Icon(
                        imageVector = if (settings.showHiddenAppsInAppList) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                        contentDescription = if (settings.showHiddenAppsInAppList) "Hide hidden apps" else "Show hidden apps",
                        tint = if (settings.showHiddenAppsInAppList) globalAccent else Color.White.copy(alpha = 0.72f),
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(onClick = onOpenSettings, modifier = Modifier.size(38.dp)) {
                    Icon(
                        Icons.Rounded.Settings,
                        contentDescription = "WinChair Settings",
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            // Instant Search bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(settings.cornerRadiusDp.dp))
                    .background(Color.White.copy(alpha = 0.12f))
                    .border(
                        1.dp,
                        if (searchQuery.isNotEmpty()) globalAccent else Color.White.copy(alpha = 0.2f),
                        RoundedCornerShape(settings.cornerRadiusDp.dp),
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        Icons.Rounded.Search,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.7f),
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Search installed apps...",
                                color = Color.White.copy(alpha = 0.5f),
                                fontSize = 15.sp,
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
                            cursorBrush = SolidColor(globalAccent),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                            keyboardActions = KeyboardActions(
                                onGo = {
                                    visibleApps.firstOrNull()?.let {
                                        keyboard?.hide()
                                        onLaunchApp(it)
                                    }
                                },
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester),
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "Clear search",
                            tint = Color.White.copy(alpha = 0.75f),
                            modifier = Modifier
                                .size(18.dp)
                                .clickable { searchQuery = "" },
                        )
                    }
                }
            }

            // Dismiss keyboard automatically when scrolling the alphabetized AppList
            val hideKeyboardOnScroll = remember(keyboard) {
                object : NestedScrollConnection {
                    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                        if (source == NestedScrollSource.UserInput && kotlin.math.abs(available.y) > 4f) {
                            keyboard?.hide()
                        }
                        return Offset.Zero
                    }
                }
            }

            // Main alphabetized list + right-edge A–Z rail
            Row(modifier = Modifier.weight(1f)) {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 24.dp),
                    modifier = Modifier
                        .weight(1f)
                        .nestedScroll(hideKeyboardOnScroll),
                ) {
                    if (recentApps.isNotEmpty()) {
                        item(key = "recent_section") {
                            Column(modifier = Modifier.padding(bottom = 12.dp)) {
                                Text(
                                    text = "Recently used & installed",
                                    color = Color.White.copy(alpha = 0.65f),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(bottom = 8.dp),
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    items(recentApps, key = { "recent_${it.componentKey}" }) { app ->
                                        Column(
                                            modifier = Modifier
                                                .width(68.dp)
                                                .clip(RoundedCornerShape(settings.cornerRadiusDp.dp))
                                                .combinedClickable(
                                                    onClick = { onLaunchApp(app) },
                                                    onLongClick = { onLongPressApp(app) },
                                                )
                                                .padding(vertical = 4.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                        ) {
                                            val recentBmp = if (settings.showAppListAlphabetBadges && settings.monochromeTileIcons && app.monoIconBitmap != null) {
                                                app.monoIconBitmap
                                            } else {
                                                app.iconBitmap
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .clip(RoundedCornerShape(settings.cornerRadiusDp.dp))
                                                    .background(
                                                        if (settings.showAppListAlphabetBadges) {
                                                            globalAccent.copy(alpha = 0.88f)
                                                        } else {
                                                            Color.White.copy(alpha = 0.1f)
                                                        },
                                                    ),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                recentBmp?.let { bmp ->
                                                    Image(
                                                        bitmap = bmp.asImageBitmap(),
                                                        contentDescription = app.label,
                                                        modifier = Modifier.size(32.dp),
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = app.label,
                                                color = Color.White.copy(alpha = 0.9f),
                                                fontSize = 11.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                textAlign = TextAlign.Center,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (listItems.isEmpty() && searchQuery.isNotBlank()) {
                        item(key = "empty_search") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp, horizontal = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.35f),
                                    modifier = Modifier.size(36.dp),
                                )
                                Text(
                                    text = "No apps match \"$searchQuery\"",
                                    color = Color.White.copy(alpha = 0.78f),
                                    fontSize = 15.sp,
                                    textAlign = TextAlign.Center,
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(globalAccent)
                                        .clickable { searchQuery = "" }
                                        .padding(horizontal = 16.dp, vertical = 8.dp),
                                ) {
                                    Text("Clear search", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                    }

                    items(listItems, key = { it.key }) { item ->
                        when (item) {
                            is AppListItem.Header -> {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 12.dp, bottom = 6.dp)
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(settings.cornerRadiusDp.dp))
                                        .border(1.2.dp, globalAccent, RoundedCornerShape(settings.cornerRadiusDp.dp))
                                        .background(globalAccent.copy(alpha = 0.16f))
                                        .clickable {
                                            keyboard?.hide()
                                            onShowAlphabetJumpChange(true)
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = item.letter,
                                        color = globalAccent,
                                        fontSize = 19.sp,
                                        fontWeight = FontWeight.Light,
                                    )
                                }
                            }

                            is AppListItem.RowItem -> {
                                val app = item.app
                                val isPinned = app.componentKey in pinnedKeys
                                val notifCount = notifications[app.packageName]?.count ?: 0
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(settings.cornerRadiusDp.dp))
                                        .combinedClickable(
                                            onClick = {
                                                keyboard?.hide()
                                                onLaunchApp(app)
                                            },
                                            onLongClick = {
                                                keyboard?.hide()
                                                onLongPressApp(app)
                                            },
                                        )
                                        .padding(vertical = 7.dp, horizontal = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    val rowBmp = if (settings.showAppListAlphabetBadges && settings.monochromeTileIcons && app.monoIconBitmap != null) {
                                        app.monoIconBitmap
                                    } else {
                                        app.iconBitmap
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(settings.cornerRadiusDp.dp))
                                            .background(
                                                if (settings.showAppListAlphabetBadges) {
                                                    globalAccent.copy(alpha = if (app.isHidden) 0.35f else 0.88f)
                                                } else {
                                                    Color.Transparent
                                                },
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        rowBmp?.let { bmp ->
                                            Image(
                                                bitmap = bmp.asImageBitmap(),
                                                contentDescription = app.label,
                                                modifier = Modifier
                                                    .size(if (settings.showAppListAlphabetBadges) 28.dp else 36.dp)
                                                    .alpha(if (app.isHidden) 0.5f else 1f),
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = app.label,
                                            color = Color.White.copy(alpha = if (app.isHidden) 0.5f else 0.96f),
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Light,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (app.isHidden || app.isWorkProfile) {
                                            Text(
                                                text = listOfNotNull(
                                                    if (app.isWorkProfile) "Work" else null,
                                                    if (app.isHidden) "Hidden" else null,
                                                ).joinToString(" · "),
                                                color = Color.White.copy(alpha = 0.45f),
                                                fontSize = 10.sp,
                                            )
                                        }
                                    }
                                    if (settings.showNotificationBadges && notifCount > 0) {
                                        Box(
                                            modifier = Modifier
                                                .padding(end = 6.dp)
                                                .background(globalAccent, RoundedCornerShape(10.dp))
                                                .padding(horizontal = 6.dp, vertical = 1.dp),
                                        ) {
                                            Text(
                                                text = if (notifCount > 99) "99+" else "$notifCount",
                                                color = Color.White,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }
                                    if (isPinned) {
                                        Icon(
                                            Icons.Rounded.PushPin,
                                            contentDescription = "Pinned",
                                            tint = Color.White.copy(alpha = 0.45f),
                                            modifier = Modifier
                                                .padding(end = 6.dp)
                                                .size(14.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Slim right-edge A–Z quick-jump & thumb-scrub rail
                val railLetters = remember { listOf("#") + ('A'..'Z').map { it.toString() } }
                val railHaptic = LocalHapticFeedback.current
                val currentIndices by rememberUpdatedState(sectionIndices)
                val currentOffset by rememberUpdatedState(offsetForHeaderAndRecents)
                var railHeightPx by remember { mutableFloatStateOf(1f) }
                var scrubbingLetter by remember { mutableStateOf<String?>(null) }

                fun jumpToLetterAtY(yPx: Float) {
                    val fraction = (yPx / railHeightPx.coerceAtLeast(1f)).coerceIn(0f, 0.999f)
                    val index = (fraction * railLetters.size).toInt().coerceIn(0, railLetters.lastIndex)
                    val letter = railLetters[index]
                    if (letter != scrubbingLetter) {
                        scrubbingLetter = letter
                        currentIndices[letter]?.let { idx ->
                            railHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            scope.launch {
                                listState.scrollToItem(idx + currentOffset)
                            }
                        }
                    }
                }

                Box(modifier = Modifier.fillMaxHeight()) {
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(end = 4.dp, top = 8.dp, bottom = 12.dp)
                            .width(22.dp)
                            .onSizeChanged { railHeightPx = it.height.toFloat() }
                            .pointerInput(Unit) {
                                detectTapGestures { offset ->
                                    jumpToLetterAtY(offset.y)
                                    scrubbingLetter = null
                                }
                            }
                            .pointerInput(Unit) {
                                detectVerticalDragGestures(
                                    onDragStart = { offset ->
                                        keyboard?.hide()
                                        jumpToLetterAtY(offset.y)
                                    },
                                    onDragEnd = { scrubbingLetter = null },
                                    onDragCancel = { scrubbingLetter = null },
                                    onVerticalDrag = { change, _ ->
                                        change.consume()
                                        jumpToLetterAtY(change.position.y)
                                    },
                                )
                            },
                        verticalArrangement = Arrangement.SpaceEvenly,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        railLetters.forEach { letter ->
                            val active = letter in availableSections
                            val isScrubbing = scrubbingLetter == letter
                            Text(
                                text = letter,
                                color = when {
                                    isScrubbing -> globalAccent
                                    active -> Color.White.copy(alpha = 0.88f)
                                    else -> Color.White.copy(alpha = 0.22f)
                                },
                                fontSize = if (isScrubbing) 11.sp else 9.sp,
                                fontWeight = if (active || isScrubbing) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.padding(vertical = 1.dp),
                            )
                        }
                    }

                    // Floating Fluent letter preview badge while scrubbing
                    scrubbingLetter?.let { letter ->
                        if (letter in availableSections) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .offset(x = (-68).dp)
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(settings.cornerRadiusDp.dp))
                                    .background(globalAccent.copy(alpha = 0.94f))
                                    .border(1.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(settings.cornerRadiusDp.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = letter,
                                    color = Color.White,
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.Light,
                                )
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showAlphabetJump,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            WinChairAlphabetJumpOverlay(
                availableSections = availableSections,
                accentColor = globalAccent,
                cornerRadiusDp = settings.cornerRadiusDp,
                onSelectSection = { letter ->
                    onShowAlphabetJumpChange(false)
                    sectionIndices[letter]?.let { idx ->
                        scope.launch {
                            listState.scrollToItem(idx + offsetForHeaderAndRecents)
                        }
                    }
                },
                onDismiss = { onShowAlphabetJumpChange(false) },
            )
        }
    }
}
