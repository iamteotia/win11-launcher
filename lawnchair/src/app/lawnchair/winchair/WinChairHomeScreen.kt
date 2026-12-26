package app.lawnchair.winchair

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.ContactsContract
import android.provider.MediaStore
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Undo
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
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
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class WinChairUndoAction(
    val id: Long,
    val message: String,
    val pendingDeleteWidgetId: Int = -1,
    val onUndo: () -> Unit,
)

@Composable
private fun rememberImageBitmap(bitmap: Bitmap?): ImageBitmap? =
    remember(bitmap) { bitmap?.asImageBitmap() }

@Composable
fun WinChairHomeScreen(
    launcher: Launcher,
    store: WinChairStore,
    repository: WinChairAppsRepository,
    liveContentProvider: WinChairLiveContentProvider,
    pagerState: PagerState,
    isOverlayVisible: Boolean = true,
    editMode: Boolean,
    onEditModeChange: (Boolean) -> Unit,
    showAlphabetJump: Boolean,
    onShowAlphabetJumpChange: (Boolean) -> Unit,
    expandedFolderId: String?,
    onExpandedFolderIdChange: (String?) -> Unit,
    onPickWidget: () -> Unit,
    onRemoveWidgetId: (Int) -> Unit,
    onRequestPermissions: (Array<String>) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenWinChairSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val settings by store.settings.collectAsState()
    val tiles by store.tiles.collectAsState()
    val recentLaunches by store.recentLaunches.collectAsState()
    val apps by repository.apps.collectAsState()
    val notifications by repository.notifications.collectAsState()
    val isStartActive by remember(isOverlayVisible, pagerState) {
        derivedStateOf { isOverlayVisible && pagerState.currentPage == 0 }
    }
    val liveStatus by rememberDeviceLiveStatus(
        refreshIntervalSeconds = settings.liveRefreshIntervalSeconds,
        isActive = isStartActive,
    )
    val liveSnapshot by liveContentProvider.snapshot.collectAsState()
    val liveMedia by liveContentProvider.media.collectAsState()
    val mediaByPackage by liveContentProvider.mediaByPackage.collectAsState()
    val hasNotificationAccess by liveContentProvider.hasNotificationAccess.collectAsState()
    val torchEnabled by liveContentProvider.torchEnabled.collectAsState()
    val scope = rememberCoroutineScope()
    val hostContext = LocalContext.current

    var tileWallpaper by remember { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(settings.tileWallpaperEnabled, settings.tileWallpaperPath, settings.tileWallpaperVersion) {
        tileWallpaper = if (settings.tileWallpaperEnabled) {
            WinChairTileWallpaper.loadImageBitmap(settings.tileWallpaperPath, settings.tileWallpaperVersion)
        } else {
            null
        }
    }

    LaunchedEffect(liveStatus.tickCount) {
        if (liveStatus.tickCount > 0L && liveStatus.tickCount % 6L == 0L) {
            liveContentProvider.refreshAll()
        }
    }

    val globalAccent = rememberResolvedAccentColor(settings)

    var contextMenuApp by remember { mutableStateOf<WinChairAppEntry?>(null) }
    var folderPickerApp by remember { mutableStateOf<WinChairAppEntry?>(null) }
    var managingFolderTile by remember { mutableStateOf<WinChairTile?>(null) }
    var editingTile by remember { mutableStateOf<WinChairTile?>(null) }
    var showAppPicker by remember { mutableStateOf(false) }
    var showBuiltInPicker by remember { mutableStateOf(false) }
    var focusSearchTrigger by remember { mutableStateOf(0) }
    var isStartScrolling by remember { mutableStateOf(false) }
    var undoAction by remember { mutableStateOf<WinChairUndoAction?>(null) }

    fun postUndo(action: WinChairUndoAction) {
        // If replacing a previous unpinned widget's undo window, finalize deleting the older widget ID.
        undoAction?.pendingDeleteWidgetId?.takeIf { it > 0 }?.let { onRemoveWidgetId(it) }
        undoAction = action
    }

    // Auto-dismiss Undo pill after 4.5s and finalize any deferred widget ID deletion.
    LaunchedEffect(undoAction?.id) {
        val current = undoAction ?: return@LaunchedEffect
        delay(4_500L)
        if (undoAction?.id == current.id) {
            if (current.pendingDeleteWidgetId > 0) {
                onRemoveWidgetId(current.pendingDeleteWidgetId)
            }
            undoAction = null
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            undoAction?.pendingDeleteWidgetId?.takeIf { it > 0 }?.let { onRemoveWidgetId(it) }
        }
    }

    val appsByKey = remember(apps) { apps.associateBy { it.componentKey } }
    val pinnedKeys = remember(tiles) {
        tiles.filter { it.kind == TileKind.APP && it.componentKey != null }
            .mapNotNull { it.componentKey }
            .toSet()
    }
    val folderTiles = remember(tiles) {
        tiles.filter { it.kind == TileKind.FOLDER }.sortedBy { it.order }
    }

    // Pure AMOLED black background when tile-only wallpaper is active (ideal for Nothing Phone 1 OLED!)
    val backdropColor = when {
        settings.tileWallpaperEnabled && tileWallpaper != null -> Color.Black
        settings.showWallpaperBackdrop -> Color.Black.copy(alpha = settings.startBackdropDim.coerceIn(0f, 0.92f))
        settings.oledBlackWhenOpaque -> Color.Black
        else -> Color(0xFF0C0E12)
    }

    val safeTopPadding = WindowInsets.statusBars.union(WindowInsets.displayCutout)
        .asPaddingValues()
        .calculateTopPadding()
    val safeBottomPadding = WindowInsets.navigationBars.union(WindowInsets.ime)
        .asPaddingValues()
        .calculateBottomPadding()

    fun unpinTileWithUndo(tileId: String) {
        if (expandedFolderId == tileId) onExpandedFolderIdChange(null)
        val removed = store.unpinTile(tileId) ?: return
        val label = removed.customLabel?.takeIf { it.isNotBlank() }
            ?: removed.componentKey?.let { appsByKey[it]?.label }
            ?: removed.packageName?.substringAfterLast('.')
            ?: "tile"
        val widgetId = if (removed.kind == TileKind.WIDGET && removed.appWidgetId > 0) removed.appWidgetId else -1
        postUndo(
            WinChairUndoAction(
                id = System.nanoTime(),
                message = "Unpinned $label",
                pendingDeleteWidgetId = widgetId,
                onUndo = { store.restoreTile(removed) },
            ),
        )
    }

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
                    liveSnapshot = liveSnapshot,
                    liveMedia = liveMedia,
                    mediaByPackage = mediaByPackage,
                    hasNotificationAccess = hasNotificationAccess,
                    torchEnabled = torchEnabled,
                    tileWallpaper = tileWallpaper,
                    expandedFolderId = expandedFolderId,
                    onExpandedFolderIdChange = onExpandedFolderIdChange,
                    settings = settings,
                    globalAccent = globalAccent,
                    editMode = editMode,
                    isStartActive = isStartActive,
                    topPadding = safeTopPadding,
                    bottomPadding = safeBottomPadding,
                    onEnterEditMode = { onEditModeChange(true) },
                    onExitEditMode = { onEditModeChange(false) },
                    onLaunchApp = { repository.launchApp(it) },
                    onLaunchPackage = { repository.launchPackage(it) },
                    onCommitTileOrder = { ordered -> store.commitTileOrder(ordered) },
                    onCycleTileSize = { store.cycleTileSize(it) },
                    onEditTile = { editingTile = it },
                    onManageFolderApps = { folder -> managingFolderTile = folder },
                    onRemoveAppFromFolder = { folderId, app ->
                        store.removeAppFromFolder(folderId, app.componentKey)
                        val folderName = tiles.firstOrNull { it.id == folderId }?.customLabel?.takeIf { it.isNotBlank() } ?: "Folder"
                        postUndo(
                            WinChairUndoAction(
                                id = System.nanoTime(),
                                message = "Removed ${app.label} from $folderName",
                                onUndo = { store.addAppToFolder(folderId, app.componentKey) },
                            ),
                        )
                    },
                    onUnpinTile = { tileId -> unpinTileWithUndo(tileId) },
                    onToggleFlashlight = { liveContentProvider.toggleFlashlight() },
                    onRequestPermissions = onRequestPermissions,
                    onEnableNotificationAccess = {
                        WinChairAppsRepository.openNotificationListenerSettings(hostContext)
                    },
                    onMediaPlayPause = { pkg -> liveContentProvider.togglePlayPause(pkg) },
                    onMediaNext = { pkg -> liveContentProvider.skipToNext(pkg) },
                    onMediaPrev = { pkg -> liveContentProvider.skipToPrevious(pkg) },
                    onScrollingChange = { isStartScrolling = it },
                    onOpenAllApps = {
                        scope.launch { pagerState.animateScrollToPage(1) }
                    },
                    onOpenSearch = {
                        focusSearchTrigger++
                        scope.launch { pagerState.animateScrollToPage(1) }
                    },
                    onAddAppClick = { showAppPicker = true },
                    onAddFolderClick = {
                        val created = store.createFolder(label = "Folder")
                        managingFolderTile = created
                    },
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

        // Subtle bottom vignette + slim frosted pill indicator (fades slightly while scrolling)
        if (!editMode && pagerState.currentPage == 0 && undoAction == null) {
            val pillAlpha by animateFloatAsState(
                targetValue = if (isStartScrolling) 0.32f else 1f,
                animationSpec = tween(durationMillis = 220),
                label = "pagerPillAlpha",
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .graphicsLayer { alpha = pillAlpha }
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.42f),
                            ),
                        ),
                    )
                    .padding(top = 14.dp, bottom = safeBottomPadding + 2.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.44f))
                        .border(0.6.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(2) { index ->
                        val active = pagerState.currentPage == index
                        Box(
                            modifier = Modifier
                                .size(width = if (active) 14.dp else 4.5.dp, height = 4.5.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) Color.White else Color.White.copy(alpha = 0.36f),
                                ),
                        )
                    }
                }
            }
        }

        // Frosted Fluent Undo Pill for unpinning tiles or removing folder apps
        AnimatedVisibility(
            visible = undoAction != null,
            enter = slideInVertically { it / 2 } + fadeIn(tween(180)),
            exit = slideOutVertically { it / 2 } + fadeOut(tween(160)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp)
                .padding(bottom = safeBottomPadding + if (editMode) 82.dp else 16.dp)
                .zIndex(40f),
        ) {
            undoAction?.let { action ->
                Surface(
                    color = Color(0xF0181C24),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(0.9.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(12.dp)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = action.message,
                            color = Color.White.copy(alpha = 0.92f),
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(globalAccent.copy(alpha = 0.24f))
                                .border(0.7.dp, globalAccent.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                                .clickable {
                                    action.onUndo()
                                    undoAction = null
                                }
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Undo,
                                contentDescription = "Undo",
                                tint = globalAccent,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "UNDO",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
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
            onAddToFolder = {
                folderPickerApp = app
            },
            onAppInfo = { repository.openAppInfo(app) },
            onToggleHide = { repository.toggleHidden(app) },
            onUninstall = { repository.uninstallApp(app) },
            onOpenSettings = onOpenWinChairSettings,
        )
    }

    folderPickerApp?.let { app ->
        WinChairChooseFolderDialog(
            app = app,
            folders = folderTiles,
            accentColor = globalAccent,
            onDismiss = { folderPickerApp = null },
            onPickFolder = { folder ->
                store.addAppToFolder(folder.id, app.componentKey)
            },
            onCreateNewFolder = { name ->
                store.createFolder(label = name, initialAppKeys = listOf(app.componentKey))
            },
        )
    }

    managingFolderTile?.let { folder ->
        val latestFolder = tiles.firstOrNull { it.id == folder.id } ?: folder
        WinChairFolderAppsDialog(
            folderTitle = latestFolder.customLabel?.takeIf { it.isNotBlank() } ?: "Folder",
            apps = apps.filter { !it.isHidden },
            selectedKeys = latestFolder.folderAppKeys,
            accentColor = latestFolder.accentColorArgb?.let { Color(it.toInt()) } ?: globalAccent,
            useMonochrome = settings.monochromeTileIcons,
            onDismiss = { managingFolderTile = null },
            onSave = { selected ->
                store.updateFolderApps(latestFolder.id, selected)
            },
        )
    }

    // Tile customize dialog
    editingTile?.let { tile ->
        val appForTile = tile.componentKey?.let { appsByKey[it] }
        val defaultLabel = when (tile.kind) {
            TileKind.CLOCK -> "Clock & Date"
            TileKind.DEVICE_STATUS -> "Device Status"
            TileKind.PHOTOS -> "Photos"
            TileKind.CONTACTS -> "People"
            TileKind.CALENDAR -> "Calendar"
            TileKind.MEDIA -> "Now Playing"
            TileKind.STORAGE -> "Storage"
            TileKind.FLASHLIGHT -> "Flashlight"
            TileKind.FOLDER -> "Folder"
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
            onUnpin = { unpinTileWithUndo(tile.id) },
            onManageFolderApps = if (tile.kind == TileKind.FOLDER) {
                { managingFolderTile = tile }
            } else {
                null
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
            onAddTile = { kind -> store.addBuiltInTile(kind) },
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
    liveSnapshot: LiveContentSnapshot,
    liveMedia: LiveMediaInfo?,
    mediaByPackage: Map<String, LiveMediaInfo>,
    hasNotificationAccess: Boolean,
    torchEnabled: Boolean,
    tileWallpaper: ImageBitmap?,
    expandedFolderId: String?,
    onExpandedFolderIdChange: (String?) -> Unit,
    settings: WinChairSettings,
    globalAccent: Color,
    editMode: Boolean,
    isStartActive: Boolean,
    topPadding: Dp,
    bottomPadding: Dp,
    onEnterEditMode: () -> Unit,
    onExitEditMode: () -> Unit,
    onLaunchApp: (WinChairAppEntry) -> Unit,
    onLaunchPackage: (String) -> Unit,
    onCommitTileOrder: (List<WinChairTile>) -> Unit,
    onCycleTileSize: (String) -> Unit,
    onEditTile: (WinChairTile) -> Unit,
    onManageFolderApps: (WinChairTile) -> Unit,
    onRemoveAppFromFolder: (String, WinChairAppEntry) -> Unit,
    onUnpinTile: (String) -> Unit,
    onToggleFlashlight: () -> Unit,
    onRequestPermissions: (Array<String>) -> Unit,
    onEnableNotificationAccess: () -> Unit,
    onMediaPlayPause: (String?) -> Unit,
    onMediaNext: (String?) -> Unit,
    onMediaPrev: (String?) -> Unit,
    onScrollingChange: (Boolean) -> Unit,
    onOpenAllApps: () -> Unit,
    onOpenSearch: () -> Unit,
    onAddAppClick: () -> Unit,
    onAddFolderClick: () -> Unit,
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
    val sidePaddingPx = with(density) { sidePadding.toPx() }
    val gapPx = with(density) { gap.toPx() }
    val topInsetPx = with(density) { (topPadding + 10.dp).toPx() }
    val edgeScrollZonePx = with(density) { 96.dp.toPx() }
    val bottomClearPx = with(density) { (bottomPadding + 68.dp).toPx() }
    val columns = settings.columns.coerceIn(4, 6)

    // In-memory drag preview prevents SharedPreferences/JSON thrashing & UI hangs during drag!
    var draggingTileId by remember { mutableStateOf<String?>(null) }
    var dragPreviewTiles by remember { mutableStateOf<List<WinChairTile>?>(null) }
    var dragStartBaseX by remember { mutableFloatStateOf(0f) }
    var dragStartBaseY by remember { mutableFloatStateOf(0f) }
    var rawDragTotal by remember { mutableStateOf(Offset.Zero) }
    var lastDragScreenY by remember { mutableFloatStateOf(-1f) }
    var lastSwapTargetId by remember { mutableStateOf<String?>(null) }
    var lastSwapTimeMs by remember { mutableLongStateOf(0L) }

    var unitPxCached by remember { mutableFloatStateOf(0f) }
    var headerHeightPx by remember { mutableFloatStateOf(0f) }
    var drawerHeightPx by remember { mutableFloatStateOf(0f) }
    var viewportWidthPx by remember { mutableFloatStateOf(0f) }
    var viewportHeightPx by remember { mutableFloatStateOf(0f) }
    var gridRootLeftPx by remember { mutableFloatStateOf(sidePaddingPx) }
    var gridRootTopPx by remember { mutableFloatStateOf(topInsetPx) }

    val activeTiles = dragPreviewTiles ?: tiles
    val packed = remember(activeTiles, columns) {
        WinChairTileGridEngine.pack(activeTiles, columns)
    }

    // Hoist lowercase media package set once per update instead of recomputing per tile.
    val mediaPackagesLower = remember(mediaByPackage) {
        mediaByPackage.keys.map { it.lowercase() }.toSet()
    }

    fun resetDragState(commit: Boolean) {
        val pending = dragPreviewTiles
        val wasDragging = draggingTileId != null
        draggingTileId = null
        dragPreviewTiles = null
        rawDragTotal = Offset.Zero
        lastDragScreenY = -1f
        lastSwapTargetId = null
        lastSwapTimeMs = 0L
        if (commit && wasDragging && pending != null) {
            onCommitTileOrder(pending)
        }
    }

    // Guarantee drag state can NEVER stay stuck when exiting Edit Mode or reloading tiles.
    LaunchedEffect(editMode) {
        if (!editMode) {
            resetDragState(commit = false)
        } else {
            onExpandedFolderIdChange(null)
        }
    }

    // Smooth edge auto-scroll when dragging a tile near the top or bottom of the Start viewport.
    LaunchedEffect(draggingTileId) {
        val activeId = draggingTileId ?: return@LaunchedEffect
        while (draggingTileId == activeId) {
            val screenY = lastDragScreenY
            val speed = when {
                screenY in 0f..edgeScrollZonePx && scrollState.value > 0 -> {
                    -18f * ((edgeScrollZonePx - screenY) / edgeScrollZonePx).coerceIn(0f, 1.2f)
                }
                viewportHeightPx > edgeScrollZonePx &&
                    screenY >= viewportHeightPx - edgeScrollZonePx &&
                    scrollState.value < scrollState.maxValue -> {
                    18f * ((screenY - (viewportHeightPx - edgeScrollZonePx)) / edgeScrollZonePx).coerceIn(0f, 1.2f)
                }
                else -> 0f
            }
            if (kotlin.math.abs(speed) > 0.5f) {
                val prev = scrollState.value
                val target = (prev + speed.roundToInt()).coerceIn(0, scrollState.maxValue)
                scrollState.scrollTo(target)
                val actualDelta = (target - prev).toFloat()
                if (actualDelta != 0f) {
                    dragStartBaseY += actualDelta
                }
            }
            delay(16L)
        }
    }

    LaunchedEffect(scrollState.isScrollInProgress) {
        onScrollingChange(scrollState.isScrollInProgress)
    }

    // Gentle row-snap settle relative to the Start header so snapping never clips the header.
    LaunchedEffect(scrollState.isScrollInProgress, unitPxCached, headerHeightPx, draggingTileId, expandedFolderId) {
        if (!scrollState.isScrollInProgress && draggingTileId == null && expandedFolderId == null && unitPxCached > 0f) {
            val rowStep = unitPxCached + gapPx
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

    val expandedPlacement = remember(packed, expandedFolderId, editMode) {
        if (editMode || expandedFolderId == null) {
            null
        } else {
            packed.placements.firstOrNull { it.tile.id == expandedFolderId && it.tile.kind == TileKind.FOLDER }
        }
    }
    var lastExpandedPlacement by remember { mutableStateOf<WinChairTileGridEngine.PlacedTile?>(null) }
    if (expandedPlacement != null) {
        lastExpandedPlacement = expandedPlacement
    }
    val expandedBottomRow = expandedPlacement?.let { it.row + it.spanY }
    val drawerSpacerPx by animateFloatAsState(
        targetValue = if (expandedPlacement != null && drawerHeightPx > 0f) drawerHeightPx + gapPx else 0f,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
        label = "folderDrawerSpacer",
    )
    val activeDrawerPlacement = expandedPlacement ?: if (drawerSpacerPx > 2f) lastExpandedPlacement else null

    // Gently bring an opened Live Folder drawer fully into view if it opens near the bottom edge.
    LaunchedEffect(expandedFolderId, drawerHeightPx, unitPxCached) {
        val fp = expandedPlacement ?: return@LaunchedEffect
        if (drawerHeightPx <= 0f || unitPxCached <= 0f || viewportHeightPx <= 0f) return@LaunchedEffect
        val stepPx = unitPxCached + gapPx
        val drawerBottomPx = gridRootTopPx + (fp.row + fp.spanY) * stepPx + drawerHeightPx + bottomClearPx
        val visibleBottomPx = scrollState.value + viewportHeightPx
        if (drawerBottomPx > visibleBottomPx) {
            val neededScroll = (drawerBottomPx - viewportHeightPx).roundToInt()
                .coerceIn(0, scrollState.maxValue)
            scrollState.animateScrollTo(
                neededScroll,
                animationSpec = spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessMediumLow),
            )
        }
    }

    // Keep drag state safe with rememberUpdatedState so pointerInput never restarts mid-drag!
    val currentPlacements by rememberUpdatedState(packed.placements)
    val currentActiveTiles by rememberUpdatedState(activeTiles)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged {
                viewportWidthPx = it.width.toFloat()
                viewportHeightPx = it.height.toFloat()
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(editMode, expandedFolderId) {
                    if (editMode) {
                        detectTapGestures(onTap = { onExitEditMode() })
                    } else if (expandedFolderId != null) {
                        detectTapGestures(onTap = { onExpandedFolderIdChange(null) })
                    }
                }
                .verticalScroll(scrollState, enabled = draggingTileId == null)
                .padding(
                    start = sidePadding,
                    end = sidePadding,
                    top = topPadding + 10.dp,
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
                    Spacer(modifier = Modifier.height(12.dp))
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
                    val maxWidthPx = with(density) { maxWidth.toPx() }
                    val unitPx = ((maxWidthPx - gapPx * (columns - 1)) / columns).coerceAtLeast(36f)
                    unitPxCached = unitPx
                    val stepPx = unitPx + gapPx
                    val gridBaseHeightPx = packed.totalRows * unitPx + (packed.totalRows - 1).coerceAtLeast(0) * gapPx
                    val totalHeightDp = with(density) { (gridBaseHeightPx + drawerSpacerPx).toDp() }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(totalHeightDp)
                            .onGloballyPositioned { coords ->
                                val pos = coords.positionInRoot()
                                gridRootLeftPx = pos.x
                                gridRootTopPx = pos.y + scrollState.value
                            },
                    ) {
                        packed.placements.forEach { placement ->
                            val tile = placement.tile
                            // CRITICAL: key(tile.id) prevents Compose from destroying/re-binding
                            // pointerInput when tile list order changes during drag-to-reorder!
                            key(tile.id) {
                                val isDragging = draggingTileId == tile.id
                                val baseX = placement.column * stepPx
                                val shiftForFolder = if (expandedBottomRow != null && placement.row >= expandedBottomRow) {
                                    drawerSpacerPx
                                } else {
                                    0f
                                }
                                val baseY = placement.row * stepPx + shiftForFolder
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
                                        isDragging -> 1.045f
                                        editMode -> 0.965f
                                        else -> 1f
                                    },
                                    animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium),
                                    label = "tileScale_${tile.id}",
                                )

                                val appEntry = tile.componentKey?.let { appsByKey[it] }
                                val folderApps = remember(tile.kind, tile.folderAppKeys, appsByKey) {
                                    if (tile.kind == TileKind.FOLDER) {
                                        tile.folderAppKeys.mapNotNull { key -> appsByKey[key] }
                                    } else {
                                        emptyList()
                                    }
                                }
                                val folderBadgeCount = remember(folderApps, notifications) {
                                    folderApps.sumOf { notifications[it.packageName]?.count ?: 0 }
                                }
                                val notifSummary = tile.packageName?.let { notifications[it] }

                                val latestBaseX by rememberUpdatedState(baseX)
                                val latestBaseY by rememberUpdatedState(baseY)

                                Box(
                                    modifier = Modifier
                                        .offset {
                                            if (isDragging) {
                                                IntOffset(
                                                    (dragStartBaseX + rawDragTotal.x).roundToInt(),
                                                    (dragStartBaseY + rawDragTotal.y).roundToInt(),
                                                )
                                            } else {
                                                IntOffset(animatedX.roundToInt(), animatedY.roundToInt())
                                            }
                                        }
                                        .zIndex(if (isDragging) 30f else 1f)
                                        .width(tileW)
                                        .height(tileH)
                                        .graphicsLayer {
                                            scaleX = scale
                                            scaleY = scale
                                            alpha = if (isDragging) 0.94f else 1f
                                        }
                                        .pointerInput(editMode, tile.id, unitPx, gapPx) {
                                            if (!editMode) return@pointerInput
                                            try {
                                                detectDragGestures(
                                                    onDragStart = {
                                                        draggingTileId = tile.id
                                                        dragPreviewTiles = currentActiveTiles
                                                        dragStartBaseX = latestBaseX
                                                        dragStartBaseY = latestBaseY
                                                        rawDragTotal = Offset.Zero
                                                        lastDragScreenY = -1f
                                                        lastSwapTargetId = null
                                                        lastSwapTimeMs = 0L
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    },
                                                    onDragEnd = {
                                                        resetDragState(commit = true)
                                                    },
                                                    onDragCancel = {
                                                        resetDragState(commit = false)
                                                    },
                                                    onDrag = { change, dragAmount ->
                                                        change.consume()
                                                        rawDragTotal += dragAmount
                                                        val p = currentPlacements.firstOrNull { it.tile.id == tile.id }
                                                            ?: return@detectDragGestures
                                                        val step = unitPx + gapPx
                                                        val dragW = p.spanX * unitPx + (p.spanX - 1) * gapPx
                                                        val dragH = p.spanY * unitPx + (p.spanY - 1) * gapPx
                                                        val centerX = dragStartBaseX + rawDragTotal.x + dragW / 2f
                                                        val centerY = dragStartBaseY + rawDragTotal.y + dragH / 2f
                                                        lastDragScreenY = gridRootTopPx - scrollState.value + centerY

                                                        val now = System.currentTimeMillis()
                                                        if (now - lastSwapTimeMs < 150L) return@detectDragGestures

                                                        val target = currentPlacements.firstOrNull { other ->
                                                            if (other.tile.id == tile.id) return@firstOrNull false
                                                            val ox = other.column * step
                                                            val oy = other.row * step
                                                            val ow = other.spanX * unitPx + (other.spanX - 1) * gapPx
                                                            val oh = other.spanY * unitPx + (other.spanY - 1) * gapPx
                                                            centerX in ox..(ox + ow) && centerY in oy..(oy + oh)
                                                        }

                                                        if (target != null && target.tile.id != lastSwapTargetId) {
                                                            val list = (dragPreviewTiles ?: currentActiveTiles)
                                                                .sortedBy { it.order }
                                                                .toMutableList()
                                                            val fromIdx = list.indexOfFirst { it.id == tile.id }
                                                            val toIdx = list.indexOfFirst { it.id == target.tile.id }
                                                            if (fromIdx >= 0 && toIdx >= 0 && fromIdx != toIdx) {
                                                                val moved = list.removeAt(fromIdx)
                                                                list.add(toIdx, moved)
                                                                dragPreviewTiles = list.mapIndexed { idx, t -> t.copy(order = idx) }
                                                                lastSwapTargetId = target.tile.id
                                                                lastSwapTimeMs = now
                                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            }
                                                        } else if (target == null) {
                                                            lastSwapTargetId = null
                                                        }
                                                    },
                                                )
                                            } finally {
                                                if (draggingTileId == tile.id) {
                                                    resetDragState(commit = false)
                                                }
                                            }
                                        },
                                ) {
                                    LiveTileCard(
                                        launcher = launcher,
                                        tile = tile,
                                        appEntry = appEntry,
                                        folderApps = folderApps,
                                        folderBadgeCount = folderBadgeCount,
                                        notifSummary = notifSummary,
                                        liveStatus = liveStatus,
                                        liveSnapshot = liveSnapshot,
                                        liveMedia = liveMedia,
                                        mediaByPackage = mediaByPackage,
                                        mediaPackagesLower = mediaPackagesLower,
                                        hasNotificationAccess = hasNotificationAccess,
                                        torchEnabled = torchEnabled,
                                        tileWidthDp = tileW,
                                        tileHeightDp = tileH,
                                        tileWallpaper = tileWallpaper,
                                        tileOriginXProvider = {
                                            gridRootLeftPx + if (isDragging) dragStartBaseX + rawDragTotal.x else animatedX
                                        },
                                        tileOriginYProvider = {
                                            gridRootTopPx + if (isDragging) dragStartBaseY + rawDragTotal.y else animatedY
                                        },
                                        scrollYProvider = { scrollState.value },
                                        viewportWidthPx = viewportWidthPx,
                                        viewportHeightPx = viewportHeightPx,
                                        isExpandedFolder = expandedFolderId == tile.id,
                                        isStartActive = isStartActive,
                                        settings = settings,
                                        globalAccent = globalAccent,
                                        editMode = editMode,
                                        onClick = {
                                            if (editMode) {
                                                onEditTile(tile)
                                            } else {
                                                when (tile.kind) {
                                                    TileKind.FOLDER -> {
                                                        val next = if (expandedFolderId == tile.id) null else tile.id
                                                        onExpandedFolderIdChange(next)
                                                    }
                                                    TileKind.APP -> {
                                                        onExpandedFolderIdChange(null)
                                                        if (appEntry != null) {
                                                            onLaunchApp(appEntry)
                                                        } else if (tile.packageName != null) {
                                                            onLaunchPackage(tile.packageName)
                                                        }
                                                    }
                                                    TileKind.CLOCK -> {
                                                        onExpandedFolderIdChange(null)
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
                                                    TileKind.DEVICE_STATUS -> {
                                                        onExpandedFolderIdChange(null)
                                                        onOpenSettings()
                                                    }
                                                    TileKind.PHOTOS -> {
                                                        onExpandedFolderIdChange(null)
                                                        if (!liveSnapshot.hasPhotosPermission) {
                                                            onRequestPermissions(WinChairLiveContentProvider.photosPermissions())
                                                        } else {
                                                            val opened = runCatching {
                                                                launcher.startActivity(
                                                                    Intent(Intent.ACTION_VIEW, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
                                                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                                                )
                                                            }.isSuccess
                                                            if (!opened) {
                                                                onLaunchPackage("com.google.android.apps.photos")
                                                            }
                                                        }
                                                    }
                                                    TileKind.CONTACTS -> {
                                                        onExpandedFolderIdChange(null)
                                                        if (!liveSnapshot.hasContactsPermission) {
                                                            onRequestPermissions(arrayOf(android.Manifest.permission.READ_CONTACTS))
                                                        } else {
                                                            val opened = runCatching {
                                                                launcher.startActivity(
                                                                    Intent(Intent.ACTION_VIEW, ContactsContract.Contacts.CONTENT_URI)
                                                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                                                )
                                                            }.isSuccess
                                                            if (!opened) {
                                                                onLaunchPackage("com.google.android.contacts")
                                                            }
                                                        }
                                                    }
                                                    TileKind.CALENDAR -> {
                                                        onExpandedFolderIdChange(null)
                                                        if (!liveSnapshot.hasCalendarPermission) {
                                                            onRequestPermissions(arrayOf(android.Manifest.permission.READ_CALENDAR))
                                                        } else {
                                                            val timeUri = CalendarContract.CONTENT_URI.buildUpon()
                                                                .appendPath("time")
                                                                .build()
                                                            val opened = runCatching {
                                                                launcher.startActivity(
                                                                    Intent(Intent.ACTION_VIEW, timeUri)
                                                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                                                )
                                                            }.isSuccess
                                                            if (!opened) {
                                                                onLaunchPackage("com.google.android.calendar")
                                                            }
                                                        }
                                                    }
                                                    TileKind.MEDIA -> {
                                                        onExpandedFolderIdChange(null)
                                                        if (liveMedia != null) {
                                                            onLaunchPackage(liveMedia.packageName)
                                                        } else {
                                                            runCatching {
                                                                launcher.startActivity(
                                                                    Intent.makeMainSelectorActivity(
                                                                        Intent.ACTION_MAIN,
                                                                        Intent.CATEGORY_APP_MUSIC,
                                                                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                                                )
                                                            }
                                                        }
                                                    }
                                                    TileKind.STORAGE -> {
                                                        onExpandedFolderIdChange(null)
                                                        val opened = runCatching {
                                                            launcher.startActivity(
                                                                Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS)
                                                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                                            )
                                                        }.isSuccess
                                                        if (!opened) {
                                                            onOpenSettings()
                                                        }
                                                    }
                                                    TileKind.FLASHLIGHT -> onToggleFlashlight()
                                                    TileKind.WIDGET -> Unit
                                                }
                                            }
                                        },
                                        onLongClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            if (!editMode) onEnterEditMode()
                                        },
                                        onRequestPermissions = onRequestPermissions,
                                        onEnableNotificationAccess = onEnableNotificationAccess,
                                        onMediaPlayPause = onMediaPlayPause,
                                        onMediaNext = onMediaNext,
                                        onMediaPrev = onMediaPrev,
                                        onReplaceWidget = onAddWidgetClick,
                                        onUnpin = { onUnpinTile(tile.id) },
                                        onCycleSize = { onCycleTileSize(tile.id) },
                                        onCustomize = { onEditTile(tile) },
                                    )
                                }
                            }
                        }

                        // Inline Windows 10 Mobile expanding Live Folder drawer directly under the folder row!
                        activeDrawerPlacement?.let { fp ->
                            val folderTile = fp.tile
                            val folderApps = remember(folderTile.folderAppKeys, appsByKey) {
                                folderTile.folderAppKeys.mapNotNull { key -> appsByKey[key] }
                            }
                            val drawerTopPx = (fp.row + fp.spanY) * stepPx
                            val openProgress = if (expandedPlacement != null && drawerHeightPx <= 1f) {
                                1f
                            } else if (drawerHeightPx > 1f) {
                                (drawerSpacerPx / (drawerHeightPx + gapPx)).coerceIn(0f, 1f)
                            } else {
                                0f
                            }
                            Box(
                                modifier = Modifier
                                    .offset { IntOffset(0, drawerTopPx.roundToInt()) }
                                    .fillMaxWidth()
                                    .zIndex(15f)
                                    .graphicsLayer {
                                        alpha = openProgress
                                        scaleY = 0.90f + 0.10f * openProgress
                                        transformOrigin = TransformOrigin(0.5f, 0f)
                                    }
                                    .onSizeChanged { drawerHeightPx = it.height.toFloat() },
                            ) {
                                FolderExpandedDrawer(
                                    folderTile = folderTile,
                                    folderApps = folderApps,
                                    notifications = notifications,
                                    accentColor = globalAccent,
                                    cornerRadiusDp = settings.cornerRadiusDp,
                                    useMonochrome = settings.monochromeTileIcons,
                                    showBadges = settings.showNotificationBadges,
                                    onLaunchApp = { app ->
                                        onExpandedFolderIdChange(null)
                                        onLaunchApp(app)
                                    },
                                    onRemoveApp = { app ->
                                        onRemoveAppFromFolder(folderTile.id, app)
                                    },
                                    onAddApps = { onManageFolderApps(folderTile) },
                                    onCustomizeFolder = {
                                        onExpandedFolderIdChange(null)
                                        onEditTile(folderTile)
                                    },
                                    onClose = { onExpandedFolderIdChange(null) },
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
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    EditBarButton(icon = Icons.Rounded.Add, label = "App", onClick = onAddAppClick)
                    EditBarButton(icon = Icons.Rounded.CreateNewFolder, label = "Folder", onClick = onAddFolderClick)
                    EditBarButton(icon = Icons.Rounded.Widgets, label = "Widget", onClick = onAddWidgetClick)
                    EditBarButton(icon = Icons.Rounded.Schedule, label = "Live", onClick = onAddBuiltInClick)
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
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            HeaderIconButton(Icons.Rounded.Search, "Search apps", onClick = onSearch)
            HeaderIconButton(
                icon = if (editMode) Icons.Rounded.Check else Icons.Rounded.Edit,
                contentDescription = if (editMode) "Done editing" else "Edit tiles",
                tint = if (editMode) globalAccent else Color.White.copy(alpha = 0.92f),
                highlighted = editMode,
                globalAccent = globalAccent,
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
    tint: Color = Color.White.copy(alpha = 0.92f),
    highlighted: Boolean = false,
    globalAccent: Color = Color.White,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(
                if (highlighted) globalAccent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.09f),
            )
            .border(
                width = 0.7.dp,
                color = if (highlighted) globalAccent.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.16f),
                shape = CircleShape,
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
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

private enum class AutoLiveKind {
    PHOTOS,
    CONTACTS,
    CALENDAR,
    MEDIA,
}

private fun detectAutoLiveKind(
    tile: WinChairTile,
    appEntry: WinChairAppEntry?,
    mediaPackages: Set<String>,
): AutoLiveKind? {
    if (tile.kind != TileKind.APP) return null
    val pkg = (tile.packageName ?: "").lowercase()
    val label = (appEntry?.label ?: "").lowercase()
    val hay = "$pkg $label"
    if (pkg.isNotEmpty() && pkg in mediaPackages) {
        return AutoLiveKind.MEDIA
    }
    val isMusicApp = pkg in KNOWN_MUSIC_PACKAGES ||
        MUSIC_APP_REGEX.containsMatchIn(hay) ||
        (MUSIC_FALLBACK_REGEX.containsMatchIn(hay) && !NON_MUSIC_EXCLUDE_REGEX.containsMatchIn(hay))
    return when {
        isMusicApp -> AutoLiveKind.MEDIA
        pkg == "com.google.android.apps.photos" ||
            pkg == "com.nothing.gallery" ||
            PHOTOS_APP_REGEX.containsMatchIn(hay) -> AutoLiveKind.PHOTOS
        pkg == "com.google.android.calendar" ||
            CALENDAR_APP_REGEX.containsMatchIn(hay) -> AutoLiveKind.CALENDAR
        pkg == "com.google.android.contacts" ||
            CONTACTS_APP_REGEX.containsMatchIn(hay) -> AutoLiveKind.CONTACTS
        else -> null
    }
}

private val MUSIC_APP_REGEX = Regex(
    "\\b(spotify|ymusic|ytmusic|poweramp|jiosaavn|saavn|gaana|wynk|soundcloud|tidal|deezer|bandcamp|musicolet|blackplayer|phonograph|auxio|namida|vimusic|innertune|simpmusic|rimusic|apple music|youtube music|amazon music)\\b",
)
private val MUSIC_FALLBACK_REGEX = Regex("\\b(music|audio|podcast|player)\\b")
private val NON_MUSIC_EXCLUDE_REGEX = Regex("\\b(video|recorder|voice|mx player|kmplayer)\\b")
private val PHOTOS_APP_REGEX = Regex("\\b(photos|gallery|pictures)\\b")
private val CALENDAR_APP_REGEX = Regex("\\b(calendar|agenda)\\b")
private val CONTACTS_APP_REGEX = Regex("\\b(contacts|people)\\b")

private val KNOWN_MUSIC_PACKAGES = setOf(
    "com.spotify.music",
    "com.spotify.lite",
    "com.kapp.youtube.final",
    "com.kapp.youtube",
    "com.google.android.apps.youtube.music",
    "com.maxmpz.audioplayer",
    "com.apple.android.music",
    "com.jio.media.jiobeats",
    "com.gaana",
    "com.bsbportal.music",
    "com.soundcloud.android",
    "com.amazon.mp3",
    "com.aspiro.tidal",
    "deezer.android.app",
    "org.videolan.vlc",
    "code.name.monkey.retromusic",
    "com.piyush.music",
    "in.krosbits.musicolet",
    "com.kodarkooperativet.blackplayerex",
    "com.kodarkooperativet.blackplayerfree",
    "com.kabouzeid.gramophone",
    "org.oxycblt.auxio",
    "com.msob7y.namida",
    "it.vfsfitvnm.vimusic",
    "com.zionhuang.music",
    "com.maxrave.simpmusic",
    "it.fast4x.rimusic",
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LiveTileCard(
    launcher: Launcher,
    tile: WinChairTile,
    appEntry: WinChairAppEntry?,
    folderApps: List<WinChairAppEntry>,
    folderBadgeCount: Int,
    notifSummary: PackageNotificationSummary?,
    liveStatus: DeviceLiveStatus,
    liveSnapshot: LiveContentSnapshot,
    liveMedia: LiveMediaInfo?,
    mediaByPackage: Map<String, LiveMediaInfo>,
    mediaPackagesLower: Set<String>,
    hasNotificationAccess: Boolean,
    torchEnabled: Boolean,
    tileWidthDp: Dp,
    tileHeightDp: Dp,
    tileWallpaper: ImageBitmap?,
    tileOriginXProvider: () -> Float,
    tileOriginYProvider: () -> Float,
    scrollYProvider: () -> Int,
    viewportWidthPx: Float,
    viewportHeightPx: Float,
    isExpandedFolder: Boolean,
    isStartActive: Boolean,
    settings: WinChairSettings,
    globalAccent: Color,
    editMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onRequestPermissions: (Array<String>) -> Unit,
    onEnableNotificationAccess: () -> Unit,
    onMediaPlayPause: (String?) -> Unit,
    onMediaNext: (String?) -> Unit,
    onMediaPrev: (String?) -> Unit,
    onReplaceWidget: () -> Unit,
    onUnpin: () -> Unit,
    onCycleSize: () -> Unit,
    onCustomize: () -> Unit,
) {
    val shape = remember(settings.cornerRadiusDp) { RoundedCornerShape(settings.cornerRadiusDp.dp) }
    val baseColor = when {
        tile.kind == TileKind.FLASHLIGHT && torchEnabled -> Color(0xFFFFB300)
        tile.accentColorArgb != null -> Color(tile.accentColorArgb.toInt())
        else -> globalAccent
    }
    val effectiveAlpha = if (settings.acrylicEnabled) {
        settings.tileOpacity.coerceIn(0.22f, 1f)
    } else {
        1f
    }

    val displayLabel = tile.customLabel?.takeIf { it.isNotBlank() }
        ?: appEntry?.label
        ?: when (tile.kind) {
            TileKind.CLOCK -> "Clock"
            TileKind.DEVICE_STATUS -> "Device"
            TileKind.PHOTOS -> "Photos"
            TileKind.CONTACTS -> "People"
            TileKind.CALENDAR -> "Calendar"
            TileKind.MEDIA -> "Now Playing"
            TileKind.STORAGE -> "Storage"
            TileKind.FLASHLIGHT -> "Flashlight"
            TileKind.FOLDER -> "Folder"
            TileKind.WIDGET -> "Widget"
            TileKind.APP -> tile.packageName?.substringAfterLast('.') ?: "App"
        }

    val mediaForApp = remember(tile.packageName, mediaByPackage) {
        val pkg = tile.packageName ?: return@remember null
        mediaByPackage[pkg] ?: mediaByPackage.entries.firstOrNull { it.key.equals(pkg, ignoreCase = true) }?.value
    }

    val autoLiveKind = remember(
        tile.kind,
        tile.packageName,
        tile.showLiveContent,
        tile.size,
        appEntry?.label,
        settings.autoLiveContentForApps,
        mediaPackagesLower,
    ) {
        if (settings.autoLiveContentForApps && tile.showLiveContent && tile.size != TileSize.SMALL) {
            detectAutoLiveKind(tile, appEntry, mediaPackagesLower)
        } else {
            null
        }
    }

    val isPhotoBacked = (tile.kind == TileKind.PHOTOS && liveSnapshot.photos.isNotEmpty()) ||
        (tile.kind == TileKind.CONTACTS && liveSnapshot.contacts.isNotEmpty()) ||
        (tile.kind == TileKind.MEDIA && liveMedia?.albumArt != null) ||
        (autoLiveKind == AutoLiveKind.PHOTOS && liveSnapshot.photos.isNotEmpty()) ||
        (autoLiveKind == AutoLiveKind.CONTACTS && liveSnapshot.contacts.isNotEmpty()) ||
        (autoLiveKind == AutoLiveKind.MEDIA && mediaForApp?.albumArt != null)

    val useTileWallpaper = settings.tileWallpaperEnabled &&
        tileWallpaper != null &&
        tile.kind != TileKind.WIDGET &&
        !(tile.kind == TileKind.FLASHLIGHT && torchEnabled) &&
        !isPhotoBacked

    val tileBackgroundBrush = remember(baseColor, effectiveAlpha, tile.kind, torchEnabled, useTileWallpaper) {
        when {
            useTileWallpaper -> SolidColor(Color.Black)
            tile.kind == TileKind.WIDGET -> Brush.verticalGradient(
                listOf(
                    Color(0xFF1A1E24).copy(alpha = effectiveAlpha.coerceAtLeast(0.58f)),
                    Color(0xFF111419).copy(alpha = effectiveAlpha.coerceAtLeast(0.68f)),
                ),
            )
            tile.kind == TileKind.FLASHLIGHT && torchEnabled -> Brush.linearGradient(
                colors = listOf(
                    Color(0xFFFFD54F).copy(alpha = 0.96f),
                    Color(0xFFE68900).copy(alpha = 0.92f),
                ),
            )
            else -> Brush.linearGradient(
                colors = listOf(
                    baseColor.copy(alpha = (effectiveAlpha + 0.06f).coerceAtMost(1f)),
                    baseColor.copy(alpha = effectiveAlpha),
                ),
            )
        }
    }

    val borderBrush = remember(settings.fluentBorderHighlight, editMode, torchEnabled, tile.kind, useTileWallpaper) {
        when {
            editMode -> SolidColor(Color.White.copy(alpha = 0.65f))
            tile.kind == TileKind.FLASHLIGHT && torchEnabled -> SolidColor(Color(0xFFFFF3C4).copy(alpha = 0.85f))
            useTileWallpaper && settings.fluentBorderHighlight -> Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = 0.30f),
                    Color.White.copy(alpha = 0.09f),
                ),
            )
            settings.fluentBorderHighlight -> Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = 0.24f),
                    Color.White.copy(alpha = 0.05f),
                ),
            )
            else -> SolidColor(Color.Transparent)
        }
    }

    val showNotifSnippet = tile.kind == TileKind.APP &&
        autoLiveKind == null &&
        tile.showLiveContent &&
        settings.showLiveTileSnippets &&
        tile.size != TileSize.SMALL &&
        notifSummary != null &&
        (!notifSummary.latestTitle.isNullOrBlank() || !notifSummary.latestText.isNullOrBlank())

    // Stagger live tile flip phase by tile hash so tiles feel organically alive rather than robotic.
    val phaseOffset = remember(tile.id) { kotlin.math.abs(tile.id.hashCode()) % 3 }
    val showSnippetFrame = showNotifSnippet && ((liveStatus.tickCount + phaseOffset) % 2L == 1L)

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && !editMode) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessHigh),
        label = "pressScale_${tile.id}",
    )

    val tintColor = remember(baseColor, settings.tileWallpaperTintOpacity) {
        baseColor.copy(alpha = settings.tileWallpaperTintOpacity.coerceIn(0f, 0.75f))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(shape)
            .background(tileBackgroundBrush)
            .drawBehind {
                // Draw-phase tile-only AMOLED wallpaper cutout (ZERO recompositions while scrolling!)
                val wp = tileWallpaper
                if (useTileWallpaper && wp != null && viewportWidthPx > 1f && viewportHeightPx > 1f) {
                    val imgW = wp.width.toFloat()
                    val imgH = wp.height.toFloat()
                    val parallaxExtra = if (settings.tileWallpaperParallax) viewportHeightPx * 0.22f else 0f
                    val targetH = viewportHeightPx + parallaxExtra
                    val scale = maxOf(viewportWidthPx / imgW, targetH / imgH)
                    val drawW = imgW * scale
                    val drawH = imgH * scale
                    val centerCropX = (viewportWidthPx - drawW) / 2f
                    val centerCropY = (targetH - drawH) / 2f
                    val scrollVal = scrollYProvider().toFloat()
                    val parallaxShift = if (settings.tileWallpaperParallax) {
                        (scrollVal * 0.22f).coerceIn(0f, parallaxExtra)
                    } else {
                        0f
                    }
                    val originX = tileOriginXProvider()
                    val originY = tileOriginYProvider() - scrollVal
                    val dstX = (centerCropX - originX).roundToInt()
                    val dstY = (centerCropY - originY - parallaxShift).roundToInt()
                    drawImage(
                        image = wp,
                        dstOffset = IntOffset(dstX, dstY),
                        dstSize = IntSize(drawW.roundToInt(), drawH.roundToInt()),
                    )
                    if (tintColor.alpha > 0.01f) {
                        drawRect(color = tintColor)
                    }
                }
            }
            .border(
                width = if (editMode) 1.5.dp else 0.8.dp,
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

            TileKind.PHOTOS -> PhotosLiveTileContent(
                photos = liveSnapshot.photos,
                hasPermission = liveSnapshot.hasPhotosPermission,
                tickCount = liveStatus.tickCount + phaseOffset,
                size = tile.size,
                label = displayLabel,
                isStartActive = isStartActive,
            )

            TileKind.CONTACTS -> ContactsLiveTileContent(
                contacts = liveSnapshot.contacts,
                hasPermission = liveSnapshot.hasContactsPermission,
                tickCount = liveStatus.tickCount + phaseOffset,
                size = tile.size,
                label = displayLabel,
            )

            TileKind.CALENDAR -> CalendarLiveTileContent(
                liveStatus = liveStatus,
                events = liveSnapshot.events,
                hasPermission = liveSnapshot.hasCalendarPermission,
                tickCount = liveStatus.tickCount + phaseOffset,
                size = tile.size,
                label = displayLabel,
                onAllowClick = null,
            )

            TileKind.MEDIA -> MediaLiveTileContent(
                media = liveMedia,
                size = tile.size,
                label = displayLabel,
                accentColor = baseColor,
                hasNotificationAccess = hasNotificationAccess,
                showControls = !editMode,
                isStartActive = isStartActive,
                onPlayPause = { onMediaPlayPause(liveMedia?.packageName) },
                onNext = { onMediaNext(liveMedia?.packageName) },
                onPrev = { onMediaPrev(liveMedia?.packageName) },
                onEnableAccess = onEnableNotificationAccess,
            )

            TileKind.STORAGE -> StorageLiveTileContent(
                liveStatus = liveStatus,
                size = tile.size,
                label = displayLabel,
            )

            TileKind.FLASHLIGHT -> FlashlightLiveTileContent(
                enabled = torchEnabled,
                size = tile.size,
                label = displayLabel,
            )

            TileKind.FOLDER -> FolderLiveTileContent(
                folderApps = folderApps,
                size = tile.size,
                label = displayLabel,
                tickCount = liveStatus.tickCount + phaseOffset,
                useMonochrome = settings.monochromeTileIcons,
                cornerRadiusDp = settings.cornerRadiusDp,
                isExpanded = isExpandedFolder,
                hideLabel = editMode,
            )

            TileKind.WIDGET -> Box(modifier = Modifier.fillMaxSize()) {
                WidgetTileContent(
                    launcher = launcher,
                    appWidgetId = tile.appWidgetId,
                    label = displayLabel,
                    tileWidthDp = tileWidthDp,
                    tileHeightDp = tileHeightDp,
                    cornerRadiusDp = settings.cornerRadiusDp,
                    onReplaceWidget = onReplaceWidget,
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
                when {
                    autoLiveKind == AutoLiveKind.PHOTOS &&
                        liveSnapshot.hasPhotosPermission &&
                        liveSnapshot.photos.isNotEmpty() -> {
                        PhotosLiveTileContent(
                            photos = liveSnapshot.photos,
                            hasPermission = true,
                            tickCount = liveStatus.tickCount + phaseOffset,
                            size = tile.size,
                            label = displayLabel,
                            isStartActive = isStartActive,
                        )
                    }

                    autoLiveKind == AutoLiveKind.CALENDAR -> {
                        CalendarLiveTileContent(
                            liveStatus = liveStatus,
                            events = liveSnapshot.events,
                            hasPermission = liveSnapshot.hasCalendarPermission,
                            tickCount = liveStatus.tickCount + phaseOffset,
                            size = tile.size,
                            label = displayLabel,
                            onAllowClick = if (!editMode && !liveSnapshot.hasCalendarPermission) {
                                { onRequestPermissions(arrayOf(android.Manifest.permission.READ_CALENDAR)) }
                            } else {
                                null
                            },
                        )
                    }

                    autoLiveKind == AutoLiveKind.CONTACTS &&
                        liveSnapshot.hasContactsPermission &&
                        liveSnapshot.contacts.isNotEmpty() -> {
                        ContactsLiveTileContent(
                            contacts = liveSnapshot.contacts,
                            hasPermission = true,
                            tickCount = liveStatus.tickCount + phaseOffset,
                            size = tile.size,
                            label = displayLabel,
                        )
                    }

                    autoLiveKind == AutoLiveKind.MEDIA && mediaForApp != null -> {
                        MediaLiveTileContent(
                            media = mediaForApp,
                            size = tile.size,
                            label = displayLabel,
                            accentColor = baseColor,
                            hasNotificationAccess = hasNotificationAccess,
                            showControls = !editMode,
                            isStartActive = isStartActive,
                            onPlayPause = { onMediaPlayPause(mediaForApp.packageName) },
                            onNext = { onMediaNext(mediaForApp.packageName) },
                            onPrev = { onMediaPrev(mediaForApp.packageName) },
                            onEnableAccess = onEnableNotificationAccess,
                        )
                    }

                    else -> {
                        Box(modifier = Modifier.fillMaxSize()) {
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

                            if (!editMode && autoLiveKind == AutoLiveKind.PHOTOS && !liveSnapshot.hasPhotosPermission) {
                                InlineAllowLiveChip(
                                    text = "Live",
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(7.dp),
                                    onClick = { onRequestPermissions(WinChairLiveContentProvider.photosPermissions()) },
                                )
                            } else if (!editMode && autoLiveKind == AutoLiveKind.CONTACTS && !liveSnapshot.hasContactsPermission) {
                                InlineAllowLiveChip(
                                    text = "Live",
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(7.dp),
                                    onClick = { onRequestPermissions(arrayOf(android.Manifest.permission.READ_CONTACTS)) },
                                )
                            } else if (!editMode && autoLiveKind == AutoLiveKind.MEDIA && !hasNotificationAccess) {
                                InlineAllowLiveChip(
                                    text = "Live",
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(7.dp),
                                    onClick = onEnableNotificationAccess,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Ultra-subtle Windows 11 Fluent sheen along top edge (skipped on widgets & photo-backed tiles)
        if (tile.kind != TileKind.WIDGET && !isPhotoBacked && settings.fluentBorderHighlight) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.055f),
                                Color.Transparent,
                            ),
                        ),
                    ),
            )
        }

        // Crisp Fluent border overlay on top of widgets so opaque RemoteViews match WinChair corners
        if (tile.kind == TileKind.WIDGET && (settings.fluentBorderHighlight || editMode)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .border(
                        width = if (editMode) 1.5.dp else 0.85.dp,
                        brush = borderBrush,
                        shape = shape,
                    ),
            )
        }

        // Notification badge pill (top-right) when not in Edit Mode (aggregated for Folders)
        val effectiveBadgeCount = if (tile.kind == TileKind.FOLDER) {
            folderBadgeCount
        } else {
            notifSummary?.count ?: 0
        }
        if (!editMode && settings.showNotificationBadges && effectiveBadgeCount > 0) {
            val badgeText = if (effectiveBadgeCount > 99) "99+" else effectiveBadgeCount.toString()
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
private fun InlineAllowLiveChip(
    text: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.42f))
            .border(0.6.dp, Color.White.copy(alpha = 0.3f), CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 7.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = Color.White.copy(alpha = 0.9f),
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
        )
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
        TileSize.SMALL -> if (useMonochrome && appEntry?.monoIconBitmap != null) 38.dp else 34.dp
        TileSize.MEDIUM -> if (useMonochrome && appEntry?.monoIconBitmap != null) 68.dp else 58.dp
        TileSize.WIDE -> if (useMonochrome && appEntry?.monoIconBitmap != null) 72.dp else 62.dp
        TileSize.LARGE -> if (useMonochrome && appEntry?.monoIconBitmap != null) 96.dp else 82.dp
    }

    val activeImage = rememberImageBitmap(activeBitmap)

    Box(modifier = Modifier.fillMaxSize()) {
        if (activeImage != null) {
            Image(
                bitmap = activeImage,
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
            .padding(if (size == TileSize.SMALL) 4.dp else 13.dp),
    ) {
        if (size == TileSize.SMALL) {
            Text(
                text = liveStatus.timeText,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Normal,
                modifier = Modifier.align(Alignment.Center),
            )
        } else {
            Column(modifier = Modifier.align(Alignment.CenterStart)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = liveStatus.timeText,
                        color = Color.White,
                        fontSize = when (size) {
                            TileSize.WIDE -> 50.sp
                            TileSize.LARGE -> 66.sp
                            else -> 32.sp
                        },
                        fontWeight = FontWeight.Light,
                        letterSpacing = (-1.5).sp,
                        lineHeight = when (size) {
                            TileSize.WIDE -> 52.sp
                            TileSize.LARGE -> 68.sp
                            else -> 34.sp
                        },
                    )
                    if (liveStatus.amPmText.isNotEmpty()) {
                        Text(
                            text = " ${liveStatus.amPmText}",
                            color = Color.White.copy(alpha = 0.80f),
                            fontSize = if (size == TileSize.MEDIUM) 12.sp else 16.sp,
                            fontWeight = FontWeight.Light,
                            modifier = Modifier.padding(bottom = 7.dp),
                        )
                    }
                }
                Text(
                    text = "${liveStatus.dayOfWeek}, ${liveStatus.dateText}",
                    color = Color.White.copy(alpha = 0.88f),
                    fontSize = if (size == TileSize.MEDIUM) 12.sp else 15.sp,
                    fontWeight = FontWeight.Light,
                )
            }
            if (liveStatus.batteryPercent >= 0 && size != TileSize.MEDIUM) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.16f))
                        .border(0.6.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(
                        imageVector = if (liveStatus.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                        contentDescription = null,
                        tint = if (liveStatus.isCharging) Color(0xFF9BF6A0) else Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = "${liveStatus.batteryPercent}%",
                        color = Color.White.copy(alpha = 0.92f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
            Text(
                text = label,
                color = Color.White.copy(alpha = 0.7f),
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
                            tint = Color.White.copy(alpha = 0.82f),
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = alarm,
                            color = Color.White.copy(alpha = 0.82f),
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
    val ramPct = liveStatus.ramUsedPercent.coerceIn(0, 100)
    val ramColor = when {
        ramPct >= 88 -> Color(0xFFFF9F43)
        else -> Color(0xFFA78BFA)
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
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = if (liveStatus.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                            contentDescription = null,
                            tint = gaugeColor,
                            modifier = Modifier.size(19.dp),
                        )
                        Text(
                            text = if (liveStatus.batteryPercent >= 0) "$pct%" else "--",
                            color = Color.White,
                            fontSize = if (size == TileSize.LARGE) 38.sp else 26.sp,
                            fontWeight = FontWeight.Light,
                        )
                    }
                    if (liveStatus.refreshRateHz > 0) {
                        Text(
                            text = "${liveStatus.refreshRateHz}Hz",
                            color = Color.White.copy(alpha = 0.72f),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.08f))
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }

                // Battery bar
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = if (liveStatus.isCharging) "Charging" else "Battery",
                            color = Color.White.copy(alpha = 0.65f),
                            fontSize = 10.sp,
                        )
                        liveStatus.batteryTempC?.let { temp ->
                            Text(
                                text = "${"%.1f".format(temp)}°C",
                                color = Color.White.copy(alpha = 0.65f),
                                fontSize = 10.sp,
                            )
                        }
                    }
                    FluentProgressBar(
                        fraction = if (liveStatus.batteryPercent >= 0) pct / 100f else 0f,
                        color = gaugeColor,
                    )
                }

                // RAM bar
                if (liveStatus.ramUsedPercent >= 0) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "RAM",
                                color = Color.White.copy(alpha = 0.65f),
                                fontSize = 10.sp,
                            )
                            Text(
                                text = if (size != TileSize.MEDIUM && liveStatus.ramSummary.isNotEmpty()) {
                                    "${liveStatus.ramSummary} ($ramPct%)"
                                } else {
                                    "$ramPct%"
                                },
                                color = Color.White.copy(alpha = 0.72f),
                                fontSize = 10.sp,
                            )
                        }
                        FluentProgressBar(
                            fraction = ramPct / 100f,
                            color = ramColor,
                        )
                    }
                }

                if (liveStatus.storageSummary.isNotEmpty()) {
                    Text(
                        text = liveStatus.storageSummary.substringBefore(" of "),
                        color = Color.White.copy(alpha = 0.58f),
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Text(
                text = label,
                color = Color.White.copy(alpha = 0.80f),
                fontSize = 11.sp,
                modifier = Modifier.align(Alignment.BottomStart),
            )
        }
    }
}

