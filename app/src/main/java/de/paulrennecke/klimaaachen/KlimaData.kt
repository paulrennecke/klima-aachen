package de.paulrennecke.klimaaachen

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.android.gms.tasks.Task
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class Sensor(
    val name: String,
    val distanceKm: Double,
    val lat: Double,
    val lon: Double,
    val temperature: Double?,
    val tempMin: Double?,
    val tempMax: Double?,
    val humidity: Double?,
    val pressure: Double?,
    val windSpeed: Double?,
    val windSpeedDesc: String = "",
    val windSpeedMin: Double? = null,
    val windSpeedStdDev: Double? = null,
    val gust: Double?,
    val gustDesc: String = "",
    val windGust3s: Double? = null,
    val windDir: String,
    val windDirDeg: Double? = null,
    val windDirMin: Double? = null,
    val windDirMax: Double? = null,
    val windDirGust: Double? = null,
    val windDirStdDev: Double? = null,
    val solarRadiation: Double?,
    val observedAtHelix: String = "",
    val observedAtWind: String = "",
    val isPinned: Boolean = false,
    val pm10: Double? = null,
    val pm25: Double? = null,
    val no2: Double? = null,
    val rainMm: Double? = null
) {
    fun observedTimestampMillis(): Long? {
        val h = parseIsoTimestampMillis(observedAtHelix)
        val w = parseIsoTimestampMillis(observedAtWind)
        return listOfNotNull(h, w).maxOrNull()
    }

    fun isStale(
        nowMs: Long = System.currentTimeMillis(),
        maxAgeMs: Long = STALE_THRESHOLD_MS
    ): Boolean {
        val ts = observedTimestampMillis() ?: return false
        return (nowMs - ts) > maxAgeMs
    }

    companion object {
        const val STALE_THRESHOLD_MS = 2L * 60L * 60L * 1000L // 2 hours
    }
}

