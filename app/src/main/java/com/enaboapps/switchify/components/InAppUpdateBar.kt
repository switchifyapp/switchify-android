package com.enaboapps.switchify.components

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.enaboapps.switchify.R
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability

@Composable
fun InAppUpdateBar(
    modifier: Modifier = Modifier,
    onError: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val appUpdateManager = remember { AppUpdateManagerFactory.create(context) }
    var isDownloading by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }

    val updateDownloadedMessage = stringResource(R.string.update_downloaded_ready_to_install)
    val updateInstallingMessage = stringResource(R.string.update_installing_automatically)
    val updateInstalledMessage = stringResource(R.string.update_installed_successfully)
    val updatePendingMessage = stringResource(R.string.update_pending_install_reminder)

    val listener = remember {
        InstallStateUpdatedListener { state ->
            when (state.installStatus()) {
                InstallStatus.DOWNLOADING -> {
                    isDownloading = true
                    val total = state.totalBytesToDownload().toFloat()
                    if (total > 0) progress = state.bytesDownloaded().toFloat() / total
                }

                InstallStatus.DOWNLOADED -> {
                    isDownloading = false
                    // Auto-install with user notification
                    Log.d("InAppUpdateBar", "Update downloaded, auto-installing in 2 seconds")
                    Toast.makeText(
                        context,
                        updateDownloadedMessage,
                        Toast.LENGTH_LONG
                    ).show()

                    // Brief delay to allow user to see notification, then auto-install
                    Handler(Looper.getMainLooper()).postDelayed({
                        Log.d("InAppUpdateBar", "Starting automatic update installation")
                        Toast.makeText(
                            context,
                            updateInstallingMessage,
                            Toast.LENGTH_SHORT
                        ).show()
                        appUpdateManager.completeUpdate()
                    }, 2000) // 2 second delay for user awareness
                }

                InstallStatus.FAILED -> {
                    isDownloading = false
                    onError(resources.getString(R.string.update_failed_with_code, state.installErrorCode()))
                }

                InstallStatus.INSTALLED -> {
                    isDownloading = false
                    Toast.makeText(
                        context,
                        updateInstalledMessage,
                        Toast.LENGTH_SHORT
                    ).show()
                }

                else -> {}
            }
        }
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        when (result.resultCode) {
            Activity.RESULT_OK -> {}
            Activity.RESULT_CANCELED -> Log.d("InAppUpdateBar", "Update prompt dismissed by user")
            else -> onError(resources.getString(R.string.update_failed_to_start))
        }
    }

    LaunchedEffect(Unit) {
        tryResumeOrCheck(context, appUpdateManager, launcher) { onError(it) }
        appUpdateManager.appUpdateInfo.addOnSuccessListener { info ->
            if (info.installStatus() == InstallStatus.DOWNLOADED) {
                Log.d(
                    "InAppUpdateBar",
                    "Found already downloaded update on launch, auto-installing"
                )
                Toast.makeText(
                    context,
                    updateDownloadedMessage,
                    Toast.LENGTH_LONG
                ).show()

                // Auto-install already downloaded update with brief delay
                Handler(Looper.getMainLooper()).postDelayed({
                    Log.d("InAppUpdateBar", "Auto-installing previously downloaded update")
                    Toast.makeText(
                        context,
                        updateInstallingMessage,
                        Toast.LENGTH_SHORT
                    ).show()
                    appUpdateManager.completeUpdate()
                }, 2000)
            }
        }
    }

    DisposableEffect(Unit) {
        appUpdateManager.registerListener(listener)
        onDispose { appUpdateManager.unregisterListener(listener) }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                appUpdateManager.appUpdateInfo.addOnSuccessListener { info ->
                    if (info.installStatus() == InstallStatus.DOWNLOADED) {
                        isDownloading = false
                        Log.d(
                            "InAppUpdateBar",
                            "App resumed with downloaded update available, auto-installing"
                        )
                        Toast.makeText(
                            context,
                            updatePendingMessage,
                            Toast.LENGTH_SHORT
                        ).show()

                        // Auto-install on resume with brief delay
                        Handler(Looper.getMainLooper()).postDelayed({
                            Log.d("InAppUpdateBar", "Auto-installing update after app resume")
                            Toast.makeText(
                                context,
                                updateInstallingMessage,
                                Toast.LENGTH_SHORT
                            ).show()
                            appUpdateManager.completeUpdate()
                        }, 2000)
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    AnimatedVisibility(
        visible = isDownloading,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
        modifier = modifier.fillMaxWidth()
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.secondaryContainer
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.dialog_title_downloading_update),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = stringResource(R.string.update_download_progress, (progress * 100).toInt()),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                )
            }
        }
    }
}

private var promptedUpdateVersionCode: Int? = null

private fun tryResumeOrCheck(
    context: Context,
    appUpdateManager: AppUpdateManager,
    launcher: androidx.activity.result.ActivityResultLauncher<IntentSenderRequest>,
    onError: (String) -> Unit
) {
    try {
        appUpdateManager.appUpdateInfo
            .addOnSuccessListener { info ->
                if (info.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS) {
                    startUpdate(
                        context,
                        appUpdateManager,
                        info,
                        launcher,
                        AppUpdateType.FLEXIBLE,
                        onError
                    )
                    return@addOnSuccessListener
                }

                if (info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE) {
                    val versionCode = info.availableVersionCode()
                    if (promptedUpdateVersionCode == versionCode) {
                        Log.d("InAppUpdateBar", "Already prompted for update $versionCode")
                        return@addOnSuccessListener
                    }
                    if (info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE)) {
                        promptedUpdateVersionCode = versionCode
                        startUpdate(
                            context,
                            appUpdateManager,
                            info,
                            launcher,
                            AppUpdateType.FLEXIBLE,
                            onError
                        )
                    }
                }
            }
            .addOnFailureListener { e ->
                Log.w("InAppUpdateBar", "Failed to check updates: ${e.localizedMessage}")
            }
    } catch (e: Exception) {
        Log.w("InAppUpdateBar", "Exception checking updates", e)
    }
}


private fun startUpdate(
    context: Context,
    appUpdateManager: AppUpdateManager,
    info: com.google.android.play.core.appupdate.AppUpdateInfo,
    launcher: androidx.activity.result.ActivityResultLauncher<IntentSenderRequest>,
    type: Int,
    onError: (String) -> Unit
) {
    try {
        val options = AppUpdateOptions.newBuilder(type).build()
        appUpdateManager.startUpdateFlowForResult(info, launcher, options)
    } catch (e: Exception) {
        Log.e("InAppUpdateBar", "Error starting update flow", e)
        val message = context.getString(R.string.update_start_failed, e.localizedMessage.orEmpty())
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        onError(message)
    }
}