@Composable
private fun FluentProgressBar(
    fraction: Float,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val clamped = fraction.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(4.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.14f)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = clamped
                    transformOrigin = TransformOrigin(0f, 0.5f)
                }
                .clip(CircleShape)
                .background(color),
        )
    }
}

@Composable
private fun PhotosLiveTileContent(
    photos: List<LivePhotoItem>,
    hasPermission: Boolean,
    tickCount: Long,
    size: TileSize,
    label: String,
    isStartActive: Boolean = true,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        if (hasPermission && photos.isNotEmpty()) {
            val activeIndex = ((tickCount % photos.size.toLong()).toInt() + photos.size) % photos.size
            val activePhoto = photos[activeIndex]
            Crossfade(
                targetState = activePhoto,
                animationSpec = tween(durationMillis = 650),
                label = "photosTile",
            ) { item ->
                val img = rememberImageBitmap(item.thumbnail)
                if (img != null) {
                    val drift = if (isStartActive) {
                        val transition = rememberInfiniteTransition(label = "photoDrift_${item.id}")
                        transition.animateFloat(
                            initialValue = 1.0f,
                            targetValue = 1.07f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(durationMillis = 9_000, easing = LinearEasing),
                                repeatMode = RepeatMode.Reverse,
                            ),
                            label = "photoScale_${item.id}",
                        ).value
                    } else {
                        1.0f
                    }
                    Image(
                        bitmap = img,
                        contentDescription = label,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = drift
                                scaleY = drift
                            },
                    )
                }
            }
            if (size != TileSize.SMALL) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.62f)),
                            ),
                        ),
                )
                Text(
                    text = label,
                    color = Color.White,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.PhotoLibrary,
                    contentDescription = label,
                    tint = Color.White,
                    modifier = Modifier.size(if (size == TileSize.SMALL) 24.dp else 34.dp),
                )
                if (size != TileSize.SMALL) {
                    Text(
                        text = if (hasPermission) "No photos yet" else "Tap to allow photos",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                    )
                }
            }
            if (size != TileSize.SMALL) {
                Text(
                    text = label,
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 11.sp,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                )
            }
        }
    }
}

