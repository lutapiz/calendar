package com.example.security

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

enum class LockAvailability {
    AVAILABLE,
    NONE_ENROLLED,
    UNAVAILABLE
}

object AppLockAuthHelper {

    tailrec fun findFragmentActivity(context: Context?): FragmentActivity? = when (context) {
        is FragmentActivity -> context
        is ContextWrapper -> findFragmentActivity(context.baseContext)
        else -> null
    }

    fun checkAvailability(context: Context): LockAvailability {
        val keyguardManager = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val hasDeviceCredential = keyguardManager?.isDeviceSecure == true

        val biometricManager = BiometricManager.from(context)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.BIOMETRIC_WEAK or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
            when (biometricManager.canAuthenticate(authenticators)) {
                BiometricManager.BIOMETRIC_SUCCESS -> LockAvailability.AVAILABLE
                BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> {
                    if (hasDeviceCredential) LockAvailability.AVAILABLE else LockAvailability.NONE_ENROLLED
                }
                else -> {
                    if (hasDeviceCredential) LockAvailability.AVAILABLE else LockAvailability.UNAVAILABLE
                }
            }
        } else {
            val biometricStatus = biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK)
            when {
                biometricStatus == BiometricManager.BIOMETRIC_SUCCESS -> LockAvailability.AVAILABLE
                hasDeviceCredential -> LockAvailability.AVAILABLE
                biometricStatus == BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> LockAvailability.NONE_ENROLLED
                else -> LockAvailability.UNAVAILABLE
            }
        }
    }

    fun openDeviceSecuritySettings(context: Context) {
        AppLockSession.suppressNextRelock()
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Intent(Settings.ACTION_BIOMETRIC_ENROLL).apply {
                putExtra(
                    Settings.EXTRA_BIOMETRIC_AUTHENTICATORS_ALLOWED,
                    BiometricManager.Authenticators.BIOMETRIC_STRONG or
                        BiometricManager.Authenticators.BIOMETRIC_WEAK or
                        BiometricManager.Authenticators.DEVICE_CREDENTIAL
                )
            }
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS)
        }
        runCatching {
            context.startActivity(intent)
        }.onFailure {
            runCatching { context.startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS)) }
        }
    }

    fun authenticate(
        activity: FragmentActivity,
        title: String,
        subtitle: String,
        onSuccess: () -> Unit,
        onCanceled: () -> Unit,
        onError: (String) -> Unit,
        onLaunchLegacyIntent: (Intent) -> Unit
    ) {
        AppLockSession.suppressNextRelock()

        val biometricManager = BiometricManager.from(activity)
        val keyguardManager = activity.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val hasDeviceCredential = keyguardManager?.isDeviceSecure == true

        // On API < 30, if only PIN/Pattern/Password is enrolled (no fingerprint), use KeyguardManager directly
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            val bioStatus = biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK)
            if (bioStatus != BiometricManager.BIOMETRIC_SUCCESS && hasDeviceCredential) {
                @Suppress("DEPRECATION")
                val intent = keyguardManager?.createConfirmDeviceCredentialIntent(title, subtitle)
                if (intent != null) {
                    onLaunchLegacyIntent(intent)
                    return
                }
            }
        }

        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    when (errorCode) {
                        BiometricPrompt.ERROR_USER_CANCELED,
                        BiometricPrompt.ERROR_NEGATIVE_BUTTON,
                        BiometricPrompt.ERROR_CANCELED -> onCanceled()
                        else -> onError(errString.toString().ifBlank { "Authentication failed." })
                    }
                }
            }
        )

        val promptInfo = try {
            val builder = BiometricPrompt.PromptInfo.Builder()
                .setTitle(title)
                .setSubtitle(subtitle)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                builder.setAllowedAuthenticators(
                    BiometricManager.Authenticators.BIOMETRIC_STRONG or
                        BiometricManager.Authenticators.BIOMETRIC_WEAK or
                        BiometricManager.Authenticators.DEVICE_CREDENTIAL
                )
            } else {
                @Suppress("DEPRECATION")
                builder.setDeviceCredentialAllowed(true)
            }
            builder.build()
        } catch (_: Exception) {
            if (hasDeviceCredential) {
                @Suppress("DEPRECATION")
                val intent = keyguardManager?.createConfirmDeviceCredentialIntent(title, subtitle)
                if (intent != null) {
                    onLaunchLegacyIntent(intent)
                    return
                }
            }
            onError("Unable to start device authentication.")
            return
        }

        runCatching {
            prompt.authenticate(promptInfo)
        }.onFailure { err ->
            onError(err.localizedMessage ?: "Unable to start device authentication.")
        }
    }
}

class AppLockAuthenticator(
    private val launch: (
        title: String,
        subtitle: String,
        onSuccess: () -> Unit,
        onCanceled: () -> Unit,
        onError: (String) -> Unit
    ) -> Unit
) {
    fun prompt(
        title: String,
        subtitle: String,
        onSuccess: () -> Unit,
        onCanceled: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) = launch(title, subtitle, onSuccess, onCanceled, onError)
}

@Composable
fun rememberAppLockAuthenticator(): AppLockAuthenticator {
    val context = LocalContext.current
    val activity = remember(context) { AppLockAuthHelper.findFragmentActivity(context) }

    val pendingOnSuccess = remember { arrayOfNulls<() -> Unit>(1) }
    val pendingOnCanceled = remember { arrayOfNulls<() -> Unit>(1) }
    val currentActivity = rememberUpdatedState(activity)

    val legacyCredentialLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            pendingOnSuccess[0]?.invoke()
        } else {
            pendingOnCanceled[0]?.invoke()
        }
        pendingOnSuccess[0] = null
        pendingOnCanceled[0] = null
    }

    return remember {
        AppLockAuthenticator { title, subtitle, onSuccess, onCanceled, onError ->
            val host = currentActivity.value
            if (host == null) {
                onError("Unable to start authentication right now.")
                return@AppLockAuthenticator
            }
            AppLockAuthHelper.authenticate(
                activity = host,
                title = title,
                subtitle = subtitle,
                onSuccess = onSuccess,
                onCanceled = onCanceled,
                onError = onError,
                onLaunchLegacyIntent = { intent ->
                    pendingOnSuccess[0] = onSuccess
                    pendingOnCanceled[0] = onCanceled
                    AppLockSession.suppressNextRelock()
                    legacyCredentialLauncher.launch(intent)
                }
            )
        }
    }
}
