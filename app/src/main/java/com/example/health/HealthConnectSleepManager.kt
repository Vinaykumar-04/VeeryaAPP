package com.example.health

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import kotlin.math.roundToInt

enum class HealthConnectAvailability {
    AVAILABLE,
    NEEDS_INSTALL_OR_UPDATE,
    UNSUPPORTED
}

data class SyncedSleepSession(
    val durationHours: Double,
    val bedtimeMinutes: Int,
    val wakeTimeMinutes: Int,
    val sourceLabel: String
)

sealed interface HealthConnectSleepResult {
    data class Success(val session: SyncedSleepSession) : HealthConnectSleepResult
    data object PermissionRequired : HealthConnectSleepResult
    data object NoRecentSleep : HealthConnectSleepResult
    data class Unavailable(val availability: HealthConnectAvailability) : HealthConnectSleepResult
    data class Error(val message: String) : HealthConnectSleepResult
}

object HealthConnectSleepManager {

    private const val PROVIDER_PACKAGE_NAME = "com.google.android.apps.healthdata"

    val READ_SLEEP_PERMISSION: String =
        HealthPermission.getReadPermission(SleepSessionRecord::class)

    val REQUIRED_PERMISSIONS: Set<String> = setOf(READ_SLEEP_PERMISSION)

    fun checkAvailability(context: Context): HealthConnectAvailability {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return HealthConnectAvailability.UNSUPPORTED
        }
        return checkAvailabilityApi26(context)
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun checkAvailabilityApi26(context: Context): HealthConnectAvailability {
        return try {
            when (HealthConnectClient.getSdkStatus(context, PROVIDER_PACKAGE_NAME)) {
                HealthConnectClient.SDK_AVAILABLE -> HealthConnectAvailability.AVAILABLE
                HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED ->
                    HealthConnectAvailability.NEEDS_INSTALL_OR_UPDATE
                else -> HealthConnectAvailability.UNSUPPORTED
            }
        } catch (_: Throwable) {
            HealthConnectAvailability.UNSUPPORTED
        }
    }

    suspend fun hasSleepPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        if (checkAvailability(context) != HealthConnectAvailability.AVAILABLE) return false
        return try {
            val client = HealthConnectClient.getOrCreate(context)
            val granted = client.permissionController.getGrantedPermissions()
            granted.containsAll(REQUIRED_PERMISSIONS)
        } catch (_: Throwable) {
            false
        }
    }

    suspend fun readLatestNightSleep(context: Context): HealthConnectSleepResult {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return HealthConnectSleepResult.Unavailable(HealthConnectAvailability.UNSUPPORTED)
        }
        val availability = checkAvailability(context)
        if (availability != HealthConnectAvailability.AVAILABLE) {
            return HealthConnectSleepResult.Unavailable(availability)
        }
        return readLatestNightSleepApi26(context)
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private suspend fun readLatestNightSleepApi26(context: Context): HealthConnectSleepResult {
        return try {
            val client = HealthConnectClient.getOrCreate(context)
            val granted = client.permissionController.getGrantedPermissions()
            if (!granted.containsAll(REQUIRED_PERMISSIONS)) {
                return HealthConnectSleepResult.PermissionRequired
            }

            val now = Instant.now()
            val lookbackStart = now.minus(Duration.ofHours(36))
            val response = client.readRecords(
                ReadRecordsRequest(
                    recordType = SleepSessionRecord::class,
                    timeRangeFilter = TimeRangeFilter.between(lookbackStart, now)
                )
            )

            val records = response.records
                .filter { it.endTime.isAfter(it.startTime) }
                .sortedByDescending { it.endTime }

            if (records.isEmpty()) {
                return HealthConnectSleepResult.NoRecentSleep
            }

            val latest = records.first()
            // Merge contiguous sessions from the same night (within 3 hours of latest end)
            val sameNightThreshold = latest.startTime.minus(Duration.ofHours(3))
            val nightSessions = records.filter { rec ->
                rec.endTime.isAfter(sameNightThreshold)
            }

            val earliestStart = nightSessions.minOf { it.startTime }
            val latestEnd = nightSessions.maxOf { it.endTime }

            val totalMinutes = nightSessions.sumOf { rec ->
                Duration.between(rec.startTime, rec.endTime).toMinutes().coerceAtLeast(0L)
            }.coerceAtMost(Duration.between(earliestStart, latestEnd).toMinutes().coerceAtLeast(0L))

            if (totalMinutes <= 0L) {
                return HealthConnectSleepResult.NoRecentSleep
            }

            val roundedHours = ((totalMinutes / 60.0) * 10.0).roundToInt() / 10.0
            val zone = ZoneId.systemDefault()
            val bedLocal = earliestStart.atZone(zone)
            val wakeLocal = latestEnd.atZone(zone)
            val bedtimeMin = bedLocal.hour * 60 + bedLocal.minute
            val wakeMin = wakeLocal.hour * 60 + wakeLocal.minute

            val originPkg = latest.metadata.dataOrigin.packageName
            val sourceLabel = resolveSourceLabel(originPkg)

            HealthConnectSleepResult.Success(
                SyncedSleepSession(
                    durationHours = roundedHours.coerceIn(0.5, 24.0),
                    bedtimeMinutes = bedtimeMin,
                    wakeTimeMinutes = wakeMin,
                    sourceLabel = sourceLabel
                )
            )
        } catch (e: SecurityException) {
            HealthConnectSleepResult.PermissionRequired
        } catch (e: Exception) {
            HealthConnectSleepResult.Error(e.localizedMessage ?: "Unable to read Health Connect sleep data.")
        }
    }

    fun openInstallHealthConnectIntent(): Intent {
        val uriString =
            "market://details?id=$PROVIDER_PACKAGE_NAME&url=healthconnect%3A%2F%2Fonboarding"
        return Intent(Intent.ACTION_VIEW).apply {
            setPackage("com.android.vending")
            data = Uri.parse(uriString)
            putExtra("overlay", true)
            putExtra("callerId", "com.aistudio.veeryacharya.kvnrqt")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    private fun resolveSourceLabel(packageName: String): String {
        val lower = packageName.lowercase()
        return when {
            "fitness" in lower -> "Google Fit"
            "shealth" in lower || "samsung" in lower -> "Samsung Health"
            "fitbit" in lower -> "Fitbit / Pixel Watch"
            "garmin" in lower -> "Garmin Connect"
            "wear" in lower || "watch" in lower -> "Smartwatch"
            "xiaomi" in lower || "mi.health" in lower -> "Mi Fitness"
            "oura" in lower -> "Oura"
            "whoop" in lower -> "WHOOP"
            else -> "Health Connect"
        }
    }
}