@Composable
private fun ContactsLiveTileContent(
    contacts: List<LiveContactItem>,
    hasPermission: Boolean,
    tickCount: Long,
    size: TileSize,
    label: String,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        if (hasPermission && contacts.isNotEmpty()) {
            val cols = when (size) {
                TileSize.SMALL -> 2
                TileSize.WIDE -> 4
                else -> 3
            }
            val rows = when (size) {
                TileSize.SMALL -> 2
                TileSize.WIDE -> 2
                else -> 3
            }
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                for (r in 0 until rows) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        for (c in 0 until cols) {
                            val cellIndex = r * cols + c
                            val contactIdx = (((tickCount + cellIndex) % contacts.size.toLong()).toInt() + contacts.size) % contacts.size
                            val contact = contacts[contactIdx]
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .background(Color(contact.colorArgb.toInt())),
                                contentAlignment = Alignment.Center,
                            ) {
                                Crossfade(
                                    targetState = contact,
                                    animationSpec = tween(durationMillis = 550),
                                    label = "peopleCell_$cellIndex",
                                ) { item ->
                                    val photoImg = rememberImageBitmap(item.photoBitmap)
                                    if (photoImg != null) {
                                        Image(
                                            bitmap = photoImg,
                                            contentDescription = item.displayName,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier.fillMaxSize(),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = item.initials,
                                                color = Color.White.copy(alpha = 0.94f),
                                                fontSize = when (size) {
                                                    TileSize.SMALL -> 10.sp
                                                    TileSize.LARGE -> 22.sp
                                                    else -> 14.sp
                                                },
                                                fontWeight = FontWeight.Light,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (size != TileSize.SMALL) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f)),
                            ),
                        ),
                )
                Text(
                    text = label,
                    color = Color.White,
                    fontSize = 12.sp,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 9.dp, vertical = 6.dp),
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Contacts,
                    contentDescription = label,
                    tint = Color.White,
                    modifier = Modifier.size(if (size == TileSize.SMALL) 24.dp else 32.dp),
                )
                if (size != TileSize.SMALL) {
                    Text(
                        text = if (hasPermission) "No contacts" else "Tap for People",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                    )
                }
            }
            if (size != TileSize.SMALL) {
                Text(
                    text = label,
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 11.sp,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                )
            }
        }
    }
}

