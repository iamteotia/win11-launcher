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
import kotlinx.coroutines.delay

/**
 * Battery-friendly live status provider that only ticks while the launcher is RESUMED.
 * Uses sticky ACTION_BATTERY_CHANGED broadcasts plus lightweight RAM, Storage, Alarm, and display Hz reads.
 */
@Composable
fun rememberDeviceLiveStatus(refreshIntervalSeconds: Int): State<DeviceLiveStatus> {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var tickCount by remember { mutableLongStateOf(0L) }
    var batteryPercent by remember { mutableStateOf(-1) }
    var isCharging by remember { mutableStateOf(false) }
    var batteryTempC by remember { mutableStateOf<Float?>(null) }

    val statusState = remember { mutableStateOf(formatCurrentStatus(context, -1, false, null, 0L)) }

    DisposableEffect(context) {
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, intent: Intent) {
                val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
                batteryPercent = if (level >= 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else -1
                val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                    status == BatteryManager.BATTERY_STATUS_FULL
                val tempTenths = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
                batteryTempC = if (tempTenths != Int.MIN_VALUE) tempTenths / 10f else null
                statusState.value = formatCurrentStatus(context, batteryPercent, isCharging, batteryTempC, tickCount)
            }
        }
        val sticky = runCatching { context.registerReceiver(receiver, filter) }.getOrNull()
        sticky?.let { receiver.onReceive(context, it) }
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    LaunchedEffect(lifecycleOwner, refreshIntervalSeconds) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            statusState.value = formatCurrentStatus(context, batteryPercent, isCharging, batteryTempC, tickCount)
            val delayMs = if (refreshIntervalSeconds <= 0) {
                60_000L
            } else {
                (refreshIntervalSeconds.coerceIn(4, 300) * 1000L)
            }
            val stepMs = minOf(delayMs, 10_000L)
            var elapsedMs = 0L
            while (true) {
                delay(stepMs)
                elapsedMs += stepMs
                if (refreshIntervalSeconds > 0 && elapsedMs >= delayMs) {
                    tickCount++
                    elapsedMs = 0L
                }
                statusState.value = formatCurrentStatus(context, batteryPercent, isCharging, batteryTempC, tickCount)
            }
        }
    }

    return statusState
}

private fun formatCurrentStatus(
    context: Context,
    batteryPercent: Int,
    isCharging: Boolean,
    batteryTempC: Float?,
    tickCount: Long,
): DeviceLiveStatus {
    val now = Date()
    val is24Hour = DateFormat.is24HourFormat(context)
    val locale = Locale.getDefault()
    val timePattern = if (is24Hour) "HH:mm" else "h:mm"
    val timeText = SimpleDateFormat(timePattern, locale).format(now)
    val amPmText = if (is24Hour) "" else SimpleDateFormat("a", locale).format(now)
    val dayOfWeek = SimpleDateFormat("EEEE", locale).format(now)
    val dayShort = SimpleDateFormat("EEE", locale).format(now).uppercase(locale)
    val dayNumber = SimpleDateFormat("d", locale).format(now)
    val dateText = SimpleDateFormat("MMM d", locale).format(now)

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

    var storagePct = -1
    var storageSummary = ""
    runCatching {
        val stat = StatFs(Environment.getDataDirectory().path)
        val total = stat.totalBytes
        val avail = stat.availableBytes
        if (total > 0L) {
            val used = (total - avail).coerceAtLeast(0L)
            storagePct = ((used * 100f) / total).roundToInt().coerceIn(0, 100)
            val freeGb = avail / (1024.0 * 1024.0 * 1024.0)
            val totalGb = total / (1024.0 * 1024.0 * 1024.0)
            storageSummary = "${"%.0f".format(freeGb)} GB free of ${"%.0f".format(totalGb)} GB"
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
        if (triggerMs > 0L) {
            val pattern = if (is24Hour) "EEE HH:mm" else "EEE h:mm a"
            SimpleDateFormat(pattern, locale).format(Date(triggerMs))
        } else {
            null
        }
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
        storageUsedPercent = storagePct,
        storageSummary = storageSummary,
        refreshRateHz = refreshHz,
        nextAlarmText = nextAlarmText,
        tickCount = tickCount,
    )
}
