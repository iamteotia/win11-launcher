package app.lawnchair.winchair

import android.app.ActivityManager
import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.text.format.DateFormat
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private class StatusFormatterCache {
    private var lastLocale: Locale? = null
    private var lastIs24Hour: Boolean = false
    private lateinit var timeFmt: SimpleDateFormat
    private lateinit var amPmFmt: SimpleDateFormat
    private lateinit var dayOfWeekFmt: SimpleDateFormat
    private lateinit var dayShortFmt: SimpleDateFormat
    private lateinit var dayNumFmt: SimpleDateFormat
    private lateinit var dateFmt: SimpleDateFormat
    private lateinit var alarmFmt: SimpleDateFormat

    fun ensure(locale: Locale, is24Hour: Boolean) {
        if (lastLocale == locale && lastIs24Hour == is24Hour) return
        lastLocale = locale
        lastIs24Hour = is24Hour
        timeFmt = SimpleDateFormat(if (is24Hour) "HH:mm" else "h:mm", locale)
        amPmFmt = SimpleDateFormat("a", locale)
        dayOfWeekFmt = SimpleDateFormat("EEEE", locale)
        dayShortFmt = SimpleDateFormat("EEE", locale)
        dayNumFmt = SimpleDateFormat("d", locale)
        dateFmt = SimpleDateFormat("MMM d", locale)
        alarmFmt = SimpleDateFormat(if (is24Hour) "EEE HH:mm" else "EEE h:mm a", locale)
    }

    fun formatTime(now: Date): String = timeFmt.format(now)
    fun formatAmPm(now: Date, is24Hour: Boolean): String = if (is24Hour) "" else amPmFmt.format(now)
    fun formatDayOfWeek(now: Date): String = dayOfWeekFmt.format(now)
    fun formatDayShort(now: Date, locale: Locale): String = dayShortFmt.format(now).uppercase(locale)
    fun formatDayNum(now: Date): String = dayNumFmt.format(now)
    fun formatDate(now: Date): String = dateFmt.format(now)
    fun formatAlarm(triggerMs: Long): String = alarmFmt.format(Date(triggerMs))
}

private class CachedStorageMetrics {
    var lastReadMs: Long = 0L
    var percent: Int = -1
    var summary: String = ""
}

/**
 * Battery-friendly live status provider that only ticks while the launcher is RESUMED and visible.
 * Reads RAM, Storage (throttled to 60s), Alarm, and display Hz off the main thread on Dispatchers.IO,
 * and deduplicates updates so tiles only recompose when visible values actually change.
 */
@Composable
fun rememberDeviceLiveStatus(
    refreshIntervalSeconds: Int,
    isActive: Boolean = true,
): State<DeviceLiveStatus> {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var tickCount by remember { mutableLongStateOf(0L) }
    var batteryPercent by remember { mutableStateOf(-1) }
    var isCharging by remember { mutableStateOf(false) }
    var batteryTempC by remember { mutableStateOf<Float?>(null) }
    val formatterCache = remember { StatusFormatterCache() }
    val storageCache = remember { CachedStorageMetrics() }

    val statusState = remember {
        mutableStateOf(
            formatTimeOnlyFallback(context, formatterCache),
        )
    }

    suspend fun refreshStatus(forceStorage: Boolean = false) {
        val next = withContext(Dispatchers.IO) {
            formatCurrentStatus(
                context = context,
                batteryPercent = batteryPercent,
                isCharging = isCharging,
                batteryTempC = batteryTempC,
                tickCount = tickCount,
                formatters = formatterCache,
                storageCache = storageCache,
                forceStorage = forceStorage,
            )
        }
        if (next != statusState.value) {
            statusState.value = next
        }
    }

    DisposableEffect(context) {
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, intent: Intent) {
                val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
                val nextPct = if (level >= 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else -1
                val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                val nextCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                    status == BatteryManager.BATTERY_STATUS_FULL
                val tempTenths = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
                // Round to nearest 0.5°C to ignore tiny thermal sensor noise & avoid pointless recompositions.
                val nextTemp = if (tempTenths != Int.MIN_VALUE) {
                    (tempTenths / 5f).roundToInt() / 2f
                } else {
                    null
                }
                val changed = nextPct != batteryPercent || nextCharging != isCharging || nextTemp != batteryTempC
                batteryPercent = nextPct
                isCharging = nextCharging
                batteryTempC = nextTemp
                if (changed) {
                    statusState.value = statusState.value.copy(
                        batteryPercent = nextPct,
                        isCharging = nextCharging,
                        batteryTempC = nextTemp,
                    )
                }
            }
        }
        val sticky = runCatching { context.registerReceiver(receiver, filter) }.getOrNull()
        sticky?.let { receiver.onReceive(context, it) }
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    LaunchedEffect(lifecycleOwner, refreshIntervalSeconds, isActive) {
        if (!isActive) return@LaunchedEffect
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            refreshStatus(forceStorage = storageCache.lastReadMs == 0L)
            val delayMs = if (refreshIntervalSeconds <= 0) {
                60_000L
            } else {
                (refreshIntervalSeconds.coerceIn(4, 300) * 1000L)
            }
            val stepMs = minOf(delayMs, 15_000L)
            var elapsedMs = 0L
            while (true) {
                delay(stepMs)
                elapsedMs += stepMs
                if (refreshIntervalSeconds > 0 && elapsedMs >= delayMs) {
                    tickCount++
                    elapsedMs = 0L
                }
                refreshStatus()
            }
        }
    }

    return statusState
}

