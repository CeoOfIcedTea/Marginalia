package com.example.ai

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.security.MessageDigest
import java.util.UUID
import kotlin.coroutines.resume

private const val TAG = "AppCheckInit"

private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val TOKEN_STORE_PREFIX = "com.google.firebase.appcheck.store."
private const val APPCHECK_STATE_PREFS = "marginalia_appcheck_state"
private const val HARNESS_DEBUG_TOKEN_SET_KEY = "harness_debug_token_set"
private const val CUSTOM_DEBUG_TOKEN_KEY = "custom_sideload_debug_token"
private const val GENERATED_DEVICE_DEBUG_UUID_KEY = "generated_device_debug_uuid"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

enum class AppCheckMode(val label: String) {
    HARNESS_DEBUG_TOKEN("Harness Debug Token"),
    CUSTOM_DEBUG_TOKEN("Registered Debug Token"),
    RECAPTCHA_ENTERPRISE("reCAPTCHA Enterprise"),
    FALLBACK_DEBUG("Local Debug Provider")
}

data class SigningFingerprints(
    val sha1: String,
    val sha256: String
)

data class AppCheckProbeResult(
    val success: Boolean,
    val mode: AppCheckMode,
    val detail: String
)

@Volatile
private var currentMode: AppCheckMode? = null

fun getCurrentAppCheckMode(): AppCheckMode = currentMode ?: AppCheckMode.RECAPTCHA_ENTERPRISE

fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        val appContext = context.applicationContext ?: context
        if (FirebaseApp.getApps(appContext).isEmpty()) {
            FirebaseApp.initializeApp(appContext)
        }

        // Prepare persistence key & SharedPreferences BEFORE instantiating FirebaseAppCheck
        // so DefaultFirebaseAppCheck does not asynchronously load a stale cached token first.
        val persistenceKey = FirebaseApp.getInstance().persistenceKey
        val statePrefs = appContext.getSharedPreferences(APPCHECK_STATE_PREFS, Context.MODE_PRIVATE)
        val debugStorePrefs = appContext.getSharedPreferences(
            "$DEBUG_STORE_PREFIX$persistenceKey",
            Context.MODE_PRIVATE
        )

        val intentDebugToken = if (BuildConfig.DEBUG) {
            intent?.getStringExtra(DEBUG_TOKEN_EXTRA)?.takeIf { it.isNotBlank() }
        } else null

        if (intentDebugToken != null) {
            val previousSecret = debugStorePrefs.getString(DEBUG_SECRET_KEY, null)
            if (previousSecret != intentDebugToken) {
                clearCachedAppCheckTokens(appContext, persistenceKey)
            }
            // Synchronous commit() is required before DebugAppCheckProviderFactory reads the secret.
            debugStorePrefs.edit()
                .putString(DEBUG_SECRET_KEY, intentDebugToken)
                .commit()
            statePrefs.edit()
                .putBoolean(HARNESS_DEBUG_TOKEN_SET_KEY, true)
                .commit()

            val appCheck = FirebaseAppCheck.getInstance()
            if (currentMode != AppCheckMode.HARNESS_DEBUG_TOKEN || previousSecret != intentDebugToken) {
                appCheck.installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())
                currentMode = AppCheckMode.HARNESS_DEBUG_TOKEN
            }
            Log.d(TAG, "App Check debug secret configured; DebugAppCheckProviderFactory installed.")
            return
        }

        val customDebugToken = statePrefs.getString(CUSTOM_DEBUG_TOKEN_KEY, null)?.takeIf { it.isNotBlank() }
        if (customDebugToken != null) {
            val previousSecret = debugStorePrefs.getString(DEBUG_SECRET_KEY, null)
            if (previousSecret != customDebugToken) {
                clearCachedAppCheckTokens(appContext, persistenceKey)
                debugStorePrefs.edit()
                    .putString(DEBUG_SECRET_KEY, customDebugToken)
                    .commit()
            }
            val appCheck = FirebaseAppCheck.getInstance()
            if (currentMode != AppCheckMode.CUSTOM_DEBUG_TOKEN || previousSecret != customDebugToken) {
                appCheck.installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())
                currentMode = AppCheckMode.CUSTOM_DEBUG_TOKEN
            }
            Log.d(TAG, "Using user-registered App Check debug token.")
            return
        }

        if (BuildConfig.DEBUG) {
            val hasHarnessToken = statePrefs.getBoolean(HARNESS_DEBUG_TOKEN_SET_KEY, false) &&
                !debugStorePrefs.getString(DEBUG_SECRET_KEY, null).isNullOrBlank()

            if (hasHarnessToken) {
                val appCheck = FirebaseAppCheck.getInstance()
                if (currentMode != AppCheckMode.HARNESS_DEBUG_TOKEN) {
                    appCheck.installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())
                    currentMode = AppCheckMode.HARNESS_DEBUG_TOKEN
                }
                Log.d(TAG, "Using persisted harness App Check debug secret.")
                return
            }

            // Standalone debug APK (sideloaded without harness intent extra):
            // Clear any unregistered random UUID and stale cached token before FirebaseAppCheck initializes.
            if (debugStorePrefs.contains(DEBUG_SECRET_KEY)) {
                debugStorePrefs.edit().remove(DEBUG_SECRET_KEY).commit()
                clearCachedAppCheckTokens(appContext, persistenceKey)
            }
        }

        val appCheck = FirebaseAppCheck.getInstance()
        appCheck.setTokenAutoRefreshEnabled(true)
        if (currentMode != AppCheckMode.RECAPTCHA_ENTERPRISE) {
            if (installRecaptchaProvider(appContext, appCheck)) {
                currentMode = AppCheckMode.RECAPTCHA_ENTERPRISE
                Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
            } else if (BuildConfig.DEBUG && currentMode != AppCheckMode.FALLBACK_DEBUG) {
                appCheck.installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())
                currentMode = AppCheckMode.FALLBACK_DEBUG
                Log.w(TAG, "No debug token or reCAPTCHA site key found; falling back to DebugAppCheckProviderFactory.")
            }
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}

