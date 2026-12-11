package com.example.ui.components

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.DateUtils

/**
 * Prevents accidental rapid double-taps from triggering duplicate mutations,
 * duplicate saves, or skipped progress milestones.
 */
@Composable
fun rememberDebouncedAction(
    delayMs: Long = 350L,
    onAction: () -> Unit
): () -> Unit {
    val latestAction by rememberUpdatedState(onAction)
    var lastTapMs by remember { mutableLongStateOf(0L) }
    return remember(delayMs) {
        {
            val now = SystemClock.elapsedRealtime()
            if (now - lastTapMs >= delayMs) {
                lastTapMs = now
                latestAction()
            }
        }
    }
}

/**
 * Tracks the active local calendar date across app resumes so crossing midnight
 * immediately updates date-keyed dashboards, logs, and rolling summaries.
 */
@Composable
fun rememberActiveDateKey(
    onDayChanged: (() -> Unit)? = null
): String {
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestCallback by rememberUpdatedState(onDayChanged)
    var activeDateKey by remember { mutableStateOf(DateUtils.localDateKey()) }
    var resumeTick by remember { mutableIntStateOf(0) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val nowKey = DateUtils.localDateKey()
                if (nowKey != activeDateKey) {
                    activeDateKey = nowKey
                    latestCallback?.invoke()
                }
                resumeTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    // Reference resumeTick to avoid unused warning while keeping recompositions minimal
    @Suppress("UNUSED_EXPRESSION")
    resumeTick
    return activeDateKey
}

/**
 * Strips non-digits and caps length so Int.toIntOrNull() can never silently overflow.
 */
fun sanitizeBoundedDigits(raw: String, maxDigits: Int = 6): String {
    return raw.filter { it.isDigit() }.take(maxDigits.coerceAtLeast(1))
}

/**
 * Allows at most one decimal point and bounded whole/fraction digits, preventing
 * malformed inputs like "3..5.2".
 */
fun sanitizeSingleDecimalInput(
    raw: String,
    maxWholeDigits: Int = 3,
    maxFractionDigits: Int = 2
): String {
    val sb = StringBuilder()
    var seenDot = false
    var wholeCount = 0
    var fractionCount = 0
    for (ch in raw) {
        when {
            ch.isDigit() -> {
                if (!seenDot) {
                    if (wholeCount < maxWholeDigits) {
                        sb.append(ch)
                        wholeCount++
                    }
                } else {
                    if (fractionCount < maxFractionDigits) {
                        sb.append(ch)
                        fractionCount++
                    }
                }
            }
            ch == '.' && !seenDot && maxFractionDigits > 0 -> {
                if (wholeCount == 0) {
                    sb.append('0')
                    wholeCount = 1
                }
                sb.append('.')
                seenDot = true
            }
        }
    }
    return sb.toString()
}