private fun eventCountdownLabel(ev: LiveCalendarEvent): String? {
    if (ev.isAllDay || ev.beginTimeMs <= 0L) return null
    val diffMs = ev.beginTimeMs - System.currentTimeMillis()
    val diffMin = diffMs / 60_000L
    return when {
        diffMin in -60..0 -> "Now"
        diffMin in 1..59 -> "In ${diffMin}m"
        diffMin in 60..(6 * 60) -> "In ${diffMin / 60}h"
        else -> null
    }
}

@Composable
private fun CalendarLiveTileContent(
    liveStatus: DeviceLiveStatus,
    events: List<LiveCalendarEvent>,
    hasPermission: Boolean,
    tickCount: Long,
    size: TileSize,
    label: String,
    onAllowClick: (() -> Unit)?,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(if (size == TileSize.SMALL) 4.dp else 11.dp),
    ) {
        when (size) {
            TileSize.SMALL -> {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = liveStatus.dayShort,
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = liveStatus.dayNumber,
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Light,
                        lineHeight = 20.sp,
                    )
                }
            }

            TileSize.MEDIUM -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 14.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top,
                    ) {
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = liveStatus.dayNumber,
                                color = Color.White,
                                fontSize = 36.sp,
                                fontWeight = FontWeight.Light,
                                lineHeight = 36.sp,
                            )
                            Text(
                                text = liveStatus.dayShort,
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(bottom = 5.dp),
                            )
                        }
                        if (hasPermission && events.isNotEmpty()) {
                            eventCountdownLabel(events.first())?.let { pill ->
                                Text(
                                    text = pill,
                                    color = Color.White,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.34f))
                                        .border(0.6.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }

                    if (hasPermission && events.isNotEmpty()) {
                        val ev = events[((tickCount % events.size.toLong()).toInt() + events.size) % events.size]
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(Color(ev.colorArgb.toInt())),
                                )
                                Text(
                                    text = ev.title,
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = ev.timeLabel,
                                color = Color.White.copy(alpha = 0.72f),
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    } else {
                        Text(
                            text = if (hasPermission) "No events soon" else "Tap for agenda",
                            color = Color.White.copy(alpha = 0.76f),
                            fontSize = 11.sp,
                            maxLines = 1,
                        )
                    }
                }
                Text(
                    text = label,
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 11.sp,
                    modifier = Modifier.align(Alignment.BottomStart),
                )
                onAllowClick?.let { allow ->
                    InlineAllowLiveChip(
                        text = "Allow",
                        modifier = Modifier.align(Alignment.BottomEnd),
                        onClick = allow,
                    )
                }
            }

            TileSize.WIDE, TileSize.LARGE -> {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.width(if (size == TileSize.LARGE) 96.dp else 72.dp),
                    ) {
                        Text(
                            text = liveStatus.dayShort,
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = if (size == TileSize.LARGE) 16.sp else 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = liveStatus.dayNumber,
                            color = Color.White,
                            fontSize = if (size == TileSize.LARGE) 54.sp else 44.sp,
                            fontWeight = FontWeight.Light,
                            lineHeight = if (size == TileSize.LARGE) 54.sp else 44.sp,
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (hasPermission && events.isNotEmpty()) {
                            val maxEvents = if (size == TileSize.LARGE) 4 else 2
                            events.take(maxEvents).forEach { ev ->
                                val countdown = eventCountdownLabel(ev)
                                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(Color(ev.colorArgb.toInt())),
                                        )
                                        Text(
                                            text = ev.title,
                                            color = Color.White,
                                            fontSize = if (size == TileSize.LARGE) 14.sp else 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        if (countdown != null) {
                                            Text(
                                                text = countdown,
                                                color = Color.White,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(Color.Black.copy(alpha = 0.32f))
                                                    .padding(horizontal = 6.dp, vertical = 1.dp),
                                            )
                                        }
                                    }
                                    Text(
                                        text = ev.timeLabel,
                                        color = Color.White.copy(alpha = 0.72f),
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = liveStatus.dayOfWeek,
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Light,
                            )
                            Text(
                                text = if (hasPermission) "No upcoming events" else "Tap to allow calendar access",
                                color = Color.White.copy(alpha = 0.75f),
                                fontSize = 12.sp,
                            )
                        }
                    }
                }
                Text(
                    text = label,
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 11.sp,
                    modifier = Modifier.align(Alignment.BottomStart),
                )
                onAllowClick?.let { allow ->
                    InlineAllowLiveChip(
                        text = "Allow",
                        modifier = Modifier.align(Alignment.BottomEnd),
                        onClick = allow,
                    )
                }
            }
        }
    }
}