fun parseIsoTimestampMillis(iso: String): Long? {
    if (iso.isBlank()) return null
    val patterns = listOf(
        "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
        "yyyy-MM-dd'T'HH:mm:ss'Z'",
        "yyyy-MM-dd'T'HH:mm:ssXXX"
    )
    for (p in patterns) {
        try {
            val sdf = SimpleDateFormat(p, Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            val parsed = sdf.parse(iso)
            if (parsed != null) return parsed.time
        } catch (_: Exception) {
            // Try next format
        }
    }
    return null
}

fun trendArrow(trend: Int?): String = when {
    trend == null -> ""
    trend > 0 -> "↗"
    trend < 0 -> "↘"
    else -> "→"
}

/** Magnus-Tetens dew point calculation in °C. */
fun calculateDewPointC(tempC: Double?, humidityPercent: Double?): Double? {
    if (tempC == null || humidityPercent == null || humidityPercent <= 0.0) return null
    val rh = humidityPercent.coerceIn(1.0, 100.0)
    val a = 17.625
    val b = 243.04
    val gamma = ln(rh / 100.0) + (a * tempC) / (b + tempC)
    return (b * gamma) / (a - gamma)
}

/** Feels-like temperature in °C (NOAA Windchill for <= 10°C with wind, Rothfusz Heat Index for >= 26.7°C & >= 40% RH). */
fun calculateFeelsLikeC(tempC: Double?, humidityPercent: Double?, windSpeedMs: Double?): Double? {
    if (tempC == null) return null
    val windKmh = (windSpeedMs ?: 0.0) * 3.6
    if (tempC <= 10.0 && windKmh >= 4.8) {
        val vPow = windKmh.pow(0.16)
        return 13.12 + 0.6215 * tempC - 11.37 * vPow + 0.3965 * tempC * vPow
    }
    if (tempC >= 26.7 && humidityPercent != null && humidityPercent >= 40.0) {
        val tf = tempC * 9.0 / 5.0 + 32.0
        val rh = humidityPercent.coerceIn(40.0, 100.0)
        val hiF = -42.379 +
            2.04901523 * tf +
            10.14333127 * rh -
            0.22475541 * tf * rh -
            0.00683783 * tf * tf -
            0.05481717 * rh * rh +
            0.00122874 * tf * tf * rh +
            0.00085282 * tf * rh * rh -
            0.00000199 * tf * tf * rh * rh
        return (hiF - 32.0) * 5.0 / 9.0
    }
    return tempC
}

data class HistoryEntry(
    val time: Long,
    val temperature: Double?,
    val tempMin: Double? = null,
    val tempMax: Double? = null,
    val humidity: Double? = null,
    val pressure: Double? = null,
    val windSpeed: Double? = null,
    val gust: Double? = null,
    val windDirDeg: Double? = null,
    val solarRadiation: Double? = null,
    val rainMm: Double? = null,
    val pm10: Double? = null,
    val pm25: Double? = null,
    val no2: Double? = null
)

enum class WidgetMetric(
    val key: String,
    val label: String,
    val defaultEnabled: Boolean
) {
    TEMPERATURE("temperature", "Temperatur (°C)", true),
    HUMIDITY("humidity", "Luftfeuchtigkeit (%)", true),
    WIND("wind", "Windgeschwindigkeit (m/s)", true),
    GUST("gust", "Windböen (m/s)", false),
    PRESSURE("pressure", "Luftdruck (hPa)", false),
    SOLAR("solar", "Sonneneinstrahlung (W/m²)", false),
    DISTANCE("distance", "Entfernung (km)", false);

    companion object {
        val DEFAULTS: Set<WidgetMetric> = entries.filter { it.defaultEnabled }.toSet()
    }
}

enum class AppIconStyle(val key: String, val label: String, val aliasName: String) {
    CLASSIC("classic", "Klassisch", "LauncherClassic"),
    EXPRESSIVE("expressive", "Expressiv", "LauncherExpressive")
}

enum class MapMarkerTextMode(val key: String, val label: String) {
    AUTO("auto", "Auto"),
    LIGHT("light", "Hell"),
    DARK("dark", "Dunkel")
}

enum class MissingMetricDisplayMode(val key: String, val label: String) {
    HIDE("hide", "Ausblenden"),
    DIMMED("dimmed", "Ausgrauen")
}

enum class MapThemeMode(val key: String, val label: String) {
    AUTO("auto", "Auto"),
    LIGHT("light", "Hell"),
    DARK("dark", "Dunkel")
}

enum class MapBaseLayer(
    val key: String,
    val label: String,
    val shortLabel: String,
    val attributionText: String,
    val attributionUrl: String,
    val supportsDarkInvert: Boolean
) {
    OSM(
        key = "osm",
        label = "OpenStreetMap",
        shortLabel = "OSM",
        attributionText = "© OpenStreetMap",
        attributionUrl = "https://www.openstreetmap.org/copyright",
        supportsDarkInvert = true
    ),
    TOPPLUS_GRAY(
        key = "topplus_gray",
        label = "TopPlusOpen Graustufen",
        shortLabel = "TopPlus Grau",
        attributionText = "© BKG · TopPlusOpen",
        attributionUrl = "https://gdz.bkg.bund.de/index.php/default/webdienste/topplus-produkte/wmts-topplusopen-wmts-topplus-open.html",
        supportsDarkInvert = true
    ),
    TOPPLUS_COLOR(
        key = "topplus_color",
        label = "TopPlusOpen Farbe",
        shortLabel = "TopPlus Farbe",
        attributionText = "© BKG · TopPlusOpen",
        attributionUrl = "https://gdz.bkg.bund.de/index.php/default/webdienste/topplus-produkte/wmts-topplusopen-wmts-topplus-open.html",
        supportsDarkInvert = true
    ),
    BASEMAP_DE(
        key = "basemap_de",
        label = "Basemap.de Farbe",
        shortLabel = "Basemap.de",
        attributionText = "© GeoBasis-DE / BKG",
        attributionUrl = "https://basemap.de/",
        supportsDarkInvert = true
    ),
    NRW_DOP(
        key = "nrw_dop",
        label = "Luftbild NRW (DOP)",
        shortLabel = "Luftbild NRW",
        attributionText = "© Land NRW · DOP",
        attributionUrl = "https://www.opengeodata.nrw.de/",
        supportsDarkInvert = false
    ),
    STADTPLAN_AACHEN(
        key = "stadtplan_aachen",
        label = "Amtlicher Stadtplan",
        shortLabel = "Stadtplan AC",
        attributionText = "© Stadt Aachen",
        attributionUrl = "https://offenedaten.aachen.de/dataset/stadtplan-amtlich",
        supportsDarkInvert = true
    )
}

enum class WidgetOverflowMode(
    val key: String,
    val label: String,
    val description: String
) {
    SHRINK(
        key = "shrink",
        label = "Text automatisch verkleinern",
        description = "Verkleinert die Schriftgröße bei Bedarf, damit immer alle Werte ohne „…“ in das Widget passen."
    ),
    SCROLL(
        key = "scroll",
        label = "Widget scrollbar machen",
        description = "Behält eine gut lesbare Schriftgröße bei und macht das Widget bei vielen Werten scrollbar."
    );

    companion object {
        fun fromKey(key: String?): WidgetOverflowMode =
            entries.firstOrNull { it.key == key } ?: SHRINK
    }
}

data class WidgetInstanceConfig(
    val useFallback: Boolean,
    val stationCount: Int,
    val showAverage: Boolean,
    val showPinned: Boolean = true,
    val metrics: Set<WidgetMetric>,
    val overflowMode: WidgetOverflowMode,
    val textScalePercent: Int,
    val bgOpacityPercent: Int,
    val showTrend: Boolean,
    val manualLat: Double? = null,
    val manualLon: Double? = null
) {
    val hasCustomManualLocation: Boolean
        get() = manualLat != null && manualLon != null
}

data class WidgetDisplayState(
    val nearestStations: List<Sensor>,
    val extraPinned: List<Sensor>,
    val error: String?,
    val effectiveManual: Boolean,
    val isAutoFallback: Boolean,
    val showAverage: Boolean,
    val metrics: Set<WidgetMetric> = WidgetMetric.DEFAULTS,
    val overflowMode: WidgetOverflowMode = WidgetOverflowMode.SHRINK,
    val textScale: Float = 1.0f,
    val bgOpacity: Float = 0.4f,
    val showTrend: Boolean = true,
    val excludeStale: Boolean = true,
    val stationTrends: Map<String, Int> = emptyMap(),
    val averageTrend: Int? = null
)

object KlimaStore {
    private const val PREFS = "klima"
    private const val KEY_MIGRATION_VERSION = "prefsMigrationVersion"
    private const val CURRENT_MIGRATION_VERSION = 133
    @Volatile private var migratedInProcess = false
    val DEFAULT_LOCATION = 50.7753 to 6.0839

    private fun prefs(c: Context): SharedPreferences {
        val raw = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!migratedInProcess) {
            synchronized(this) {
                if (!migratedInProcess) {
                    runMigrationsIfNeeded(raw)
                    migratedInProcess = true
                }
            }
        }
        return raw
    }

    /**
     * One-time preference migrations when upgrading from older app versions.
     * On fresh installations the keys are absent anyway, so removing them is a no-op
     * and [KEY_MIGRATION_VERSION] is recorded immediately.
     */
    @SuppressLint("ApplySharedPref")
    private fun runMigrationsIfNeeded(p: SharedPreferences) {
        val storedVersion = p.getInt(KEY_MIGRATION_VERSION, 0)
        if (storedVersion >= CURRENT_MIGRATION_VERSION) return

        val editor = p.edit()
        if (storedVersion < 131) {
            // Release 1.3.1: restore initial defaults for Karte & Stil, Stations-Quellen,
            // Fest/Relativ, Verlauf, and enabled Datenquellen.
            editor
                .remove("mapBaseLayer")
                .remove("mapThemeMode")
                .remove("darkMapEnabled")
                .remove("mapTreeOverlay")
                .remove("mapDistrictOverlay")
                .remove("mapKlimanetzEnabled")
                .remove("mapAirQualityEnabled")
                .remove("mapPassiveNo2Enabled")
                .remove("mapDwdEnabled")
                .remove("mapRwthPhysikEnabled")
                .remove("mapEdkaEnabled")
                .remove("mapCommunityEnabled")
                .remove("mapRelativeScale")
                .remove("mapGradientOverlayEnabled")
                .remove("removedSources")
                .remove("mapRadarEnabled")
                .remove("mapLocationMarkersEnabled")

            // Remove legacy auto-seeded PM10/PM2.5 pre-deactivation for Sensor #12935.
            if (p.getBoolean("ignoresSeededV1", false)) {
                val legacyDefaults = setOf("Sensor #12935\u0001PM10", "Sensor #12935\u0001PM25")
                val existingMetrics = p.getStringSet("ignoredMetrics", emptySet())?.toSet() ?: emptySet()
                val cleaned = existingMetrics - legacyDefaults
                if (cleaned.isEmpty()) {
                    editor.remove("ignoredMetrics")
                } else {
                    editor.putStringSet("ignoredMetrics", cleaned)
                }
                editor.remove("ignoresSeededV1")
            }
        }
        if (storedVersion < 133) {
            // Ensure newly added optional Mannheim source starts deactivated on existing installs too.
            if (p.contains("removedSources")) {
                val existingRemoved = p.getStringSet("removedSources", DEFAULT_REMOVED_SOURCES)?.toSet() ?: DEFAULT_REMOVED_SOURCES
                editor.putStringSet("removedSources", existingRemoved + "MANNHEIM")
            }
        }
        editor.putInt(KEY_MIGRATION_VERSION, CURRENT_MIGRATION_VERSION).commit()
    }

    @SuppressLint("ApplySharedPref")
    fun setUseFallback(c: Context, v: Boolean) {
        prefs(c).edit().putBoolean("useFallback", v).commit()
    }

    fun isUseFallback(c: Context): Boolean = prefs(c).getBoolean("useFallback", false)

    @SuppressLint("ApplySharedPref")
    fun setAutoFallbackNoGps(c: Context, v: Boolean) {
        prefs(c).edit().putBoolean("autoFallbackNoGps", v).commit()
    }

    fun isAutoFallbackNoGps(c: Context): Boolean =
        prefs(c).getBoolean("autoFallbackNoGps", true)

    @SuppressLint("ApplySharedPref")
    fun setAutoFallbackOutsideAachen(c: Context, v: Boolean) {
        prefs(c).edit().putBoolean("autoFallbackOutsideAachen", v).commit()
    }

    fun isAutoFallbackOutsideAachen(c: Context): Boolean =
        prefs(c).getBoolean("autoFallbackOutsideAachen", true)

    @SuppressLint("ApplySharedPref")
    fun setMaxStationDistanceKm(c: Context, km: Int) {
        prefs(c).edit().putInt("maxStationDistanceKm", km.coerceIn(1, 50)).commit()
    }

    fun maxStationDistanceKm(c: Context): Int =
        prefs(c).getInt("maxStationDistanceKm", 10).coerceIn(1, 50)

    @SuppressLint("ApplySharedPref")
    fun setNearestStationCount(c: Context, count: Int) {
        prefs(c).edit().putInt("nearestStationCount", count.coerceIn(1, 5)).commit()
    }

    fun nearestStationCount(c: Context): Int =
        prefs(c).getInt("nearestStationCount", 3).coerceIn(1, 5)

    @SuppressLint("ApplySharedPref")
    fun setOverviewStationCount(c: Context, count: Int) {
        prefs(c).edit().putInt("overviewStationCount", count.coerceIn(1, 5)).commit()
    }

    fun overviewStationCount(c: Context): Int =
        prefs(c).getInt("overviewStationCount", 1).coerceIn(1, 5)

    @SuppressLint("ApplySharedPref")
    fun setWidgetShowAverage(c: Context, v: Boolean) {
        prefs(c).edit().putBoolean("widgetShowAverage", v).commit()
    }

    fun isWidgetShowAverage(c: Context): Boolean =
        prefs(c).getBoolean("widgetShowAverage", true)

    @SuppressLint("ApplySharedPref")
    fun setWidgetShowPinned(c: Context, v: Boolean) {
        prefs(c).edit().putBoolean("widgetShowPinned", v).commit()
    }

    fun isWidgetShowPinned(c: Context): Boolean =
        prefs(c).getBoolean("widgetShowPinned", true)

    @SuppressLint("ApplySharedPref")
    fun setWidgetMetrics(c: Context, metrics: Set<WidgetMetric>) {
        val safe = metrics.ifEmpty { setOf(WidgetMetric.TEMPERATURE) }
        prefs(c).edit().putStringSet("widgetMetrics", safe.map { it.key }.toSet()).commit()
    }

    fun widgetMetrics(c: Context): Set<WidgetMetric> {
        val raw = prefs(c).getStringSet("widgetMetrics", null) ?: return WidgetMetric.DEFAULTS
        val parsed = WidgetMetric.entries.filter { it.key in raw }.toSet()
        return parsed.ifEmpty { setOf(WidgetMetric.TEMPERATURE) }
    }

    @SuppressLint("ApplySharedPref")
    fun setWidgetOverflowMode(c: Context, mode: WidgetOverflowMode) {
        prefs(c).edit().putString("widgetOverflowMode", mode.key).commit()
    }

    fun widgetOverflowMode(c: Context): WidgetOverflowMode =
        WidgetOverflowMode.fromKey(prefs(c).getString("widgetOverflowMode", null))

    @SuppressLint("ApplySharedPref")
    fun setWidgetTextScalePercent(c: Context, percent: Int) {
        prefs(c).edit().putInt("widgetTextScalePercent", percent.coerceIn(70, 140)).commit()
    }

    fun widgetTextScalePercent(c: Context): Int =
        prefs(c).getInt("widgetTextScalePercent", 100).coerceIn(70, 140)

    @SuppressLint("ApplySharedPref")
    fun setWidgetBgOpacityPercent(c: Context, percent: Int) {
        prefs(c).edit().putInt("widgetBgOpacityPercent", percent.coerceIn(0, 100)).commit()
    }

    fun widgetBgOpacityPercent(c: Context): Int =
        prefs(c).getInt("widgetBgOpacityPercent", 40).coerceIn(0, 100)

    @SuppressLint("ApplySharedPref")
    fun setWidgetShowTrend(c: Context, v: Boolean) {
        prefs(c).edit().putBoolean("widgetShowTrend", v).commit()
    }

    fun isWidgetShowTrend(c: Context): Boolean =
        prefs(c).getBoolean("widgetShowTrend", true)

    @SuppressLint("ApplySharedPref")
    fun setExcludeStaleSensors(c: Context, v: Boolean) {
        prefs(c).edit().putBoolean("excludeStaleSensors", v).commit()
    }

    fun isExcludeStaleSensors(c: Context): Boolean =
        prefs(c).getBoolean("excludeStaleSensors", true)

    @SuppressLint("ApplySharedPref")
    fun setUpdateIntervalMinutes(c: Context, minutes: Int) {
        val safe = if (minutes in listOf(0, 15, 30, 60)) minutes else 15
        prefs(c).edit().putInt("updateIntervalMinutes", safe).commit()
    }

    fun updateIntervalMinutes(c: Context): Int {
        val v = prefs(c).getInt("updateIntervalMinutes", 15)
        return if (v in listOf(0, 15, 30, 60)) v else 15
    }

    // --- Threshold Alerts ---
    @SuppressLint("ApplySharedPref")
    fun setAlertsEnabled(c: Context, v: Boolean) {
        prefs(c).edit().putBoolean("alertsEnabled", v).commit()
    }

    fun isAlertsEnabled(c: Context): Boolean = prefs(c).getBoolean("alertsEnabled", false)

    @SuppressLint("ApplySharedPref")
    fun setAlertHeatEnabled(c: Context, v: Boolean) {
        prefs(c).edit().putBoolean("alertHeatEnabled", v).commit()
    }

    fun isAlertHeatEnabled(c: Context): Boolean = prefs(c).getBoolean("alertHeatEnabled", true)

    @SuppressLint("ApplySharedPref")
    fun setAlertHeatThresholdC(c: Context, tempC: Int) {
        prefs(c).edit().putInt("alertHeatThresholdC", tempC.coerceIn(20, 40)).commit()
    }

    fun alertHeatThresholdC(c: Context): Int =
        prefs(c).getInt("alertHeatThresholdC", 30).coerceIn(20, 40)

    @SuppressLint("ApplySharedPref")
    fun setAlertFrostEnabled(c: Context, v: Boolean) {
        prefs(c).edit().putBoolean("alertFrostEnabled", v).commit()
    }

    fun isAlertFrostEnabled(c: Context): Boolean = prefs(c).getBoolean("alertFrostEnabled", true)

    @SuppressLint("ApplySharedPref")
    fun setAlertFrostThresholdC(c: Context, tempC: Int) {
        prefs(c).edit().putInt("alertFrostThresholdC", tempC.coerceIn(-15, 5)).commit()
    }

    fun alertFrostThresholdC(c: Context): Int =
        prefs(c).getInt("alertFrostThresholdC", 0).coerceIn(-15, 5)

    @SuppressLint("ApplySharedPref")
    fun setAlertGustEnabled(c: Context, v: Boolean) {
        prefs(c).edit().putBoolean("alertGustEnabled", v).commit()
    }

    fun isAlertGustEnabled(c: Context): Boolean = prefs(c).getBoolean("alertGustEnabled", true)

    @SuppressLint("ApplySharedPref")
    fun setAlertGustThresholdMs(c: Context, ms: Int) {
        prefs(c).edit().putInt("alertGustThresholdMs", ms.coerceIn(8, 30)).commit()
    }

    fun alertGustThresholdMs(c: Context): Int =
        prefs(c).getInt("alertGustThresholdMs", 15).coerceIn(8, 30)

    fun isExtraAlertEnabled(c: Context, alert: ExtraAlert): Boolean =
        prefs(c).getBoolean("alert_${alert.key}_enabled", false)

    @SuppressLint("ApplySharedPref")
    fun setExtraAlertEnabled(c: Context, alert: ExtraAlert, v: Boolean) {
        prefs(c).edit().putBoolean("alert_${alert.key}_enabled", v).commit()
    }

    fun extraAlertValue(c: Context, alert: ExtraAlert): Int =
        prefs(c).getInt("alert_${alert.key}_value", alert.defaultValue).coerceIn(alert.min, alert.max)

    @SuppressLint("ApplySharedPref")
    fun setExtraAlertValue(c: Context, alert: ExtraAlert, v: Int) {
        prefs(c).edit().putInt("alert_${alert.key}_value", v.coerceIn(alert.min, alert.max)).commit()
    }

    fun isInAppDwdAlertsEnabled(c: Context): Boolean =
        prefs(c).getBoolean("inAppDwdAlertsEnabled", true)

    @SuppressLint("ApplySharedPref")
    fun setInAppDwdAlertsEnabled(c: Context, enabled: Boolean) {
        prefs(c).edit().putBoolean("inAppDwdAlertsEnabled", enabled).commit()
    }

    fun dismissedDwdAlertIds(c: Context): Set<String> =
        prefs(c).getStringSet("dismissedDwdAlertIds", emptySet())?.toSet() ?: emptySet()

    @SuppressLint("ApplySharedPref")
    fun dismissDwdAlert(c: Context, alertId: String) {
        if (alertId.isBlank()) return
        val updated = dismissedDwdAlertIds(c) + alertId
        prefs(c).edit().putStringSet("dismissedDwdAlertIds", updated).commit()
    }

    @SuppressLint("ApplySharedPref")
    fun clearDismissedDwdAlerts(c: Context) {
        prefs(c).edit().remove("dismissedDwdAlertIds").commit()
    }

    val DEFAULT_REMOVED_SOURCES: Set<String> = setOf("RWTH", "EDKA", "COMMUNITY", "MANNHEIM")

    fun removedSources(c: Context): Set<String> {
        val p = prefs(c)
        if (!p.contains("removedSources")) return DEFAULT_REMOVED_SOURCES
        return p.getStringSet("removedSources", DEFAULT_REMOVED_SOURCES)?.toSet() ?: DEFAULT_REMOVED_SOURCES
    }

    @SuppressLint("ApplySharedPref")
    fun saveRemovedSources(c: Context, sources: Set<String>) {
        prefs(c).edit().putStringSet("removedSources", sources).commit()
    }

    fun overviewUseManualPin(c: Context): Boolean = prefs(c).getBoolean("overviewUseManualPin", false)

    @SuppressLint("ApplySharedPref")
    fun setOverviewUseManualPin(c: Context, v: Boolean) {
        prefs(c).edit().putBoolean("overviewUseManualPin", v).commit()
    }

    fun ignoredStationNames(c: Context): Set<String> =
        prefs(c).getStringSet("ignoredStations", emptySet())?.toSet() ?: emptySet()

    fun ignoredMetricKeys(c: Context): Set<String> =
        prefs(c).getStringSet("ignoredMetrics", emptySet())?.toSet() ?: emptySet()

    @SuppressLint("ApplySharedPref")
    fun saveIgnores(c: Context, stations: Set<String>, metricKeys: Set<String>) {
        prefs(c).edit()
            .putStringSet("ignoredStations", stations)
            .putStringSet("ignoredMetrics", metricKeys)
            .commit()
    }

    fun lastAlertTimeMs(c: Context, key: String): Long =
        prefs(c).getLong("last_alert_$key", 0L)

    @SuppressLint("ApplySharedPref")
    fun setLastAlertTimeMs(c: Context, key: String, timeMs: Long) {
        prefs(c).edit().putLong("last_alert_$key", timeMs).commit()
    }

    // --- First-launch Widget Pin Prompt ---
    fun hasShownWidgetPinPrompt(c: Context): Boolean =
        prefs(c).getBoolean("hasShownWidgetPinPrompt", false)

    @SuppressLint("ApplySharedPref")
    fun setHasShownWidgetPinPrompt(c: Context, shown: Boolean) {
        prefs(c).edit().putBoolean("hasShownWidgetPinPrompt", shown).commit()
    }

    fun isWidgetPinPromptDismissedForever(c: Context): Boolean =
        prefs(c).getBoolean("widgetPinPromptDontAskAgain", false)

    @SuppressLint("ApplySharedPref")
    fun setWidgetPinPromptDismissedForever(c: Context, dismissed: Boolean) {
        prefs(c).edit().putBoolean("widgetPinPromptDontAskAgain", dismissed).commit()
    }

    fun hasShownBackgroundLocationPrompt(c: Context): Boolean =
        prefs(c).getBoolean("hasShownBackgroundLocationPrompt", false)

    @SuppressLint("ApplySharedPref")
    fun setHasShownBackgroundLocationPrompt(c: Context, shown: Boolean) {
        prefs(c).edit().putBoolean("hasShownBackgroundLocationPrompt", shown).commit()
    }

    // --- Map Color Scale & Relative Gradient Overlay ---
    fun isMapRelativeScale(c: Context): Boolean =
        prefs(c).getBoolean("mapRelativeScale", true)

    @SuppressLint("ApplySharedPref")
    fun setMapRelativeScale(c: Context, relative: Boolean) {
        prefs(c).edit().putBoolean("mapRelativeScale", relative).commit()
    }

    fun isMapGradientOverlayEnabled(c: Context): Boolean =
        prefs(c).getBoolean("mapGradientOverlayEnabled", true)

    @SuppressLint("ApplySharedPref")
    fun setMapGradientOverlayEnabled(c: Context, enabled: Boolean) {
        prefs(c).edit().putBoolean("mapGradientOverlayEnabled", enabled).commit()
    }

    fun mapThemeMode(c: Context): MapThemeMode {
        val p = prefs(c)
        val saved = p.getString("mapThemeMode", null)
        if (saved != null) {
            return MapThemeMode.entries.firstOrNull { it.key == saved } ?: MapThemeMode.LIGHT
        }
        return if (p.getBoolean("darkMapEnabled", false)) MapThemeMode.DARK else MapThemeMode.LIGHT
    }

    @SuppressLint("ApplySharedPref")
    fun setMapThemeMode(c: Context, mode: MapThemeMode) {
        prefs(c).edit()
            .putString("mapThemeMode", mode.key)
            .putBoolean("darkMapEnabled", mode == MapThemeMode.DARK)
            .commit()
    }

    fun isDarkMapEnabled(c: Context): Boolean =
        mapThemeMode(c) == MapThemeMode.DARK

    @SuppressLint("ApplySharedPref")
    fun setDarkMapEnabled(c: Context, enabled: Boolean) {
        setMapThemeMode(c, if (enabled) MapThemeMode.DARK else MapThemeMode.LIGHT)
    }

    fun mapMarkerTextMode(c: Context): MapMarkerTextMode {
        val saved = prefs(c).getString("mapMarkerTextMode", MapMarkerTextMode.AUTO.key)
        return MapMarkerTextMode.entries.firstOrNull { it.key == saved } ?: MapMarkerTextMode.AUTO
    }

    @SuppressLint("ApplySharedPref")
    fun setMapMarkerTextMode(c: Context, mode: MapMarkerTextMode) {
        prefs(c).edit().putString("mapMarkerTextMode", mode.key).commit()
    }

    fun mapBaseLayer(c: Context): MapBaseLayer {
        val saved = prefs(c).getString("mapBaseLayer", MapBaseLayer.OSM.key)
        return MapBaseLayer.entries.firstOrNull { it.key == saved } ?: MapBaseLayer.OSM
    }

    @SuppressLint("ApplySharedPref")
    fun setMapBaseLayer(c: Context, layer: MapBaseLayer) {
        prefs(c).edit().putString("mapBaseLayer", layer.key).commit()
    }

    fun isMapTreeOverlayEnabled(c: Context): Boolean =
        prefs(c).getBoolean("mapTreeOverlay", false)

    @SuppressLint("ApplySharedPref")
    fun setMapTreeOverlayEnabled(c: Context, enabled: Boolean) {
        prefs(c).edit().putBoolean("mapTreeOverlay", enabled).commit()
    }

    fun isMapDistrictOverlayEnabled(c: Context): Boolean =
        prefs(c).getBoolean("mapDistrictOverlay", false)

    @SuppressLint("ApplySharedPref")
    fun setMapDistrictOverlayEnabled(c: Context, enabled: Boolean) {
        prefs(c).edit().putBoolean("mapDistrictOverlay", enabled).commit()
    }

    fun isMapAirQualityEnabled(c: Context): Boolean =
        prefs(c).getBoolean("mapAirQualityEnabled", false)

    @SuppressLint("ApplySharedPref")
    fun setMapAirQualityEnabled(c: Context, enabled: Boolean) {
        prefs(c).edit().putBoolean("mapAirQualityEnabled", enabled).commit()
    }

    fun isMapPassiveNo2Enabled(c: Context): Boolean =
        prefs(c).getBoolean("mapPassiveNo2Enabled", false)

    @SuppressLint("ApplySharedPref")
    fun setMapPassiveNo2Enabled(c: Context, enabled: Boolean) {
        prefs(c).edit().putBoolean("mapPassiveNo2Enabled", enabled).commit()
    }

    fun isMapKlimanetzEnabled(c: Context): Boolean =
        prefs(c).getBoolean("mapKlimanetzEnabled", true)

    @SuppressLint("ApplySharedPref")
    fun setMapKlimanetzEnabled(c: Context, enabled: Boolean) {
        prefs(c).edit().putBoolean("mapKlimanetzEnabled", enabled).commit()
    }

    fun isMapLocationMarkersEnabled(c: Context): Boolean =
        prefs(c).getBoolean("mapLocationMarkersEnabled", true)

    @SuppressLint("ApplySharedPref")
    fun setMapLocationMarkersEnabled(c: Context, enabled: Boolean) {
        prefs(c).edit().putBoolean("mapLocationMarkersEnabled", enabled).commit()
    }

    fun isMapRwthPhysikEnabled(c: Context): Boolean =
        prefs(c).getBoolean("mapRwthPhysikEnabled", true)

    @SuppressLint("ApplySharedPref")
    fun setMapRwthPhysikEnabled(c: Context, enabled: Boolean) {
        prefs(c).edit().putBoolean("mapRwthPhysikEnabled", enabled).commit()
    }

    fun isMapDwdEnabled(c: Context): Boolean =
        prefs(c).getBoolean("mapDwdEnabled", false)

    @SuppressLint("ApplySharedPref")
    fun setMapDwdEnabled(c: Context, enabled: Boolean) {
        prefs(c).edit().putBoolean("mapDwdEnabled", enabled).commit()
    }

    fun isMapEdkaEnabled(c: Context): Boolean =
        prefs(c).getBoolean("mapEdkaEnabled", true)

    @SuppressLint("ApplySharedPref")
    fun setMapEdkaEnabled(c: Context, enabled: Boolean) {
        prefs(c).edit().putBoolean("mapEdkaEnabled", enabled).commit()
    }

    fun isMapCommunityEnabled(c: Context): Boolean =
        prefs(c).getBoolean("mapCommunityEnabled", true)

    @SuppressLint("ApplySharedPref")
    fun setMapCommunityEnabled(c: Context, enabled: Boolean) {
        prefs(c).edit().putBoolean("mapCommunityEnabled", enabled).commit()
    }

    fun isMapMannheimEnabled(c: Context): Boolean =
        prefs(c).getBoolean("mapMannheimEnabled", true)

    @SuppressLint("ApplySharedPref")
    fun setMapMannheimEnabled(c: Context, enabled: Boolean) {
        prefs(c).edit().putBoolean("mapMannheimEnabled", enabled).commit()
    }

    fun missingMetricDisplayMode(c: Context): MissingMetricDisplayMode {
        val raw = prefs(c).getString("missingMetricDisplayMode", MissingMetricDisplayMode.HIDE.key)
        return MissingMetricDisplayMode.entries.firstOrNull { it.key == raw } ?: MissingMetricDisplayMode.HIDE
    }

    @SuppressLint("ApplySharedPref")
    fun setMissingMetricDisplayMode(c: Context, mode: MissingMetricDisplayMode) {
        prefs(c).edit().putString("missingMetricDisplayMode", mode.key).commit()
    }

    // --- Switchable Launcher App Icon ---
    private const val APP_NAMESPACE = "de.paulrennecke.klimaaachen"

    fun appIconStyle(c: Context): AppIconStyle {
        val pm = c.packageManager
        val expressiveState = pm.getComponentEnabledSetting(
            ComponentName(c.packageName, "$APP_NAMESPACE.${AppIconStyle.EXPRESSIVE.aliasName}")
        )
        if (expressiveState == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
            return AppIconStyle.EXPRESSIVE
        }
        val classicState = pm.getComponentEnabledSetting(
            ComponentName(c.packageName, "$APP_NAMESPACE.${AppIconStyle.CLASSIC.aliasName}")
        )
        if (classicState == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
            return AppIconStyle.CLASSIC
        }
        val saved = prefs(c).getString("appIconStyle", AppIconStyle.CLASSIC.key)
        return AppIconStyle.entries.firstOrNull { it.key == saved } ?: AppIconStyle.CLASSIC
    }

    @SuppressLint("ApplySharedPref")
    fun setAppIconStyle(c: Context, style: AppIconStyle) {
        prefs(c).edit().putString("appIconStyle", style.key).commit()
        val pm = c.packageManager
        val enableTarget = ComponentName(c.packageName, "$APP_NAMESPACE.${style.aliasName}")
        pm.setComponentEnabledSetting(
            enableTarget,
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP
        )
        AppIconStyle.entries.filter { it != style }.forEach { other ->
            val disableTarget = ComponentName(c.packageName, "$APP_NAMESPACE.${other.aliasName}")
            pm.setComponentEnabledSetting(
                disableTarget,
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP
            )
        }
    }

    // --- In-App Updater ---
    fun isIncludePreReleases(c: Context): Boolean =
        prefs(c).getBoolean("includePreReleases", false)

    @SuppressLint("ApplySharedPref")
    fun setIncludePreReleases(c: Context, include: Boolean) {
        prefs(c).edit().putBoolean("includePreReleases", include).commit()
    }

    // --- Per-Widget Instance Configuration (falls back to global defaults) ---
    private fun wKey(appWidgetId: Int, key: String) = "w_${appWidgetId}_$key"

    fun hasWidgetCustomConfig(c: Context, appWidgetId: Int): Boolean {
        val p = prefs(c)
        return p.contains(wKey(appWidgetId, "stationCount")) ||
            p.contains(wKey(appWidgetId, "showAverage")) ||
            p.contains(wKey(appWidgetId, "showPinned")) ||
            p.contains(wKey(appWidgetId, "metrics")) ||
            p.contains(wKey(appWidgetId, "overflowMode")) ||
            p.contains(wKey(appWidgetId, "textScalePercent")) ||
            p.contains(wKey(appWidgetId, "bgOpacityPercent")) ||
            p.contains(wKey(appWidgetId, "showTrend")) ||
            p.contains(wKey(appWidgetId, "useFallback")) ||
            (p.contains(wKey(appWidgetId, "fb_lat")) && p.contains(wKey(appWidgetId, "fb_lon")))
    }

    fun widgetManualLocation(c: Context, appWidgetId: Int?): Pair<Double, Double>? {
        if (appWidgetId == null) return null
        val p = prefs(c)
        val lat = p.getString(wKey(appWidgetId, "fb_lat"), null)?.toDoubleOrNull() ?: return null
        val lon = p.getString(wKey(appWidgetId, "fb_lon"), null)?.toDoubleOrNull() ?: return null
        return lat to lon
    }

    fun widgetManualLocationOrDefault(c: Context, appWidgetId: Int?): Pair<Double, Double> =
        widgetManualLocation(c, appWidgetId) ?: manualLocationOrDefault(c)

    @SuppressLint("ApplySharedPref")
    fun saveWidgetManualLocation(c: Context, appWidgetId: Int, lat: Double, lon: Double) {
        prefs(c).edit()
            .putString(wKey(appWidgetId, "fb_lat"), lat.toString())
            .putString(wKey(appWidgetId, "fb_lon"), lon.toString())
            .commit()
    }

    @SuppressLint("ApplySharedPref")
    fun clearWidgetManualLocation(c: Context, appWidgetId: Int) {
        prefs(c).edit()
            .remove(wKey(appWidgetId, "fb_lat"))
            .remove(wKey(appWidgetId, "fb_lon"))
            .commit()
    }

    fun widgetUseFallback(c: Context, appWidgetId: Int?): Boolean {
        if (appWidgetId == null) return isUseFallback(c)
        val p = prefs(c)
        val k = wKey(appWidgetId, "useFallback")
        return if (p.contains(k)) p.getBoolean(k, false) else isUseFallback(c)
    }

    @SuppressLint("ApplySharedPref")
    fun setWidgetUseFallback(c: Context, appWidgetId: Int?, v: Boolean) {
        if (appWidgetId == null) {
            setUseFallback(c, v)
        } else {
            prefs(c).edit().putBoolean(wKey(appWidgetId, "useFallback"), v).commit()
        }
    }

    fun widgetConfig(c: Context, appWidgetId: Int?): WidgetInstanceConfig {
        val p = prefs(c)
        if (appWidgetId == null) {
            return WidgetInstanceConfig(
                useFallback = isUseFallback(c),
                stationCount = nearestStationCount(c),
                showAverage = isWidgetShowAverage(c),
                showPinned = isWidgetShowPinned(c),
                metrics = widgetMetrics(c),
                overflowMode = widgetOverflowMode(c),
                textScalePercent = widgetTextScalePercent(c),
                bgOpacityPercent = widgetBgOpacityPercent(c),
                showTrend = isWidgetShowTrend(c)
            )
        }
        val metricsRaw = p.getStringSet(wKey(appWidgetId, "metrics"), null)
        val metrics = if (metricsRaw != null) {
            WidgetMetric.entries.filter { it.key in metricsRaw }.toSet().ifEmpty { setOf(WidgetMetric.TEMPERATURE) }
        } else {
            widgetMetrics(c)
        }
        val overflowRaw = p.getString(wKey(appWidgetId, "overflowMode"), null)
        val customLoc = widgetManualLocation(c, appWidgetId)
        return WidgetInstanceConfig(
            useFallback = widgetUseFallback(c, appWidgetId),
            stationCount = if (p.contains(wKey(appWidgetId, "stationCount"))) {
                p.getInt(wKey(appWidgetId, "stationCount"), nearestStationCount(c)).coerceIn(1, 5)
            } else nearestStationCount(c),
            showAverage = if (p.contains(wKey(appWidgetId, "showAverage"))) {
                p.getBoolean(wKey(appWidgetId, "showAverage"), isWidgetShowAverage(c))
            } else isWidgetShowAverage(c),
            showPinned = if (p.contains(wKey(appWidgetId, "showPinned"))) {
                p.getBoolean(wKey(appWidgetId, "showPinned"), isWidgetShowPinned(c))
            } else isWidgetShowPinned(c),
            metrics = metrics,
            overflowMode = if (overflowRaw != null) WidgetOverflowMode.fromKey(overflowRaw) else widgetOverflowMode(c),
            textScalePercent = if (p.contains(wKey(appWidgetId, "textScalePercent"))) {
                p.getInt(wKey(appWidgetId, "textScalePercent"), widgetTextScalePercent(c)).coerceIn(70, 140)
            } else widgetTextScalePercent(c),
            bgOpacityPercent = if (p.contains(wKey(appWidgetId, "bgOpacityPercent"))) {
                p.getInt(wKey(appWidgetId, "bgOpacityPercent"), widgetBgOpacityPercent(c)).coerceIn(0, 100)
            } else widgetBgOpacityPercent(c),
            showTrend = if (p.contains(wKey(appWidgetId, "showTrend"))) {
                p.getBoolean(wKey(appWidgetId, "showTrend"), isWidgetShowTrend(c))
            } else isWidgetShowTrend(c),
            manualLat = customLoc?.first,
            manualLon = customLoc?.second
        )
    }

    @SuppressLint("ApplySharedPref")
    fun saveWidgetInstanceConfig(c: Context, appWidgetId: Int, cfg: WidgetInstanceConfig) {
        val safeMetrics = cfg.metrics.ifEmpty { setOf(WidgetMetric.TEMPERATURE) }
        val editor = prefs(c).edit()
            .putBoolean(wKey(appWidgetId, "useFallback"), cfg.useFallback)
            .putInt(wKey(appWidgetId, "stationCount"), cfg.stationCount.coerceIn(1, 5))
            .putBoolean(wKey(appWidgetId, "showAverage"), cfg.showAverage)
            .putBoolean(wKey(appWidgetId, "showPinned"), cfg.showPinned)
            .putStringSet(wKey(appWidgetId, "metrics"), safeMetrics.map { it.key }.toSet())
            .putString(wKey(appWidgetId, "overflowMode"), cfg.overflowMode.key)
            .putInt(wKey(appWidgetId, "textScalePercent"), cfg.textScalePercent.coerceIn(70, 140))
            .putInt(wKey(appWidgetId, "bgOpacityPercent"), cfg.bgOpacityPercent.coerceIn(0, 100))
            .putBoolean(wKey(appWidgetId, "showTrend"), cfg.showTrend)
        if (cfg.manualLat != null && cfg.manualLon != null) {
            editor.putString(wKey(appWidgetId, "fb_lat"), cfg.manualLat.toString())
                .putString(wKey(appWidgetId, "fb_lon"), cfg.manualLon.toString())
        } else {
            editor.remove(wKey(appWidgetId, "fb_lat"))
                .remove(wKey(appWidgetId, "fb_lon"))
        }
        editor.commit()
    }

    @SuppressLint("ApplySharedPref")
    fun clearWidgetInstanceConfig(c: Context, appWidgetId: Int) {
        prefs(c).edit()
            .remove(wKey(appWidgetId, "useFallback"))
            .remove(wKey(appWidgetId, "stationCount"))
            .remove(wKey(appWidgetId, "showAverage"))
            .remove(wKey(appWidgetId, "showPinned"))
            .remove(wKey(appWidgetId, "metrics"))
            .remove(wKey(appWidgetId, "overflowMode"))
            .remove(wKey(appWidgetId, "textScalePercent"))
            .remove(wKey(appWidgetId, "bgOpacityPercent"))
            .remove(wKey(appWidgetId, "showTrend"))
            .remove(wKey(appWidgetId, "fb_lat"))
            .remove(wKey(appWidgetId, "fb_lon"))
            .commit()
    }

    @SuppressLint("ApplySharedPref")
    fun resetSettingsToDefault(c: Context) {
        prefs(c).edit()
            .remove("autoFallbackNoGps")
            .remove("autoFallbackOutsideAachen")
            .remove("maxStationDistanceKm")
            .remove("nearestStationCount")
            .remove("overviewStationCount")
            .remove("widgetShowAverage")
            .remove("widgetShowPinned")
            .remove("widgetMetrics")
            .remove("widgetOverflowMode")
            .remove("widgetTextScalePercent")
            .remove("widgetBgOpacityPercent")
            .remove("widgetShowTrend")
            .remove("excludeStaleSensors")
            .remove("updateIntervalMinutes")
            .remove("alertsEnabled")
            .remove("alertHeatEnabled")
            .remove("alertHeatThresholdC")
            .remove("alertFrostEnabled")
            .remove("alertFrostThresholdC")
            .remove("alertGustEnabled")
            .remove("alertGustThresholdMs")
            .remove("inAppDwdAlertsEnabled")
            .remove("dismissedDwdAlertIds")
            .remove("ignoredStations")
            .remove("ignoredMetrics")
            .remove("removedSources")
            .remove("overviewUseManualPin")
            .apply { ExtraAlert.entries.forEach { remove("alert_${it.key}_enabled").remove("alert_${it.key}_value") } }
            .remove("mapRelativeScale")
            .remove("mapGradientOverlayEnabled")
            .remove("darkMapEnabled")
            .remove("mapThemeMode")
            .remove("mapMarkerTextMode")
            .remove("mapBaseLayer")
            .remove("mapKlimanetzEnabled")
            .remove("mapAirQualityEnabled")
            .remove("mapPassiveNo2Enabled")
            .remove("mapDwdEnabled")
            .remove("mapRwthPhysikEnabled")
            .remove("mapEdkaEnabled")
            .remove("mapCommunityEnabled")
            .remove("mapMannheimEnabled")
            .remove("mapTreeOverlay")
            .remove("mapDistrictOverlay")
            .remove("mapRadarEnabled")
            .remove("mapLocationMarkersEnabled")
            .remove("missingMetricDisplayMode")
            .remove("widgetPinPromptDontAskAgain")
            .commit()
    }

    @SuppressLint("ApplySharedPref")
    fun saveFallbackLocation(c: Context, lat: Double, lon: Double) {
        prefs(c).edit()
            .putString("fb_lat", lat.toString())
            .putString("fb_lon", lon.toString())
            .commit()
    }

    fun fallbackLocation(c: Context): Pair<Double, Double>? {
        val lat = prefs(c).getString("fb_lat", null)?.toDoubleOrNull() ?: return null
        val lon = prefs(c).getString("fb_lon", null)?.toDoubleOrNull() ?: return null
        return lat to lon
    }

    fun manualLocationOrDefault(c: Context): Pair<Double, Double> =
        fallbackLocation(c) ?: DEFAULT_LOCATION

    @SuppressLint("ApplySharedPref")
    fun saveGpsLocation(c: Context, lat: Double, lon: Double) {
        prefs(c).edit()
            .putString("gps_lat", lat.toString())
            .putString("gps_lon", lon.toString())
            .commit()
    }

    fun gpsLocation(c: Context): Pair<Double, Double>? {
        val lat = prefs(c).getString("gps_lat", null)?.toDoubleOrNull() ?: return null
        val lon = prefs(c).getString("gps_lon", null)?.toDoubleOrNull() ?: return null
        return lat to lon
    }

    @SuppressLint("ApplySharedPref")
    fun setPinned(c: Context, stationName: String, pinned: Boolean) {
        val current = pinnedStations(c).toMutableSet()
        if (pinned) current.add(stationName) else current.remove(stationName)
        prefs(c).edit().putStringSet("pinned", current).commit()
    }

    fun pinnedStations(c: Context): Set<String> =
        prefs(c).getStringSet("pinned", emptySet())?.toSet() ?: emptySet()

    private fun encodeSensors(sensors: List<Sensor>): String {
        val arr = JSONArray()
        sensors.forEach { s ->
            arr.put(
                JSONObject()
                    .put("n", s.name).put("d", s.distanceKm)
                    .put("lat", s.lat).put("lon", s.lon)
                    .put("t", s.temperature)
                    .put("tmin", s.tempMin).put("tmax", s.tempMax)
                    .put("h", s.humidity).put("p", s.pressure)
                    .put("w", s.windSpeed).put("wdesc", s.windSpeedDesc)
                    .put("wmin", s.windSpeedMin).put("wstd", s.windSpeedStdDev)
                    .put("g", s.gust).put("gdesc", s.gustDesc).put("g3s", s.windGust3s)
                    .put("wd", s.windDir).put("wddeg", s.windDirDeg)
                    .put("wdmin", s.windDirMin).put("wdmax", s.windDirMax)
                    .put("wdg", s.windDirGust).put("wdstd", s.windDirStdDev)
                    .put("sr", s.solarRadiation)
                    .put("oh", s.observedAtHelix).put("ow", s.observedAtWind)
                    .put("pinned", s.isPinned)
            )
        }
        return arr.toString()
    }

    private fun decodeSensors(raw: String): List<Sensor> {
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map {
                val o = arr.getJSONObject(it)
                fun dbl(k: String) = if (!o.has(k) || o.isNull(k)) null else o.getDouble(k)
                Sensor(
                    name = o.getString("n"),
                    distanceKm = o.getDouble("d"),
                    lat = o.optDouble("lat", 0.0),
                    lon = o.optDouble("lon", 0.0),
                    temperature = dbl("t"),
                    tempMin = dbl("tmin"),
                    tempMax = dbl("tmax"),
                    humidity = dbl("h"),
                    pressure = dbl("p"),
                    windSpeed = dbl("w"),
                    windSpeedDesc = o.optString("wdesc", ""),
                    windSpeedMin = dbl("wmin"),
                    windSpeedStdDev = dbl("wstd"),
                    gust = dbl("g"),
                    gustDesc = o.optString("gdesc", ""),
                    windGust3s = dbl("g3s"),
                    windDir = o.optString("wd", ""),
                    windDirDeg = dbl("wddeg"),
                    windDirMin = dbl("wdmin"),
                    windDirMax = dbl("wdmax"),
                    windDirGust = dbl("wdg"),
                    windDirStdDev = dbl("wdstd"),
                    solarRadiation = dbl("sr"),
                    observedAtHelix = o.optString("oh", ""),
                    observedAtWind = o.optString("ow", ""),
                    isPinned = o.optBoolean("pinned", false)
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    @SuppressLint("ApplySharedPref")
    fun saveAllStations(c: Context, sensors: List<Sensor>) {
        val now = System.currentTimeMillis()
        val p = prefs(c)
        val prevBaseTime = p.getLong("trend_base_time", 0L)
        val latestTime = p.getLong("trend_latest_time", 0L)
        val latestJson = p.getString("trend_latest_temps", null)

        val currentTempsObj = JSONObject()
        sensors.forEach { s ->
            s.temperature?.let { currentTempsObj.put(s.name, it) }
        }
        val currentJson = currentTempsObj.toString()

        val editor = p.edit()
            .putString("all_sensors", encodeSensors(sensors))
            .putLong("updated", now)
            .remove("error")

        // Maintain a baseline snapshot ~45..180 minutes old for meaningful temperature trend arrows
        if (prevBaseTime == 0L) {
            if (latestJson != null && latestTime > 0L) {
                editor.putString("trend_base_temps", latestJson).putLong("trend_base_time", latestTime)
            } else {
                editor.putString("trend_base_temps", currentJson).putLong("trend_base_time", now)
            }
        } else if ((now - prevBaseTime) >= 45L * 60L * 1000L && latestJson != null && latestTime > prevBaseTime) {
            editor.putString("trend_base_temps", latestJson).putLong("trend_base_time", latestTime)
        }
        editor.putString("trend_latest_temps", currentJson).putLong("trend_latest_time", now)
        editor.commit()
    }

    fun temperatureTrends(c: Context, sensors: List<Sensor>): Map<String, Int> {
        val p = prefs(c)
        val baseTime = p.getLong("trend_base_time", 0L)
        val baseRaw = p.getString("trend_base_temps", null) ?: return emptyMap()
        val now = System.currentTimeMillis()
        // Only compute trend if snapshot isn't older than 6 hours
        if (baseTime == 0L || (now - baseTime) > 6L * 60L * 60L * 1000L) return emptyMap()
        return try {
            val baseObj = JSONObject(baseRaw)
            buildMap {
                sensors.forEach { s ->
                    val cur = s.temperature ?: return@forEach
                    if (baseObj.has(s.name) && !baseObj.isNull(s.name)) {
                        val old = baseObj.getDouble(s.name)
                        val diff = cur - old
                        val dir = when {
                            diff >= 0.4 -> 1
                            diff <= -0.4 -> -1
                            else -> 0
                        }
                        put(s.name, dir)
                    }
                }
            }
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun allStations(c: Context): List<Sensor> {
        val raw = prefs(c).getString("all_sensors", null)
        return raw?.let { decodeSensors(it) } ?: sensors(c)
    }

    @SuppressLint("ApplySharedPref")
    fun saveNrwClimateSensors(c: Context, sensors: List<Sensor>) {
        prefs(c).edit()
            .putString("nrw_climate_sensors", encodeSensors(sensors))
            .commit()
    }

    fun nrwClimateSensors(c: Context): List<Sensor> {
        val raw = prefs(c).getString("nrw_climate_sensors", null) ?: return emptyList()
        return decodeSensors(raw)
    }

    @SuppressLint("ApplySharedPref")
    fun saveRwthPhysikStation(c: Context, st: RwthPhysikStation) {
        val obj = JSONObject()
            .put("obsTxt", st.observedAtText)
            .put("obsIso", st.observedAtIsoUtc)
            .put("temp", st.temperature ?: JSONObject.NULL)
            .put("hum", st.humidity ?: JSONObject.NULL)
            .put("pLoc", st.pressureLocal ?: JSONObject.NULL)
            .put("pSea", st.pressureSeaLevel ?: JSONObject.NULL)
            .put("wind", st.windSpeed ?: JSONObject.NULL)
            .put("wDir", st.windDirDeg ?: JSONObject.NULL)
            .put("rain", st.rainCurrentMm ?: JSONObject.NULL)
            .put("rainInt", st.rainIntensityMmH ?: JSONObject.NULL)
        prefs(c).edit().putString("rwth_physik_station", obj.toString()).commit()
    }

    fun rwthPhysikStation(c: Context): RwthPhysikStation? {
        val raw = prefs(c).getString("rwth_physik_station", null) ?: return null
        return runCatching {
            val o = JSONObject(raw)
            fun dbl(k: String): Double? = if (o.isNull(k)) null else o.optDouble(k, Double.NaN).takeIf { !it.isNaN() }
            RwthPhysikStation(
                observedAtText = o.optString("obsTxt", ""),
                observedAtIsoUtc = o.optString("obsIso", ""),
                temperature = dbl("temp"),
                humidity = dbl("hum"),
                pressureLocal = dbl("pLoc"),
                pressureSeaLevel = dbl("pSea"),
                windSpeed = dbl("wind"),
                windDirDeg = dbl("wDir"),
                rainCurrentMm = dbl("rain"),
                rainIntensityMmH = dbl("rainInt")
            )
        }.getOrNull()
    }

    @SuppressLint("ApplySharedPref")
    fun saveDwdOrsbachStation(c: Context, st: DwdOrsbachStation) {
        val obj = JSONObject()
            .put("obsIso", st.observedAtIsoUtc)
            .put("temp", st.temperature ?: JSONObject.NULL)
            .put("dew", st.dewPoint ?: JSONObject.NULL)
            .put("hum", st.humidity ?: JSONObject.NULL)
            .put("pMsl", st.pressureMsl ?: JSONObject.NULL)
            .put("wind", st.windSpeed ?: JSONObject.NULL)
            .put("gust", st.windGust ?: JSONObject.NULL)
            .put("wDir", st.windDirDeg ?: JSONObject.NULL)
            .put("cloud", st.cloudCoverPct ?: JSONObject.NULL)
            .put("vis", st.visibilityM ?: JSONObject.NULL)
            .put("rain60", st.precipitation60Mm ?: JSONObject.NULL)
            .put("rain10", st.precipitation10Mm ?: JSONObject.NULL)
            .put("sun60", st.sunshine60Min ?: JSONObject.NULL)
            .put("solar", st.solarWm2 ?: JSONObject.NULL)
            .put("cond", st.condition ?: JSONObject.NULL)
        prefs(c).edit().putString("dwd_orsbach_station", obj.toString()).commit()
    }

    fun dwdOrsbachStation(c: Context): DwdOrsbachStation? {
        val raw = prefs(c).getString("dwd_orsbach_station", null) ?: return null
        return runCatching {
            val o = JSONObject(raw)
            fun dbl(k: String): Double? = if (o.isNull(k)) null else o.optDouble(k, Double.NaN).takeIf { !it.isNaN() }
            fun intOrNull(k: String): Int? = if (o.has(k) && !o.isNull(k)) o.optInt(k) else null
            DwdOrsbachStation(
                observedAtIsoUtc = o.optString("obsIso", ""),
                temperature = dbl("temp"),
                dewPoint = dbl("dew"),
                humidity = dbl("hum"),
                pressureMsl = dbl("pMsl"),
                windSpeed = dbl("wind"),
                windGust = dbl("gust"),
                windDirDeg = dbl("wDir"),
                cloudCoverPct = intOrNull("cloud"),
                visibilityM = intOrNull("vis"),
                precipitation60Mm = dbl("rain60"),
                precipitation10Mm = dbl("rain10"),
                sunshine60Min = intOrNull("sun60"),
                solarWm2 = dbl("solar"),
                condition = if (o.isNull("cond")) null else o.optString("cond", "").takeIf { it.isNotBlank() }
            )
        }.getOrNull()
    }

    @SuppressLint("ApplySharedPref")
    fun saveEdkaStation(c: Context, st: EdkaStation) {
        val obj = JSONObject()
            .put("obsIso", st.observedAtIsoUtc)
            .put("obsLoc", st.observedAtLocalText)
            .put("metar", st.metar)
            .put("temp", st.temperature ?: JSONObject.NULL)
            .put("dew", st.dewPoint ?: JSONObject.NULL)
            .put("hum", st.humidityEstimated ?: JSONObject.NULL)
            .put("qnh", st.qnhHpa ?: JSONObject.NULL)
            .put("wDir", st.windDirDeg ?: JSONObject.NULL)
            .put("wind", st.windSpeedMs ?: JSONObject.NULL)
            .put("wKt", st.windSpeedKt ?: JSONObject.NULL)
            .put("w2Dir", st.wind2MinDirDeg ?: JSONObject.NULL)
            .put("w2Kt", st.wind2MinKt ?: JSONObject.NULL)
            .put("w10Dir", st.wind10MinDirDeg ?: JSONObject.NULL)
            .put("w10Kt", st.wind10MinKt ?: JSONObject.NULL)
            .put("gust", st.gustMaxMs ?: JSONObject.NULL)
            .put("gKt", st.gustMaxKt ?: JSONObject.NULL)
            .put("cwKt", st.crosswindKt ?: JSONObject.NULL)
            .put("sr", st.sunriseUtc)
            .put("ss", st.sunsetUtc)
        prefs(c).edit().putString("edka_station", obj.toString()).commit()
    }

    fun edkaStation(c: Context): EdkaStation? {
        val raw = prefs(c).getString("edka_station", null) ?: return null
        return runCatching {
            val o = JSONObject(raw)
            fun dbl(k: String): Double? = if (o.isNull(k)) null else o.optDouble(k, Double.NaN).takeIf { !it.isNaN() }
            EdkaStation(
                observedAtIsoUtc = o.optString("obsIso", ""),
                observedAtLocalText = o.optString("obsLoc", ""),
                metar = o.optString("metar", ""),
                temperature = dbl("temp"),
                dewPoint = dbl("dew"),
                humidityEstimated = dbl("hum"),
                qnhHpa = dbl("qnh"),
                windDirDeg = dbl("wDir"),
                windSpeedMs = dbl("wind"),
                windSpeedKt = dbl("wKt"),
                wind2MinDirDeg = dbl("w2Dir"),
                wind2MinKt = dbl("w2Kt"),
                wind10MinDirDeg = dbl("w10Dir"),
                wind10MinKt = dbl("w10Kt"),
                gustMaxMs = dbl("gust"),
                gustMaxKt = dbl("gKt"),
                crosswindKt = dbl("cwKt"),
                sunriseUtc = o.optString("sr", ""),
                sunsetUtc = o.optString("ss", "")
            )
        }.getOrNull()
    }

    @SuppressLint("ApplySharedPref")
    fun saveRwthKlimageoStation(c: Context, st: RwthKlimageoStation) {
        val obj = JSONObject()
            .put("obsTxt", st.observedAtText)
            .put("obsIso", st.observedAtIsoUtc)
            .put("temp", st.temperature ?: JSONObject.NULL)
            .put("hum", st.humidity ?: JSONObject.NULL)
            .put("soil5", st.soilTemp5Cm ?: JSONObject.NULL)
            .put("soil50", st.soilTemp50Cm ?: JSONObject.NULL)
            .put("wind", st.windSpeed ?: JSONObject.NULL)
            .put("wDir", st.windDirDeg ?: JSONObject.NULL)
            .put("pLoc", st.pressureLocal ?: JSONObject.NULL)
            .put("pSea", st.pressureSeaLevel ?: JSONObject.NULL)
            .put("solar", st.solarRadiation ?: JSONObject.NULL)
            .put("radBal", st.radiationBalance ?: JSONObject.NULL)
        prefs(c).edit().putString("rwth_klimageo_${st.stationId.id}", obj.toString()).commit()
    }

    fun rwthKlimageoStation(c: Context, stationId: RwthKlimageoStationId): RwthKlimageoStation {
        val raw = prefs(c).getString("rwth_klimageo_${stationId.id}", null)
            ?: return RwthKlimageoStation(stationId = stationId)
        return runCatching {
            val o = JSONObject(raw)
            fun dbl(k: String): Double? = if (o.isNull(k)) null else o.optDouble(k, Double.NaN).takeIf { !it.isNaN() }
            RwthKlimageoStation(
                stationId = stationId,
                observedAtText = o.optString("obsTxt", ""),
                observedAtIsoUtc = o.optString("obsIso", ""),
                temperature = dbl("temp"),
                humidity = dbl("hum"),
                soilTemp5Cm = dbl("soil5"),
                soilTemp50Cm = dbl("soil50"),
                windSpeed = dbl("wind"),
                windDirDeg = dbl("wDir"),
                pressureLocal = dbl("pLoc"),
                pressureSeaLevel = dbl("pSea"),
                solarRadiation = dbl("solar"),
                radiationBalance = dbl("radBal")
            )
        }.getOrElse { RwthKlimageoStation(stationId = stationId) }
    }

    @SuppressLint("ApplySharedPref")
    fun saveAirQualityStations(c: Context, list: List<LanuvAirQualityStation>) {
        if (list.isEmpty()) return
        val arr = JSONArray()
        list.forEach { st ->
            val readingsObj = JSONObject()
            st.latestReadings.forEach { (metric, r) ->
                readingsObj.put(
                    metric.kmpKey.toString(),
                    JSONObject()
                        .put("raw", r.rawValue ?: JSONObject.NULL)
                        .put("disp", r.displayText)
                        .put("below", r.isBelowLimit)
                        .put("obs", r.observedAt)
                )
            }
            val histObj = JSONObject()
            st.hourlyHistory.forEach { (metric, pts) ->
                val pArr = JSONArray()
                pts.forEach { pt ->
                    pArr.put(
                        JSONObject()
                            .put("ts", pt.timestamp)
                            .put("lbl", pt.hourLabel)
                            .put("v", pt.value)
                    )
                }
                histObj.put(metric.kmpKey.toString(), pArr)
            }
            arr.put(
                JSONObject()
                    .put("key", st.key)
                    .put("code", st.code)
                    .put("name", st.name)
                    .put("cls", st.stationClass)
                    .put("addr", st.address)
                    .put("alt", st.altitudeM)
                    .put("lat", st.lat)
                    .put("lon", st.lon)
                    .put("passive", st.isPassiveSampler)
                    .put("lqi", st.lqi ?: JSONObject.NULL)
                    .put("lqiTxt", st.lqiText ?: JSONObject.NULL)
                    .put("lqiObs", st.lqiObservedAt ?: JSONObject.NULL)
                    .put("lqiKmp", st.lqiPrimaryComponentKey ?: JSONObject.NULL)
                    .put("period", st.latestPassivePeriod ?: JSONObject.NULL)
                    .put("rain24", st.rain24hSum ?: JSONObject.NULL)
                    .put("readings", readingsObj)
                    .put("hist", histObj)
            )
        }
        prefs(c).edit().putString("lanuv_aq_stations", arr.toString()).commit()
    }

    fun airQualityStations(c: Context): List<LanuvAirQualityStation> {
        val raw = prefs(c).getString("lanuv_aq_stations", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val readingsMap = LinkedHashMap<LanuvMetricType, LanuvReading>()
                    o.optJSONObject("readings")?.let { rObj ->
                        val keys = rObj.keys()
                        while (keys.hasNext()) {
                            val k = keys.next()
                            val metric = k.toIntOrNull()?.let { LanuvMetricType.fromKey(it) } ?: continue
                            val ro = rObj.optJSONObject(k) ?: continue
                            val rv = if (ro.isNull("raw")) null else ro.optDouble("raw", Double.NaN).takeIf { !it.isNaN() }
                            readingsMap[metric] = LanuvReading(
                                metric = metric,
                                rawValue = rv,
                                displayText = ro.optString("disp", ""),
                                isBelowLimit = ro.optBoolean("below", false),
                                observedAt = ro.optString("obs", "")
                            )
                        }
                    }
                    val histMap = LinkedHashMap<LanuvMetricType, List<LanuvHourlyPoint>>()
                    o.optJSONObject("hist")?.let { hObj ->
                        val keys = hObj.keys()
                        while (keys.hasNext()) {
                            val k = keys.next()
                            val metric = k.toIntOrNull()?.let { LanuvMetricType.fromKey(it) } ?: continue
                            val pArr = hObj.optJSONArray(k) ?: continue
                            val pts = buildList {
                                for (j in 0 until pArr.length()) {
                                    val po = pArr.optJSONObject(j) ?: continue
                                    val v = po.optDouble("v", Double.NaN)
                                    if (!v.isNaN()) {
                                        add(LanuvHourlyPoint(po.optString("ts", ""), po.optString("lbl", ""), v))
                                    }
                                }
                            }
                            if (pts.isNotEmpty()) histMap[metric] = pts
                        }
                    }
                    add(
                        LanuvAirQualityStation(
                            key = o.optInt("key"),
                            code = o.optString("code", ""),
                            name = o.optString("name", ""),
                            stationClass = o.optString("cls", ""),
                            address = o.optString("addr", ""),
                            altitudeM = o.optInt("alt", 0),
                            lat = o.optDouble("lat", 0.0),
                            lon = o.optDouble("lon", 0.0),
                            isPassiveSampler = o.optBoolean("passive", false),
                            lqi = if (o.isNull("lqi")) null else o.optInt("lqi"),
                            lqiText = if (o.isNull("lqiTxt")) null else o.optString("lqiTxt"),
                            lqiObservedAt = if (o.isNull("lqiObs")) null else o.optString("lqiObs"),
                            lqiPrimaryComponentKey = if (o.isNull("lqiKmp")) null else o.optInt("lqiKmp"),
                            latestPassivePeriod = if (o.isNull("period")) null else o.optString("period"),
                            latestReadings = readingsMap,
                            rain24hSum = if (o.isNull("rain24")) null else o.optDouble("rain24", Double.NaN).takeIf { !it.isNaN() },
                            hourlyHistory = histMap
                        )
                    )
                }
            }
        }.getOrElse { emptyList() }
    }

    fun hasAllStations(c: Context): Boolean =
        !prefs(c).getString("all_sensors", null).isNullOrEmpty()

    @SuppressLint("ApplySharedPref")
    fun saveError(c: Context, msg: String) {
        prefs(c).edit().putString("error", msg).commit()
    }

    fun error(c: Context): String? = prefs(c).getString("error", null)
    fun updated(c: Context): Long = prefs(c).getLong("updated", 0)

    fun sensors(c: Context): List<Sensor> {
        val raw = prefs(c).getString("sensors", "[]") ?: "[]"
        return decodeSensors(raw)
    }

    fun widgetDisplayState(
        c: Context,
        useFallback: Boolean,
        appWidgetId: Int? = null
    ): WidgetDisplayState {
        StationIgnores.refresh(c)
        val all = if (StationIgnores.isSourceRemoved("KLIMANETZ")) emptyList() else allStations(c).mapNotNull { it.maskedForIgnores() }
        val storedError = error(c)
        val cfg = widgetConfig(c, appWidgetId)
        val showAverage = cfg.showAverage
        val stationCount = cfg.stationCount
        val metrics = cfg.metrics
        val overflowMode = cfg.overflowMode
        val textScale = cfg.textScalePercent / 100f
        val bgOpacity = cfg.bgOpacityPercent / 100f
        val showTrend = cfg.showTrend
        val excludeStale = isExcludeStaleSensors(c)

        val gpsAvailable = LocationHelper.hasLocationPermission(c) && LocationHelper.isLocationServiceEnabled(c)
        val gps = if (gpsAvailable) gpsLocation(c) else null

        val target: Pair<Double, Double>
        val effectiveManual: Boolean
        val isAutoFallback: Boolean

        if (useFallback) {
            target = widgetManualLocationOrDefault(c, appWidgetId)
            effectiveManual = true
            isAutoFallback = false
        } else if (gps == null) {
            if (isAutoFallbackNoGps(c)) {
                target = widgetManualLocationOrDefault(c, appWidgetId)
                effectiveManual = true
                isAutoFallback = true
            } else {
                return WidgetDisplayState(
                    nearestStations = emptyList(),
                    extraPinned = emptyList(),
                    error = "Kein GPS-Standort verfügbar",
                    effectiveManual = false,
                    isAutoFallback = false,
                    showAverage = showAverage,
                    metrics = metrics,
                    overflowMode = overflowMode,
                    textScale = textScale,
                    bgOpacity = bgOpacity,
                    showTrend = showTrend,
                    excludeStale = excludeStale
                )
            }
        } else {
            val maxDistKm = maxStationDistanceKm(c).toDouble()
            val nearestDistToGps = if (all.isNotEmpty()) {
                all.minOf { KlimaApi.distanceKm(gps.first, gps.second, it.lat, it.lon) }
            } else {
                0.0
            }
            if (isAutoFallbackOutsideAachen(c) && all.isNotEmpty() && nearestDistToGps > maxDistKm) {
                target = widgetManualLocationOrDefault(c, appWidgetId)
                effectiveManual = true
                isAutoFallback = true
            } else {
                target = gps
                effectiveManual = false
                isAutoFallback = false
            }
        }

        if (all.isEmpty()) {
            return WidgetDisplayState(
                nearestStations = emptyList(),
                extraPinned = emptyList(),
                error = storedError,
                effectiveManual = effectiveManual,
                isAutoFallback = isAutoFallback,
                showAverage = showAverage,
                metrics = metrics,
                overflowMode = overflowMode,
                textScale = textScale,
                bgOpacity = bgOpacity,
                showTrend = showTrend,
                excludeStale = excludeStale
            )
        }

        val nowMs = System.currentTimeMillis()
        val pinned = pinnedStations(c)
        val sortedAll = all.map { s ->
            s.copy(
                distanceKm = KlimaApi.distanceKm(target.first, target.second, s.lat, s.lon),
                isPinned = pinned.contains(s.name)
            )
        }.sortedBy { it.distanceKm }

        // Exclude stale sensors from nearest selection if enabled (falling back to all if none are fresh)
        val freshCandidates = if (excludeStale) {
            sortedAll.filter { !it.isStale(nowMs) }.ifEmpty { sortedAll }
        } else {
            sortedAll
        }

        val nearestStations = freshCandidates.take(stationCount)
        val nearestNames = nearestStations.mapTo(mutableSetOf()) { it.name }
        val sortedNames = sortedAll.mapTo(mutableSetOf()) { it.name }
        val extraPinned = if (cfg.showPinned) {
            val cityPinned = sortedAll.filter { it.isPinned && !nearestNames.contains(it.name) }
            val nrwPinned = if (StationIgnores.isSourceRemoved("NRW")) emptyList() else nrwClimateSensors(c)
                .filter { pinned.contains(it.name) && !nearestNames.contains(it.name) && !sortedNames.contains(it.name) }
                .map { s ->
                    s.copy(
                        distanceKm = KlimaApi.distanceKm(target.first, target.second, s.lat, s.lon),
                        isPinned = true
                    )
                }
            val rwthPinned = rwthPhysikStation(c)
                ?.takeUnless { StationIgnores.isSourceRemoved("RWTH") }
                ?.takeIf { pinned.contains(it.name) && !nearestNames.contains(it.name) && !sortedNames.contains(it.name) }
                ?.let { listOf(it.toClimateSensor(target.first, target.second, isPinned = true)) }
                ?: emptyList()
            val dwdPinned = dwdOrsbachStation(c)
                ?.takeUnless { StationIgnores.isSourceRemoved("DWD") }
                ?.takeIf { pinned.contains(it.name) && !nearestNames.contains(it.name) && !sortedNames.contains(it.name) }
                ?.let { listOf(it.toClimateSensor(target.first, target.second, isPinned = true)) }
                ?: emptyList()
            val edkaPinned = edkaStation(c)
                ?.takeUnless { StationIgnores.isSourceRemoved("EDKA") }
                ?.takeIf { pinned.contains(it.name) && !nearestNames.contains(it.name) && !sortedNames.contains(it.name) }
                ?.let { listOf(it.toClimateSensor(target.first, target.second, isPinned = true)) }
                ?: emptyList()
            val klimageoPinned = RwthKlimageoStationId.entries
                .filter { !StationIgnores.isSourceRemoved("RWTH") }
                .map { rwthKlimageoStation(c, it) }
                .filter { it.hasAnyReading && pinned.contains(it.name) && !nearestNames.contains(it.name) && !sortedNames.contains(it.name) }
                .map { it.toClimateSensor(target.first, target.second, isPinned = true) }
            (cityPinned + nrwPinned + rwthPinned + dwdPinned + edkaPinned + klimageoPinned)
                .mapNotNull { it.maskedForIgnores() }
                .sortedBy { it.distanceKm }
        } else {
            emptyList()
        }
        val effectiveShowAverage = showAverage && nearestStations.size > 1

        val trends = if (showTrend) temperatureTrends(c, nearestStations + extraPinned) else emptyMap()
        val avgTrend = if (showTrend && effectiveShowAverage) {
            val avgDirs = nearestStations.mapNotNull { trends[it.name] }
            if (avgDirs.isNotEmpty()) {
                val sum = avgDirs.sum()
                when {
                    sum > 0 -> 1
                    sum < 0 -> -1
                    else -> 0
                }
            } else null
        } else null

        return WidgetDisplayState(
            nearestStations = nearestStations,
            extraPinned = extraPinned,
            error = null,
            effectiveManual = effectiveManual,
            isAutoFallback = isAutoFallback,
            showAverage = effectiveShowAverage,
            metrics = metrics,
            overflowMode = overflowMode,
            textScale = textScale,
            bgOpacity = bgOpacity,
            showTrend = showTrend,
            excludeStale = excludeStale,
            stationTrends = trends,
            averageTrend = avgTrend
        )
    }
}

object KlimaApi {
    private const val URL_CURRENT =
        "https://geoportal.aachen.udp.regioit.de/geoserver/public_environmental_selfservice/wfs" +
            "?SERVICE=WFS&VERSION=2.0.0&REQUEST=GetFeature&outputFormat=application/json&srsName=EPSG:4326" +
            "&typeNames=public_environmental_selfservice:weatherobserved_current_onelocation_macspeedz_mv"

    private const val URL_HISTORY =
        "https://geoportal.aachen.udp.regioit.de/geoserver/public_environmental_selfservice/wfs" +
            "?SERVICE=WFS&VERSION=2.0.0&REQUEST=GetFeature&outputFormat=application/json&srsName=EPSG:4326" +
            "&typeNames=public_environmental_selfservice:weatherobserved_ts_macspeedz_1d_agg1h_mv"

    private const val URL_HISTORY_30D =
        "https://geoportal.aachen.udp.regioit.de/geoserver/public_environmental_selfservice/wfs" +
            "?SERVICE=WFS&VERSION=2.0.0&REQUEST=GetFeature&outputFormat=application/json&srsName=EPSG:4326" +
            "&typeNames=public_environmental_selfservice:weatherobserved_ts_macspeedz_30d_agg1d_mv"

    fun distanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = Math.PI / 180
        val a = sin((lat2 - lat1) * r / 2).let { it * it } +
            cos(lat1 * r) * cos(lat2 * r) * sin((lon2 - lon1) * r / 2).let { it * it }
        return 2 * 6371.0 * asin(sqrt(a))
    }

    private suspend fun fetch(url: String): JSONObject = withContext(Dispatchers.IO) {
        val conn = try {
            URL(url).openConnection() as HttpURLConnection
        } catch (_: Exception) {
            throw IllegalStateException("Keine Netzwerkverbindung")
        }
        conn.connectTimeout = 8000
        conn.readTimeout = 8000
        val body = try {
            if (conn.responseCode != 200) {
                throw IllegalStateException("Aachener Server HTTP ${conn.responseCode}")
            }
            conn.inputStream.bufferedReader().readText()
        } catch (_: java.net.UnknownHostException) {
            throw IllegalStateException("Keine Internetverbindung (Host nicht gefunden)")
        } catch (_: java.net.SocketTimeoutException) {
            throw IllegalStateException("Zeitüberschreitung (Server antwortet nicht)")
        } catch (e: Exception) {
            val cause = e.localizedMessage ?: "Fehler"
            if (cause.contains("resolve host", ignoreCase = true)) {
                throw IllegalStateException("Keine Internetverbindung")
            }
            throw IllegalStateException("Aachener Klima-Server nicht erreichbar ($cause)")
        } finally {
            conn.disconnect()
        }

        val trimmed = body.trimStart()
        if (trimmed.startsWith("<?xml") || trimmed.contains("ExceptionReport") || !trimmed.startsWith("{")) {
            throw IllegalStateException("Aachener Klima-Server überlastet (Datenbank-Fehler auf Server)")
        }

        try {
            JSONObject(trimmed)
        } catch (_: Exception) {
            throw IllegalStateException("Ungültiges Datenformat vom Aachener Server")
        }
    }

    suspend fun getAllStations(context: Context, lat: Double, lon: Double): List<Sensor> {
        val obj = fetch(URL_CURRENT)
        val features = obj.getJSONArray("features")
        val pinned = KlimaStore.pinnedStations(context)
        return (0 until features.length()).mapNotNull {
            val f = features.getJSONObject(it)
            val p = f.getJSONObject("properties")
            if (p.isNull("temperature")) return@mapNotNull null
            val c = f.getJSONObject("geometry").getJSONArray("coordinates")
            fun dbl(k: String) = if (!p.has(k) || p.isNull(k)) null else p.getDouble(k)
            fun str(k: String) = if (!p.has(k) || p.isNull(k)) "" else p.optString(k, "")

            val name = p.getString("stationsname")
            val latCoord = c.getDouble(1)
            val lonCoord = c.getDouble(0)
            Sensor(
                name = name,
                distanceKm = distanceKm(lat, lon, latCoord, lonCoord),
                lat = latCoord,
                lon = lonCoord,
                temperature = dbl("temperature"),
                tempMin = dbl("temperaturemin"),
                tempMax = dbl("temperaturemax"),
                humidity = dbl("relativehumidity"),
                pressure = dbl("atmosphericpressure"),
                windSpeed = dbl("windspeed"),
                windSpeedDesc = str("windspeed_description"),
                windSpeedMin = dbl("windspeedmin"),
                windSpeedStdDev = dbl("windspeedstddev"),
                gust = dbl("gustspeed"),
                gustDesc = str("gustspeed_description"),
                windGust3s = dbl("windgust3s"),
                windDir = str("winddirection_description"),
                windDirDeg = dbl("winddirection"),
                windDirMin = dbl("winddirectionmin"),
                windDirMax = dbl("winddirectionmax"),
                windDirGust = dbl("winddirectiongust"),
                windDirStdDev = dbl("winddirectionstddev"),
                solarRadiation = dbl("solarradiation"),
                observedAtHelix = str("observedat_helix"),
                observedAtWind = str("observedat_wind"),
                isPinned = pinned.contains(name)
            )
        }.sortedBy { it.distanceKm }
    }

    const val CITY_AVERAGE_KEY = "__CITY_AVERAGE__"
    private const val HISTORY_CACHE_TTL_MS = 5L * 60L * 1000L

    private data class CachedHistoryDataset(
        val fetchedAtMs: Long,
        val byStation: Map<String, List<HistoryEntry>>,
        val cityAverage: List<HistoryEntry>
    )

    @Volatile
    private var history24hCache: CachedHistoryDataset? = null

    @Volatile
    private var history30dCache: CachedHistoryDataset? = null

    private fun parseAllHistoryFeatures(
        obj: JSONObject,
        datePattern: String
    ): CachedHistoryDataset {
        val features = obj.getJSONArray("features")
        val sdf = SimpleDateFormat(datePattern, Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val byStationMutable = HashMap<String, MutableList<HistoryEntry>>()
        val byTimeMutable = HashMap<Long, MutableList<HistoryEntry>>()

        for (i in 0 until features.length()) {
            val f = features.getJSONObject(i)
            val p = f.getJSONObject("properties")
            val name = p.optString("stationsname", "")
            if (name.isEmpty() || p.isNull("observedat")) continue
            fun dbl(k: String) = if (!p.has(k) || p.isNull(k)) null else p.getDouble(k)
            val timeStr = p.getString("observedat")
            val time = try { sdf.parse(timeStr)?.time } catch (_: Exception) { null } ?: continue
            val entry = HistoryEntry(
                time = time,
                temperature = dbl("temperature"),
                tempMin = dbl("temperaturemin"),
                tempMax = dbl("temperaturemax"),
                humidity = dbl("relativehumidity"),
                pressure = dbl("atmosphericpressure"),
                windSpeed = dbl("windspeed"),
                gust = dbl("gustspeed"),
                windDirDeg = dbl("winddirection"),
                solarRadiation = dbl("solarradiation")
            )
            byStationMutable.getOrPut(name) { ArrayList() }.add(entry)
            byTimeMutable.getOrPut(time) { ArrayList() }.add(entry)
        }

        val sortedByStation = byStationMutable.mapValues { (_, list) -> list.sortedBy { it.time } }
        val cityAvg = byTimeMutable.entries
            .sortedBy { it.key }
            .map { (time, list) ->
                fun avgOf(selector: (HistoryEntry) -> Double?): Double? {
                    val vals = list.mapNotNull(selector)
                    return if (vals.isEmpty()) null else vals.average()
                }
                HistoryEntry(
                    time = time,
                    temperature = avgOf { it.temperature },
                    tempMin = avgOf { it.tempMin },
                    tempMax = avgOf { it.tempMax },
                    humidity = avgOf { it.humidity },
                    pressure = avgOf { it.pressure },
                    windSpeed = avgOf { it.windSpeed },
                    gust = avgOf { it.gust },
                    solarRadiation = avgOf { it.solarRadiation }
                )
            }

        return CachedHistoryDataset(
            fetchedAtMs = System.currentTimeMillis(),
            byStation = sortedByStation,
            cityAverage = cityAvg
        )
    }

    private suspend fun getHistoryDataset(is30Days: Boolean): CachedHistoryDataset {
        val now = System.currentTimeMillis()
        val existing = if (is30Days) history30dCache else history24hCache
        if (existing != null && (now - existing.fetchedAtMs) < HISTORY_CACHE_TTL_MS) {
            return existing
        }
        val url = if (is30Days) URL_HISTORY_30D else URL_HISTORY
        val pattern = if (is30Days) "yyyy-MM-dd" else "yyyy-MM-dd'T'HH:mm:ss'Z'"
        val parsed = parseAllHistoryFeatures(fetch(url), pattern)
        if (is30Days) {
            history30dCache = parsed
        } else {
            history24hCache = parsed
        }
        return parsed
    }

    suspend fun getHistory(stationName: String): List<HistoryEntry> {
        if (stationName == RwthPhysikApi.COMPARE_KEY) {
            return RwthPhysikApi.getHistoryEntries(is30Days = false)
        }
        if (stationName == DwdOrsbachApi.COMPARE_KEY) {
            return DwdOrsbachApi.getHistoryEntries(is30Days = false)
        }
        LanuvApi.parseCompareKey(stationName)?.let { stKey ->
            return LanuvApi.getClimateHistoryEntries(stKey, is30Days = false)
        }
        val ds = getHistoryDataset(is30Days = false)
        return if (stationName == CITY_AVERAGE_KEY) ds.cityAverage else ds.byStation[stationName].orEmpty()
    }

    suspend fun getHistory30Days(stationName: String): List<HistoryEntry> {
        if (stationName == RwthPhysikApi.COMPARE_KEY) {
            return RwthPhysikApi.getHistoryEntries(is30Days = true)
        }
        if (stationName == DwdOrsbachApi.COMPARE_KEY) {
            return DwdOrsbachApi.getHistoryEntries(is30Days = true)
        }
        LanuvApi.parseCompareKey(stationName)?.let { stKey ->
            return LanuvApi.getClimateHistoryEntries(stKey, is30Days = true)
        }
        val ds = getHistoryDataset(is30Days = true)
        return if (stationName == CITY_AVERAGE_KEY) ds.cityAverage else ds.byStation[stationName].orEmpty()
    }

    suspend fun getAllStationsHistory(is30Days: Boolean): Map<String, List<HistoryEntry>> =
        getHistoryDataset(is30Days = is30Days).byStation

    fun invalidateHistoryCache() {
        history24hCache = null
        history30dCache = null
    }
}

object LocationHelper {
    private suspend fun <T> Task<T>.awaitOrNull(): T? = suspendCancellableCoroutine { cont ->
        addOnSuccessListener { result ->
            if (cont.isActive) cont.resume(result)
        }
        addOnFailureListener {
            if (cont.isActive) cont.resume(null)
        }
        addOnCanceledListener {
            if (cont.isActive) cont.resume(null)
        }
    }

    fun hasLocationPermission(ctx: Context): Boolean =
        ctx.checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED ||
            ctx.checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    fun isLocationServiceEnabled(ctx: Context): Boolean {
        val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            lm.isLocationEnabled
        } else {
            runCatching {
                lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                    lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
            }.getOrDefault(false)
        }
    }

    @SuppressLint("MissingPermission")
    fun lastKnownFromLocationManager(ctx: Context): Location? {
        if (!hasLocationPermission(ctx) || !isLocationServiceEnabled(ctx)) return null
        val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )
        return providers
            .mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }
            .maxByOrNull { it.time }
    }

    @SuppressLint("MissingPermission")
    suspend fun getBestLocation(ctx: Context, timeoutMs: Long = 3500L): Pair<Double, Double>? {
        if (!hasLocationPermission(ctx) || !isLocationServiceEnabled(ctx)) return null

        val fused = LocationServices.getFusedLocationProviderClient(ctx)
        val cts = CancellationTokenSource()
        val fresh = withTimeoutOrNull(timeoutMs) {
            runCatching {
                fused.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cts.token).awaitOrNull()
            }.getOrNull()
        } ?: run {
            cts.cancel()
            withTimeoutOrNull(1000L) {
                runCatching { fused.lastLocation.awaitOrNull() }.getOrNull()
            }
        }

        val best = fresh ?: lastKnownFromLocationManager(ctx)
        if (best != null) {
            KlimaStore.saveGpsLocation(ctx, best.latitude, best.longitude)
            return best.latitude to best.longitude
        }
        return KlimaStore.gpsLocation(ctx)
    }
}

