package io.rebble.libpebblecommon.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import co.touchlab.kermit.Logger
import io.rebble.libpebblecommon.database.asMillisecond
import io.rebble.libpebblecommon.database.entity.ActivityPrefsBlobItem
import io.rebble.libpebblecommon.database.entity.ActivityPrefsValue
import io.rebble.libpebblecommon.database.entity.ActivityPrefsValue.Companion.encodeToString
import io.rebble.libpebblecommon.database.entity.DistanceUnitsBlobItem
import io.rebble.libpebblecommon.database.entity.HRMonitoringInterval
import io.rebble.libpebblecommon.database.entity.HealthGender
import io.rebble.libpebblecommon.database.entity.HealthSettingsEntry
import io.rebble.libpebblecommon.database.entity.HealthSettingsEntryDao
import io.rebble.libpebblecommon.database.entity.HealthSettingsEntrySyncEntity
import io.rebble.libpebblecommon.database.entity.HeartRatePreferencesBlobItem
import io.rebble.libpebblecommon.database.entity.HeartRatePreferencesValue
import io.rebble.libpebblecommon.database.entity.HeartRatePreferencesValue.Companion.encodeToString
import io.rebble.libpebblecommon.database.entity.HrmPreferencesBlobItem
import io.rebble.libpebblecommon.database.entity.HrmPreferencesValue
import io.rebble.libpebblecommon.database.entity.HrmPreferencesValue.Companion.encodeToString
import io.rebble.libpebblecommon.database.entity.KEY_BLOOD_OXYGEN_PREFERENCES
import io.rebble.libpebblecommon.database.entity.KEY_SPO2_PREFERENCES
import io.rebble.libpebblecommon.database.entity.OxygenPreferencesValue
import io.rebble.libpebblecommon.database.entity.UnitsDistanceValue
import io.rebble.libpebblecommon.database.entity.UnitsDistanceValue.Companion.encodeToString
import io.rebble.libpebblecommon.database.entity.decodeOxygenPreference
import io.rebble.libpebblecommon.database.entity.defaultHealthSettings
import io.rebble.libpebblecommon.database.entity.setWatchSettings
import io.rebble.libpebblecommon.database.entity.updateAgeDerivedSettings
import io.rebble.libpebblecommon.database.entity.usesCombinedOxygenPreferences
import io.rebble.libpebblecommon.health.HealthSettings
import io.rebble.libpebblecommon.packets.blobdb.BlobResponse
import io.rebble.libpebblecommon.services.FirmwareVersion
import io.rebble.libpebblecommon.services.blobdb.DbWrite
import io.rebble.libpebblecommon.util.DataBuffer
import kotlin.time.Instant

@Dao
internal interface HealthSettingsEntryRealDao : HealthSettingsEntryDao {
    /** Persist the health settings record as one durable Room transaction. */
    @Transaction
    suspend fun setWatchSettingsTransactionally(settings: HealthSettings) {
        setWatchSettings(settings)
    }

    /**
     * Initialize the complete health-settings record only when no part of it has ever been stored.
     *
     * The ordinary settings flow substitutes value defaults for missing rows, so value equality
     * cannot distinguish a fresh database from deliberately saved defaults. Treat any raw row,
     * including a partial or deleted one, as authoritative and preserve it.
     */
    @Transaction
    suspend fun initializeIfAbsent(
        transform: (HealthSettings) -> HealthSettings,
    ): HealthSettings? {
        if (hasPersistedHealthSettings()) return null
        val initialized = transform(defaultHealthSettings())
        setWatchSettings(initialized)
        return initialized
    }

    @Query("SELECT EXISTS(SELECT 1 FROM HealthSettingsEntryEntity)")
    suspend fun hasPersistedHealthSettings(): Boolean

    suspend fun needsOxygenSettingsSync(version: FirmwareVersion): Boolean =
        usesCombinedOxygenPreferences(version) && getEntry(KEY_SPO2_PREFERENCES)?.value
            ?.let(OxygenPreferencesValue::fromString)?.combinedBytes() == null