@Composable
private fun MediaLiveTileContent(
    media: LiveMediaInfo?,
    size: TileSize,
    label: String,
    accentColor: Color,
    hasNotificationAccess: Boolean,
    showControls: Boolean = true,
    isStartActive: Boolean = true,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onEnableAccess: () -> Unit,
) {
    // Tick playback progress locally once per second ONLY while actively playing & visible.
    var nowMs by remember(media?.packageName, media?.title, media?.isPlaying, media?.updatedAtMs) {
        mutableLongStateOf(System.currentTimeMillis())
    }
    LaunchedEffect(media?.isPlaying, media?.durationMs, media?.title, isStartActive) {
        if (isStartActive && media != null && media.isPlaying && media.durationMs > 0L) {
            while (true) {
                delay(1_000L)
                nowMs = System.currentTimeMillis()
            }
        }
    }

    val currentPosMs = if (media != null && media.durationMs > 0L) {
        val elapsed = if (media.isPlaying) (nowMs - media.updatedAtMs).coerceAtLeast(0L) else 0L
        (media.positionMs + elapsed).coerceIn(0L, media.durationMs)
    } else {
        0L
    }
    val progressFraction = if (media != null && media.durationMs > 0L) {
        (currentPosMs.toFloat() / media.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val albumArtImg = rememberImageBitmap(media?.albumArt)

    Box(modifier = Modifier.fillMaxSize()) {
        if (albumArtImg != null && media != null) {
            Image(
                bitmap = albumArtImg,
                contentDescription = media.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(if (media.isLastPlayed) 0.34f else 0.56f),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                accentColor.copy(alpha = 0.24f),
                                Color.Black.copy(alpha = 0.72f),
                            ),
                        ),
                    ),
            )
        }

        if (media == null) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = label,
                    tint = Color.White,
                    modifier = Modifier.size(if (size == TileSize.SMALL) 24.dp else 32.dp),
                )
                if (size != TileSize.SMALL) {
                    Text(
                        text = if (hasNotificationAccess) "Nothing playing" else "Enable Notification Access",
                        color = Color.White.copy(alpha = 0.82f),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (size != TileSize.SMALL) {
                Text(
                    text = label,
                    color = Color.White.copy(alpha = 0.75f),
                    fontSize = 11.sp,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                )
                if (!hasNotificationAccess) {
                    InlineAllowLiveChip(
                        text = "Allow",
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(7.dp),
                        onClick = onEnableAccess,
                    )
                }
            }
        } else if (size == TileSize.SMALL) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                if (media.isPlaying) {
                    AnimatedEqualizerBars(color = Color.White, barHeightMax = 20.dp, animate = isStartActive)
                } else {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = media.title,
                        tint = Color.White,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
        } else if (size == TileSize.MEDIUM) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    if (albumArtImg != null) {
                        Image(
                            bitmap = albumArtImg,
                            contentDescription = media.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .border(0.7.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(5.dp)),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.size(24.dp),
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (media.isPlaying) {
                            AnimatedEqualizerBars(color = Color(0xFF7EE787), barHeightMax = 11.dp, animate = isStartActive)
                        } else {
                            Text(
                                text = if (media.isLastPlayed) "RECENT" else "PAUSED",
                                color = Color.White.copy(alpha = 0.72f),
                                fontSize = 8.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.5.sp,
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = media.title,
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    media.artist?.let { artist ->
                        Text(
                            text = artist,
                            color = Color.White.copy(alpha = 0.78f),
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (showControls) label else "",
                        color = Color.White.copy(alpha = 0.70f),
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (showControls) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            MediaControlButton(
                                icon = Icons.Rounded.SkipPrevious,
                                contentDescription = "Previous",
                                size = 24.dp,
                                iconSize = 14.dp,
                                onClick = onPrev,
                            )
                            MediaControlButton(
                                icon = if (media.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (media.isPlaying) "Pause" else "Play",
                                size = 24.dp,
                                iconSize = 15.dp,
                                filled = true,
                                onClick = onPlayPause,
                            )
                            MediaControlButton(
                                icon = Icons.Rounded.SkipNext,
                                contentDescription = "Next",
                                size = 24.dp,
                                iconSize = 14.dp,
                                onClick = onNext,
                            )
                        }
                    }
                }
            }
        } else {
            // WIDE & LARGE rich player layout
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (albumArtImg != null) {
                    Image(
                        bitmap = albumArtImg,
                        contentDescription = media.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(if (size == TileSize.LARGE) 112.dp else 78.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .border(0.8.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(7.dp)),
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(if (size == TileSize.LARGE) 6.dp else 3.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (media.isPlaying) {
                            AnimatedEqualizerBars(color = Color(0xFF7EE787), barHeightMax = 12.dp, animate = isStartActive)
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.55f)),
                            )
                        }
                        Text(
                            text = when {
                                media.isPlaying -> "NOW PLAYING · ${label.uppercase()}"
                                media.isLastPlayed -> "LAST PLAYED · ${label.uppercase()}"
                                else -> "PAUSED · ${label.uppercase()}"
                            },
                            color = Color.White.copy(alpha = 0.78f),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.6.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = media.title,
                        color = Color.White,
                        fontSize = if (size == TileSize.LARGE) 20.sp else 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = if (size == TileSize.LARGE) 2 else 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val subtitleText = listOfNotNull(media.artist, media.album?.takeIf { size == TileSize.LARGE })
                        .joinToString(" · ")
                    if (subtitleText.isNotEmpty()) {
                        Text(
                            text = subtitleText,
                            color = Color.White.copy(alpha = 0.80f),
                            fontSize = if (size == TileSize.LARGE) 13.sp else 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (showControls) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                MediaControlButton(
                                    icon = Icons.Rounded.SkipPrevious,
                                    contentDescription = "Previous",
                                    size = if (size == TileSize.LARGE) 36.dp else 28.dp,
                                    iconSize = if (size == TileSize.LARGE) 20.dp else 16.dp,
                                    onClick = onPrev,
                                )
                                MediaControlButton(
                                    icon = if (media.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (media.isPlaying) "Pause" else "Play",
                                    size = if (size == TileSize.LARGE) 40.dp else 32.dp,
                                    iconSize = if (size == TileSize.LARGE) 22.dp else 18.dp,
                                    filled = true,
                                    onClick = onPlayPause,
                                )
                                MediaControlButton(
                                    icon = Icons.Rounded.SkipNext,
                                    contentDescription = "Next",
                                    size = if (size == TileSize.LARGE) 36.dp else 28.dp,
                                    iconSize = if (size == TileSize.LARGE) 20.dp else 16.dp,
                                    onClick = onNext,
                                )
                            }
                            if (media.durationMs > 0L) {
                                Text(
                                    text = "${formatMediaTime(currentPosMs)} / ${formatMediaTime(media.durationMs)}",
                                    color = Color.White.copy(alpha = 0.68f),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Sleek GPU-scaled live playback progress bar along bottom edge
        if (media != null && size != TileSize.SMALL && media.durationMs > 0L) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(Color.White.copy(alpha = 0.16f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = progressFraction
                            transformOrigin = TransformOrigin(0f, 0.5f)
                        }
                        .background(if (media.isPlaying) Color(0xFF7EE787) else Color.White.copy(alpha = 0.72f)),
                )
            }
        }
    }
}

private fun formatMediaTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return "$mins:${if (secs < 10) "0" else ""}$secs"
}

@Composable
private fun MediaControlButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    size: Dp,
    iconSize: Dp,
    filled: Boolean = false,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(if (filled) Color.White.copy(alpha = 0.90f) else Color.Black.copy(alpha = 0.34f))
            .border(
                width = 0.7.dp,
                color = if (filled) Color.White else Color.White.copy(alpha = 0.28f),
                shape = CircleShape,
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (filled) Color(0xFF101216) else Color.White,
            modifier = Modifier.size(iconSize),
        )
    }
}

@Composable
private fun AnimatedEqualizerBars(
    color: Color,
    barHeightMax: Dp,
    animate: Boolean = true,
) {
    val barModifier: (Float) -> Modifier = { frac ->
        Modifier
            .width(2.5.dp)
            .fillMaxHeight()
            .graphicsLayer {
                scaleY = frac
                transformOrigin = TransformOrigin(0.5f, 1f)
            }
            .clip(CircleShape)
            .background(color)
    }
    if (!animate) {
        Row(
            modifier = Modifier.height(barHeightMax),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Box(modifier = barModifier(0.55f))
            Box(modifier = barModifier(0.85f))
            Box(modifier = barModifier(0.45f))
        }
        return
    }
    val transition = rememberInfiniteTransition(label = "eqBars")
    val h1 by transition.animateFloat(
        initialValue = 0.32f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
        label = "eq1",
    )
    val h2 by transition.animateFloat(
        initialValue = 0.95f,
        targetValue = 0.28f,
        animationSpec = infiniteRepeatable(tween(530), RepeatMode.Reverse),
        label = "eq2",
    )
    val h3 by transition.animateFloat(
        initialValue = 0.42f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(tween(370), RepeatMode.Reverse),
        label = "eq3",
    )
    Row(
        modifier = Modifier.height(barHeightMax),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Box(modifier = barModifier(h1))
        Box(modifier = barModifier(h2))
        Box(modifier = barModifier(h3))
    }
}

@Composable
private fun StorageLiveTileContent(
    liveStatus: DeviceLiveStatus,
    size: TileSize,
    label: String,
) {
    val usedPct = liveStatus.storageUsedPercent.coerceIn(0, 100)
    val barColor = when {
        usedPct >= 90 -> Color(0xFFFF6B6B)
        usedPct >= 78 -> Color(0xFFFFB74D)
        else -> Color(0xFF4CC2FF)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(if (size == TileSize.SMALL) 4.dp else 11.dp),
    ) {
        if (size == TileSize.SMALL) {
            Text(
                text = if (liveStatus.storageUsedPercent >= 0) "$usedPct%" else "--",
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
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Storage,
                        contentDescription = null,
                        tint = barColor,
                        modifier = Modifier.size(19.dp),
                    )
                    Text(
                        text = if (liveStatus.storageUsedPercent >= 0) "$usedPct% used" else "--",
                        color = Color.White,
                        fontSize = if (size == TileSize.LARGE) 28.sp else 20.sp,
                        fontWeight = FontWeight.Light,
                    )
                }
                FluentProgressBar(
                    fraction = if (liveStatus.storageUsedPercent >= 0) usedPct / 100f else 0f,
                    color = barColor,
                )
                if (liveStatus.storageSummary.isNotEmpty()) {
                    Text(
                        text = liveStatus.storageSummary,
                        color = Color.White.copy(alpha = 0.78f),
                        fontSize = 11.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Text(
                text = label,
                color = Color.White.copy(alpha = 0.78f),
                fontSize = 11.sp,
                modifier = Modifier.align(Alignment.BottomStart),
            )
        }
    }
}

@Composable
private fun FlashlightLiveTileContent(
    enabled: Boolean,
    size: TileSize,
    label: String,
) {
    val contentTint = if (enabled) Color(0xFF1A1400) else Color.White
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(if (size == TileSize.SMALL) 6.dp else 12.dp),
    ) {
        Icon(
            imageVector = if (enabled) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
            contentDescription = label,
            tint = contentTint,
            modifier = Modifier
                .size(
                    when (size) {
                        TileSize.SMALL -> 28.dp
                        TileSize.LARGE -> 64.dp
                        else -> 42.dp
                    },
                )
                .align(Alignment.Center)
                .offset(y = if (size == TileSize.SMALL) 0.dp else (-6).dp),
        )
        if (size != TileSize.SMALL) {
            Text(
                text = "$label · ${if (enabled) "ON" else "OFF"}",
                color = contentTint.copy(alpha = 0.9f),
                fontSize = 12.sp,
                fontWeight = if (enabled) FontWeight.SemiBold else FontWeight.Normal,
                modifier = Modifier.align(Alignment.BottomStart),
            )
        }
    }
}

@Composable
private fun FolderLiveTileContent(
    folderApps: List<WinChairAppEntry>,
    size: TileSize,
    label: String,
    tickCount: Long,
    useMonochrome: Boolean,
    cornerRadiusDp: Float,
    isExpanded: Boolean,
    hideLabel: Boolean,
) {
    val cols = when (size) {
        TileSize.SMALL -> 2
        TileSize.WIDE -> 4
        TileSize.LARGE -> 4
        TileSize.MEDIUM -> 3
    }
    val rows = when (size) {
        TileSize.SMALL -> 2
        TileSize.WIDE -> 2
        TileSize.LARGE -> 4
        TileSize.MEDIUM -> 3
    }
    val capacity = cols * rows

    Box(modifier = Modifier.fillMaxSize()) {
        if (folderApps.isEmpty()) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Folder,
                    contentDescription = label,
                    tint = Color.White.copy(alpha = 0.92f),
                    modifier = Modifier.size(if (size == TileSize.SMALL) 24.dp else 34.dp),
                )
                if (size != TileSize.SMALL) {
                    Text(
                        text = "Empty folder",
                        color = Color.White.copy(alpha = 0.68f),
                        fontSize = 10.sp,
                    )
                }
            }
        } else {
            val startOffset = if (folderApps.size > capacity) {
                ((tickCount % folderApps.size.toLong()).toInt() + folderApps.size) % folderApps.size
            } else {
                0
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = if (size == TileSize.SMALL) 5.dp else 8.dp,
                        end = if (size == TileSize.SMALL) 5.dp else 8.dp,
                        top = if (size == TileSize.SMALL) 5.dp else 8.dp,
                        bottom = if (size == TileSize.SMALL) 5.dp else 24.dp,
                    ),
                verticalArrangement = Arrangement.spacedBy(if (size == TileSize.SMALL) 3.dp else 5.dp),
            ) {
                for (r in 0 until rows) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(if (size == TileSize.SMALL) 3.dp else 5.dp),
                    ) {
                        for (c in 0 until cols) {
                            val slot = r * cols + c
                            val app = if (slot < folderApps.size) {
                                folderApps[(startOffset + slot) % folderApps.size]
                            } else {
                                null
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(
                                        if (app != null) Color.White.copy(alpha = 0.14f) else Color.Transparent,
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (app != null) {
                                    val bmp = if (useMonochrome && app.monoIconBitmap != null) {
                                        app.monoIconBitmap
                                    } else {
                                        app.iconBitmap
                                    }
                                    val img = rememberImageBitmap(bmp)
                                    if (img != null) {
                                        Image(
                                            bitmap = img,
                                            contentDescription = app.label,
                                            modifier = Modifier.fillMaxSize(if (useMonochrome && app.monoIconBitmap != null) 0.78f else 0.72f),
                                        )
                                    } else {
                                        Text(
                                            text = app.label.take(1).uppercase(),
                                            color = Color.White,
                                            fontSize = if (size == TileSize.SMALL) 8.sp else 11.sp,
                                            fontWeight = FontWeight.Medium,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (size != TileSize.SMALL && !hideLabel) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(
                    text = label,
                    color = Color.White.copy(alpha = 0.92f),
                    fontSize = 11.sp,
                    fontWeight = if (isExpanded) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (folderApps.isNotEmpty()) {
                    Text(
                        text = "${folderApps.size}",
                        color = Color.White.copy(alpha = 0.56f),
                        fontSize = 10.sp,
                    )
                }
            }
        }

        if (isExpanded) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .border(1.4.dp, Color.White.copy(alpha = 0.65f), RoundedCornerShape(cornerRadiusDp.dp)),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FolderExpandedDrawer(
    folderTile: WinChairTile,
    folderApps: List<WinChairAppEntry>,
    notifications: Map<String, PackageNotificationSummary>,
    accentColor: Color,
    cornerRadiusDp: Float,
    useMonochrome: Boolean,
    showBadges: Boolean,
    onLaunchApp: (WinChairAppEntry) -> Unit,
    onRemoveApp: (WinChairAppEntry) -> Unit,
    onAddApps: () -> Unit,
    onCustomizeFolder: () -> Unit,
    onClose: () -> Unit,
) {
    val label = folderTile.customLabel?.takeIf { it.isNotBlank() } ?: "Folder"
    val folderColor = folderTile.accentColorArgb?.let { Color(it.toInt()) } ?: accentColor
    val shape = remember(cornerRadiusDp) { RoundedCornerShape(cornerRadiusDp.dp) }
    val cols = 4
    val rows = remember(folderApps.size) { ((folderApps.size + cols - 1) / cols).coerceAtLeast(1) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color(0xF50B0D12))
            .border(1.dp, folderColor.copy(alpha = 0.68f), shape)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Folder header bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Folder,
                    contentDescription = null,
                    tint = folderColor,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = label,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${folderApps.size}",
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 12.sp,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(folderColor.copy(alpha = 0.24f))
                        .border(0.7.dp, folderColor.copy(alpha = 0.6f), CircleShape)
                        .clickable(onClick = onAddApps)
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                ) {
                    Text("+ Apps", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                }
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.1f))
                        .clickable(onClick = onCustomizeFolder),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit folder", tint = Color.White, modifier = Modifier.size(15.dp))
                }
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.1f))
                        .clickable(onClick = onClose),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close folder", tint = Color.White, modifier = Modifier.size(15.dp))
                }
            }
        }

        if (folderApps.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(Color.White.copy(alpha = 0.05f))
                    .clickable(onClick = onAddApps)
                    .padding(vertical = 22.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Tap + Apps to add apps to this folder",
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 12.sp,
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (r in 0 until rows) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        for (c in 0 until cols) {
                            val idx = r * cols + c
                            val app = folderApps.getOrNull(idx)
                            if (app != null) {
                                val badge = notifications[app.packageName]?.count ?: 0
                                val bmp = if (useMonochrome && app.monoIconBitmap != null) {
                                    app.monoIconBitmap
                                } else {
                                    app.iconBitmap
                                }
                                val img = rememberImageBitmap(bmp)
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(shape)
                                        .combinedClickable(
                                            onClick = { onLaunchApp(app) },
                                            onLongClick = { onRemoveApp(app) },
                                        )
                                        .padding(vertical = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(54.dp)
                                            .clip(shape)
                                            .background(folderColor.copy(alpha = 0.85f))
                                            .border(0.7.dp, Color.White.copy(alpha = 0.2f), shape),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        img?.let { image ->
                                            Image(
                                                bitmap = image,
                                                contentDescription = app.label,
                                                modifier = Modifier.size(if (useMonochrome && app.monoIconBitmap != null) 34.dp else 32.dp),
                                            )
                                        }
                                        if (showBadges && badge > 0) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(3.dp)
                                                    .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                                                    .padding(horizontal = 4.dp, vertical = 1.dp),
                                            ) {
                                                Text(
                                                    text = if (badge > 99) "99+" else "$badge",
                                                    color = Color.White,
                                                    fontSize = 8.sp,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = app.label,
                                        color = Color.White.copy(alpha = 0.9f),
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
            Text(
                text = "Long-press an app to remove from folder",
                color = Color.White.copy(alpha = 0.38f),
                fontSize = 9.sp,
                modifier = Modifier.align(Alignment.End),
            )
        }
    }
}

private class RoundedClipFrameLayout(
    context: android.content.Context,
    initialRadiusPx: Float,
) : FrameLayout(context) {
    var cornerRadiusPx: Float = initialRadiusPx
        set(value) {
            if (field != value) {
                field = value
                clipPathDirty = true
                invalidateOutline()
                invalidate()
            }
        }

    private val clipPath = android.graphics.Path()
    private val clipRect = android.graphics.RectF()
    private var clipPathDirty = true

    init {
        clipChildren = true
        clipToPadding = true
        clipToOutline = true
        outlineProvider = object : android.view.ViewOutlineProvider() {
            override fun getOutline(view: android.view.View, outline: android.graphics.Outline) {
                if (view.width <= 0 || view.height <= 0) {
                    outline.setEmpty()
                } else if (cornerRadiusPx <= 0.5f) {
                    outline.setRect(0, 0, view.width, view.height)
                } else {
                    outline.setRoundRect(0, 0, view.width, view.height, cornerRadiusPx)
                }
            }
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        clipPathDirty = true
    }

    override fun dispatchDraw(canvas: android.graphics.Canvas) {
        if (width > 0 && height > 0) {
            if (clipPathDirty) {
                clipRect.set(0f, 0f, width.toFloat(), height.toFloat())
                clipPath.reset()
                if (cornerRadiusPx > 0.5f) {
                    clipPath.addRoundRect(clipRect, cornerRadiusPx, cornerRadiusPx, android.graphics.Path.Direction.CW)
                } else {
                    clipPath.addRect(clipRect, android.graphics.Path.Direction.CW)
                }
                clipPathDirty = false
            }
            val saveCount = canvas.save()
            canvas.clipPath(clipPath)
            super.dispatchDraw(canvas)
            canvas.restoreToCount(saveCount)
        } else {
            super.dispatchDraw(canvas)
        }
    }
}

private data class AppliedWidgetStyle(
    val cornerRadiusPx: Int,
    val widthDp: Int,
    val heightDp: Int,
)

private fun applyWinChairWidgetStyle(
    hostView: android.appwidget.AppWidgetHostView,
    cornerRadiusPx: Float,
    tileWidthDp: Int,
    tileHeightDp: Int,
    force: Boolean = false,
) {
    val nextStyle = AppliedWidgetStyle(
        cornerRadiusPx = cornerRadiusPx.roundToInt(),
        widthDp = tileWidthDp,
        heightDp = tileHeightDp,
    )
    if (!force && hostView.tag == nextStyle) return
    hostView.tag = nextStyle

    // Strip Android's default 8dp–16dp widget margins so widgets sit flush in WinChair tiles.
    hostView.setPadding(0, 0, 0, 0)
    hostView.clipToOutline = true
    hostView.outlineProvider = object : android.view.ViewOutlineProvider() {
        override fun getOutline(view: android.view.View, outline: android.graphics.Outline) {
            if (view.width <= 0 || view.height <= 0) {
                outline.setEmpty()
            } else if (cornerRadiusPx <= 0.5f) {
                outline.setRect(0, 0, view.width, view.height)
            } else {
                outline.setRoundRect(0, 0, view.width, view.height, cornerRadiusPx)
            }
        }
    }
    hostView.invalidateOutline()

    // Harmonize root/background drawables so large Material You pill corners (e.g. 28dp) match WinChair.
    runCatching {
        val bgView = com.android.launcher3.widget.RoundedCornerEnforcement.findBackground(hostView)
        if (bgView != null && bgView !== hostView) {
            updateBackgroundCornerRadius(bgView.background, cornerRadiusPx)
        }
        if (hostView.childCount > 0) {
            val root = hostView.getChildAt(0)
            root.setPadding(0, 0, 0, 0)
            updateBackgroundCornerRadius(root.background, cornerRadiusPx)
            root.clipToOutline = true
            root.outlineProvider = hostView.outlineProvider
            root.invalidateOutline()
        }
    }

    // Tell the widget provider its real dp dimensions so responsive widgets reflow properly.
    if (tileWidthDp > 0 && tileHeightDp > 0) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                hostView.updateAppWidgetSize(
                    android.os.Bundle(),
                    listOf(android.util.SizeF(tileWidthDp.toFloat(), tileHeightDp.toFloat())),
                )
            } else {
                @Suppress("DEPRECATION")
                hostView.updateAppWidgetSize(null, tileWidthDp, tileHeightDp, tileWidthDp, tileHeightDp)
            }
        }
    }
}

private fun updateBackgroundCornerRadius(
    drawable: android.graphics.drawable.Drawable?,
    radiusPx: Float,
) {
    when (drawable) {
        is android.graphics.drawable.GradientDrawable -> {
            runCatching { drawable.mutate() }
            drawable.cornerRadius = radiusPx
        }
        is android.graphics.drawable.LayerDrawable -> {
            runCatching { drawable.mutate() }
            for (i in 0 until drawable.numberOfLayers) {
                updateBackgroundCornerRadius(drawable.getDrawable(i), radiusPx)
            }
        }
        is android.graphics.drawable.InsetDrawable -> {
            updateBackgroundCornerRadius(drawable.drawable, radiusPx)
        }
    }
}

@Composable
private fun WidgetTileContent(
    launcher: Launcher,
    appWidgetId: Int,
    label: String,
    tileWidthDp: Dp,
    tileHeightDp: Dp,
    cornerRadiusDp: Float,
    onReplaceWidget: () -> Unit,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val cornerRadiusPx = with(density) { cornerRadiusDp.dp.toPx() }
    val widthDpInt = tileWidthDp.value.roundToInt().coerceAtLeast(1)
    val heightDpInt = tileHeightDp.value.roundToInt().coerceAtLeast(1)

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
                .clickable(onClick = onReplaceWidget)
                .padding(12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    Icons.Rounded.Widgets,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.65f),
                    modifier = Modifier.size(24.dp),
                )
                Text(
                    text = "Widget unavailable ($label)",
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "Tap to pick again",
                    color = Color.White.copy(alpha = 0.52f),
                    fontSize = 10.sp,
                    textAlign = TextAlign.Center,
                )
            }
        }
        return
    }

    AndroidView(
        factory = { ctx ->
            val container = RoundedClipFrameLayout(ctx, cornerRadiusPx).apply {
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
                applyWinChairWidgetStyle(hostView, cornerRadiusPx, widthDpInt, heightDpInt, force = true)
                hostView.post {
                    applyWinChairWidgetStyle(hostView, cornerRadiusPx, widthDpInt, heightDpInt, force = true)
                }
            }
            container
        },
        update = { container ->
            container.cornerRadiusPx = cornerRadiusPx
            if (container.childCount > 0) {
                val hostView = container.getChildAt(0) as? android.appwidget.AppWidgetHostView
                if (hostView != null) {
                    applyWinChairWidgetStyle(hostView, cornerRadiusPx, widthDpInt, heightDpInt, force = false)
                }
            }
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
    val searchQueryState = remember { mutableStateOf("") }
    var searchQuery by searchQueryState
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val itemShape = remember(settings.cornerRadiusDp) { RoundedCornerShape(settings.cornerRadiusDp.dp) }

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
                    .clip(itemShape)
                    .background(Color.White.copy(alpha = 0.12f))
                    .border(
                        1.dp,
                        if (searchQuery.isNotEmpty()) globalAccent else Color.White.copy(alpha = 0.2f),
                        itemShape,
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
                        item(key = "recent_section", contentType = "recent") {
                            Column(modifier = Modifier.padding(bottom = 12.dp)) {
                                Text(
                                    text = "Recently used & installed",
                                    color = Color.White.copy(alpha = 0.65f),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(bottom = 8.dp),
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    items(
                                        items = recentApps,
                                        key = { "recent_${it.componentKey}" },
                                        contentType = { "recent_app" },
                                    ) { app ->
                                        Column(
                                            modifier = Modifier
                                                .width(68.dp)
                                                .clip(itemShape)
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
                                            val recentImage = rememberImageBitmap(recentBmp)
                                            Box(
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .clip(itemShape)
                                                    .background(
                                                        if (settings.showAppListAlphabetBadges) {
                                                            globalAccent.copy(alpha = 0.88f)
                                                        } else {
                                                            Color.White.copy(alpha = 0.1f)
                                                        },
                                                    ),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                recentImage?.let { img ->
                                                    Image(
                                                        bitmap = img,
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
                        item(key = "empty_search", contentType = "empty") {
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

                    items(
                        items = listItems,
                        key = { it.key },
                        contentType = { if (it is AppListItem.Header) "header" else "row" },
                    ) { item ->
                        when (item) {
                            is AppListItem.Header -> {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 12.dp, bottom = 6.dp)
                                        .size(38.dp)
                                        .clip(itemShape)
                                        .border(1.2.dp, globalAccent, itemShape)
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
                                        .clip(itemShape)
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
                                    val rowImage = rememberImageBitmap(rowBmp)
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(itemShape)
                                            .background(
                                                if (settings.showAppListAlphabetBadges) {
                                                    globalAccent.copy(alpha = if (app.isHidden) 0.35f else 0.88f)
                                                } else {
                                                    Color.Transparent
                                                },
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        rowImage?.let { img ->
                                            Image(
                                                bitmap = img,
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

                // Slim right-edge A–Z quick-jump & thumb-scrub rail with crisp hardware haptics
                val railLetters = remember { listOf("#") + ('A'..'Z').map { it.toString() } }
                val railView = LocalView.current
                val railContext = LocalContext.current
                val currentIndices by rememberUpdatedState(sectionIndices)
                val currentOffset by rememberUpdatedState(offsetForHeaderAndRecents)
                var railHeightPx by remember { mutableFloatStateOf(1f) }
                var scrubbingLetter by remember { mutableStateOf<String?>(null) }
                var lastHapticMs by remember { mutableLongStateOf(0L) }
                var scrubScrollJob by remember { mutableStateOf<Job?>(null) }

                fun triggerRailTick(strong: Boolean) {
                    val now = System.currentTimeMillis()
                    if (now - lastHapticMs < 24L) return
                    lastHapticMs = now
                    performWinChairHapticTick(railView, railContext, strong = strong)
                }

                fun jumpToLetterAtY(yPx: Float, isTap: Boolean = false) {
                    val fraction = (yPx / railHeightPx.coerceAtLeast(1f)).coerceIn(0f, 0.999f)
                    val index = (fraction * railLetters.size).toInt().coerceIn(0, railLetters.lastIndex)
                    val letter = railLetters[index]
                    if (letter != scrubbingLetter || isTap) {
                        scrubbingLetter = letter
                        val idx = currentIndices[letter]
                        if (idx != null) {
                            triggerRailTick(strong = true)
                            scrubScrollJob?.cancel()
                            scrubScrollJob = scope.launch {
                                listState.scrollToItem(idx + currentOffset)
                            }
                        } else {
                            triggerRailTick(strong = false)
                        }
                    }
                }

                Box(modifier = Modifier.fillMaxHeight()) {
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(end = 4.dp, top = 8.dp, bottom = 12.dp)
                            .width(26.dp)
                            .onSizeChanged { railHeightPx = it.height.toFloat() }
                            .pointerInput(Unit) {
                                detectTapGestures { offset ->
                                    jumpToLetterAtY(offset.y, isTap = true)
                                    scrubbingLetter = null
                                }
                            }
                            .pointerInput(Unit) {
                                detectVerticalDragGestures(
                                    onDragStart = { offset ->
                                        keyboard?.hide()
                                        jumpToLetterAtY(offset.y, isTap = true)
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

                    // Opaque floating Fluent letter preview badge while scrubbing (stays smooth across empty letters)
                    scrubbingLetter?.let { letter ->
                        val hasSection = letter in availableSections
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .offset(x = (-68).dp)
                                .size(56.dp)
                                .clip(itemShape)
                                .background(if (hasSection) globalAccent else Color(0xE022262E))
                                .border(
                                    1.dp,
                                    Color.White.copy(alpha = if (hasSection) 0.45f else 0.18f),
                                    itemShape,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = letter,
                                color = Color.White.copy(alpha = if (hasSection) 1f else 0.48f),
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Light,
                            )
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
            val jumpView = LocalView.current
            val jumpContext = LocalContext.current
            WinChairAlphabetJumpOverlay(
                availableSections = availableSections,
                accentColor = globalAccent,
                cornerRadiusDp = settings.cornerRadiusDp,
                onSelectSection = { letter ->
                    performWinChairHapticTick(jumpView, jumpContext, strong = true)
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

private fun performWinChairHapticTick(
    view: android.view.View,
    context: android.content.Context,
    strong: Boolean,
) {
    val constant = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && strong -> HapticFeedbackConstants.SEGMENT_TICK
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> HapticFeedbackConstants.SEGMENT_FREQUENT_TICK
        strong -> HapticFeedbackConstants.CLOCK_TICK
        else -> HapticFeedbackConstants.KEYBOARD_TAP
    }
    val handled = runCatching {
        view.performHapticFeedback(
            constant,
            HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING,
        )
    }.getOrDefault(false)

    if (!handled) {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (context.getSystemService(android.content.Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)
                    ?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(android.content.Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator != null && vibrator.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val effectId = if (strong) VibrationEffect.EFFECT_TICK else VibrationEffect.EFFECT_CLICK
                    vibrator.vibrate(VibrationEffect.createPredefined(effectId))
                } else {
                    vibrator.vibrate(
                        VibrationEffect.createOneShot(
                            if (strong) 12L else 7L,
                            if (strong) 135 else 75,
                        ),
                    )
                }
            }
        }
    }
}
