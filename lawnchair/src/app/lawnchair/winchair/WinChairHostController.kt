package app.lawnchair.winchair

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.window.BackEvent
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import app.lawnchair.LawnchairLauncher
import app.lawnchair.ui.preferences.PreferenceActivity
import app.lawnchair.ui.preferences.navigation.Root
import app.lawnchair.ui.preferences.navigation.WinChair
import app.lawnchair.ui.theme.LawnchairTheme
import app.lawnchair.util.ProvideLifecycleState
import com.android.launcher3.LauncherState
import com.android.launcher3.R
import com.android.launcher3.statemanager.StateManager
import com.android.launcher3.util.BackPressHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Mounts the WinChair Windows 10/11 Mobile Live Tile overlay inside LawnchairLauncher's DragLayer
 * while preserving Launcher3's underlying Workspace, AllAppsStore, AppWidgetHost, Recents/Quickstep,
 * and predictive back pipeline intact.
 */
class WinChairHostController(
    private val launcher: LawnchairLauncher,
) {
    private val store = WinChairStore.getInstance(launcher)
    private val repository = WinChairAppsRepository(launcher)
    private val liveContentProvider = WinChairLiveContentProvider(launcher)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var composeView: ComposeView? = null
    private var containerView: FrameLayout? = null
    private var attached = false

    private var editMode by mutableStateOf(false)
    private var showAlphabetJump by mutableStateOf(false)
    private var expandedFolderId by mutableStateOf<String?>(null)
    private var overlayVisible by mutableStateOf(true)
    private var pendingWidgetId: Int = -1
    private var pendingWidgetLabel: String? = null
    private var pendingWidgetProvider: String? = null
    private var pendingWidgetSize: TileSize = TileSize.WIDE
    private var currentPagerPage: Int = 0
    private var requestScrollHome: (() -> Unit)? = null

    private val backPressHandler = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        object : BackPressHandler {
            override fun canHandleBack(): Boolean {
                return shouldInterceptBack()
            }

            override fun onBackStarted(backEvent: BackEvent) {}

            override fun onBackProgressed(backEvent: BackEvent) {}

            override fun onBackCancelled() {}

            override fun onBackInvoked() {
                handleBack()
            }
        }
    } else {
        null
    }

    private val stateListener = object : StateManager.StateListener<LauncherState> {
        override fun onStateTransitionStart(toState: LauncherState) {
            updateOverlayVisibilityForState(toState)
        }

        override fun onStateTransitionComplete(finalState: LauncherState) {
            updateOverlayVisibilityForState(finalState)
        }
    }

    fun attach() {
        if (attached) return
        val dragLayer = launcher.dragLayer ?: return
        repository.start()
        liveContentProvider.start()

        val view = ComposeView(launcher).apply {
            id = View.generateViewId()
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val settings by store.settings.collectAsState()
                val pagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })
                LaunchedEffect(pagerState) {
                    snapshotFlow { pagerState.currentPage }.collect { page ->
                        currentPagerPage = page
                    }
                }
                LaunchedEffect(pagerState) {
                    requestScrollHome = {
                        scope.launch {
                            pagerState.animateScrollToPage(0)
                        }
                    }
                }

                if (settings.enabled) {
                    LawnchairTheme(darkTheme = true) {
                        ProvideLifecycleState {
                            WinChairHomeScreen(
                                launcher = launcher,
                                store = store,
                                repository = repository,
                                liveContentProvider = liveContentProvider,
                                pagerState = pagerState,
                                isOverlayVisible = overlayVisible,
                                editMode = editMode,
                                onEditModeChange = {
                                    editMode = it
                                    if (it) expandedFolderId = null
                                },
                                showAlphabetJump = showAlphabetJump,
                                onShowAlphabetJumpChange = { showAlphabetJump = it },
                                expandedFolderId = expandedFolderId,
                                onExpandedFolderIdChange = { expandedFolderId = it },
                                onPickWidget = { launchWidgetPicker() },
                                onRemoveWidgetId = { id ->
                                    runCatching { launcher.appWidgetHolder.deleteAppWidgetId(id) }
                                },
                                onRequestPermissions = { perms ->
                                    runCatching {
                                        launcher.requestPermissions(perms, REQUEST_LIVE_PERMISSIONS)
                                    }
                                },
                                onOpenSettings = {
                                    launcher.startActivity(PreferenceActivity.createIntent(launcher, Root))
                                },
                                onOpenWinChairSettings = {
                                    launcher.startActivity(PreferenceActivity.createIntent(launcher, WinChair))
                                },
                            )
                        }
                    }
                }
            }
        }

        val container = object : FrameLayout(launcher) {
            override fun dispatchTouchEvent(ev: android.view.MotionEvent?): Boolean {
                if (visibility == View.VISIBLE && store.settings.value.enabled) {
                    parent?.requestDisallowInterceptTouchEvent(true)
                }
                return super.dispatchTouchEvent(ev)
            }
        }.apply {
            id = View.generateViewId()
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
            addView(view)
        }

        // Insert above workspace/hotseat/page_indicator, below overview_panel & apps_view & popups.
        val overviewView = dragLayer.findViewById<View>(R.id.overview_panel)
        val insertIndex = if (overviewView != null) {
            dragLayer.indexOfChild(overviewView).coerceAtLeast(0)
        } else {
            dragLayer.childCount
        }
        dragLayer.addView(container, insertIndex)
        composeView = view
        containerView = container

        launcher.stateManager.addStateListener(stateListener)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && backPressHandler != null) {
            launcher.addBackAnimationCallbackPublic(backPressHandler)
        }

        scope.launch {
            store.settings.collectLatest { settings ->
                applyClassicWorkspaceVisibility(hidden = settings.enabled)
                updateOverlayVisibilityForState(launcher.stateManager.state)
            }
        }

        attached = true
    }

    fun onResume() {
        if (!attached) return
        repository.refreshApps(force = false)
        liveContentProvider.refreshAll(force = false)
        updateOverlayVisibilityForState(launcher.stateManager.state)
    }

    fun onRequestPermissionsResult(requestCode: Int) {
        if (requestCode == REQUEST_LIVE_PERMISSIONS) {
            liveContentProvider.refreshAll(force = true)
        }
    }

    fun destroy() {
        if (!attached) return
        launcher.stateManager.removeStateListener(stateListener)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && backPressHandler != null) {
            launcher.removeBackAnimationCallbackPublic(backPressHandler)
        }
        containerView?.let { (it.parent as? ViewGroup)?.removeView(it) }
        containerView = null
        composeView = null
        liveContentProvider.stop()
        repository.stop()
        scope.cancel()
        attached = false
    }

    fun shouldInterceptBack(): Boolean {
        if (!store.settings.value.enabled) return false
        if (launcher.stateManager.state != LauncherState.NORMAL) return false
        return showAlphabetJump || expandedFolderId != null || editMode || currentPagerPage != 0
    }

    fun handleBack(): Boolean {
        if (!store.settings.value.enabled) return false
        if (launcher.stateManager.state != LauncherState.NORMAL) return false
        return when {
            showAlphabetJump -> {
                showAlphabetJump = false
                true
            }
            expandedFolderId != null -> {
                expandedFolderId = null
                true
            }
            editMode -> {
                editMode = false
                true
            }
            currentPagerPage != 0 -> {
                requestScrollHome?.invoke()
                true
            }
            else -> false
        }
    }

    fun handleActivityResult(requestCode: Int, resultCode: Int, data: Intent?): Boolean {
        when (requestCode) {
            REQUEST_PICK_APPWIDGET -> {
                if (resultCode != Activity.RESULT_OK) {
                    cleanupPendingWidget()
                    return true
                }
                val widgetId = data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1) ?: -1
                if (widgetId < 0) {
                    cleanupPendingWidget()
                    return true
                }
                val awm = AppWidgetManager.getInstance(launcher)
                val info = awm.getAppWidgetInfo(widgetId)
                pendingWidgetId = widgetId
                pendingWidgetProvider = info?.provider?.flattenToShortString()
                pendingWidgetLabel = runCatching { info?.loadLabel(launcher.packageManager) }.getOrNull()
                pendingWidgetSize = if (info != null && info.minWidth > info.minHeight * 1.35f) {
                    TileSize.WIDE
                } else {
                    TileSize.MEDIUM
                }
                if (info?.configure != null) {
                    val configureIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                        component = info.configure
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                    }
                    runCatching {
                        launcher.startActivityForResult(configureIntent, REQUEST_CREATE_APPWIDGET)
                    }.onFailure {
                        commitPendingWidget()
                    }
                } else {
                    commitPendingWidget()
                }
                return true
            }

            REQUEST_CREATE_APPWIDGET -> {
                if (resultCode == Activity.RESULT_OK) {
                    commitPendingWidget()
                } else {
                    cleanupPendingWidget()
                }
                return true
            }

            else -> return false
        }
    }

    private fun launchWidgetPicker() {
        runCatching {
            val appWidgetId = launcher.appWidgetHolder.allocateAppWidgetId()
            pendingWidgetId = appWidgetId
            val pickIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_PICK).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            }
            launcher.startActivityForResult(pickIntent, REQUEST_PICK_APPWIDGET)
        }.onFailure {
            cleanupPendingWidget()
        }
    }

    private fun commitPendingWidget() {
        val id = pendingWidgetId
        if (id >= 0) {
            store.addWidgetTile(
                appWidgetId = id,
                providerName = pendingWidgetProvider,
                label = pendingWidgetLabel ?: "Widget",
                size = pendingWidgetSize,
            )
        }
        pendingWidgetId = -1
        pendingWidgetLabel = null
        pendingWidgetProvider = null
        pendingWidgetSize = TileSize.WIDE
    }

    private fun cleanupPendingWidget() {
        val id = pendingWidgetId
        if (id >= 0) {
            runCatching { launcher.appWidgetHolder.deleteAppWidgetId(id) }
        }
        pendingWidgetId = -1
        pendingWidgetLabel = null
        pendingWidgetProvider = null
    }

    private fun applyClassicWorkspaceVisibility(hidden: Boolean) {
        val vis = if (hidden) View.INVISIBLE else View.VISIBLE
        launcher.workspace?.visibility = vis
        launcher.hotseat?.visibility = vis
        launcher.findViewById<View>(R.id.page_indicator)?.visibility = vis
    }

    private fun updateOverlayVisibilityForState(state: LauncherState?) {
        val enabled = store.settings.value.enabled
        val visible = enabled && (state == null || state == LauncherState.NORMAL)
        if (overlayVisible != visible) {
            overlayVisible = visible
        }
        containerView?.visibility = if (visible) View.VISIBLE else View.GONE
    }

    companion object {
        private const val REQUEST_PICK_APPWIDGET = 0x7701
        private const val REQUEST_CREATE_APPWIDGET = 0x7702
        private const val REQUEST_LIVE_PERMISSIONS = 0x7703
    }
}
