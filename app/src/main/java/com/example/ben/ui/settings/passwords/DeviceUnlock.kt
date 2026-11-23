package com.example.ben.ui.settings.passwords

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.ContextWrapper
import android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_STRONG
import android.hardware.biometrics.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import android.hardware.biometrics.BiometricPrompt
import android.os.CancellationSignal
import android.os.Handler
import android.os.Looper
import com.example.ben.ReturnTrip

/**
 * Asks for the phone's fingerprint/face or screen lock (PIN, pattern, password) before showing
 * saved passwords (owner, v1.87). Uses Android's own prompt (no extra library).
 */
object DeviceUnlock {
    /** The activity behind a Compose context (which may be wrapped, e.g. by a theme). */
    fun activityOf(context: Context): Activity? {
        var c: Context? = context
        while (c is ContextWrapper) {
            if (c is Activity) return c
            c = c.baseContext
        }
        return null
    }

    /** False if the phone has no screen lock: then passwords can't be shown at all. */
    fun hasScreenLock(context: Context): Boolean =
        context.getSystemService(KeyguardManager::class.java)?.isDeviceSecure == true

    fun ask(activity: Activity, title: String, subtitle: String?, onResult: (Boolean) -> Unit) {
        val prompt = BiometricPrompt.Builder(activity)
            .setTitle(title)
            .apply { if (subtitle != null) setSubtitle(subtitle) }
            .setAllowedAuthenticators(BIOMETRIC_STRONG or DEVICE_CREDENTIAL)
            .build()
        // The PIN screen is a separate screen: coming back from it isn't "opening Ben again".
        ReturnTrip.expect()
        val done = { ok: Boolean ->
            // With a fingerprint Ben never left the screen: forget the expected trip.
            Handler(Looper.getMainLooper()).postDelayed({ ReturnTrip.consume() }, 1_000)
            onResult(ok)
        }
        prompt.authenticate(
            CancellationSignal(),
            activity.mainExecutor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = done(true)
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) = done(false)
            },
        )
    }
}