/**
 * User-defined list of stations (or single measurements of a station) that are treated as non-existent
 * everywhere: map, lists, overview, widgets and alerts. Useful for sensors that report faulty values.
 */
object StationIgnores {
    @Volatile private var stations: Set<String> = emptySet()
    @Volatile private var metricKeys: Set<String> = emptySet()
    @Volatile private var removed: Set<String> = emptySet()

    private fun key(station: String, metric: String) = "$station\u0001$metric"

    fun refresh(c: Context) {
        stations = KlimaStore.ignoredStationNames(c)
        metricKeys = KlimaStore.ignoredMetricKeys(c)
        removed = KlimaStore.removedSources(c)
    }

    /** Source ids are the names of [StationSourceFilter] (KLIMANETZ, NRW, RWTH, DWD, EDKA, COMMUNITY). */
    fun isSourceRemoved(source: String): Boolean = source in removed

    fun setSourceRemoved(c: Context, source: String, isRemoved: Boolean) {
        KlimaStore.saveRemovedSources(c, if (isRemoved) removed + source else removed - source)
        refresh(c)
    }

    fun isStationIgnored(name: String): Boolean = name in stations

    fun isMetricIgnored(station: String, metric: String): Boolean = key(station, metric) in metricKeys

    fun ignoredMetrics(station: String): Set<String> =
        metricKeys.mapNotNull { k -> k.takeIf { it.startsWith("$station\u0001") }?.substringAfter('\u0001') }.toSet()

