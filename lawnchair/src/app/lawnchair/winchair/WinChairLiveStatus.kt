package app.lawnchair.winchair

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.text.format.DateFormat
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
import kotlinx.coroutines.delay

/**
 * Battery-friendly live status provider that only ticks while the launcher is RESUMED.
 * Uses sticky ACTION_BATTERY_CHANGED broadcasts (zero polling wakelocks).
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
            // Update immediately on resume so clock is never stale after waking Nothing Phone (1).
            statusState.value = formatCurrentStatus(context, batteryPercent, isCharging, batteryTempC, tickCount)
            val delayMs = if (refreshIntervalSeconds <= 0) {
                60_000L
            } else {
                (refreshIntervalSeconds.coerceIn(10, 300) * 1000L)
            }
            // Keep the live clock accurate while also driving periodic live-tile content rotation.
            val stepMs = minOf(delayMs, 15_000L)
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
    val dateText = SimpleDateFormat("MMM d", locale).format(now)

    return DeviceLiveStatus(
        timeText = timeText,
        amPmText = amPmText,
        dayOfWeek = dayOfWeek,
        dateText = dateText,
        batteryPercent = batteryPercent,
        isCharging = isCharging,
        batteryTempC = batteryTempC,
        tickCount = tickCount,
    )
}
