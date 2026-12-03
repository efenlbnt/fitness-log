package com.efenlbnt.fitnesslog.ui.restalarm

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.efenlbnt.fitnesslog.R

/**
 * Wraps [onStart] so that, on API 33+, the notification permission is asked for first (the rest timer notifies
 * through it). It is asked at most once: after a denial the system reports that a rationale should be shown, and
 * we take that as "don't ask again". [onStart] runs whatever the answer.
 */
@Composable
fun rememberNotificationPermissionThen(onStart: () -> Unit): () -> Unit {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return onStart
    val activity = LocalActivity.current
    val currentOnStart by rememberUpdatedState(onStart)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        currentOnStart()
    }
    return {
        val permission = Manifest.permission.POST_NOTIFICATIONS
        val shouldAsk = activity != null &&
            ContextCompat.checkSelfPermission(activity, permission) != PackageManager.PERMISSION_GRANTED &&
            !ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)
        if (shouldAsk) launcher.launch(permission) else currentOnStart()
    }
}

/**
 * On API 31+, the first time a rest timer runs while exact alarms are not allowed, shows a snackbar in
 * [snackbarHostState] explaining why, with an action that opens the system setting. Shown once per install: it
 * counts as shown only once the snackbar has been dismissed or acted on, so leaving the screen while it is
 * visible (which cancels this effect) shows it again next time.
 */
@Composable
fun ExactAlarmRationaleEffect(
    snackbarHostState: SnackbarHostState,
    viewModel: ExactAlarmRationaleViewModel = hiltViewModel(),
) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    val context = LocalContext.current
    val message = stringResource(R.string.rest_alarm_exact_rationale)
    val actionLabel = stringResource(R.string.rest_alarm_exact_rationale_action)
    LaunchedEffect(viewModel, snackbarHostState) {
        viewModel.awaitRationale()
        val result = snackbarHostState.showSnackbar(
            message = message,
            actionLabel = actionLabel,
            withDismissAction = true,
            duration = SnackbarDuration.Long,
        )
        viewModel.markRationaleShown()
        if (result == SnackbarResult.ActionPerformed) {
            context.startActivity(
                Intent(
                    Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                    Uri.fromParts("package", context.packageName, null),
                ),
            )
        }
    }
}