    fun allIgnoredStationNamesIncludingMetrics(): Set<String> =
        stations + metricKeys.map { it.substringBefore('\u0001') }

    fun ignoredCount(): Int = stations.size + metricKeys.size

    fun setStationIgnored(c: Context, name: String, ignored: Boolean) {
        KlimaStore.saveIgnores(c, if (ignored) stations + name else stations - name, metricKeys)
        refresh(c)
    }

    fun setStationsIgnored(c: Context, names: Collection<String>, ignored: Boolean) {
        KlimaStore.saveIgnores(c, if (ignored) stations + names else stations - names.toSet(), metricKeys)
        refresh(c)
    }

    fun setMetricIgnored(c: Context, station: String, metric: String, ignored: Boolean) {
        val k = key(station, metric)
        KlimaStore.saveIgnores(c, stations, if (ignored) metricKeys + k else metricKeys - k)
        refresh(c)
    }

    fun clearAll(c: Context) {
        KlimaStore.saveIgnores(c, emptySet(), emptySet())
        refresh(c)
    }

    fun resetSourcesToDefault(c: Context) {
        KlimaStore.saveRemovedSources(c, KlimaStore.DEFAULT_REMOVED_SOURCES)
        refresh(c)
    }

    fun hasDefaultSources(): Boolean = removed == KlimaStore.DEFAULT_REMOVED_SOURCES
}

