package com.example.health

import android.content.Context
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.HeartRateVariabilityRmssdRecord
import androidx.health.connect.client.records.OxygenSaturationRecord
import androidx.health.connect.client.records.RespiratoryRateRecord
import androidx.health.connect.client.records.RestingHeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import kotlin.math.roundToInt

data class SyncedWatchVitals(
    val heartRateBpm: Int? = null,
    val restingHeartRateBpm: Int? = null,
    val spo2Percent: Double? = null,
    val hrvRmssdMs: Double? = null,
    val respiratoryRateRpm: Double? = null,
    val sleepHours: Double? = null,
    val bedtimeMinutes: Int? = null,
    val wakeTimeMinutes: Int? = null,
    val deepSleepMinutes: Int? = null,
    val remSleepMinutes: Int? = null,
    val lightSleepMinutes: Int? = null,
    val sourceLabel: String = "Health Connect",
    val syncedAtEpochMs: Long = System.currentTimeMillis()
) {
    val hasAnyMetric: Boolean
        get() = heartRateBpm != null ||
            restingHeartRateBpm != null ||
            spo2Percent != null ||
            hrvRmssdMs != null ||
            respiratoryRateRpm != null ||
            sleepHours != null
}

sealed interface HealthConnectVitalsResult {
    data class Success(val vitals: SyncedWatchVitals) : HealthConnectVitalsResult
    data object PermissionRequired : HealthConnectVitalsResult
    data object NoRecentData : HealthConnectVitalsResult
    data class Unavailable(val availability: HealthConnectAvailability) : HealthConnectVitalsResult
    data class Error(val message: String) : HealthConnectVitalsResult
}

object HealthConnectVitalsManager {

    val READ_SLEEP_PERMISSION: String =
        HealthPermission.getReadPermission(SleepSessionRecord::class)
    val READ_HEART_RATE_PERMISSION: String =
        HealthPermission.getReadPermission(HeartRateRecord::class)
    val READ_RESTING_HR_PERMISSION: String =
        HealthPermission.getReadPermission(RestingHeartRateRecord::class)
    val READ_SPO2_PERMISSION: String =
        HealthPermission.getReadPermission(OxygenSaturationRecord::class)
    val READ_HRV_PERMISSION: String =
        HealthPermission.getReadPermission(HeartRateVariabilityRmssdRecord::class)
    val READ_RESPIRATORY_PERMISSION: String =
        HealthPermission.getReadPermission(RespiratoryRateRecord::class)

    val ALL_PRO_VITALS_PERMISSIONS: Set<String> = setOf(
        READ_SLEEP_PERMISSION,
        READ_HEART_RATE_PERMISSION,
        READ_RESTING_HR_PERMISSION,
        READ_SPO2_PERMISSION,
        READ_HRV_PERMISSION,
        READ_RESPIRATORY_PERMISSION
    )

