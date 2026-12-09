package com.example.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import com.example.BuildConfig
import com.example.monetization.VeeryaDirectCheckoutManager
import com.google.firebase.Firebase
import com.google.firebase.remoteconfig.remoteConfig
import com.google.firebase.remoteconfig.remoteConfigSettings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

private const val TAG = "AppUpdateChecker"

data class AppUpdateInfo(
    val currentVersionCode: Int,
    val latestVersionCode: Int,
    val minSupportedVersionCode: Int,
    val downloadUrl: String
) {
    val isForceUpdateRequired: Boolean
        get() = currentVersionCode < minSupportedVersionCode

    val isOptionalUpdateAvailable: Boolean
        get() = !isForceUpdateRequired && currentVersionCode < latestVersionCode

    val isUpdateAvailable: Boolean
        get() = isForceUpdateRequired || isOptionalUpdateAvailable
}

object AppUpdateChecker {
    const val KEY_LATEST_VERSION_CODE = "latest_version_code"
    const val KEY_MIN_SUPPORTED_VERSION_CODE = "min_supported_version_code"
    const val KEY_LATEST_APK_DOWNLOAD_URL = "latest_apk_download_url"
    const val KEY_RAZORPAY_TRIAL_7D_URL = "razorpay_trial_7d_url"
    const val KEY_VIP_PRO_EMAILS = "vip_pro_emails"
    val DEFAULT_RAZORPAY_TRIAL_7D_URL: String
        get() = BuildConfig.RAZORPAY_TRIAL_7D_URL

    suspend fun checkForUpdate(): AppUpdateInfo? {
        return try {
            val remoteConfig = Firebase.remoteConfig
            val settings = remoteConfigSettings {
                minimumFetchIntervalInSeconds = if (BuildConfig.DEBUG) 0L else 3600L
                fetchTimeoutInSeconds = 10L
            }
            remoteConfig.setConfigSettingsAsync(settings).await()
            remoteConfig.setDefaultsAsync(
                mapOf(
                    KEY_LATEST_VERSION_CODE to BuildConfig.VERSION_CODE.toLong(),
                    KEY_MIN_SUPPORTED_VERSION_CODE to 1L,
                    KEY_LATEST_APK_DOWNLOAD_URL to "",
                    KEY_RAZORPAY_TRIAL_7D_URL to DEFAULT_RAZORPAY_TRIAL_7D_URL,
                    KEY_VIP_PRO_EMAILS to ""
                )
            ).await()

            runCatching { remoteConfig.fetchAndActivate().await() }
                .onFailure { err ->
                    if (err is CancellationException) throw err
                    if (BuildConfig.DEBUG) {
                        Log.w(TAG, "Remote Config fetch warning (using cached/default): ${err.message}")
                    }
                }

            val latestCode = remoteConfig.getLong(KEY_LATEST_VERSION_CODE).toInt()
            val minSupportedCode = remoteConfig.getLong(KEY_MIN_SUPPORTED_VERSION_CODE).toInt()
            val downloadUrl = remoteConfig.getString(KEY_LATEST_APK_DOWNLOAD_URL).trim()

            if (!isSafeHttpsUrl(downloadUrl)) {
                return null
            }

            val info = AppUpdateInfo(
                currentVersionCode = BuildConfig.VERSION_CODE,
                latestVersionCode = latestCode,
                minSupportedVersionCode = minSupportedCode,
                downloadUrl = downloadUrl
            )
            info.takeIf { it.isUpdateAvailable }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (BuildConfig.DEBUG) {
                Log.w(TAG, "Skipping Remote Config update check: ${e.message}")
            }
            null
        }
    }

    fun isSafeHttpsUrl(rawUrl: String): Boolean {
        if (rawUrl.isBlank() || rawUrl.any { it.isWhitespace() || it.isISOControl() }) {
            return false
        }
        val uri = runCatching { Uri.parse(rawUrl) }.getOrNull() ?: return false
        return uri.scheme.equals("https", ignoreCase = true) && !uri.host.isNullOrBlank()
    }

    fun getRazorpayTrialUrl(): String {
        val candidate = runCatching {
            Firebase.remoteConfig.getString(KEY_RAZORPAY_TRIAL_7D_URL).trim()
        }.getOrDefault("")
        return if (VeeryaDirectCheckoutManager.isAllowedRazorpayUrl(candidate)) {
            candidate
        } else {
            DEFAULT_RAZORPAY_TRIAL_7D_URL
        }
    }

    fun getVipProEmails(): Set<String> {
        val raw = runCatching {
            Firebase.remoteConfig.getString(KEY_VIP_PRO_EMAILS)
        }.getOrDefault("")
        if (raw.isBlank()) return emptySet()
        return raw.split(",", ";", "\n")
            .map { it.trim().lowercase(java.util.Locale.US) }
            .filter { it.isNotBlank() && it.contains("@") }
            .toSet()
    }

    fun openDownloadUrl(context: Context, rawUrl: String): Boolean {
        val cleanUrl = rawUrl.trim()
        if (!isSafeHttpsUrl(cleanUrl)) return false
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(cleanUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrElse { err ->
            if (BuildConfig.DEBUG) {
                Log.w(TAG, "Unable to open APK download URL: ${err.message}")
            }
            false
        }
    }
}