/** Returns null for fully ignored stations, otherwise the sensor with ignored measurements blanked out. */
fun Sensor.maskedForIgnores(): Sensor? {
    if (StationIgnores.isStationIgnored(name)) return null
    val ignored = StationIgnores.ignoredMetrics(name)
    if (ignored.isEmpty()) return this
    var s = this
    if ("TEMPERATURE" in ignored) s = s.copy(temperature = null, tempMin = null, tempMax = null)
    if ("WIND" in ignored) s = s.copy(windSpeed = null, windSpeedMin = null, windSpeedStdDev = null)
    if ("GUST" in ignored) s = s.copy(gust = null, windGust3s = null)
    if ("HUMIDITY" in ignored) s = s.copy(humidity = null)
    if ("SOLAR" in ignored) s = s.copy(solarRadiation = null)
    if ("PM10" in ignored) s = s.copy(pm10 = null)
    if ("PM25" in ignored) s = s.copy(pm25 = null)
    if ("NO2" in ignored) s = s.copy(no2 = null)
    if ("RAIN" in ignored) s = s.copy(rainMm = null)
    if ("PRESSURE" in ignored) s = s.copy(pressure = null)
    return s
}

/** Additional opt-in notification alerts (all disabled by default) with one adjustable threshold each. */
enum class ExtraAlert(
    val key: String,
    val title: String,
    val unit: String,
    val min: Int,
    val max: Int,
    val step: Int,
    val defaultValue: Int
) {
    DWD("dwd", "Amtliche DWD-Wetterwarnung", "", 1, 4, 1, 2),
    RAIN("rain", "Starkregen (24 h)", "mm", 5, 80, 5, 20),
    AIR("air", "Schlechte Luftqualität", "", 3, 5, 1, 4),
    MUGGY("muggy", "Schwüle (Taupunkt)", "°C", 14, 24, 1, 18),
    SUN("sun", "Starke Sonneneinstrahlung", "W/m²", 600, 1100, 50, 800);

    /** Human readable threshold used in settings and notifications. */
    fun describe(value: Int): String = when (this) {
        DWD -> when (value) {
            1 -> "ab Wetterwarnung"
            2 -> "ab markantem Wetter"
            3 -> "ab Unwetter"
            else -> "nur extremes Unwetter"
        }
        AIR -> when (value) {
            3 -> "ab „mäßig“"
            4 -> "ab „schlecht“"
            else -> "nur „sehr schlecht“"
        }
        else -> "ab $value $unit"
    }
}