    suspend fun getGrantedVitalsPermissions(context: Context): Set<String> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return emptySet()
        if (HealthConnectSleepManager.checkAvailability(context) != HealthConnectAvailability.AVAILABLE) {
            return emptySet()
        }
        return try {
            val client = HealthConnectClient.getOrCreate(context)
            client.permissionController.getGrantedPermissions()
                .intersect(ALL_PRO_VITALS_PERMISSIONS)
        } catch (_: Throwable) {
            emptySet()
        }
    }

    suspend fun hasAnyVitalsPermission(context: Context): Boolean {
        return getGrantedVitalsPermissions(context).isNotEmpty()
    }

    suspend fun readLatestWatchVitals(context: Context): HealthConnectVitalsResult {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return HealthConnectVitalsResult.Unavailable(HealthConnectAvailability.UNSUPPORTED)
        }
        val availability = HealthConnectSleepManager.checkAvailability(context)
        if (availability != HealthConnectAvailability.AVAILABLE) {
            return HealthConnectVitalsResult.Unavailable(availability)
        }
        return readLatestWatchVitalsApi26(context)
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private suspend fun readLatestWatchVitalsApi26(context: Context): HealthConnectVitalsResult {
        return try {
            val client = HealthConnectClient.getOrCreate(context)
            val granted = client.permissionController.getGrantedPermissions()
            val grantedVitals = granted.intersect(ALL_PRO_VITALS_PERMISSIONS)
            if (grantedVitals.isEmpty()) {
                return HealthConnectVitalsResult.PermissionRequired
            }

            val now = Instant.now()
            val vitalsStart = now.minus(Duration.ofHours(36))
            val filter = TimeRangeFilter.between(vitalsStart, now)
            var originPackage: String? = null

            // 1. Heart Rate (latest sample)
            var latestHr: Int? = null
            if (READ_HEART_RATE_PERMISSION in granted) {
                runCatching {
                    val hrRecords = client.readRecords(
                        ReadRecordsRequest(HeartRateRecord::class, filter)
                    ).records
                    val latestSamplePair = hrRecords
                        .flatMap { rec -> rec.samples.map { it to rec.metadata.dataOrigin.packageName } }
                        .maxByOrNull { it.first.time }
                    if (latestSamplePair != null) {
                        val bpm = latestSamplePair.first.beatsPerMinute.toInt()
                        if (bpm in 30..230) {
                            latestHr = bpm
                            if (originPackage == null) originPackage = latestSamplePair.second
                        }
                    }
                }
            }

            // 2. Resting Heart Rate
            var restingHr: Int? = null
            if (READ_RESTING_HR_PERMISSION in granted) {
                runCatching {
                    val rhr = client.readRecords(
                        ReadRecordsRequest(RestingHeartRateRecord::class, filter)
                    ).records.maxByOrNull { it.time }
                    if (rhr != null) {
                        val bpm = rhr.beatsPerMinute.toInt()
                        if (bpm in 30..140) {
                            restingHr = bpm
                            if (originPackage == null) originPackage = rhr.metadata.dataOrigin.packageName
                        }
                    }
                }
            }

            // 3. SpO2 Blood Oxygen Saturation
            var spo2Pct: Double? = null
            if (READ_SPO2_PERMISSION in granted) {
                runCatching {
                    val spo2 = client.readRecords(
                        ReadRecordsRequest(OxygenSaturationRecord::class, filter)
                    ).records.maxByOrNull { it.time }
                    if (spo2 != null) {
                        val pct = ((spo2.percentage.value * 10.0).roundToInt() / 10.0)
                        if (pct in 70.0..100.0) {
                            spo2Pct = pct
                            if (originPackage == null) originPackage = spo2.metadata.dataOrigin.packageName
                        }
                    }
                }
            }

            // 4. HRV (RMSSD in milliseconds)
            var hrvMs: Double? = null
            if (READ_HRV_PERMISSION in granted) {
                runCatching {
                    val hrv = client.readRecords(
                        ReadRecordsRequest(HeartRateVariabilityRmssdRecord::class, filter)
                    ).records.maxByOrNull { it.time }
                    if (hrv != null) {
                        val ms = ((hrv.heartRateVariabilityMillis * 10.0).roundToInt() / 10.0)
                        if (ms in 5.0..250.0) {
                            hrvMs = ms
                            if (originPackage == null) originPackage = hrv.metadata.dataOrigin.packageName
                        }
                    }
                }
            }

            // 5. Respiratory Rate (breaths per minute)
            var respRate: Double? = null
            if (READ_RESPIRATORY_PERMISSION in granted) {
                runCatching {
                    val resp = client.readRecords(
                        ReadRecordsRequest(RespiratoryRateRecord::class, filter)
                    ).records.maxByOrNull { it.time }
                    if (resp != null) {
                        val rpm = ((resp.rate * 10.0).roundToInt() / 10.0)
                        if (rpm in 6.0..45.0) {
                            respRate = rpm
                            if (originPackage == null) originPackage = resp.metadata.dataOrigin.packageName
                        }
                    }
                }
            }

            // 6. Sleep Session + Sleep Stages (Deep / REM / Light)
            var sleepHours: Double? = null
            var bedtimeMin: Int? = null
            var wakeMin: Int? = null
            var deepMin: Int? = null
            var remMin: Int? = null
            var lightMin: Int? = null
            if (READ_SLEEP_PERMISSION in granted) {
                runCatching {
                    val records = client.readRecords(
                        ReadRecordsRequest(SleepSessionRecord::class, filter)
                    ).records
                        .filter { it.endTime.isAfter(it.startTime) }
                        .sortedByDescending { it.endTime }

                    if (records.isNotEmpty()) {
                        val latest = records.first()
                        val sameNightThreshold = latest.startTime.minus(Duration.ofHours(3))
                        val nightSessions = records.filter { it.endTime.isAfter(sameNightThreshold) }
                        val earliestStart = nightSessions.minOf { it.startTime }
                        val latestEnd = nightSessions.maxOf { it.endTime }

                        val totalMinutes = nightSessions.sumOf { rec ->
                            Duration.between(rec.startTime, rec.endTime).toMinutes().coerceAtLeast(0L)
                        }.coerceAtMost(Duration.between(earliestStart, latestEnd).toMinutes().coerceAtLeast(0L))

                        if (totalMinutes > 0L) {
                            sleepHours = (((totalMinutes / 60.0) * 10.0).roundToInt() / 10.0).coerceIn(0.5, 24.0)
                            val zone = ZoneId.systemDefault()
                            val bedLocal = earliestStart.atZone(zone)
                            val wakeLocal = latestEnd.atZone(zone)
                            bedtimeMin = bedLocal.hour * 60 + bedLocal.minute
                            wakeMin = wakeLocal.hour * 60 + wakeLocal.minute
                            if (originPackage == null) {
                                originPackage = latest.metadata.dataOrigin.packageName
                            }

                            var deepAcc = 0L
                            var remAcc = 0L
                            var lightAcc = 0L
                            nightSessions.forEach { rec ->
                                rec.stages.forEach { st ->
                                    val mins = Duration.between(st.startTime, st.endTime).toMinutes().coerceAtLeast(0L)
                                    when (st.stage) {
                                        SleepSessionRecord.STAGE_TYPE_DEEP -> deepAcc += mins
                                        SleepSessionRecord.STAGE_TYPE_REM -> remAcc += mins
                                        SleepSessionRecord.STAGE_TYPE_LIGHT,
                                        SleepSessionRecord.STAGE_TYPE_SLEEPING -> lightAcc += mins
                                    }
                                }
                            }
                            if (deepAcc > 0L) deepMin = deepAcc.toInt()
                            if (remAcc > 0L) remMin = remAcc.toInt()
                            if (lightAcc > 0L) lightMin = lightAcc.toInt()
                        }
                    }
                }
            }

            val vitals = SyncedWatchVitals(
                heartRateBpm = latestHr,
                restingHeartRateBpm = restingHr,
                spo2Percent = spo2Pct,
                hrvRmssdMs = hrvMs,
                respiratoryRateRpm = respRate,
                sleepHours = sleepHours,
                bedtimeMinutes = bedtimeMin,
                wakeTimeMinutes = wakeMin,
                deepSleepMinutes = deepMin,
                remSleepMinutes = remMin,
                lightSleepMinutes = lightMin,
                sourceLabel = resolveSourceLabel(originPackage.orEmpty()),
                syncedAtEpochMs = System.currentTimeMillis()
            )

            if (!vitals.hasAnyMetric) {
                HealthConnectVitalsResult.NoRecentData
            } else {
                HealthConnectVitalsResult.Success(vitals)
            }
        } catch (_: SecurityException) {
            HealthConnectVitalsResult.PermissionRequired
        } catch (e: Exception) {
            HealthConnectVitalsResult.Error(e.localizedMessage ?: "Watch sync failed")
        }
    }

    private fun resolveSourceLabel(packageName: String): String {
        val lower = packageName.lowercase()
        return when {
            "shealth" in lower || "samsung" in lower -> "Galaxy Watch"
            "fitbit" in lower -> "Pixel / Fitbit"
            "garmin" in lower -> "Garmin"
            "fitness" in lower -> "Google Fit"
            "xiaomi" in lower || "mi.health" in lower -> "Mi Fitness"
            "huami" in lower || "zepp" in lower -> "Amazfit / Zepp"
            "noise" in lower -> "NoiseFit"
            "boat" in lower -> "boAt Crest"
            "oura" in lower -> "Oura"
            "whoop" in lower -> "WHOOP"
            "wear" in lower || "watch" in lower -> "Smartwatch"
            else -> "Health Connect"
        }
    }
}
