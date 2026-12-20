package com.danstudios.reelnotes.update

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Manages non-blocking Google Play Flexible In-App Updates so closed testers and
 * production users seamlessly adopt newly published releases.
 */
class InAppUpdateController(private val activity: ComponentActivity) {

    companion object {
        private const val TAG = "InAppUpdateController"

        internal fun shouldStartFlexibleUpdate(
            updateAvailability: Int,
            isFlexibleAllowed: Boolean,
            hasPromptedThisSession: Boolean
        ): Boolean {
            return updateAvailability == UpdateAvailability.UPDATE_AVAILABLE &&
                isFlexibleAllowed &&
                !hasPromptedThisSession
        }
    }

    private val appUpdateManager: AppUpdateManager by lazy {
        AppUpdateManagerFactory.create(activity)
    }

    private val _isUpdateDownloaded = MutableStateFlow(false)
    val isUpdateDownloaded: StateFlow<Boolean> = _isUpdateDownloaded.asStateFlow()

    private var hasPromptedThisSession = false
    private var updateLauncher: ActivityResultLauncher<IntentSenderRequest>? = null

    private val installStateListener = InstallStateUpdatedListener { state ->
        if (state.installStatus() == InstallStatus.DOWNLOADED) {
            _isUpdateDownloaded.value = true
        }
    }

    /**
     * Must be called during Activity.onCreate() before lifecycle reaches STARTED.
     */
    @android.annotation.SuppressLint("InvalidFragmentVersionForActivityResult")
    fun initialize() {
        updateLauncher = activity.registerForActivityResult(
            ActivityResultContracts.StartIntentSenderForResult()
        ) { result ->
            Log.d(TAG, "Flexible update flow resultCode=${result.resultCode}")
        }

        try {
            appUpdateManager.registerListener(installStateListener)
            checkForUpdate()
        } catch (e: Exception) {
            Log.d(TAG, "Play Store update check unavailable: ${e.message}")
        }
    }

    fun onResume() {
        try {
            appUpdateManager.appUpdateInfo.addOnSuccessListener { info ->
                if (info.installStatus() == InstallStatus.DOWNLOADED) {
                    _isUpdateDownloaded.value = true
                }
            }
        } catch (_: Exception) {
            // Safe no-op on non-Play devices or emulators
        }
    }

    private fun checkForUpdate() {
        val launcher = updateLauncher ?: return
        appUpdateManager.appUpdateInfo
            .addOnSuccessListener { info ->
                if (info.installStatus() == InstallStatus.DOWNLOADED) {
                    _isUpdateDownloaded.value = true
                    return@addOnSuccessListener
                }

                val isAllowed = info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE)
                if (shouldStartFlexibleUpdate(
                        updateAvailability = info.updateAvailability(),
                        isFlexibleAllowed = isAllowed,
                        hasPromptedThisSession = hasPromptedThisSession
                    )
                ) {
                    hasPromptedThisSession = true
                    try {
                        appUpdateManager.startUpdateFlowForResult(
                            info,
                            launcher,
                            AppUpdateOptions.newBuilder(AppUpdateType.FLEXIBLE).build()
                        )
                    } catch (e: Exception) {
                        Log.w(TAG, "Unable to launch flexible update sheet", e)
                    }
                }
            }
            .addOnFailureListener { e ->
                Log.d(TAG, "AppUpdateInfo not available (debug/sideloaded): ${e.message}")
            }
    }

    fun completeUpdate() {
        _isUpdateDownloaded.value = false
        try {
            appUpdateManager.completeUpdate()
        } catch (e: Exception) {
            Log.w(TAG, "Failed to complete flexible update", e)
        }
    }

    fun dispose() {
        try {
            appUpdateManager.unregisterListener(installStateListener)
        } catch (_: Exception) {
            // Ignore
        }
    }
}