object KlimaAlertNotifier {    private const val CHANNEL_ID = "klima_alerts"
    private const val COOLDOWN_MS = 4L * 60L * 60L * 1000L // 4 hours per alert type

    fun hasNotificationPermission(ctx: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ctx.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

    fun ensureChannel(ctx: Context) {
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Klima-Warnungen",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Warnungen bei Hitze, Frost, Wind, Starkregen, Luftqualität und amtlichen DWD-Wetterwarnungen"
            }
            nm.createNotificationChannel(channel)
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun checkAndNotify(ctx: Context) {
        if (!KlimaStore.isAlertsEnabled(ctx) || !hasNotificationPermission(ctx)) return
        ensureChannel(ctx)

        val state = KlimaStore.widgetDisplayState(ctx, useFallback = KlimaStore.isUseFallback(ctx))
        val now = System.currentTimeMillis()
        val monitored = (state.nearestStations + state.extraPinned)
            .filter { !it.isStale(now) }
            .ifEmpty { state.nearestStations + state.extraPinned }
        if (monitored.isEmpty()) return

        fun postAlert(
            key: String,
            notifId: Int,
            title: String,
            body: String,
            stationName: String?,
            cooldownMs: Long = COOLDOWN_MS,
            dismissDwdAlertId: String? = null
        ) {
            val last = KlimaStore.lastAlertTimeMs(ctx, key)
            if ((now - last) < cooldownMs) return
            KlimaStore.setLastAlertTimeMs(ctx, key, now)

            val intent = Intent(ctx, MainActivity::class.java).apply {
                if (stationName != null) {
                    action = MainActivity.ACTION_OPEN_STATION
                    putExtra(MainActivity.EXTRA_STATION_NAME, stationName)
                }
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            val pi = PendingIntent.getActivity(
                ctx,
                notifId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val builder = NotificationCompat.Builder(ctx, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_manual_pin)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(pi)
            if (!dismissDwdAlertId.isNullOrBlank()) {
                val dismissIntent = Intent(ctx, DwdAlertDismissReceiver::class.java).apply {
                    action = DwdAlertDismissReceiver.ACTION_DISMISS_DWD_ALERT
                    putExtra(DwdAlertDismissReceiver.EXTRA_ALERT_ID, dismissDwdAlertId)
                    putExtra(DwdAlertDismissReceiver.EXTRA_NOTIF_ID, notifId)
                }
                val dismissPi = PendingIntent.getBroadcast(
                    ctx,
                    notifId + 10000,
                    dismissIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                builder.addAction(0, "Warnung ignorieren", dismissPi)
            }
            runCatching {
                NotificationManagerCompat.from(ctx).notify(notifId, builder.build())
            }
        }

        if (KlimaStore.isAlertHeatEnabled(ctx)) {
            val threshold = KlimaStore.alertHeatThresholdC(ctx).toDouble()
            val hottest = monitored.filter { (it.temperature ?: Double.NEGATIVE_INFINITY) >= threshold }
                .maxByOrNull { it.temperature ?: Double.NEGATIVE_INFINITY }
            if (hottest != null && hottest.temperature != null) {
                val tempStr = String.format(Locale.GERMANY, "%.1f °C", hottest.temperature)
                postAlert(
                    key = "heat",
                    notifId = 2001,
                    title = "Hitzewarnung: $tempStr",
                    body = "${hottest.name} meldet aktuell $tempStr (Schwelle: ≥ ${threshold.toInt()} °C).",
                    stationName = hottest.name
                )
            }
        }

        if (KlimaStore.isAlertFrostEnabled(ctx)) {
            val threshold = KlimaStore.alertFrostThresholdC(ctx).toDouble()
            val coldest = monitored.filter { (it.temperature ?: Double.POSITIVE_INFINITY) <= threshold }
                .minByOrNull { it.temperature ?: Double.POSITIVE_INFINITY }
            if (coldest != null && coldest.temperature != null) {
                val tempStr = String.format(Locale.GERMANY, "%.1f °C", coldest.temperature)
                postAlert(
                    key = "frost",
                    notifId = 2002,
                    title = "Frostwarnung: $tempStr",
                    body = "${coldest.name} meldet aktuell $tempStr (Schwelle: ≤ ${threshold.toInt()} °C).",
                    stationName = coldest.name
                )
            }
        }

        if (KlimaStore.isAlertGustEnabled(ctx)) {
            val threshold = KlimaStore.alertGustThresholdMs(ctx).toDouble()
            val windiest = monitored.mapNotNull { s ->
                val peak = listOfNotNull(s.gust, s.windGust3s).maxOrNull() ?: return@mapNotNull null
                if (peak >= threshold) s to peak else null
            }.maxByOrNull { it.second }
            if (windiest != null) {
                val (station, peakMs) = windiest
                val peakKmh = peakMs * 3.6
                val valStr = String.format(Locale.GERMANY, "%.1f m/s (%.0f km/h)", peakMs, peakKmh)
                postAlert(
                    key = "gust",
                    notifId = 2003,
                    title = "Böenwarnung: $valStr",
                    body = "${station.name} meldet Windböen von $valStr (Schwelle: ≥ ${threshold.toInt()} m/s).",
                    stationName = station.name
                )
            }
        }

        if (KlimaStore.isExtraAlertEnabled(ctx, ExtraAlert.MUGGY)) {
            val limit = KlimaStore.extraAlertValue(ctx, ExtraAlert.MUGGY)
            val muggiest = monitored.mapNotNull { s ->
                calculateDewPointC(s.temperature, s.humidity)?.takeIf { it >= limit }?.let { s to it }
            }.maxByOrNull { it.second }
            if (muggiest != null) {
                val (station, dew) = muggiest
                val dewStr = String.format(Locale.GERMANY, "%.1f °C", dew)
                postAlert(
                    key = "muggy",
                    notifId = 2004,
                    title = "Schwüle: Taupunkt $dewStr",
                    body = "${station.name}: Taupunkt $dewStr (Schwelle: ≥ $limit °C) – drückend schwül.",
                    stationName = station.name
                )
            }
        }

        if (KlimaStore.isExtraAlertEnabled(ctx, ExtraAlert.SUN)) {
            val limit = KlimaStore.extraAlertValue(ctx, ExtraAlert.SUN)
            val sunniest = monitored.filter { (it.solarRadiation ?: 0.0) >= limit }
                .maxByOrNull { it.solarRadiation ?: 0.0 }
            if (sunniest != null) {
                val radiation = String.format(Locale.GERMANY, "%.0f W/m²", sunniest.solarRadiation)
                postAlert(
                    key = "sun",
                    notifId = 2005,
                    title = "Starke Sonneneinstrahlung: $radiation",
                    body = "${sunniest.name} meldet $radiation (Schwelle: ≥ $limit W/m²) – Sonnenschutz nicht vergessen.",
                    stationName = sunniest.name
                )
            }
        }

        val rainEnabled = KlimaStore.isExtraAlertEnabled(ctx, ExtraAlert.RAIN)
        val airEnabled = KlimaStore.isExtraAlertEnabled(ctx, ExtraAlert.AIR)
        if (rainEnabled || airEnabled) {
            val nrwStations = runCatching { LanuvApi.getAachenStations() }.getOrNull()
                ?.takeIf { it.isNotEmpty() } ?: KlimaStore.airQualityStations(ctx)
            val usableNrw = nrwStations.filter {
                !StationIgnores.isSourceRemoved("NRW") && !StationIgnores.isStationIgnored(it.name)
            }

            if (rainEnabled) {
                val limit = KlimaStore.extraAlertValue(ctx, ExtraAlert.RAIN)
                val wettest = usableNrw.filter { !StationIgnores.isMetricIgnored(it.name, "RAIN") && (it.rain24hSum ?: 0.0) >= limit }
                    .maxByOrNull { it.rain24hSum ?: 0.0 }
                if (wettest != null) {
                    val rain = String.format(Locale.GERMANY, "%.1f mm", wettest.rain24hSum)
                    postAlert(
                        key = "rain",
                        notifId = 2006,
                        title = "Starkregen: $rain in 24 h",
                        body = "${wettest.name} meldet $rain Niederschlag in 24 Stunden (Schwelle: ≥ $limit mm).",
                        stationName = null
                    )
                }
            }

            if (airEnabled) {
                val limit = KlimaStore.extraAlertValue(ctx, ExtraAlert.AIR)
                val worst = usableNrw.filter { !it.isPassiveSampler && (it.lqi ?: 0) >= limit }
                    .maxByOrNull { it.lqi ?: 0 }
                if (worst != null) {
                    val label = worst.lqiText?.takeIf { it.isNotBlank() }
                        ?: when (worst.lqi) { 3 -> "mäßig"; 4 -> "schlecht"; else -> "sehr schlecht" }
                    postAlert(
                        key = "air",
                        notifId = 2007,
                        title = "Luftqualität: $label",
                        body = "${worst.name} (LANUK NRW) meldet einen Luftqualitätsindex von ${worst.lqi} ($label).",
                        stationName = null
                    )
                }
            }
        }

        if (KlimaStore.isExtraAlertEnabled(ctx, ExtraAlert.DWD)) {
            val minLevel = KlimaStore.extraAlertValue(ctx, ExtraAlert.DWD)
            val dismissedIds = KlimaStore.dismissedDwdAlertIds(ctx)
            fun level(severity: String): Int = when (severity.lowercase(Locale.ROOT)) {
                "minor" -> 1
                "moderate" -> 2
                "severe" -> 3
                "extreme" -> 4
                else -> 0
            }
            val worst = runCatching { DwdAlertsApi.getAachenAlerts() }.getOrDefault(emptyList())
                .filter { it.id !in dismissedIds && level(it.severity) >= minLevel }
                .maxByOrNull { level(it.severity) }
            if (worst != null) {
                postAlert(
                    key = "dwd_${worst.id}",
                    notifId = DWD_NOTIF_ID,
                    title = "DWD: ${worst.eventDe}",
                    body = worst.headlineDe.ifBlank { worst.descriptionDe },
                    stationName = null,
                    cooldownMs = 12L * 60L * 60L * 1000L,
                    dismissDwdAlertId = worst.id
                )
            }
        }
    }

    const val DWD_NOTIF_ID = 2008

    fun cancelDwdNotification(ctx: Context) {
        runCatching { NotificationManagerCompat.from(ctx).cancel(DWD_NOTIF_ID) }
    }
}

class DwdAlertDismissReceiver : BroadcastReceiver() {
    companion object {
        const val ACTION_DISMISS_DWD_ALERT = "de.paulrennecke.klimaaachen.ACTION_DISMISS_DWD_ALERT"
        const val EXTRA_ALERT_ID = "alert_id"
        const val EXTRA_NOTIF_ID = "notif_id"
    }

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ACTION_DISMISS_DWD_ALERT) return
        val alertId = intent.getStringExtra(EXTRA_ALERT_ID)
        if (!alertId.isNullOrBlank()) {
            KlimaStore.dismissDwdAlert(context, alertId)
        }
        val notifId = intent.getIntExtra(EXTRA_NOTIF_ID, KlimaAlertNotifier.DWD_NOTIF_ID)
        runCatching { NotificationManagerCompat.from(context).cancel(notifId) }
    }
}

class UpdateWorker(private val ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {

    override suspend fun doWork(): Result {
        val gps = LocationHelper.getBestLocation(ctx)
        val manual = KlimaStore.manualLocationOrDefault(ctx)
        val ref = gps ?: manual

        try {
            val allStations = KlimaApi.getAllStations(ctx, ref.first, ref.second)
            if (allStations.isEmpty()) {
                KlimaStore.saveError(ctx, "Keine aktiven Klimasensoren gefunden")
            } else {
                KlimaStore.saveAllStations(ctx, allStations)
                // Keep pinned live LANUK NRW climate stations fresh in background widget updates
                val pinned = KlimaStore.pinnedStations(ctx)
                val cityNames = allStations.mapTo(mutableSetOf()) { it.name }
                if (pinned.any { it !in cityNames }) {
                    runCatching {
                        val aq = LanuvApi.getAachenStations(forceRefresh = true)
                        if (aq.isNotEmpty()) {
                            KlimaStore.saveAirQualityStations(ctx, aq)
                        }
                        val nrwLive = aq.filter { it.hasClimateData }.map {
                            it.toClimateSensor(ref.first, ref.second, isPinned = it.name in pinned)
                        }
                        if (nrwLive.isNotEmpty()) {
                            KlimaStore.saveNrwClimateSensors(ctx, nrwLive)
                        }
                    }
                    if (RwthPhysikApi.STATION_NAME in pinned) {
                        runCatching {
                            RwthPhysikApi.getCurrentStation(forceRefresh = true)?.let {
                                KlimaStore.saveRwthPhysikStation(ctx, it)
                            }
                        }
                    }
                    if (DwdOrsbachApi.STATION_NAME in pinned) {
                        runCatching {
                            DwdOrsbachApi.getCurrentStation(forceRefresh = true)?.let {
                                KlimaStore.saveDwdOrsbachStation(ctx, it)
                            }
                        }
                    }
                    if (EdkaApi.STATION_NAME in pinned) {
                        runCatching {
                            EdkaApi.getCurrentStation(forceRefresh = true)?.let {
                                KlimaStore.saveEdkaStation(ctx, it)
                            }
                        }
                    }
                }
                KlimaAlertNotifier.checkAndNotify(ctx)
            }
        } catch (e: Exception) {
            KlimaStore.saveError(ctx, e.message ?: "Unbekannter Fehler")
        }

        SensorWidget.syncAndUpdateAll(ctx)
        return Result.success()
    }

    companion object {
        private const val PERIODIC = "klima-periodic"
        private const val ONCE = "klima-once"

        fun schedule(c: Context, replace: Boolean = false) {
            val intervalMin = KlimaStore.updateIntervalMinutes(c)
            if (intervalMin <= 0) {
                cancel(c)
                return
            }
            val constraints = androidx.work.Constraints.Builder()
                .setRequiredNetworkType(androidx.work.NetworkType.CONNECTED)
                .build()
            val policy = if (replace) ExistingPeriodicWorkPolicy.UPDATE else ExistingPeriodicWorkPolicy.KEEP

            WorkManager.getInstance(c).enqueueUniquePeriodicWork(
                PERIODIC,
                policy,
                PeriodicWorkRequestBuilder<UpdateWorker>(intervalMin.toLong(), TimeUnit.MINUTES)
                    .setConstraints(constraints)
                    .build(),
            )
        }

        fun cancel(c: Context) = WorkManager.getInstance(c).cancelUniqueWork(PERIODIC)

        fun refreshNow(c: Context) {
            val constraints = androidx.work.Constraints.Builder()
                .setRequiredNetworkType(androidx.work.NetworkType.CONNECTED)
                .build()

            WorkManager.getInstance(c).enqueueUniqueWork(
                ONCE, ExistingWorkPolicy.REPLACE,
                OneTimeWorkRequestBuilder<UpdateWorker>()
                    .setConstraints(constraints)
                    .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
                    .build(),
            )
        }
    }
}

// --- Aachen Stadtbezirke (Open Data Stadt Aachen: stadtbezirksgrenzen) ---

data class AachenDistrict(
    val name: String,
    val shortName: String,
    val centerLat: Double,
    val centerLon: Double,
    val points: List<Pair<Double, Double>>
) {
    private val minLat: Double = points.minOfOrNull { it.first } ?: 0.0
    private val maxLat: Double = points.maxOfOrNull { it.first } ?: 0.0
    private val minLon: Double = points.minOfOrNull { it.second } ?: 0.0
    private val maxLon: Double = points.maxOfOrNull { it.second } ?: 0.0

    fun contains(lat: Double, lon: Double): Boolean {
        if (lat < minLat || lat > maxLat || lon < minLon || lon > maxLon) return false
        var inside = false
        val n = points.size
        var j = n - 1
        for (i in 0 until n) {
            val yi = points[i].first
            val xi = points[i].second
            val yj = points[j].first
            val xj = points[j].second
            val intersects = ((yi > lat) != (yj > lat)) &&
                (lon < (xj - xi) * (lat - yi) / ((yj - yi).takeIf { it != 0.0 } ?: 1e-12) + xi)
            if (intersects) inside = !inside
            j = i
        }
        return inside
    }
}

object AachenDistricts {
    @Volatile
    private var cached: List<AachenDistrict>? = null

    fun load(context: Context): List<AachenDistrict> {
        cached?.let { return it }
        return synchronized(this) {
            cached?.let { return it }
            val parsed = runCatching {
                val raw = context.assets.open("aachen_stadtbezirke.json")
                    .bufferedReader(Charsets.UTF_8)
                    .use { it.readText() }
                val arr = JSONArray(raw)
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        val ptsArr = obj.getJSONArray("points")
                        val pts = ArrayList<Pair<Double, Double>>(ptsArr.length())
                        for (j in 0 until ptsArr.length()) {
                            val pair = ptsArr.getJSONArray(j)
                            pts.add(pair.getDouble(0) to pair.getDouble(1))
                        }
                        add(
                            AachenDistrict(
                                name = obj.getString("name"),
                                shortName = obj.getString("shortName"),
                                centerLat = obj.getDouble("centerLat"),
                                centerLon = obj.getDouble("centerLon"),
                                points = pts
                            )
                        )
                    }
                }.sortedBy {
                    when (it.shortName) {
                        "Mitte" -> 0
                        "Laurensberg" -> 1
                        "Brand" -> 2
                        "Eilendorf" -> 3
                        "Haaren" -> 4
                        "Richterich" -> 5
                        else -> 6
                    }
                }
            }.getOrDefault(emptyList())
            cached = parsed
            parsed
        }
    }

    fun findDistrict(context: Context, lat: Double, lon: Double): AachenDistrict? =
        load(context).firstOrNull { it.contains(lat, lon) }
}

// --- Luftqualität NRW (LANUK NRW · https://luftqualitaet.nrw.de/) ---

enum class LanuvMetricCategory {
    AIR_QUALITY,
    METEOROLOGY,
    LAB
}

enum class LanuvMetricType(
    val kmpKey: Int,
    val shortLabel: String,
    val fullLabel: String,
    val unit: String,
    val minDecimals: Int,
    val category: LanuvMetricCategory,
    val useSumForLongRanges: Boolean = false
) {
    // Air quality (online / passive)
    NO2(3, "NO₂", "Stickstoffdioxid", "µg/m³", 0, LanuvMetricCategory.AIR_QUALITY),
    PM10(200, "PM10", "Feinstaub PM10", "µg/m³", 0, LanuvMetricCategory.AIR_QUALITY),
    PM25(201, "PM2.5", "Feinstaub PM2.5", "µg/m³", 0, LanuvMetricCategory.AIR_QUALITY),
    O3(1, "O₃", "Ozon", "µg/m³", 0, LanuvMetricCategory.AIR_QUALITY),
    NO(4, "NO", "Stickstoffmonoxid", "µg/m³", 0, LanuvMetricCategory.AIR_QUALITY),

    // Meteorology (online)
    RAIN(116, "Regen", "Niederschlag", "mm", 1, LanuvMetricCategory.METEOROLOGY, useSumForLongRanges = true),
    TEMP(113, "Temp", "Temperatur", "°C", 1, LanuvMetricCategory.METEOROLOGY),
    HUMIDITY(110, "Feuchte", "Luftfeuchte", "%", 0, LanuvMetricCategory.METEOROLOGY),
    PRESSURE(111, "Druck", "Luftdruck", "hPa", 0, LanuvMetricCategory.METEOROLOGY),
    WIND(114, "Wind", "Windgeschw.", "m/s", 1, LanuvMetricCategory.METEOROLOGY),
    WIND_DIR(115, "Windr.", "Windrichtung", "°", 0, LanuvMetricCategory.METEOROLOGY),
    RADIATION(112, "Strahl.", "Strahlungsbilanz", "W/m²", 0, LanuvMetricCategory.METEOROLOGY),

    // Lab / Annual balances (filter & passive sorbent)
    BENZOL(25, "Benzol", "Benzol", "µg/m³", 2, LanuvMetricCategory.LAB),
    TOLUOL(29, "Toluol", "Toluol", "µg/m³", 2, LanuvMetricCategory.LAB),
    EC_SOOT(150, "Ruß EC", "Elementarer Kohlenstoff (Ruß)", "µg/m³", 2, LanuvMetricCategory.LAB),
    BAP(131, "BaP", "Benzo(a)pyren", "ng/m³", 2, LanuvMetricCategory.LAB),
    ARSEN(72, "Arsen", "Arsen", "ng/m³", 2, LanuvMetricCategory.LAB),
    BLEI(74, "Blei", "Blei", "µg/m³", 3, LanuvMetricCategory.LAB),
    CADMIUM(75, "Cadmium", "Cadmium", "ng/m³", 2, LanuvMetricCategory.LAB),
    NICKEL(86, "Nickel", "Nickel", "ng/m³", 2, LanuvMetricCategory.LAB);

    companion object {
        fun fromKey(key: Int): LanuvMetricType? = entries.firstOrNull { it.kmpKey == key }

        val onlineMetrics: List<LanuvMetricType> = entries.filter { it.category != LanuvMetricCategory.LAB }
        val labMetrics: List<LanuvMetricType> = entries.filter { it.category == LanuvMetricCategory.LAB }
    }
}

enum class LanuvTimeRange(val shortLabel: String, val fullLabel: String) {
    HOURS_24("24h", "Letzte 24 Stunden"),
    DAYS_30("30 T", "Letzte 30 Tage"),
    MONTHS_12("12 M", "Letzte 12 Monate"),
    YEARS("Jahre", "Jahresverlauf (seit 2010)")
}

data class LanuvReading(
    val metric: LanuvMetricType,
    val rawValue: Double?,
    val displayText: String,
    val isBelowLimit: Boolean,
    val observedAt: String
)

data class LanuvHourlyPoint(
    val timestamp: String,
    val hourLabel: String,
    val value: Double
)

data class LanuvLabAnnualValue(
    val metric: LanuvMetricType,
    val year: String,
    val displayValue: String
)

data class LanuvPm10Exceedance(
    val year: String,
    val days: Int
)

data class LanuvAnnualSummary(
    val labValues: List<LanuvLabAnnualValue>,
    val pm10Exceedances: List<LanuvPm10Exceedance>
)

data class LanuvAirQualityStation(
    val key: Int,
    val code: String,
    val name: String,
    val stationClass: String,
    val address: String,
    val altitudeM: Int,
    val lat: Double,
    val lon: Double,
    val isPassiveSampler: Boolean,
    val lqi: Int?,
    val lqiText: String?,
    val lqiObservedAt: String?,
    val lqiPrimaryComponentKey: Int?,
    val latestPassivePeriod: String?,
    val latestReadings: Map<LanuvMetricType, LanuvReading>,
    val rain24hSum: Double?,
    val hourlyHistory: Map<LanuvMetricType, List<LanuvHourlyPoint>>
) {
    val compareKey: String
        get() = LanuvApi.compareKey(key)

    val hasClimateData: Boolean
        get() = !isPassiveSampler && (
            LanuvMetricType.TEMP in latestReadings ||
                LanuvMetricType.WIND in latestReadings ||
                LanuvMetricType.HUMIDITY in latestReadings ||
                LanuvMetricType.PRESSURE in latestReadings ||
                LanuvMetricType.RADIATION in latestReadings
            )

    fun temperatureTrend(): Int? {
        val pts = hourlyHistory[LanuvMetricType.TEMP] ?: return null
        if (pts.size < 2) return null
        val cur = pts.last().value
        val refIdx = (pts.lastIndex - 2).coerceAtLeast(0)
        val diff = cur - pts[refIdx].value
        return when {
            diff >= 0.4 -> 1
            diff <= -0.4 -> -1
            else -> 0
        }
    }

    fun toClimateSensor(
        referenceLat: Double = 50.7753,
        referenceLon: Double = 6.0839,
        isPinned: Boolean = false
    ): Sensor {
        val temp = latestReadings[LanuvMetricType.TEMP]?.rawValue
        val tempPts = hourlyHistory[LanuvMetricType.TEMP]?.map { it.value }.orEmpty()
        val tempMin = tempPts.minOrNull() ?: temp
        val tempMax = tempPts.maxOrNull() ?: temp
        val hum = latestReadings[LanuvMetricType.HUMIDITY]?.rawValue
        val pres = latestReadings[LanuvMetricType.PRESSURE]?.rawValue
        val wind = latestReadings[LanuvMetricType.WIND]?.rawValue
        val windMin = hourlyHistory[LanuvMetricType.WIND]?.minOfOrNull { it.value }
        val windDirDeg = latestReadings[LanuvMetricType.WIND_DIR]?.rawValue
        val solar = latestReadings[LanuvMetricType.RADIATION]?.rawValue?.coerceAtLeast(0.0)
        val obsClimateIso = LanuvApi.mezTimestampToIsoUtc(
            latestReadings[LanuvMetricType.TEMP]?.observedAt
                ?: latestReadings[LanuvMetricType.HUMIDITY]?.observedAt
                ?: latestReadings[LanuvMetricType.PRESSURE]?.observedAt
        )
        val obsWindIso = LanuvApi.mezTimestampToIsoUtc(
            latestReadings[LanuvMetricType.WIND]?.observedAt
                ?: latestReadings[LanuvMetricType.WIND_DIR]?.observedAt
        )
        return Sensor(
            name = name,
            distanceKm = KlimaApi.distanceKm(referenceLat, referenceLon, lat, lon),
            lat = lat,
            lon = lon,
            temperature = temp,
            tempMin = tempMin,
            tempMax = tempMax,
            humidity = hum,
            pressure = pres,
            windSpeed = wind,
            windSpeedDesc = LanuvApi.beaufortDescriptionDe(wind),
            windSpeedMin = windMin,
            gust = null,
            windDir = LanuvApi.germanCompassLabel(windDirDeg),
            windDirDeg = windDirDeg,
            solarRadiation = solar,
            observedAtHelix = obsClimateIso,
            observedAtWind = obsWindIso,
            isPinned = isPinned,
            pm10 = latestReadings[LanuvMetricType.PM10]?.rawValue,
            pm25 = latestReadings[LanuvMetricType.PM25]?.rawValue,
            no2 = latestReadings[LanuvMetricType.NO2]?.rawValue,
            rainMm = rain24hSum ?: latestReadings[LanuvMetricType.RAIN]?.rawValue
        )
    }
}

object LanuvApi {
    const val SOURCE_NAME = "LANUK NRW (LuftQualität.NRW)"
    const val SOURCE_SHORT = "LANUK NRW"
    const val SOURCE_URL = "https://luftqualitaet.nrw.de/"
    const val COMPARE_KEY_PREFIX = "lanuv:"
    private const val CACHE_TTL_MS = 5 * 60 * 1000L