private fun formatTimeOnlyFallback(
    context: Context,
    formatters: StatusFormatterCache,
): DeviceLiveStatus {
    val now = Date()
    val is24Hour = DateFormat.is24HourFormat(context)
    val locale = Locale.getDefault()
    formatters.ensure(locale, is24Hour)
    return DeviceLiveStatus(
        timeText = formatters.formatTime(now),
        amPmText = formatters.formatAmPm(now, is24Hour),
        dayOfWeek = formatters.formatDayOfWeek(now),
        dayShort = formatters.formatDayShort(now, locale),
        dayNumber = formatters.formatDayNum(now),
        dateText = formatters.formatDate(now),
    )
}

private fun formatCurrentStatus(
    context: Context,
    batteryPercent: Int,
    isCharging: Boolean,
    batteryTempC: Float?,
    tickCount: Long,
    formatters: StatusFormatterCache,
    storageCache: CachedStorageMetrics,
    forceStorage: Boolean,
): DeviceLiveStatus {
    val now = Date()
    val is24Hour = DateFormat.is24HourFormat(context)
    val locale = Locale.getDefault()
    formatters.ensure(locale, is24Hour)
    val timeText = formatters.formatTime(now)
    val amPmText = formatters.formatAmPm(now, is24Hour)
    val dayOfWeek = formatters.formatDayOfWeek(now)
    val dayShort = formatters.formatDayShort(now, locale)
    val dayNumber = formatters.formatDayNum(now)
    val dateText = formatters.formatDate(now)

    var ramPct = -1
    var ramSummary = ""
    runCatching {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        if (am != null) {
            val info = ActivityManager.MemoryInfo()
            am.getMemoryInfo(info)
            if (info.totalMem > 0L) {
                val used = (info.totalMem - info.availMem).coerceAtLeast(0L)
                ramPct = ((used * 100f) / info.totalMem).roundToInt().coerceIn(0, 100)
                val usedGb = used / (1024.0 * 1024.0 * 1024.0)
                val totalGb = info.totalMem / (1024.0 * 1024.0 * 1024.0)
                ramSummary = "${"%.1f".format(usedGb)}/${"%.0f".format(totalGb)} GB"
            }
        }
    }

    val nowMs = System.currentTimeMillis()
    if (forceStorage || nowMs - storageCache.lastReadMs >= 60_000L) {
        storageCache.lastReadMs = nowMs
        runCatching {
            val stat = StatFs(Environment.getDataDirectory().path)
            val total = stat.totalBytes
            val avail = stat.availableBytes
            if (total > 0L) {
                val used = (total - avail).coerceAtLeast(0L)
                storageCache.percent = ((used * 100f) / total).roundToInt().coerceIn(0, 100)
                val freeGb = avail / (1024.0 * 1024.0 * 1024.0)
                val totalGb = total / (1024.0 * 1024.0 * 1024.0)
                storageCache.summary = "${"%.0f".format(freeGb)} GB free of ${"%.0f".format(totalGb)} GB"
            }
        }
    }

    val refreshHz = runCatching {
        val display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching { context.display }.getOrNull()
        } else {
            @Suppress("DEPRECATION")
            (context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager)?.defaultDisplay
        }
        display?.refreshRate?.roundToInt() ?: 0
    }.getOrDefault(0)

    val nextAlarmText = runCatching {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        val triggerMs = am?.nextAlarmClock?.triggerTime ?: 0L
        if (triggerMs > 0L) formatters.formatAlarm(triggerMs) else null
    }.getOrNull()

    return DeviceLiveStatus(
        timeText = timeText,
        amPmText = amPmText,
        dayOfWeek = dayOfWeek,
        dayShort = dayShort,
        dayNumber = dayNumber,
        dateText = dateText,
        batteryPercent = batteryPercent,
        isCharging = isCharging,
        batteryTempC = batteryTempC,
        ramUsedPercent = ramPct,
        ramSummary = ramSummary,
        storageUsedPercent = storageCache.percent,
        storageSummary = storageCache.summary,
        refreshRateHz = refreshHz,
        nextAlarmText = nextAlarmText,
        tickCount = tickCount,
    )
}