    @Transaction
    override suspend fun handleWrite(write: DbWrite, transport: String, params: ValueParams): BlobResponse.BlobStatus {
        val key = write.key.toByteArray().decodeToString().trimEnd('\u0000')
        val value = DataBuffer(write.value)
        val writeTimestamp = Instant.fromEpochSeconds(write.timestamp.toLong()).asMillisecond()

        val decodedValue = try {
            when (key) {
                KEY_BLOOD_OXYGEN_PREFERENCES, KEY_SPO2_PREFERENCES ->
                    decodeOxygenPreference(key, write.value)
                "activityPreferences" -> {
                    val blob = ActivityPrefsBlobItem(
                        heightMm = 0u, weightDag = 0u,
                        trackingEnabled = false, activityInsightsEnabled = false,
                        sleepInsightsEnabled = false, ageYears = 0, gender = 0,
                    )
                    blob.fromBytes(value)
                    ActivityPrefsValue(
                        heightMm = blob.heightMm.get().toShort(),
                        weightDag = blob.weightDag.get().toShort(),
                        trackingEnabled = blob.trackingEnabled.get() != 0.toByte(),
                        activityInsightsEnabled = blob.activityInsightsEnabled.get() != 0.toByte(),
                        sleepInsightsEnabled = blob.sleepInsightsEnabled.get() != 0.toByte(),
                        ageYears = blob.ageYears.get().toInt(),
                        gender = HealthGender.entries.firstOrNull { it.value == blob.gender.get() }
                            ?: HealthGender.Other,
                    ).withBirthYearFrom(ActivityPrefsValue.fromString(getEntry(key)?.value)).encodeToString()
                }
                "unitsDistance" -> {
                    val blob = DistanceUnitsBlobItem(imperialUnits = false)
                    blob.fromBytes(value)
                    UnitsDistanceValue(
                        imperialUnits = blob.imperialUnits.get() != 0.toByte(),
                    ).encodeToString()
                }
                "hrmPreferences" -> {
                    // SOptional auto-detects presence from remaining buffer length; absent
                    // fields fall back to HrmPreferencesValue defaults below.
                    val blob = HrmPreferencesBlobItem(
                        enabled = false,
                        measurementInterval = 0,
                        hasMeasurementInterval = true,
                        activityTrackingEnabled = false,
                        hasActivityTrackingEnabled = true,
                    )
                    blob.fromBytes(value)
                    val defaults = HrmPreferencesValue()
                    HrmPreferencesValue(
                        enabled = blob.enabled.get() != 0.toByte(),
                        measurementInterval = blob.measurementInterval.get()
                            ?.let { HRMonitoringInterval.fromInt(it) }
                            ?: defaults.measurementInterval,
                        activityTrackingEnabled = blob.activityTrackingEnabled.get()
                            ?: defaults.activityTrackingEnabled,
                    ).encodeToString()
                }
                "heartRatePreferences" -> {
                    val blob = HeartRatePreferencesBlobItem(
                        restingHr = 0u, elevatedHr = 0u, maxHr = 0u,
                        zone1Threshold = 0u, zone2Threshold = 0u, zone3Threshold = 0u,
                    )
                    blob.fromBytes(value)
                    HeartRatePreferencesValue(
                        restingHr = blob.restingHr.get().toShort(),
                        elevatedHr = blob.elevatedHr.get().toShort(),
                        maxHr = blob.maxHr.get().toShort(),
                        zone1Threshold = blob.zone1Threshold.get().toShort(),
                        zone2Threshold = blob.zone2Threshold.get().toShort(),
                        zone3Threshold = blob.zone3Threshold.get().toShort(),
                    ).encodeToString()
                }
                else -> {
                    logger.w { "Unknown health settings key from watch: $key" }
                    return BlobResponse.BlobStatus.Success
                }
            }
        } catch (e: Exception) {
            logger.e(e) { "Failed to decode health settings blob for key: $key" }
            return BlobResponse.BlobStatus.InvalidData
        }

        val existing = getEntry(key)
        // The first combined watch record replaces an old interval-only phone row, even
        // when that row has a later timestamp: its old wire format never applied correctly.
        val firstCombinedOxygen = key == KEY_SPO2_PREFERENCES && write.value.size == 3
            && existing?.value?.let(OxygenPreferencesValue::fromString)?.combinedBytes() == null
        if (!firstCombinedOxygen && existing != null
            && writeTimestamp.instant <= existing.timestamp.instant) {
            logger.d {
                "Health settings handleWrite stale: $key write=${writeTimestamp.instant} " +
                        "existing=${existing.timestamp.instant}"
            }
            return BlobResponse.BlobStatus.DataStale
        }

        val entry = HealthSettingsEntry(id = key, value = decodedValue, timestamp = writeTimestamp)
        logger.d { "Health settings handleWrite: $key -> ${entry.value} @ ${writeTimestamp.instant}" }
        insertOrReplace(entry)
        markSyncedToWatch(
            HealthSettingsEntrySyncEntity(
                recordId = entry.id,
                transport = transport,
                watchSynchHashcode = entry.recordHashCode(),
            )
        )
        if (key == "activityPreferences" || key == "heartRatePreferences") {
            updateAgeDerivedSettings()
        }
        return BlobResponse.BlobStatus.Success
    }

    companion object {
        private val logger = Logger.withTag("HealthSettingsRealDao")
    }
}