    fun compareKey(stationKey: Int): String = "$COMPARE_KEY_PREFIX$stationKey"

    fun parseCompareKey(key: String): Int? =
        if (key.startsWith(COMPARE_KEY_PREFIX)) key.removePrefix(COMPARE_KEY_PREFIX).toIntOrNull() else null

    fun mezTimestampToEpochMillis(raw: String?): Long? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("GMT+1")
            }.parse(raw.trim())?.time
        }.getOrNull()
    }

    fun mezTimestampToIsoUtc(raw: String?): String {
        val ms = mezTimestampToEpochMillis(raw) ?: return ""
        return SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(Date(ms))
    }

    fun beaufortDescriptionDe(windSpeedMs: Double?): String {
        val v = windSpeedMs ?: return ""
        return when {
            v < 0.3 -> "Windstille"
            v < 1.6 -> "Leiser Zug"
            v < 3.4 -> "Leichte Brise"
            v < 5.5 -> "Schwache Brise"
            v < 8.0 -> "Mäßige Brise"
            v < 10.8 -> "Frische Brise"
            v < 13.9 -> "Starker Wind"
            v < 17.2 -> "Steifer Wind"
            v < 20.8 -> "Stürmischer Wind"
            else -> "Sturm"
        }
    }

    fun germanCompassLabel(deg: Double?): String {
        if (deg == null) return ""
        val dirs = arrayOf(
            "Nord (N)",
            "Nordnordost (NNO)",
            "Nordost (NO)",
            "Ostnordost (ONO)",
            "Ost (O)",
            "Ostsüdost (OSO)",
            "Südost (SO)",
            "Südsüdost (SSO)",
            "Süd (S)",
            "Südsüdwest (SSW)",
            "Südwest (SW)",
            "Westsüdwest (WSW)",
            "West (W)",
            "Westnordwest (WNW)",
            "Nordwest (NW)",
            "Nordnordwest (NNW)"
        )
        val norm = ((deg % 360.0) + 360.0) % 360.0
        val idx = ((norm + 11.25) / 22.5).toInt() % 16
        return dirs[idx]
    }

    private data class StationMeta(
        val key: Int,
        val code: String,
        val name: String,
        val stationClass: String,
        val address: String,
        val altitudeM: Int,
        val lat: Double,
        val lon: Double,
        val isPassiveSampler: Boolean
    )

    // All 4 LUQS stations in Aachen (verified via luftqualitaet.nrw.de/api/station.php?plz=520)
    private val AACHEN_STATIONS = listOf(
        StationMeta(
            key = 1,
            code = "AABU",
            name = "Aachen-Burtscheid",
            stationClass = "Hintergrund",
            address = "Hein-Görgen-Straße",
            altitudeM = 200,
            lat = 50.75473,
            lon = 6.093838,
            isPassiveSampler = false
        ),
        StationMeta(
            key = 1939,
            code = "VACW",
            name = "Aachen Wilhelmstraße",
            stationClass = "Verkehr",
            address = "Wilhelmstraße 22/24",
            altitudeM = 168,
            lat = 50.773119,
            lon = 6.095762,
            isPassiveSampler = false
        ),
        StationMeta(
            key = 1908,
            code = "AAST",
            name = "Aachen Adalbertsteinweg",
            stationClass = "Verkehr · Passivsammler",
            address = "Adalbertsteinweg 5",
            altitudeM = 170,
            lat = 50.774697,
            lon = 6.097352,
            isPassiveSampler = true
        ),
        StationMeta(
            key = 2220,
            code = "AAHA",
            name = "Aachen-Haaren",
            stationClass = "Verkehr · Passivsammler",
            address = "Alt-Haarener Straße 18",
            altitudeM = 148,
            lat = 50.794351,
            lon = 6.123113,
            isPassiveSampler = true
        )
    )

    @Volatile
    private var cachedStations: List<LanuvAirQualityStation> = emptyList()

    @Volatile
    private var lastFetchedMs: Long = 0L

    private val historyCache = java.util.concurrent.ConcurrentHashMap<String, Pair<Long, Map<LanuvMetricType, List<LanuvHourlyPoint>>>>()
    private val annualSummaryCache = java.util.concurrent.ConcurrentHashMap<Int, Pair<Long, LanuvAnnualSummary>>()

    private fun httpGet(url: String): String {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12_000
            readTimeout = 20_000
            setRequestProperty("User-Agent", "KlimaAachenApp/1.2")
            setRequestProperty("Accept", "application/json")
        }
        return try {
            val code = conn.responseCode
            if (code !in 200..299) throw IllegalStateException("HTTP $code")
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun formatMetricNumber(value: Double, decimals: Int): String =
        if (decimals > 0) String.format(Locale.GERMANY, "%.${decimals}f", value)
        else String.format(Locale.GERMANY, "%.0f", value)

    private fun parseNumericValue(obj: JSONObject): Double? {
        val rawVal = if (!obj.isNull("rohwert")) obj.optDouble("rohwert", Double.NaN).takeIf { !it.isNaN() } else null
        if (rawVal != null) return rawVal
        val mw = obj.opt("messwert")
        return when (mw) {
            is Number -> mw.toDouble()
            is String -> mw.trim().removePrefix("<").replace(",", ".").toDoubleOrNull()
            else -> null
        }
    }

    suspend fun getAachenStations(forceRefresh: Boolean = false): List<LanuvAirQualityStation> =
        withContext(Dispatchers.IO) {
            val nowMs = System.currentTimeMillis()
            if (!forceRefresh && cachedStations.isNotEmpty() && (nowMs - lastFetchedMs) < CACHE_TTL_MS) {
                return@withContext cachedStations
            }

            // luftqualitaet.nrw.de timestamps are always MEZ (UTC+1h)
            val mezTz = TimeZone.getTimeZone("GMT+1")
            val hourFmt = SimpleDateFormat("yyyy-MM-dd'T'HH:00", Locale.US).apply { timeZone = mezTz }
            val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = mezTz }
            val startHour = hourFmt.format(Date(nowMs - 26L * 3600L * 1000L))
            val endHour = hourFmt.format(Date(nowMs + 2L * 3600L * 1000L))
            val startMonth = dateFmt.format(Date(nowMs - 400L * 24L * 3600L * 1000L))
            val endMonth = dateFmt.format(Date(nowMs + 2L * 24L * 3600L * 1000L))

            val onlineKeys = AACHEN_STATIONS.filter { !it.isPassiveSampler }.joinToString(",") { it.key.toString() }
            val passiveKeys = AACHEN_STATIONS.filter { it.isPassiveSampler }.joinToString(",") { it.key.toString() }
            val onlineKmpKeys = LanuvMetricType.onlineMetrics.joinToString(",") { it.kmpKey.toString() }

            val (hourlyRaw, lqiRaw, passiveRaw) = coroutineScope {
                val hDef = async {
                    runCatching {
                        httpGet(
                            "https://luftqualitaet.nrw.de/api/stundenmittelwerte.php" +
                                "?station=$onlineKeys&komponente=$onlineKmpKeys&beginn=$startHour&ende=$endHour&index=obj"
                        )
                    }.getOrNull()
                }
                val lDef = async {
                    runCatching {
                        httpGet(
                            "https://luftqualitaet.nrw.de/api/gesamtlqindex.php" +
                                "?station=$onlineKeys&beginn=$startHour&ende=$endHour&index=obj"
                        )
                    }.getOrNull()
                }
                val pDef = async {
                    runCatching {
                        httpGet(
                            "https://luftqualitaet.nrw.de/api/monatsmittelwerte.php" +
                                "?station=$passiveKeys&komponente=${LanuvMetricType.NO2.kmpKey}&beginn=$startMonth&ende=$endMonth&index=obj"
                        )
                    }.getOrNull()
                }
                Triple(hDef.await(), lDef.await(), pDef.await())
            }

            if (hourlyRaw == null && lqiRaw == null && passiveRaw == null) {
                return@withContext cachedStations
            }

            val latestByStation = HashMap<Int, MutableMap<LanuvMetricType, LanuvReading>>()
            val historyByStation = HashMap<Int, MutableMap<LanuvMetricType, MutableList<LanuvHourlyPoint>>>()

            if (hourlyRaw != null) {
                runCatching {
                    val arr = JSONArray(hourlyRaw)
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val stKey = obj.optInt("mstkey", -1)
                        val metric = LanuvMetricType.fromKey(obj.optInt("kmpkey", -1)) ?: continue
                        val mwEnde = obj.optString("mw_ende", "")
                        if (mwEnde.isBlank()) continue

                        val rawVal = if (!obj.isNull("rohwert")) obj.optDouble("rohwert", Double.NaN).takeIf { !it.isNaN() } else null
                        val messwertAny = obj.opt("messwert")
                        val messwertStr = when (messwertAny) {
                            null, JSONObject.NULL -> null
                            is Number -> formatMetricNumber(messwertAny.toDouble(), metric.minDecimals)
                            else -> messwertAny.toString().trim().takeIf { it.isNotEmpty() }
                        }
                        val isBelowLimit = messwertStr?.startsWith("<") == true
                        val display = messwertStr ?: rawVal?.let { formatMetricNumber(it, metric.minDecimals) } ?: continue

                        val stLatest = latestByStation.getOrPut(stKey) { LinkedHashMap() }
                        val existing = stLatest[metric]
                        if (existing == null || mwEnde >= existing.observedAt) {
                            stLatest[metric] = LanuvReading(
                                metric = metric,
                                rawValue = rawVal,
                                displayText = display,
                                isBelowLimit = isBelowLimit,
                                observedAt = mwEnde
                            )
                        }

                        val numericForChart = parseNumericValue(obj)
                        if (numericForChart != null && (metric == LanuvMetricType.TEMP || metric == LanuvMetricType.RADIATION || numericForChart >= 0.0)) {
                            val hourLabel = if (mwEnde.length >= 16) mwEnde.substring(11, 16) else mwEnde
                            historyByStation
                                .getOrPut(stKey) { LinkedHashMap() }
                                .getOrPut(metric) { ArrayList() }
                                .add(LanuvHourlyPoint(mwEnde, hourLabel, numericForChart))
                        }
                    }
                }
            }

            // Parse passive sampler monthly NO2 (AAST & AAHA)
            val passivePeriodByStation = HashMap<Int, String>()
            if (passiveRaw != null) {
                runCatching {
                    val arr = JSONArray(passiveRaw)
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val stKey = obj.optInt("mstkey", -1)
                        val mwEnde = obj.optString("mw_ende", "")
                        val mwBeginn = obj.optString("mw_beginn", "")
                        val numeric = parseNumericValue(obj) ?: continue
                        if (mwEnde.isBlank()) continue

                        val display = formatMetricNumber(numeric, 1)
                        val stLatest = latestByStation.getOrPut(stKey) { LinkedHashMap() }
                        val existing = stLatest[LanuvMetricType.NO2]
                        if (existing == null || mwEnde >= existing.observedAt) {
                            stLatest[LanuvMetricType.NO2] = LanuvReading(
                                metric = LanuvMetricType.NO2,
                                rawValue = numeric,
                                displayText = display,
                                isBelowLimit = false,
                                observedAt = mwEnde
                            )
                            val monthLabel = if (mwEnde.length >= 7) "${mwEnde.substring(5, 7)}/${mwEnde.substring(0, 4)}" else mwEnde
                            val periodLabel = if (mwBeginn.length >= 10 && mwEnde.length >= 10) {
                                "${mwBeginn.substring(8, 10)}.${mwBeginn.substring(5, 7)}. – ${mwEnde.substring(8, 10)}.${mwEnde.substring(5, 7)}.${mwEnde.substring(0, 4)}"
                            } else monthLabel
                            passivePeriodByStation[stKey] = periodLabel
                        }

                        val label = if (mwEnde.length >= 7) "${mwEnde.substring(5, 7)}/${mwEnde.substring(2, 4)}" else mwEnde
                        historyByStation
                            .getOrPut(stKey) { LinkedHashMap() }
                            .getOrPut(LanuvMetricType.NO2) { ArrayList() }
                            .add(LanuvHourlyPoint(mwEnde, label, numeric))
                    }
                }
            }

            data class LqiSnap(val lqi: Int, val text: String, val observedAt: String, val primaryKmp: Int?)
            val latestLqi = HashMap<Int, LqiSnap>()
            if (lqiRaw != null) {
                runCatching {
                    val arr = JSONArray(lqiRaw)
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val stKey = obj.optInt("mstkey", -1)
                        val lqiVal = obj.optInt("lqi", -1)
                        if (stKey <= 0 || lqiVal !in 1..5) continue
                        val text = obj.optString("lqi_text", "").ifBlank {
                            when (lqiVal) {
                                1 -> "sehr gut"
                                2 -> "gut"
                                3 -> "mäßig"
                                4 -> "schlecht"
                                else -> "sehr schlecht"
                            }
                        }
                        val obs = obj.optString("mw_bezugszeit", obj.optString("mw_ende", ""))
                        val kmpArr = obj.optJSONArray("lqi_kmpkey")
                        val primaryKmp = if (kmpArr != null && kmpArr.length() > 0) kmpArr.optInt(0, -1).takeIf { it > 0 } else null
                        val existing = latestLqi[stKey]
                        if (existing == null || obs >= existing.observedAt) {
                            latestLqi[stKey] = LqiSnap(lqiVal, text, obs, primaryKmp)
                        }
                    }
                }
            }

            val result = AACHEN_STATIONS.map { meta ->
                val lqi = latestLqi[meta.key]
                val histMap = historyByStation[meta.key]?.mapValues { (_, list) ->
                    list.sortedBy { it.timestamp }.takeLast(if (meta.isPassiveSampler) 14 else 24)
                } ?: emptyMap()
                val rainPts = histMap[LanuvMetricType.RAIN]
                val rain24h = rainPts?.takeIf { it.isNotEmpty() }?.sumOf { it.value }
                LanuvAirQualityStation(
                    key = meta.key,
                    code = meta.code,
                    name = meta.name,
                    stationClass = meta.stationClass,
                    address = meta.address,
                    altitudeM = meta.altitudeM,
                    lat = meta.lat,
                    lon = meta.lon,
                    isPassiveSampler = meta.isPassiveSampler,
                    lqi = lqi?.lqi,
                    lqiText = lqi?.text,
                    lqiObservedAt = lqi?.observedAt,
                    lqiPrimaryComponentKey = lqi?.primaryKmp,
                    latestPassivePeriod = passivePeriodByStation[meta.key],
                    latestReadings = latestByStation[meta.key] ?: emptyMap(),
                    rain24hSum = rain24h,
                    hourlyHistory = histMap
                )
            }
            if (result.any { it.latestReadings.isNotEmpty() || it.lqi != null }) {
                cachedStations = result
                if (hourlyRaw != null && lqiRaw != null) {
                    lastFetchedMs = nowMs
                }
            }
            result
        }

    /**
     * Fetches historical time series for a LANUK NRW station across 24h / 30d / 12m / Years (since 2010).
     * Results are cached in memory for 10 minutes per (station, range).
     */
    suspend fun getHistory(
        station: LanuvAirQualityStation,
        range: LanuvTimeRange
    ): Map<LanuvMetricType, List<LanuvHourlyPoint>> = withContext(Dispatchers.IO) {
        if (range == LanuvTimeRange.HOURS_24 && !station.isPassiveSampler) {
            return@withContext station.hourlyHistory
        }
        val cacheKey = "${station.key}_${range.name}"
        val nowMs = System.currentTimeMillis()
        historyCache[cacheKey]?.let { (ts, data) ->
            if (nowMs - ts < 10L * 60L * 1000L && data.isNotEmpty()) return@withContext data
        }

        val mezTz = TimeZone.getTimeZone("GMT+1")
        val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = mezTz }
        val yearFmt = SimpleDateFormat("yyyy", Locale.US).apply { timeZone = mezTz }
        val curYear = yearFmt.format(Date(nowMs))

        val meanMetrics = if (station.isPassiveSampler) {
            listOf(LanuvMetricType.NO2)
        } else {
            listOf(
                LanuvMetricType.NO2,
                LanuvMetricType.PM10,
                LanuvMetricType.PM25,
                LanuvMetricType.O3,
                LanuvMetricType.TEMP,
                LanuvMetricType.HUMIDITY,
                LanuvMetricType.PRESSURE,
                LanuvMetricType.WIND,
                LanuvMetricType.RADIATION
            )
        }
        val meanKmpParam = meanMetrics.joinToString(",") { it.kmpKey.toString() }

        val urls = buildList {
            when (range) {
                LanuvTimeRange.HOURS_24 -> Unit
                LanuvTimeRange.DAYS_30 -> {
                    val start = dateFmt.format(Date(nowMs - 32L * 24L * 3600L * 1000L))
                    val end = dateFmt.format(Date(nowMs + 24L * 3600L * 1000L))
                    add("https://luftqualitaet.nrw.de/api/tagesmittelwerte.php?station=${station.key}&komponente=$meanKmpParam&beginn=$start&ende=$end&index=obj")
                    if (!station.isPassiveSampler) {
                        add("https://luftqualitaet.nrw.de/api/tagessummenwerte.php?station=${station.key}&komponente=${LanuvMetricType.RAIN.kmpKey}&beginn=$start&ende=$end&index=obj")
                    }
                }
                LanuvTimeRange.MONTHS_12 -> {
                    val start = dateFmt.format(Date(nowMs - 400L * 24L * 3600L * 1000L))
                    val end = dateFmt.format(Date(nowMs + 32L * 24L * 3600L * 1000L))
                    add("https://luftqualitaet.nrw.de/api/monatsmittelwerte.php?station=${station.key}&komponente=$meanKmpParam&beginn=$start&ende=$end&index=obj")
                    if (!station.isPassiveSampler) {
                        add("https://luftqualitaet.nrw.de/api/monatssummenwerte.php?station=${station.key}&komponente=${LanuvMetricType.RAIN.kmpKey}&beginn=$start&ende=$end&index=obj")
                    }
                }
                LanuvTimeRange.YEARS -> {
                    add("https://luftqualitaet.nrw.de/api/jahresmittelwerte.php?station=${station.key}&komponente=$meanKmpParam&beginn=2010&ende=$curYear&index=obj")
                    if (!station.isPassiveSampler) {
                        add("https://luftqualitaet.nrw.de/api/jahressummenwerte.php?station=${station.key}&komponente=${LanuvMetricType.RAIN.kmpKey}&beginn=2010&ende=$curYear&index=obj")
                    }
                }
            }
        }

        // Deduplicate by (metric, bucketKey), preferring metkey=1 (online) or freigabe=1
        data class BucketEntry(val sortKey: String, val label: String, val value: Double, val priority: Int)
        val buckets = HashMap<LanuvMetricType, MutableMap<String, BucketEntry>>()

        urls.forEach { url ->
            val body = runCatching { httpGet(url) }.getOrNull() ?: return@forEach
            runCatching {
                val arr = JSONArray(body)
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val metric = LanuvMetricType.fromKey(obj.optInt("kmpkey", -1)) ?: continue
                    val value = parseNumericValue(obj) ?: continue
                    val metKey = obj.optInt("metkey", 99)
                    val freigabe = obj.optInt("freigabe", 0)
                    val prio = (if (metKey == 1) 10 else if (metKey == 2) 5 else 2) + freigabe

                    val mwBeginn = obj.optString("mw_beginn", "")
                    val mwEnde = obj.optString("mw_ende", "")
                    val bezug = obj.optString("mw_bezugszeit", "")

                    val (bucketKey, label) = when (range) {
                        LanuvTimeRange.DAYS_30 -> {
                            val d = if (mwBeginn.length >= 10) mwBeginn.substring(0, 10) else mwEnde.take(10)
                            val lbl = if (d.length >= 10) "${d.substring(8, 10)}.${d.substring(5, 7)}." else d
                            d to lbl
                        }
                        LanuvTimeRange.MONTHS_12 -> {
                            val ym = when {
                                bezug.length >= 7 -> bezug.substring(0, 7)
                                mwEnde.length >= 7 -> mwEnde.substring(0, 7)
                                else -> mwBeginn.take(7)
                            }
                            val lbl = if (ym.length >= 7) "${ym.substring(5, 7)}/${ym.substring(2, 4)}" else ym
                            ym to lbl
                        }
                        LanuvTimeRange.YEARS -> {
                            val y = when {
                                bezug.length >= 4 -> bezug.substring(0, 4)
                                mwBeginn.length >= 4 -> mwBeginn.substring(0, 4)
                                else -> mwEnde.take(4)
                            }
                            y to y
                        }
                        LanuvTimeRange.HOURS_24 -> mwEnde to mwEnde
                    }
                    if (bucketKey.isBlank()) continue
                    val mMap = buckets.getOrPut(metric) { LinkedHashMap() }
                    val prev = mMap[bucketKey]
                    if (prev == null || prio >= prev.priority) {
                        mMap[bucketKey] = BucketEntry(bucketKey, label, value, prio)
                    }
                }
            }
        }

        val maxPts = when (range) {
            LanuvTimeRange.DAYS_30 -> 31
            LanuvTimeRange.MONTHS_12 -> 12
            LanuvTimeRange.YEARS -> 25
            LanuvTimeRange.HOURS_24 -> 24
        }
        val result = buckets.mapValues { (_, mMap) ->
            mMap.values.sortedBy { it.sortKey }.takeLast(maxPts).map {
                LanuvHourlyPoint(it.sortKey, it.label, it.value)
            }
        }.filterValues { it.size >= 2 }

        if (result.isNotEmpty()) {
            historyCache[cacheKey] = nowMs to result
        }
        result
    }

    /**
     * Converts a LANUK NRW online station's 24h hourly or 30-day daily meteorological series
     * into standard [HistoryEntry] rows aligned with Aachen's climate station comparison charts.
     */
    suspend fun getClimateHistoryEntries(
        stationKey: Int,
        is30Days: Boolean
    ): List<HistoryEntry> = withContext(Dispatchers.IO) {
        val stations = getAachenStations()
        val station = stations.firstOrNull { it.key == stationKey } ?: return@withContext emptyList()
        if (station.isPassiveSampler) return@withContext emptyList()

        val seriesMap = if (is30Days) {
            getHistory(station, LanuvTimeRange.DAYS_30)
        } else {
            station.hourlyHistory
        }

        val tempByKey = seriesMap[LanuvMetricType.TEMP].orEmpty().associate { it.timestamp to it.value }
        val humByKey = seriesMap[LanuvMetricType.HUMIDITY].orEmpty().associate { it.timestamp to it.value }
        val presByKey = seriesMap[LanuvMetricType.PRESSURE].orEmpty().associate { it.timestamp to it.value }
        val windByKey = seriesMap[LanuvMetricType.WIND].orEmpty().associate { it.timestamp to it.value }
        val windDirByKey = seriesMap[LanuvMetricType.WIND_DIR].orEmpty().associate { it.timestamp to it.value }
        val radByKey = seriesMap[LanuvMetricType.RADIATION].orEmpty().associate { it.timestamp to it.value.coerceAtLeast(0.0) }
        val rainByKey = seriesMap[LanuvMetricType.RAIN].orEmpty().associate { it.timestamp to it.value }
        val pm10ByKey = seriesMap[LanuvMetricType.PM10].orEmpty().associate { it.timestamp to it.value }
        val pm25ByKey = seriesMap[LanuvMetricType.PM25].orEmpty().associate { it.timestamp to it.value }
        val no2ByKey = seriesMap[LanuvMetricType.NO2].orEmpty().associate { it.timestamp to it.value }

        val allKeys = LinkedHashSet<String>().apply {
            addAll(tempByKey.keys)
            addAll(humByKey.keys)
            addAll(presByKey.keys)
            addAll(windByKey.keys)
            addAll(windDirByKey.keys)
            addAll(radByKey.keys)
            addAll(rainByKey.keys)
            addAll(pm10ByKey.keys)
            addAll(pm25ByKey.keys)
            addAll(no2ByKey.keys)
        }
        if (allKeys.isEmpty()) return@withContext emptyList()

        val dayFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }

        allKeys.mapNotNull { tsKey ->
            val timeMs = if (is30Days) {
                runCatching { dayFmt.parse(tsKey.take(10))?.time }.getOrNull()
            } else {
                mezTimestampToEpochMillis(tsKey)?.let { rawMs ->
                    ((rawMs + 1800_000L) / 3600_000L) * 3600_000L
                }
            } ?: return@mapNotNull null

            HistoryEntry(
                time = timeMs,
                temperature = tempByKey[tsKey],
                humidity = humByKey[tsKey],
                pressure = presByKey[tsKey],
                windSpeed = windByKey[tsKey],
                windDirDeg = windDirByKey[tsKey],
                solarRadiation = radByKey[tsKey],
                rainMm = rainByKey[tsKey],
                pm10 = pm10ByKey[tsKey],
                pm25 = pm25ByKey[tsKey],
                no2 = no2ByKey[tsKey]
            )
        }.sortedBy { it.time }
    }

    /**
     * Fetches latest annual lab measurements (Benzol, Toluol, Ruß EC, BaP, heavy metals)
     * and PM10 exceedance days per year for online stations (AABU, VACW).
     */
    suspend fun getAnnualLabSummary(stationKey: Int): LanuvAnnualSummary = withContext(Dispatchers.IO) {
        val nowMs = System.currentTimeMillis()
        annualSummaryCache[stationKey]?.let { (ts, summary) ->
            if (nowMs - ts < 30L * 60L * 1000L) return@withContext summary
        }

        val curYear = SimpleDateFormat("yyyy", Locale.US).format(Date(nowMs)).toIntOrNull() ?: 2026
        val startYear = curYear - 3
        val labKmpKeys = LanuvMetricType.labMetrics.joinToString(",") { it.kmpKey.toString() }

        val labRaw = runCatching {
            httpGet(
                "https://luftqualitaet.nrw.de/api/jahresmittelwerte.php" +
                    "?station=$stationKey&komponente=$labKmpKeys&beginn=$startYear&ende=$curYear&index=obj"
            )
        }.getOrNull()

        val pm10Raw = runCatching {
            httpGet(
                "https://luftqualitaet.nrw.de/api/pm10uetage.php" +
                    "?station=$stationKey&beginn=$startYear&ende=$curYear&index=obj"
            )
        }.getOrNull()

        val latestLabByMetric = LinkedHashMap<LanuvMetricType, LanuvLabAnnualValue>()
        if (labRaw != null) {
            runCatching {
                val arr = JSONArray(labRaw)
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val metric = LanuvMetricType.fromKey(obj.optInt("kmpkey", -1)) ?: continue
                    val year = obj.optString("mw_bezugszeit", obj.optString("mw_beginn", "")).take(4)
                    if (year.length != 4) continue
                    val value = parseNumericValue(obj) ?: continue
                    val existing = latestLabByMetric[metric]
                    if (existing == null || year >= existing.year) {
                        latestLabByMetric[metric] = LanuvLabAnnualValue(
                            metric = metric,
                            year = year,
                            displayValue = "${formatMetricNumber(value, metric.minDecimals)} ${metric.unit}"
                        )
                    }
                }
            }
        }

        val pm10ByYear = LinkedHashMap<String, Int>()
        if (pm10Raw != null) {
            runCatching {
                val arr = JSONArray(pm10Raw)
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val year = obj.optString("mw_bezugszeit", obj.optString("mw_beginn", "")).take(4)
                    if (year.length != 4) continue
                    val days = obj.optInt("anzahl", -1)
                    if (days >= 0) {
                        val prev = pm10ByYear[year]
                        if (prev == null || days > prev) pm10ByYear[year] = days
                    }
                }
            }
        }

        val summary = LanuvAnnualSummary(
            labValues = LanuvMetricType.labMetrics.mapNotNull { latestLabByMetric[it] },
            pm10Exceedances = pm10ByYear.entries
                .sortedByDescending { it.key }
                .take(3)
                .map { LanuvPm10Exceedance(it.key, it.value) }
        )
        annualSummaryCache[stationKey] = nowMs to summary
        summary
    }
}
