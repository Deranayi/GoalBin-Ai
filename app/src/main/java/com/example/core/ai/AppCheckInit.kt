
package com.example.core.ai

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

private const val TAG = "AppCheckInit"
private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

/**
 * Ensures that the default FirebaseApp is initialized.
 */
fun ensureFirebaseInitialized(context: Context): Boolean {
    val appContext = context.applicationContext

    return try {
        if (FirebaseApp.getApps(appContext).isNotEmpty()) {
            return true
        }

        if (FirebaseApp.initializeApp(appContext) != null) {
            return true
        }

        val fromRes = FirebaseOptions.fromResource(appContext)

        if (fromRes != null) {
            FirebaseApp.initializeApp(appContext, fromRes)

            if (FirebaseApp.getApps(appContext).isNotEmpty()) {
                return true
            }
        }

        val resources = appContext.resources

        fun readString(name: String): String? {
            val id = resources.getIdentifier(
                name,
                "string",
                appContext.packageName
            )

            return if (id != 0) {
                appContext.getString(id).takeIf { it.isNotBlank() }
            } else {
                null
            }
        }

        val appId = readString("google_app_id")
        val apiKey = readString("google_api_key")
        val projectId = readString("project_id")

        if (appId != null && apiKey != null && projectId != null) {
            val options = FirebaseOptions.Builder()
                .setApplicationId(appId)
                .setApiKey(apiKey)
                .setProjectId(projectId)
                .apply {
                    readString("gcm_defaultSenderId")?.let {
                        setGcmSenderId(it)
                    }

                    readString("google_storage_bucket")?.let {
                        setStorageBucket(it)
                    }
                }
                .build()

            FirebaseApp.initializeApp(appContext, options)
        }

        val initialized = FirebaseApp.getApps(appContext).isNotEmpty()

        if (!initialized) {
            Log.e(
                TAG,
                "FirebaseApp initialization failed. Check google-services.json."
            )
        }

        initialized

    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize FirebaseApp", e)
        false
    }
}

/**
 * Configures Firebase App Check.
 *
 * Debug build   -> Debug Provider (persists FIREBASE_APPCHECK_DEBUG_TOKEN from launch intent synchronously)
 * Release build -> Play Integrity Provider
 */
fun configureAppCheck(context: Context, intent: Intent? = null) {

    try {
        if (!ensureFirebaseInitialized(context)) {
            Log.e(TAG, "Firebase is not initialized. App Check skipped.")
            return
        }

        val appCheck = FirebaseAppCheck.getInstance()

        if (BuildConfig.DEBUG) {
            val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)
            if (!debugToken.isNullOrEmpty()) {
                val persistenceKey = FirebaseApp.getInstance().persistenceKey
                val prefs = context.getSharedPreferences(
                    "$DEBUG_STORE_PREFIX$persistenceKey",
                    Context.MODE_PRIVATE
                )
                // Synchronous commit() ensures the debug token is persisted before provider init.
                prefs.edit()
                    .putString(DEBUG_SECRET_KEY, debugToken)
                    .commit()
                Log.d(TAG, "App Check debug secret configured successfully.")
            } else {
                Log.w(TAG, "No debug token found in Intent extra.")
            }

            appCheck.installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )

            Log.d(TAG, "Debug App Check Provider installed.")

        } else {
            // Release: Safely look up recaptcha_site_key from firebase_applet_config.xml / strings.xml
            val resId = context.resources.getIdentifier(
                RECAPTCHA_SITE_KEY_RES,
                "string",
                context.packageName
            )
            if (resId != 0) {
                val siteKey = context.getString(resId)
                if (siteKey.isNotBlank() && siteKey != "recaptcha-site-key-pending-publish") {
                    appCheck.installAppCheckProviderFactory(
                        RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                    )
                    Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
                } else {
                    Log.e(TAG, "recaptcha_site_key resource string is blank or pending publish.")
                }
            } else {
                Log.e(TAG, "recaptcha_site_key string resource not found in package.")
            }
        }

    } catch (e: Exception) {
        Log.e(TAG, "Failed to configure Firebase App Check", e)
    }
}
