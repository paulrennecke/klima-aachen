package de.paulrennecke.klimaaachen

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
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
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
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
    val isPinned: Boolean = false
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
        "yyyy-MM-dd'T'HH:mm:ss'Z'"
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
    val solarRadiation: Double? = null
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
    val DEFAULT_LOCATION = 50.7753 to 6.0839

    private fun prefs(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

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
    fun setWidgetShowAverage(c: Context, v: Boolean) {
        prefs(c).edit().putBoolean("widgetShowAverage", v).commit()
    }

    fun isWidgetShowAverage(c: Context): Boolean =
        prefs(c).getBoolean("widgetShowAverage", true)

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

    // --- Map Color Scale & Relative Gradient Overlay ---
    fun isMapRelativeScale(c: Context): Boolean =
        prefs(c).getBoolean("mapRelativeScale", false)

    @SuppressLint("ApplySharedPref")
    fun setMapRelativeScale(c: Context, relative: Boolean) {
        prefs(c).edit().putBoolean("mapRelativeScale", relative).commit()
    }

    fun isMapGradientOverlayEnabled(c: Context): Boolean =
        prefs(c).getBoolean("mapGradientOverlayEnabled", false)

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

    // --- Switchable Launcher App Icon ---
    fun appIconStyle(c: Context): AppIconStyle {
        val pm = c.packageManager
        val expressiveState = pm.getComponentEnabledSetting(
            ComponentName(c.packageName, "${c.packageName}.${AppIconStyle.EXPRESSIVE.aliasName}")
        )
        if (expressiveState == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
            return AppIconStyle.EXPRESSIVE
        }
        val classicState = pm.getComponentEnabledSetting(
            ComponentName(c.packageName, "${c.packageName}.${AppIconStyle.CLASSIC.aliasName}")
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
        val enableTarget = ComponentName(c.packageName, "${c.packageName}.${style.aliasName}")
        pm.setComponentEnabledSetting(
            enableTarget,
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP
        )
        AppIconStyle.entries.filter { it != style }.forEach { other ->
            val disableTarget = ComponentName(c.packageName, "${c.packageName}.${other.aliasName}")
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
            .remove("widgetShowAverage")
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
            .remove("mapRelativeScale")
            .remove("mapGradientOverlayEnabled")
            .remove("darkMapEnabled")
            .remove("mapThemeMode")
            .remove("mapMarkerTextMode")
            .remove("mapBaseLayer")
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
        val all = allStations(c)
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
        val extraPinned = sortedAll.filter { it.isPinned && !nearestNames.contains(it.name) }

        val trends = if (showTrend) temperatureTrends(c, nearestStations + extraPinned) else emptyMap()
        val avgTrend = if (showTrend) {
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
            showAverage = showAverage,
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
        val ds = getHistoryDataset(is30Days = false)
        return if (stationName == CITY_AVERAGE_KEY) ds.cityAverage else ds.byStation[stationName].orEmpty()
    }

    suspend fun getHistory30Days(stationName: String): List<HistoryEntry> {
        val ds = getHistoryDataset(is30Days = true)
        return if (stationName == CITY_AVERAGE_KEY) ds.cityAverage else ds.byStation[stationName].orEmpty()
    }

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

object KlimaAlertNotifier {
    private const val CHANNEL_ID = "klima_alerts"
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
                description = "Warnungen bei Hitze, Frost oder starken Windböen im Aachener Klimamessnetz"
            }
            nm.createNotificationChannel(channel)
        }
    }

    @SuppressLint("MissingPermission")
    fun checkAndNotify(ctx: Context) {
        if (!KlimaStore.isAlertsEnabled(ctx) || !hasNotificationPermission(ctx)) return
        ensureChannel(ctx)

        val state = KlimaStore.widgetDisplayState(ctx, useFallback = KlimaStore.isUseFallback(ctx))
        val now = System.currentTimeMillis()
        val monitored = (state.nearestStations + state.extraPinned)
            .filter { !it.isStale(now) }
            .ifEmpty { state.nearestStations + state.extraPinned }
        if (monitored.isEmpty()) return

        fun postAlert(key: String, notifId: Int, title: String, body: String, stationName: String) {
            val last = KlimaStore.lastAlertTimeMs(ctx, key)
            if ((now - last) < COOLDOWN_MS) return
            KlimaStore.setLastAlertTimeMs(ctx, key, now)

            val intent = Intent(ctx, MainActivity::class.java).apply {
                action = MainActivity.ACTION_OPEN_STATION
                putExtra(MainActivity.EXTRA_STATION_NAME, stationName)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            val pi = PendingIntent.getActivity(
                ctx,
                notifId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notification = NotificationCompat.Builder(ctx, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_manual_pin)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(pi)
                .build()
            runCatching {
                NotificationManagerCompat.from(ctx).notify(notifId, notification)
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
