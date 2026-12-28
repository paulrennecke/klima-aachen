package de.paulrennecke.klimaaachen

import android.Manifest
import android.annotation.SuppressLint
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Point
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.core.net.toUri
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Gradient
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Storm
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Umbrella
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter as ComposeColorFilter
import androidx.compose.ui.graphics.ColorMatrix as ComposeColorMatrix
import androidx.compose.ui.graphics.Path as ComposePath
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.osmdroid.api.IMapController
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.tileprovider.MapTileProviderBase
import org.osmdroid.tileprovider.MapTileProviderBasic
import org.osmdroid.tileprovider.ReusableBitmapDrawable
import org.osmdroid.tileprovider.tilesource.ITileSource
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.util.MapTileAreaBorderComputer
import org.osmdroid.util.MapTileAreaZoomComputer
import org.osmdroid.util.MapTileIndex
import org.osmdroid.util.RectL
import org.osmdroid.util.TileLooper
import org.osmdroid.util.TileSystem
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.Projection
import org.osmdroid.views.overlay.FolderOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Overlay
import org.osmdroid.views.overlay.Polyline
import org.osmdroid.views.overlay.TilesOverlay
import java.io.File
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlin.math.tan

class MainActivity : ComponentActivity() {

    companion object {
        const val ACTION_OPEN_STATION = "de.paulrennecke.klimaaachen.OPEN_STATION"
        const val EXTRA_STATION_NAME = "station_name"
        const val ACTION_OPEN_LOCATION = "de.paulrennecke.klimaaachen.OPEN_LOCATION"
        const val EXTRA_USE_MANUAL = "use_manual"
        const val ACTION_OPEN_SETTINGS = "de.paulrennecke.klimaaachen.OPEN_SETTINGS"
        const val EXTRA_WIDGET_ID = "widget_id"
    }

    private var permissionTrigger by mutableIntStateOf(0)
    private var showBackgroundLocationDisclosure by mutableStateOf(false)
    private var pendingIntent by mutableStateOf<Intent?>(null)
    private var intentSeq by mutableIntStateOf(0)

    private val backgroundLocationLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        permissionTrigger++
        UpdateWorker.schedule(this)
        UpdateWorker.refreshNow(this)
    }

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        permissionTrigger++
        UpdateWorker.schedule(this)
        UpdateWorker.refreshNow(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            hasLocationPermission() &&
            !hasBackgroundLocationPermission() &&
            !KlimaStore.hasShownBackgroundLocationPrompt(this)
        ) {
            showBackgroundLocationDisclosure = true
        }
    }

    private fun hasLocationPermission(): Boolean =
        checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    private fun hasBackgroundLocationPermission(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            checkSelfPermission(Manifest.permission.ACCESS_BACKGROUND_LOCATION) == PackageManager.PERMISSION_GRANTED
        } else {
            hasLocationPermission()
        }

    @SuppressLint("MissingPermission")
    private fun requestCurrentGpsLocation(onLocation: (GeoPoint) -> Unit) {
        if (!hasLocationPermission()) return

        val fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        fusedLocationClient.lastLocation.addOnSuccessListener { last ->
            val fallback = last ?: LocationHelper.lastKnownFromLocationManager(this)
            fallback?.let { onLocation(GeoPoint(it.latitude, it.longitude)) }
        }

        try {
            fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                .addOnSuccessListener { location ->
                    location?.let { onLocation(GeoPoint(it.latitude, it.longitude)) }
                }
        } catch (e: SecurityException) {
            e.printStackTrace()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingIntent = intent
        intentSeq++
    }

    @OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        pendingIntent = intent

        val osmConfig = Configuration.getInstance()
        osmConfig.load(this, getSharedPreferences("osmdroid", Context.MODE_PRIVATE))
        osmConfig.userAgentValue = packageName
        osmConfig.cacheMapTileCount = 128.toShort()
        osmConfig.cacheMapTileOvershoot = 48.toShort()
        osmConfig.animationSpeedDefault = 300
        osmConfig.animationSpeedShort = 200

        val initialManual = KlimaStore.manualLocationOrDefault(this).let { GeoPoint(it.first, it.second) }
        val initialGps = KlimaStore.gpsLocation(this)?.let { GeoPoint(it.first, it.second) }
        val initialMapCenter = initialGps ?: initialManual

        setContent {
            KlimaTheme {
                val scope = rememberCoroutineScope()
                remember { StationIgnores.refresh(this@MainActivity) }

                var rawStations by remember { mutableStateOf(KlimaStore.allStations(this@MainActivity)) }
                var selectedStation by remember { mutableStateOf<Sensor?>(null) }
                var showBottomSheet by remember { mutableStateOf(false) }
                var nearestStationCount by remember { mutableIntStateOf(KlimaStore.nearestStationCount(this@MainActivity)) }

                var manualLocation by remember { mutableStateOf(initialManual) }
                var editingLocation by remember { mutableStateOf(initialManual) }
                var gpsLocation by remember { mutableStateOf(initialGps) }
                var hasCenteredOnInitialGps by remember { mutableStateOf(initialGps != null) }

                var isEditingLocation by remember { mutableStateOf(false) }
                var editingTargetWidgetId by remember { mutableStateOf<Int?>(null) }
                var returnToSettingsAfterEdit by remember { mutableStateOf(false) }
                var widgetPinsVersion by remember { mutableIntStateOf(0) }
                var showSettings by remember { mutableStateOf(false) }
                var settingsTargetWidgetId by remember { mutableStateOf<Int?>(null) }
                var settingsInitialTab by remember { mutableIntStateOf(0) }
                var settingsOpenSeq by remember { mutableIntStateOf(0) }
                var showInfo by remember { mutableStateOf(false) }
                var showStationList by remember { mutableStateOf(false) }
                var showOverviewSheet by remember { mutableStateOf(false) }
                var mapMetric by remember { mutableStateOf(MapMetric.TEMPERATURE) }
                var mapRelativeScale by remember { mutableStateOf(KlimaStore.isMapRelativeScale(this@MainActivity)) }
                var mapGradientOverlay by remember { mutableStateOf(KlimaStore.isMapGradientOverlayEnabled(this@MainActivity)) }
                var mapThemeMode by remember { mutableStateOf(KlimaStore.mapThemeMode(this@MainActivity)) }
                val systemDarkTheme = isSystemInDarkTheme()
                val darkMapEnabled = when (mapThemeMode) {
                    MapThemeMode.AUTO -> systemDarkTheme
                    MapThemeMode.LIGHT -> false
                    MapThemeMode.DARK -> true
                }
                var mapMarkerTextMode by remember { mutableStateOf(KlimaStore.mapMarkerTextMode(this@MainActivity)) }
                var missingMetricDisplayMode by remember { mutableStateOf(KlimaStore.missingMetricDisplayMode(this@MainActivity)) }
                var mapBaseLayer by remember { mutableStateOf(KlimaStore.mapBaseLayer(this@MainActivity)) }
                var mapKlimanetzEnabled by remember { mutableStateOf(KlimaStore.isMapKlimanetzEnabled(this@MainActivity)) }
                var mapLocationMarkersEnabled by remember { mutableStateOf(KlimaStore.isMapLocationMarkersEnabled(this@MainActivity)) }
                var mapTreeOverlay by remember { mutableStateOf(KlimaStore.isMapTreeOverlayEnabled(this@MainActivity)) }
                var mapDistrictOverlay by remember { mutableStateOf(KlimaStore.isMapDistrictOverlayEnabled(this@MainActivity)) }
                var mapAirQualityEnabled by remember { mutableStateOf(KlimaStore.isMapAirQualityEnabled(this@MainActivity)) }
                var mapPassiveNo2Enabled by remember { mutableStateOf(KlimaStore.isMapPassiveNo2Enabled(this@MainActivity)) }
                var mapRwthPhysikEnabled by remember { mutableStateOf(KlimaStore.isMapRwthPhysikEnabled(this@MainActivity)) }
                var mapDwdEnabled by remember { mutableStateOf(KlimaStore.isMapDwdEnabled(this@MainActivity)) }
                var mapEdkaEnabled by remember { mutableStateOf(KlimaStore.isMapEdkaEnabled(this@MainActivity)) }
                var mapCommunityEnabled by remember { mutableStateOf(KlimaStore.isMapCommunityEnabled(this@MainActivity)) }
                var mapMannheimEnabled by remember { mutableStateOf(KlimaStore.isMapMannheimEnabled(this@MainActivity)) }
                val enabledStationSources = buildSet {
                    if (mapKlimanetzEnabled) add(StationSourceFilter.KLIMANETZ)
                    if (mapRwthPhysikEnabled) add(StationSourceFilter.RWTH)
                    if (mapDwdEnabled) add(StationSourceFilter.DWD)
                    if (mapEdkaEnabled) add(StationSourceFilter.EDKA)
                    if (mapAirQualityEnabled || mapPassiveNo2Enabled) add(StationSourceFilter.NRW)
                    if (mapCommunityEnabled) add(StationSourceFilter.COMMUNITY)
                    if (mapMannheimEnabled) add(StationSourceFilter.MANNHEIM)
                    removeAll { StationIgnores.isSourceRemoved(it.name) }
                }
                // Shared by the map layer menu and the station list so both stay in sync
                fun setStationSourceEnabled(source: StationSourceFilter, enabled: Boolean) {
                    val ctx = this@MainActivity
                    when (source) {
                        StationSourceFilter.KLIMANETZ -> { mapKlimanetzEnabled = enabled; KlimaStore.setMapKlimanetzEnabled(ctx, enabled) }
                        StationSourceFilter.RWTH -> { mapRwthPhysikEnabled = enabled; KlimaStore.setMapRwthPhysikEnabled(ctx, enabled) }
                        StationSourceFilter.DWD -> { mapDwdEnabled = enabled; KlimaStore.setMapDwdEnabled(ctx, enabled) }
                        StationSourceFilter.EDKA -> { mapEdkaEnabled = enabled; KlimaStore.setMapEdkaEnabled(ctx, enabled) }
                        StationSourceFilter.NRW -> {
                            mapAirQualityEnabled = enabled
                            mapPassiveNo2Enabled = enabled
                            KlimaStore.setMapAirQualityEnabled(ctx, enabled)
                            KlimaStore.setMapPassiveNo2Enabled(ctx, enabled)
                        }
                        StationSourceFilter.COMMUNITY -> { mapCommunityEnabled = enabled; KlimaStore.setMapCommunityEnabled(ctx, enabled) }
                        StationSourceFilter.MANNHEIM -> { mapMannheimEnabled = enabled; KlimaStore.setMapMannheimEnabled(ctx, enabled) }
                        StationSourceFilter.ALL -> Unit
                    }
                }
                fun setAllStationSourcesEnabled(enabled: Boolean) {
                    StationSourceFilter.entries.forEach { setStationSourceEnabled(it, enabled) }
                }
                val aachenDistricts by produceState(initialValue = emptyList<AachenDistrict>()) {
                    value = withContext(Dispatchers.IO) { AachenDistricts.load(this@MainActivity) }
                }
                var rawAirQualityStations by remember { mutableStateOf(KlimaStore.airQualityStations(this@MainActivity)) }
                var selectedAirQualityStation by remember { mutableStateOf<LanuvAirQualityStation?>(null) }
                var rawRwthPhysikStation by remember { mutableStateOf(KlimaStore.rwthPhysikStation(this@MainActivity)) }
                var selectedRwthPhysikStation by remember { mutableStateOf<RwthPhysikStation?>(null) }
                var rawRwthKlimageoStations by remember {
                    mutableStateOf(
                        RwthKlimageoStationId.entries.map { id ->
                            KlimaStore.rwthKlimageoStation(this@MainActivity, id) ?: RwthKlimageoStation(stationId = id)
                        }
                    )
                }
                var selectedRwthKlimageoStation by remember { mutableStateOf<RwthKlimageoStation?>(null) }
                var rawDwdOrsbachStation by remember { mutableStateOf(KlimaStore.dwdOrsbachStation(this@MainActivity)) }
                var selectedDwdOrsbachStation by remember { mutableStateOf<DwdOrsbachStation?>(null) }
                var rawEdkaStation by remember { mutableStateOf(KlimaStore.edkaStation(this@MainActivity)) }
                var selectedEdkaStation by remember { mutableStateOf<EdkaStation?>(null) }
                var dwdAlerts by remember { mutableStateOf<List<DwdAlert>>(emptyList()) }
                var inAppDwdAlertsEnabled by remember { mutableStateOf(KlimaStore.isInAppDwdAlertsEnabled(this@MainActivity)) }
                var dismissedDwdAlertIds by remember { mutableStateOf(KlimaStore.dismissedDwdAlertIds(this@MainActivity)) }
                val visibleDwdAlerts = remember(dwdAlerts, inAppDwdAlertsEnabled, dismissedDwdAlertIds) {
                    if (!inAppDwdAlertsEnabled) emptyList()
                    else dwdAlerts.filterNot { it.id in dismissedDwdAlertIds }
                }
                var showDwdAlertsSheet by remember { mutableStateOf(false) }

                fun dismissDwdAlert(alert: DwdAlert) {
                    KlimaStore.dismissDwdAlert(this@MainActivity, alert.id)
                    val nextDismissed = KlimaStore.dismissedDwdAlertIds(this@MainActivity)
                    dismissedDwdAlertIds = nextDismissed
                    KlimaAlertNotifier.cancelDwdNotification(this@MainActivity)
                    Toast.makeText(this@MainActivity, "Warnung ausgeblendet", Toast.LENGTH_SHORT).show()
                    if (dwdAlerts.none { it.id !in nextDismissed }) {
                        showDwdAlertsSheet = false
                    }
                }
                var dwdHealth by remember { mutableStateOf<DwdHealthSummary?>(null) }
                var timelineEnabled by remember { mutableStateOf(false) }
                var timelineRange by remember { mutableStateOf(MapTimelineRange.HOURS_24) }
                var timelineDataset24h by remember { mutableStateOf<MapTimelineDataset?>(null) }
                var timelineDataset30d by remember { mutableStateOf<MapTimelineDataset?>(null) }
                var timelineLoading by remember { mutableStateOf(false) }
                var timelineIndex by remember { mutableIntStateOf(0) }
                var timelinePlaying by remember { mutableStateOf(false) }
                var rawCommunityStations by remember { mutableStateOf<List<CommunitySensorStation>>(emptyList()) }
                var selectedCommunityStation by remember { mutableStateOf<CommunitySensorStation?>(null) }
                var rawMannheimStations by remember { mutableStateOf<List<MannheimClimateStation>>(emptyList()) }
                var mannheimExtraSensors by remember { mutableStateOf<List<MannheimUnloadedSensor>>(emptyList()) }
                var selectedMannheimStation by remember { mutableStateOf<MannheimClimateStation?>(null) }
                var showCityComparisonSheet by remember { mutableStateOf(false) }
                var isMapNearMannheim by remember { mutableStateOf(false) }
                var ignoreVersion by remember { mutableIntStateOf(0) }
                var overviewUseManualPin by remember { mutableStateOf(KlimaStore.overviewUseManualPin(this@MainActivity)) }
                val overviewManualPin = overviewUseManualPin || gpsLocation == null
                var showIgnoreSheet by remember { mutableStateOf(false) }
                var ignoreFocusName by remember { mutableStateOf<String?>(null) }
                // Stations/values the user chose to ignore are removed here once, so every consumer below sees clean data
                val stations = remember(rawStations, ignoreVersion) {
                    if (StationIgnores.isSourceRemoved("KLIMANETZ")) emptyList() else rawStations.mapNotNull { it.maskedForIgnores() }
                }
                val airQualityStations = remember(rawAirQualityStations, ignoreVersion) {
                    if (StationIgnores.isSourceRemoved("NRW")) emptyList()
                    else rawAirQualityStations.filterNot { StationIgnores.isStationIgnored(it.name) }
                }
                val rwthPhysikStation = remember(rawRwthPhysikStation, ignoreVersion) {
                    rawRwthPhysikStation?.takeUnless { StationIgnores.isSourceRemoved("RWTH") || StationIgnores.isStationIgnored(it.name) }
                }
                val rwthKlimageoStations = remember(rawRwthKlimageoStations, ignoreVersion) {
                    if (StationIgnores.isSourceRemoved("RWTH")) emptyList()
                    else rawRwthKlimageoStations.filterNot { StationIgnores.isStationIgnored(it.name) }
                }
                val dwdOrsbachStation = remember(rawDwdOrsbachStation, ignoreVersion) {
                    rawDwdOrsbachStation?.takeUnless { StationIgnores.isSourceRemoved("DWD") || StationIgnores.isStationIgnored(it.name) }
                }
                val edkaStation = remember(rawEdkaStation, ignoreVersion) {
                    rawEdkaStation?.takeUnless { StationIgnores.isSourceRemoved("EDKA") || StationIgnores.isStationIgnored(it.name) }
                }
                val communityStations = remember(rawCommunityStations, ignoreVersion) {
                    if (StationIgnores.isSourceRemoved("COMMUNITY")) emptyList()
                    else rawCommunityStations.filterNot { StationIgnores.isStationIgnored(it.displayName) }
                }
                val mannheimStations = remember(rawMannheimStations, ignoreVersion) {
                    if (StationIgnores.isSourceRemoved("MANNHEIM")) emptyList()
                    else rawMannheimStations.filterNot { StationIgnores.isStationIgnored(it.displayName) }
                }
                var pinnedStationNames by remember { mutableStateOf(KlimaStore.pinnedStations(this@MainActivity)) }
                var isPinEditCameraSettling by remember { mutableStateOf(false) }
                var pinFocusJob by remember { mutableStateOf<Job?>(null) }
                var showMapScaleCard by remember { mutableStateOf(false) }
                var showMapPickerCard by remember { mutableStateOf(false) }
                var overviewStationCount by remember { mutableIntStateOf(KlimaStore.overviewStationCount(this@MainActivity)) }
                var mapViewRef by remember { mutableStateOf<MapView?>(null) }
                var mapController by remember { mutableStateOf<IMapController?>(null) }

                var availableUpdate by remember { mutableStateOf<UpdateCheckResult.UpdateAvailable?>(null) }
                var showUpdateDialog by remember { mutableStateOf(false) }
                var isCheckingUpdate by remember { mutableStateOf(false) }

                fun checkForUpdatesManually() {
                    if (!BuildConfig.ENABLE_IN_APP_UPDATER) return
                    if (isCheckingUpdate) return
                    scope.launch {
                        isCheckingUpdate = true
                        try {
                            when (val res = AppUpdater.checkForUpdate(this@MainActivity)) {
                                is UpdateCheckResult.UpdateAvailable -> {
                                    availableUpdate = res
                                    showUpdateDialog = true
                                }
                                is UpdateCheckResult.UpToDate -> {
                                    availableUpdate = null
                                    val beta = res.availablePreRelease
                                    Toast.makeText(
                                        this@MainActivity,
                                        if (beta != null) {
                                            "App ist aktuell (v${res.currentVersion}). Neuere Vorabversion v${beta.versionName} verfügbar – siehe App-Updates."
                                        } else {
                                            "App ist aktuell (v${res.currentVersion})."
                                        },
                                        if (beta != null) Toast.LENGTH_LONG else Toast.LENGTH_SHORT
                                    ).show()
                                }
                                is UpdateCheckResult.NoReleaseYet -> {
                                    val beta = res.availablePreRelease
                                    Toast.makeText(
                                        this@MainActivity,
                                        if (beta != null) {
                                            "Noch keine stabile Version verfügbar. Vorabversion v${beta.versionName} gefunden – siehe App-Updates."
                                        } else {
                                            "Noch kein GitHub-Release verfügbar (v${res.currentVersion})."
                                        },
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                                is UpdateCheckResult.Error -> {
                                    Toast.makeText(
                                        this@MainActivity,
                                        "Update-Prüfung fehlgeschlagen: ${res.message}",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            }
                        } finally {
                            isCheckingUpdate = false
                        }
                    }
                }

                var lastRefreshMs by remember { mutableLongStateOf(KlimaStore.updated(this@MainActivity)) }
                var isRefreshingStations by remember { mutableStateOf(false) }

                fun refreshStations(manual: Boolean = false) {
                    if (isRefreshingStations) return
                    scope.launch {
                        isRefreshingStations = true
                        try {
                            val ref = gpsLocation ?: manualLocation
                            val fetched = KlimaApi.getAllStations(this@MainActivity, ref.latitude, ref.longitude)
                            if (fetched.isNotEmpty()) {
                                rawStations = fetched
                                selectedStation = selectedStation?.let { current ->
                                    fetched.find { it.name == current.name } ?: current
                                }
                                if (manual) {
                                    KlimaApi.invalidateHistoryCache()
                                    timelineDataset24h = null
                                    timelineDataset30d = null
                                }
                                withContext(Dispatchers.IO) {
                                    KlimaStore.saveAllStations(this@MainActivity, fetched)
                                }
                                lastRefreshMs = System.currentTimeMillis()
                                SensorWidget.syncAndUpdateAll(this@MainActivity)
                            }
                            launch {
                                val aq = LanuvApi.getAachenStations(forceRefresh = manual)
                                if (aq.isNotEmpty()) {
                                    rawAirQualityStations = aq
                                    selectedAirQualityStation = selectedAirQualityStation?.let { cur ->
                                        aq.find { it.key == cur.key } ?: cur
                                    }
                                    val pinnedNow = KlimaStore.pinnedStations(this@MainActivity)
                                    val nrwLive = aq.filter { it.hasClimateData }.map {
                                        it.toClimateSensor(ref.latitude, ref.longitude, isPinned = it.name in pinnedNow)
                                    }
                                    withContext(Dispatchers.IO) {
                                        KlimaStore.saveAirQualityStations(this@MainActivity, aq)
                                        if (nrwLive.isNotEmpty()) {
                                            KlimaStore.saveNrwClimateSensors(this@MainActivity, nrwLive)
                                        }
                                    }
                                    if (nrwLive.any { it.isPinned }) {
                                        SensorWidget.syncAndUpdateAll(this@MainActivity)
                                    }
                                }
                            }
                            if (!StationIgnores.isSourceRemoved("RWTH")) {
                                launch {
                                    val rwth = RwthPhysikApi.getCurrentStation(forceRefresh = manual)
                                    if (rwth != null) {
                                        rawRwthPhysikStation = rwth
                                        selectedRwthPhysikStation = selectedRwthPhysikStation?.let { rwth }
                                        withContext(Dispatchers.IO) {
                                            KlimaStore.saveRwthPhysikStation(this@MainActivity, rwth)
                                        }
                                        if (rwth.name in KlimaStore.pinnedStations(this@MainActivity)) {
                                            SensorWidget.syncAndUpdateAll(this@MainActivity)
                                        }
                                    }
                                }
                            }
                            if (!StationIgnores.isSourceRemoved("DWD")) {
                                launch {
                                    val dwd = DwdOrsbachApi.getCurrentStation(forceRefresh = manual)
                                    if (dwd != null) {
                                        rawDwdOrsbachStation = dwd
                                        selectedDwdOrsbachStation = selectedDwdOrsbachStation?.let { dwd }
                                        withContext(Dispatchers.IO) {
                                            KlimaStore.saveDwdOrsbachStation(this@MainActivity, dwd)
                                        }
                                        if (dwd.name in KlimaStore.pinnedStations(this@MainActivity)) {
                                            SensorWidget.syncAndUpdateAll(this@MainActivity)
                                        }
                                    }
                                }
                            }
                            if (!StationIgnores.isSourceRemoved("EDKA")) {
                                launch {
                                    val edka = EdkaApi.getCurrentStation(forceRefresh = manual)
                                    if (edka != null) {
                                        rawEdkaStation = edka
                                        selectedEdkaStation = selectedEdkaStation?.let { edka }
                                        withContext(Dispatchers.IO) {
                                            KlimaStore.saveEdkaStation(this@MainActivity, edka)
                                        }
                                        if (edka.name in KlimaStore.pinnedStations(this@MainActivity)) {
                                            SensorWidget.syncAndUpdateAll(this@MainActivity)
                                        }
                                    }
                                }
                            }
                            launch {
                                dwdAlerts = DwdAlertsApi.getAachenAlerts(forceRefresh = manual)
                            }
                            launch {
                                DwdHealthApi.getHealthSummary(forceRefresh = manual)?.let { dwdHealth = it }
                            }
                            if (!StationIgnores.isSourceRemoved("RWTH")) {
                                RwthKlimageoStationId.entries.forEach { stationId ->
                                    launch {
                                        val fetchedGeo = RwthKlimageoApi.getStation(stationId, forceRefresh = manual)
                                        if (fetchedGeo.hasAnyReading) {
                                            rawRwthKlimageoStations = rawRwthKlimageoStations.map {
                                                if (it.stationId == stationId) fetchedGeo else it
                                            }
                                            selectedRwthKlimageoStation = selectedRwthKlimageoStation?.let { cur ->
                                                if (cur.stationId == stationId) fetchedGeo else cur
                                            }
                                            withContext(Dispatchers.IO) {
                                                KlimaStore.saveRwthKlimageoStation(this@MainActivity, fetchedGeo)
                                            }
                                            if (fetchedGeo.name in KlimaStore.pinnedStations(this@MainActivity)) {
                                                SensorWidget.syncAndUpdateAll(this@MainActivity)
                                            }
                                        }
                                    }
                                }
                            }
                            if (!StationIgnores.isSourceRemoved("COMMUNITY") && (mapCommunityEnabled || communityStations.isNotEmpty())) {
                                launch {
                                    val sc = SensorCommunityApi.getAachenStations(forceRefresh = manual)
                                    if (sc.isNotEmpty()) rawCommunityStations = sc
                                }
                            }
                            if (!StationIgnores.isSourceRemoved("MANNHEIM") && (mapMannheimEnabled || mannheimStations.isNotEmpty())) {
                                launch {
                                    val ma = MannheimClimateApi.getStations(forceRefresh = manual)
                                    if (ma.isNotEmpty()) rawMannheimStations = ma
                                    val extras = MannheimClimateApi.getExtraSensors()
                                    if (extras.isNotEmpty()) mannheimExtraSensors = extras
                                }
                            }
                        } catch (e: Exception) {
                            e.printStackTrace()
                            if (manual) {
                                Toast.makeText(
                                    this@MainActivity,
                                    "Aktualisierung fehlgeschlagen: ${e.localizedMessage ?: "Fehler"}",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        } finally {
                            isRefreshingStations = false
                        }
                    }
                }

                // Load external LANUK NRW & RWTH Physikzentrum stations in parallel on startup
                LaunchedEffect(Unit) {
                    launch {
                        val aq = LanuvApi.getAachenStations()
                        if (aq.isNotEmpty()) {
                            rawAirQualityStations = aq
                            val ref = gpsLocation ?: manualLocation
                            val pinnedNow = KlimaStore.pinnedStations(this@MainActivity)
                            val nrwLive = aq.filter { it.hasClimateData }.map {
                                it.toClimateSensor(ref.latitude, ref.longitude, isPinned = it.name in pinnedNow)
                            }
                            withContext(Dispatchers.IO) {
                                KlimaStore.saveAirQualityStations(this@MainActivity, aq)
                                if (nrwLive.isNotEmpty()) {
                                    KlimaStore.saveNrwClimateSensors(this@MainActivity, nrwLive)
                                }
                            }
                        }
                    }
                    if (!StationIgnores.isSourceRemoved("RWTH")) {
                        launch {
                            val rwth = RwthPhysikApi.getCurrentStation()
                            if (rwth != null) {
                                rawRwthPhysikStation = rwth
                                withContext(Dispatchers.IO) {
                                    KlimaStore.saveRwthPhysikStation(this@MainActivity, rwth)
                                }
                                if (rwth.name in KlimaStore.pinnedStations(this@MainActivity)) {
                                    SensorWidget.syncAndUpdateAll(this@MainActivity)
                                }
                            }
                        }
                    }
                    if (!StationIgnores.isSourceRemoved("DWD")) {
                        launch {
                            val dwd = DwdOrsbachApi.getCurrentStation()
                            if (dwd != null) {
                                rawDwdOrsbachStation = dwd
                                withContext(Dispatchers.IO) {
                                    KlimaStore.saveDwdOrsbachStation(this@MainActivity, dwd)
                                }
                                if (dwd.name in KlimaStore.pinnedStations(this@MainActivity)) {
                                    SensorWidget.syncAndUpdateAll(this@MainActivity)
                                }
                            }
                        }
                    }
                    if (!StationIgnores.isSourceRemoved("EDKA")) {
                        launch {
                            val edka = EdkaApi.getCurrentStation()
                            if (edka != null) {
                                rawEdkaStation = edka
                                withContext(Dispatchers.IO) {
                                    KlimaStore.saveEdkaStation(this@MainActivity, edka)
                                }
                                if (edka.name in KlimaStore.pinnedStations(this@MainActivity)) {
                                    SensorWidget.syncAndUpdateAll(this@MainActivity)
                                }
                            }
                        }
                    }
                    launch {
                        dwdAlerts = DwdAlertsApi.getAachenAlerts()
                    }
                    launch {
                        DwdHealthApi.getHealthSummary()?.let { dwdHealth = it }
                    }
                    if (!StationIgnores.isSourceRemoved("RWTH")) {
                        RwthKlimageoStationId.entries.forEach { stationId ->
                            launch {
                                val fetchedGeo = RwthKlimageoApi.getStation(stationId)
                                if (fetchedGeo.hasAnyReading) {
                                    rawRwthKlimageoStations = rawRwthKlimageoStations.map {
                                        if (it.stationId == stationId) fetchedGeo else it
                                    }
                                    withContext(Dispatchers.IO) {
                                        KlimaStore.saveRwthKlimageoStation(this@MainActivity, fetchedGeo)
                                    }
                                    if (fetchedGeo.name in KlimaStore.pinnedStations(this@MainActivity)) {
                                        SensorWidget.syncAndUpdateAll(this@MainActivity)
                                    }
                                }
                            }
                        }
                    }
                }

                // Lazy-load Sensor.Community when enabled and not removed
                LaunchedEffect(mapCommunityEnabled, showStationList, ignoreVersion) {
                    if (!StationIgnores.isSourceRemoved("COMMUNITY") && (mapCommunityEnabled || showStationList) && rawCommunityStations.isEmpty()) {
                        val sc = SensorCommunityApi.getAachenStations()
                        if (sc.isNotEmpty()) rawCommunityStations = sc
                    }
                }

                // Lazy-load Smart City Mannheim when enabled and not removed
                LaunchedEffect(mapMannheimEnabled, showStationList, ignoreVersion) {
                    if (!StationIgnores.isSourceRemoved("MANNHEIM") && (mapMannheimEnabled || showStationList)) {
                        if (rawMannheimStations.isEmpty()) {
                            val ma = MannheimClimateApi.getStations()
                            if (ma.isNotEmpty()) rawMannheimStations = ma
                            val extras = MannheimClimateApi.getExtraSensors()
                            if (extras.isNotEmpty()) mannheimExtraSensors = extras
                        }
                        if (mapMannheimEnabled) {
                            launch {
                                MannheimClimateApi.trickleRemainingDistricts { updated ->
                                    rawMannheimStations = updated
                                }
                            }
                        }
                    }
                }

                // Lazy-load RWTH / EDKA if user activates them later in Settings
                LaunchedEffect(ignoreVersion) {
                    if (!StationIgnores.isSourceRemoved("RWTH")) {
                        if (rawRwthPhysikStation == null) {
                            launch {
                                RwthPhysikApi.getCurrentStation()?.let { rwth ->
                                    rawRwthPhysikStation = rwth
                                    withContext(Dispatchers.IO) { KlimaStore.saveRwthPhysikStation(this@MainActivity, rwth) }
                                }
                            }
                        }
                        if (rawRwthKlimageoStations.none { it.hasAnyReading }) {
                            RwthKlimageoStationId.entries.forEach { stationId ->
                                launch {
                                    val fetchedGeo = RwthKlimageoApi.getStation(stationId)
                                    if (fetchedGeo.hasAnyReading) {
                                        rawRwthKlimageoStations = rawRwthKlimageoStations.map {
                                            if (it.stationId == stationId) fetchedGeo else it
                                        }
                                        withContext(Dispatchers.IO) { KlimaStore.saveRwthKlimageoStation(this@MainActivity, fetchedGeo) }
                                    }
                                }
                            }
                        }
                    }
                    if (!StationIgnores.isSourceRemoved("EDKA") && rawEdkaStation == null) {
                        launch {
                            EdkaApi.getCurrentStation()?.let { edka ->
                                rawEdkaStation = edka
                                withContext(Dispatchers.IO) { KlimaStore.saveEdkaStation(this@MainActivity, edka) }
                            }
                        }
                    }
                }

                // Lazy-load historical timeline dataset (24h or 30 days) when timeline is enabled
                LaunchedEffect(timelineEnabled, timelineRange, ignoreVersion) {
                    if (!timelineEnabled) {
                        timelinePlaying = false
                        return@LaunchedEffect
                    }
                    val existing = if (timelineRange == MapTimelineRange.DAYS_30) timelineDataset30d else timelineDataset24h
                    if (existing != null && existing.timestamps.isNotEmpty()) {
                        timelineIndex = existing.timestamps.size
                        return@LaunchedEffect
                    }
                    timelineLoading = true
                    try {
                        val ds = MapTimelineRepository.loadDataset(
                            range = timelineRange,
                            nrwStations = airQualityStations,
                            includeKlimanetz = !StationIgnores.isSourceRemoved("KLIMANETZ"),
                            includeNrw = !StationIgnores.isSourceRemoved("NRW"),
                            includeDwd = !StationIgnores.isSourceRemoved("DWD"),
                            includeRwth = !StationIgnores.isSourceRemoved("RWTH")
                        )
                        if (timelineRange == MapTimelineRange.DAYS_30) {
                            timelineDataset30d = ds
                        } else {
                            timelineDataset24h = ds
                        }
                        timelineIndex = ds.timestamps.size
                    } finally {
                        timelineLoading = false
                    }
                }

                // Timeline playback animation loop
                LaunchedEffect(timelineEnabled, timelinePlaying, timelineRange, timelineDataset24h, timelineDataset30d) {
                    val ds = if (timelineRange == MapTimelineRange.DAYS_30) timelineDataset30d else timelineDataset24h
                    val totalSteps = ds?.timestamps?.size ?: 0
                    if (timelineEnabled && timelinePlaying && totalSteps > 0) {
                        if (timelineIndex >= totalSteps) timelineIndex = 0
                        while (timelinePlaying) {
                            delay(700L)
                            if (timelineIndex < totalSteps) {
                                timelineIndex++
                            } else {
                                timelinePlaying = false
                            }
                        }
                    }
                }

                // Silent background update check on app start (GitHub flavor only); only notify when a newer release exists
                LaunchedEffect(Unit) {
                    if (!BuildConfig.ENABLE_IN_APP_UPDATER) return@LaunchedEffect
                    when (val res = AppUpdater.checkForUpdate(this@MainActivity)) {
                        is UpdateCheckResult.UpdateAvailable -> {
                            availableUpdate = res
                            showUpdateDialog = true
                        }
                        else -> Unit
                    }
                }

                val activityLifecycleOwner = LocalLifecycleOwner.current
                DisposableEffect(activityLifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            widgetPinsVersion++
                            pinnedStationNames = KlimaStore.pinnedStations(this@MainActivity)
                            dismissedDwdAlertIds = KlimaStore.dismissedDwdAlertIds(this@MainActivity)
                            inAppDwdAlertsEnabled = KlimaStore.isInAppDwdAlertsEnabled(this@MainActivity)
                            val currentIds = getPlacedWidgetIds(this@MainActivity)
                            val targetId = editingTargetWidgetId
                            if (targetId != null && targetId !in currentIds) {
                                editingTargetWidgetId = null
                            }
                            if (System.currentTimeMillis() - lastRefreshMs > 5L * 60L * 1000L) {
                                refreshStations(manual = false)
                            }
                        }
                    }
                    activityLifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { activityLifecycleOwner.lifecycle.removeObserver(observer) }
                }

                val placedWidgetIds = remember(showSettings, isEditingLocation, widgetPinsVersion) {
                    getPlacedWidgetIds(this@MainActivity).toList()
                }

                fun focusMapOn(point: GeoPoint, minZoom: Double = 15.5, durationMs: Long = 280L) {
                    val currentZoom = mapViewRef?.zoomLevelDouble ?: 14.0
                    val targetZoom = max(currentZoom, minZoom)
                    mapController?.stopAnimation(false)
                    mapController?.animateTo(point, targetZoom, durationMs)
                }

                // Move camera to the pin while keeping the pin anchored at its saved map coordinate until arrived
                fun focusPinForEdit(targetLoc: GeoPoint) {
                    pinFocusJob?.cancel()
                    editingLocation = targetLoc
                    isPinEditCameraSettling = true
                    focusMapOn(targetLoc, minZoom = 15.5, durationMs = 300L)
                    pinFocusJob = scope.launch {
                        delay(330L)
                        mapController?.setCenter(targetLoc)
                        editingLocation = targetLoc
                        isPinEditCameraSettling = false
                    }
                }

                fun startEditingPin(targetWidgetId: Int?, returnToSettings: Boolean) {
                    val targetLoc = if (targetWidgetId != null) {
                        KlimaStore.widgetManualLocationOrDefault(this@MainActivity, targetWidgetId)
                            .let { GeoPoint(it.first, it.second) }
                    } else {
                        manualLocation
                    }
                    editingTargetWidgetId = targetWidgetId
                    returnToSettingsAfterEdit = returnToSettings
                    showSettings = false
                    showInfo = false
                    showBottomSheet = false
                    showStationList = false
                    showOverviewSheet = false
                    isEditingLocation = true
                    focusPinForEdit(targetLoc)
                }

                // Prompt to pin the widget on app launch if no widget is placed yet (unless user chose "Nicht mehr fragen")
                var showWidgetPinDialog by remember {
                    val launchedNormally = intent?.action == null || intent?.action == Intent.ACTION_MAIN
                    val hasPlacedWidget = getPlacedWidgetIds(this@MainActivity).isNotEmpty()
                    val dismissedForever = KlimaStore.isWidgetPinPromptDismissedForever(this@MainActivity)
                    mutableStateOf(launchedNormally && !hasPlacedWidget && !dismissedForever)
                }

                BackHandler(enabled = showSettings || showInfo || isEditingLocation || showOverviewSheet || showStationList) {
                    if (showInfo) {
                        showInfo = false
                    } else if (showOverviewSheet) {
                        showOverviewSheet = false
                    } else if (showStationList) {
                        showStationList = false
                    } else if (isEditingLocation) {
                        pinFocusJob?.cancel()
                        isPinEditCameraSettling = false
                        val wid = editingTargetWidgetId
                        editingLocation = manualLocation
                        isEditingLocation = false
                        if (returnToSettingsAfterEdit) {
                            settingsTargetWidgetId = wid
                            showSettings = true
                            returnToSettingsAfterEdit = false
                        }
                    } else {
                        showSettings = false
                    }
                }

                fun updateGpsLocation(pt: GeoPoint, animate: Boolean) {
                    gpsLocation = pt
                    KlimaStore.saveGpsLocation(this@MainActivity, pt.latitude, pt.longitude)
                    scope.launch { SensorWidget.syncAndUpdateAll(this@MainActivity) }
                    if (animate) {
                        if (isEditingLocation) {
                            editingLocation = pt
                        }
                        focusMapOn(pt, minZoom = 15.5, durationMs = 280L)
                    } else if (!hasCenteredOnInitialGps && !isEditingLocation && pendingIntent == null) {
                        hasCenteredOnInitialGps = true
                        focusMapOn(pt, minZoom = 15.0, durationMs = 280L)
                    }
                }

                // Fetch all stations once on startup and keep widget data fresh
                LaunchedEffect(Unit) {
                    refreshStations(manual = false)
                }

                // Automatically fetch GPS location on startup and when permissions are granted
                LaunchedEffect(permissionTrigger) {
                    if (hasLocationPermission()) {
                        requestCurrentGpsLocation { pt ->
                            updateGpsLocation(pt, animate = false)
                        }
                    }
                }

                // Open Settings immediately when triggered from the widget (no map/station wait needed)
                LaunchedEffect(pendingIntent, intentSeq) {
                    val currentIntent = pendingIntent ?: return@LaunchedEffect
                    if (currentIntent.action == ACTION_OPEN_SETTINGS) {
                        val wid = currentIntent.getIntExtra(EXTRA_WIDGET_ID, -1)
                        val validIds = getPlacedWidgetIds(this@MainActivity)
                        settingsTargetWidgetId = if (wid >= 0 && wid in validIds) wid else null
                        settingsOpenSeq++
                        widgetPinsVersion++
                        showInfo = false
                        showBottomSheet = false
                        showStationList = false
                        isEditingLocation = false
                        showSettings = true
                        pendingIntent = null
                    }
                }

                // Deep Link / Widget click handling (stations + center average hub -> pin/GPS)
                LaunchedEffect(pendingIntent, intentSeq, stations, airQualityStations, rwthPhysikStation, rwthKlimageoStations, dwdOrsbachStation, edkaStation, mapController) {
                    val currentIntent = pendingIntent ?: return@LaunchedEffect
                    val controller = mapController ?: return@LaunchedEffect

                    when (currentIntent.action) {
                        ACTION_OPEN_STATION -> {
                            val stationName = currentIntent.getStringExtra(EXTRA_STATION_NAME)
                            if (stationName != null) {
                                val found = stations.find { it.name == stationName }
                                if (found != null) {
                                    showSettings = false
                                    showInfo = false
                                    isEditingLocation = false
                                    controller.stopAnimation(false)
                                    controller.animateTo(GeoPoint(found.lat, found.lon), 15.5, 260L)
                                    selectedStation = found
                                    showBottomSheet = true
                                    pendingIntent = null
                                } else {
                                    val foundAq = airQualityStations.find { it.name == stationName }
                                    if (foundAq != null) {
                                        showSettings = false
                                        showInfo = false
                                        isEditingLocation = false
                                        controller.stopAnimation(false)
                                        controller.animateTo(GeoPoint(foundAq.lat, foundAq.lon), 15.5, 260L)
                                        selectedAirQualityStation = foundAq
                                        pendingIntent = null
                                    } else if (stationName == RwthPhysikApi.STATION_NAME && rwthPhysikStation != null) {
                                        val rwth = rwthPhysikStation!!
                                        showSettings = false
                                        showInfo = false
                                        isEditingLocation = false
                                        controller.stopAnimation(false)
                                        controller.animateTo(GeoPoint(rwth.lat, rwth.lon), 15.5, 260L)
                                        selectedRwthPhysikStation = rwth
                                        pendingIntent = null
                                    } else if (stationName == DwdOrsbachApi.STATION_NAME && dwdOrsbachStation != null) {
                                        val dwd = dwdOrsbachStation!!
                                        showSettings = false
                                        showInfo = false
                                        isEditingLocation = false
                                        controller.stopAnimation(false)
                                        controller.animateTo(GeoPoint(dwd.lat, dwd.lon), 15.0, 260L)
                                        selectedDwdOrsbachStation = dwd
                                        pendingIntent = null
                                    } else if (stationName == EdkaApi.STATION_NAME && edkaStation != null) {
                                        val edka = edkaStation!!
                                        showSettings = false
                                        showInfo = false
                                        isEditingLocation = false
                                        controller.stopAnimation(false)
                                        controller.animateTo(GeoPoint(edka.lat, edka.lon), 14.0, 260L)
                                        selectedEdkaStation = edka
                                        pendingIntent = null
                                    } else {
                                        val foundGeo = rwthKlimageoStations.find { it.name == stationName }
                                        if (foundGeo != null) {
                                            showSettings = false
                                            showInfo = false
                                            isEditingLocation = false
                                            controller.stopAnimation(false)
                                            controller.animateTo(GeoPoint(foundGeo.lat, foundGeo.lon), 14.5, 260L)
                                            selectedRwthKlimageoStation = foundGeo
                                            pendingIntent = null
                                        }
                                    }
                                }
                            }
                        }

                        ACTION_OPEN_LOCATION -> {
                            val useManual = currentIntent.getBooleanExtra(EXTRA_USE_MANUAL, false)
                            val wid = currentIntent.getIntExtra(EXTRA_WIDGET_ID, -1).takeIf { it >= 0 }
                            val targetManual = KlimaStore.widgetManualLocationOrDefault(this@MainActivity, wid)
                                .let { GeoPoint(it.first, it.second) }
                            showSettings = false
                            showInfo = false
                            showBottomSheet = false
                            isEditingLocation = false
                            controller.stopAnimation(false)
                            if (useManual) {
                                controller.animateTo(targetManual, 14.5, 260L)
                            } else {
                                val gps = gpsLocation
                                if (gps != null) {
                                    controller.animateTo(gps, 14.5, 260L)
                                } else {
                                    controller.animateTo(targetManual, 14.5, 260L)
                                }
                                if (hasLocationPermission()) {
                                    requestCurrentGpsLocation { pt ->
                                        updateGpsLocation(pt, animate = true)
                                    }
                                }
                            }
                            pendingIntent = null
                        }
                    }
                }

                val activeStationPool = remember(stations, showSettings) {
                    val now = System.currentTimeMillis()
                    if (KlimaStore.isExcludeStaleSensors(this@MainActivity)) {
                        stations.filter { !it.isStale(now) }.ifEmpty { stations }
                    } else stations
                }

                val activeManualPoint = if (isEditingLocation && editingTargetWidgetId == null) {
                    editingLocation
                } else {
                    manualLocation
                }
                val activeWidgetEditingLocation = if (isEditingLocation && editingTargetWidgetId != null) {
                    editingLocation
                } else {
                    null
                }

                val widgetManualPins = remember(
                    placedWidgetIds,
                    widgetPinsVersion,
                    showSettings,
                    editingTargetWidgetId,
                    isEditingLocation,
                    isPinEditCameraSettling,
                    activeWidgetEditingLocation,
                    activeStationPool
                ) {
                    placedWidgetIds.mapIndexedNotNull { idx, wid ->
                        val isBeingEdited = isEditingLocation && editingTargetWidgetId == wid
                        val loc = if (isBeingEdited && !isPinEditCameraSettling && activeWidgetEditingLocation != null) {
                            activeWidgetEditingLocation
                        } else {
                            KlimaStore.widgetManualLocation(this@MainActivity, wid)
                                ?.let { GeoPoint(it.first, it.second) }
                                ?: return@mapIndexedNotNull null
                        }
                        val count = KlimaStore.widgetConfig(this@MainActivity, wid).stationCount
                        val nearest = activeStationPool
                            .sortedBy { KlimaApi.distanceKm(loc.latitude, loc.longitude, it.lat, it.lon) }
                            .take(count)
                        WidgetPinInfo(
                            widgetId = wid,
                            displayNumber = idx + 1,
                            location = loc,
                            nearestStations = nearest,
                            color = WIDGET_PIN_COLOR,
                            showMarker = !(isBeingEdited && !isPinEditCameraSettling)
                        )
                    }
                }

                val gpsNearestStations = remember(activeStationPool, gpsLocation, nearestStationCount) {
                    val gps = gpsLocation ?: return@remember emptyList()
                    activeStationPool
                        .sortedBy { KlimaApi.distanceKm(gps.latitude, gps.longitude, it.lat, it.lon) }
                        .take(nearestStationCount)
                }

                val manualNearestStations = remember(activeStationPool, activeManualPoint, nearestStationCount) {
                    activeStationPool
                        .sortedBy {
                            KlimaApi.distanceKm(activeManualPoint.latitude, activeManualPoint.longitude, it.lat, it.lon)
                        }
                        .take(nearestStationCount)
                }

                val stationTrends = remember(stations) {
                    KlimaStore.temperatureTrends(this@MainActivity, stations)
                }

                val mapButtonContainer = MaterialTheme.colorScheme.surfaceContainerHigh
                val mapButtonContent = MaterialTheme.colorScheme.onSurface

                val activeTimelineDataset = if (timelineRange == MapTimelineRange.DAYS_30) timelineDataset30d else timelineDataset24h
                val timelineTimestamps = activeTimelineDataset?.timestamps.orEmpty()
                val isTimelineLive = !timelineEnabled || timelineTimestamps.isEmpty() || timelineIndex >= timelineTimestamps.size
                val activeTimelineTargetMs = if (isTimelineLive) null else timelineTimestamps.getOrNull(timelineIndex)
                val timelineHeaderLabel = activeTimelineTargetMs?.let {
                    MapTimelineRepository.formatShortHeaderLabel(it, timelineRange == MapTimelineRange.DAYS_30)
                }

                val mapDisplayStations = remember(stations, activeTimelineDataset, activeTimelineTargetMs) {
                    val targetMs = activeTimelineTargetMs ?: return@remember stations
                    val ds = activeTimelineDataset ?: return@remember stations
                    stations.map { s ->
                        val entry = MapTimelineRepository.findEntryNear(ds.klimanetzByStation[s.name], targetMs, ds.is30Days)
                        MapTimelineRepository.projectSensor(s, entry).maskedForIgnores() ?: MapTimelineRepository.projectSensor(s, null)
                    }
                }
                val mapDisplayAirQualityStations = remember(airQualityStations, activeTimelineDataset, activeTimelineTargetMs) {
                    val targetMs = activeTimelineTargetMs ?: return@remember airQualityStations
                    val ds = activeTimelineDataset ?: return@remember airQualityStations
                    airQualityStations.filter { !it.isPassiveSampler }.map { aq ->
                        val entry = MapTimelineRepository.findEntryNear(ds.nrwByKey[aq.key], targetMs, ds.is30Days)
                        MapTimelineRepository.projectNrwStation(aq, entry, targetMs)
                    }
                }
                val mapDisplayDwdOrsbachStation = remember(dwdOrsbachStation, activeTimelineDataset, activeTimelineTargetMs) {
                    val dwd = dwdOrsbachStation ?: return@remember null
                    val targetMs = activeTimelineTargetMs ?: return@remember dwd
                    val ds = activeTimelineDataset ?: return@remember dwd
                    val entry = MapTimelineRepository.findEntryNear(ds.dwdEntries, targetMs, ds.is30Days)
                    MapTimelineRepository.projectDwdStation(dwd, entry)
                }
                val mapDisplayRwthPhysikStation = remember(rwthPhysikStation, activeTimelineDataset, activeTimelineTargetMs) {
                    val rwth = rwthPhysikStation ?: return@remember null
                    val targetMs = activeTimelineTargetMs ?: return@remember rwth
                    val ds = activeTimelineDataset ?: return@remember rwth
                    val entry = MapTimelineRepository.findEntryNear(ds.rwthEntries, targetMs, ds.is30Days)
                    MapTimelineRepository.projectRwthStation(rwth, entry)
                }
                val mapDisplayRwthKlimageoStations = if (activeTimelineTargetMs == null) rwthKlimageoStations else emptyList()
                val mapDisplayEdkaStation = if (activeTimelineTargetMs == null) edkaStation else null
                val mapDisplayCommunityStations = if (activeTimelineTargetMs == null) communityStations else emptyList()
                val mapDisplayMannheimStations = if (activeTimelineTargetMs == null) mannheimStations else emptyList()
                val mapDisplayMannheimUnloaded = remember(
                    mannheimExtraSensors, rawMannheimStations, activeTimelineTargetMs, ignoreVersion
                ) {
                    if (activeTimelineTargetMs != null || StationIgnores.isSourceRemoved("MANNHEIM")) emptyList()
                    else {
                        val loadedIds = rawMannheimStations.mapTo(mutableSetOf()) { it.id }
                        mannheimExtraSensors.filter { it.id !in loadedIds }
                    }
                }

                val availableMapMetrics = remember(
                    stations,
                    airQualityStations,
                    rwthPhysikStation,
                    rwthKlimageoStations,
                    dwdOrsbachStation,
                    edkaStation,
                    communityStations,
                    mannheimStations,
                    mapKlimanetzEnabled,
                    mapAirQualityEnabled,
                    mapPassiveNo2Enabled,
                    mapRwthPhysikEnabled,
                    mapDwdEnabled,
                    mapEdkaEnabled,
                    mapCommunityEnabled,
                    mapMannheimEnabled,
                    ignoreVersion
                ) {
                    val klimanetzBaseMetrics = setOf(
                        MapMetric.TEMPERATURE,
                        MapMetric.WIND,
                        MapMetric.GUST,
                        MapMetric.HUMIDITY,
                        MapMetric.SOLAR,
                        MapMetric.PRESSURE
                    )
                    val activeSensors = buildList {
                        if (mapKlimanetzEnabled) addAll(stations)
                        if (mapAirQualityEnabled) {
                            addAll(airQualityStations.filter { !it.isPassiveSampler }.map { it.toClimateSensor() })
                        }
                        if (mapDwdEnabled) dwdOrsbachStation?.let { add(it.toClimateSensor()) }
                        if (mapRwthPhysikEnabled) {
                            rwthPhysikStation?.let { add(it.toClimateSensor()) }
                            rwthKlimageoStations.filter { it.hasAnyReading }.forEach { add(it.toClimateSensor()) }
                        }
                        if (mapEdkaEnabled) edkaStation?.let { add(it.toClimateSensor()) }
                        if (mapCommunityEnabled) addAll(communityStations.map { it.toClimateSensor() })
                        if (mapMannheimEnabled) addAll(mannheimStations.map { it.toClimateSensor() })
                    }
                    val hasPassiveNo2 = mapPassiveNo2Enabled &&
                        airQualityStations.any { it.isPassiveSampler && it.latestReadings[LanuvMetricType.NO2]?.rawValue != null }

                    val extraSupported = linkedSetOf<MapMetric>()
                    if (activeSensors.isNotEmpty() || hasPassiveNo2) {
                        MapMetric.entries.forEach { m ->
                            if ((m == MapMetric.NO2 && hasPassiveNo2) || activeSensors.any { m.extractValue(it) != null }) {
                                extraSupported.add(m)
                            }
                        }
                    } else {
                        if (!StationIgnores.isSourceRemoved("NRW") && (mapAirQualityEnabled || mapPassiveNo2Enabled)) {
                            extraSupported += listOf(MapMetric.PM10, MapMetric.NO2, MapMetric.RAIN)
                        }
                        if (!StationIgnores.isSourceRemoved("DWD") && mapDwdEnabled) {
                            extraSupported += listOf(MapMetric.RAIN)
                        }
                        if (!StationIgnores.isSourceRemoved("RWTH") && mapRwthPhysikEnabled) {
                            extraSupported += listOf(MapMetric.RAIN)
                        }
                        if (!StationIgnores.isSourceRemoved("COMMUNITY") && mapCommunityEnabled) {
                            extraSupported += listOf(MapMetric.PM10, MapMetric.PM25)
                        }
                    }
                    MapMetric.entries.filter { it in klimanetzBaseMetrics || it in extraSupported }
                }

                LaunchedEffect(availableMapMetrics, mapMetric) {
                    if (availableMapMetrics.isNotEmpty() && mapMetric !in availableMapMetrics) {
                        mapMetric = availableMapMetrics.first()
                    }
                }

                val mapMetricStats = remember(
                    mapDisplayStations,
                    mapDisplayAirQualityStations,
                    mapDisplayRwthPhysikStation,
                    mapDisplayRwthKlimageoStations,
                    mapDisplayDwdOrsbachStation,
                    mapDisplayEdkaStation,
                    mapDisplayCommunityStations,
                    mapDisplayMannheimStations,
                    mapKlimanetzEnabled,
                    mapAirQualityEnabled,
                    mapRwthPhysikEnabled,
                    mapDwdEnabled,
                    mapEdkaEnabled,
                    mapCommunityEnabled,
                    mapMannheimEnabled,
                    mapMetric
                ) {
                    val combined = buildList {
                        if (mapKlimanetzEnabled) addAll(mapDisplayStations)
                        if (mapAirQualityEnabled) {
                            addAll(mapDisplayAirQualityStations.filter { it.hasClimateData || !it.isPassiveSampler }.map { it.toClimateSensor() })
                        }
                        if (mapRwthPhysikEnabled) {
                            mapDisplayRwthPhysikStation?.let { add(it.toClimateSensor()) }
                            mapDisplayRwthKlimageoStations.filter { it.hasAnyReading }.forEach { add(it.toClimateSensor()) }
                        }
                        if (mapDwdEnabled) mapDisplayDwdOrsbachStation?.let { add(it.toClimateSensor()) }
                        if (mapEdkaEnabled) mapDisplayEdkaStation?.let { add(it.toClimateSensor()) }
                        if (mapCommunityEnabled) addAll(mapDisplayCommunityStations.map { it.toClimateSensor() })
                    }
                    // Keep Aachen city average & relative scale unskewed by Mannheim (~240 km away),
                    // only falling back to Mannheim stats when no Aachen sources are active.
                    computeMapMetricStats(combined, mapMetric)
                        ?: if (mapMannheimEnabled && mapDisplayMannheimStations.isNotEmpty()) {
                            computeMapMetricStats(mapDisplayMannheimStations.map { it.toClimateSensor() }, mapMetric)
                        } else null
                        ?: computeMapMetricStats(mapDisplayStations, mapMetric)
                }

                Scaffold(
                    contentWindowInsets = WindowInsets(0, 0, 0, 0)
                ) { _ ->
                    Box(modifier = Modifier.fillMaxSize()) {
                        OsmMapView(
                            initialCenter = initialMapCenter,
                            stations = mapDisplayStations,
                            mapMetric = mapMetric,
                            useRelativeScale = mapRelativeScale,
                            showKlimanetzOverlay = mapKlimanetzEnabled,
                            showGlobalManualPin = overviewManualPin,
                            isEditingLocation = isEditingLocation,
                            missingMetricDisplayMode = missingMetricDisplayMode,
                            showGradientOverlay = mapGradientOverlay,
                            showTreeOverlay = mapTreeOverlay,
                            showDistrictOverlay = mapDistrictOverlay,
                            districts = aachenDistricts,
                            airQualityStations = mapDisplayAirQualityStations,
                            rwthPhysikStation = mapDisplayRwthPhysikStation,
                            rwthKlimageoStations = mapDisplayRwthKlimageoStations,
                            dwdOrsbachStation = mapDisplayDwdOrsbachStation,
                            edkaStation = mapDisplayEdkaStation,
                            communityStations = mapDisplayCommunityStations,
                            mannheimStations = mapDisplayMannheimStations,
                            mannheimUnloadedSensors = mapDisplayMannheimUnloaded,
                            pinnedStationNames = pinnedStationNames,
                            showAirQualityOverlay = mapAirQualityEnabled,
                            showPassiveNo2Overlay = mapPassiveNo2Enabled,
                            showRwthPhysikOverlay = mapRwthPhysikEnabled,
                            showDwdOverlay = mapDwdEnabled,
                            showEdkaOverlay = mapEdkaEnabled,
                            showCommunityOverlay = mapCommunityEnabled,
                            showMannheimOverlay = mapMannheimEnabled,
                            darkMapEnabled = darkMapEnabled,
                            mapBaseLayer = mapBaseLayer,
                            markerTextMode = mapMarkerTextMode,
                            metricStats = mapMetricStats,
                            gpsLocation = gpsLocation,
                            manualLocation = manualLocation,
                            activeManualPoint = activeManualPoint,
                            showStaticManualPin = !(isEditingLocation && !isPinEditCameraSettling && editingTargetWidgetId == null),
                            widgetManualPins = widgetManualPins,
                            gpsNearestStations = gpsNearestStations,
                            manualNearestStations = manualNearestStations,
                            onMapReady = { mv ->
                                mapViewRef = mv
                                mapController = mv.controller
                            },
                            onCenterChanged = { center ->
                                if (isEditingLocation && !isPinEditCameraSettling) {
                                    editingLocation = center
                                }
                                if (mapMannheimEnabled && !StationIgnores.isSourceRemoved("MANNHEIM")) {
                                    val dMa = KlimaApi.distanceKm(
                                        center.latitude, center.longitude,
                                        MannheimClimateApi.CENTER.first, MannheimClimateApi.CENTER.second
                                    )
                                    val dAc = KlimaApi.distanceKm(
                                        center.latitude, center.longitude,
                                        AACHEN_CENTER_LAT_LON.first, AACHEN_CENTER_LAT_LON.second
                                    )
                                    isMapNearMannheim = dMa < dAc
                                } else if (isMapNearMannheim) {
                                    isMapNearMannheim = false
                                }
                            },
                            onStationClick = { s ->
                                selectedStation = stations.find { it.name == s.name } ?: s
                                showBottomSheet = true
                            },
                            onAirQualityStationClick = { aq ->
                                selectedAirQualityStation = airQualityStations.find { it.key == aq.key } ?: aq
                            },
                            onRwthPhysikStationClick = { rwth ->
                                selectedRwthPhysikStation = rwthPhysikStation ?: rwth
                            },
                            onRwthKlimageoClick = { geo ->
                                selectedRwthKlimageoStation = geo
                            },
                            onDwdOrsbachClick = { dwd ->
                                selectedDwdOrsbachStation = dwdOrsbachStation ?: dwd
                            },
                            onEdkaClick = { edka ->
                                selectedEdkaStation = edka
                            },
                            onCommunityStationClick = { sc ->
                                selectedCommunityStation = sc
                            },
                            onMannheimStationClick = { ma ->
                                selectedMannheimStation = ma
                            },
                            onMannheimUnloadedSensorClick = { extra ->
                                scope.launch {
                                    Toast.makeText(
                                        this@MainActivity,
                                        "Lade ${extra.districtName} (${extra.sensorCode})…",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    val (loaded, errorMsg) = MannheimClimateApi.fetchSingleStation(extra)
                                    if (loaded != null) {
                                        rawMannheimStations = rawMannheimStations.filterNot { it.id == loaded.id } + loaded
                                        selectedMannheimStation = loaded
                                    } else if (!errorMsg.isNullOrBlank()) {
                                        Toast.makeText(this@MainActivity, errorMsg, Toast.LENGTH_LONG).show()
                                    }
                                }
                            },
                            onManualPinClick = {
                                startEditingPin(targetWidgetId = null, returnToSettings = false)
                            },
                            onWidgetPinClick = { wid ->
                                startEditingPin(targetWidgetId = wid, returnToSettings = false)
                            }
                        )

                        // Bottom controls (hidden cleanly behind header-integrated panels when active)
                        if (!isEditingLocation) {
                            // Floating Historical Timeline bar above bottom cockpit when timeline is active
                            if (timelineEnabled && !showOverviewSheet && !showStationList) {
                                MapTimelineControlBar(
                                    range = timelineRange,
                                    timestamps = timelineTimestamps,
                                    selectedIndex = timelineIndex,
                                    isLive = isTimelineLive,
                                    isLoading = timelineLoading,
                                    isPlaying = timelinePlaying,
                                    onSelectRange = { newRange ->
                                        timelinePlaying = false
                                        timelineRange = newRange
                                    },
                                    onSelectIndex = { idx ->
                                        timelinePlaying = false
                                        timelineIndex = idx
                                    },
                                    onTogglePlay = {
                                        if (!timelinePlaying && timelineIndex >= timelineTimestamps.size) {
                                            timelineIndex = 0
                                        }
                                        timelinePlaying = !timelinePlaying
                                    },
                                    onClose = {
                                        timelinePlaying = false
                                        timelineEnabled = false
                                    },
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .navigationBarsPadding()
                                        .padding(start = 14.dp, end = 14.dp, bottom = 80.dp)
                                        .widthIn(max = 460.dp)
                                        .fillMaxWidth()
                                )
                            }

                            // Bottom-left Station List & Search FAB (neutral surface so it doesn't look pressed)
                            if (!showOverviewSheet && !showStationList) {
                                FloatingActionButton(
                                    onClick = {
                                        showMapPickerCard = false
                                        showMapScaleCard = false
                                        showOverviewSheet = false
                                        showStationList = true
                                    },
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .navigationBarsPadding()
                                        .padding(16.dp),
                                    shape = RoundedCornerShape(18.dp),
                                    containerColor = mapButtonContainer,
                                    contentColor = mapButtonContent
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.FormatListBulleted,
                                        contentDescription = "Stationsliste & Suche"
                                    )
                                }
                            }
                        }

                        // Floating AC ↔ MA quick-jump & city-comparison pill (only when Mannheim is active)
                        if (!isEditingLocation && !showOverviewSheet && !showStationList &&
                            !StationIgnores.isSourceRemoved("MANNHEIM") && mapMannheimEnabled
                        ) {
                            MapCityJumpPill(
                                isNearMannheim = isMapNearMannheim,
                                containerColor = mapButtonContainer,
                                contentColor = mapButtonContent,
                                onJumpCity = {
                                    showMapPickerCard = false
                                    showMapScaleCard = false
                                    mapController?.stopAnimation(false)
                                    if (isMapNearMannheim) {
                                        isMapNearMannheim = false
                                        mapController?.animateTo(
                                            GeoPoint(AACHEN_CENTER_LAT_LON.first, AACHEN_CENTER_LAT_LON.second),
                                            12.3,
                                            380L
                                        )
                                    } else {
                                        isMapNearMannheim = true
                                        mapController?.animateTo(
                                            GeoPoint(MannheimClimateApi.CENTER.first, MannheimClimateApi.CENTER.second),
                                            12.0,
                                            380L
                                        )
                                    }
                                },
                                onOpenComparison = {
                                    showMapPickerCard = false
                                    showMapScaleCard = false
                                    showCityComparisonSheet = true
                                },
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .navigationBarsPadding()
                                    .padding(end = 16.dp, bottom = if (timelineEnabled) 154.dp else 82.dp)
                            )
                        }

                        // Bottom-right GPS FAB placed inside the Box behind scrim & panels (also usable while editing pin)
                        if (!showOverviewSheet && !showStationList) {
                            FloatingActionButton(
                                onClick = {
                                    if (hasLocationPermission()) {
                                        gpsLocation?.let { pt ->
                                            if (isEditingLocation && !isPinEditCameraSettling) {
                                                editingLocation = pt
                                            }
                                            focusMapOn(pt, minZoom = 15.5, durationMs = 280L)
                                        }
                                        requestCurrentGpsLocation { pt ->
                                            updateGpsLocation(pt, animate = true)
                                        }
                                    } else {
                                        permissionLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.ACCESS_FINE_LOCATION,
                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                            )
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .navigationBarsPadding()
                                    .padding(16.dp),
                                shape = RoundedCornerShape(18.dp),
                                containerColor = mapButtonContainer,
                                contentColor = mapButtonContent
                            ) {
                                Icon(
                                    imageVector = Icons.Default.GpsFixed,
                                    contentDescription = "Meine Position"
                                )
                            }
                        }

                        // Bottom-center: Flush 56dp Material 3 Expressive Live-Cockpit dock between left & right FABs
                        if (!isEditingLocation && !showOverviewSheet && !showStationList) {
                            val activeRefPoint = if (overviewManualPin) manualLocation else (gpsLocation ?: manualLocation)
                            val cockpitClimatePool = remember(mapDisplayStations, mapKlimanetzEnabled, showSettings, isTimelineLive) {
                                if (!mapKlimanetzEnabled) {
                                    emptyList()
                                } else if (!isTimelineLive) {
                                    mapDisplayStations
                                } else {
                                    val now = System.currentTimeMillis()
                                    if (KlimaStore.isExcludeStaleSensors(this@MainActivity)) {
                                        mapDisplayStations.filter { !it.isStale(now) }.ifEmpty { mapDisplayStations }
                                    } else mapDisplayStations
                                }
                            }
                            val cockpitExtraSensors = remember(
                                mapDisplayAirQualityStations,
                                mapDisplayDwdOrsbachStation,
                                mapDisplayRwthPhysikStation,
                                mapDisplayRwthKlimageoStations,
                                mapDisplayEdkaStation,
                                mapDisplayCommunityStations,
                                mapAirQualityEnabled,
                                mapPassiveNo2Enabled,
                                mapDwdEnabled,
                                mapRwthPhysikEnabled,
                                mapEdkaEnabled,
                                mapCommunityEnabled
                            ) {
                                buildList {
                                    if (mapAirQualityEnabled) {
                                        addAll(mapDisplayAirQualityStations.filter { !it.isPassiveSampler }.map { it.toClimateSensor() })
                                    }
                                    if (mapPassiveNo2Enabled) {
                                        mapDisplayAirQualityStations
                                            .filter { it.isPassiveSampler && it.latestReadings[LanuvMetricType.NO2]?.rawValue != null }
                                            .forEach { aq ->
                                                add(
                                                    Sensor(
                                                        name = aq.name,
                                                        distanceKm = 0.0,
                                                        lat = aq.lat,
                                                        lon = aq.lon,
                                                        temperature = null,
                                                        tempMin = null,
                                                        tempMax = null,
                                                        humidity = null,
                                                        pressure = null,
                                                        windSpeed = null,
                                                        gust = null,
                                                        windDir = "",
                                                        solarRadiation = null,
                                                        no2 = aq.latestReadings[LanuvMetricType.NO2]?.rawValue
                                                    )
                                                )
                                            }
                                    }
                                    if (mapDwdEnabled) mapDisplayDwdOrsbachStation?.let { add(it.toClimateSensor()) }
                                    if (mapRwthPhysikEnabled) {
                                        mapDisplayRwthPhysikStation?.let { add(it.toClimateSensor()) }
                                        mapDisplayRwthKlimageoStations.filter { it.hasAnyReading }.forEach { add(it.toClimateSensor()) }
                                    }
                                    if (mapEdkaEnabled) mapDisplayEdkaStation?.let { add(it.toClimateSensor()) }
                                    if (mapCommunityEnabled) addAll(mapDisplayCommunityStations.map { it.toClimateSensor() })
                                }
                            }
                            MapBottomLiveCockpit(
                                stations = cockpitClimatePool,
                                extraStationsForMetric = cockpitExtraSensors,
                                selectedMetric = mapMetric,
                                useRelativeScale = mapRelativeScale,
                                metricStats = mapMetricStats,
                                stationCount = overviewStationCount,
                                trends = stationTrends,
                                hasGps = !overviewManualPin,
                                airQualityStations = if (mapAirQualityEnabled) mapDisplayAirQualityStations else emptyList(),
                                dwdAlerts = visibleDwdAlerts,
                                referenceLocation = activeRefPoint,
                                lastRefreshMs = lastRefreshMs,
                                isRefreshing = isRefreshingStations,
                                containerColor = mapButtonContainer,
                                contentColor = mapButtonContent,
                                onOpenOverview = {
                                    showMapPickerCard = false
                                    showMapScaleCard = false
                                    showStationList = false
                                    showOverviewSheet = true
                                },
                                onRefresh = { refreshStations(manual = true) },
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .navigationBarsPadding()
                                    .padding(start = 82.dp, end = 82.dp, bottom = 16.dp)
                                    .widthIn(max = 310.dp)
                                    .fillMaxWidth()
                            )
                        }

                        // Compact map attribution tucked cleanly into the 16.dp bottom strip
                        val bottomAttribution = buildString {
                            append(mapBaseLayer.attributionText)
                            if (!StationIgnores.isSourceRemoved("KLIMANETZ") && mapKlimanetzEnabled && mapDisplayStations.isNotEmpty()) append(" · Klimanetz AC")
                            if (mapTreeOverlay) append(" · Baumkataster AC")
                            if (!StationIgnores.isSourceRemoved("NRW") && (mapAirQualityEnabled || mapPassiveNo2Enabled) && mapDisplayAirQualityStations.isNotEmpty()) append(" · LANUK NRW")
                            if (!StationIgnores.isSourceRemoved("DWD") && mapDwdEnabled && mapDisplayDwdOrsbachStation != null) append(" · DWD")
                            if (!StationIgnores.isSourceRemoved("RWTH") && mapRwthPhysikEnabled && (mapDisplayRwthPhysikStation != null || mapDisplayRwthKlimageoStations.isNotEmpty())) append(" · RWTH")
                            if (!StationIgnores.isSourceRemoved("EDKA") && mapEdkaEnabled && mapDisplayEdkaStation != null) append(" · EDKA")
                            if (!StationIgnores.isSourceRemoved("COMMUNITY") && mapCommunityEnabled && mapDisplayCommunityStations.isNotEmpty()) append(" · Sensor.Community")
                            if (!StationIgnores.isSourceRemoved("MANNHEIM") && mapMannheimEnabled && mapDisplayMannheimStations.isNotEmpty()) append(" · Smart City Mannheim")
                        }
                        if (!showOverviewSheet && !showStationList) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .navigationBarsPadding()
                                    .padding(bottom = 2.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.70f))
                                    .clickable {
                                        runCatching {
                                            startActivity(
                                                Intent(
                                                    Intent.ACTION_VIEW,
                                                    mapBaseLayer.attributionUrl.toUri()
                                                )
                                            )
                                        }
                                    }
                                    .padding(horizontal = 5.dp, vertical = 0.5.dp)
                            ) {
                                Text(
                                    text = bottomAttribution,
                                    fontSize = 8.sp,
                                    lineHeight = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.70f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Seamless backdrop scrim behind header-integrated Mein Aachen / Station List panels
                        AnimatedVisibility(
                            visible = (showOverviewSheet || showStationList) && !isEditingLocation,
                            enter = fadeIn(animationSpec = tween(220)),
                            exit = fadeOut(animationSpec = tween(180))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.44f))
                                    .clickable(
                                        indication = null,
                                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                                    ) {
                                        showOverviewSheet = false
                                        showStationList = false
                                    }
                            )
                        }

                        // Header-integrated "Mein Aachen" panel sliding directly beneath the live CompactMapHeader
                        AnimatedVisibility(
                            visible = showOverviewSheet && !isEditingLocation,
                            enter = slideInVertically(
                                animationSpec = tween(280, easing = FastOutSlowInEasing),
                                initialOffsetY = { (it * 0.45f).toInt() }
                            ) + fadeIn(animationSpec = tween(220)),
                            exit = slideOutVertically(
                                animationSpec = tween(220, easing = FastOutSlowInEasing),
                                targetOffsetY = { (it * 0.45f).toInt() }
                            ) + fadeOut(animationSpec = tween(160)),
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding()
                                .padding(top = 132.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                                color = MaterialTheme.colorScheme.surface,
                                tonalElevation = 2.dp,
                                shadowElevation = 8.dp,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .swipeDownToDismiss { showOverviewSheet = false }
                                ) {
                                    // Swipe-down drag handle to dismiss seamlessly
                                    var dragAccum by remember { mutableFloatStateOf(0f) }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .pointerInput(Unit) {
                                                detectVerticalDragGestures(
                                                    onDragStart = { dragAccum = 0f },
                                                    onDragEnd = {
                                                        if (dragAccum > 120f) showOverviewSheet = false
                                                        dragAccum = 0f
                                                    },
                                                    onVerticalDrag = { _, dragAmount ->
                                                        if (dragAmount > 0f) dragAccum += dragAmount
                                                    }
                                                )
                                            }
                                            .padding(top = 10.dp, bottom = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(36.dp)
                                                .height(4.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
                                        )
                                    }
                                    // Only stations of the sources selected in the map layers / station list are considered
                                    val overviewStations = if (StationSourceFilter.KLIMANETZ in enabledStationSources) stations else emptyList()
                                    val overviewAirQuality = if (StationSourceFilter.NRW in enabledStationSources) airQualityStations else emptyList()
                                    val overviewRwthPhysik = if (StationSourceFilter.RWTH in enabledStationSources) rwthPhysikStation else null
                                    val overviewRwthKlimageo = if (StationSourceFilter.RWTH in enabledStationSources) rwthKlimageoStations else emptyList()
                                    val overviewDwd = if (StationSourceFilter.DWD in enabledStationSources) dwdOrsbachStation else null
                                    val overviewEdka = if (StationSourceFilter.EDKA in enabledStationSources) edkaStation else null
                                    val overviewCommunity = if (StationSourceFilter.COMMUNITY in enabledStationSources) communityStations else emptyList()
                                    val allStationsTotalCount = overviewStations.size +
                                        overviewAirQuality.size +
                                        (if (overviewRwthPhysik != null) 1 else 0) +
                                        overviewRwthKlimageo.size +
                                        (if (overviewDwd != null) 1 else 0) +
                                        (if (overviewEdka != null) 1 else 0) +
                                        overviewCommunity.size
                                    OverviewDashboardSheet(
                                        stations = overviewStations,
                                        districts = aachenDistricts,
                                        airQualityStations = overviewAirQuality,
                                        rwthPhysikStation = overviewRwthPhysik,
                                        rwthKlimageoStations = overviewRwthKlimageo,
                                        dwdOrsbachStation = overviewDwd,
                                        edkaStation = overviewEdka,
                                        communityStations = overviewCommunity,
                                        mannheimStations = if (StationSourceFilter.MANNHEIM in enabledStationSources) mannheimStations else emptyList(),
                                        totalStationCount = allStationsTotalCount,
                                        dwdAlerts = visibleDwdAlerts,
                                        dwdHealth = dwdHealth,
                                        referenceLocation = if (overviewManualPin) manualLocation else (gpsLocation ?: manualLocation),
                                        hasGps = !overviewManualPin,
                                        canUseGps = gpsLocation != null,
                                        isRefreshing = isRefreshingStations,
                                        onRefresh = { refreshStations(manual = true) },
                                        onSetUseGps = { useGps ->
                                            overviewUseManualPin = !useGps
                                            KlimaStore.setOverviewUseManualPin(this@MainActivity, !useGps)
                                        },
                                        selectedMetric = mapMetric,
                                        onSelectMetric = { mapMetric = it },
                                        showInlineMetricSelector = false,
                                        onClose = { showOverviewSheet = false },
                                        stationCount = overviewStationCount,
                                        onStationCountChange = { count ->
                                            overviewStationCount = count
                                            KlimaStore.setOverviewStationCount(this@MainActivity, count)
                                        },
                                        trends = stationTrends,
                                        lastRefreshMs = lastRefreshMs,
                                        onSelectStation = { station ->
                                            showOverviewSheet = false
                                            mapController?.stopAnimation(false)
                                            mapController?.animateTo(GeoPoint(station.lat, station.lon), 15.5, 260L)
                                            selectedStation = station
                                            showBottomSheet = true
                                        },
                                        onSelectAirQualityStation = { aq ->
                                            showOverviewSheet = false
                                            mapController?.stopAnimation(false)
                                            mapController?.animateTo(GeoPoint(aq.lat, aq.lon), 15.0, 260L)
                                            selectedAirQualityStation = aq
                                        },
                                        onSelectRwthPhysikStation = { rwth ->
                                            showOverviewSheet = false
                                            mapController?.stopAnimation(false)
                                            mapController?.animateTo(GeoPoint(rwth.lat, rwth.lon), 15.0, 260L)
                                            selectedRwthPhysikStation = rwth
                                        },
                                        onSelectRwthKlimageoStation = { geo ->
                                            showOverviewSheet = false
                                            mapController?.stopAnimation(false)
                                            mapController?.animateTo(GeoPoint(geo.lat, geo.lon), 14.5, 260L)
                                            selectedRwthKlimageoStation = geo
                                        },
                                        onSelectDwdOrsbachStation = { dwd ->
                                            showOverviewSheet = false
                                            mapController?.stopAnimation(false)
                                            mapController?.animateTo(GeoPoint(dwd.lat, dwd.lon), 14.5, 260L)
                                            selectedDwdOrsbachStation = dwd
                                        },
                                        onSelectEdkaStation = { edka ->
                                            showOverviewSheet = false
                                            mapController?.stopAnimation(false)
                                            mapController?.animateTo(GeoPoint(edka.lat, edka.lon), 13.5, 260L)
                                            selectedEdkaStation = edka
                                        },
                                        onSelectCommunityStation = { sc ->
                                            showOverviewSheet = false
                                            if (!mapCommunityEnabled) {
                                                mapCommunityEnabled = true
                                                KlimaStore.setMapCommunityEnabled(this@MainActivity, true)
                                            }
                                            mapController?.stopAnimation(false)
                                            mapController?.animateTo(GeoPoint(sc.lat, sc.lon), 15.0, 260L)
                                            selectedCommunityStation = sc
                                        },
                                        onSelectMannheimStation = { ma ->
                                            showOverviewSheet = false
                                            if (!mapMannheimEnabled) {
                                                mapMannheimEnabled = true
                                                KlimaStore.setMapMannheimEnabled(this@MainActivity, true)
                                            }
                                            isMapNearMannheim = true
                                            mapController?.stopAnimation(false)
                                            mapController?.animateTo(GeoPoint(ma.lat, ma.lon), 12.5, 260L)
                                            selectedMannheimStation = ma
                                        },
                                        onOpenCityComparison = {
                                            showOverviewSheet = false
                                            showCityComparisonSheet = true
                                        },
                                        onOpenDwdAlerts = {
                                            showDwdAlertsSheet = true
                                        },
                                        onDismissDwdAlert = { alert -> dismissDwdAlert(alert) },
                                        onSelectDistrictOnMap = { district ->
                                            showOverviewSheet = false
                                            if (!mapDistrictOverlay) {
                                                mapDistrictOverlay = true
                                                KlimaStore.setMapDistrictOverlayEnabled(this@MainActivity, true)
                                            }
                                            mapController?.stopAnimation(false)
                                            mapController?.animateTo(GeoPoint(district.centerLat, district.centerLon), 13.0, 300L)
                                        },
                                        onOpenFullStationList = {
                                            showOverviewSheet = false
                                            showStationList = true
                                        }
                                    )
                                }
                            }
                        }

                        // Header-integrated Station List panel sliding directly beneath the live CompactMapHeader
                        AnimatedVisibility(
                            visible = showStationList && !isEditingLocation,
                            enter = slideInVertically(
                                animationSpec = tween(280, easing = FastOutSlowInEasing),
                                initialOffsetY = { (it * 0.45f).toInt() }
                            ) + fadeIn(animationSpec = tween(220)),
                            exit = slideOutVertically(
                                animationSpec = tween(220, easing = FastOutSlowInEasing),
                                targetOffsetY = { (it * 0.45f).toInt() }
                            ) + fadeOut(animationSpec = tween(160)),
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding()
                                .padding(top = 132.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                                color = MaterialTheme.colorScheme.surface,
                                tonalElevation = 2.dp,
                                shadowElevation = 8.dp,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .swipeDownToDismiss { showStationList = false }
                                ) {
                                    var dragAccum by remember { mutableFloatStateOf(0f) }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .pointerInput(Unit) {
                                                detectVerticalDragGestures(
                                                    onDragStart = { dragAccum = 0f },
                                                    onDragEnd = {
                                                        if (dragAccum > 120f) showStationList = false
                                                        dragAccum = 0f
                                                    },
                                                    onVerticalDrag = { _, dragAmount ->
                                                        if (dragAmount > 0f) dragAccum += dragAmount
                                                    }
                                                )
                                            }
                                            .padding(top = 10.dp, bottom = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(36.dp)
                                                .height(4.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
                                        )
                                    }
                                    StationListSheet(
                                        stations = stations,
                                        airQualityStations = airQualityStations,
                                        rwthPhysikStation = rwthPhysikStation,
                                        rwthKlimageoStations = rwthKlimageoStations,
                                        dwdOrsbachStation = dwdOrsbachStation,
                                        edkaStation = edkaStation,
                                        communityStations = communityStations,
                                        mannheimStations = mannheimStations,
                                        pinnedStationNames = pinnedStationNames,
                                        referenceLocation = gpsLocation ?: manualLocation,
                                        trends = stationTrends,
                                        selectedMetric = mapMetric,
                                        useRelativeScale = mapRelativeScale,
                                        metricStats = mapMetricStats,
                                        enabledSources = enabledStationSources,
                                        hiddenSources = StationSourceFilter.entries.filterTo(mutableSetOf()) { StationIgnores.isSourceRemoved(it.name) },
                                        onToggleSource = { source -> setStationSourceEnabled(source, source !in enabledStationSources) },
                                        onSetAllSources = { enabled -> setAllStationSourcesEnabled(enabled) },
                                        onIgnoreStation = { name ->
                                            ignoreFocusName = name
                                            showIgnoreSheet = true
                                        },
                                        onClose = { showStationList = false },
                                        onSelectStation = { station ->
                                            showStationList = false
                                            mapController?.stopAnimation(false)
                                            mapController?.animateTo(GeoPoint(station.lat, station.lon), 15.5, 260L)
                                            selectedStation = station
                                            showBottomSheet = true
                                        },
                                        onSelectAirQualityStation = { aq ->
                                            showStationList = false
                                            mapController?.stopAnimation(false)
                                            mapController?.animateTo(GeoPoint(aq.lat, aq.lon), 15.0, 260L)
                                            selectedAirQualityStation = aq
                                        },
                                        onSelectRwthPhysikStation = { rwth ->
                                            showStationList = false
                                            mapController?.stopAnimation(false)
                                            mapController?.animateTo(GeoPoint(rwth.lat, rwth.lon), 15.0, 260L)
                                            selectedRwthPhysikStation = rwth
                                        },
                                        onSelectRwthKlimageoStation = { geo ->
                                            showStationList = false
                                            mapController?.stopAnimation(false)
                                            mapController?.animateTo(GeoPoint(geo.lat, geo.lon), 14.5, 260L)
                                            selectedRwthKlimageoStation = geo
                                        },
                                        onSelectDwdOrsbachStation = { dwd ->
                                            showStationList = false
                                            mapController?.stopAnimation(false)
                                            mapController?.animateTo(GeoPoint(dwd.lat, dwd.lon), 14.5, 260L)
                                            selectedDwdOrsbachStation = dwd
                                        },
                                        onSelectEdkaStation = { edka ->
                                            showStationList = false
                                            mapController?.stopAnimation(false)
                                            mapController?.animateTo(GeoPoint(edka.lat, edka.lon), 13.5, 260L)
                                            selectedEdkaStation = edka
                                        },
                                        onSelectCommunityStation = { sc ->
                                            showStationList = false
                                            if (!mapCommunityEnabled) {
                                                mapCommunityEnabled = true
                                                KlimaStore.setMapCommunityEnabled(this@MainActivity, true)
                                            }
                                            mapController?.stopAnimation(false)
                                            mapController?.animateTo(GeoPoint(sc.lat, sc.lon), 15.0, 260L)
                                            selectedCommunityStation = sc
                                        },
                                        onSelectMannheimStation = { ma ->
                                            showStationList = false
                                            if (!mapMannheimEnabled) {
                                                mapMannheimEnabled = true
                                                KlimaStore.setMapMannheimEnabled(this@MainActivity, true)
                                            }
                                            mapController?.stopAnimation(false)
                                            mapController?.animateTo(GeoPoint(ma.lat, ma.lon), 12.5, 260L)
                                            selectedMannheimStation = ma
                                        }
                                    )
                                }
                            }
                        }

                        // Compact top map header rendered ABOVE the scrim & panels so the global metric selector stays live & crisp
                        if (!isEditingLocation) {
                            Column(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .statusBarsPadding()
                                    .padding(start = 12.dp, end = 12.dp, top = 6.dp)
                                    .widthIn(max = 460.dp)
                                    .fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                CompactMapHeader(
                                    mapMetric = mapMetric,
                                    availableMetrics = availableMapMetrics,
                                    mapBaseLayer = mapBaseLayer,
                                    mapThemeMode = mapThemeMode,
                                    stats = mapMetricStats,
                                    useRelativeScale = mapRelativeScale,
                                    showKlimanetzOverlay = mapKlimanetzEnabled,
                                    showGradientOverlay = mapGradientOverlay,
                                    showTreeOverlay = mapTreeOverlay,
                                    showDistrictOverlay = mapDistrictOverlay,
                                    showAirQualityOverlay = mapAirQualityEnabled,
                                    showPassiveNo2Overlay = mapPassiveNo2Enabled,
                                    showRwthPhysikOverlay = mapRwthPhysikEnabled,
                                    showDwdOverlay = mapDwdEnabled,
                                    showEdkaOverlay = mapEdkaEnabled,
                                    showCommunityOverlay = mapCommunityEnabled,
                                    showMannheimOverlay = mapMannheimEnabled,
                                    showTimeline = timelineEnabled,
                                    showMapSwitch = showMapPickerCard,
                                    showLegend = showMapScaleCard,
                                    hasAvailableUpdate = availableUpdate != null,
                                    containerColor = mapButtonContainer,
                                    contentColor = mapButtonContent,
                                    onSelectMetric = { mapMetric = it },
                                    onToggleMapSwitch = {
                                        showMapPickerCard = !showMapPickerCard
                                        if (showMapPickerCard) {
                                            showMapScaleCard = false
                                            showOverviewSheet = false
                                            showStationList = false
                                        }
                                    },
                                    onToggleLegend = {
                                        showMapScaleCard = !showMapScaleCard
                                        if (showMapScaleCard) {
                                            showMapPickerCard = false
                                            showOverviewSheet = false
                                            showStationList = false
                                        }
                                    },
                                    onSelectBaseLayer = { layer ->
                                        mapBaseLayer = layer
                                        KlimaStore.setMapBaseLayer(this@MainActivity, layer)
                                    },
                                    onSelectMapThemeMode = { mode ->
                                        mapThemeMode = mode
                                        KlimaStore.setMapThemeMode(this@MainActivity, mode)
                                    },
                                    onOpenInfo = {
                                        showOverviewSheet = false
                                        showStationList = false
                                        showInfo = true
                                    },
                                    onOpenSettings = {
                                        showOverviewSheet = false
                                        showStationList = false
                                        settingsTargetWidgetId = null
                                        settingsInitialTab = 0
                                        settingsOpenSeq++
                                        widgetPinsVersion++
                                        showSettings = true
                                    },
                                    onToggleRelativeScale = { rel ->
                                        mapRelativeScale = rel
                                        KlimaStore.setMapRelativeScale(this@MainActivity, rel)
                                    },
                                    onToggleGradientOverlay = { enabled ->
                                        mapGradientOverlay = enabled
                                        KlimaStore.setMapGradientOverlayEnabled(this@MainActivity, enabled)
                                    },
                                    onToggleKlimanetzOverlay = { enabled ->
                                        mapKlimanetzEnabled = enabled
                                        KlimaStore.setMapKlimanetzEnabled(this@MainActivity, enabled)
                                    },
                                    onToggleTreeOverlay = { enabled ->
                                        mapTreeOverlay = enabled
                                        KlimaStore.setMapTreeOverlayEnabled(this@MainActivity, enabled)
                                    },
                                    onToggleDistrictOverlay = { enabled ->
                                        mapDistrictOverlay = enabled
                                        KlimaStore.setMapDistrictOverlayEnabled(this@MainActivity, enabled)
                                    },
                                    onToggleAirQualityOverlay = { enabled ->
                                        mapAirQualityEnabled = enabled
                                        KlimaStore.setMapAirQualityEnabled(this@MainActivity, enabled)
                                    },
                                    onTogglePassiveNo2Overlay = { enabled ->
                                        mapPassiveNo2Enabled = enabled
                                        KlimaStore.setMapPassiveNo2Enabled(this@MainActivity, enabled)
                                    },
                                    onToggleRwthPhysikOverlay = { enabled ->
                                        mapRwthPhysikEnabled = enabled
                                        KlimaStore.setMapRwthPhysikEnabled(this@MainActivity, enabled)
                                    },
                                    onToggleDwdOverlay = { enabled ->
                                        mapDwdEnabled = enabled
                                        KlimaStore.setMapDwdEnabled(this@MainActivity, enabled)
                                    },
                                    onToggleEdkaOverlay = { enabled ->
                                        mapEdkaEnabled = enabled
                                        KlimaStore.setMapEdkaEnabled(this@MainActivity, enabled)
                                    },
                                    onToggleCommunityOverlay = { enabled ->
                                        mapCommunityEnabled = enabled
                                        KlimaStore.setMapCommunityEnabled(this@MainActivity, enabled)
                                    },
                                    onToggleMannheimOverlay = { enabled ->
                                        mapMannheimEnabled = enabled
                                        KlimaStore.setMapMannheimEnabled(this@MainActivity, enabled)
                                    },
                                    onToggleTimeline = { enabled ->
                                        val panelsOpen = showOverviewSheet || showStationList
                                        if (panelsOpen) {
                                            showOverviewSheet = false
                                            showStationList = false
                                            showMapPickerCard = false
                                            showMapScaleCard = false
                                            timelineEnabled = true
                                        } else {
                                            timelineEnabled = enabled
                                            if (enabled) {
                                                showMapPickerCard = false
                                                showMapScaleCard = false
                                            } else {
                                                timelinePlaying = false
                                            }
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        // Centered movable pin & manual-location banner while positioning pin (global or per-widget)
                        if (isEditingLocation) {
                            val activePinTint = if (editingTargetWidgetId != null) {
                                Color(WIDGET_PIN_COLOR)
                            } else {
                                Color(MANUAL_PIN_COLOR)
                            }
                            val editingWidgetNum = editingTargetWidgetId?.let { wid ->
                                val idx = placedWidgetIds.indexOf(wid)
                                if (idx >= 0) idx + 1 else null
                            }
                            val editingWidgetHasCustom = editingTargetWidgetId?.let {
                                KlimaStore.widgetManualLocation(this@MainActivity, it) != null
                            } == true

                            // Only show the center-screen movable pin once the camera has arrived at the saved pin
                            if (!isPinEditCameraSettling) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .size(6.dp)
                                        .background(Color(0x66000000), CircleShape)
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .offset(y = (-18.33f).dp)
                                        .size(44.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.LocationOn,
                                        contentDescription = "Manueller Standort-Pin",
                                        tint = activePinTint,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    if (editingWidgetNum != null) {
                                        Box(
                                            modifier = Modifier
                                                .offset(y = (-5.5).dp)
                                                .size(20.dp)
                                                .background(activePinTint, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "$editingWidgetNum",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Color.White
                                            )
                                        }
                                    }
                                }
                            }

                            Card(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .statusBarsPadding()
                                    .padding(16.dp)
                                    .fillMaxWidth(),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f)
                                ),
                                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.LocationOn,
                                            contentDescription = null,
                                            tint = activePinTint,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Column {
                                            Text(
                                                text = if (editingWidgetNum != null) {
                                                    "Standort Widget #$editingWidgetNum"
                                                } else {
                                                    "Manueller Widget-Standort"
                                                },
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = if (editingWidgetNum != null) {
                                                    "Für Widget #$editingWidgetNum auf dem Startbildschirm – Karte bewegen."
                                                } else {
                                                    "Für deine Homescreen-Widgets – Karte bewegen."
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    if (placedWidgetIds.isNotEmpty()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            FilterChip(
                                                selected = editingTargetWidgetId == null,
                                                onClick = {
                                                    editingTargetWidgetId = null
                                                    focusPinForEdit(manualLocation)
                                                },
                                                label = { Text("Standard") }
                                            )
                                            placedWidgetIds.forEachIndexed { idx, wid ->
                                                val hasOwn = KlimaStore.widgetManualLocation(this@MainActivity, wid) != null
                                                FilterChip(
                                                    selected = editingTargetWidgetId == wid,
                                                    onClick = {
                                                        editingTargetWidgetId = wid
                                                        val loc = KlimaStore.widgetManualLocationOrDefault(this@MainActivity, wid)
                                                            .let { GeoPoint(it.first, it.second) }
                                                        focusPinForEdit(loc)
                                                    },
                                                    label = {
                                                        Text(if (hasOwn) "Widget #${idx + 1} •" else "Widget #${idx + 1}")
                                                    }
                                                )
                                            }
                                        }
                                    } else {
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Widgets,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = "Kein Widget aktiv – jetzt hinzufügen?",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                FilledTonalButton(
                                                    onClick = {
                                                        val ok = requestPinKlimaWidget(this@MainActivity)
                                                        if (!ok) {
                                                            Toast.makeText(
                                                                this@MainActivity,
                                                                "Bitte lange auf den Startbildschirm tippen und „Klima Aachen“ unter Widgets wählen.",
                                                                Toast.LENGTH_LONG
                                                            ).show()
                                                        } else {
                                                            widgetPinsVersion++
                                                        }
                                                    },
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                    modifier = Modifier.height(30.dp)
                                                ) {
                                                    Text(
                                                        text = "Hinzufügen",
                                                        style = MaterialTheme.typography.labelSmall
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (editingTargetWidgetId != null && editingWidgetHasCustom) {
                                            TextButton(
                                                onClick = {
                                                    pinFocusJob?.cancel()
                                                    isPinEditCameraSettling = false
                                                    val wid = editingTargetWidgetId!!
                                                    KlimaStore.clearWidgetManualLocation(this@MainActivity, wid)
                                                    widgetPinsVersion++
                                                    scope.launch {
                                                        SensorWidget.syncAndUpdateAll(this@MainActivity)
                                                    }
                                                    isEditingLocation = false
                                                    if (returnToSettingsAfterEdit) {
                                                        settingsTargetWidgetId = wid
                                                        showSettings = true
                                                        returnToSettingsAfterEdit = false
                                                    }
                                                },
                                                colors = ButtonDefaults.textButtonColors(
                                                    contentColor = MaterialTheme.colorScheme.error
                                                ),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.DeleteOutline,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Text(
                                                    text = "Entfernen",
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                        Spacer(Modifier.weight(1f))
                                        TextButton(
                                            onClick = {
                                                pinFocusJob?.cancel()
                                                isPinEditCameraSettling = false
                                                val wid = editingTargetWidgetId
                                                editingLocation = manualLocation
                                                isEditingLocation = false
                                                if (returnToSettingsAfterEdit) {
                                                    settingsTargetWidgetId = wid
                                                    showSettings = true
                                                    returnToSettingsAfterEdit = false
                                                }
                                            },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = "Abbrechen",
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                        Spacer(Modifier.width(4.dp))
                                        Button(
                                            onClick = {
                                                pinFocusJob?.cancel()
                                                isPinEditCameraSettling = false
                                                val wid = editingTargetWidgetId
                                                if (wid != null) {
                                                    KlimaStore.saveWidgetManualLocation(
                                                        this@MainActivity,
                                                        wid,
                                                        editingLocation.latitude,
                                                        editingLocation.longitude
                                                    )
                                                    widgetPinsVersion++
                                                } else {
                                                    manualLocation = editingLocation
                                                    KlimaStore.saveFallbackLocation(
                                                        this@MainActivity,
                                                        editingLocation.latitude,
                                                        editingLocation.longitude
                                                    )
                                                    widgetPinsVersion++
                                                }
                                                scope.launch {
                                                    SensorWidget.syncAndUpdateAll(this@MainActivity)
                                                }
                                                isEditingLocation = false
                                                if (returnToSettingsAfterEdit) {
                                                    settingsTargetWidgetId = wid
                                                    showSettings = true
                                                    returnToSettingsAfterEdit = false
                                                }
                                            }
                                        ) {
                                            Text("Speichern")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = showSettings,
                    enter = slideInHorizontally(
                        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
                        initialOffsetX = { it / 4 }
                    ) + fadeIn(animationSpec = tween(durationMillis = 200)),
                    exit = slideOutHorizontally(
                        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                        targetOffsetX = { it / 4 }
                    ) + fadeOut(animationSpec = tween(durationMillis = 160))
                ) {
                    SettingsScreen(
                        initialWidgetId = settingsTargetWidgetId,
                        initialTab = settingsInitialTab,
                        settingsOpenSeq = settingsOpenSeq,
                        locationRefreshKey = widgetPinsVersion,
                        isCheckingUpdate = isCheckingUpdate,
                        hasAvailableUpdate = BuildConfig.ENABLE_IN_APP_UPDATER && availableUpdate != null,
                        isRefreshingData = isRefreshingStations,
                        lastRefreshMs = lastRefreshMs,
                        onRefreshData = { refreshStations(manual = true) },
                        inAppDwdAlertsEnabled = inAppDwdAlertsEnabled,
                        dismissedDwdAlertCount = dismissedDwdAlertIds.size,
                        onToggleInAppDwdAlerts = { enabled ->
                            inAppDwdAlertsEnabled = enabled
                            KlimaStore.setInAppDwdAlertsEnabled(this@MainActivity, enabled)
                            if (!enabled) showDwdAlertsSheet = false
                        },
                        onClearDismissedDwdAlerts = {
                            KlimaStore.clearDismissedDwdAlerts(this@MainActivity)
                            dismissedDwdAlertIds = emptySet()
                            Toast.makeText(this@MainActivity, "Ignorierte Warnungen wiederhergestellt", Toast.LENGTH_SHORT).show()
                        },
                        hasBackgroundLocationPermission = remember(permissionTrigger, showSettings) {
                            hasBackgroundLocationPermission()
                        },
                        onRequestBackgroundLocation = {
                            if (!hasLocationPermission()) {
                                permissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            } else {
                                showBackgroundLocationDisclosure = true
                            }
                        },
                        onBack = { showSettings = false },
                        onCheckForUpdate = { checkForUpdatesManually() },
                        ignoredCount = remember(ignoreVersion) { StationIgnores.ignoredCount() },
                        onOpenIgnoreSheet = {
                            ignoreFocusName = null
                            showIgnoreSheet = true
                        },
                        onOpenInfo = { showInfo = true },
                        onStationCountChanged = { count -> nearestStationCount = count },
                        onPickManualLocationOnMap = { wid ->
                            startEditingPin(targetWidgetId = wid, returnToSettings = true)
                        },
                        onWidgetPinsChanged = { widgetPinsVersion++ },
                        onPinnedStationsChanged = {
                            val pinnedSet = KlimaStore.pinnedStations(this@MainActivity)
                            pinnedStationNames = pinnedSet
                            rawStations = rawStations.map { it.copy(isPinned = it.name in pinnedSet) }
                            selectedStation = selectedStation?.let { it.copy(isPinned = it.name in pinnedSet) }
                        },
                        onMapVisualSettingsChanged = {
                            mapRelativeScale = KlimaStore.isMapRelativeScale(this@MainActivity)
                            mapGradientOverlay = KlimaStore.isMapGradientOverlayEnabled(this@MainActivity)
                            mapThemeMode = KlimaStore.mapThemeMode(this@MainActivity)
                            mapBaseLayer = KlimaStore.mapBaseLayer(this@MainActivity)
                            mapMarkerTextMode = KlimaStore.mapMarkerTextMode(this@MainActivity)
                            missingMetricDisplayMode = KlimaStore.missingMetricDisplayMode(this@MainActivity)
                            mapKlimanetzEnabled = KlimaStore.isMapKlimanetzEnabled(this@MainActivity)
                            mapAirQualityEnabled = KlimaStore.isMapAirQualityEnabled(this@MainActivity)
                            mapPassiveNo2Enabled = KlimaStore.isMapPassiveNo2Enabled(this@MainActivity)
                            mapDwdEnabled = KlimaStore.isMapDwdEnabled(this@MainActivity)
                            mapRwthPhysikEnabled = KlimaStore.isMapRwthPhysikEnabled(this@MainActivity)
                            mapEdkaEnabled = KlimaStore.isMapEdkaEnabled(this@MainActivity)
                            mapCommunityEnabled = KlimaStore.isMapCommunityEnabled(this@MainActivity)
                            mapMannheimEnabled = KlimaStore.isMapMannheimEnabled(this@MainActivity)
                            mapTreeOverlay = KlimaStore.isMapTreeOverlayEnabled(this@MainActivity)
                            mapDistrictOverlay = KlimaStore.isMapDistrictOverlayEnabled(this@MainActivity)
                            mapLocationMarkersEnabled = KlimaStore.isMapLocationMarkersEnabled(this@MainActivity)
                        },
                        onSourcesChanged = {
                            StationIgnores.refresh(this@MainActivity)
                            mapKlimanetzEnabled = KlimaStore.isMapKlimanetzEnabled(this@MainActivity)
                            mapAirQualityEnabled = KlimaStore.isMapAirQualityEnabled(this@MainActivity)
                            mapPassiveNo2Enabled = KlimaStore.isMapPassiveNo2Enabled(this@MainActivity)
                            mapDwdEnabled = KlimaStore.isMapDwdEnabled(this@MainActivity)
                            mapRwthPhysikEnabled = KlimaStore.isMapRwthPhysikEnabled(this@MainActivity)
                            mapEdkaEnabled = KlimaStore.isMapEdkaEnabled(this@MainActivity)
                            mapCommunityEnabled = KlimaStore.isMapCommunityEnabled(this@MainActivity)
                            mapMannheimEnabled = KlimaStore.isMapMannheimEnabled(this@MainActivity)
                            timelineDataset24h = null
                            timelineDataset30d = null
                            ignoreVersion++
                            scope.launch { SensorWidget.syncAndUpdateAll(this@MainActivity) }
                        }
                    )
                }

                AnimatedVisibility(
                    visible = showInfo,
                    enter = slideInHorizontally(
                        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
                        initialOffsetX = { it / 4 }
                    ) + fadeIn(animationSpec = tween(durationMillis = 200)),
                    exit = slideOutHorizontally(
                        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                        targetOffsetX = { it / 4 }
                    ) + fadeOut(animationSpec = tween(durationMillis = 160))
                ) {
                    InfoScreen(
                        onBack = { showInfo = false }
                    )
                }

                // (OverviewDashboardSheet & StationListSheet are now rendered directly below CompactMapHeader inside the map Box!)

                if (selectedAirQualityStation != null) {
                    val aqSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
                    ModalBottomSheet(
                        onDismissRequest = { selectedAirQualityStation = null },
                        sheetState = aqSheetState
                    ) {
                        StationSheetWithIgnoreFooter(
                            stationName = selectedAirQualityStation!!.name,
                            selectedMetric = mapMetric,
                            onIgnore = { name ->
                                ignoreFocusName = name
                                showIgnoreSheet = true
                            }
                        ) {
                        AirQualityDetailSheet(
                            station = selectedAirQualityStation!!,
                            allStations = stations,
                            allAirQualityStations = airQualityStations,
                            rwthPhysikStation = rwthPhysikStation,
                            dwdOrsbachStation = dwdOrsbachStation,
                            referenceLocation = gpsLocation ?: manualLocation,
                            onPinnedChanged = { _, _ ->
                                val pinnedNow = KlimaStore.pinnedStations(this@MainActivity)
                                pinnedStationNames = pinnedNow
                                val ref = gpsLocation ?: manualLocation
                                val nrwLive = airQualityStations.filter { it.hasClimateData }.map {
                                    it.toClimateSensor(ref.latitude, ref.longitude, isPinned = it.name in pinnedNow)
                                }
                                if (nrwLive.isNotEmpty()) {
                                    KlimaStore.saveNrwClimateSensors(this@MainActivity, nrwLive)
                                }
                                scope.launch {
                                    SensorWidget.syncAndUpdateAll(this@MainActivity)
                                }
                            }
                        )
                        }
                    }
                }

                if (selectedRwthPhysikStation != null) {
                    val rwthSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
                    ModalBottomSheet(
                        onDismissRequest = { selectedRwthPhysikStation = null },
                        sheetState = rwthSheetState
                    ) {
                        StationSheetWithIgnoreFooter(
                            stationName = selectedRwthPhysikStation!!.name,
                            selectedMetric = mapMetric,
                            onIgnore = { name ->
                                ignoreFocusName = name
                                showIgnoreSheet = true
                            }
                        ) {
                        RwthPhysikDetailSheet(
                            station = selectedRwthPhysikStation!!,
                            allStations = stations,
                            allAirQualityStations = airQualityStations,
                            dwdOrsbachStation = dwdOrsbachStation,
                            referenceLocation = gpsLocation ?: manualLocation,
                            onPinnedChanged = { _, _ ->
                                pinnedStationNames = KlimaStore.pinnedStations(this@MainActivity)
                                selectedRwthPhysikStation?.let { rwth ->
                                    KlimaStore.saveRwthPhysikStation(this@MainActivity, rwth)
                                }
                                scope.launch {
                                    SensorWidget.syncAndUpdateAll(this@MainActivity)
                                }
                            }
                        )
                        }
                    }
                }

                if (selectedRwthKlimageoStation != null) {
                    val klimageoSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
                    ModalBottomSheet(
                        onDismissRequest = { selectedRwthKlimageoStation = null },
                        sheetState = klimageoSheetState
                    ) {
                        StationSheetWithIgnoreFooter(
                            stationName = selectedRwthKlimageoStation!!.name,
                            onIgnore = { name ->
                                ignoreFocusName = name
                                showIgnoreSheet = true
                            }
                        ) {
                        RwthKlimageoDetailSheet(
                            station = selectedRwthKlimageoStation!!,
                            allStations = stations,
                            referenceLocation = gpsLocation ?: manualLocation,
                            onStationRefreshed = { refreshed ->
                                rawRwthKlimageoStations = rawRwthKlimageoStations.map {
                                    if (it.stationId == refreshed.stationId) refreshed else it
                                }
                                selectedRwthKlimageoStation = refreshed
                                scope.launch(Dispatchers.IO) {
                                    KlimaStore.saveRwthKlimageoStation(this@MainActivity, refreshed)
                                }
                            },
                            onPinnedChanged = { _, _ ->
                                pinnedStationNames = KlimaStore.pinnedStations(this@MainActivity)
                                selectedRwthKlimageoStation?.let { geo ->
                                    if (geo.hasAnyReading) {
                                        KlimaStore.saveRwthKlimageoStation(this@MainActivity, geo)
                                    }
                                }
                                scope.launch {
                                    SensorWidget.syncAndUpdateAll(this@MainActivity)
                                }
                            }
                        )
                        }
                    }
                }

                if (selectedDwdOrsbachStation != null) {
                    val dwdSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
                    ModalBottomSheet(
                        onDismissRequest = { selectedDwdOrsbachStation = null },
                        sheetState = dwdSheetState
                    ) {
                        StationSheetWithIgnoreFooter(
                            stationName = selectedDwdOrsbachStation!!.name,
                            selectedMetric = mapMetric,
                            onIgnore = { name ->
                                ignoreFocusName = name
                                showIgnoreSheet = true
                            }
                        ) {
                        DwdOrsbachDetailSheet(
                            station = selectedDwdOrsbachStation!!,
                            allStations = stations,
                            allAirQualityStations = airQualityStations,
                            rwthPhysikStation = rwthPhysikStation,
                            referenceLocation = gpsLocation ?: manualLocation,
                            onPinnedChanged = { _, _ ->
                                pinnedStationNames = KlimaStore.pinnedStations(this@MainActivity)
                                selectedDwdOrsbachStation?.let { dwd ->
                                    KlimaStore.saveDwdOrsbachStation(this@MainActivity, dwd)
                                }
                                scope.launch {
                                    SensorWidget.syncAndUpdateAll(this@MainActivity)
                                }
                            }
                        )
                        }
                    }
                }

                if (selectedEdkaStation != null) {
                    val edkaSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
                    ModalBottomSheet(
                        onDismissRequest = { selectedEdkaStation = null },
                        sheetState = edkaSheetState
                    ) {
                        StationSheetWithIgnoreFooter(
                            stationName = selectedEdkaStation!!.name,
                            onIgnore = { name ->
                                ignoreFocusName = name
                                showIgnoreSheet = true
                            }
                        ) {
                        EdkaDetailSheet(
                            station = selectedEdkaStation!!,
                            allStations = stations,
                            referenceLocation = gpsLocation ?: manualLocation,
                            onPinnedChanged = { _, _ ->
                                pinnedStationNames = KlimaStore.pinnedStations(this@MainActivity)
                                selectedEdkaStation?.let { edka ->
                                    KlimaStore.saveEdkaStation(this@MainActivity, edka)
                                }
                                scope.launch {
                                    SensorWidget.syncAndUpdateAll(this@MainActivity)
                                }
                            }
                        )
                        }
                    }
                }

                if (selectedCommunityStation != null) {
                    val scSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
                    ModalBottomSheet(
                        onDismissRequest = { selectedCommunityStation = null },
                        sheetState = scSheetState
                    ) {
                        StationSheetWithIgnoreFooter(
                            stationName = selectedCommunityStation!!.displayName,
                            onIgnore = { name ->
                                ignoreFocusName = name
                                showIgnoreSheet = true
                            }
                        ) {
                        CommunitySensorDetailSheet(
                            station = selectedCommunityStation!!,
                            referenceLocation = gpsLocation ?: manualLocation,
                            allStations = stations
                        )
                        }
                    }
                }

                if (showCityComparisonSheet) {
                    val compareSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                    val compareRef = if (overviewManualPin) manualLocation else (gpsLocation ?: manualLocation)
                    val compareLocalSnapshot = remember(stations, compareRef, overviewStationCount, stationTrends) {
                        computeLocalOverviewSnapshot(
                            stations = stations,
                            referenceLocation = compareRef,
                            stationCount = overviewStationCount,
                            trends = stationTrends
                        )
                    }
                    ModalBottomSheet(
                        onDismissRequest = { showCityComparisonSheet = false },
                        sheetState = compareSheetState
                    ) {
                        CityComparisonSheet(
                            aachenStations = stations,
                            mannheimStations = mannheimStations,
                            localSnapshot = compareLocalSnapshot,
                            initialMetric = mapMetric,
                            onJumpToAachen = {
                                showCityComparisonSheet = false
                                isMapNearMannheim = false
                                mapController?.stopAnimation(false)
                                mapController?.animateTo(
                                    GeoPoint(AACHEN_CENTER_LAT_LON.first, AACHEN_CENTER_LAT_LON.second),
                                    12.3,
                                    320L
                                )
                            },
                            onJumpToMannheim = {
                                showCityComparisonSheet = false
                                isMapNearMannheim = true
                                mapController?.stopAnimation(false)
                                mapController?.animateTo(
                                    GeoPoint(MannheimClimateApi.CENTER.first, MannheimClimateApi.CENTER.second),
                                    12.0,
                                    320L
                                )
                            },
                            onSelectAachenStation = { st ->
                                showCityComparisonSheet = false
                                isMapNearMannheim = false
                                mapController?.stopAnimation(false)
                                mapController?.animateTo(GeoPoint(st.lat, st.lon), 15.0, 280L)
                                selectedStation = st
                                showBottomSheet = true
                            },
                            onSelectMannheimStation = { ma ->
                                showCityComparisonSheet = false
                                isMapNearMannheim = true
                                mapController?.stopAnimation(false)
                                mapController?.animateTo(GeoPoint(ma.lat, ma.lon), 12.5, 280L)
                                selectedMannheimStation = ma
                            }
                        )
                    }
                }

                if (selectedMannheimStation != null) {
                    val maSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
                    ModalBottomSheet(
                        onDismissRequest = { selectedMannheimStation = null },
                        sheetState = maSheetState
                    ) {
                        StationSheetWithIgnoreFooter(
                            stationName = selectedMannheimStation!!.displayName,
                            selectedMetric = mapMetric,
                            onIgnore = { name ->
                                ignoreFocusName = name
                                showIgnoreSheet = true
                            }
                        ) {
                            MannheimStationDetailSheet(
                                station = selectedMannheimStation!!,
                                referenceLocation = gpsLocation ?: manualLocation,
                                aachenStations = stations
                            )
                        }
                    }
                }

                if (showIgnoreSheet) {
                    val ignoreCandidates = remember(
                        rawStations, rawAirQualityStations, rawRwthPhysikStation, rawRwthKlimageoStations,
                        rawDwdOrsbachStation, rawEdkaStation, rawCommunityStations, rawMannheimStations, ignoreVersion
                    ) {
                        val allRaw = buildList {
                            rawStations.forEach {
                                add(IgnoreCandidate(it.name, "Klimanetz", sourceDeactivated = StationIgnores.isSourceRemoved("KLIMANETZ")))
                            }
                            rawAirQualityStations.forEach {
                                add(IgnoreCandidate(it.name, "NRW", sourceDeactivated = StationIgnores.isSourceRemoved("NRW")))
                            }
                            rawRwthPhysikStation?.let {
                                add(IgnoreCandidate(it.name, "RWTH", sourceDeactivated = StationIgnores.isSourceRemoved("RWTH")))
                            }
                            rawRwthKlimageoStations.forEach {
                                add(IgnoreCandidate(it.name, "RWTH", sourceDeactivated = StationIgnores.isSourceRemoved("RWTH")))
                            }
                            rawDwdOrsbachStation?.let {
                                add(IgnoreCandidate(it.name, "DWD", sourceDeactivated = StationIgnores.isSourceRemoved("DWD")))
                            }
                            rawEdkaStation?.let {
                                add(IgnoreCandidate(it.name, "EDKA", sourceDeactivated = StationIgnores.isSourceRemoved("EDKA")))
                            }
                            rawCommunityStations.forEach {
                                add(IgnoreCandidate(it.displayName, "Community", sourceDeactivated = StationIgnores.isSourceRemoved("COMMUNITY")))
                            }
                            rawMannheimStations.forEach {
                                add(IgnoreCandidate(it.displayName, "Mannheim", sourceDeactivated = StationIgnores.isSourceRemoved("MANNHEIM")))
                            }
                        }
                        val knownNames = allRaw.mapTo(mutableSetOf()) { it.name }
                        val syntheticIgnored = StationIgnores.allIgnoredStationNamesIncludingMetrics()
                            .filter { it !in knownNames }
                            .map { ignoredName ->
                                val (srcLabel, srcKey) = when {
                                    ignoredName.startsWith("Mannheim ") -> "Mannheim" to "MANNHEIM"
                                    ignoredName.startsWith("Sensor #") -> "Community" to "COMMUNITY"
                                    ignoredName.startsWith("RWTH") -> "RWTH" to "RWTH"
                                    ignoredName.startsWith("DWD") -> "DWD" to "DWD"
                                    ignoredName.contains("Merzbrück", ignoreCase = true) || ignoredName.contains("EDKA", ignoreCase = true) -> "EDKA" to "EDKA"
                                    ignoredName in setOf("Aachen-Burtscheid", "Aachen Wilhelmstraße", "Aachen Adalbertsteinweg", "Aachen-Haaren") -> "NRW" to "NRW"
                                    else -> "Klimanetz" to "KLIMANETZ"
                                }
                                IgnoreCandidate(
                                    name = ignoredName,
                                    sourceLabel = srcLabel,
                                    sourceDeactivated = StationIgnores.isSourceRemoved(srcKey)
                                )
                            }
                        (allRaw + syntheticIgnored).distinctBy { it.name }
                    }
                    StationIgnoreSheet(
                        candidates = ignoreCandidates,
                        focusName = ignoreFocusName,
                        onChanged = {
                            ignoreVersion++
                            scope.launch { SensorWidget.syncAndUpdateAll(this@MainActivity) }
                        },
                        onDismiss = { showIgnoreSheet = false }
                    )
                }

                if (showDwdAlertsSheet) {
                    val alertsSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
                    ModalBottomSheet(
                        onDismissRequest = { showDwdAlertsSheet = false },
                        sheetState = alertsSheetState
                    ) {
                        DwdAlertsDetailSheet(
                            alerts = visibleDwdAlerts,
                            onDismissAlert = { alert -> dismissDwdAlert(alert) }
                        )
                    }
                }

                if (showBottomSheet && selectedStation != null) {
                    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
                    ModalBottomSheet(
                        onDismissRequest = { showBottomSheet = false },
                        sheetState = sheetState
                    ) {
                        StationSheetWithIgnoreFooter(
                            stationName = selectedStation!!.name,
                            selectedMetric = mapMetric,
                            onIgnore = { name ->
                                ignoreFocusName = name
                                showIgnoreSheet = true
                            }
                        ) {
                        StationDetails(
                            station = selectedStation!!,
                            allStations = stations,
                            airQualityStations = airQualityStations,
                            rwthPhysikStation = rwthPhysikStation,
                            dwdOrsbachStation = dwdOrsbachStation,
                            mannheimStations = if (!StationIgnores.isSourceRemoved("MANNHEIM") && mapMannheimEnabled) mannheimStations else emptyList(),
                            stationTrends = stationTrends,
                            referenceLocation = gpsLocation ?: manualLocation,
                            onPinnedChanged = { stationName, pinned ->
                                pinnedStationNames = KlimaStore.pinnedStations(this@MainActivity)
                                rawStations = rawStations.map {
                                    if (it.name == stationName) it.copy(isPinned = pinned) else it
                                }
                                selectedStation = selectedStation?.let {
                                    if (it.name == stationName) it.copy(isPinned = pinned) else it
                                }
                                scope.launch {
                                    SensorWidget.syncAndUpdateAll(this@MainActivity)
                                }
                            },
                            onSelectMannheimStation = { ma ->
                                showBottomSheet = false
                                isMapNearMannheim = true
                                mapController?.stopAnimation(false)
                                mapController?.animateTo(GeoPoint(ma.lat, ma.lon), 12.5, 280L)
                                selectedMannheimStation = ma
                            }
                        )
                        }
                    }
                }

                if (showWidgetPinDialog) {
                    val dialogCs = MaterialTheme.colorScheme
                    val dialogDark = isSystemInDarkTheme()
                    val dialogPreviewState = remember(stations, gpsLocation, manualLocation) {
                        val ref = gpsLocation ?: manualLocation
                        val source = stations.ifEmpty {
                            listOf(
                                Sensor("Elisenbrunnen", 0.4, 50.774, 6.084, 19.6, 14.2, 22.1, 58.0, 1015.0, 2.8, gust = 5.4, windDir = "SW", solarRadiation = 410.0),
                                Sensor("Lousberg", 1.1, 50.785, 6.082, 18.2, 13.0, 20.8, 63.0, 1014.0, 4.1, gust = 7.2, windDir = "W", solarRadiation = 460.0),
                                Sensor("Burtscheid", 1.5, 50.764, 6.091, 20.1, 14.5, 22.8, 55.0, 1015.0, 2.2, gust = 4.6, windDir = "SW", solarRadiation = 390.0)
                            )
                        }
                        val nearest = source.map { s ->
                            s.copy(distanceKm = KlimaApi.distanceKm(ref.latitude, ref.longitude, s.lat, s.lon))
                        }.sortedBy { it.distanceKm }.take(3)
                        WidgetDisplayState(
                            nearestStations = nearest,
                            extraPinned = emptyList(),
                            error = null,
                            effectiveManual = false,
                            isAutoFallback = false,
                            showAverage = true,
                            metrics = WidgetMetric.DEFAULTS,
                            overflowMode = WidgetOverflowMode.SHRINK,
                            textScale = 1.0f,
                            bgOpacity = 1.0f,
                            showTrend = true,
                            excludeStale = true,
                            stationTrends = emptyMap(),
                            averageTrend = null
                        )
                    }

                    AlertDialog(
                        onDismissRequest = { showWidgetPinDialog = false },
                        icon = {
                            Icon(
                                imageVector = Icons.Default.Widgets,
                                contentDescription = null,
                                tint = dialogCs.primary
                            )
                        },
                        title = {
                            Text(
                                text = "Klima-Widget hinzufügen?",
                                style = MaterialTheme.typography.titleMedium,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        },
                        text = {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Compact live widget preview inside the prompt dialog
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(22.dp))
                                        .background(
                                            Brush.linearGradient(
                                                colors = if (dialogDark) {
                                                    listOf(Color(0xFF15272B), Color(0xFF1E3330), Color(0xFF1B2433))
                                                } else {
                                                    listOf(Color(0xFF7CB8B8), Color(0xFF9AC5A8), Color(0xFF7FA8CE))
                                                }
                                            )
                                        )
                                        .padding(10.dp)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(dialogCs.surface)
                                            .border(
                                                width = 1.dp,
                                                color = dialogCs.outlineVariant.copy(alpha = 0.45f),
                                                shape = RoundedCornerShape(18.dp)
                                            )
                                            .padding(8.dp)
                                    ) {
                                        BoxWithConstraints(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(114.dp)
                                        ) {
                                            val wDp = maxWidth.value.coerceAtLeast(180f)
                                            val bmp = remember(dialogPreviewState, wDp, dialogDark, dialogCs) {
                                                renderWidgetLivePreviewBitmap(
                                                    context = this@MainActivity,
                                                    displayState = dialogPreviewState,
                                                    widthDp = wDp,
                                                    heightDp = 114f,
                                                    surfaceColor = dialogCs.surface.toArgb(),
                                                    surfaceVariantColor = dialogCs.surfaceVariant.toArgb(),
                                                    outlineColor = dialogCs.outline.toArgb(),
                                                    onSurfaceColor = dialogCs.onSurface.toArgb(),
                                                    onSurfaceVariantColor = dialogCs.onSurfaceVariant.toArgb(),
                                                    isDark = dialogDark
                                                )
                                            }
                                            Image(
                                                bitmap = bmp.asImageBitmap(),
                                                contentDescription = "Vorschau des Klima-Widgets",
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                        Spacer(Modifier.height(5.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth().height(22.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(11.dp),
                                                color = dialogCs.secondaryContainer
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.GpsFixed,
                                                        contentDescription = null,
                                                        tint = dialogCs.onSecondaryContainer,
                                                        modifier = Modifier.size(11.dp)
                                                    )
                                                    Text(
                                                        text = "GPS",
                                                        fontSize = 9.5.sp,
                                                        lineHeight = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = dialogCs.onSecondaryContainer
                                                    )
                                                }
                                            }
                                            Spacer(Modifier.weight(1f))
                                            Surface(
                                                shape = RoundedCornerShape(11.dp),
                                                color = dialogCs.surfaceVariant
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Refresh,
                                                        contentDescription = null,
                                                        tint = dialogCs.primary,
                                                        modifier = Modifier.size(11.dp)
                                                    )
                                                    Text(
                                                        text = "Live",
                                                        fontSize = 9.5.sp,
                                                        lineHeight = 11.sp,
                                                        color = dialogCs.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Text(
                                    text = "Behalte Temperatur, Wind und den Mittelwert direkt auf deinem Startbildschirm im Blick.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = dialogCs.onSurfaceVariant
                                )
                            }
                        },
                        confirmButton = {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Button(
                                    onClick = {
                                        showWidgetPinDialog = false
                                        val ok = requestPinKlimaWidget(this@MainActivity)
                                        if (!ok) {
                                            Toast.makeText(
                                                this@MainActivity,
                                                "Bitte lange auf den Startbildschirm tippen und „Klima Aachen“ aus den Widgets wählen.",
                                                Toast.LENGTH_LONG
                                            ).show()
                                        } else {
                                            widgetPinsVersion++
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Widget hinzufügen")
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TextButton(
                                        onClick = {
                                            KlimaStore.setWidgetPinPromptDismissedForever(this@MainActivity, true)
                                            showWidgetPinDialog = false
                                        },
                                        colors = ButtonDefaults.textButtonColors(
                                            contentColor = dialogCs.onSurfaceVariant
                                        ),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "Nicht mehr fragen",
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                    TextButton(
                                        onClick = { showWidgetPinDialog = false },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "Später",
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    )
                }

                val pendingUpdate = availableUpdate
                if (BuildConfig.ENABLE_IN_APP_UPDATER && showUpdateDialog && pendingUpdate != null) {
                    AppUpdateDialog(
                        update = pendingUpdate,
                        onSwitchToPreRelease = { beta ->
                            availableUpdate = UpdateCheckResult.UpdateAvailable(
                                currentVersion = pendingUpdate.currentVersion,
                                release = beta
                            )
                        },
                        onDismiss = { showUpdateDialog = false }
                    )
                }

                if (showBackgroundLocationDisclosure && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    BackgroundLocationDisclosureDialog(
                        onContinue = {
                            KlimaStore.setHasShownBackgroundLocationPrompt(this@MainActivity, true)
                            showBackgroundLocationDisclosure = false
                            backgroundLocationLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
                        },
                        onDismiss = {
                            KlimaStore.setHasShownBackgroundLocationPrompt(this@MainActivity, true)
                            showBackgroundLocationDisclosure = false
                        }
                    )
                }

            }
        }

        if (hasLocationPermission()) {
            UpdateWorker.schedule(this)
            UpdateWorker.refreshNow(this)
        } else {
            permissionLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun KlimaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> darkColorScheme(
            primary = Color(0xFF80D5C8),
            onPrimary = Color(0xFF003731),
            primaryContainer = Color(0xFF005048),
            onPrimaryContainer = Color(0xFF9CF2E4),
            secondary = Color(0xFFB1CCC5),
            onSecondary = Color(0xFF1D3530),
            secondaryContainer = Color(0xFF344B46),
            onSecondaryContainer = Color(0xFFCDE8E1),
            tertiary = Color(0xFFA8C9EC),
            onTertiary = Color(0xFF10324F),
            tertiaryContainer = Color(0xFF2A4966),
            onTertiaryContainer = Color(0xFFD0E4FF),
            surface = Color(0xFF0F1514),
            onSurface = Color(0xFFDEE4E1),
            surfaceContainerLow = Color(0xFF171D1C),
            surfaceContainer = Color(0xFF1B211F),
            surfaceContainerHigh = Color(0xFF252B29),
            surfaceContainerHighest = Color(0xFF303634),
            onSurfaceVariant = Color(0xFFBEC9C5),
            outlineVariant = Color(0xFF3F4946)
        )
        else -> lightColorScheme(
            primary = Color(0xFF006B60),
            onPrimary = Color.White,
            primaryContainer = Color(0xFF9CF2E4),
            onPrimaryContainer = Color(0xFF005048),
            secondary = Color(0xFF4B635D),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFCDE8E1),
            onSecondaryContainer = Color(0xFF344B46),
            tertiary = Color(0xFF42617F),
            onTertiary = Color.White,
            tertiaryContainer = Color(0xFFD0E4FF),
            onTertiaryContainer = Color(0xFF2A4966),
            surface = Color(0xFFF4FBF8),
            onSurface = Color(0xFF161D1B),
            surfaceContainerLow = Color(0xFFEEF5F2),
            surfaceContainer = Color(0xFFE9EFEC),
            surfaceContainerHigh = Color(0xFFE3EAE6),
            surfaceContainerHighest = Color(0xFFDDE4E1),
            onSurfaceVariant = Color(0xFF3F4946),
            outlineVariant = Color(0xFFBEC9C5)
        )
    }
    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        content = content
    )
}

private const val GPS_DOT_COLOR = 0xFF1E88E5.toInt()
private const val MANUAL_PIN_COLOR = 0xFFD32F2F.toInt()
private const val WIDGET_PIN_COLOR = 0xFF5E35B1.toInt()

private fun formatMapValue(value: Double, minDecimals: Int = 0, suffix: String = ""): String {
    val clean = if (value == 0.0) 0.0 else value
    val pattern = if (minDecimals > 0) "0." + "0".repeat(minDecimals) else "0"
    val formatted = DecimalFormat(pattern, DecimalFormatSymbols(Locale.GERMANY)).format(clean)
    return "$formatted$suffix"
}

private fun createBlueGpsDotBitmap(density: Float): Bitmap {
    val size = (18f * density).toInt().coerceAtLeast(32)
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val stroke = 2.5f * density
    val radius = size / 2f - stroke

    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = GPS_DOT_COLOR
        style = Paint.Style.FILL
    }
    val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = stroke
    }

    canvas.drawCircle(size / 2f, size / 2f, radius, fillPaint)
    canvas.drawCircle(size / 2f, size / 2f, radius, outlinePaint)
    return bmp
}

private data class WidgetPinInfo(
    val widgetId: Int,
    val displayNumber: Int,
    val location: GeoPoint,
    val nearestStations: List<Sensor>,
    val color: Int = WIDGET_PIN_COLOR,
    val showMarker: Boolean = true
)

private fun createManualPinDrawable(context: Context, density: Float): BitmapDrawable {
    val sizePx = (44f * density).roundToInt().coerceAtLeast(64)
    val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val vector = ContextCompat.getDrawable(context, R.drawable.ic_manual_pin)
    vector?.setBounds(0, 0, sizePx, sizePx)
    vector?.draw(canvas)
    return BitmapDrawable(context.resources, bmp)
}

private fun createWidgetPinDrawable(
    context: Context,
    density: Float,
    displayNumber: Int,
    pinColor: Int = WIDGET_PIN_COLOR
): BitmapDrawable {
    val sizePx = (42f * density).roundToInt().coerceAtLeast(60)
    val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val vector = ContextCompat.getDrawable(context, R.drawable.ic_manual_pin)?.mutate()
    vector?.setTint(pinColor)
    vector?.setBounds(0, 0, sizePx, sizePx)
    vector?.draw(canvas)

    // Solid filled pin head covering the inner hole completely + crisp white widget number
    val cx = sizePx * 0.5f
    val cy = sizePx * (9f / 24f)
    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = pinColor
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, cy, sizePx * 0.24f, fillPaint)

    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        textSize = sizePx * 0.30f
        typeface = android.graphics.Typeface.DEFAULT_BOLD
        textAlign = Paint.Align.CENTER
    }
    val fm = textPaint.fontMetrics
    val baseline = cy - (fm.ascent + fm.descent) / 2f
    canvas.drawText(displayNumber.toString(), cx, baseline, textPaint)
    return BitmapDrawable(context.resources, bmp)
}

enum class MapMetric(
    val label: String,
    val shortLabel: String,
    val unit: String,
    val markerSuffix: String,
    val minDecimals: Int,
    val minRelativeSpan: Double,
    val invertRelativeGradient: Boolean,
    val icon: ImageVector
) {
    TEMPERATURE("Temperatur", "Temp", "°C", "°", 1, 0.6, false, Icons.Default.Thermostat),
    WIND("Wind", "Wind", "m/s", "", 1, 0.5, false, Icons.Default.Air),
    GUST("Böen", "Böen", "m/s", "", 1, 1.0, false, Icons.Default.Storm),
    HUMIDITY("Feuchte", "Feuchte", "%", "%", 0, 4.0, true, Icons.Default.WaterDrop),
    SOLAR("Sonne", "Sonne", "W/m²", "", 0, 20.0, false, Icons.Default.WbSunny),
    PM10("PM10", "PM10", "µg/m³", "", 0, 8.0, false, Icons.Default.Grain),
    PM25("PM2.5", "PM2.5", "µg/m³", "", 0, 5.0, false, Icons.Default.Grain),
    NO2("NO₂", "NO₂", "µg/m³", "", 0, 10.0, false, Icons.Default.Science),
    RAIN("Niederschlag", "Regen", "mm", "", 1, 1.0, false, Icons.Default.Umbrella),
    PRESSURE("Luftdruck", "Druck", "hPa", "", 0, 3.0, false, Icons.Default.Speed);

    fun extractValue(s: Sensor): Double? = if (StationIgnores.isMetricIgnored(s.name, name)) null else rawValue(s)

    private fun rawValue(s: Sensor): Double? = when (this) {
        TEMPERATURE -> s.temperature
        WIND -> s.windSpeed
        GUST -> listOfNotNull(s.gust, s.windGust3s).maxOrNull()
        HUMIDITY -> s.humidity
        SOLAR -> s.solarRadiation
        PM10 -> s.pm10
        PM25 -> s.pm25
        NO2 -> s.no2
        RAIN -> s.rainMm
        PRESSURE -> s.pressure
    }
}

private data class FixedScaleBand(
    val upperExclusive: Double?,
    val color: Int
)

internal data class MapMetricStats(
    val min: Double,
    val mean: Double,
    val max: Double,
    val maxDeviation: Double
)

private val RELATIVE_MARKER_RAMP_STANDARD = listOf(
    0.00f to 0xFF1565C0.toInt(),
    0.20f to 0xFF1E88E5.toInt(),
    0.38f to 0xFF26A69A.toInt(),
    0.52f to 0xFF43A047.toInt(),
    0.68f to 0xFFD9A300.toInt(),
    0.84f to 0xFFFB8C00.toInt(),
    1.00f to 0xFFC62828.toInt()
)

private val RELATIVE_MARKER_RAMP_HUMIDITY = listOf(
    0.00f to 0xFFFB8C00.toInt(),
    0.25f to 0xFF66BB6A.toInt(),
    0.50f to 0xFF26A69A.toInt(),
    0.75f to 0xFF1E88E5.toInt(),
    1.00f to 0xFF1565C0.toInt()
)

// Diverging RdBu palette matching Umweltzwilling Aachen (temperature_anomaly_current_macspeedz)
private val UMWELTZWILLING_RDBU_RAMP = listOf(
    0.00f to 0xFF053061.toInt(),
    0.14f to 0xFF2166AC.toInt(),
    0.28f to 0xFF4393C3.toInt(),
    0.40f to 0xFF92C5DE.toInt(),
    0.47f to 0xFFD1E5F0.toInt(),
    0.50f to 0xFFF7F7F7.toInt(),
    0.53f to 0xFFFDDBC7.toInt(),
    0.60f to 0xFFF4A582.toInt(),
    0.72f to 0xFFD6604D.toInt(),
    0.86f to 0xFFB2182B.toInt(),
    1.00f to 0xFF67001F.toInt()
)

private fun relativeMarkerRamp(metric: MapMetric): List<Pair<Float, Int>> =
    if (metric.invertRelativeGradient) RELATIVE_MARKER_RAMP_HUMIDITY else RELATIVE_MARKER_RAMP_STANDARD

private fun fixedScaleBands(metric: MapMetric): List<FixedScaleBand> = when (metric) {
    MapMetric.TEMPERATURE -> listOf(
        FixedScaleBand(0.0, 0xFF1565C0.toInt()),
        FixedScaleBand(5.0, 0xFF42A5F5.toInt()),
        FixedScaleBand(10.0, 0xFF66BB6A.toInt()),
        FixedScaleBand(15.0, 0xFFE6B800.toInt()),
        FixedScaleBand(20.0, 0xFFFB8C00.toInt()),
        FixedScaleBand(25.0, 0xFFEF5350.toInt()),
        FixedScaleBand(null, 0xFFC62828.toInt())
    )
    MapMetric.WIND -> listOf(
        FixedScaleBand(2.0, 0xFF42A5F5.toInt()),
        FixedScaleBand(5.0, 0xFF26A69A.toInt()),
        FixedScaleBand(8.0, 0xFFFFA726.toInt()),
        FixedScaleBand(12.0, 0xFFEF5350.toInt()),
        FixedScaleBand(null, 0xFFB71C1C.toInt())
    )
    MapMetric.GUST -> listOf(
        FixedScaleBand(5.0, 0xFF42A5F5.toInt()),
        FixedScaleBand(10.0, 0xFF26A69A.toInt()),
        FixedScaleBand(15.0, 0xFFFB8C00.toInt()),
        FixedScaleBand(20.0, 0xFFEF5350.toInt()),
        FixedScaleBand(null, 0xFFB71C1C.toInt())
    )
    MapMetric.HUMIDITY -> listOf(
        FixedScaleBand(35.0, 0xFFFB8C00.toInt()),
        FixedScaleBand(55.0, 0xFF66BB6A.toInt()),
        FixedScaleBand(75.0, 0xFF26A69A.toInt()),
        FixedScaleBand(90.0, 0xFF42A5F5.toInt()),
        FixedScaleBand(null, 0xFF1565C0.toInt())
    )
    MapMetric.SOLAR -> listOf(
        FixedScaleBand(50.0, 0xFF546E7A.toInt()),
        FixedScaleBand(200.0, 0xFF26A69A.toInt()),
        FixedScaleBand(450.0, 0xFFE6B800.toInt()),
        FixedScaleBand(700.0, 0xFFFB8C00.toInt()),
        FixedScaleBand(null, 0xFFE53935.toInt())
    )
    MapMetric.PM10 -> listOf(
        FixedScaleBand(20.0, 0xFF43A047.toInt()),
        FixedScaleBand(35.0, 0xFF9CCC65.toInt()),
        FixedScaleBand(50.0, 0xFFE6B800.toInt()),
        FixedScaleBand(100.0, 0xFFFB8C00.toInt()),
        FixedScaleBand(null, 0xFFC62828.toInt())
    )
    MapMetric.PM25 -> listOf(
        FixedScaleBand(10.0, 0xFF43A047.toInt()),
        FixedScaleBand(20.0, 0xFF9CCC65.toInt()),
        FixedScaleBand(25.0, 0xFFE6B800.toInt()),
        FixedScaleBand(50.0, 0xFFFB8C00.toInt()),
        FixedScaleBand(null, 0xFFC62828.toInt())
    )
    MapMetric.NO2 -> listOf(
        FixedScaleBand(20.0, 0xFF43A047.toInt()),
        FixedScaleBand(40.0, 0xFF9CCC65.toInt()),
        FixedScaleBand(100.0, 0xFFE6B800.toInt()),
        FixedScaleBand(200.0, 0xFFFB8C00.toInt()),
        FixedScaleBand(null, 0xFFC62828.toInt())
    )
    MapMetric.RAIN -> listOf(
        FixedScaleBand(0.1, 0xFF78909C.toInt()),
        FixedScaleBand(1.0, 0xFF42A5F5.toInt()),
        FixedScaleBand(4.0, 0xFF1E88E5.toInt()),
        FixedScaleBand(10.0, 0xFF1565C0.toInt()),
        FixedScaleBand(null, 0xFF6A1B9A.toInt())
    )
    MapMetric.PRESSURE -> listOf(
        FixedScaleBand(995.0, 0xFF1565C0.toInt()),
        FixedScaleBand(1008.0, 0xFF42A5F5.toInt()),
        FixedScaleBand(1020.0, 0xFF43A047.toInt()),
        FixedScaleBand(1030.0, 0xFFE6B800.toInt()),
        FixedScaleBand(null, 0xFFFB8C00.toInt())
    )
}

private fun interpolateRgbRamp(t: Float, stops: List<Pair<Float, Int>>): Int {
    val clamped = t.coerceIn(0f, 1f)
    if (clamped <= stops.first().first) return stops.first().second
    if (clamped >= stops.last().first) return stops.last().second
    for (i in 0 until stops.lastIndex) {
        val (t0, c0) = stops[i]
        val (t1, c1) = stops[i + 1]
        if (clamped <= t1) {
            val f = ((clamped - t0) / (t1 - t0)).coerceIn(0f, 1f)
            val r = (android.graphics.Color.red(c0) + (android.graphics.Color.red(c1) - android.graphics.Color.red(c0)) * f).roundToInt()
            val g = (android.graphics.Color.green(c0) + (android.graphics.Color.green(c1) - android.graphics.Color.green(c0)) * f).roundToInt()
            val b = (android.graphics.Color.blue(c0) + (android.graphics.Color.blue(c1) - android.graphics.Color.blue(c0)) * f).roundToInt()
            return android.graphics.Color.rgb(r, g, b)
        }
    }
    return stops.last().second
}

private fun computeMapMetricStats(stations: List<Sensor>, metric: MapMetric): MapMetricStats? {
    val nowMs = System.currentTimeMillis()
    val freshValues = stations.filter { !it.isStale(nowMs) }.mapNotNull { metric.extractValue(it) }
    val values = freshValues.ifEmpty { stations.mapNotNull { metric.extractValue(it) } }
    if (values.isEmpty()) return null
    val min = values.min()
    val max = values.max()
    val mean = values.average()
    val maxDev = max(max - mean, mean - min).coerceAtLeast(metric.minRelativeSpan * 0.5)
    return MapMetricStats(min = min, mean = mean, max = max, maxDeviation = maxDev)
}

internal fun fixedColorForMetric(metric: MapMetric, value: Double?): Int {
    if (value == null) return 0xFF78909C.toInt()
    val bands = fixedScaleBands(metric)
    for (band in bands) {
        if (band.upperExclusive == null || value < band.upperExclusive) {
            return band.color
        }
    }
    return bands.last().color
}

internal fun relativeColorForMetric(metric: MapMetric, value: Double?, stats: MapMetricStats?): Int {
    if (value == null) return 0xFF78909C.toInt()
    if (stats == null) return fixedColorForMetric(metric, value)
    val span = stats.max - stats.min
    val t = if (span >= metric.minRelativeSpan) {
        ((value - stats.min) / span).toFloat()
    } else {
        val half = metric.minRelativeSpan * 0.5
        ((value - (stats.mean - half)) / metric.minRelativeSpan).toFloat()
    }.coerceIn(0f, 1f)
    return interpolateRgbRamp(t, relativeMarkerRamp(metric))
}

private data class GradientOverlayData(
    val bitmap: Bitmap,
    val north: Double,
    val south: Double,
    val west: Double,
    val east: Double
)

private fun latToMercatorY(latDeg: Double): Double {
    val rad = Math.toRadians(latDeg.coerceIn(-85.0, 85.0))
    return ln(tan(PI / 4.0 + rad / 2.0))
}

private fun mercatorYToLat(mercY: Double): Double =
    Math.toDegrees(2.0 * atan(exp(mercY)) - PI / 2.0)

private fun buildRelativeGradientOverlayData(
    stations: List<Sensor>,
    metric: MapMetric,
    stats: MapMetricStats?
): GradientOverlayData? {
    if (stats == null) return null
    val nowMs = System.currentTimeMillis()
    val fresh = stations.mapNotNull { s ->
        if (s.isStale(nowMs)) return@mapNotNull null
        val v = metric.extractValue(s) ?: return@mapNotNull null
        Triple(s.lat, s.lon, v)
    }
    val points = if (fresh.size >= 2) fresh else stations.mapNotNull { s ->
        val v = metric.extractValue(s) ?: return@mapNotNull null
        Triple(s.lat, s.lon, v)
    }
    if (points.size < 2) return null

    var minLat = Double.POSITIVE_INFINITY
    var maxLat = Double.NEGATIVE_INFINITY
    var minLon = Double.POSITIVE_INFINITY
    var maxLon = Double.NEGATIVE_INFINITY
    for ((lat, lon, _) in points) {
        if (lat < minLat) minLat = lat
        if (lat > maxLat) maxLat = lat
        if (lon < minLon) minLon = lon
        if (lon > maxLon) maxLon = lon
    }

    val padLat = 0.036 // ~4 km feathering margin
    val padLon = 0.056 // ~4 km at 50.77°N
    val north = maxLat + padLat
    val south = minLat - padLat
    val west = minLon - padLon
    val east = maxLon + padLon

    val mercNorth = latToMercatorY(north)
    val mercSouth = latToMercatorY(south)
    val mercSpanY = (mercNorth - mercSouth).coerceAtLeast(1e-6)
    val radSpanX = Math.toRadians((east - west).coerceAtLeast(1e-6))

    val width = 180
    val height = ((mercSpanY / radSpanX) * width).roundToInt().coerceIn(100, 220)

    val centerLat = (north + south) * 0.5
    val centerLon = (east + west) * 0.5
    val kmPerDegLat = 111.32
    val kmPerDegLon = 111.32 * cos(Math.toRadians(centerLat))

    val n = points.size
    val sx = FloatArray(n)
    val sy = FloatArray(n)
    val sv = FloatArray(n)
    for (i in 0 until n) {
        val (lat, lon, v) = points[i]
        sx[i] = ((lon - centerLon) * kmPerDegLon).toFloat()
        sy[i] = ((lat - centerLat) * kmPerDegLat).toFloat()
        sv[i] = v.toFloat()
    }

    val pixels = IntArray(width * height)
    val mean = stats.mean
    val invMaxDev = 1.0 / stats.maxDeviation
    val invert = metric.invertRelativeGradient
    val rFull = 1.6f
    val rFade = 3.6f
    val rFadeSq = rFade * rFade
    val invFadeSpan = 1f / (rFade - rFull)

    val colPxKm = FloatArray(width)
    for (gx in 0 until width) {
        val lon = west + ((gx + 0.5) / width) * (east - west)
        colPxKm[gx] = ((lon - centerLon) * kmPerDegLon).toFloat()
    }

    for (gy in 0 until height) {
        val mercY = mercNorth - ((gy + 0.5) / height) * mercSpanY
        val lat = mercatorYToLat(mercY)
        val pyKm = ((lat - centerLat) * kmPerDegLat).toFloat()
        val rowOffset = gy * width

        for (gx in 0 until width) {
            val pxKm = colPxKm[gx]
            var wSum = 0f
            var vSum = 0f
            var minD2 = Float.MAX_VALUE
            for (i in 0 until n) {
                val dx = pxKm - sx[i]
                val dy = pyKm - sy[i]
                val d2 = dx * dx + dy * dy
                if (d2 < minD2) minD2 = d2
                val d2s = d2 + 0.12f
                val w = 1f / (d2s * d2s)
                wSum += w
                vSum += w * sv[i]
            }

            if (minD2 >= rFadeSq || wSum <= 0f) {
                pixels[rowOffset + gx] = 0
                continue
            }

            val edgeMask = if (minD2 <= rFull * rFull) {
                1f
            } else {
                val dKm = sqrt(minD2)
                val f = ((dKm - rFull) * invFadeSpan).coerceIn(0f, 1f)
                1f - (f * f * (3f - 2f * f))
            }

            val v = (vSum / wSum).toDouble()
            val u = ((v - mean) * invMaxDev).coerceIn(-1.0, 1.0)
            val t = (if (invert) (1.0 - u) * 0.5 else (u + 1.0) * 0.5).toFloat()
            val rgb = interpolateRgbRamp(t, UMWELTZWILLING_RDBU_RAMP)
            val absU = abs(u).toFloat()
            val baseAlpha = 0.26f + 0.42f * absU.pow(0.75f)
            val alpha = (255f * baseAlpha * edgeMask).roundToInt().coerceIn(0, 255)
            pixels[rowOffset + gx] = (alpha shl 24) or (rgb and 0x00FFFFFF)
        }
    }

    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    bmp.setPixels(pixels, 0, width, 0, 0, width, height)
    return GradientOverlayData(
        bitmap = bmp,
        north = north,
        south = south,
        west = west,
        east = east
    )
}

private class RelativeGradientOverlay : Overlay() {
    @Volatile
    private var data: GradientOverlayData? = null
    private val topLeftPt = Point()
    private val bottomRightPt = Point()
    private val dstRect = Rect()
    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    fun setData(newData: GradientOverlayData?) {
        data = newData
    }

    override fun draw(canvas: Canvas?, projection: Projection?) {
        val d = data ?: return
        val c = canvas ?: return
        val p = projection ?: return
        if (d.bitmap.isRecycled) return
        p.toPixels(GeoPoint(d.north, d.west), topLeftPt)
        p.toPixels(GeoPoint(d.south, d.east), bottomRightPt)
        dstRect.set(topLeftPt.x, topLeftPt.y, bottomRightPt.x, bottomRightPt.y)
        if (dstRect.width() <= 0 || dstRect.height() <= 0) return
        c.drawBitmap(d.bitmap, null, dstRect, bitmapPaint)
    }
}

/**
 * Google-Maps-style one-finger zoom: double-tap and hold, then drag down to zoom in or up to zoom out.
 * Handled directly in [onTouchEvent] (before osmdroid's GestureDetector & MultiTouchController) so
 * Android's GestureDetector LONG_PRESS timeout (~400 ms) never interrupts a held double-tap drag.
 * A quick double-tap without dragging keeps the standard animated zoom-in at the tapped position.
 */
private class DoubleTapDragZoomOverlay(context: Context) : Overlay() {
    private val density = context.resources.displayMetrics.density
    private val viewConfig = ViewConfiguration.get(context)
    private val touchSlop = viewConfig.scaledTouchSlop.toFloat()
    private val doubleTapSlop = viewConfig.scaledDoubleTapSlop.toFloat()
    private val doubleTapTimeoutMs = maxOf(ViewConfiguration.getDoubleTapTimeout().toLong(), 320L)
    private val firstTapMaxDurationMs = 280L
    private val quickDoubleTapMaxDurationMs = 350L
    private val pixelsPerZoomLevel = 110f * density

    private var firstTapCandidate = false
    private var firstDownTimeMs = 0L
    private var firstDownX = 0f
    private var firstDownY = 0f

    private var lastTapUpTimeMs = 0L
    private var lastTapUpX = 0f
    private var lastTapUpY = 0f

    private var inDoubleTap = false
    private var isDraggingZoom = false
    private var secondDownTimeMs = 0L
    private var secondDownX = 0f
    private var secondDownY = 0f
    private var dragAnchorY = 0f
    private var startZoom = 14.0
    private var suppressSingleTapUntilMs = 0L

    override fun onTouchEvent(event: MotionEvent, mapView: MapView): Boolean {
        val action = event.actionMasked

        if (inDoubleTap) {
            when (action) {
                MotionEvent.ACTION_POINTER_DOWN -> {
                    // User added a second finger: hand off cleanly to multi-touch pinch zoom
                    inDoubleTap = false
                    isDraggingZoom = false
                    return false
                }

                MotionEvent.ACTION_MOVE -> {
                    if (!isDraggingZoom && abs(event.y - secondDownY) > touchSlop * 0.75f) {
                        isDraggingZoom = true
                        dragAnchorY = event.y
                        startZoom = mapView.zoomLevelDouble
                    }
                    if (isDraggingZoom) {
                        val dy = event.y - dragAnchorY
                        val zoomDelta = (dy / pixelsPerZoomLevel).toDouble()
                        val targetZoom = (startZoom + zoomDelta)
                            .coerceIn(mapView.minZoomLevel, mapView.maxZoomLevel)
                        mapView.controller.setZoom(targetZoom)
                    }
                    return true
                }

                MotionEvent.ACTION_UP -> {
                    val wasDragging = isDraggingZoom
                    val holdDurationMs = event.eventTime - secondDownTimeMs
                    inDoubleTap = false
                    isDraggingZoom = false
                    suppressSingleTapUntilMs = SystemClock.uptimeMillis() + 200L
                    if (!wasDragging && holdDurationMs <= quickDoubleTapMaxDurationMs) {
                        mapView.controller.zoomInFixing(secondDownX.toInt(), secondDownY.toInt())
                    }
                    return true
                }

                MotionEvent.ACTION_CANCEL -> {
                    inDoubleTap = false
                    isDraggingZoom = false
                    return true
                }
            }
            return true
        }

        when (action) {
            MotionEvent.ACTION_DOWN -> {
                val withinWindow = lastTapUpTimeMs > 0L &&
                    (event.eventTime - lastTapUpTimeMs) <= doubleTapTimeoutMs
                val withinSlop = withinWindow &&
                    hypot((event.x - lastTapUpX).toDouble(), (event.y - lastTapUpY).toDouble()) <= doubleTapSlop

                if (withinSlop) {
                    lastTapUpTimeMs = 0L
                    firstTapCandidate = false
                    inDoubleTap = true
                    isDraggingZoom = false
                    secondDownTimeMs = event.eventTime
                    secondDownX = event.x
                    secondDownY = event.y
                    dragAnchorY = event.y
                    startZoom = mapView.zoomLevelDouble
                    suppressSingleTapUntilMs = SystemClock.uptimeMillis() + doubleTapTimeoutMs + 150L
                    mapView.controller.stopAnimation(false)
                    return true
                } else {
                    firstTapCandidate = true
                    firstDownTimeMs = event.eventTime
                    firstDownX = event.x
                    firstDownY = event.y
                }
            }

            MotionEvent.ACTION_POINTER_DOWN -> {
                firstTapCandidate = false
                lastTapUpTimeMs = 0L
            }

            MotionEvent.ACTION_MOVE -> {
                if (firstTapCandidate &&
                    hypot((event.x - firstDownX).toDouble(), (event.y - firstDownY).toDouble()) > touchSlop
                ) {
                    firstTapCandidate = false
                }
            }

            MotionEvent.ACTION_UP -> {
                if (firstTapCandidate && (event.eventTime - firstDownTimeMs) <= firstTapMaxDurationMs) {
                    lastTapUpTimeMs = event.eventTime
                    lastTapUpX = event.x
                    lastTapUpY = event.y
                } else {
                    lastTapUpTimeMs = 0L
                }
                firstTapCandidate = false
            }

            MotionEvent.ACTION_CANCEL -> {
                firstTapCandidate = false
                lastTapUpTimeMs = 0L
            }
        }
        return false
    }

    override fun onSingleTapConfirmed(e: MotionEvent, mapView: MapView): Boolean =
        inDoubleTap || SystemClock.uptimeMillis() <= suppressSingleTapUntilMs

    override fun onDoubleTap(e: MotionEvent, mapView: MapView): Boolean =
        inDoubleTap || SystemClock.uptimeMillis() <= suppressSingleTapUntilMs
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CompactMapHeader(
    mapMetric: MapMetric,
    availableMetrics: List<MapMetric> = MapMetric.entries,
    mapBaseLayer: MapBaseLayer,
    mapThemeMode: MapThemeMode,
    stats: MapMetricStats?,
    useRelativeScale: Boolean,
    showKlimanetzOverlay: Boolean,
    showGradientOverlay: Boolean,
    showTreeOverlay: Boolean,
    showDistrictOverlay: Boolean,
    showAirQualityOverlay: Boolean,
    showPassiveNo2Overlay: Boolean,
    showRwthPhysikOverlay: Boolean,
    showDwdOverlay: Boolean,
    showEdkaOverlay: Boolean,
    showCommunityOverlay: Boolean,
    showMannheimOverlay: Boolean,
    showTimeline: Boolean,
    showMapSwitch: Boolean,
    showLegend: Boolean,
    hasAvailableUpdate: Boolean,
    containerColor: Color,
    contentColor: Color,
    onSelectMetric: (MapMetric) -> Unit,
    onToggleMapSwitch: () -> Unit,
    onToggleLegend: () -> Unit,
    onSelectBaseLayer: (MapBaseLayer) -> Unit,
    onSelectMapThemeMode: (MapThemeMode) -> Unit,
    onOpenInfo: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleRelativeScale: (Boolean) -> Unit,
    onToggleGradientOverlay: (Boolean) -> Unit,
    onToggleKlimanetzOverlay: (Boolean) -> Unit,
    onToggleTreeOverlay: (Boolean) -> Unit,
    onToggleDistrictOverlay: (Boolean) -> Unit,
    onToggleAirQualityOverlay: (Boolean) -> Unit,
    onTogglePassiveNo2Overlay: (Boolean) -> Unit,
    onToggleRwthPhysikOverlay: (Boolean) -> Unit,
    onToggleDwdOverlay: (Boolean) -> Unit,
    onToggleEdkaOverlay: (Boolean) -> Unit,
    onToggleCommunityOverlay: (Boolean) -> Unit,
    onToggleMannheimOverlay: (Boolean) -> Unit,
    onToggleTimeline: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val headerBg = colors.surfaceContainerLow.copy(alpha = 0.96f)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(28.dp),
        color = headerBg,
        tonalElevation = 4.dp,
        shadowElevation = 4.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Row 1: Expressive App-Icon Info Button + Title/City Average + Expressive Map, Layers & Settings buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // App Icon inside Material 3 Expressive Cookie9Sided shape, doubling as the Info button
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clickable(onClick = onOpenInfo),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(MaterialShapes.Cookie9Sided.toShape())
                            .background(colors.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_launcher_monochrome),
                            contentDescription = "Klima Aachen – Informationen & Klimanetz",
                            tint = colors.onPrimaryContainer,
                            modifier = Modifier
                                .size(38.dp)
                                .scale(1.26f)
                        )
                    }
                    // Subtle "i" badge aligned flush with the "Temperatur · Ø ..." line next to it
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = 4.dp, y = (-2).dp)
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(headerBg)
                            .padding(1.5.dp)
                            .clip(CircleShape)
                            .background(colors.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "i",
                            fontSize = 9.5.sp,
                            lineHeight = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.onPrimary
                        )
                    }
                }

                Spacer(Modifier.width(10.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
                ) {
                    Text(
                        text = "Klima Aachen",
                        style = MaterialTheme.typography.titleMedium,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val subtitle = if (stats != null) {
                        "Ø ${formatNum(stats.mean, mapMetric.minDecimals)} ${mapMetric.unit}"
                    } else {
                        "–"
                    }
                    Text(
                        text = subtitle,
                        fontSize = 12.sp,
                        lineHeight = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.width(6.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Dedicated Historical Timeline Toggle Button
                    val timelineBg by animateColorAsState(
                        targetValue = if (showTimeline) colors.primaryContainer else colors.surfaceContainerHighest,
                        label = "timelineBtnBg"
                    )
                    val timelineFg by animateColorAsState(
                        targetValue = if (showTimeline) colors.onPrimaryContainer else colors.onSurfaceVariant,
                        label = "timelineBtnFg"
                    )
                    val timelineRadius by animateDpAsState(
                        targetValue = if (showTimeline) 14.dp else 20.dp,
                        animationSpec = spring(dampingRatio = 0.72f, stiffness = 500f),
                        label = "timelineBtnRadius"
                    )
                    Surface(
                        onClick = { onToggleTimeline(!showTimeline) },
                        shape = RoundedCornerShape(timelineRadius),
                        color = timelineBg,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.History,
                                contentDescription = "Zeitstrahl (24h / 30 Tage)",
                                tint = timelineFg,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    // Quick Background Map Switch Button
                    val mapSwitchBg by animateColorAsState(
                        targetValue = if (showMapSwitch) colors.primaryContainer else colors.surfaceContainerHighest,
                        label = "mapSwitchBg"
                    )
                    val mapSwitchFg by animateColorAsState(
                        targetValue = if (showMapSwitch) colors.onPrimaryContainer else colors.onSurfaceVariant,
                        label = "mapSwitchFg"
                    )
                    val mapSwitchRadius by animateDpAsState(
                        targetValue = if (showMapSwitch) 14.dp else 20.dp,
                        animationSpec = spring(dampingRatio = 0.72f, stiffness = 500f),
                        label = "mapSwitchRadius"
                    )
                    Surface(
                        onClick = onToggleMapSwitch,
                        shape = RoundedCornerShape(mapSwitchRadius),
                        color = mapSwitchBg,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Layers,
                                contentDescription = "Karte & Ebenen (${mapBaseLayer.label})",
                                tint = mapSwitchFg,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                    val scaleToggleBg by animateColorAsState(
                        targetValue = if (showLegend) colors.primaryContainer else colors.surfaceContainerHighest,
                        label = "scaleToggleBg"
                    )
                    val scaleToggleFg by animateColorAsState(
                        targetValue = if (showLegend) colors.onPrimaryContainer else colors.onSurfaceVariant,
                        label = "scaleToggleFg"
                    )
                    val scaleToggleRadius by animateDpAsState(
                        targetValue = if (showLegend) 14.dp else 20.dp,
                        animationSpec = spring(dampingRatio = 0.72f, stiffness = 500f),
                        label = "scaleToggleRadius"
                    )
                    Surface(
                        onClick = onToggleLegend,
                        shape = RoundedCornerShape(scaleToggleRadius),
                        color = scaleToggleBg,
                        modifier = Modifier
                            .height(40.dp)
                            .widthIn(min = 40.dp)
                            .animateContentSize(animationSpec = spring(dampingRatio = 0.78f, stiffness = 460f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = if (showGradientOverlay) 9.dp else 0.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
                        ) {
                            Icon(
                                imageVector = if (useRelativeScale) {
                                    Icons.AutoMirrored.Filled.CompareArrows
                                } else {
                                    Icons.Default.Straighten
                                },
                                contentDescription = if (useRelativeScale) "Relative Farbskala" else "Feste Farbskala",
                                tint = scaleToggleFg,
                                modifier = Modifier.size(18.dp)
                            )
                            if (showGradientOverlay) {
                                Icon(
                                    imageVector = Icons.Default.Gradient,
                                    contentDescription = "Farbverlauf-Overlay aktiv",
                                    tint = if (showLegend) colors.onPrimaryContainer else colors.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    Box {
                        FilledTonalIconButton(
                            onClick = onOpenSettings,
                            shapes = IconButtonDefaults.shapes(),
                            modifier = Modifier.size(40.dp),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = colors.surfaceContainerHighest,
                                contentColor = colors.onSurfaceVariant
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Einstellungen",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        if (hasAvailableUpdate) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 4.dp, end = 4.dp)
                                    .size(8.dp)
                                    .background(colors.error, CircleShape)
                            )
                        }
                    }
                }
            }

            // Row 2: Material 3 Expressive Connected Button Group (horizontally scrollable for available metrics)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                val entries = availableMetrics.ifEmpty { listOf(MapMetric.TEMPERATURE) }
                val shapeSpring = remember { spring<Dp>(dampingRatio = 0.74f, stiffness = 520f) }
                entries.forEachIndexed { idx, metric ->
                    val selected = mapMetric == metric
                    val startRadius by animateDpAsState(
                        targetValue = if (selected || idx == 0) 16.dp else 6.dp,
                        animationSpec = shapeSpring,
                        label = "metricStartRadius"
                    )
                    val endRadius by animateDpAsState(
                        targetValue = if (selected || idx == entries.lastIndex) 16.dp else 6.dp,
                        animationSpec = shapeSpring,
                        label = "metricEndRadius"
                    )
                    val itemBg by animateColorAsState(
                        targetValue = if (selected) colors.primaryContainer else colors.surfaceContainerHighest,
                        label = "compactMetricBg"
                    )
                    val itemFg by animateColorAsState(
                        targetValue = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
                        label = "compactMetricFg"
                    )
                    val segShape = RoundedCornerShape(
                        topStart = startRadius,
                        bottomStart = startRadius,
                        topEnd = endRadius,
                        bottomEnd = endRadius
                    )
                    Column(
                        modifier = Modifier
                            .width(64.dp)
                            .height(44.dp)
                            .clip(segShape)
                            .background(itemBg)
                            .clickable { onSelectMetric(metric) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = metric.icon,
                            contentDescription = metric.label,
                            tint = itemFg,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.height(1.dp))
                        Text(
                            text = metric.shortLabel,
                            fontSize = 11.sp,
                            lineHeight = 13.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = itemFg,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            // Row 3a: Quick Expandable Background Map Switcher directly below the header
            AnimatedVisibility(
                visible = showMapSwitch,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.padding(12.dp)) {
                        HeaderMapSwitcherContent(
                            selectedLayer = mapBaseLayer,
                            themeMode = mapThemeMode,
                            showKlimanetzOverlay = showKlimanetzOverlay,
                            showTreeOverlay = showTreeOverlay,
                            showDistrictOverlay = showDistrictOverlay,
                            showAirQualityOverlay = showAirQualityOverlay,
                            showPassiveNo2Overlay = showPassiveNo2Overlay,
                            showRwthPhysikOverlay = showRwthPhysikOverlay,
                            showDwdOverlay = showDwdOverlay,
                            showEdkaOverlay = showEdkaOverlay,
                            showCommunityOverlay = showCommunityOverlay,
                            showMannheimOverlay = showMannheimOverlay,
                            onSelectLayer = onSelectBaseLayer,
                            onSelectThemeMode = onSelectMapThemeMode,
                            onToggleKlimanetzOverlay = onToggleKlimanetzOverlay,
                            onToggleTreeOverlay = onToggleTreeOverlay,
                            onToggleDistrictOverlay = onToggleDistrictOverlay,
                            onToggleAirQualityOverlay = onToggleAirQualityOverlay,
                            onTogglePassiveNo2Overlay = onTogglePassiveNo2Overlay,
                            onToggleRwthPhysikOverlay = onToggleRwthPhysikOverlay,
                            onToggleDwdOverlay = onToggleDwdOverlay,
                            onToggleEdkaOverlay = onToggleEdkaOverlay,
                            onToggleCommunityOverlay = onToggleCommunityOverlay,
                            onToggleMannheimOverlay = onToggleMannheimOverlay
                        )
                    }
                }
            }

            // Row 3b: Expandable color scale & gradient overlay legend directly below the header
            AnimatedVisibility(
                visible = showLegend,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.padding(10.dp)) {
                        MapColorScaleContent(
                            mapMetric = mapMetric,
                            useRelativeScale = useRelativeScale,
                            showGradientOverlay = showGradientOverlay,
                            stats = stats,
                            contentColor = contentColor,
                            onToggleRelativeScale = onToggleRelativeScale,
                            onToggleGradientOverlay = onToggleGradientOverlay
                        )
                    }
                }
            }
        }
    }
}

private fun mapPreviewDrawableRes(layer: MapBaseLayer): Int = when (layer) {
    MapBaseLayer.OSM -> R.drawable.map_preview_osm
    MapBaseLayer.STADTPLAN_AACHEN -> R.drawable.map_preview_stadtplan
    MapBaseLayer.TOPPLUS_GRAY -> R.drawable.map_preview_topplus_gray
    MapBaseLayer.TOPPLUS_COLOR -> R.drawable.map_preview_topplus_color
    MapBaseLayer.BASEMAP_DE -> R.drawable.map_preview_basemap_de
    MapBaseLayer.NRW_DOP -> R.drawable.map_preview_nrw_dop
}

@Composable
private fun HeaderMapSwitcherContent(
    selectedLayer: MapBaseLayer,
    themeMode: MapThemeMode,
    showKlimanetzOverlay: Boolean,
    showTreeOverlay: Boolean,
    showDistrictOverlay: Boolean,
    showAirQualityOverlay: Boolean,
    showPassiveNo2Overlay: Boolean,
    showRwthPhysikOverlay: Boolean,
    showDwdOverlay: Boolean,
    showEdkaOverlay: Boolean,
    showCommunityOverlay: Boolean,
    showMannheimOverlay: Boolean,
    onSelectLayer: (MapBaseLayer) -> Unit,
    onSelectThemeMode: (MapThemeMode) -> Unit,
    onToggleKlimanetzOverlay: (Boolean) -> Unit,
    onToggleTreeOverlay: (Boolean) -> Unit,
    onToggleDistrictOverlay: (Boolean) -> Unit,
    onToggleAirQualityOverlay: (Boolean) -> Unit,
    onTogglePassiveNo2Overlay: (Boolean) -> Unit,
    onToggleRwthPhysikOverlay: (Boolean) -> Unit,
    onToggleDwdOverlay: (Boolean) -> Unit,
    onToggleEdkaOverlay: (Boolean) -> Unit,
    onToggleCommunityOverlay: (Boolean) -> Unit,
    onToggleMannheimOverlay: (Boolean) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val systemDark = isSystemInDarkTheme()
    val previewDark = when (themeMode) {
        MapThemeMode.AUTO -> systemDark
        MapThemeMode.LIGHT -> false
        MapThemeMode.DARK -> true
    }
    val darkPreviewFilter = remember(previewDark) {
        if (previewDark) {
            ComposeColorFilter.colorMatrix(
                ComposeColorMatrix(
                    floatArrayOf(
                        -0.88f, 0f, 0f, 0f, 232f,
                        0f, -0.88f, 0f, 0f, 236f,
                        0f, 0f, -0.82f, 0f, 240f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        } else null
    }
    val shapeSpring = remember { spring<Dp>(dampingRatio = 0.74f, stiffness = 520f) }
    val orderedLayers = remember {
        listOf(
            MapBaseLayer.OSM,
            MapBaseLayer.STADTPLAN_AACHEN,
            MapBaseLayer.TOPPLUS_GRAY,
            MapBaseLayer.TOPPLUS_COLOR,
            MapBaseLayer.BASEMAP_DE,
            MapBaseLayer.NRW_DOP
        )
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        @Composable
        fun LayerTogglePill(
            label: String,
            icon: ImageVector,
            active: Boolean,
            onClick: () -> Unit,
            modifier: Modifier = Modifier
        ) {
            val pillRadius by animateDpAsState(
                targetValue = if (active) 14.dp else 9.dp,
                animationSpec = shapeSpring,
                label = "layerPillRadius_$label"
            )
            val pillBg by animateColorAsState(
                targetValue = if (active) colors.primaryContainer else colors.surfaceContainerHighest,
                label = "layerPillBg_$label"
            )
            val pillFg = if (active) colors.onPrimaryContainer else colors.onSurfaceVariant
            Row(
                modifier = modifier
                    .height(30.dp)
                    .clip(RoundedCornerShape(pillRadius))
                    .background(pillBg)
                    .clickable(onClick = onClick)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = pillFg,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    color = pillFg,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        // Section 1: Karte & Stil + compact Bäume & Bezirke + visual map strip
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Karte & Stil",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false
                    )
                    LayerTogglePill(
                        label = "Bäume",
                        icon = Icons.Default.Park,
                        active = showTreeOverlay,
                        onClick = { onToggleTreeOverlay(!showTreeOverlay) },
                        modifier = Modifier.height(26.dp)
                    )
                    LayerTogglePill(
                        label = "Bezirke",
                        icon = Icons.Default.Map,
                        active = showDistrictOverlay,
                        onClick = { onToggleDistrictOverlay(!showDistrictOverlay) },
                        modifier = Modifier.height(26.dp)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    val modes = MapThemeMode.entries
                    modes.forEachIndexed { idx, mode ->
                        val sel = themeMode == mode
                        val startR = if (sel || idx == 0) 11.dp else 4.dp
                        val endR = if (sel || idx == modes.lastIndex) 11.dp else 4.dp
                        Box(
                            modifier = Modifier
                                .height(26.dp)
                                .widthIn(min = 28.dp)
                                .clip(
                                    RoundedCornerShape(
                                        topStart = startR,
                                        bottomStart = startR,
                                        topEnd = endR,
                                        bottomEnd = endR
                                    )
                                )
                                .background(if (sel) colors.primaryContainer else colors.surfaceContainerHighest)
                                .clickable { if (!sel) onSelectThemeMode(mode) }
                                .padding(horizontal = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = when (mode) {
                                    MapThemeMode.AUTO -> Icons.Default.BrightnessAuto
                                    MapThemeMode.LIGHT -> Icons.Default.LightMode
                                    MapThemeMode.DARK -> Icons.Default.DarkMode
                                },
                                contentDescription = mode.label,
                                tint = if (sel) colors.onPrimaryContainer else colors.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            // Visual & compact single-row scrollable map thumbnail strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                orderedLayers.forEach { layer ->
                    val sel = layer == selectedLayer
                    val tileLabel = when (layer) {
                        MapBaseLayer.OSM -> "OSM"
                        MapBaseLayer.STADTPLAN_AACHEN -> "Stadtplan"
                        MapBaseLayer.TOPPLUS_GRAY -> "TopPlus Grau"
                        MapBaseLayer.TOPPLUS_COLOR -> "TopPlus"
                        MapBaseLayer.BASEMAP_DE -> "Basemap"
                        MapBaseLayer.NRW_DOP -> "Luftbild"
                    }
                    Box(
                        modifier = Modifier
                            .width(74.dp)
                            .height(54.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(
                                width = if (sel) 2.2.dp else 1.dp,
                                color = if (sel) colors.primary else colors.outlineVariant.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { if (!sel) onSelectLayer(layer) }
                    ) {
                        Image(
                            painter = painterResource(id = mapPreviewDrawableRes(layer)),
                            contentDescription = layer.label,
                            contentScale = ContentScale.Crop,
                            colorFilter = if (layer.supportsDarkInvert) darkPreviewFilter else null,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            Color.Black.copy(alpha = 0.18f),
                                            Color.Black.copy(alpha = 0.72f)
                                        )
                                    )
                                )
                        )
                        if (sel) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(4.dp)
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(colors.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Aktiv",
                                    tint = colors.onPrimary,
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                        }
                        Text(
                            text = tileLabel,
                            fontSize = 10.sp,
                            lineHeight = 11.sp,
                            fontWeight = if (sel) FontWeight.Bold else FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 4.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        // Section 2: Station sources
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Stations-Quellen",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurfaceVariant
            )
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val stationPills = buildList<@Composable (Modifier) -> Unit> {
                    if (!StationIgnores.isSourceRemoved("KLIMANETZ")) add { mod ->
                        LayerTogglePill(
                            label = "Klimanetz",
                            icon = Icons.Default.Thermostat,
                            active = showKlimanetzOverlay,
                            onClick = { onToggleKlimanetzOverlay(!showKlimanetzOverlay) },
                            modifier = mod
                        )
                    }
                    if (!StationIgnores.isSourceRemoved("NRW")) add { mod ->
                        // NRW covers both live LANUK stations and NO₂ passive samplers
                        val nrwActive = showAirQualityOverlay || showPassiveNo2Overlay
                        LayerTogglePill(
                            label = "NRW",
                            icon = Icons.Default.Air,
                            active = nrwActive,
                            onClick = {
                                onToggleAirQualityOverlay(!nrwActive)
                                onTogglePassiveNo2Overlay(!nrwActive)
                            },
                            modifier = mod
                        )
                    }
                    if (!StationIgnores.isSourceRemoved("DWD")) add { mod ->
                        LayerTogglePill(
                            label = "DWD",
                            icon = Icons.Default.Cloud,
                            active = showDwdOverlay,
                            onClick = { onToggleDwdOverlay(!showDwdOverlay) },
                            modifier = mod
                        )
                    }
                    if (!StationIgnores.isSourceRemoved("RWTH")) add { mod ->
                        LayerTogglePill(
                            label = "RWTH",
                            icon = Icons.Default.Sensors,
                            active = showRwthPhysikOverlay,
                            onClick = { onToggleRwthPhysikOverlay(!showRwthPhysikOverlay) },
                            modifier = mod
                        )
                    }
                    if (!StationIgnores.isSourceRemoved("EDKA")) add { mod ->
                        LayerTogglePill(
                            label = "EDKA",
                            icon = Icons.Default.FlightTakeoff,
                            active = showEdkaOverlay,
                            onClick = { onToggleEdkaOverlay(!showEdkaOverlay) },
                            modifier = mod
                        )
                    }
                    if (!StationIgnores.isSourceRemoved("COMMUNITY")) add { mod ->
                        LayerTogglePill(
                            label = "Community",
                            icon = Icons.Default.Groups,
                            active = showCommunityOverlay,
                            onClick = { onToggleCommunityOverlay(!showCommunityOverlay) },
                            modifier = mod
                        )
                    }
                    if (!StationIgnores.isSourceRemoved("MANNHEIM")) add { mod ->
                        LayerTogglePill(
                            label = "Mannheim",
                            icon = Icons.Default.LocationCity,
                            active = showMannheimOverlay,
                            onClick = { onToggleMannheimOverlay(!showMannheimOverlay) },
                            modifier = mod
                        )
                    }
                }
                stationPills.chunked(3).forEach { rowPills ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        rowPills.forEach { pill -> pill(Modifier.weight(1f)) }
                        repeat(3 - rowPills.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun MapColorScaleContent(
    mapMetric: MapMetric,
    useRelativeScale: Boolean,
    showGradientOverlay: Boolean,
    stats: MapMetricStats?,
    contentColor: Color,
    onToggleRelativeScale: (Boolean) -> Unit,
    onToggleGradientOverlay: (Boolean) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val shapeSpring = remember { spring<Dp>(dampingRatio = 0.74f, stiffness = 520f) }
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Expressive connected Fest / Relativ toggle with matching icons
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                val fixedSelected = !useRelativeScale
                val fixedEnd by animateDpAsState(
                    targetValue = if (fixedSelected) 16.dp else 5.dp,
                    animationSpec = shapeSpring,
                    label = "fixedEnd"
                )
                val relStart by animateDpAsState(
                    targetValue = if (useRelativeScale) 16.dp else 5.dp,
                    animationSpec = shapeSpring,
                    label = "relStart"
                )
                val fixedBg by animateColorAsState(
                    targetValue = if (fixedSelected) colors.primaryContainer else colors.surfaceContainerHighest,
                    label = "fixedBg"
                )
                val relBg by animateColorAsState(
                    targetValue = if (useRelativeScale) colors.primaryContainer else colors.surfaceContainerHighest,
                    label = "relBg"
                )
                Row(
                    modifier = Modifier
                        .height(32.dp)
                        .clip(RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp, topEnd = fixedEnd, bottomEnd = fixedEnd))
                        .background(fixedBg)
                        .clickable { if (!fixedSelected) onToggleRelativeScale(false) }
                        .padding(horizontal = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Straighten,
                        contentDescription = null,
                        tint = if (fixedSelected) colors.onPrimaryContainer else colors.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Fest",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (fixedSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (fixedSelected) colors.onPrimaryContainer else colors.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                Row(
                    modifier = Modifier
                        .height(32.dp)
                        .clip(RoundedCornerShape(topStart = relStart, bottomStart = relStart, topEnd = 16.dp, bottomEnd = 16.dp))
                        .background(relBg)
                        .clickable { if (!useRelativeScale) onToggleRelativeScale(true) }
                        .padding(horizontal = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.CompareArrows,
                        contentDescription = null,
                        tint = if (useRelativeScale) colors.onPrimaryContainer else colors.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Relativ",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (useRelativeScale) FontWeight.Bold else FontWeight.Medium,
                        color = if (useRelativeScale) colors.onPrimaryContainer else colors.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Spacer(Modifier.width(6.dp))

            val gradRadius by animateDpAsState(
                targetValue = if (showGradientOverlay) 16.dp else 10.dp,
                animationSpec = shapeSpring,
                label = "gradRadius"
            )
            val gradBg by animateColorAsState(
                targetValue = if (showGradientOverlay) colors.primaryContainer else colors.surfaceContainerHighest,
                label = "gradBg"
            )
            Row(
                modifier = Modifier
                    .height(32.dp)
                    .clip(RoundedCornerShape(gradRadius))
                    .background(gradBg)
                    .clickable { onToggleGradientOverlay(!showGradientOverlay) }
                    .padding(horizontal = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Gradient,
                    contentDescription = "Farbverlauf-Overlay umschalten",
                    tint = if (showGradientOverlay) colors.onPrimaryContainer else colors.onSurfaceVariant,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "Verlauf",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (showGradientOverlay) FontWeight.Bold else FontWeight.Medium,
                    color = if (showGradientOverlay) colors.onPrimaryContainer else colors.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        Spacer(Modifier.height(3.dp))

            if (!useRelativeScale) {
                val bands = fixedScaleBands(mapMetric)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                ) {
                    bands.forEach { band ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(Color(band.color))
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth()) {
                    Spacer(Modifier.weight(0.5f))
                    bands.forEachIndexed { idx, band ->
                        if (idx < bands.lastIndex && band.upperExclusive != null) {
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = formatMapValue(band.upperExclusive, minDecimals = 0),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = contentColor.copy(alpha = 0.78f),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                    Spacer(Modifier.weight(0.5f))
                }
            } else {
                val rampColors = relativeMarkerRamp(mapMetric).map { Color(it.second) }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Brush.horizontalGradient(rampColors))
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val minTxt = stats?.let { formatMapValue(it.min, mapMetric.minDecimals, mapMetric.markerSuffix) } ?: "Min"
                    val meanTxt = stats?.let { "Ø ${formatNum(it.mean, mapMetric.minDecimals)}${mapMetric.markerSuffix}" } ?: "Ø"
                    val maxTxt = stats?.let { formatMapValue(it.max, mapMetric.minDecimals, mapMetric.markerSuffix) } ?: "Max"
                    Text(
                        text = minTxt,
                        style = MaterialTheme.typography.labelSmall,
                        color = contentColor.copy(alpha = 0.8f),
                        maxLines = 1
                    )
                    Text(
                        text = meanTxt,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = contentColor.copy(alpha = 0.72f),
                        maxLines = 1
                    )
                    Text(
                        text = maxTxt,
                        style = MaterialTheme.typography.labelSmall,
                        color = contentColor.copy(alpha = 0.8f),
                        maxLines = 1
                    )
                }
            }

            if (showGradientOverlay && stats != null) {
                val overlayColors = remember(mapMetric) {
                    val stops = UMWELTZWILLING_RDBU_RAMP.map { Color(it.second) }
                    if (mapMetric.invertRelativeGradient) stops.reversed() else stops
                }
                val devStr = formatNum(stats.maxDeviation, mapMetric.minDecimals)
                val meanStr = "${formatNum(stats.mean, mapMetric.minDecimals)}${mapMetric.markerSuffix}"
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Brush.horizontalGradient(overlayColors))
                            .border(
                                width = 0.5.dp,
                                color = contentColor.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(3.dp)
                            )
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "-$devStr ${mapMetric.unit}",
                            style = MaterialTheme.typography.labelSmall,
                            color = contentColor.copy(alpha = 0.72f),
                            maxLines = 1
                        )
                        Text(
                            text = "Verlauf · Ø $meanStr",
                            style = MaterialTheme.typography.labelSmall,
                            color = contentColor.copy(alpha = 0.68f),
                            maxLines = 1
                        )
                        Text(
                            text = "+$devStr ${mapMetric.unit}",
                            style = MaterialTheme.typography.labelSmall,
                            color = contentColor.copy(alpha = 0.72f),
                            maxLines = 1
                        )
                    }
                }
            }

    }
}

private fun getPlacedWidgetIds(context: Context): IntArray {
    val manager = AppWidgetManager.getInstance(context)
    val provider = ComponentName(context, SensorWidgetReceiver::class.java)
    return manager.getAppWidgetIds(provider)
        .filter { id ->
            if (id == AppWidgetManager.INVALID_APPWIDGET_ID) return@filter false
            val info = manager.getAppWidgetInfo(id) ?: return@filter false
            info.provider == provider
        }
        .distinct()
        .sorted()
        .toIntArray()
}

private fun requestPinKlimaWidget(context: Context): Boolean {
    val manager = AppWidgetManager.getInstance(context)
    if (!manager.isRequestPinAppWidgetSupported) return false
    val provider = ComponentName(context, SensorWidgetReceiver::class.java)
    return manager.requestPinAppWidget(provider, null, null)
}

private fun tileSourceFor(layer: MapBaseLayer): ITileSource = when (layer) {
    MapBaseLayer.OSM -> TileSourceFactory.MAPNIK
    MapBaseLayer.TOPPLUS_GRAY -> object : OnlineTileSourceBase(
        "TopPlusOpenGrau",
        0,
        18,
        256,
        ".png",
        arrayOf("https://sgx.geodatenzentrum.de/wmts_topplus_open/tile/1.0.0/web_light_grau/default/WEBMERCATOR/")
    ) {
        override fun getTileURLString(pMapTileIndex: Long): String =
            "${baseUrl}${MapTileIndex.getZoom(pMapTileIndex)}/${MapTileIndex.getY(pMapTileIndex)}/${MapTileIndex.getX(pMapTileIndex)}$mImageFilenameEnding"
    }
    MapBaseLayer.TOPPLUS_COLOR -> object : OnlineTileSourceBase(
        "TopPlusOpenFarbe",
        0,
        18,
        256,
        ".png",
        arrayOf("https://sgx.geodatenzentrum.de/wmts_topplus_open/tile/1.0.0/web_light/default/WEBMERCATOR/")
    ) {
        override fun getTileURLString(pMapTileIndex: Long): String =
            "${baseUrl}${MapTileIndex.getZoom(pMapTileIndex)}/${MapTileIndex.getY(pMapTileIndex)}/${MapTileIndex.getX(pMapTileIndex)}$mImageFilenameEnding"
    }
    MapBaseLayer.BASEMAP_DE -> object : OnlineTileSourceBase(
        "BasemapDeFarbe",
        0,
        18,
        256,
        ".png",
        arrayOf("https://sgx.geodatenzentrum.de/wmts_basemapde/tile/1.0.0/de_basemapde_web_raster_farbe/default/GLOBAL_WEBMERCATOR/")
    ) {
        override fun getTileURLString(pMapTileIndex: Long): String =
            "${baseUrl}${MapTileIndex.getZoom(pMapTileIndex)}/${MapTileIndex.getY(pMapTileIndex)}/${MapTileIndex.getX(pMapTileIndex)}$mImageFilenameEnding"
    }
    MapBaseLayer.NRW_DOP -> object : OnlineTileSourceBase(
        "NrwDopWms",
        0,
        20,
        256,
        ".jpg",
        arrayOf("https://www.wms.nrw.de/geobasis/wms_nw_dop")
    ) {
        override fun getTileURLString(pMapTileIndex: Long): String {
            val z = MapTileIndex.getZoom(pMapTileIndex)
            val x = MapTileIndex.getX(pMapTileIndex)
            val y = MapTileIndex.getY(pMapTileIndex)
            val worldExtent = 20037508.342789244
            val span = (2.0 * worldExtent) / (1L shl z).toDouble()
            val minX = -worldExtent + x * span
            val maxX = minX + span
            val maxY = worldExtent - y * span
            val minY = maxY - span
            return String.format(
                Locale.US,
                "%s?SERVICE=WMS&VERSION=1.1.1&REQUEST=GetMap&LAYERS=nw_dop_rgb&STYLES=&SRS=EPSG:3857&BBOX=%.6f,%.6f,%.6f,%.6f&WIDTH=256&HEIGHT=256&FORMAT=image/jpeg",
                baseUrl, minX, minY, maxX, maxY
            )
        }
    }
    MapBaseLayer.STADTPLAN_AACHEN -> createStadtplanAachenTileSource()
}

@Composable
private fun OsmMapView(
    initialCenter: GeoPoint,
    stations: List<Sensor>,
    mapMetric: MapMetric,
    useRelativeScale: Boolean,
    showKlimanetzOverlay: Boolean,
    showGlobalManualPin: Boolean,
    isEditingLocation: Boolean,
    missingMetricDisplayMode: MissingMetricDisplayMode,
    showGradientOverlay: Boolean,
    showTreeOverlay: Boolean,
    showDistrictOverlay: Boolean,
    districts: List<AachenDistrict>,
    airQualityStations: List<LanuvAirQualityStation>,
    rwthPhysikStation: RwthPhysikStation?,
    rwthKlimageoStations: List<RwthKlimageoStation>,
    dwdOrsbachStation: DwdOrsbachStation?,
    edkaStation: EdkaStation?,
    communityStations: List<CommunitySensorStation>,
    mannheimStations: List<MannheimClimateStation>,
    mannheimUnloadedSensors: List<MannheimUnloadedSensor>,
    pinnedStationNames: Set<String>,
    showAirQualityOverlay: Boolean,
    showPassiveNo2Overlay: Boolean,
    showRwthPhysikOverlay: Boolean,
    showDwdOverlay: Boolean,
    showEdkaOverlay: Boolean,
    showCommunityOverlay: Boolean,
    showMannheimOverlay: Boolean,
    darkMapEnabled: Boolean,
    mapBaseLayer: MapBaseLayer,
    markerTextMode: MapMarkerTextMode,
    metricStats: MapMetricStats?,
    gpsLocation: GeoPoint?,
    manualLocation: GeoPoint,
    activeManualPoint: GeoPoint,
    showStaticManualPin: Boolean,
    widgetManualPins: List<WidgetPinInfo>,
    gpsNearestStations: List<Sensor>,
    manualNearestStations: List<Sensor>,
    onMapReady: (MapView) -> Unit,
    onCenterChanged: (GeoPoint) -> Unit,
    onStationClick: (Sensor) -> Unit,
    onAirQualityStationClick: (LanuvAirQualityStation) -> Unit,
    onRwthPhysikStationClick: (RwthPhysikStation) -> Unit,
    onRwthKlimageoClick: (RwthKlimageoStation) -> Unit,
    onDwdOrsbachClick: (DwdOrsbachStation) -> Unit,
    onEdkaClick: (EdkaStation) -> Unit,
    onCommunityStationClick: (CommunitySensorStation) -> Unit,
    onMannheimStationClick: (MannheimClimateStation) -> Unit,
    onMannheimUnloadedSensorClick: (MannheimUnloadedSensor) -> Unit,
    onManualPinClick: () -> Unit,
    onWidgetPinClick: (Int) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val isDarkMap = darkMapEnabled
    val latestOnCenterChanged by rememberUpdatedState(onCenterChanged)
    val latestOnStationClick by rememberUpdatedState(onStationClick)
    val latestOnAirQualityStationClick by rememberUpdatedState(onAirQualityStationClick)
    val latestOnRwthPhysikStationClick by rememberUpdatedState(onRwthPhysikStationClick)
    val latestOnRwthKlimageoClick by rememberUpdatedState(onRwthKlimageoClick)
    val latestOnDwdOrsbachClick by rememberUpdatedState(onDwdOrsbachClick)
    val latestOnEdkaClick by rememberUpdatedState(onEdkaClick)
    val latestOnCommunityStationClick by rememberUpdatedState(onCommunityStationClick)
    val latestOnMannheimStationClick by rememberUpdatedState(onMannheimStationClick)
    val latestOnMannheimUnloadedSensorClick by rememberUpdatedState(onMannheimUnloadedSensorClick)
    val latestOnManualPinClick by rememberUpdatedState(onManualPinClick)
    val latestOnWidgetPinClick by rememberUpdatedState(onWidgetPinClick)

    val density = context.resources.displayMetrics.density
    var treeTileProvider by remember { mutableStateOf<MapTileProviderBasic?>(null) }
    var treeOverlay by remember { mutableStateOf<TilesOverlay?>(null) }
    val gradientOverlay = remember { RelativeGradientOverlay() }
    val districtBordersOverlay = remember(density) { DistrictBordersOverlay(density) }
    val linesLayer = remember { FolderOverlay() }
    val stationsLayer = remember { FolderOverlay() }
    val airQualityLayer = remember { FolderOverlay() }
    val locationsLayer = remember { FolderOverlay() }
    val doubleTapDragZoomOverlay = remember { DoubleTapDragZoomOverlay(context) }

    val blueGpsDotDrawable = remember(density) {
        BitmapDrawable(context.resources, createBlueGpsDotBitmap(density))
    }
    val redPinDrawable = remember(density) {
        createManualPinDrawable(context, density)
    }

    val mapView = remember {
        MapView(context).apply {
            setTileSource(tileSourceFor(mapBaseLayer))
            isTilesScaledToDpi = true
            tilesScaleFactor = 0.65f
            isHorizontalMapRepetitionEnabled = false
            isVerticalMapRepetitionEnabled = false
            tileProvider.tileCache.protectedTileComputers.add(MapTileAreaBorderComputer(2))
            tileProvider.tileCache.protectedTileComputers.add(MapTileAreaZoomComputer(1))
            tileProvider.tileCache.protectedTileComputers.add(MapTileAreaZoomComputer(-2))
            tileProvider.tileCache.setAutoEnsureCapacity(true)
            tileProvider.tileCache.setStressedMemory(false)
            overlayManager.tilesOverlay = SmoothTilesOverlay(tileProvider, context).apply {
                setDarkMode(isDarkMap && mapBaseLayer.supportsDarkInvert)
            }
            setMultiTouchControls(true)
            controller.setZoom(14.0)
            controller.setCenter(initialCenter)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            overlays.add(gradientOverlay)
            overlays.add(districtBordersOverlay)
            overlays.add(linesLayer)
            overlays.add(stationsLayer)
            overlays.add(airQualityLayer)
            overlays.add(locationsLayer)
            overlays.add(doubleTapDragZoomOverlay)
            onMapReady(this)
        }
    }

    LaunchedEffect(showTreeOverlay) {
        if (showTreeOverlay && treeOverlay == null) {
            val provider = withContext(Dispatchers.IO) {
                MapTileProviderBasic(context, createBaumkatasterTileSource())
            }
            val overlay = TilesOverlay(provider, context).apply {
                loadingBackgroundColor = android.graphics.Color.TRANSPARENT
                loadingLineColor = android.graphics.Color.TRANSPARENT
                isEnabled = true
            }
            treeTileProvider = provider
            treeOverlay = overlay
            mapView.overlays.add(0, overlay)
        } else {
            treeOverlay?.isEnabled = showTreeOverlay
        }
        mapView.invalidate()
    }

    LaunchedEffect(showDistrictOverlay, districts, stations, mapMetric, isDarkMap) {
        val summaries = if (showDistrictOverlay) {
            computeDistrictSummaries(districts, stations, mapMetric)
        } else {
            emptyList()
        }
        districtBordersOverlay.update(showDistrictOverlay, summaries, mapMetric, isDarkMap)
        mapView.invalidate()
    }

    val pinnedRingColor = MaterialTheme.colorScheme.primary.toArgb()

    fun buildCircularStationMarkerDrawable(
        sensor: Sensor,
        nowMs: Long,
        subtleBottomTag: String? = null,
        subtleBottomTagBgColor: Int = NrwBadgeMetrics.accentColor
    ): Pair<BitmapDrawable, Float> {
        fun blendColor(from: Int, to: Int, ratio: Float): Int {
            val inv = 1f - ratio
            val r = (android.graphics.Color.red(from) * inv + android.graphics.Color.red(to) * ratio).roundToInt()
            val g = (android.graphics.Color.green(from) * inv + android.graphics.Color.green(to) * ratio).roundToInt()
            val b = (android.graphics.Color.blue(from) * inv + android.graphics.Color.blue(to) * ratio).roundToInt()
            return android.graphics.Color.rgb(r, g, b)
        }

        val stale = sensor.isStale(nowMs)
        val rawValue = mapMetric.extractValue(sensor)
        val isMissing = rawValue == null
        val color = if (useRelativeScale) {
            relativeColorForMetric(mapMetric, rawValue, metricStats)
        } else {
            fixedColorForMetric(mapMetric, rawValue)
        }
        val text = rawValue?.let {
            formatMapValue(it, minDecimals = mapMetric.minDecimals, suffix = mapMetric.markerSuffix)
        } ?: "–"

        val baseMetricColor = when {
            isMissing -> android.graphics.Color.parseColor("#9AA3AD")
            stale -> android.graphics.Color.parseColor("#8D99A6")
            else -> color
        }
        val finalBgColor = if (isDarkMap) {
            when {
                isMissing -> android.graphics.Color.parseColor("#252C34")
                stale -> android.graphics.Color.parseColor("#313A44")
                else -> blendColor(baseMetricColor, android.graphics.Color.parseColor("#131920"), 0.48f)
            }
        } else {
            baseMetricColor
        }
        val defaultOutlineColor = if (isDarkMap) {
            when {
                isMissing -> android.graphics.Color.parseColor("#4F5B67")
                stale -> android.graphics.Color.parseColor("#647280")
                else -> blendColor(baseMetricColor, android.graphics.Color.WHITE, 0.2f)
            }
        } else {
            if (isMissing) android.graphics.Color.parseColor("#E3E7EC") else android.graphics.Color.WHITE
        }
        val lightTextColor = if (isDarkMap) {
            android.graphics.Color.parseColor("#ECF2F8")
        } else {
            android.graphics.Color.WHITE
        }
        val darkTextColor = android.graphics.Color.parseColor("#13191D")
        val markerTextColor = if (isMissing) {
            if (isDarkMap) android.graphics.Color.parseColor("#98A4B0") else android.graphics.Color.parseColor("#F5F7FA")
        } else {
            when (markerTextMode) {
                MapMarkerTextMode.LIGHT -> lightTextColor
                MapMarkerTextMode.DARK -> darkTextColor
                MapMarkerTextMode.AUTO -> {
                    if (ColorUtils.calculateLuminance(finalBgColor) > 0.38) darkTextColor else lightTextColor
                }
            }
        }
        val radius = 44f
        val maxTextWidth = (radius - 10f) * 2f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = when {
                text.length <= 2 -> 32f
                text.length == 3 -> 28f
                text.length == 4 -> 25f
                else -> 22f
            }
            this.color = markerTextColor
            alpha = if (isMissing) 170 else 255
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }
        val measuredWidth = paint.measureText(text)
        if (measuredWidth > maxTextWidth && measuredWidth > 0f) {
            paint.textSize = (paint.textSize * (maxTextWidth / measuredWidth)).coerceAtLeast(14f)
        }
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = finalBgColor
            alpha = when {
                isMissing -> 130
                stale -> 205
                else -> 255
            }
        }
        val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = if (sensor.isPinned && !isMissing) pinnedRingColor else defaultOutlineColor
            alpha = if (isMissing) 150 else 255
            style = Paint.Style.STROKE
            strokeWidth = if (sensor.isPinned && !isMissing) 8f else if (isDarkMap) 4.5f else 4f
        }

        val textBounds = Rect()
        paint.getTextBounds(text, 0, text.length, textBounds)

        val showWindArrow = !isMissing && (mapMetric == MapMetric.WIND || mapMetric == MapMetric.GUST) && sensor.windDirDeg != null
        val arrowPad = if (showWindArrow) 16f else 0f
        val tagTextPaint = if (subtleBottomTag != null) {
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = NrwBadgeMetrics.textSizePx
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                this.color = android.graphics.Color.WHITE
                textAlign = Paint.Align.CENTER
            }
        } else null
        val tagW = tagTextPaint?.let { it.measureText(subtleBottomTag!!) + NrwBadgeMetrics.padHPx } ?: 0f
        val tagH = if (subtleBottomTag != null) NrwBadgeMetrics.heightPx else 0f
        val tagOverlap = NrwBadgeMetrics.overlapPx + 3.5f
        val tagExtraBottom = if (subtleBottomTag != null) (tagH - tagOverlap + 4f).coerceAtLeast(8f) else 0f

        val circleCenterY = radius + arrowPad
        val bmpW = maxOf(circleCenterY * 2f, tagW + 8f).roundToInt()
        val circleCenterX = bmpW / 2f
        val bmpH = (circleCenterY + radius + tagExtraBottom).roundToInt()
        val bitmap = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Wind direction pointer showing where the wind is blowing TO (meteorological windDirDeg + 180°)
        if (showWindArrow) {
            val blowingDeg = ((sensor.windDirDeg!! + 180.0) % 360.0).toFloat()
            canvas.save()
            canvas.rotate(blowingDeg, circleCenterX, circleCenterY)
            val arrowPath = Path().apply {
                moveTo(circleCenterX, circleCenterY - radius - 13f)
                lineTo(circleCenterX - 10f, circleCenterY - radius + 3f)
                lineTo(circleCenterX + 10f, circleCenterY - radius + 3f)
                close()
            }
            val arrowFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = finalBgColor
                alpha = if (stale) 205 else 255
                style = Paint.Style.FILL
            }
            val arrowStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = defaultOutlineColor
                style = Paint.Style.STROKE
                strokeWidth = 3f
                strokeJoin = Paint.Join.ROUND
            }
            canvas.drawPath(arrowPath, arrowFillPaint)
            canvas.drawPath(arrowPath, arrowStrokePaint)
            canvas.restore()
        }

        canvas.drawCircle(circleCenterX, circleCenterY, radius - 4f, bgPaint)
        canvas.drawCircle(circleCenterX, circleCenterY, radius - 4f, outlinePaint)

        // Always keep the measurement value dead-center inside the circle
        val yOffset = textBounds.height() / 2f - textBounds.bottom
        canvas.drawText(text, circleCenterX, circleCenterY + yOffset, paint)

        // Identically sized "NRW" badge tucked below the circle rim so it never crowds the centered value
        if (subtleBottomTag != null && tagTextPaint != null) {
            val tagTop = circleCenterY + (radius - 4f) - tagOverlap
            val tagRect = RectF(
                circleCenterX - tagW / 2f,
                tagTop,
                circleCenterX + tagW / 2f,
                tagTop + tagH
            )
            val tagBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = subtleBottomTagBgColor
                alpha = if (isMissing) 140 else 255
                style = Paint.Style.FILL
            }
            val tagBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = defaultOutlineColor
                alpha = if (isMissing) 150 else 255
                style = Paint.Style.STROKE
                strokeWidth = NrwBadgeMetrics.borderStrokePx
            }
            val cr = tagH / 2f
            canvas.drawRoundRect(tagRect, cr, cr, tagBgPaint)
            canvas.drawRoundRect(tagRect, cr, cr, tagBorderPaint)
            val fm = tagTextPaint.fontMetrics
            tagTextPaint.alpha = if (isMissing) 190 else 255
            canvas.drawText(
                subtleBottomTag,
                circleCenterX,
                tagRect.centerY() - (fm.ascent + fm.descent) / 2f,
                tagTextPaint
            )
        }

        val anchorY = circleCenterY / bmpH.toFloat()
        return BitmapDrawable(context.resources, bitmap) to anchorY
    }

    LaunchedEffect(
        airQualityStations,
        rwthPhysikStation,
        rwthKlimageoStations,
        dwdOrsbachStation,
        edkaStation,
        communityStations,
        mannheimStations,
        mannheimUnloadedSensors,
        pinnedStationNames,
        showAirQualityOverlay,
        showPassiveNo2Overlay,
        showRwthPhysikOverlay,
        showDwdOverlay,
        showEdkaOverlay,
        showCommunityOverlay,
        showMannheimOverlay,
        missingMetricDisplayMode,
        mapMetric,
        useRelativeScale,
        metricStats,
        isDarkMap,
        markerTextMode,
        pinnedRingColor
    ) {
        airQualityLayer.items.clear()
        val nowMs = System.currentTimeMillis()
        val hideMissing = missingMetricDisplayMode == MissingMetricDisplayMode.HIDE

        if (showAirQualityOverlay || showPassiveNo2Overlay) {
            airQualityStations.forEach { aq ->
                val isLiveNrw = !aq.isPassiveSampler
                val shouldShow = if (isLiveNrw) showAirQualityOverlay else showPassiveNo2Overlay
                if (!shouldShow) return@forEach
                if (isLiveNrw) {
                    val sensor = aq.toClimateSensor(isPinned = aq.name in pinnedStationNames)
                    if (hideMissing && mapMetric.extractValue(sensor) == null) return@forEach
                    val (drawable, anchorY) = buildCircularStationMarkerDrawable(
                        sensor = sensor,
                        nowMs = nowMs,
                        subtleBottomTag = "NRW"
                    )
                    airQualityLayer.add(
                        Marker(mapView).apply {
                            position = GeoPoint(aq.lat, aq.lon)
                            title = "${aq.name} (LANUK NRW)"
                            infoWindow = null
                            icon = drawable
                            setAnchor(Marker.ANCHOR_CENTER, anchorY)
                            setOnMarkerClickListener { _, _ ->
                                latestOnAirQualityStationClick(aq)
                                true
                            }
                        }
                    )
                } else {
                    val hasSelectedMetric = mapMetric == MapMetric.NO2 && aq.latestReadings[LanuvMetricType.NO2]?.rawValue != null
                    if (hideMissing && !hasSelectedMetric) return@forEach
                    val (drawable, anchorY) = createPassiveNo2MarkerDrawable(context, aq, isDarkMap)
                    airQualityLayer.add(
                        Marker(mapView).apply {
                            position = GeoPoint(aq.lat, aq.lon)
                            title = "${aq.name} (LANUK NRW)"
                            infoWindow = null
                            icon = drawable
                            alpha = if (hasSelectedMetric) 1f else 0.45f
                            setAnchor(Marker.ANCHOR_CENTER, anchorY)
                            setOnMarkerClickListener { _, _ ->
                                latestOnAirQualityStationClick(aq)
                                true
                            }
                        }
                    )
                }
            }
        }
        if (showRwthPhysikOverlay) {
            if (rwthPhysikStation != null) {
                val rwth = rwthPhysikStation
                val sensor = rwth.toClimateSensor(isPinned = rwth.name in pinnedStationNames)
                if (!hideMissing || mapMetric.extractValue(sensor) != null) {
                    val (drawable, anchorY) = buildCircularStationMarkerDrawable(
                        sensor = sensor,
                        nowMs = nowMs,
                        subtleBottomTag = "RWTH",
                        subtleBottomTagBgColor = RwthPhysikApi.BADGE_COLOR
                    )
                    airQualityLayer.add(
                        Marker(mapView).apply {
                            position = GeoPoint(rwth.lat, rwth.lon)
                            title = "${rwth.name} (RWTH Physik)"
                            infoWindow = null
                            icon = drawable
                            setAnchor(Marker.ANCHOR_CENTER, anchorY)
                            setOnMarkerClickListener { _, _ ->
                                latestOnRwthPhysikStationClick(rwth)
                                true
                            }
                        }
                    )
                }
            }
            // RWTH Klimageo stations (Aachen-Hörn & Wildenhof Rursee) with live OCR values
            rwthKlimageoStations.forEach { geo ->
                if (geo.hasAnyReading) {
                    val sensor = geo.toClimateSensor(isPinned = geo.name in pinnedStationNames)
                    if (hideMissing && mapMetric.extractValue(sensor) == null) return@forEach
                    val (drawable, anchorY) = buildCircularStationMarkerDrawable(
                        sensor = sensor,
                        nowMs = nowMs,
                        subtleBottomTag = "RWTH",
                        subtleBottomTagBgColor = RwthPhysikApi.BADGE_COLOR
                    )
                    airQualityLayer.add(
                        Marker(mapView).apply {
                            position = GeoPoint(geo.lat, geo.lon)
                            title = "${geo.name} (RWTH Klimageo)"
                            infoWindow = null
                            icon = drawable
                            setAnchor(Marker.ANCHOR_CENTER, anchorY)
                            setOnMarkerClickListener { _, _ ->
                                latestOnRwthKlimageoClick(geo)
                                true
                            }
                        }
                    )
                } else {
                    if (hideMissing) return@forEach
                    val (pillDrawable, pillAnchorY) = createCompactPillMarkerDrawable(
                        context = context,
                        topText = if (geo.stationId == RwthKlimageoStationId.HOERN) "Hörn" else "Rursee",
                        mainText = "Grafik",
                        badgeText = "RWTH",
                        badgeColor = RwthPhysikApi.BADGE_COLOR,
                        darkMap = isDarkMap
                    )
                    airQualityLayer.add(
                        Marker(mapView).apply {
                            position = GeoPoint(geo.lat, geo.lon)
                            title = "${geo.name} (RWTH Klimageo)"
                            infoWindow = null
                            icon = pillDrawable
                            alpha = 0.72f
                            setAnchor(Marker.ANCHOR_CENTER, pillAnchorY)
                            setOnMarkerClickListener { _, _ ->
                                latestOnRwthKlimageoClick(geo)
                                true
                            }
                        }
                    )
                }
            }
        }
        if (showDwdOverlay && dwdOrsbachStation != null) {
            val dwd = dwdOrsbachStation
            val sensor = dwd.toClimateSensor(isPinned = dwd.name in pinnedStationNames)
            if (!hideMissing || mapMetric.extractValue(sensor) != null) {
                val (drawable, anchorY) = buildCircularStationMarkerDrawable(
                    sensor = sensor,
                    nowMs = nowMs,
                    subtleBottomTag = "DWD",
                    subtleBottomTagBgColor = DwdOrsbachApi.BADGE_COLOR
                )
                airQualityLayer.add(
                    Marker(mapView).apply {
                        position = GeoPoint(dwd.lat, dwd.lon)
                        title = "${dwd.name} (DWD)"
                        infoWindow = null
                        icon = drawable
                        setAnchor(Marker.ANCHOR_CENTER, anchorY)
                        setOnMarkerClickListener { _, _ ->
                            latestOnDwdOrsbachClick(dwd)
                            true
                        }
                    }
                )
            }
        }
        if (showEdkaOverlay && edkaStation != null) {
            val edka = edkaStation
            val sensor = edka.toClimateSensor(isPinned = edka.name in pinnedStationNames)
            if (!hideMissing || mapMetric.extractValue(sensor) != null) {
                val (drawable, anchorY) = buildCircularStationMarkerDrawable(
                    sensor = sensor,
                    nowMs = nowMs,
                    subtleBottomTag = "EDKA",
                    subtleBottomTagBgColor = EdkaApi.BADGE_COLOR
                )
                airQualityLayer.add(
                    Marker(mapView).apply {
                        position = GeoPoint(edka.lat, edka.lon)
                        title = "${edka.name} (Flugplatzwetter)"
                        infoWindow = null
                        icon = drawable
                        setAnchor(Marker.ANCHOR_CENTER, anchorY)
                        setOnMarkerClickListener { _, _ ->
                            latestOnEdkaClick(edka)
                            true
                        }
                    }
                )
            }
        }
        if (showCommunityOverlay && communityStations.isNotEmpty()) {
            communityStations.forEach { sc ->
                val sensor = sc.toClimateSensor()
                if (hideMissing && mapMetric.extractValue(sensor) == null) return@forEach
                val (drawable, anchorY) = buildCircularStationMarkerDrawable(
                    sensor = sensor,
                    nowMs = nowMs,
                    subtleBottomTag = "SC",
                    subtleBottomTagBgColor = SensorCommunityApi.BADGE_COLOR
                )
                airQualityLayer.add(
                    Marker(mapView).apply {
                        position = GeoPoint(sc.lat, sc.lon)
                        title = "${sc.displayName} (Sensor.Community)"
                        infoWindow = null
                        icon = drawable
                        setAnchor(Marker.ANCHOR_CENTER, anchorY)
                        setOnMarkerClickListener { _, _ ->
                            latestOnCommunityStationClick(sc)
                            true
                        }
                    }
                )
            }
        }
        if (showMannheimOverlay && mannheimUnloadedSensors.isNotEmpty()) {
            // Single shared lightweight dot drawable for ~400 unloaded Mannheim sensors (zero per-marker allocation)
            val dotPx = (12f * density).toInt().coerceAtLeast(10)
            val dotBmp = Bitmap.createBitmap(dotPx, dotPx, Bitmap.Config.ARGB_8888)
            val dotCanvas = Canvas(dotBmp)
            val cx = dotPx / 2f
            val r = (dotPx / 2f) - 1.5f * density
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = MannheimClimateApi.BADGE_COLOR
                alpha = 185
                style = Paint.Style.FILL
            }
            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (isDarkMap) android.graphics.Color.argb(215, 28, 32, 36) else android.graphics.Color.argb(230, 255, 255, 255)
                strokeWidth = 1.4f * density
                style = Paint.Style.STROKE
            }
            dotCanvas.drawCircle(cx, cx, r, fillPaint)
            dotCanvas.drawCircle(cx, cx, r, strokePaint)
            val sharedDotDrawable = BitmapDrawable(context.resources, dotBmp)

            mannheimUnloadedSensors.forEach { extra ->
                airQualityLayer.add(
                    Marker(mapView).apply {
                        position = GeoPoint(extra.lat, extra.lon)
                        title = "${extra.displayName} (Tippen zum Laden)"
                        infoWindow = null
                        icon = sharedDotDrawable
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        setOnMarkerClickListener { _, _ ->
                            latestOnMannheimUnloadedSensorClick(extra)
                            true
                        }
                    }
                )
            }
        }
        if (showMannheimOverlay && mannheimStations.isNotEmpty()) {
            mannheimStations.forEach { ma ->
                val sensor = ma.toClimateSensor()
                if (hideMissing && mapMetric.extractValue(sensor) == null) return@forEach
                val (drawable, anchorY) = buildCircularStationMarkerDrawable(
                    sensor = sensor,
                    nowMs = nowMs,
                    subtleBottomTag = "MA",
                    subtleBottomTagBgColor = MannheimClimateApi.BADGE_COLOR
                )
                airQualityLayer.add(
                    Marker(mapView).apply {
                        position = GeoPoint(ma.lat, ma.lon)
                        title = "${ma.displayName} (Smart City Mannheim)"
                        infoWindow = null
                        icon = drawable
                        setAnchor(Marker.ANCHOR_CENTER, anchorY)
                        setOnMarkerClickListener { _, _ ->
                            latestOnMannheimStationClick(ma)
                            true
                        }
                    }
                )
            }
        }
        mapView.invalidate()
    }

    LaunchedEffect(mapBaseLayer) {
        mapView.setTileSource(tileSourceFor(mapBaseLayer))
        mapView.tileProvider.clearTileCache()
        mapView.invalidate()
    }

    LaunchedEffect(isDarkMap, mapBaseLayer) {
        (mapView.overlayManager.tilesOverlay as? SmoothTilesOverlay)?.setDarkMode(
            isDarkMap && mapBaseLayer.supportsDarkInvert
        )
        mapView.invalidate()
    }

    DisposableEffect(mapView, lifecycleOwner) {
        val listener = object : MapListener {
            override fun onScroll(event: ScrollEvent?): Boolean {
                val center = mapView.mapCenter
                latestOnCenterChanged(GeoPoint(center.latitude, center.longitude))
                return true
            }
            override fun onZoom(event: ZoomEvent?): Boolean = true
        }
        mapView.addMapListener(listener)

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.removeMapListener(listener)
            treeTileProvider?.detach()
        }
    }

    // Layer 0: Smooth IDW relative gradient overlay (Umweltzwilling-style diverging heatmap)
    LaunchedEffect(stations, mapMetric, showGradientOverlay, metricStats) {
        if (!showGradientOverlay) {
            gradientOverlay.setData(null)
            mapView.invalidate()
            return@LaunchedEffect
        }
        val overlayData = withContext(Dispatchers.Default) {
            buildRelativeGradientOverlayData(stations, mapMetric, metricStats)
        }
        gradientOverlay.setData(overlayData)
        mapView.invalidate()
    }

    // Stations actively considered by the pin currently being moved are always shown on the map while dragging
    val editingConsideredStations = remember(isEditingLocation, widgetManualPins, manualNearestStations) {
        if (!isEditingLocation) {
            emptyList()
        } else {
            val editingWidgetPins = widgetManualPins.filter { !it.showMarker }
            if (editingWidgetPins.isNotEmpty()) {
                editingWidgetPins.flatMap { it.nearestStations }.distinctBy { it.name }
            } else {
                manualNearestStations
            }
        }
    }
    val editingConsideredNames = remember(editingConsideredStations) {
        editingConsideredStations.mapTo(mutableSetOf()) { it.name }
    }

    // Layer 2: Station markers (colored by fixed or relative scale; dark-adapted in dark map mode)
    LaunchedEffect(
        stations,
        showKlimanetzOverlay,
        isEditingLocation,
        editingConsideredStations,
        missingMetricDisplayMode,
        mapMetric,
        useRelativeScale,
        metricStats,
        isDarkMap,
        markerTextMode,
        pinnedRingColor
    ) {
        stationsLayer.items.clear()
        val nowMs = System.currentTimeMillis()
        val hideMissing = missingMetricDisplayMode == MissingMetricDisplayMode.HIDE
        val addedNames = HashSet<String>()

        fun addStationMarker(s: Sensor) {
            if (!addedNames.add(s.name)) return
            val marker = Marker(mapView)
            marker.position = GeoPoint(s.lat, s.lon)
            marker.title = s.name
            marker.infoWindow = null
            val (drawable, anchorY) = buildCircularStationMarkerDrawable(
                sensor = s,
                nowMs = nowMs,
                subtleBottomTag = null
            )
            marker.icon = drawable
            marker.setAnchor(Marker.ANCHOR_CENTER, anchorY)
            marker.setOnMarkerClickListener { _, _ ->
                latestOnStationClick(s)
                true
            }
            stationsLayer.add(marker)
        }

        if (showKlimanetzOverlay) {
            stations.forEach { s ->
                if (hideMissing && mapMetric.extractValue(s) == null && s.name !in editingConsideredNames) return@forEach
                addStationMarker(s)
            }
        }
        if (isEditingLocation) {
            editingConsideredStations.forEach { s -> addStationMarker(s) }
        }
        mapView.invalidate()
    }

    // Compute the exact set of station names currently rendered on the map so connection lines
    // only ever point to stations that are actually visible.
    val visibleStationNames = remember(
        stations,
        showKlimanetzOverlay,
        editingConsideredNames,
        missingMetricDisplayMode,
        mapMetric,
        airQualityStations,
        showAirQualityOverlay,
        rwthPhysikStation,
        rwthKlimageoStations,
        showRwthPhysikOverlay,
        dwdOrsbachStation,
        showDwdOverlay,
        edkaStation,
        showEdkaOverlay
    ) {
        val hideMissing = missingMetricDisplayMode == MissingMetricDisplayMode.HIDE
        buildSet {
            addAll(editingConsideredNames)
            if (showKlimanetzOverlay) {
                stations.forEach { s ->
                    if (!hideMissing || mapMetric.extractValue(s) != null) add(s.name)
                }
            }
            if (showAirQualityOverlay) {
                airQualityStations.filter { !it.isPassiveSampler }.forEach { aq ->
                    if (!hideMissing || mapMetric.extractValue(aq.toClimateSensor()) != null) add(aq.name)
                }
            }
            if (showRwthPhysikOverlay) {
                rwthPhysikStation?.let { rwth ->
                    if (!hideMissing || mapMetric.extractValue(rwth.toClimateSensor()) != null) add(rwth.name)
                }
                rwthKlimageoStations.filter { it.hasAnyReading }.forEach { kg ->
                    if (!hideMissing || mapMetric.extractValue(kg.toClimateSensor()) != null) add(kg.name)
                }
            }
            if (showDwdOverlay) {
                dwdOrsbachStation?.let { dwd ->
                    if (!hideMissing || mapMetric.extractValue(dwd.toClimateSensor()) != null) add(dwd.name)
                }
            }
            if (showEdkaOverlay) {
                edkaStation?.let { edka ->
                    if (!hideMissing || mapMetric.extractValue(edka.toClimateSensor()) != null) add(edka.name)
                }
            }
        }
    }

    // Layer 1 (polylines) & Layer 3 (GPS blue dot always visible + global manual pin only in manual mode or while moving + widget pins)
    LaunchedEffect(
        showGlobalManualPin,
        isEditingLocation,
        visibleStationNames,
        gpsLocation,
        manualLocation,
        activeManualPoint,
        showStaticManualPin,
        widgetManualPins,
        gpsNearestStations,
        manualNearestStations
    ) {
        val lineStrokeWidth = 2f * density

        linesLayer.items.clear()
        locationsLayer.items.clear()

        fun addConnectionLines(origin: GeoPoint, targetStations: List<Sensor>, color: Int) {
            targetStations.forEach { station ->
                if (station.name !in visibleStationNames) return@forEach
                val line = Polyline(mapView).apply {
                    setPoints(listOf(origin, GeoPoint(station.lat, station.lon)))
                    outlinePaint.color = color
                    outlinePaint.strokeWidth = lineStrokeWidth
                    outlinePaint.isAntiAlias = true
                    infoWindow = null
                }
                linesLayer.add(line)
            }
        }

        // Static widget pins (violet)
        widgetManualPins.filter { it.showMarker }.forEach { wPin ->
            addConnectionLines(wPin.location, wPin.nearestStations, wPin.color)
        }

        // Own GPS location dot is always shown; connection lines follow GPS when Mein Aachen uses GPS
        if (gpsLocation != null && !showGlobalManualPin && !isEditingLocation) {
            addConnectionLines(gpsLocation, gpsNearestStations, GPS_DOT_COLOR)
        }

        // Global manual red pin lines: shown only when Mein Aachen is on Manual OR while moving the global pin
        val editingGlobalPin = isEditingLocation && !showStaticManualPin
        if (showGlobalManualPin || editingGlobalPin) {
            addConnectionLines(activeManualPoint, manualNearestStations, MANUAL_PIN_COLOR)
        }

        // Active editing widget pin preview lines
        widgetManualPins.filter { !it.showMarker }.forEach { wPin ->
            addConnectionLines(wPin.location, wPin.nearestStations, wPin.color)
        }

        if (gpsLocation != null) {
            val gpsMarker = Marker(mapView).apply {
                position = gpsLocation
                icon = blueGpsDotDrawable
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                infoWindow = null
                setOnMarkerClickListener { _, _ -> false }
            }
            locationsLayer.add(gpsMarker)
        }

        if (showGlobalManualPin && showStaticManualPin) {
            val pinMarker = Marker(mapView).apply {
                position = manualLocation
                icon = redPinDrawable
                setAnchor(Marker.ANCHOR_CENTER, 22f / 24f)
                infoWindow = null
                setOnMarkerClickListener { _, _ ->
                    latestOnManualPinClick()
                    true
                }
            }
            locationsLayer.add(pinMarker)
        }

        widgetManualPins.filter { it.showMarker }.forEach { wPin ->
            val wMarker = Marker(mapView).apply {
                position = wPin.location
                icon = createWidgetPinDrawable(context, density, wPin.displayNumber, wPin.color)
                setAnchor(Marker.ANCHOR_CENTER, 22f / 24f)
                infoWindow = null
                setOnMarkerClickListener { _, _ ->
                    latestOnWidgetPinClick(wPin.widgetId)
                    true
                }
            }
            locationsLayer.add(wMarker)
        }

        mapView.invalidate()
    }

    AndroidView(factory = { mapView }, modifier = Modifier.fillMaxSize())
}

internal fun formatNum(value: Double?, decimals: Int = 1): String =
    value?.let { String.format(Locale.GERMANY, "%.${decimals}f", it) } ?: "–"

internal fun composeTempColor(temp: Double?): Color {
    val t = temp ?: 10.0
    return when {
        t < 0 -> Color(0xFF1565C0)
        t < 5 -> Color(0xFF42A5F5)
        t < 10 -> Color(0xFF66BB6A)
        t < 15 -> Color(0xFFFBC02D)
        t < 20 -> Color(0xFFFB8C00)
        t < 25 -> Color(0xFFEF5350)
        else -> Color(0xFFC62828)
    }
}

@Composable
internal fun SubtleNrwPill(modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = modifier
    ) {
        Text(
            text = "NRW",
            fontSize = 9.sp,
            lineHeight = 11.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsScreen(
    initialWidgetId: Int? = null,
    initialTab: Int = 0,
    settingsOpenSeq: Int = 0,
    locationRefreshKey: Int = 0,
    isCheckingUpdate: Boolean = false,
    hasAvailableUpdate: Boolean = false,
    isRefreshingData: Boolean = false,
    lastRefreshMs: Long = 0L,
    onRefreshData: () -> Unit = {},
    inAppDwdAlertsEnabled: Boolean = true,
    dismissedDwdAlertCount: Int = 0,
    onToggleInAppDwdAlerts: (Boolean) -> Unit = {},
    onClearDismissedDwdAlerts: () -> Unit = {},
    hasBackgroundLocationPermission: Boolean = true,
    onRequestBackgroundLocation: () -> Unit = {},
    onBack: () -> Unit,
    onCheckForUpdate: () -> Unit = {},
    ignoredCount: Int = 0,
    onOpenIgnoreSheet: () -> Unit = {},
    onOpenInfo: () -> Unit,
    onStationCountChanged: (Int) -> Unit,
    onPickManualLocationOnMap: (widgetId: Int?) -> Unit,
    onWidgetPinsChanged: () -> Unit = {},
    onPinnedStationsChanged: () -> Unit = {},
    onMapVisualSettingsChanged: () -> Unit = {},
    onSourcesChanged: () -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val isDark = isSystemInDarkTheme()

    var placedWidgetIds by remember { mutableStateOf(getPlacedWidgetIds(context).toList()) }
    var selectedWidgetId by remember {
        mutableStateOf(if (initialWidgetId != null && initialWidgetId in placedWidgetIds) initialWidgetId else null)
    }
    var pinnedStationNames by remember(settingsOpenSeq) {
        mutableStateOf(KlimaStore.pinnedStations(context))
    }
    var showPinnedPickerDialog by remember { mutableStateOf(false) }

    // Per-widget or global widget config state
    var widgetConfig by remember(selectedWidgetId, locationRefreshKey) {
        mutableStateOf(KlimaStore.widgetConfig(context, selectedWidgetId))
    }
    var hasCustomForSelected by remember(selectedWidgetId, locationRefreshKey) {
        mutableStateOf(selectedWidgetId != null && KlimaStore.hasWidgetCustomConfig(context, selectedWidgetId!!))
    }

    // Re-sync placed widgets & target selection whenever Settings is re-targeted from a widget while app is already open
    LaunchedEffect(initialWidgetId, settingsOpenSeq) {
        val freshIds = getPlacedWidgetIds(context).toList()
        placedWidgetIds = freshIds
        pinnedStationNames = KlimaStore.pinnedStations(context)
        val resolvedId = if (initialWidgetId != null && initialWidgetId in freshIds) initialWidgetId else null
        selectedWidgetId = resolvedId
        widgetConfig = KlimaStore.widgetConfig(context, resolvedId)
        hasCustomForSelected = resolvedId != null && KlimaStore.hasWidgetCustomConfig(context, resolvedId)
    }

    // Also refresh active widgets whenever the app returns to foreground (e.g., after deleting or pinning a widget)
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val freshIds = getPlacedWidgetIds(context).toList()
                placedWidgetIds = freshIds
                pinnedStationNames = KlimaStore.pinnedStations(context)
                val validSelected = selectedWidgetId?.takeIf { it in freshIds }
                if (validSelected != selectedWidgetId) {
                    selectedWidgetId = validSelected
                }
                widgetConfig = KlimaStore.widgetConfig(context, validSelected)
                hasCustomForSelected = validSelected != null && KlimaStore.hasWidgetCustomConfig(context, validSelected)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Global settings state
    var autoFallbackNoGps by remember { mutableStateOf(KlimaStore.isAutoFallbackNoGps(context)) }
    var autoFallbackDistance by remember { mutableStateOf(KlimaStore.isAutoFallbackOutsideAachen(context)) }
    var maxDistanceKm by remember { mutableIntStateOf(KlimaStore.maxStationDistanceKm(context)) }
    var excludeStale by remember { mutableStateOf(KlimaStore.isExcludeStaleSensors(context)) }
    var updateIntervalMin by remember { mutableIntStateOf(KlimaStore.updateIntervalMinutes(context)) }
    var mapThemeMode by remember { mutableStateOf(KlimaStore.mapThemeMode(context)) }
    val darkMapEnabled = when (mapThemeMode) {
        MapThemeMode.AUTO -> isDark
        MapThemeMode.LIGHT -> false
        MapThemeMode.DARK -> true
    }
    var markerTextMode by remember { mutableStateOf(KlimaStore.mapMarkerTextMode(context)) }
    var missingMetricMode by remember { mutableStateOf(KlimaStore.missingMetricDisplayMode(context)) }

    // Alerts state
    var alertsEnabled by remember { mutableStateOf(KlimaStore.isAlertsEnabled(context)) }
    var alertHeatEnabled by remember { mutableStateOf(KlimaStore.isAlertHeatEnabled(context)) }
    var alertHeatC by remember { mutableIntStateOf(KlimaStore.alertHeatThresholdC(context)) }
    var alertFrostEnabled by remember { mutableStateOf(KlimaStore.isAlertFrostEnabled(context)) }
    var alertFrostC by remember { mutableIntStateOf(KlimaStore.alertFrostThresholdC(context)) }
    var alertGustEnabled by remember { mutableStateOf(KlimaStore.isAlertGustEnabled(context)) }
    var alertGustMs by remember { mutableIntStateOf(KlimaStore.alertGustThresholdMs(context)) }
    var alertResetTick by remember { mutableIntStateOf(0) }
    var sourceSettingsTick by remember { mutableIntStateOf(0) }

    var showResetDialog by remember { mutableStateOf(false) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            alertsEnabled = true
            KlimaStore.setAlertsEnabled(context, true)
            KlimaAlertNotifier.ensureChannel(context)
        } else {
            Toast.makeText(
                context,
                "Ohne Benachrichtigungsberechtigung können keine Klima-Warnungen angezeigt werden.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    fun applyWidgetConfig(
        newConfig: WidgetInstanceConfig,
        syncNow: Boolean = true
    ) {
        widgetConfig = newConfig
        val wid = selectedWidgetId
        if (wid != null) {
            KlimaStore.saveWidgetInstanceConfig(context, wid, newConfig)
            hasCustomForSelected = true
        } else {
            KlimaStore.setUseFallback(context, newConfig.useFallback)
            KlimaStore.setNearestStationCount(context, newConfig.stationCount)
            KlimaStore.setWidgetShowAverage(context, newConfig.showAverage)
            KlimaStore.setWidgetShowPinned(context, newConfig.showPinned)
            KlimaStore.setWidgetMetrics(context, newConfig.metrics)
            KlimaStore.setWidgetOverflowMode(context, newConfig.overflowMode)
            KlimaStore.setWidgetTextScalePercent(context, newConfig.textScalePercent)
            KlimaStore.setWidgetBgOpacityPercent(context, newConfig.bgOpacityPercent)
            KlimaStore.setWidgetShowTrend(context, newConfig.showTrend)
            onStationCountChanged(newConfig.stationCount)
        }
        if (syncNow) {
            scope.launch { SensorWidget.syncAndUpdateAll(context) }
        }
    }

    // Build live preview display state using cached real stations (or sample Aachen stations if empty)
    val previewStations = remember {
        KlimaStore.allStations(context).ifEmpty {
            listOf(
                Sensor("Elisenbrunnen", 0.4, 50.774, 6.084, 19.6, 14.2, 22.1, 58.0, 1015.0, 2.8, gust = 5.4, windDir = "SW", solarRadiation = 410.0),
                Sensor("Lousberg", 1.1, 50.785, 6.082, 18.2, 13.0, 20.8, 63.0, 1014.0, 4.1, gust = 7.2, windDir = "W", solarRadiation = 460.0),
                Sensor("Burtscheid", 1.5, 50.764, 6.091, 20.1, 14.5, 22.8, 55.0, 1015.0, 2.2, gust = 4.6, windDir = "SW", solarRadiation = 390.0),
                Sensor("Hangeweiher", 1.9, 50.762, 6.068, 18.8, 13.5, 21.4, 61.0, 1015.0, 2.5, gust = 5.0, windDir = "W", solarRadiation = 420.0),
                Sensor("Frankenberger Park", 2.1, 50.769, 6.103, 19.3, 14.0, 22.0, 59.0, 1015.0, 2.7, gust = 5.2, windDir = "SW", solarRadiation = 405.0)
            )
        }
    }
    val nrwPreviewStations = remember(settingsOpenSeq) {
        KlimaStore.nrwClimateSensors(context)
    }
    val rwthPreviewStation = remember(settingsOpenSeq) {
        KlimaStore.rwthPhysikStation(context)?.toClimateSensor()
    }
    val rwthKlimageoPreviewStations = remember(settingsOpenSeq) {
        RwthKlimageoStationId.entries.mapNotNull { id ->
            KlimaStore.rwthKlimageoStation(context, id)?.takeIf { it.hasAnyReading }?.toClimateSensor()
        }
    }
    val dwdPreviewStation = remember(settingsOpenSeq) {
        KlimaStore.dwdOrsbachStation(context)?.toClimateSensor()
    }
    val edkaPreviewStation = remember(settingsOpenSeq) {
        KlimaStore.edkaStation(context)?.toClimateSensor()
    }
    val nrwPreviewNames = remember(nrwPreviewStations) {
        nrwPreviewStations.mapTo(mutableSetOf()) { it.name }
    }
    val allPinnablePreviewStations = remember(previewStations, nrwPreviewStations, rwthPreviewStation, rwthKlimageoPreviewStations, dwdPreviewStation, edkaPreviewStation) {
        val usedNames = previewStations.mapTo(mutableSetOf()) { it.name }
        val nrwUnique = nrwPreviewStations.filter { usedNames.add(it.name) }
        val extras = (listOfNotNull(rwthPreviewStation, dwdPreviewStation, edkaPreviewStation) + rwthKlimageoPreviewStations)
            .filter { usedNames.add(it.name) }
        previewStations + nrwUnique + extras
    }
    val previewTrends = remember(previewStations) {
        val real = KlimaStore.temperatureTrends(context, previewStations)
        if (real.isNotEmpty()) real else previewStations.associateIndexed { idx, s -> s.name to (if (idx % 2 == 0) 1 else 0) }
    }

    val effectiveManualLoc = remember(selectedWidgetId, widgetConfig, locationRefreshKey) {
        KlimaStore.widgetManualLocationOrDefault(context, selectedWidgetId)
    }

    val previewDisplayState = remember(widgetConfig, excludeStale, previewStations, nrwPreviewStations, rwthPreviewStation, rwthKlimageoPreviewStations, dwdPreviewStation, edkaPreviewStation, previewTrends, effectiveManualLoc, pinnedStationNames) {
        val now = System.currentTimeMillis()
        val targetLoc = if (widgetConfig.useFallback) {
            effectiveManualLoc
        } else {
            KlimaStore.gpsLocation(context) ?: effectiveManualLoc
        }
        val sortedByTarget = previewStations.map { s ->
            s.copy(
                distanceKm = KlimaApi.distanceKm(targetLoc.first, targetLoc.second, s.lat, s.lon),
                isPinned = s.name in pinnedStationNames
            )
        }.sortedBy { it.distanceKm }
        val pool = if (excludeStale) sortedByTarget.filter { !it.isStale(now) }.ifEmpty { sortedByTarget } else sortedByTarget
        val nearest = pool.take(widgetConfig.stationCount)
        val nearestNames = nearest.mapTo(mutableSetOf()) { it.name }
        val cityNames = sortedByTarget.mapTo(mutableSetOf()) { it.name }
        val extraPinned = if (widgetConfig.showPinned) {
            val cityPinned = sortedByTarget.filter { it.isPinned && it.name !in nearestNames }
            val nrwPinned = nrwPreviewStations
                .filter { it.name in pinnedStationNames && it.name !in nearestNames && it.name !in cityNames }
                .map { s ->
                    s.copy(
                        distanceKm = KlimaApi.distanceKm(targetLoc.first, targetLoc.second, s.lat, s.lon),
                        isPinned = true
                    )
                }
            val externalSingles = (listOfNotNull(rwthPreviewStation, dwdPreviewStation, edkaPreviewStation) + rwthKlimageoPreviewStations)
                .filter { it.name in pinnedStationNames && it.name !in nearestNames && it.name !in cityNames }
                .map { s ->
                    s.copy(
                        distanceKm = KlimaApi.distanceKm(targetLoc.first, targetLoc.second, s.lat, s.lon),
                        isPinned = true
                    )
                }
            (cityPinned + nrwPinned + externalSingles).sortedBy { it.distanceKm }
        } else {
            emptyList()
        }
        val effectiveShowAverage = widgetConfig.showAverage && nearest.size > 1
        val trends = if (widgetConfig.showTrend) previewTrends else emptyMap()
        val avgTrend = if (widgetConfig.showTrend && effectiveShowAverage) {
            nearest.mapNotNull { trends[it.name] }.takeIf { it.isNotEmpty() }?.sum()?.let {
                when {
                    it > 0 -> 1
                    it < 0 -> -1
                    else -> 0
                }
            }
        } else null
        WidgetDisplayState(
            nearestStations = nearest,
            extraPinned = extraPinned,
            error = null,
            effectiveManual = widgetConfig.useFallback,
            isAutoFallback = false,
            showAverage = effectiveShowAverage,
            metrics = widgetConfig.metrics,
            overflowMode = widgetConfig.overflowMode,
            textScale = widgetConfig.textScalePercent / 100f,
            bgOpacity = widgetConfig.bgOpacityPercent / 100f,
            showTrend = widgetConfig.showTrend,
            excludeStale = excludeStale,
            stationTrends = trends,
            averageTrend = avgTrend
        )
    }

    val cs = MaterialTheme.colorScheme
    val previewSizePresets = remember {
        listOf(
            Triple("2×1", 0.56f, 64f),
            Triple("2×2", 0.56f, 134f),
            Triple("4×2", 1.0f, 148f),
            Triple("4×3", 1.0f, 206f),
            Triple("4×4", 1.0f, 264f)
        )
    }
    var selectedPreviewSizeIdx by remember { mutableIntStateOf(2) }
    val targetPreviewWidthFraction = previewSizePresets[selectedPreviewSizeIdx].second
    val targetPreviewBodyHeightDp = previewSizePresets[selectedPreviewSizeIdx].third
    val isCompactPreview = targetPreviewWidthFraction < 0.7f
    val previewTimeLabel = remember(locationRefreshKey, lastRefreshMs) {
        val ts = if (lastRefreshMs > 0L) lastRefreshMs else KlimaStore.updated(context)
        if (ts > 0L) SimpleDateFormat("HH:mm", Locale.GERMANY).format(Date(ts)) else "14:30"
    }

    val settingsTabs = listOf("Widgets", "Warnungen", "Karte & App")
    val settingsPagerState = rememberPagerState(
        initialPage = initialTab.coerceIn(0, settingsTabs.lastIndex),
        pageCount = { settingsTabs.size }
    )
    LaunchedEffect(settingsOpenSeq, initialTab) {
        val targetPage = initialTab.coerceIn(0, settingsTabs.lastIndex)
        if (settingsPagerState.currentPage != targetPage) {
            settingsPagerState.scrollToPage(targetPage)
        }
    }
    var includePreReleases by remember { mutableStateOf(KlimaStore.isIncludePreReleases(context)) }
    val appVersion = remember { AppUpdater.currentVersionName(context) }
    var showChangelogSheet by remember { mutableStateOf(false) }
    val appUpdatesSectionRequester = remember { BringIntoViewRequester() }
    var jumpToAppUpdatesTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(jumpToAppUpdatesTick) {
        if (jumpToAppUpdatesTick > 0) {
            settingsPagerState.animateScrollToPage(settingsTabs.lastIndex)
            delay(150)
            runCatching { appUpdatesSectionRequester.bringIntoView() }
        }
    }
    var showVersionList by remember { mutableStateOf(false) }
    var isLoadingVersions by remember { mutableStateOf(false) }
    var installableReleases by remember { mutableStateOf<List<AppReleaseInfo>?>(null) }
    var versionListError by remember { mutableStateOf<String?>(null) }
    var versionToInstall by remember { mutableStateOf<AppReleaseInfo?>(null) }
    val versionScope = rememberCoroutineScope()

    Surface(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Einstellungen") },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Zurück"
                            )
                        }
                    },
                    actions = {
                        if (BuildConfig.ENABLE_IN_APP_UPDATER) {
                            IconButton(
                                onClick = {
                                    jumpToAppUpdatesTick++
                                    onCheckForUpdate()
                                },
                                enabled = !isCheckingUpdate
                            ) {
                                if (isCheckingUpdate) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Box {
                                        Icon(
                                            imageVector = Icons.Default.SystemUpdate,
                                            contentDescription = "Nach Updates suchen",
                                            tint = if (hasAvailableUpdate) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                LocalContentColor.current
                                            }
                                        )
                                        if (hasAvailableUpdate) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .size(8.dp)
                                                    .background(MaterialTheme.colorScheme.error, CircleShape)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        IconButton(onClick = onOpenInfo) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = "Informationen & Klimanetz"
                            )
                        }
                    }
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
            ) {
                PrimaryTabRow(selectedTabIndex = settingsPagerState.currentPage) {
                    settingsTabs.forEachIndexed { index, title ->
                        Tab(
                            selected = settingsPagerState.currentPage == index,
                            onClick = { scope.launch { settingsPagerState.animateScrollToPage(index) } },
                            text = { Text(title) }
                        )
                    }
                }

                HorizontalPager(
                    state = settingsPagerState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) { page ->
                    if (page == 0) {
                        val widgetScrollState = rememberScrollState()
                        var showStickyPreview by remember { mutableStateOf(true) }
                        val isScrolled by remember { derivedStateOf { widgetScrollState.value > 12 } }
                        val selectedWidgetNumber = selectedWidgetId?.let { wid ->
                            val idx = placedWidgetIds.indexOf(wid)
                            if (idx >= 0) idx + 1 else null
                        }
                        val isSingleWidgetScope = selectedWidgetId != null
                        val stickyBodyHeightDp by animateDpAsState(
                            targetValue = if (isScrolled) {
                                minOf(targetPreviewBodyHeightDp, 148f).dp
                            } else {
                                targetPreviewBodyHeightDp.dp
                            },
                            animationSpec = spring(dampingRatio = 0.82f, stiffness = 420f),
                            label = "stickyPreviewH"
                        )

                        Column(modifier = Modifier.fillMaxSize()) {
                            // --- STICKY TOP DOCK: Widget target selector + Live-Vorschau (stays visible while scrolling) ---
                            Surface(
                                color = cs.surface,
                                tonalElevation = if (isScrolled) 3.dp else 0.dp,
                                shadowElevation = if (isScrolled) 4.dp else 0.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp, bottom = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    // Row 1: Compact widget selector pills + "+ Neu" button
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (placedWidgetIds.isNotEmpty()) {
                                            Row(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                val allSelected = selectedWidgetId == null
                                                Surface(
                                                    onClick = { selectedWidgetId = null },
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = if (allSelected) cs.primaryContainer else cs.surfaceContainerHigh
                                                ) {
                                                    Text(
                                                        text = "Alle",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = if (allSelected) FontWeight.Bold else FontWeight.Medium,
                                                        color = if (allSelected) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                    )
                                                }
                                                placedWidgetIds.forEachIndexed { idx, wid ->
                                                    val hasCustom = KlimaStore.hasWidgetCustomConfig(context, wid)
                                                    val sel = selectedWidgetId == wid
                                                    Surface(
                                                        onClick = { selectedWidgetId = wid },
                                                        shape = RoundedCornerShape(10.dp),
                                                        color = if (sel) cs.primaryContainer else cs.surfaceContainerHigh
                                                    ) {
                                                        Text(
                                                            text = if (hasCustom) "Widget #${idx + 1} •" else "Widget #${idx + 1}",
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                                            color = if (sel) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            if (isSingleWidgetScope && hasCustomForSelected) {
                                                Surface(
                                                    onClick = {
                                                        KlimaStore.clearWidgetInstanceConfig(context, selectedWidgetId!!)
                                                        widgetConfig = KlimaStore.widgetConfig(context, selectedWidgetId)
                                                        hasCustomForSelected = false
                                                        onWidgetPinsChanged()
                                                        scope.launch { SensorWidget.syncAndUpdateAll(context) }
                                                    },
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = cs.surfaceContainerHighest
                                                ) {
                                                    Text(
                                                        text = "Standard",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = cs.primary,
                                                        fontWeight = FontWeight.SemiBold,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                                    )
                                                }
                                            }
                                            Surface(
                                                onClick = {
                                                    val ok = requestPinKlimaWidget(context)
                                                    if (!ok) {
                                                        Toast.makeText(
                                                            context,
                                                            "Bitte lange auf den Startbildschirm tippen und „Klima Aachen“ unter Widgets wählen.",
                                                            Toast.LENGTH_LONG
                                                        ).show()
                                                    } else {
                                                        placedWidgetIds = getPlacedWidgetIds(context).toList()
                                                    }
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                color = cs.secondaryContainer
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Add,
                                                        contentDescription = "Neues Widget",
                                                        tint = cs.onSecondaryContainer,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Text(
                                                        text = "Neu",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = cs.onSecondaryContainer
                                                    )
                                                }
                                            }
                                        } else {
                                            Text(
                                                text = "Standard-Widget",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                color = cs.primary,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Surface(
                                                onClick = {
                                                    val ok = requestPinKlimaWidget(context)
                                                    if (!ok) {
                                                        Toast.makeText(
                                                            context,
                                                            "Bitte lange auf den Startbildschirm tippen und „Klima Aachen“ unter Widgets wählen.",
                                                            Toast.LENGTH_LONG
                                                        ).show()
                                                    } else {
                                                        placedWidgetIds = getPlacedWidgetIds(context).toList()
                                                    }
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                color = cs.secondaryContainer
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Add,
                                                        contentDescription = null,
                                                        tint = cs.onSecondaryContainer,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                    Text(
                                                        text = "Zum Startbildschirm",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = cs.onSecondaryContainer
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // Row 2: Live-Vorschau label + size switcher + collapse toggle
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { showStickyPreview = !showStickyPreview }
                                                .padding(vertical = 2.dp, horizontal = 2.dp)
                                        ) {
                                            Text(
                                                text = if (selectedWidgetNumber != null) {
                                                    "Vorschau · #$selectedWidgetNumber"
                                                } else {
                                                    "Live-Vorschau"
                                                },
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = cs.primary
                                            )
                                            Icon(
                                                imageVector = if (showStickyPreview) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                                contentDescription = if (showStickyPreview) "Vorschau einklappen" else "Vorschau ausklappen",
                                                tint = cs.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            previewSizePresets.forEachIndexed { idx, (label, _, _) ->
                                                val isSelected = selectedPreviewSizeIdx == idx
                                                val cornerTopStart by animateDpAsState(
                                                    targetValue = if (isSelected || idx == 0) 10.dp else 4.dp,
                                                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 500f),
                                                    label = "previewSizeCs"
                                                )
                                                val cornerTopEnd by animateDpAsState(
                                                    targetValue = if (isSelected || idx == previewSizePresets.lastIndex) 10.dp else 4.dp,
                                                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 500f),
                                                    label = "previewSizeCe"
                                                )
                                                val bg by animateColorAsState(
                                                    targetValue = if (isSelected) cs.secondaryContainer else cs.surfaceContainerHigh,
                                                    label = "previewSizeBg"
                                                )
                                                val fg by animateColorAsState(
                                                    targetValue = if (isSelected) cs.onSecondaryContainer else cs.onSurfaceVariant,
                                                    label = "previewSizeFg"
                                                )
                                                Surface(
                                                    onClick = {
                                                        selectedPreviewSizeIdx = idx
                                                        showStickyPreview = true
                                                    },
                                                    shape = RoundedCornerShape(
                                                        topStart = cornerTopStart,
                                                        bottomStart = cornerTopStart,
                                                        topEnd = cornerTopEnd,
                                                        bottomEnd = cornerTopEnd
                                                    ),
                                                    color = bg
                                                ) {
                                                    Text(
                                                        text = label,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                        color = fg,
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // Row 3: Sticky Live Widget Preview (GPS/Manuell toggleable right inside the widget!)
                                    AnimatedVisibility(visible = showStickyPreview) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp)
                                                .clip(RoundedCornerShape(22.dp))
                                                .background(
                                                    Brush.linearGradient(
                                                        colors = if (isDark) {
                                                            listOf(Color(0xFF15272B), Color(0xFF1E3330), Color(0xFF1B2433))
                                                        } else {
                                                            listOf(Color(0xFF7CB8B8), Color(0xFF9AC5A8), Color(0xFF7FA8CE))
                                                        }
                                                    )
                                                )
                                                .padding(8.dp)
                                        ) {
                                            val previewOuterPad = if (isCompactPreview) 6.dp else 8.dp
                                            val previewFooterH = if (isCompactPreview) 22.dp else 26.dp
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth(targetPreviewWidthFraction)
                                                    .clip(RoundedCornerShape(if (isCompactPreview) 18.dp else 20.dp))
                                                    .background(cs.surface.copy(alpha = widgetConfig.bgOpacityPercent / 100f))
                                                    .border(
                                                        width = 1.dp,
                                                        color = cs.outlineVariant.copy(alpha = 0.45f),
                                                        shape = RoundedCornerShape(if (isCompactPreview) 18.dp else 20.dp)
                                                    )
                                                    .padding(previewOuterPad)
                                                    .animateContentSize(animationSpec = spring(dampingRatio = 0.8f, stiffness = 420f))
                                            ) {
                                                BoxWithConstraints(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(stickyBodyHeightDp)
                                                        .pointerInput(previewDisplayState.showAverage, isCompactPreview) {
                                                            detectTapGestures { offset ->
                                                                val relX = if (size.width > 0) offset.x / size.width.toFloat() else 0.5f
                                                                val tappedCenterHub = !isCompactPreview && previewDisplayState.showAverage && relX in 0.34f..0.66f
                                                                val hint = if (tappedCenterHub) {
                                                                    "Öffnet deinen Standort auf der Karte"
                                                                } else {
                                                                    "Öffnet die jeweilige Station in der App"
                                                                }
                                                                Toast.makeText(context, hint, Toast.LENGTH_SHORT).show()
                                                            }
                                                        }
                                                ) {
                                                    val measuredWidthDp = maxWidth.value.coerceAtLeast(100f)
                                                    val measuredHeightDp = maxHeight.value.coerceAtLeast(52f)
                                                    val previewBitmap = remember(
                                                        previewDisplayState,
                                                        measuredWidthDp,
                                                        measuredHeightDp,
                                                        isDark,
                                                        cs
                                                    ) {
                                                        renderWidgetLivePreviewBitmap(
                                                            context = context,
                                                            displayState = previewDisplayState,
                                                            widthDp = measuredWidthDp,
                                                            heightDp = measuredHeightDp,
                                                            surfaceColor = cs.surface.toArgb(),
                                                            surfaceVariantColor = cs.surfaceVariant.toArgb(),
                                                            outlineColor = cs.outline.toArgb(),
                                                            onSurfaceColor = cs.onSurface.toArgb(),
                                                            onSurfaceVariantColor = cs.onSurfaceVariant.toArgb(),
                                                            isDark = isDark
                                                        )
                                                    }
                                                    Image(
                                                        bitmap = previewBitmap.asImageBitmap(),
                                                        contentDescription = "Live-Vorschau des Klima-Widgets",
                                                        contentScale = ContentScale.Fit,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                }
                                                Spacer(Modifier.height(if (isCompactPreview) 4.dp else 5.dp))
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(previewFooterH),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Surface(
                                                        onClick = {
                                                            applyWidgetConfig(widgetConfig.copy(useFallback = !widgetConfig.useFallback))
                                                        },
                                                        shape = RoundedCornerShape(13.dp),
                                                        color = cs.secondaryContainer
                                                    ) {
                                                        Row(
                                                            modifier = Modifier
                                                                .height(previewFooterH)
                                                                .padding(horizontal = if (isCompactPreview) 7.dp else 9.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = if (widgetConfig.useFallback) Icons.Default.LocationOn else Icons.Default.GpsFixed,
                                                                contentDescription = null,
                                                                tint = cs.onSecondaryContainer,
                                                                modifier = Modifier.size(if (isCompactPreview) 11.dp else 13.dp)
                                                            )
                                                            Text(
                                                                text = when {
                                                                    widgetConfig.useFallback && isCompactPreview -> "Pin"
                                                                    widgetConfig.useFallback -> "Manuell"
                                                                    else -> "GPS"
                                                                },
                                                                style = MaterialTheme.typography.labelSmall,
                                                                fontWeight = FontWeight.Bold,
                                                                color = cs.onSecondaryContainer,
                                                                maxLines = 1
                                                            )
                                                        }
                                                    }
                                                    Spacer(Modifier.weight(1f))
                                                    Surface(
                                                        onClick = {
                                                            onRefreshData()
                                                            Toast.makeText(context, "Aktualisiere Daten …", Toast.LENGTH_SHORT).show()
                                                        },
                                                        shape = RoundedCornerShape(13.dp),
                                                        color = cs.surfaceVariant
                                                    ) {
                                                        Row(
                                                            modifier = Modifier
                                                                .height(previewFooterH)
                                                                .padding(horizontal = if (isCompactPreview) 6.dp else 8.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                        ) {
                                                            if (isRefreshingData) {
                                                                CircularProgressIndicator(
                                                                    modifier = Modifier.size(if (isCompactPreview) 11.dp else 12.dp),
                                                                    strokeWidth = 1.8.dp,
                                                                    color = cs.primary
                                                                )
                                                            } else {
                                                                Icon(
                                                                    imageVector = Icons.Default.Refresh,
                                                                    contentDescription = "Aktualisieren",
                                                                    tint = cs.primary,
                                                                    modifier = Modifier.size(if (isCompactPreview) 12.dp else 13.dp)
                                                                )
                                                            }
                                                            Text(
                                                                text = if (isCompactPreview) previewTimeLabel else "Stand $previewTimeLabel",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = cs.onSurfaceVariant,
                                                                maxLines = 1
                                                            )
                                                        }
                                                    }
                                                    Spacer(Modifier.width(if (isCompactPreview) 4.dp else 5.dp))
                                                    Surface(
                                                        onClick = {
                                                            Toast.makeText(
                                                                context,
                                                                "Öffnet die Widget-Einstellungen in der App",
                                                                Toast.LENGTH_SHORT
                                                            ).show()
                                                        },
                                                        shape = CircleShape,
                                                        color = cs.surfaceVariant,
                                                        modifier = Modifier.size(previewFooterH)
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Icon(
                                                                imageVector = Icons.Default.Settings,
                                                                contentDescription = null,
                                                                tint = cs.onSurfaceVariant,
                                                                modifier = Modifier.size(if (isCompactPreview) 12.dp else 14.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            HorizontalDivider(
                                color = cs.outlineVariant.copy(alpha = if (isScrolled) 0.55f else 0.25f)
                            )

                            // --- SCROLLABLE COMPACT SETTINGS BELOW THE STICKY PREVIEW ---
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .verticalScroll(widgetScrollState)
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .padding(bottom = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // Per-widget scoped container (visually framed when editing a single widget)
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = cs.surfaceContainerLowest,
                                    border = BorderStroke(
                                        width = if (isSingleWidgetScope) 1.5.dp else 1.dp,
                                        color = if (isSingleWidgetScope) cs.primary.copy(alpha = 0.6f) else cs.outlineVariant.copy(alpha = 0.55f)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        // 1) Compact Manual Pin Row (no redundant GPS/Manuell chips — toggle is inside the widget preview!)
                                        val nearestToManual = remember(previewStations, effectiveManualLoc) {
                                            previewStations.minByOrNull {
                                                KlimaApi.distanceKm(effectiveManualLoc.first, effectiveManualLoc.second, it.lat, it.lon)
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = cs.surfaceContainerLow,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.LocationOn,
                                                    contentDescription = null,
                                                    tint = if (selectedWidgetId != null && widgetConfig.hasCustomManualLocation) {
                                                        Color(WIDGET_PIN_COLOR)
                                                    } else {
                                                        Color(MANUAL_PIN_COLOR)
                                                    },
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = when {
                                                            selectedWidgetId == null -> "Manueller Pin (Standard)"
                                                            widgetConfig.hasCustomManualLocation -> "Eigener Pin"
                                                            else -> "Manueller Pin (Global)"
                                                        },
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = nearestToManual?.let { "Nahe ${it.name}" }
                                                            ?: String.format(
                                                                Locale.GERMANY,
                                                                "%.4f, %.4f",
                                                                effectiveManualLoc.first,
                                                                effectiveManualLoc.second
                                                            ),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = cs.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                if (selectedWidgetId != null && widgetConfig.hasCustomManualLocation) {
                                                    Surface(
                                                        onClick = {
                                                            val wid = selectedWidgetId!!
                                                            KlimaStore.clearWidgetManualLocation(context, wid)
                                                            widgetConfig = KlimaStore.widgetConfig(context, wid)
                                                            hasCustomForSelected = KlimaStore.hasWidgetCustomConfig(context, wid)
                                                            onWidgetPinsChanged()
                                                            scope.launch { SensorWidget.syncAndUpdateAll(context) }
                                                        },
                                                        shape = RoundedCornerShape(10.dp),
                                                        color = cs.surfaceContainerHighest
                                                    ) {
                                                        Text(
                                                            text = "Reset",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = cs.onSurfaceVariant,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                                        )
                                                    }
                                                }
                                                FilledTonalButton(
                                                    onClick = { onPickManualLocationOnMap(selectedWidgetId) },
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                    modifier = Modifier.height(32.dp)
                                                ) {
                                                    Text("Karte", style = MaterialTheme.typography.labelMedium)
                                                }
                                            }
                                        }

                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && !hasBackgroundLocationPermission) {
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = cs.secondaryContainer.copy(alpha = 0.55f),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.GpsFixed,
                                                        contentDescription = null,
                                                        tint = cs.onSecondaryContainer,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = "Hintergrund-Standort (GPS)",
                                                            style = MaterialTheme.typography.labelLarge,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = cs.onSecondaryContainer
                                                        )
                                                        Text(
                                                            text = "Für GPS-Updates bei geschlossener App.",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = cs.onSecondaryContainer.copy(alpha = 0.85f)
                                                        )
                                                    }
                                                    FilledTonalButton(
                                                        onClick = onRequestBackgroundLocation,
                                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                        modifier = Modifier.height(30.dp)
                                                    ) {
                                                        Text("Einrichten", style = MaterialTheme.typography.labelSmall)
                                                    }
                                                }
                                            }
                                        }

                                        // 2) Compact Stations & Average Card
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = cs.surfaceContainerLow,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Text(
                                                        text = "Nächste Stationen",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                    Row(
                                                        modifier = Modifier.weight(1f),
                                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                    ) {
                                                        val countSpring = remember { spring<Dp>(dampingRatio = 0.74f, stiffness = 520f) }
                                                        (1..5).forEachIndexed { idx, count ->
                                                            val selected = widgetConfig.stationCount == count
                                                            val startR by animateDpAsState(if (selected || idx == 0) 12.dp else 4.dp, countSpring, label = "cntStartR")
                                                            val endR by animateDpAsState(if (selected || idx == 4) 12.dp else 4.dp, countSpring, label = "cntEndR")
                                                            Box(
                                                                modifier = Modifier
                                                                    .weight(1f)
                                                                    .height(30.dp)
                                                                    .clip(RoundedCornerShape(topStart = startR, bottomStart = startR, topEnd = endR, bottomEnd = endR))
                                                                    .background(
                                                                        if (selected) cs.primaryContainer
                                                                        else cs.surfaceContainerHighest
                                                                    )
                                                                    .clickable { applyWidgetConfig(widgetConfig.copy(stationCount = count)) },
                                                                contentAlignment = Alignment.Center
                                                            ) {
                                                                Text(
                                                                    text = "$count",
                                                                    style = MaterialTheme.typography.labelMedium,
                                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                                    color = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant
                                                                )
                                                            }
                                                        }
                                                    }
                                                }

                                                if (widgetConfig.stationCount > 1) {
                                                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.3f))
                                                    CompactSettingsSwitchRow(
                                                        title = "Mittelwert im Zentrum anzeigen",
                                                        checked = widgetConfig.showAverage,
                                                        onCheckedChange = { applyWidgetConfig(widgetConfig.copy(showAverage = it)) }
                                                    )
                                                }

                                                HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.3f))
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Text(
                                                        text = "Gepinnte Stationen (${pinnedStationNames.size})",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.Medium,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    if (widgetConfig.showPinned) {
                                                        Surface(
                                                            onClick = { showPinnedPickerDialog = true },
                                                            shape = RoundedCornerShape(10.dp),
                                                            color = cs.secondaryContainer
                                                        ) {
                                                            Row(
                                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.Default.Edit,
                                                                    contentDescription = null,
                                                                    tint = cs.onSecondaryContainer,
                                                                    modifier = Modifier.size(13.dp)
                                                                )
                                                                Text(
                                                                    text = "Verwalten",
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    fontWeight = FontWeight.SemiBold,
                                                                    color = cs.onSecondaryContainer
                                                                )
                                                            }
                                                        }
                                                    }
                                                    Switch(
                                                        checked = widgetConfig.showPinned,
                                                        onCheckedChange = { applyWidgetConfig(widgetConfig.copy(showPinned = it)) }
                                                    )
                                                }

                                                AnimatedVisibility(visible = widgetConfig.showPinned && pinnedStationNames.isNotEmpty()) {
                                                    FlowRow(
                                                        modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp),
                                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                                    ) {
                                                        pinnedStationNames.sorted().forEach { name ->
                                                            Surface(
                                                                onClick = {
                                                                    KlimaStore.setPinned(context, name, false)
                                                                    pinnedStationNames = KlimaStore.pinnedStations(context)
                                                                    onPinnedStationsChanged()
                                                                    scope.launch { SensorWidget.syncAndUpdateAll(context) }
                                                                },
                                                                shape = CircleShape,
                                                                color = cs.secondaryContainer
                                                            ) {
                                                                Row(
                                                                    modifier = Modifier.padding(start = 8.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                                ) {
                                                                    Icon(
                                                                        imageVector = Icons.Default.PushPin,
                                                                        contentDescription = null,
                                                                        tint = cs.onSecondaryContainer,
                                                                        modifier = Modifier.size(12.dp)
                                                                    )
                                                                    Text(
                                                                        text = name,
                                                                        style = MaterialTheme.typography.labelSmall,
                                                                        fontWeight = FontWeight.Medium,
                                                                        color = cs.onSecondaryContainer,
                                                                        maxLines = 1,
                                                                        overflow = TextOverflow.Ellipsis
                                                                    )
                                                                    Icon(
                                                                        imageVector = Icons.Default.Close,
                                                                        contentDescription = "$name abwählen",
                                                                        tint = cs.onSecondaryContainer.copy(alpha = 0.78f),
                                                                        modifier = Modifier.size(13.dp)
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        // 3) Compact Metrics & Trend Card
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = cs.surfaceContainerLow,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = "Angezeigte Werte",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = cs.primary,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                FlowRow(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    WidgetMetric.entries.forEach { metric ->
                                                        val isSelected = metric in widgetConfig.metrics
                                                        val metricIcon = when (metric) {
                                                            WidgetMetric.TEMPERATURE -> Icons.Default.Thermostat
                                                            WidgetMetric.HUMIDITY -> Icons.Default.WaterDrop
                                                            WidgetMetric.WIND -> Icons.Default.Air
                                                            WidgetMetric.GUST -> Icons.Default.Storm
                                                            WidgetMetric.PRESSURE -> Icons.Default.Speed
                                                            WidgetMetric.SOLAR -> Icons.Default.WbSunny
                                                            WidgetMetric.DISTANCE -> Icons.Default.NearMe
                                                        }
                                                        Surface(
                                                            onClick = {
                                                                val updated = if (isSelected) {
                                                                    if (widgetConfig.metrics.size > 1) widgetConfig.metrics - metric else widgetConfig.metrics
                                                                } else {
                                                                    widgetConfig.metrics + metric
                                                                }
                                                                if (updated != widgetConfig.metrics) {
                                                                    applyWidgetConfig(widgetConfig.copy(metrics = updated))
                                                                }
                                                            },
                                                            shape = RoundedCornerShape(10.dp),
                                                            color = if (isSelected) cs.primaryContainer else cs.surfaceContainerHighest
                                                        ) {
                                                            Row(
                                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                            ) {
                                                                Icon(
                                                                    imageVector = metricIcon,
                                                                    contentDescription = null,
                                                                    tint = if (isSelected) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                                                    modifier = Modifier.size(14.dp)
                                                                )
                                                                Text(
                                                                    text = metric.label,
                                                                    style = MaterialTheme.typography.labelMedium,
                                                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                                                    color = if (isSelected) cs.onPrimaryContainer else cs.onSurfaceVariant
                                                                )
                                                            }
                                                        }
                                                        if (metric == WidgetMetric.TEMPERATURE) {
                                                            Surface(
                                                                onClick = {
                                                                    applyWidgetConfig(widgetConfig.copy(showTrend = !widgetConfig.showTrend))
                                                                },
                                                                shape = RoundedCornerShape(10.dp),
                                                                color = if (widgetConfig.showTrend) cs.primaryContainer else cs.surfaceContainerHighest
                                                            ) {
                                                                Row(
                                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                                ) {
                                                                    Icon(
                                                                        imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                                                                        contentDescription = null,
                                                                        tint = if (widgetConfig.showTrend) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                                                        modifier = Modifier.size(14.dp)
                                                                    )
                                                                    Text(
                                                                        text = "Trend (↗/→/↘)",
                                                                        style = MaterialTheme.typography.labelMedium,
                                                                        fontWeight = if (widgetConfig.showTrend) FontWeight.SemiBold else FontWeight.Normal,
                                                                        color = if (widgetConfig.showTrend) cs.onPrimaryContainer else cs.onSurfaceVariant
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        // 4) Compact Appearance & Overflow Card (Font scale + Opacity + Overflow mode)
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = cs.surfaceContainerLow,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = "Optik & Platz",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = cs.primary,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text("Schriftgröße", style = MaterialTheme.typography.bodyMedium)
                                                    Text(
                                                        text = if (widgetConfig.textScalePercent == 100) "100% (Standard)" else "${widgetConfig.textScalePercent}%",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = cs.primary
                                                    )
                                                }
                                                Slider(
                                                    value = widgetConfig.textScalePercent.toFloat(),
                                                    onValueChange = { value ->
                                                        val snapped = ((value / 5f).roundToInt() * 5).coerceIn(70, 140)
                                                        if (snapped != widgetConfig.textScalePercent) {
                                                            applyWidgetConfig(widgetConfig.copy(textScalePercent = snapped), syncNow = false)
                                                        }
                                                    },
                                                    onValueChangeFinished = {
                                                        scope.launch { SensorWidget.syncAndUpdateAll(context) }
                                                    },
                                                    valueRange = 70f..140f,
                                                    steps = 13,
                                                    modifier = Modifier.height(32.dp)
                                                )

                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text("Deckkraft", style = MaterialTheme.typography.bodyMedium)
                                                    Text(
                                                        text = when (widgetConfig.bgOpacityPercent) {
                                                            100 -> "100% (Deckend)"
                                                            0 -> "0% (Transparent)"
                                                            else -> "${widgetConfig.bgOpacityPercent}%"
                                                        },
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = cs.primary
                                                    )
                                                }
                                                Slider(
                                                    value = widgetConfig.bgOpacityPercent.toFloat(),
                                                    onValueChange = { value ->
                                                        val snapped = ((value / 5f).roundToInt() * 5).coerceIn(0, 100)
                                                        if (snapped != widgetConfig.bgOpacityPercent) {
                                                            applyWidgetConfig(widgetConfig.copy(bgOpacityPercent = snapped), syncNow = false)
                                                        }
                                                    },
                                                    onValueChangeFinished = {
                                                        scope.launch { SensorWidget.syncAndUpdateAll(context) }
                                                    },
                                                    valueRange = 0f..100f,
                                                    steps = 19,
                                                    modifier = Modifier.height(32.dp)
                                                )

                                                HorizontalDivider(
                                                    modifier = Modifier.padding(vertical = 2.dp),
                                                    color = cs.outlineVariant.copy(alpha = 0.3f)
                                                )

                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Text(
                                                        text = "Bei wenig Platz",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                        WidgetOverflowMode.entries.forEachIndexed { idx, mode ->
                                                            val sel = widgetConfig.overflowMode == mode
                                                            val shortLabel = when (mode) {
                                                                WidgetOverflowMode.SHRINK -> "Verkleinern"
                                                                WidgetOverflowMode.SCROLL -> "Scrollen"
                                                            }
                                                            Surface(
                                                                onClick = {
                                                                    if (widgetConfig.overflowMode != mode) {
                                                                        applyWidgetConfig(widgetConfig.copy(overflowMode = mode))
                                                                    }
                                                                },
                                                                shape = RoundedCornerShape(
                                                                    topStart = if (idx == 0) 10.dp else 4.dp,
                                                                    bottomStart = if (idx == 0) 10.dp else 4.dp,
                                                                    topEnd = if (idx == WidgetOverflowMode.entries.lastIndex) 10.dp else 4.dp,
                                                                    bottomEnd = if (idx == WidgetOverflowMode.entries.lastIndex) 10.dp else 4.dp
                                                                ),
                                                                color = if (sel) cs.primaryContainer else cs.surfaceContainerHighest
                                                            ) {
                                                                Text(
                                                                    text = shortLabel,
                                                                    style = MaterialTheme.typography.labelMedium,
                                                                    fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                                                    color = if (sel) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                                Text(
                                                    text = widgetConfig.overflowMode.description,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = cs.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }

                                // --- COMPACT GLOBAL WIDGET SETTINGS (applies to all widgets) ---
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = cs.surfaceContainerLow,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "Allgemein (alle Widgets)",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = cs.primary
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = "Intervall",
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                            val intervals = listOf(0 to "Aus", 15 to "15m", 30 to "30m", 60 to "60m")
                                            val intSpring = remember { spring<Dp>(dampingRatio = 0.74f, stiffness = 520f) }
                                            Row(
                                                modifier = Modifier.weight(1f),
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                intervals.forEachIndexed { idx, (mins, label) ->
                                                    val selected = updateIntervalMin == mins
                                                    val startR by animateDpAsState(if (selected || idx == 0) 10.dp else 4.dp, intSpring, label = "intStartR")
                                                    val endR by animateDpAsState(if (selected || idx == intervals.lastIndex) 10.dp else 4.dp, intSpring, label = "intEndR")
                                                    Box(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .height(30.dp)
                                                            .clip(RoundedCornerShape(topStart = startR, bottomStart = startR, topEnd = endR, bottomEnd = endR))
                                                            .background(
                                                                if (selected) cs.primaryContainer
                                                                else cs.surfaceContainerHighest
                                                            )
                                                            .clickable {
                                                                updateIntervalMin = mins
                                                                KlimaStore.setUpdateIntervalMinutes(context, mins)
                                                                UpdateWorker.schedule(context, replace = true)
                                                            },
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(
                                                            text = label,
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                            color = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                                            maxLines = 1
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        if (updateIntervalMin == 0) {
                                            Text(
                                                text = "Hintergrund-Updates sind aus (manuelle Aktualisierung im Widget bleibt möglich).",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = cs.onSurfaceVariant
                                            )
                                        }

                                        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.3f))
                                        CompactSettingsSwitchRow(
                                            title = "Veraltete Sensoren (> 2 Std.) ausblenden",
                                            checked = excludeStale,
                                            onCheckedChange = { enabled ->
                                                excludeStale = enabled
                                                KlimaStore.setExcludeStaleSensors(context, enabled)
                                                scope.launch { SensorWidget.syncAndUpdateAll(context) }
                                            }
                                        )

                                        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.3f))
                                        CompactSettingsSwitchRow(
                                            title = "Auto-Pin bei fehlendem GPS",
                                            checked = autoFallbackNoGps,
                                            onCheckedChange = { enabled ->
                                                autoFallbackNoGps = enabled
                                                KlimaStore.setAutoFallbackNoGps(context, enabled)
                                                scope.launch { SensorWidget.syncAndUpdateAll(context) }
                                            }
                                        )

                                        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.3f))
                                        CompactSettingsSwitchRow(
                                            title = "Auto-Pin ab Entfernung (> $maxDistanceKm km)",
                                            checked = autoFallbackDistance,
                                            onCheckedChange = { enabled ->
                                                autoFallbackDistance = enabled
                                                KlimaStore.setAutoFallbackOutsideAachen(context, enabled)
                                                scope.launch { SensorWidget.syncAndUpdateAll(context) }
                                            }
                                        )

                                        if (autoFallbackDistance) {
                                            Slider(
                                                value = maxDistanceKm.toFloat(),
                                                onValueChange = { value ->
                                                    val rounded = value.roundToInt().coerceIn(1, 50)
                                                    if (rounded != maxDistanceKm) {
                                                        maxDistanceKm = rounded
                                                        KlimaStore.setMaxStationDistanceKm(context, rounded)
                                                    }
                                                },
                                                onValueChangeFinished = {
                                                    scope.launch { SensorWidget.syncAndUpdateAll(context) }
                                                },
                                                valueRange = 1f..50f,
                                                steps = 48,
                                                modifier = Modifier.height(32.dp)
                                            )
                                        }
                                    }
                                }

                                OutlinedButton(
                                    onClick = { showResetDialog = true },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.RestartAlt,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("Auf Standardwerte zurücksetzen")
                                }
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(bottom = 28.dp)
                        ) {
                            when (page) {
                        1 -> {
                // --- IN-APP WEATHER ALERTS ---
                Text(
                    text = "In-App-Warnungen",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 4.dp)
                )

                SettingsToggleItem(
                    title = "Amtliche Wetterwarnungen in der App anzeigen",
                    description = "Zeigt DWD-Wetterwarnungen im „Mein Aachen“-Bereich und als Warndreieck im „Bei dir“-Knopf an.",
                    checked = inAppDwdAlertsEnabled,
                    onCheckedChange = onToggleInAppDwdAlerts
                )

                if (dismissedDwdAlertCount > 0) {
                    Surface(
                        onClick = onClearDismissedDwdAlerts,
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.VisibilityOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (dismissedDwdAlertCount == 1) {
                                    "1 ignorierte Warnung wieder anzeigen"
                                } else {
                                    "$dismissedDwdAlertCount ignorierte Warnungen wieder anzeigen"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // --- THRESHOLD ALERTS ---
                Text(
                    text = "Klima-Warnungen (Benachrichtigungen)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 4.dp)
                )

                SettingsToggleItem(
                    title = "Schwellenwert-Warnungen aktivieren",
                    description = "Benachrichtigt dich automatisch bei Hitze, Frost, starken Windböen und – optional – Schwüle, Sonne, Starkregen, schlechter Luft oder DWD-Warnungen.",
                    checked = alertsEnabled,
                    onCheckedChange = { enabled ->
                        if (enabled) {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !KlimaAlertNotifier.hasNotificationPermission(context)
                            ) {
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                alertsEnabled = true
                                KlimaStore.setAlertsEnabled(context, true)
                                KlimaAlertNotifier.ensureChannel(context)
                            }
                        } else {
                            alertsEnabled = false
                            KlimaStore.setAlertsEnabled(context, false)
                        }
                    }
                )

                if (alertsEnabled) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && !hasBackgroundLocationPermission) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.GpsFixed,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Hintergrund-Standort für GPS-Warnungen",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Text(
                                        text = "Ermöglicht Warnungen für deinen aktuellen GPS-Standort auch im Hintergrund.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                                    )
                                }
                                FilledTonalButton(
                                    onClick = onRequestBackgroundLocation,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text("Einrichten", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                    if (updateIntervalMin == 0) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Hintergrund-Updates sind aktuell auf „Aus“ – Warnungen werden im Hintergrund erst mit aktivem Intervall geprüft.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                FilledTonalButton(
                                    onClick = {
                                        updateIntervalMin = 30
                                        KlimaStore.setUpdateIntervalMinutes(context, 30)
                                        UpdateWorker.schedule(context, replace = true)
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text("30 Min.", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Heat alert
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.NotificationsActive,
                                    contentDescription = null,
                                    tint = Color(0xFFE53935),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Hitzewarnung ab $alertHeatC °C", style = MaterialTheme.typography.bodyMedium)
                            }
                            Switch(
                                checked = alertHeatEnabled,
                                onCheckedChange = {
                                    alertHeatEnabled = it
                                    KlimaStore.setAlertHeatEnabled(context, it)
                                }
                            )
                        }
                        if (alertHeatEnabled) {
                            Slider(
                                value = alertHeatC.toFloat(),
                                onValueChange = { v ->
                                    val r = v.roundToInt().coerceIn(20, 40)
                                    alertHeatC = r
                                    KlimaStore.setAlertHeatThresholdC(context, r)
                                },
                                valueRange = 20f..40f,
                                steps = 19
                            )
                        }

                        // Frost alert
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.AcUnit,
                                    contentDescription = null,
                                    tint = Color(0xFF1E88E5),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Frostwarnung ab $alertFrostC °C", style = MaterialTheme.typography.bodyMedium)
                            }
                            Switch(
                                checked = alertFrostEnabled,
                                onCheckedChange = {
                                    alertFrostEnabled = it
                                    KlimaStore.setAlertFrostEnabled(context, it)
                                }
                            )
                        }
                        if (alertFrostEnabled) {
                            Slider(
                                value = alertFrostC.toFloat(),
                                onValueChange = { v ->
                                    val r = v.roundToInt().coerceIn(-15, 5)
                                    alertFrostC = r
                                    KlimaStore.setAlertFrostThresholdC(context, r)
                                },
                                valueRange = -15f..5f,
                                steps = 19
                            )
                        }

                        // Gust alert
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            val kmh = (alertGustMs * 3.6).roundToInt()
                            Text("Böenwarnung ab $alertGustMs m/s ($kmh km/h)", style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = alertGustEnabled,
                                onCheckedChange = {
                                    alertGustEnabled = it
                                    KlimaStore.setAlertGustEnabled(context, it)
                                }
                            )
                        }
                        if (alertGustEnabled) {
                            Slider(
                                value = alertGustMs.toFloat(),
                                onValueChange = { v ->
                                    val r = v.roundToInt().coerceIn(8, 30)
                                    alertGustMs = r
                                    KlimaStore.setAlertGustThresholdMs(context, r)
                                },
                                valueRange = 8f..30f,
                                steps = 21
                            )
                        }

                        Text(
                            text = "Weitere Warnungen",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                        ExtraAlert.entries.forEach { alert ->
                            var enabled by remember(alert, alertResetTick) {
                                mutableStateOf(KlimaStore.isExtraAlertEnabled(context, alert))
                            }
                            var value by remember(alert, alertResetTick) {
                                mutableIntStateOf(KlimaStore.extraAlertValue(context, alert))
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = when (alert) {
                                            ExtraAlert.DWD -> Icons.Default.Warning
                                            ExtraAlert.RAIN -> Icons.Default.Umbrella
                                            ExtraAlert.AIR -> Icons.Default.Air
                                            ExtraAlert.MUGGY -> Icons.Default.WaterDrop
                                            ExtraAlert.SUN -> Icons.Default.WbSunny
                                        },
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        Text(alert.title, style = MaterialTheme.typography.bodyMedium)
                                        Text(
                                            text = alert.describe(value),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Switch(
                                    checked = enabled,
                                    onCheckedChange = {
                                        enabled = it
                                        KlimaStore.setExtraAlertEnabled(context, alert, it)
                                    }
                                )
                            }
                            if (enabled && alert.max > alert.min) {
                                Slider(
                                    value = value.toFloat(),
                                    onValueChange = { v ->
                                        val stepped = alert.min + ((v - alert.min) / alert.step).roundToInt() * alert.step
                                        value = stepped.coerceIn(alert.min, alert.max)
                                        KlimaStore.setExtraAlertValue(context, alert, value)
                                    },
                                    valueRange = alert.min.toFloat()..alert.max.toFloat(),
                                    steps = ((alert.max - alert.min) / alert.step - 1).coerceAtLeast(0)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Wie werden Warnungen ausgelöst?",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            text = "• Überwacht werden deine nächsten Stationen (GPS bzw. Standard-Pin) sowie alle angepinnten Stationen. Veraltete Sensoren (> 2 Std.) werden ignoriert.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "• Verglichen wird jeweils der stärkste Einzelwert (höchste/niedrigste Temperatur bzw. stärkste Böe) – nicht der Mittelwert.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "• Die Prüfung läuft bei jeder Hintergrund-Aktualisierung mit 4 Stunden Cooldown pro Warntyp.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "• Starkregen und Luftqualität stammen aus dem LANUK-NRW-Messnetz, DWD-Warnungen gelten für Aachen (12 Std. Cooldown). Diese Zusatzwarnungen sind standardmäßig aus.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                        }
                        else -> {
                // --- TAB 2: KARTE & APP (Quick-menu map controls live on the map header; keep non-quick settings here) ---
                Text(
                    text = "Karte",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 6.dp)
                )

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Styled real-map station marker preview showing active map layer, light/dark mode & marker contrast
                        val previewBaseLayer = remember(settingsOpenSeq) { KlimaStore.mapBaseLayer(context) }
                        val previewBgRes = when (previewBaseLayer) {
                            MapBaseLayer.OSM -> R.drawable.map_preview_osm
                            MapBaseLayer.STADTPLAN_AACHEN -> R.drawable.map_preview_stadtplan
                            MapBaseLayer.TOPPLUS_GRAY -> R.drawable.map_preview_topplus_gray
                            MapBaseLayer.TOPPLUS_COLOR -> R.drawable.map_preview_topplus_color
                            MapBaseLayer.BASEMAP_DE -> R.drawable.map_preview_basemap_de
                            MapBaseLayer.NRW_DOP -> R.drawable.map_preview_nrw_dop
                        }
                        val darkPreviewFilter = remember(darkMapEnabled, previewBaseLayer) {
                            if (darkMapEnabled && previewBaseLayer.supportsDarkInvert) {
                                ComposeColorFilter.colorMatrix(
                                    ComposeColorMatrix(
                                        floatArrayOf(
                                            -0.88f, 0f, 0f, 0f, 232f,
                                            0f, -0.88f, 0f, 0f, 236f,
                                            0f, 0f, -0.82f, 0f, 240f,
                                            0f, 0f, 0f, 1f, 0f
                                        )
                                    )
                                )
                            } else null
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(86.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .border(1.dp, cs.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                        ) {
                            Image(
                                painter = painterResource(id = previewBgRes),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                colorFilter = darkPreviewFilter,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            if (darkMapEnabled) {
                                                listOf(Color.Black.copy(alpha = 0.16f), Color.Black.copy(alpha = 0.28f))
                                            } else {
                                                listOf(Color.Black.copy(alpha = 0.04f), Color.Black.copy(alpha = 0.14f))
                                            }
                                        )
                                    )
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 12.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val samples = listOf<Pair<Double?, Boolean>>(4.2 to false, 12.8 to true, null to false, 24.5 to false)
                                samples.forEach { (tempVal, isPinnedSample) ->
                                    if (tempVal == null) {
                                        if (missingMetricMode == MissingMetricDisplayMode.DIMMED) {
                                            Box(
                                                modifier = Modifier
                                                    .size(42.dp)
                                                    .clip(CircleShape)
                                                    .background((if (darkMapEnabled) Color(0xFF3A444F) else Color(0xFFB8C2CC)).copy(alpha = 0.62f))
                                                    .border(1.5.dp, (if (darkMapEnabled) Color(0xFF6B7683) else Color.White).copy(alpha = 0.72f), CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "–",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = (if (darkMapEnabled) Color(0xFFECF2F8) else Color(0xFF13191D)).copy(alpha = 0.75f)
                                                )
                                            }
                                        } else {
                                            Spacer(Modifier.size(42.dp))
                                        }
                                        return@forEach
                                    }
                                    val rawColorInt = fixedColorForMetric(MapMetric.TEMPERATURE, tempVal)
                                    val finalBgInt = if (darkMapEnabled) {
                                        val inv = 0.52f
                                        val r = (android.graphics.Color.red(rawColorInt) * inv + 19 * 0.48f).roundToInt()
                                        val g = (android.graphics.Color.green(rawColorInt) * inv + 25 * 0.48f).roundToInt()
                                        val b = (android.graphics.Color.blue(rawColorInt) * inv + 32 * 0.48f).roundToInt()
                                        android.graphics.Color.rgb(r, g, b)
                                    } else rawColorInt
                                    val outlineColor = when {
                                        isPinnedSample -> cs.primary
                                        darkMapEnabled -> Color(
                                            red = (android.graphics.Color.red(rawColorInt) * 0.8f + 255 * 0.2f) / 255f,
                                            green = (android.graphics.Color.green(rawColorInt) * 0.8f + 255 * 0.2f) / 255f,
                                            blue = (android.graphics.Color.blue(rawColorInt) * 0.8f + 255 * 0.2f) / 255f
                                        )
                                        else -> Color.White
                                    }
                                    val lightText = if (darkMapEnabled) Color(0xFFECF2F8) else Color.White
                                    val darkText = Color(0xFF13191D)
                                    val labelColor = when (markerTextMode) {
                                        MapMarkerTextMode.LIGHT -> lightText
                                        MapMarkerTextMode.DARK -> darkText
                                        MapMarkerTextMode.AUTO -> {
                                            if (ColorUtils.calculateLuminance(finalBgInt) > 0.38) darkText else lightText
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .shadow(4.dp, CircleShape)
                                            .clip(CircleShape)
                                            .background(Color(finalBgInt))
                                            .border(
                                                width = if (isPinnedSample) 2.5.dp else 1.8.dp,
                                                color = outlineColor,
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = formatMapValue(tempVal, minDecimals = 1, suffix = "°"),
                                            fontSize = 11.5.sp,
                                            lineHeight = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = labelColor,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(bottomEnd = 10.dp),
                                color = (if (darkMapEnabled) Color(0xFF121820) else cs.surface).copy(alpha = 0.84f),
                                modifier = Modifier.align(Alignment.TopStart)
                            ) {
                                Text(
                                    text = previewBaseLayer.shortLabel,
                                    fontSize = 9.5.sp,
                                    lineHeight = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (darkMapEnabled) Color(0xFFDCE4EC) else cs.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Schriftfarbe auf Karten-Stationen",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = when (markerTextMode) {
                                    MapMarkerTextMode.AUTO -> "Passt sich je nach Helligkeit jeder Station automatisch für optimalen Kontrast an."
                                    MapMarkerTextMode.LIGHT -> "Zeigt die Messwerte auf allen Stationen immer mit heller Schrift an."
                                    MapMarkerTextMode.DARK -> "Zeigt die Messwerte auf allen Stationen immer mit dunkler Schrift an."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        val modes = MapMarkerTextMode.entries
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            modes.forEachIndexed { idx, mode ->
                                val selected = markerTextMode == mode
                                val rStart by animateDpAsState(
                                    targetValue = if (selected) 16.dp else if (idx == 0) 16.dp else 6.dp,
                                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 500f),
                                    label = "markerTextRs"
                                )
                                val rEnd by animateDpAsState(
                                    targetValue = if (selected) 16.dp else if (idx == modes.lastIndex) 16.dp else 6.dp,
                                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 500f),
                                    label = "markerTextRe"
                                )
                                val bg by animateColorAsState(
                                    targetValue = if (selected) cs.primaryContainer else cs.surfaceContainerHighest,
                                    label = "markerTextBg"
                                )
                                val fg by animateColorAsState(
                                    targetValue = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                    label = "markerTextFg"
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp)
                                        .clip(
                                            RoundedCornerShape(
                                                topStart = rStart,
                                                bottomStart = rStart,
                                                topEnd = rEnd,
                                                bottomEnd = rEnd
                                            )
                                        )
                                        .background(bg)
                                        .clickable {
                                            markerTextMode = mode
                                            KlimaStore.setMapMarkerTextMode(context, mode)
                                            onMapVisualSettingsChanged()
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = when (mode) {
                                                MapMarkerTextMode.AUTO -> Icons.Default.BrightnessAuto
                                                MapMarkerTextMode.LIGHT -> Icons.Default.LightMode
                                                MapMarkerTextMode.DARK -> Icons.Default.DarkMode
                                            },
                                            contentDescription = null,
                                            tint = fg,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = mode.label,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = fg,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(4.dp))

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Stationen ohne gewählten Messwert",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = when (missingMetricMode) {
                                    MissingMetricDisplayMode.DIMMED -> "Stationen ohne den gewählten Messwert (z. B. Feinstaub oder Regen) werden dezent ausgegraut."
                                    MissingMetricDisplayMode.HIDE -> "Stationen ohne den gewählten Messwert werden auf der Karte komplett ausgeblendet."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        val missingModes = MissingMetricDisplayMode.entries
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            missingModes.forEachIndexed { idx, mode ->
                                val selected = missingMetricMode == mode
                                val rStart by animateDpAsState(
                                    targetValue = if (selected || idx == 0) 16.dp else 6.dp,
                                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 500f),
                                    label = "missingMetricRs"
                                )
                                val rEnd by animateDpAsState(
                                    targetValue = if (selected || idx == missingModes.lastIndex) 16.dp else 6.dp,
                                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 500f),
                                    label = "missingMetricRe"
                                )
                                val bg by animateColorAsState(
                                    targetValue = if (selected) cs.primaryContainer else cs.surfaceContainerHighest,
                                    label = "missingMetricBg"
                                )
                                val fg by animateColorAsState(
                                    targetValue = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                    label = "missingMetricFg"
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp)
                                        .clip(
                                            RoundedCornerShape(
                                                topStart = rStart,
                                                bottomStart = rStart,
                                                topEnd = rEnd,
                                                bottomEnd = rEnd
                                            )
                                        )
                                        .background(bg)
                                        .clickable {
                                            missingMetricMode = mode
                                            KlimaStore.setMissingMetricDisplayMode(context, mode)
                                            onMapVisualSettingsChanged()
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = when (mode) {
                                                MissingMetricDisplayMode.HIDE -> Icons.Default.VisibilityOff
                                                MissingMetricDisplayMode.DIMMED -> Icons.Default.Opacity
                                            },
                                            contentDescription = null,
                                            tint = fg,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = mode.label,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = fg,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Text(
                    text = "Hintergrundkarte, Hell/Dunkel-Stil, Farbskala und Karten-Ebenen lassen sich direkt über das Schnellmenü oben auf der Karte umstellen.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    text = "App",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 16.dp, top = 4.dp, end = 16.dp, bottom = 6.dp)
                )

                var activeAppIcon by remember { mutableStateOf(KlimaStore.appIconStyle(context)) }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "App-Symbol",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Wähle das Logo für deinen Startbildschirm. „Expressiv“ passt sich automatisch an deine Android-Systemfarben an.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AppIconStyle.entries.forEach { style ->
                                val selected = activeAppIcon == style
                                Surface(
                                    onClick = {
                                        if (activeAppIcon != style) {
                                            activeAppIcon = style
                                            KlimaStore.setAppIconStyle(context, style)
                                            Toast.makeText(
                                                context,
                                                "App-Symbol geändert – Startbildschirm aktualisiert sich in Kürze.",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainer
                                    },
                                    border = BorderStroke(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                        }
                                    ),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        if (style == AppIconStyle.CLASSIC) {
                                            Box(
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(Color(0xFF0E3B5B)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Image(
                                                    painter = painterResource(id = R.mipmap.ic_launcher_foreground),
                                                    contentDescription = "Klassisches App-Symbol",
                                                    modifier = Modifier
                                                        .size(44.dp)
                                                        .scale(1.45f)
                                                )
                                            }
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(MaterialTheme.colorScheme.surfaceContainerLow),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(36.dp)
                                                        .clip(MaterialShapes.Cookie9Sided.toShape())
                                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        painter = painterResource(id = R.drawable.ic_launcher_monochrome),
                                                        contentDescription = "Expressives App-Symbol",
                                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        modifier = Modifier
                                                            .size(34.dp)
                                                            .scale(1.24f)
                                                    )
                                                }
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = style.label,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1
                                            )
                                            Text(
                                                text = if (selected) "Aktiv" else "Auswählen",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (selected) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                maxLines = 1
                                            )
                                        }
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                var pendingEnableSource by remember { mutableStateOf<StationSourceFilter?>(null) }
                var showSourcesExpanded by remember { mutableStateOf(false) }

                pendingEnableSource?.let { src ->
                    SourceCalibrationWarningDialog(
                        source = src,
                        onConfirm = {
                            StationIgnores.setSourceRemoved(context, src.name, false)
                            when (src) {
                                StationSourceFilter.RWTH -> KlimaStore.setMapRwthPhysikEnabled(context, true)
                                StationSourceFilter.EDKA -> KlimaStore.setMapEdkaEnabled(context, true)
                                StationSourceFilter.COMMUNITY -> KlimaStore.setMapCommunityEnabled(context, true)
                                StationSourceFilter.MANNHEIM -> KlimaStore.setMapMannheimEnabled(context, true)
                                else -> Unit
                            }
                            pendingEnableSource = null
                            sourceSettingsTick++
                            onSourcesChanged()
                        },
                        onDismiss = { pendingEnableSource = null }
                    )
                }

                // --- DATENQUELLEN & STATIONEN (kompakte Schnellansicht, auf Klick aufklappbar) ---
                val activeSourceNames = sourceSettingsTick.let {
                    StationSourceFilter.entries
                        .filter { it != StationSourceFilter.ALL && !StationIgnores.isSourceRemoved(it.name) }
                        .map { it.label }
                }
                val hasDefaultSources = sourceSettingsTick.let { StationIgnores.hasDefaultSources() }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showSourcesExpanded = !showSourcesExpanded }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Storage,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Datenquellen",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (activeSourceNames.isNotEmpty()) {
                                        "Aktiv: ${activeSourceNames.joinToString(", ")}"
                                    } else {
                                        "Keine Quelle aktiviert"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = if (showSourcesExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = if (showSourcesExpanded) "Einklappen" else "Ausklappen",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        AnimatedVisibility(
                            visible = showSourcesExpanded,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Standardmäßig sind Klimanetz, NRW und DWD als Datenquellen aktiv (auf der Karte ist anfangs nur Klimanetz vorausgewählt). Deaktivierte Quellen werden nirgends gelistet.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                StationSourceFilter.entries.filter { it != StationSourceFilter.ALL }.forEach { source ->
                                    val enabled = sourceSettingsTick.let { !StationIgnores.isSourceRemoved(source.name) }
                                    val cs = MaterialTheme.colorScheme
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (enabled) cs.surfaceContainer else cs.surfaceContainerLowest,
                                        border = BorderStroke(
                                            1.dp,
                                            if (enabled) cs.outlineVariant.copy(alpha = 0.55f) else cs.outlineVariant.copy(alpha = 0.25f)
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = source.icon,
                                                    contentDescription = null,
                                                    tint = if (enabled) cs.primary else cs.onSurfaceVariant,
                                                    modifier = Modifier.size(19.dp)
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        Text(
                                                            text = source.label,
                                                            style = MaterialTheme.typography.titleSmall,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = if (enabled) cs.onSurface else cs.onSurfaceVariant
                                                        )
                                                        Surface(
                                                            shape = RoundedCornerShape(6.dp),
                                                            color = if (source.isDefaultEnabled) {
                                                                cs.primaryContainer.copy(alpha = 0.7f)
                                                            } else {
                                                                cs.secondaryContainer.copy(alpha = 0.7f)
                                                            }
                                                        ) {
                                                            Text(
                                                                text = source.calibrationBadge,
                                                                fontSize = 10.sp,
                                                                lineHeight = 12.sp,
                                                                fontWeight = FontWeight.SemiBold,
                                                                color = if (source.isDefaultEnabled) {
                                                                    cs.onPrimaryContainer
                                                                } else {
                                                                    cs.onSecondaryContainer
                                                                },
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                                Switch(
                                                    checked = enabled,
                                                    onCheckedChange = { wantEnabled ->
                                                        if (wantEnabled && !source.isDefaultEnabled) {
                                                            pendingEnableSource = source
                                                        } else {
                                                            StationIgnores.setSourceRemoved(context, source.name, !wantEnabled)
                                                            if (wantEnabled) {
                                                                when (source) {
                                                                    StationSourceFilter.KLIMANETZ -> KlimaStore.setMapKlimanetzEnabled(context, true)
                                                                    StationSourceFilter.NRW -> {
                                                                        KlimaStore.setMapAirQualityEnabled(context, true)
                                                                        KlimaStore.setMapPassiveNo2Enabled(context, true)
                                                                    }
                                                                    StationSourceFilter.DWD -> KlimaStore.setMapDwdEnabled(context, true)
                                                                    else -> Unit
                                                                }
                                                            }
                                                            sourceSettingsTick++
                                                            onSourcesChanged()
                                                        }
                                                    }
                                                )
                                            }
                                            Text(
                                                text = "Daten: ${source.dataSummary}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = cs.onSurface
                                            )
                                            Text(
                                                text = "Kalibrierung: ${source.calibrationSummary}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = cs.onSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                if (!hasDefaultSources) {
                                    OutlinedButton(
                                        onClick = {
                                            StationIgnores.resetSourcesToDefault(context)
                                            KlimaStore.setMapKlimanetzEnabled(context, true)
                                            KlimaStore.setMapAirQualityEnabled(context, false)
                                            KlimaStore.setMapPassiveNo2Enabled(context, false)
                                            KlimaStore.setMapDwdEnabled(context, false)
                                            sourceSettingsTick++
                                            onSourcesChanged()
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.RestartAlt,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("Initiale Quellen wiederherstellen")
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))

                Surface(
                    onClick = onOpenIgnoreSheet,
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Sensors,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Stationen & Werte ignorieren",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (ignoredCount > 0) "$ignoredCount Eintrag/Einträge ignoriert" else "Fehlerhafte Stationen oder Messwerte überall ausblenden",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .bringIntoViewRequester(appUpdatesSectionRequester)
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SystemUpdate,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = if (BuildConfig.ENABLE_IN_APP_UPDATER) "App-Updates" else "App & Version",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Text(
                                text = "v$appVersion",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (BuildConfig.ENABLE_IN_APP_UPDATER) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                    Text(
                                        text = "Vorabversionen (Beta) erhalten",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "Auch Pre-Releases zum Testen neuer Funktionen über GitHub prüfen.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = includePreReleases,
                                    onCheckedChange = { enabled ->
                                        includePreReleases = enabled
                                        KlimaStore.setIncludePreReleases(context, enabled)
                                    }
                                )
                            }

                            OutlinedButton(
                                onClick = onCheckForUpdate,
                                enabled = !isCheckingUpdate,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (isCheckingUpdate) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("Prüfe …")
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Jetzt nach Updates suchen")
                                }
                            }

                            OutlinedButton(
                                onClick = {
                                    showVersionList = true
                                    if (installableReleases == null && !isLoadingVersions) {
                                        versionScope.launch {
                                            isLoadingVersions = true
                                            versionListError = null
                                            AppUpdater.fetchInstallableReleases(context)
                                                .onSuccess { installableReleases = it }
                                                .onFailure { versionListError = it.localizedMessage ?: "Versionen konnten nicht geladen werden." }
                                            isLoadingVersions = false
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SystemUpdate,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Andere Versionen installieren")
                            }
                        } else {
                            Text(
                                text = "App-Updates werden automatisch über den Google Play Store bereitgestellt.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Surface(
                            onClick = { showChangelogSheet = true },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.FormatListBulleted,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "Änderungsverlauf (Changelog)",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            text = "Alle Neuerungen der Versionen im Überblick",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Text(
                                    text = "v$appVersion",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Surface(
                            onClick = {
                                val subject = android.net.Uri.encode("Feedback zu Klima Aachen v$appVersion")
                                val deviceInfo = "${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE})"
                                val body = android.net.Uri.encode(
                                    "Hallo Paul,\n\n\n\n---\nApp-Version: v$appVersion\nGerät: $deviceInfo"
                                )
                                val mailIntent = Intent(
                                    Intent.ACTION_SENDTO,
                                    "mailto:paul.rennecke@gmail.com?subject=$subject&body=$body".toUri()
                                ).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                val launchedMail = runCatching { context.startActivity(mailIntent) }.isSuccess
                                if (!launchedMail) {
                                    runCatching {
                                        context.startActivity(
                                            Intent(
                                                Intent.ACTION_VIEW,
                                                "${AppUpdater.REPO_URL}/issues/new".toUri()
                                            ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                                        )
                                    }
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Feedback,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "Feedback senden",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            text = "Wünsche, Ideen oder Fehler per E-Mail melden",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = "Feedback per E-Mail senden",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Surface(
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, AppUpdater.PRIVACY_POLICY_URL.toUri()).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                    )
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PrivacyTip,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "Datenschutzerklärung",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            text = "Standortdaten, lokale Verarbeitung & Open-Data-Abrufe",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = "Datenschutzerklärung öffnen",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Surface(
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, AppUpdater.REPO_URL.toUri()).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                    )
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_github),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "GitHub-Repository & Releases",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            text = "github.com/paulrennecke/klima-aachen",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = "GitHub-Repository öffnen",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                OutlinedButton(
                    onClick = { showResetDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Initiale Einstellungen wiederherstellen")
                }
                        }
                        }
                        }
                    }
                }
            }
        }
    }

    if (BuildConfig.ENABLE_IN_APP_UPDATER && showVersionList) {
        ModalBottomSheet(
            onDismissRequest = { showVersionList = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Versionen",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Installierte Version: v$appVersion. Ältere Versionen lassen sich nur nach vorherigem Deinstallieren der App installieren (App-Daten gehen dabei verloren).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val releases = installableReleases
                when {
                    isLoadingVersions -> Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                    versionListError != null -> Text(
                        text = versionListError!!,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                    releases.isNullOrEmpty() -> Text("Keine Versionen gefunden.", style = MaterialTheme.typography.bodyMedium)
                    else -> LazyColumn(
                        modifier = Modifier.heightIn(max = 460.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(releases, key = { it.tagName }) { rel ->
                            val cmp = AppUpdater.compareVersions(rel.tagName, appVersion)
                            Surface(
                                onClick = {
                                    showVersionList = false
                                    versionToInstall = rel
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "v${rel.versionName}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = when {
                                                cmp == 0 -> "Aktuell installiert"
                                                cmp > 0 -> "Neuer als installiert"
                                                else -> "Älter als installiert"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (rel.isPreRelease) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(MaterialTheme.colorScheme.tertiaryContainer)
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = "Beta",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onTertiaryContainer
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (BuildConfig.ENABLE_IN_APP_UPDATER) {
        versionToInstall?.let { rel ->
            AppUpdateDialog(
                update = UpdateCheckResult.UpdateAvailable(currentVersion = appVersion, release = rel),
                onDismiss = { versionToInstall = null }
            )
        }
    }

    if (showChangelogSheet) {
        val changelogSections = remember { loadChangelogSections(context) }
        val changelogSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showChangelogSheet = false },
            sheetState = changelogSheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Änderungsverlauf",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = "Installiert: v$appVersion",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                if (changelogSections.isEmpty()) {
                    Text(
                        text = "Kein Änderungsverlauf verfügbar.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    changelogSections.forEach { section ->
                        val isInstalled = section.version.removePrefix("v") == appVersion.removePrefix("v")
                        val isBeta = section.version.contains("-")
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                width = if (isInstalled) 1.5.dp else 1.dp,
                                color = if (isInstalled) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                }
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = section.version,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (isBeta) {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.tertiaryContainer
                                        ) {
                                            Text(
                                                text = "Beta",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    if (isInstalled) {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primaryContainer
                                        ) {
                                            Text(
                                                text = "Aktuell",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                section.items.forEach { entry ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "•",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = parseInlineMarkdown(
                                                text = entry,
                                                boldColor = MaterialTheme.colorScheme.onSurface
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Initiale Einstellungen wiederherstellen?") },
            text = {
                Text("Alle Einstellungen inkl. Datenquellen (Klimanetz, NRW, DWD), ignorierter Stationen, Standort-Automatik, Intervall, Widgets und Warnungen werden auf die initialen Standardwerte zurückgesetzt.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        KlimaStore.resetSettingsToDefault(context)
                        StationIgnores.refresh(context)
                        placedWidgetIds.forEach { KlimaStore.clearWidgetInstanceConfig(context, it) }
                        widgetConfig = KlimaStore.widgetConfig(context, selectedWidgetId)
                        hasCustomForSelected = false
                        onWidgetPinsChanged()
                        autoFallbackNoGps = KlimaStore.isAutoFallbackNoGps(context)
                        autoFallbackDistance = KlimaStore.isAutoFallbackOutsideAachen(context)
                        maxDistanceKm = KlimaStore.maxStationDistanceKm(context)
                        excludeStale = KlimaStore.isExcludeStaleSensors(context)
                        updateIntervalMin = KlimaStore.updateIntervalMinutes(context)
                        mapThemeMode = KlimaStore.mapThemeMode(context)
                        markerTextMode = KlimaStore.mapMarkerTextMode(context)
                        missingMetricMode = KlimaStore.missingMetricDisplayMode(context)
                        onMapVisualSettingsChanged()
                        onSourcesChanged()
                        alertsEnabled = KlimaStore.isAlertsEnabled(context)
                        onToggleInAppDwdAlerts(KlimaStore.isInAppDwdAlertsEnabled(context))
                        if (dismissedDwdAlertCount > 0) onClearDismissedDwdAlerts()
                        alertHeatEnabled = KlimaStore.isAlertHeatEnabled(context)
                        alertHeatC = KlimaStore.alertHeatThresholdC(context)
                        alertFrostEnabled = KlimaStore.isAlertFrostEnabled(context)
                        alertFrostC = KlimaStore.alertFrostThresholdC(context)
                        alertGustEnabled = KlimaStore.isAlertGustEnabled(context)
                        alertGustMs = KlimaStore.alertGustThresholdMs(context)
                        alertResetTick++
                        sourceSettingsTick++
                        onStationCountChanged(widgetConfig.stationCount)
                        UpdateWorker.schedule(context, replace = true)
                        scope.launch { SensorWidget.syncAndUpdateAll(context) }
                        showResetDialog = false
                    }
                ) {
                    Text("Zurücksetzen")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Abbrechen")
                }
            }
        )
    }

    if (showPinnedPickerDialog) {
        var pinSearch by remember { mutableStateOf("") }
        val sortedPickerStations = remember(allPinnablePreviewStations, pinnedStationNames, pinSearch) {
            val q = pinSearch.trim().lowercase(Locale.GERMANY)
            allPinnablePreviewStations
                .filter { q.isEmpty() || it.name.lowercase(Locale.GERMANY).contains(q) }
                .sortedWith(
                    compareByDescending<Sensor> { it.name in pinnedStationNames }
                        .thenBy { it.name.lowercase(Locale.GERMANY) }
                )
        }
        AlertDialog(
            onDismissRequest = { showPinnedPickerDialog = false },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.PushPin,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text("Gepinnte Stationen")
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = pinSearch,
                        onValueChange = { pinSearch = it },
                        placeholder = { Text("Station suchen …") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        trailingIcon = if (pinSearch.isNotEmpty()) {
                            {
                                IconButton(onClick = { pinSearch = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "Suche leeren", modifier = Modifier.size(18.dp))
                                }
                            }
                        } else null,
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        items(sortedPickerStations, key = { it.name }) { station ->
                            val isPinnedNow = station.name in pinnedStationNames
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        val next = !isPinnedNow
                                        KlimaStore.setPinned(context, station.name, next)
                                        pinnedStationNames = KlimaStore.pinnedStations(context)
                                        onPinnedStationsChanged()
                                        scope.launch { SensorWidget.syncAndUpdateAll(context) }
                                    }
                                    .padding(horizontal = 4.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isPinnedNow,
                                    onCheckedChange = { checked ->
                                        KlimaStore.setPinned(context, station.name, checked)
                                        pinnedStationNames = KlimaStore.pinnedStations(context)
                                        onPinnedStationsChanged()
                                        scope.launch { SensorWidget.syncAndUpdateAll(context) }
                                    }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = station.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isPinnedNow) FontWeight.SemiBold else FontWeight.Normal,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        when {
                                            station.name in nrwPreviewNames -> SubtleNrwPill()
                                            station.name == RwthPhysikApi.STATION_NAME -> SubtleRwthPill()
                                            station.name == DwdOrsbachApi.STATION_NAME -> SubtleDwdPill()
                                            station.name == EdkaApi.STATION_NAME -> SubtleEdkaPill()
                                        }
                                    }
                                }
                                station.temperature?.let { temp ->
                                    Text(
                                        text = "${formatNum(temp, 1)} °C",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(end = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showPinnedPickerDialog = false }) {
                    Text("Fertig")
                }
            }
        )
    }
}

private fun parseInlineMarkdown(
    text: String,
    boldColor: Color
): AnnotatedString = buildAnnotatedString {
    var i = 0
    val n = text.length
    while (i < n) {
        when {
            i + 1 < n && text[i] == '*' && text[i + 1] == '*' -> {
                val end = text.indexOf("**", i + 2)
                if (end > i + 2) {
                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = boldColor)) {
                        append(text.substring(i + 2, end))
                    }
                    i = end + 2
                } else {
                    append(text[i])
                    i++
                }
            }
            text[i] == '*' -> {
                val end = text.indexOf('*', i + 1)
                if (end > i + 1) {
                    withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                        append(text.substring(i + 1, end))
                    }
                    i = end + 1
                } else {
                    append(text[i])
                    i++
                }
            }
            text[i] == '`' -> {
                val end = text.indexOf('`', i + 1)
                if (end > i + 1) {
                    withStyle(SpanStyle(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Medium, color = boldColor)) {
                        append(text.substring(i + 1, end))
                    }
                    i = end + 1
                } else {
                    append(text[i])
                    i++
                }
            }
            else -> {
                append(text[i])
                i++
            }
        }
    }
}

private data class ChangelogSection(
    val version: String,
    val items: List<String>
)

private fun loadChangelogSections(context: Context): List<ChangelogSection> {
    val raw = runCatching {
        context.assets.open("CHANGELOG.md").bufferedReader(Charsets.UTF_8).use { it.readText() }
    }.getOrNull() ?: return emptyList()
    val sections = mutableListOf<ChangelogSection>()
    var currentVersion: String? = null
    var currentItems = mutableListOf<String>()
    raw.lineSequence().forEach { line ->
        val trimmed = line.trim()
        when {
            trimmed.startsWith("## ") -> {
                currentVersion?.let { sections.add(ChangelogSection(it, currentItems)) }
                currentVersion = trimmed.removePrefix("## ").trim()
                currentItems = mutableListOf()
            }
            trimmed.startsWith("- ") && currentVersion != null -> {
                currentItems.add(trimmed.removePrefix("- ").trim())
            }
        }
    }
    currentVersion?.let { sections.add(ChangelogSection(it, currentItems)) }
    return sections
}

private inline fun <T, K, V> List<T>.associateIndexed(transform: (Int, T) -> Pair<K, V>): Map<K, V> {
    val map = LinkedHashMap<K, V>(size)
    forEachIndexed { index, item ->
        val (k, v) = transform(index, item)
        map[k] = v
    }
    return map
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InfoScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tabs = listOf("Klimanetz & Links", "Detaillierte Anleitung")
    val pagerState = rememberPagerState(pageCount = { tabs.size })

    fun openExternalUrl(url: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, url.toUri()).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Informationen") },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Zurück"
                            )
                        }
                    }
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
            ) {
                PrimaryTabRow(selectedTabIndex = pagerState.currentPage) {
                    tabs.forEachIndexed { index, title ->
                        Tab(
                            selected = pagerState.currentPage == index,
                            onClick = { scope.launch { pagerState.animateScrollToPage(index) } },
                            text = { Text(title) }
                        )
                    }
                }

                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) { page ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .navigationBarsPadding()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (page == 0) {
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                                ),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Hinweis & Dank",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Text(
                                        text = "Diese App ist kein offizielles Angebot der Stadt Aachen. Sie ist jedoch nur durch die offenen Daten und die öffentlich zugänglichen Sensoren der Stadt Aachen möglich geworden – vielen Dank dafür!",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }

                            ExternalLinkCard(
                                icon = Icons.Default.Storage,
                                title = "Offene Daten Aachen",
                                description = "Open-Data-Portal der Stadt Aachen mit allen frei verfügbaren städtischen Datensätzen.",
                                urlLabel = "offenedaten.aachen.de",
                                onClick = {
                                    openExternalUrl("https://offenedaten.aachen.de/")
                                }
                            )

                            ExternalLinkCard(
                                icon = Icons.Default.Sensors,
                                title = "Klimamessnetz der Stadt Aachen",
                                description = "Informationen der Stadt Aachen zum städtischen Klimamessnetz und zur Klimaanpassung.",
                                urlLabel = "aachen.de · Klimamessnetz",
                                onClick = {
                                    openExternalUrl("https://www.aachen.de/in-aachen-leben/klima-umwelt/klimaanpassung/klimamessnetz/")
                                }
                            )

                            ExternalLinkCard(
                                icon = Icons.Default.Public,
                                title = "Umweltzwilling Aachen (Portal)",
                                description = "Interaktives Karten- und Datenportal des Aachener Umweltzwillings.",
                                urlLabel = "umweltzwilling.aachen · Portal",
                                onClick = {
                                    openExternalUrl("https://umweltzwilling.aachen.udp.regioit.de/portal/")
                                }
                            )

                            ExternalLinkCard(
                                icon = Icons.Default.BarChart,
                                title = "Grafana Dashboard",
                                description = "Öffentliches Live-Dashboard mit detaillierten Diagrammen und Auswertungen der Klimastationen.",
                                urlLabel = "grafana.aachen · Public Dashboard",
                                onClick = {
                                    openExternalUrl("https://grafana.aachen.udp.regioit.de/public-dashboards/81d1ec92d3514238a9fe24069b462c96")
                                }
                            )

                            ExternalLinkCard(
                                icon = Icons.Default.AcUnit,
                                title = "Kühle Orte & Umgang mit starker Hitze",
                                description = "Übersicht kühler Orte im Stadtgebiet und Empfehlungen der Stadt Aachen bei Hitze.",
                                urlLabel = "aachen.de · Kühle Orte",
                                onClick = {
                                    openExternalUrl("https://www.aachen.de/in-aachen-leben/klima-umwelt/klimaanpassung/umgang-mit-starker-hitze/")
                                }
                            )

                            ExternalLinkCard(
                                icon = Icons.Default.Air,
                                title = "LuftQualität.NRW (LANUK NRW)",
                                description = "Alle 4 Aachener Landesmessstellen (2 Live-Stationen in Burtscheid & Wilhelmstraße sowie 2 NO₂-Passivsammler am Adalbertsteinweg & in Haaren) inkl. Zeitreihen seit 2010 und Labor-Jahresbilanzen – getrennt vom städtischen Klimamessnetz.",
                                urlLabel = "luftqualitaet.nrw.de",
                                onClick = {
                                    openExternalUrl(LanuvApi.SOURCE_URL)
                                }
                            )

                            ExternalLinkCard(
                                icon = Icons.Default.Cloud,
                                title = "Deutscher Wetterdienst (DWD Open Data & Bright Sky)",
                                description = "Referenzstation Aachen-Orsbach (ID 15000 inkl. Bewölkung, Sichtweite & 30-Tage-Verlauf), amtliche Wetterwarnungen für Aachen sowie Pollenflug- & UV-Gefahrenindex.",
                                urlLabel = "dwd.de · Open Data",
                                onClick = {
                                    openExternalUrl(DwdOrsbachApi.SOURCE_URL)
                                }
                            )

                            ExternalLinkCard(
                                icon = Icons.Default.Sensors,
                                title = "RWTH Aachen (3 Stationen)",
                                description = "Drei RWTH-Wetterstationen aus zwei Quellen, in der App gebündelt als „RWTH“: das Physikzentrum am Campus Melaten (Live-Daten, Niederschlag, Luftdruck NN & 30-Tage-Verlauf) sowie die beiden Klimageo-Stationen Aachen-Hörn und Woffelsbach-Wildenhof (Rursee), deren Werte lokal aus den 10-Minuten-Messgrafiken gelesen werden.",
                                urlLabel = "Physikzentrum · wetterstation.physik.rwth-aachen.de",
                                onClick = {
                                    openExternalUrl(RwthPhysikApi.SOURCE_URL)
                                },
                                extraLinks = listOf(
                                    "Klimageo Aachen-Hörn · klimageo.rwth-aachen.de" to { openExternalUrl(RwthKlimageoStationId.HOERN.sourceUrl) },
                                    "Klimageo Woffelsbach-Wildenhof · klimageo.rwth-aachen.de" to { openExternalUrl(RwthKlimageoStationId.WILDENHOF.sourceUrl) }
                                )
                            )

                            ExternalLinkCard(
                                icon = Icons.Default.FlightTakeoff,
                                title = "Flugplatz Aachen-Merzbrück (EDKA)",
                                description = "Automatisierte Flugplatzwetter-Daten (METAR, QNH, Temperatur, Taupunkt, 2-/10-Min-Wind, Extremböen & Querwind). Ersetzt keine offizielle Flugwetterberatung.",
                                urlLabel = "wetter-edka.de",
                                onClick = {
                                    openExternalUrl(EdkaApi.SOURCE_URL)
                                }
                            )

                            ExternalLinkCard(
                                icon = Icons.Default.Groups,
                                title = "Sensor.Community (Bürgerdaten)",
                                description = "Freie, bürgerwissenschaftliche Feinstaub- (PM2.5/PM10) und Klimasensoren im Raum Aachen (ehem. Luftdaten.info, ODbL) – nicht amtlich kalibriert.",
                                urlLabel = "sensor.community",
                                onClick = {
                                    openExternalUrl(SensorCommunityApi.SOURCE_URL)
                                }
                            )

                            ExternalLinkCard(
                                icon = Icons.Default.LocationCity,
                                title = "Smart City Mannheim (Stadtklima)",
                                description = "Kommunales Stadtklima-Messnetz der Stadt Mannheim mit baugleichen MACspeeDZ-Sensoren (dl-de/by-2-0, alle 17 Stadtbezirke live + ~400 weitere Standorte per Tipp + Open-Data-Archiv).",
                                urlLabel = "smartmannheim.de",
                                onClick = {
                                    openExternalUrl(MannheimClimateApi.SOURCE_URL)
                                }
                            )

                            ExternalLinkCard(
                                icon = Icons.Default.Public,
                                title = "Kartendaten & Overlays",
                                description = "Hintergrundkarten & Ebenen: © OpenStreetMap-Mitwirkende (ODbL), BKG (TopPlusOpen / Basemap.de), Land NRW (DOP) sowie Stadt Aachen (Amtlicher Stadtplan, Baumkataster & Stadtbezirke).",
                                urlLabel = "openstreetmap.org/copyright",
                                onClick = {
                                    openExternalUrl("https://www.openstreetmap.org/copyright")
                                }
                            )

                            ExternalLinkCard(
                                icon = Icons.Default.PrivacyTip,
                                title = "Datenschutzerklärung",
                                description = "Informationen zum lokalen Umgang mit Standortdaten (inkl. Hintergrund-Standort für Widgets & Warnungen) und den genutzten Open-Data-Schnittstellen.",
                                urlLabel = "paulrennecke.github.io/klima-aachen/privacy.html",
                                onClick = {
                                    openExternalUrl(AppUpdater.PRIVACY_POLICY_URL)
                                }
                            )

                            ExternalLinkCard(
                                icon = Icons.Default.SystemUpdate,
                                title = "Quellcode & Releases (GitHub)",
                                description = if (BuildConfig.ENABLE_IN_APP_UPDATER) {
                                    "Open-Source-Repository dieser App inkl. Changelog und Releases. App-Updates lassen sich unter Einstellungen → Karte & App konfigurieren."
                                } else {
                                    "Open-Source-Repository dieser App inkl. Quellcode und Changelog. Updates werden über den Google Play Store bereitgestellt."
                                },
                                urlLabel = "github.com/paulrennecke/klima-aachen",
                                onClick = {
                                    openExternalUrl(AppUpdater.REPO_URL)
                                }
                            )
                        } else {
                            InfoSectionCard(
                                icon = Icons.Default.Public,
                                title = "Karte, Live-Cockpit & Steuerung",
                                body = "• Oben im Header wählst du den Messwert (Temp., Feuchte, Wind, Böen, Sonne) und siehst den Aachener Stadtschnitt.\n• Über das Skala-Icon oben rechts wechselst du zwischen Fester/Relativer Farbskala sowie den Ebenen Verlauf, Bäume (Baumkataster), Bezirke und Luft NRW.\n• Unten mittig zeigt das Live-Cockpit sofort deine lokale Temperatur, Luftqualität/Regen und einen Direkt-Refresh – antippen öffnet „Mein Aachen“ (Dein Standort, Luft & Regen, Spannweite, Favoriten & Bezirksvergleich).\n• Unten links öffnest du die volle Stationsliste, unten rechts springst du zu deiner GPS-Position.\n• Einhand-Zoom: doppeltippen, gedrückt halten und hoch-/runterziehen."
                            )
                            InfoSectionCard(
                                icon = Icons.Default.BarChart,
                                title = "Stationsdetails & Vergleich",
                                body = "• Tipp auf eine Station öffnet alle Messwerte inkl. gefühlter Temperatur, Taupunkt, Stadtschnitt-Abweichung und 24h-/30-Tage-Graphen.\n• Über „Vergleich“ legst du beliebig viele weitere Stationen oder den Stadtschnitt als Kurve über den Graphen.\n• Das Pin-Symbol oben rechts merkt sich Lieblingsstationen dauerhaft für deine Widgets."
                            )
                            InfoSectionCard(
                                icon = Icons.Default.Widgets,
                                title = "Homescreen-Widgets & Live-Vorschau",
                                body = "• Füge beliebig viele Widgets über den Startbildschirm oder Einstellungen → Widgets (+ Neues Widget) hinzu.\n• Wähle oben in den Einstellungen „Alle (Standard)“ oder ein einzelnes Widget: Alle Optionen im Rahmen (Größenvorschau 4×2/4×3/4×4, GPS/Manuell, Standort-Pin, Stationsanzahl, Messwerte, Schriftgröße, Transparenz) gelten direkt dafür.\n• Im Widget selbst schaltest du links zwischen GPS und Manuell um und tippst auf Stationen für deren Details."
                            )
                            InfoSectionCard(
                                icon = Icons.Default.LocationOn,
                                title = "Standort-Pins & Hintergrund-Updates",
                                body = "• Blau = GPS, Rot = globaler Standard-Pin für Widgets, Lila = eigener Pin für ein einzelnes Widget.\n• Pins lassen sich direkt auf der Karte antippen oder unter Einstellungen → Widgets verschieben.\n• Unter „Allgemein“ stellst du das Hintergrund-Intervall ein (inkl. „Aus“ zum Akkusparen) sowie den automatischen Pin-Fallback."
                            )
                            InfoSectionCard(
                                icon = Icons.Default.NotificationsActive,
                                title = "Klima-Warnungen",
                                body = "• Aktivierbar unter Einstellungen → Warnungen für Hitze, Frost und Windböen.\n• Geprüft wird jeweils der stärkste Einzelwert deiner nächsten und angepinnten Stationen (max. 1× alle 4 Std. pro Warntyp, erfordert aktives Hintergrund-Intervall)."
                            )
                            InfoSectionCard(
                                icon = Icons.Default.Tune,
                                title = "Karte, App-Symbol & Updates",
                                body = "• Unter Einstellungen → Karte & App wählst du mit sofortiger Aachen-Vorschau aus OpenStreetMap, TopPlusOpen (Grau/Farbe), Basemap.de und Luftbild NRW sowie Kartenstil (Auto/Hell/Dunkel) und Stations-Schriftfarbe.\n• Dort wechselst du auch zwischen klassischem und dynamischem Expressiv-App-Symbol und prüfst auf App-Updates (optional inkl. Beta-Versionen)."
                            )
                        }
                    }
                }
            }
        }
    }
}

private class SmoothTilesOverlay(
    tileProvider: MapTileProviderBase,
    context: Context
) : TilesOverlay(tileProvider, context, false, false) {

    private val tileRect = Rect()
    private val srcRect = Rect()
    private val childDstRect = Rect()
    private val bitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val fallbackFillPaint = Paint().apply {
        color = android.graphics.Color.parseColor("#F2EFE9")
        style = Paint.Style.FILL
    }

    init {
        loadingBackgroundColor = android.graphics.Color.parseColor("#F2EFE9")
        loadingLineColor = android.graphics.Color.TRANSPARENT
    }

    /** Applies a crisp, high-contrast hue-preserving dark-map luminance inversion filter. */
    fun setDarkMode(enabled: Boolean) {
        if (enabled) {
            val scale = 0.94f
            val rW = 0.2126f
            val gW = 0.7152f
            val bW = 0.0722f
            val baseOffset = 255f * scale
            val matrix = ColorMatrix(
                floatArrayOf(
                    (1f - 2f * rW) * scale, (-2f * gW) * scale, (-2f * bW) * scale, 0f, baseOffset - 2f,
                    (-2f * rW) * scale, (1f - 2f * gW) * scale, (-2f * bW) * scale, 0f, baseOffset + 2f,
                    (-2f * rW) * scale, (-2f * gW) * scale, (1f - 2f * bW) * scale, 0f, baseOffset + 8f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            val filter = ColorMatrixColorFilter(matrix)
            setColorFilter(filter)
            bitmapPaint.colorFilter = filter
            val darkBg = android.graphics.Color.parseColor("#13171D")
            fallbackFillPaint.color = darkBg
            loadingBackgroundColor = darkBg
        } else {
            setColorFilter(null)
            bitmapPaint.colorFilter = null
            val lightBg = android.graphics.Color.parseColor("#F2EFE9")
            fallbackFillPaint.color = lightBg
            loadingBackgroundColor = lightBg
        }
    }

    override fun setViewPort(pCanvas: Canvas?, pProjection: Projection): Boolean {
        if (!super.setViewPort(pCanvas, pProjection)) return false
        // Expand viewport by 0.75 tile on each side so off-screen edge tiles load and stay cached BEFORE panning in
        val tileSize = TileSystem.getTileSize(pProjection.zoomLevel).toLong().coerceAtLeast(128L)
        val margin = (tileSize * 3L) / 4L
        mViewPort.left -= margin
        mViewPort.top -= margin
        mViewPort.right += margin
        mViewPort.bottom += margin
        return true
    }

    override fun drawTiles(c: Canvas, projection: Projection, zoomLevel: Double, viewPort: RectL) {
        mProjection = projection
        smoothLooper.loop(zoomLevel, viewPort, c)
    }

    private val smoothLooper = object : TileLooper(false, false) {
        private var canvas: Canvas? = null

        fun loop(pZoomLevel: Double, pViewPort: RectL, pCanvas: Canvas) {
            canvas = pCanvas
            loop(pZoomLevel, pViewPort)
        }

        override fun initialiseLoop() {
            val width = mTiles.right - mTiles.left + 1
            val height = mTiles.bottom - mTiles.top + 1
            val numNeeded = height * width
            mTileProvider.ensureCapacity(numNeeded + Configuration.getInstance().cacheMapTileOvershoot)
            super.initialiseLoop()
        }

        override fun handleTile(pMapTileIndex: Long, pX: Int, pY: Int) {
            val c = canvas ?: return
            val tile = mTileProvider.getMapTile(pMapTileIndex)
            mProjection.getPixelFromTile(pX, pY, tileRect)

            if (tile != null) {
                val reusable = tile as? ReusableBitmapDrawable
                reusable?.beginUsingDrawable()
                try {
                    if (reusable == null || reusable.isBitmapValid) {
                        onTileReadyToDraw(c, tile, tileRect)
                        return
                    }
                } finally {
                    reusable?.finishUsingDrawable()
                }
            }

            // Tile is not yet in RAM: draw cached ancestor (zooming in/panning) or cached children (zooming out)
            if (!drawCachedAncestorTile(c, pMapTileIndex, tileRect) &&
                !drawCachedChildTiles(c, pMapTileIndex, tileRect)
            ) {
                c.drawRect(tileRect, fallbackFillPaint)
            }
        }
    }

    private fun drawCachedAncestorTile(canvas: Canvas, tileIndex: Long, dst: Rect): Boolean {
        val z = MapTileIndex.getZoom(tileIndex)
        val x = MapTileIndex.getX(tileIndex)
        val y = MapTileIndex.getY(tileIndex)
        val cache = mTileProvider.tileCache

        for (diff in 1..3) {
            val parentZoom = z - diff
            if (parentZoom < 0) break
            val parentX = x shr diff
            val parentY = y shr diff
            val parentIdx = MapTileIndex.getTileIndex(parentZoom, parentX, parentY)
            val drawable = cache.getMapTile(parentIdx) as? BitmapDrawable ?: continue
            val reusable = drawable as? ReusableBitmapDrawable
            reusable?.beginUsingDrawable()
            try {
                if (reusable != null && !reusable.isBitmapValid) continue
                val bmp = drawable.bitmap ?: continue
                if (bmp.isRecycled) continue

                val scale = 1 shl diff
                val subX = x - (parentX shl diff)
                val subY = y - (parentY shl diff)
                val srcLeft = (subX * bmp.width) / scale
                val srcTop = (subY * bmp.height) / scale
                val srcRight = ((subX + 1) * bmp.width) / scale
                val srcBottom = ((subY + 1) * bmp.height) / scale
                srcRect.set(srcLeft, srcTop, srcRight, srcBottom)
                canvas.drawBitmap(bmp, srcRect, dst, bitmapPaint)
                return true
            } finally {
                reusable?.finishUsingDrawable()
            }
        }
        return false
    }

    private fun drawCachedChildTiles(canvas: Canvas, tileIndex: Long, dst: Rect): Boolean {
        val z = MapTileIndex.getZoom(tileIndex)
        val childZoom = z + 1
        if (childZoom > MapTileIndex.mMaxZoomLevel) return false
        val maxCoord = 1 shl childZoom
        val baseX = MapTileIndex.getX(tileIndex) shl 1
        val baseY = MapTileIndex.getY(tileIndex) shl 1
        val cache = mTileProvider.tileCache

        var drewAny = false
        val midX = (dst.left + dst.right) / 2
        val midY = (dst.top + dst.bottom) / 2

        for (dx in 0..1) {
            for (dy in 0..1) {
                val cx = baseX + dx
                val cy = baseY + dy
                if (cx < 0 || cy < 0 || cx >= maxCoord || cy >= maxCoord) continue
                val childIdx = MapTileIndex.getTileIndex(childZoom, cx, cy)
                val drawable = cache.getMapTile(childIdx) as? BitmapDrawable ?: continue
                val reusable = drawable as? ReusableBitmapDrawable
                reusable?.beginUsingDrawable()
                try {
                    if (reusable != null && !reusable.isBitmapValid) continue
                    val bmp = drawable.bitmap ?: continue
                    if (bmp.isRecycled) continue
                    if (!drewAny) {
                        canvas.drawRect(dst, fallbackFillPaint)
                    }
                    childDstRect.set(
                        if (dx == 0) dst.left else midX,
                        if (dy == 0) dst.top else midY,
                        if (dx == 0) midX else dst.right,
                        if (dy == 0) midY else dst.bottom
                    )
                    canvas.drawBitmap(bmp, null, childDstRect, bitmapPaint)
                    drewAny = true
                } finally {
                    reusable?.finishUsingDrawable()
                }
            }
        }
        return drewAny
    }
}

@Composable
private fun InfoSectionCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    body: String
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ExternalLinkCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String,
    urlLabel: String,
    onClick: () -> Unit,
    extraLinks: List<Pair<String, () -> Unit>> = emptyList()
) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(14.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = urlLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                extraLinks.forEach { (label, open) ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clickable(onClick = open)
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                contentDescription = "Im Browser öffnen",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun CompactSettingsSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun SettingsToggleItem(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        onClick = { onCheckedChange(!checked) },
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 3.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 14.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange
            )
        }
    }
}

@Composable
private fun BackgroundLocationDisclosureDialog(
    onContinue: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.GpsFixed,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = "Standortzugriff im Hintergrund",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Klima Aachen erfasst Standortdaten, um dein Homescreen-Widget und Schwellenwert-Warnungen (z. B. Hitze, Frost, Windböen) automatisch mit den nächstgelegenen Wetterstationen zu aktualisieren – auch wenn die App geschlossen ist oder nicht verwendet wird.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "Dein Standort wird ausschließlich lokal auf deinem Gerät zur Entfernungsberechnung genutzt und nicht an Server oder Dritte weitergegeben.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Ohne Hintergrund-Standort funktionieren die Live-Karte im Vordergrund sowie ein manuell gesetzter Standort-Pin weiterhin uneingeschränkt.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(onClick = onContinue) {
                Text("Weiter")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Nicht jetzt")
            }
        }
    )
}

@Composable
private fun AppUpdateDialog(
    update: UpdateCheckResult.UpdateAvailable,
    onSwitchToPreRelease: (AppReleaseInfo) -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val release = update.release
    val isDowngrade = AppUpdater.compareVersions(release.tagName, update.currentVersion) < 0

    var isDownloading by remember { mutableStateOf(false) }
    var downloadedBytes by remember { mutableLongStateOf(0L) }
    var totalBytes by remember { mutableLongStateOf(release.apkSizeBytes) }
    var downloadedApk by remember { mutableStateOf<File?>(null) }
    var waitingForInstallPermission by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun triggerInstall(file: File) {
        if (!AppUpdater.canInstallPackages(context)) {
            waitingForInstallPermission = true
            AppUpdater.openUnknownSourcesSettings(context)
        } else {
            waitingForInstallPermission = false
            runCatching { AppUpdater.launchApkInstaller(context, file) }
                .onFailure { e ->
                    errorMessage = "Installer konnte nicht gestartet werden: ${e.localizedMessage ?: "Unbekannter Fehler"}"
                }
        }
    }

    // Automatically proceed with installation when returning from Android's unknown-sources permission screen
    DisposableEffect(lifecycleOwner, downloadedApk, waitingForInstallPermission) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && waitingForInstallPermission) {
                val apk = downloadedApk
                if (apk != null && apk.exists() && AppUpdater.canInstallPackages(context)) {
                    waitingForInstallPermission = false
                    runCatching { AppUpdater.launchApkInstaller(context, apk) }
                        .onFailure { e ->
                            errorMessage = "Installer konnte nicht gestartet werden: ${e.localizedMessage ?: "Unbekannter Fehler"}"
                        }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    AlertDialog(
        onDismissRequest = { if (!isDownloading) onDismiss() },
        icon = {
            Icon(
                imageVector = Icons.Default.SystemUpdate,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                when {
                    isDowngrade -> "Version installieren"
                    release.isPreRelease -> "Vorabversion verfügbar"
                    else -> "Update verfügbar"
                }
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val sizeLabel = if (release.apkSizeBytes > 0L) {
                    val mb = release.apkSizeBytes / (1024.0 * 1024.0)
                    " · ${String.format(Locale.GERMANY, "%.1f", mb)} MB"
                } else ""

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "v${update.currentVersion} → v${release.versionName}$sizeLabel",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        if (release.isPreRelease) {
                            Spacer(Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MaterialTheme.colorScheme.tertiaryContainer)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "Beta",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }
                }

                if (isDowngrade) {
                    Text(
                        text = "Android erlaubt keine Installation über eine neuere oder gleiche Version. Deinstalliere die App zuerst (App-Daten gehen verloren) und installiere danach diese Version.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                val newerBeta = update.availablePreRelease
                if (newerBeta != null && !release.isPreRelease) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !isDownloading) { onSwitchToPreRelease(newerBeta) }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Hinweis: Auch neuere Vorabversion v${newerBeta.versionName} verfügbar",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Ansehen",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                if (release.releaseNotes.isNotBlank()) {
                    val noteLines = remember(release.releaseNotes) {
                        release.releaseNotes.lineSequence()
                            .map { it.trim() }
                            .filter { it.isNotEmpty() }
                            .toList()
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 200.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        noteLines.forEach { line ->
                            when {
                                line.startsWith("- ") || line.startsWith("* ") -> {
                                    val content = line.drop(2).trim()
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "•",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = parseInlineMarkdown(
                                                text = content,
                                                boldColor = MaterialTheme.colorScheme.onSurface
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                                line.startsWith("#") -> {
                                    Text(
                                        text = line.trimStart('#', ' '),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                else -> {
                                    Text(
                                        text = parseInlineMarkdown(
                                            text = line,
                                            boldColor = MaterialTheme.colorScheme.onSurface
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                if (isDownloading) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (totalBytes > 0L) {
                            val progress = (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.fillMaxWidth()
                            )
                            val dlMb = downloadedBytes / (1024.0 * 1024.0)
                            val totMb = totalBytes / (1024.0 * 1024.0)
                            Text(
                                text = String.format(Locale.GERMANY, "Wird heruntergeladen … %.1f / %.1f MB", dlMb, totMb),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            Text(
                                text = "Update wird heruntergeladen …",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (waitingForInstallPermission) {
                    Text(
                        text = "Bitte erlaube einmalig das Installieren aus dieser Quelle. Danach startet die Installation automatisch.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                if (errorMessage != null) {
                    Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isDownloading,
                onClick = {
                    errorMessage = null
                    val readyApk = downloadedApk
                    if (readyApk != null && readyApk.exists()) {
                        triggerInstall(readyApk)
                    } else if (release.apkDownloadUrl != null) {
                        scope.launch {
                            isDownloading = true
                            downloadedBytes = 0L
                            totalBytes = release.apkSizeBytes
                            try {
                                val file = AppUpdater.downloadApk(context, release) { dl, tot ->
                                    downloadedBytes = dl
                                    if (tot > 0L) totalBytes = tot
                                }
                                downloadedApk = file
                                triggerInstall(file)
                            } catch (e: Exception) {
                                errorMessage = e.localizedMessage ?: "Download fehlgeschlagen."
                            } finally {
                                isDownloading = false
                            }
                        }
                    } else {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, release.htmlUrl.toUri()).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                            )
                        }
                        onDismiss()
                    }
                }
            ) {
                Text(
                    when {
                        isDownloading -> "Lädt …"
                        downloadedApk != null -> "Jetzt installieren"
                        release.apkDownloadUrl != null && isDowngrade -> "Herunterladen"
                        release.apkDownloadUrl != null -> "Aktualisieren"
                        else -> "Auf GitHub öffnen"
                    }
                )
            }
        },
        dismissButton = {
            TextButton(
                enabled = !isDownloading,
                onClick = onDismiss
            ) {
                Text("Später")
            }
        }
    )
}