suspend fun probeAppCheckToken(forceRefresh: Boolean = false): AppCheckProbeResult {
    val mode = getCurrentAppCheckMode()
    return runCatching {
        val task = FirebaseAppCheck.getInstance().getAppCheckToken(forceRefresh)
        suspendCancellableCoroutine<AppCheckProbeResult> { continuation ->
            task.addOnCompleteListener { completed ->
                if (!continuation.isActive) return@addOnCompleteListener
                if (completed.isSuccessful) {
                    val token = completed.result?.token.orEmpty()
                    if (token.isNotBlank()) {
                        continuation.resume(
                            AppCheckProbeResult(
                                success = true,
                                mode = mode,
                                detail = "Valid App Check token issued (${mode.label})."
                            )
                        )
                    } else {
                        continuation.resume(
                            AppCheckProbeResult(
                                success = false,
                                mode = mode,
                                detail = "App Check returned an empty token (${mode.label})."
                            )
                        )
                    }
                } else {
                    val err = completed.exception?.localizedMessage
                        ?: completed.exception?.message
                        ?: "App Check attestation failed."
                    continuation.resume(
                        AppCheckProbeResult(
                            success = false,
                            mode = mode,
                            detail = err
                        )
                    )
                }
            }
        }
    }.getOrElse { e ->
        AppCheckProbeResult(
            success = false,
            mode = mode,
            detail = e.localizedMessage ?: e.message ?: "App Check probe failed."
        )
    }
}

suspend fun ensureAppCheckTokenReady(
    forceRefresh: Boolean = false,
    timeoutMs: Long = 10_000L
): AppCheckProbeResult {
    val mode = getCurrentAppCheckMode()
    return withTimeoutOrNull(timeoutMs) {
        probeAppCheckToken(forceRefresh = forceRefresh)
    } ?: AppCheckProbeResult(
        success = false,
        mode = mode,
        detail = "Timed out waiting for ${mode.label} attestation token."
    )
}

fun getOrCreateSideloadDebugToken(context: Context): String {
    val statePrefs = context.getSharedPreferences(APPCHECK_STATE_PREFS, Context.MODE_PRIVATE)
    val custom = statePrefs.getString(CUSTOM_DEBUG_TOKEN_KEY, null)?.takeIf { it.isNotBlank() }
    if (custom != null) return custom
    val existing = statePrefs.getString(GENERATED_DEVICE_DEBUG_UUID_KEY, null)?.takeIf { it.isNotBlank() }
    if (existing != null) return existing
    val created = UUID.randomUUID().toString()
    statePrefs.edit().putString(GENERATED_DEVICE_DEBUG_UUID_KEY, created).commit()
    return created
}

fun getSavedCustomDebugToken(context: Context): String? {
    val statePrefs = context.getSharedPreferences(APPCHECK_STATE_PREFS, Context.MODE_PRIVATE)
    return statePrefs.getString(CUSTOM_DEBUG_TOKEN_KEY, null)?.takeIf { it.isNotBlank() }
}

