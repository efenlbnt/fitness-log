package com.efenlbnt.fitnesslog.ui.resttimer

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay

/** Two short pulses: wait, on, off, on (ms). */
private val REST_OVER_VIBRATION_MS = longArrayOf(0, 200, 120, 200)
private const val NO_REPEAT = -1

/**
 * Shows [RestTimerBanner] while a rest timer exists and nothing otherwise. Ticks once a second while the app is
 * at least started. When the countdown it was showing reaches zero it vibrates and dismisses the timer; a timer
 * that is already over when it starts watching (e.g. back from the background, where the notification has
 * signalled the end) is dismissed without vibrating.
 *
 * Handles the top system bar insets itself (see [RestTimerBanner]); meant for a `Scaffold`'s `topBar` slot.
 */
@Composable
fun RestTimerHost(
    modifier: Modifier = Modifier,
    viewModel: RestTimerViewModel = hiltViewModel(),
) {
    val timer by viewModel.timer.collectAsStateWithLifecycle()
    // Re-read when the timer changes so a new timer never shows with a stale time.
    var now by remember(timer) { mutableStateOf(viewModel.now()) }
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    LaunchedEffect(timer, lifecycle) {
        val current = timer ?: return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            var hasShownCountdown = false
            var action: RestTimerFinishAction? = null
            while (action == null) {
                now = viewModel.now()
                action = current.finishAction(now, hasShownCountdown)
                if (action == null) {
                    hasShownCountdown = true
                    delay(current.millisUntilNextTick(now))
                }
            }
            if (action == RestTimerFinishAction.VIBRATE_AND_DISMISS) context.vibrateRestOver()
            viewModel.onEvent(RestTimerUiEvent.Finished)
        }
    }

    // A transition keeps the last timer around while the banner animates out.
    val transition = updateTransition(targetState = timer, label = "restTimer")
    transition.AnimatedVisibility(
        visible = { it != null },
        modifier = modifier,
        enter = expandVertically(expandFrom = Alignment.Top) + fadeIn(),
        exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut(),
    ) {
        val shown = transition.targetState ?: transition.currentState ?: return@AnimatedVisibility
        RestTimerBanner(
            remainingSec = shown.remainingSec(now),
            totalSec = shown.totalSec,
            onShortenClick = { viewModel.onEvent(RestTimerUiEvent.ShortenClicked) },
            onExtendClick = { viewModel.onEvent(RestTimerUiEvent.ExtendClicked) },
            onSkipClick = { viewModel.onEvent(RestTimerUiEvent.SkipClicked) },
        )
    }
}

/** Short vibration for the end of a rest; does nothing on devices without a vibrator. */
private fun Context.vibrateRestOver() {
    val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        getSystemService(Vibrator::class.java)
    }
    if (vibrator?.hasVibrator() != true) return
    vibrator.vibrate(VibrationEffect.createWaveform(REST_OVER_VIBRATION_MS, NO_REPEAT))
}