fun applyCustomDebugToken(context: Context, token: String) {
    val cleanToken = token.trim()
    if (cleanToken.isBlank()) return
    val appContext = context.applicationContext ?: context
    if (FirebaseApp.getApps(appContext).isEmpty()) {
        FirebaseApp.initializeApp(appContext)
    }
    val persistenceKey = FirebaseApp.getInstance().persistenceKey
    val statePrefs = appContext.getSharedPreferences(APPCHECK_STATE_PREFS, Context.MODE_PRIVATE)
    val debugStorePrefs = appContext.getSharedPreferences(
        "$DEBUG_STORE_PREFIX$persistenceKey",
        Context.MODE_PRIVATE
    )
    clearCachedAppCheckTokens(appContext, persistenceKey)
    statePrefs.edit()
        .putString(CUSTOM_DEBUG_TOKEN_KEY, cleanToken)
        .putString(GENERATED_DEVICE_DEBUG_UUID_KEY, cleanToken)
        .commit()
    debugStorePrefs.edit()
        .putString(DEBUG_SECRET_KEY, cleanToken)
        .commit()
    val appCheck = FirebaseAppCheck.getInstance()
    appCheck.installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())
    currentMode = AppCheckMode.CUSTOM_DEBUG_TOKEN
    appCheck.getAppCheckToken(true)
    Log.d(TAG, "Applied custom App Check debug token.")
}

fun resetToDefaultAppCheck(context: Context) {
    val appContext = context.applicationContext ?: context
    if (FirebaseApp.getApps(appContext).isEmpty()) {
        FirebaseApp.initializeApp(appContext)
    }
    val persistenceKey = FirebaseApp.getInstance().persistenceKey
    val statePrefs = appContext.getSharedPreferences(APPCHECK_STATE_PREFS, Context.MODE_PRIVATE)
    val debugStorePrefs = appContext.getSharedPreferences(
        "$DEBUG_STORE_PREFIX$persistenceKey",
        Context.MODE_PRIVATE
    )
    statePrefs.edit()
        .remove(CUSTOM_DEBUG_TOKEN_KEY)
        .remove(HARNESS_DEBUG_TOKEN_SET_KEY)
        .commit()
    debugStorePrefs.edit().remove(DEBUG_SECRET_KEY).commit()
    clearCachedAppCheckTokens(appContext, persistenceKey)
    currentMode = null
    configureAppCheck(appContext, null)
    FirebaseAppCheck.getInstance().getAppCheckToken(true)
}

@Suppress("DEPRECATION")
fun getAppSigningFingerprints(context: Context): SigningFingerprints {
    return runCatching {
        val pm = context.packageManager
        val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            val signingInfo = info.signingInfo
            if (signingInfo == null) emptyArray()
            else if (signingInfo.hasMultipleSigners()) signingInfo.apkContentsSigners
            else signingInfo.signingCertificateHistory
        } else {
            pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES).signatures ?: emptyArray()
        }
        val certBytes = signatures.firstOrNull()?.toByteArray()
            ?: return SigningFingerprints("Unavailable", "Unavailable")
        SigningFingerprints(
            sha1 = digestHex(certBytes, "SHA-1"),
            sha256 = digestHex(certBytes, "SHA-256")
        )
    }.getOrElse {
        SigningFingerprints("Unavailable", "Unavailable")
    }
}

fun isAppCheckFailureMessage(message: String?): Boolean {
    if (message.isNullOrBlank()) return false
    val lower = message.lowercase()
    return "app check" in lower ||
        "appcheck" in lower ||
        "token is invalid" in lower ||
        "attestation" in lower ||
        "recaptcha" in lower ||
        "permission_denied" in lower ||
        "permission denied" in lower ||
        "403" in lower
}

private fun digestHex(bytes: ByteArray, algorithm: String): String {
    val digest = MessageDigest.getInstance(algorithm).digest(bytes)
    return digest.joinToString(":") { b -> "%02X".format(b) }
}

private fun clearCachedAppCheckTokens(context: Context, persistenceKey: String) {
    runCatching {
        context.getSharedPreferences("$TOKEN_STORE_PREFIX$persistenceKey", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }
}

private fun installRecaptchaProvider(context: Context, appCheck: FirebaseAppCheck): Boolean {
    val resId = context.resources.getIdentifier(
        RECAPTCHA_SITE_KEY_RES,
        "string",
        context.packageName
    )
    if (resId == 0) {
        Log.e(TAG, "recaptcha_site_key string resource not found in package.")
        return false
    }
    val siteKey = context.getString(resId)
    if (siteKey.isBlank()) {
        Log.e(TAG, "recaptcha_site_key resource string is blank.")
        return false
    }
    appCheck.installAppCheckProviderFactory(
        RecaptchaAppCheckProviderFactory.getInstance(siteKey)
    )
    return true
}
