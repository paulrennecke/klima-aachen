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
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.widget.Toast
import androidx.core.content.ContextCompat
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
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Storm
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.osmdroid.api.IMapController
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.tileprovider.MapTileProviderBase
import org.osmdroid.tileprovider.ReusableBitmapDrawable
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
    private var pendingIntent by mutableStateOf<Intent?>(null)
    private var intentSeq by mutableIntStateOf(0)

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        permissionTrigger++
        UpdateWorker.schedule(this)
        UpdateWorker.refreshNow(this)
    }

    private fun hasLocationPermission(): Boolean =
        checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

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

    @OptIn(ExperimentalMaterial3Api::class)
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

                var stations by remember { mutableStateOf(KlimaStore.allStations(this@MainActivity)) }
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
                var settingsOpenSeq by remember { mutableIntStateOf(0) }
                var showInfo by remember { mutableStateOf(false) }
                var showStationList by remember { mutableStateOf(false) }
                var mapMetric by remember { mutableStateOf(MapMetric.TEMPERATURE) }
                var mapRelativeScale by remember { mutableStateOf(KlimaStore.isMapRelativeScale(this@MainActivity)) }
                var mapGradientOverlay by remember { mutableStateOf(KlimaStore.isMapGradientOverlayEnabled(this@MainActivity)) }
                var darkMapEnabled by remember { mutableStateOf(KlimaStore.isDarkMapEnabled(this@MainActivity)) }
                var showMapScaleCard by remember { mutableStateOf(false) }
                var mapViewRef by remember { mutableStateOf<MapView?>(null) }
                var mapController by remember { mutableStateOf<IMapController?>(null) }

                var availableUpdate by remember { mutableStateOf<UpdateCheckResult.UpdateAvailable?>(null) }
                var showUpdateDialog by remember { mutableStateOf(false) }
                var showUpToDateDialog by remember { mutableStateOf(false) }
                var betaHintRelease by remember { mutableStateOf<AppReleaseInfo?>(null) }
                var betaHintCurrentVersion by remember { mutableStateOf("") }
                var isCheckingUpdate by remember { mutableStateOf(false) }

                fun checkForUpdatesManually() {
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
                                    if (beta != null || !KlimaStore.isIncludePreReleases(this@MainActivity)) {
                                        betaHintCurrentVersion = res.currentVersion
                                        betaHintRelease = beta
                                        showUpToDateDialog = true
                                    } else {
                                        Toast.makeText(
                                            this@MainActivity,
                                            "App ist aktuell (v${res.currentVersion}).",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                                is UpdateCheckResult.NoReleaseYet -> {
                                    val beta = res.availablePreRelease
                                    if (beta != null) {
                                        betaHintCurrentVersion = res.currentVersion
                                        betaHintRelease = beta
                                        showUpToDateDialog = true
                                    } else {
                                        Toast.makeText(
                                            this@MainActivity,
                                            "Noch kein GitHub-Release verfügbar (v${res.currentVersion}).",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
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
                                stations = fetched
                                selectedStation = selectedStation?.let { current ->
                                    fetched.find { it.name == current.name } ?: current
                                }
                                if (manual) KlimaApi.invalidateHistoryCache()
                                KlimaStore.saveAllStations(this@MainActivity, fetched)
                                lastRefreshMs = System.currentTimeMillis()
                                SensorWidget.syncAndUpdateAll(this@MainActivity)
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

                // Silent background update check on app start; only notify when a newer release exists
                LaunchedEffect(Unit) {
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
                    editingLocation = targetLoc
                    isEditingLocation = true
                    focusMapOn(targetLoc, minZoom = 15.5, durationMs = 280L)
                }

                // Prompt to pin the widget on first open if no widget is placed on the home screen yet
                var showWidgetPinDialog by remember {
                    val launchedNormally = intent?.action == null || intent?.action == Intent.ACTION_MAIN
                    val hasPlacedWidget = getPlacedWidgetIds(this@MainActivity).isNotEmpty()
                    val alreadyPrompted = KlimaStore.hasShownWidgetPinPrompt(this@MainActivity)
                    mutableStateOf(launchedNormally && !hasPlacedWidget && !alreadyPrompted)
                }

                BackHandler(enabled = showSettings || showInfo || isEditingLocation) {
                    if (showInfo) {
                        showInfo = false
                    } else if (isEditingLocation) {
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
                LaunchedEffect(pendingIntent, intentSeq, stations, mapController) {
                    val currentIntent = pendingIntent ?: return@LaunchedEffect
                    val controller = mapController ?: return@LaunchedEffect

                    when (currentIntent.action) {
                        ACTION_OPEN_STATION -> {
                            val stationName = currentIntent.getStringExtra(EXTRA_STATION_NAME)
                            if (stationName != null && stations.isNotEmpty()) {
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
                    activeWidgetEditingLocation,
                    activeStationPool
                ) {
                    placedWidgetIds.mapIndexedNotNull { idx, wid ->
                        val isBeingEdited = isEditingLocation && editingTargetWidgetId == wid
                        val loc = if (isBeingEdited && activeWidgetEditingLocation != null) {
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
                            showMarker = !isBeingEdited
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

                val mapMetricStats = remember(stations, mapMetric) {
                    computeMapMetricStats(stations, mapMetric)
                }

                Scaffold(
                    floatingActionButton = {
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            FloatingActionButton(
                                onClick = {
                                    startEditingPin(targetWidgetId = null, returnToSettings = false)
                                },
                                containerColor = if (isEditingLocation) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    mapButtonContainer
                                },
                                contentColor = if (isEditingLocation) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    mapButtonContent
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = "Zum manuellen Standort-Pin springen und verschieben"
                                )
                            }

                            FloatingActionButton(
                                onClick = {
                                    if (hasLocationPermission()) {
                                        gpsLocation?.let { pt ->
                                            if (isEditingLocation) editingLocation = pt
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
                                containerColor = mapButtonContainer,
                                contentColor = mapButtonContent
                            ) {
                                Icon(Icons.Default.GpsFixed, contentDescription = "Meine Position")
                            }
                        }
                    }
                ) { padding ->
                    Box(modifier = Modifier.padding(padding).fillMaxSize()) {
                        OsmMapView(
                            initialCenter = initialMapCenter,
                            stations = stations,
                            mapMetric = mapMetric,
                            useRelativeScale = mapRelativeScale,
                            showGradientOverlay = mapGradientOverlay,
                            darkMapEnabled = darkMapEnabled,
                            metricStats = mapMetricStats,
                            gpsLocation = gpsLocation,
                            manualLocation = manualLocation,
                            activeManualPoint = activeManualPoint,
                            showStaticManualPin = !(isEditingLocation && editingTargetWidgetId == null),
                            widgetManualPins = widgetManualPins,
                            gpsNearestStations = gpsNearestStations,
                            manualNearestStations = manualNearestStations,
                            onMapReady = { mv ->
                                mapViewRef = mv
                                mapController = mv.controller
                            },
                            onCenterChanged = { center ->
                                if (isEditingLocation) {
                                    editingLocation = center
                                }
                            },
                            onStationClick = { s ->
                                selectedStation = s
                                showBottomSheet = true
                            },
                            onManualPinClick = {
                                startEditingPin(targetWidgetId = null, returnToSettings = false)
                            },
                            onWidgetPinClick = { wid ->
                                startEditingPin(targetWidgetId = wid, returnToSettings = false)
                            }
                        )

                        // Top-left Info button, Top-center Metric Filter chips & Top-right Settings button
                        if (!isEditingLocation) {
                            FloatingActionButton(
                                onClick = { showInfo = true },
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(16.dp)
                                    .size(48.dp),
                                containerColor = mapButtonContainer,
                                contentColor = mapButtonContent
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Info,
                                    contentDescription = "Informationen & Klimanetz"
                                )
                            }

                            // Expanding Icon Pill Bar centered between Info & Settings (auto-scrolls active item into full view)
                            val metricScrollState = rememberScrollState()
                            val uiDensity = LocalDensity.current
                            var pillLeftInRoot by remember { mutableFloatStateOf(0f) }
                            var pillWidthPx by remember { mutableIntStateOf(0) }
                            val itemScreenBounds = remember { mutableStateMapOf<MapMetric, Pair<Float, Int>>() }

                            LaunchedEffect(mapMetric) {
                                val padPx = with(uiDensity) { 4.dp.toPx() }
                                val startMs = System.currentTimeMillis()
                                // Follow the expand animation frame-by-frame so the newly expanded item stays 100% visible
                                while (System.currentTimeMillis() - startMs < 420L) {
                                    withFrameNanos { }
                                    val bounds = itemScreenBounds[mapMetric] ?: continue
                                    if (pillWidthPx <= 0) continue
                                    val visibleLeft = pillLeftInRoot + padPx
                                    val visibleRight = pillLeftInRoot + pillWidthPx - padPx
                                    val (itemLeft, itemWidth) = bounds
                                    val itemRight = itemLeft + itemWidth
                                    val delta = when {
                                        itemRight > visibleRight -> itemRight - visibleRight
                                        itemLeft < visibleLeft -> itemLeft - visibleLeft
                                        else -> 0f
                                    }
                                    if (kotlin.math.abs(delta) > 0.5f) {
                                        val step = if (kotlin.math.abs(delta) < 3f) delta else delta * 0.45f
                                        val next = (metricScrollState.value + step)
                                            .roundToInt()
                                            .coerceIn(0, metricScrollState.maxValue)
                                        if (next != metricScrollState.value) {
                                            metricScrollState.scrollTo(next)
                                        }
                                    }
                                }
                                // Final exact scroll once expand animation has settled
                                val finalBounds = itemScreenBounds[mapMetric]
                                if (finalBounds != null && pillWidthPx > 0) {
                                    val visibleLeft = pillLeftInRoot + padPx
                                    val visibleRight = pillLeftInRoot + pillWidthPx - padPx
                                    val (itemLeft, itemWidth) = finalBounds
                                    val itemRight = itemLeft + itemWidth
                                    val delta = when {
                                        itemRight > visibleRight -> itemRight - visibleRight
                                        itemLeft < visibleLeft -> itemLeft - visibleLeft
                                        else -> 0f
                                    }
                                    if (kotlin.math.abs(delta) > 0.5f) {
                                        val target = (metricScrollState.value + delta)
                                            .roundToInt()
                                            .coerceIn(0, metricScrollState.maxValue)
                                        if (target != metricScrollState.value) {
                                            metricScrollState.animateScrollTo(target)
                                        }
                                    }
                                }
                            }

                            Surface(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(start = 70.dp, end = 70.dp, top = 16.dp)
                                    .height(48.dp)
                                    .onGloballyPositioned { coords ->
                                        pillLeftInRoot = coords.positionInRoot().x
                                        pillWidthPx = coords.size.width
                                    },
                                shape = RoundedCornerShape(24.dp),
                                color = mapButtonContainer.copy(alpha = 0.96f),
                                tonalElevation = 4.dp,
                                shadowElevation = 4.dp
                            ) {
                                Row(
                                    modifier = Modifier
                                        .horizontalScroll(metricScrollState)
                                        .padding(horizontal = 4.dp, vertical = 4.dp)
                                        .animateContentSize(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    MapMetric.entries.forEach { metric ->
                                        val selected = mapMetric == metric
                                        val itemBg by animateColorAsState(
                                            targetValue = if (selected) {
                                                MaterialTheme.colorScheme.primaryContainer
                                            } else {
                                                Color.Transparent
                                            },
                                            label = "metricBg"
                                        )
                                        val itemFg by animateColorAsState(
                                            targetValue = if (selected) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                mapButtonContent.copy(alpha = 0.78f)
                                            },
                                            label = "metricFg"
                                        )
                                        Surface(
                                            onClick = { mapMetric = metric },
                                            shape = RoundedCornerShape(20.dp),
                                            color = itemBg,
                                            modifier = Modifier
                                                .height(40.dp)
                                                .widthIn(min = 30.dp)
                                                .onGloballyPositioned { coords ->
                                                    itemScreenBounds[metric] = coords.positionInRoot().x to coords.size.width
                                                }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(
                                                    horizontal = if (selected) 10.dp else 6.dp
                                                ),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center
                                            ) {
                                                Icon(
                                                    imageVector = metric.icon,
                                                    contentDescription = metric.label,
                                                    tint = itemFg,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                AnimatedVisibility(
                                                    visible = selected,
                                                    enter = fadeIn() + expandHorizontally(),
                                                    exit = fadeOut() + shrinkHorizontally()
                                                ) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Spacer(Modifier.width(4.dp))
                                                        Text(
                                                            text = metric.shortLabel,
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = FontWeight.Bold,
                                                            color = itemFg,
                                                            maxLines = 1,
                                                            softWrap = false
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(16.dp),
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                FloatingActionButton(
                                    onClick = {
                                        settingsTargetWidgetId = null
                                        settingsOpenSeq++
                                        widgetPinsVersion++
                                        showSettings = true
                                    },
                                    modifier = Modifier.size(48.dp),
                                    containerColor = mapButtonContainer,
                                    contentColor = mapButtonContent
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Settings,
                                        contentDescription = "Einstellungen"
                                    )
                                }

                                FloatingActionButton(
                                    onClick = { showMapScaleCard = !showMapScaleCard },
                                    modifier = Modifier.size(48.dp),
                                    containerColor = if (showMapScaleCard) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        mapButtonContainer
                                    },
                                    contentColor = if (showMapScaleCard) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        mapButtonContent
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Layers,
                                        contentDescription = "Farbskala & Verlauf-Overlay"
                                    )
                                }
                            }

                            // Collapsible color scale legend + quick toggles (Fest/Relativ & Verlauf-Overlay)
                            AnimatedVisibility(
                                visible = showMapScaleCard,
                                enter = fadeIn() + expandHorizontally(expandFrom = Alignment.End),
                                exit = fadeOut() + shrinkHorizontally(shrinkTowards = Alignment.End),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(start = 16.dp, end = 70.dp, top = 74.dp)
                                    .widthIn(max = 420.dp)
                                    .fillMaxWidth()
                            ) {
                                MapColorScaleCard(
                                    mapMetric = mapMetric,
                                    useRelativeScale = mapRelativeScale,
                                    showGradientOverlay = mapGradientOverlay,
                                    stats = mapMetricStats,
                                    containerColor = mapButtonContainer,
                                    contentColor = mapButtonContent,
                                    onToggleRelativeScale = { rel ->
                                        mapRelativeScale = rel
                                        KlimaStore.setMapRelativeScale(this@MainActivity, rel)
                                    },
                                    onToggleGradientOverlay = { enabled ->
                                        mapGradientOverlay = enabled
                                        KlimaStore.setMapGradientOverlayEnabled(this@MainActivity, enabled)
                                    }
                                )
                            }

                            // Bottom-left Station List & Search FAB
                            FloatingActionButton(
                                onClick = { showStationList = true },
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(16.dp),
                                containerColor = mapButtonContainer,
                                contentColor = mapButtonContent
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.FormatListBulleted,
                                    contentDescription = "Stationsliste & Suche"
                                )
                            }
                        }

                        // Bottom-center: compact refresh/status pill + OpenStreetMap attribution (ODbL)
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            if (!isEditingLocation) {
                                val standLabel = remember(lastRefreshMs) {
                                    if (lastRefreshMs > 0L) {
                                        "Stand ${SimpleDateFormat("HH:mm", Locale.GERMANY).format(Date(lastRefreshMs))}"
                                    } else {
                                        "Aktualisieren"
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = mapButtonContainer.copy(alpha = 0.88f),
                                    tonalElevation = 2.dp,
                                    shadowElevation = 2.dp
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .clickable { refreshStations(manual = true) }
                                            .padding(horizontal = 9.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (isRefreshingStations) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(11.dp),
                                                strokeWidth = 1.6.dp,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Default.Refresh,
                                                contentDescription = "Daten aktualisieren",
                                                tint = mapButtonContent.copy(alpha = 0.78f),
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                        Text(
                                            text = if (isRefreshingStations) "Aktualisiere …" else standLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = mapButtonContent.copy(alpha = 0.85f),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.72f))
                                    .clickable {
                                        runCatching {
                                            startActivity(
                                                Intent(
                                                    Intent.ACTION_VIEW,
                                                    "https://www.openstreetmap.org/copyright".toUri()
                                                )
                                            )
                                        }
                                    }
                                    .padding(horizontal = 6.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = "© OpenStreetMap",
                                    fontSize = 9.sp,
                                    lineHeight = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                                    maxLines = 1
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

                            Card(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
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
                                                    "Standort für Widget #$editingWidgetNum"
                                                } else {
                                                    "Manuellen Standort verschieben"
                                                },
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = if (editingWidgetNum != null) {
                                                    "Karte bewegen, um den eigenen Pin für dieses Widget zu setzen"
                                                } else {
                                                    "Karte bewegen, um den globalen manuellen Pin zu platzieren"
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
                                                    editingLocation = manualLocation
                                                    focusMapOn(manualLocation, minZoom = 15.5, durationMs = 240L)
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
                                                        editingLocation = loc
                                                        focusMapOn(loc, minZoom = 15.5, durationMs = 240L)
                                                    },
                                                    label = {
                                                        Text(if (hasOwn) "Widget #${idx + 1} •" else "Widget #${idx + 1}")
                                                    }
                                                )
                                            }
                                        }
                                    }

                                    if (editingTargetWidgetId != null && editingWidgetHasCustom) {
                                        OutlinedButton(
                                            onClick = {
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
                                            modifier = Modifier.fillMaxWidth(),
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                contentColor = MaterialTheme.colorScheme.error
                                            ),
                                            border = BorderStroke(
                                                1.dp,
                                                MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                                            )
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.DeleteOutline,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text("Widget-Standort entfernen (Standard)")
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        TextButton(
                                            onClick = {
                                                val wid = editingTargetWidgetId
                                                editingLocation = manualLocation
                                                isEditingLocation = false
                                                if (returnToSettingsAfterEdit) {
                                                    settingsTargetWidgetId = wid
                                                    showSettings = true
                                                    returnToSettingsAfterEdit = false
                                                }
                                            }
                                        ) {
                                            Text("Abbrechen")
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        Button(
                                            onClick = {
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

                if (showSettings) {
                    SettingsScreen(
                        initialWidgetId = settingsTargetWidgetId,
                        settingsOpenSeq = settingsOpenSeq,
                        locationRefreshKey = widgetPinsVersion,
                        isCheckingUpdate = isCheckingUpdate,
                        hasAvailableUpdate = availableUpdate != null,
                        onBack = { showSettings = false },
                        onCheckForUpdate = { checkForUpdatesManually() },
                        onOpenInfo = { showInfo = true },
                        onStationCountChanged = { count -> nearestStationCount = count },
                        onPickManualLocationOnMap = { wid ->
                            startEditingPin(targetWidgetId = wid, returnToSettings = true)
                        },
                        onWidgetPinsChanged = { widgetPinsVersion++ },
                        onMapVisualSettingsChanged = {
                            mapRelativeScale = KlimaStore.isMapRelativeScale(this@MainActivity)
                            mapGradientOverlay = KlimaStore.isMapGradientOverlayEnabled(this@MainActivity)
                            darkMapEnabled = KlimaStore.isDarkMapEnabled(this@MainActivity)
                        }
                    )
                }

                if (showInfo) {
                    InfoScreen(
                        isCheckingUpdate = isCheckingUpdate,
                        onCheckForUpdate = { checkForUpdatesManually() },
                        onBack = { showInfo = false }
                    )
                }

                if (showStationList) {
                    val listSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                    ModalBottomSheet(
                        onDismissRequest = { showStationList = false },
                        sheetState = listSheetState
                    ) {
                        StationListSheet(
                            stations = stations,
                            referenceLocation = gpsLocation ?: manualLocation,
                            trends = stationTrends,
                            onSelectStation = { station ->
                                showStationList = false
                                mapController?.stopAnimation(false)
                                mapController?.animateTo(GeoPoint(station.lat, station.lon), 15.5, 260L)
                                selectedStation = station
                                showBottomSheet = true
                            }
                        )
                    }
                }

                if (showBottomSheet && selectedStation != null) {
                    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
                    ModalBottomSheet(
                        onDismissRequest = { showBottomSheet = false },
                        sheetState = sheetState
                    ) {
                        StationDetails(
                            station = selectedStation!!,
                            allStations = stations,
                            stationTrends = stationTrends,
                            referenceLocation = gpsLocation ?: manualLocation,
                            onPinnedChanged = { stationName, pinned ->
                                stations = stations.map {
                                    if (it.name == stationName) it.copy(isPinned = pinned) else it
                                }
                                selectedStation = selectedStation?.let {
                                    if (it.name == stationName) it.copy(isPinned = pinned) else it
                                }
                                scope.launch {
                                    SensorWidget.syncAndUpdateAll(this@MainActivity)
                                }
                            }
                        )
                    }
                }

                if (showWidgetPinDialog) {
                    AlertDialog(
                        onDismissRequest = {
                            KlimaStore.setHasShownWidgetPinPrompt(this@MainActivity, true)
                            showWidgetPinDialog = false
                        },
                        icon = {
                            Icon(
                                imageVector = Icons.Default.Widgets,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        title = { Text("Klima-Widget hinzufügen?") },
                        text = {
                            Text(
                                "Du hast das Klima-Aachen-Widget noch nicht auf deinem Startbildschirm. " +
                                    "Möchtest du es jetzt direkt hinzufügen, um Temperaturen, Wind und den Mittelwert immer im Blick zu haben?"
                            )
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    KlimaStore.setHasShownWidgetPinPrompt(this@MainActivity, true)
                                    showWidgetPinDialog = false
                                    val ok = requestPinKlimaWidget(this@MainActivity)
                                    if (!ok) {
                                        Toast.makeText(
                                            this@MainActivity,
                                            "Bitte lange auf den Startbildschirm tippen und „Klima Aachen“ aus den Widgets wählen.",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                }
                            ) {
                                Text("Widget hinzufügen")
                            }
                        },
                        dismissButton = {
                            TextButton(
                                onClick = {
                                    KlimaStore.setHasShownWidgetPinPrompt(this@MainActivity, true)
                                    showWidgetPinDialog = false
                                }
                            ) {
                                Text("Später")
                            }
                        }
                    )
                }

                val pendingUpdate = availableUpdate
                if (showUpdateDialog && pendingUpdate != null) {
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

                if (showUpToDateDialog) {
                    val pendingBetaHint = betaHintRelease
                    AlertDialog(
                        onDismissRequest = {
                            showUpToDateDialog = false
                            betaHintRelease = null
                        },
                        icon = {
                            Icon(
                                imageVector = Icons.Default.SystemUpdate,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        title = { Text("App ist aktuell") },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Du nutzt bereits die neueste stabile Version (v$betaHintCurrentVersion).",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = if (pendingBetaHint != null) {
                                            "Hinweis: Es ist eine neuere Vorabversion (v${pendingBetaHint.versionName}) zum Testen verfügbar. " +
                                                "Vorabversionen kannst du auch dauerhaft unter Informationen → App-Updates aktivieren."
                                        } else {
                                            "Tipp: Vorabversionen (Beta) zum Testen neuer Funktionen lassen sich unter Informationen → App-Updates aktivieren."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        },
                        confirmButton = {
                            if (pendingBetaHint != null) {
                                Button(
                                    onClick = {
                                        showUpToDateDialog = false
                                        betaHintRelease = null
                                        availableUpdate = UpdateCheckResult.UpdateAvailable(
                                            currentVersion = betaHintCurrentVersion,
                                            release = pendingBetaHint
                                        )
                                        showUpdateDialog = true
                                    }
                                ) {
                                    Text("Vorabversion ansehen")
                                }
                            } else if (!showInfo) {
                                Button(
                                    onClick = {
                                        showUpToDateDialog = false
                                        showInfo = true
                                    }
                                ) {
                                    Text("Informationen öffnen")
                                }
                            } else {
                                Button(onClick = { showUpToDateDialog = false }) {
                                    Text("OK")
                                }
                            }
                        },
                        dismissButton = if (pendingBetaHint != null || !showInfo) {
                            {
                                TextButton(
                                    onClick = {
                                        showUpToDateDialog = false
                                        betaHintRelease = null
                                    }
                                ) {
                                    Text("Schließen")
                                }
                            }
                        } else null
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
        darkTheme -> darkColorScheme()
        else -> lightColorScheme()
    }
    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}

private const val GPS_DOT_COLOR = 0xFF1E88E5.toInt()
private const val MANUAL_PIN_COLOR = 0xFFD32F2F.toInt()
private const val WIDGET_PIN_COLOR = 0xFF5E35B1.toInt()

private fun formatMapValue(value: Double, minDecimals: Int = 0, suffix: String = ""): String {
    val clean = if (value == 0.0) 0.0 else value
    val pattern = if (minDecimals > 0) "0." + "0".repeat(minDecimals) + "###" else "0.####"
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
    SOLAR("Sonne", "Sonne", "W/m²", "", 0, 20.0, false, Icons.Default.WbSunny);

    fun extractValue(s: Sensor): Double? = when (this) {
        TEMPERATURE -> s.temperature
        WIND -> s.windSpeed
        GUST -> listOfNotNull(s.gust, s.windGust3s).maxOrNull()
        HUMIDITY -> s.humidity
        SOLAR -> s.solarRadiation
    }
}

private data class FixedScaleBand(
    val upperExclusive: Double?,
    val color: Int
)

private data class MapMetricStats(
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

private fun fixedColorForMetric(metric: MapMetric, value: Double?): Int {
    if (value == null) return 0xFF78909C.toInt()
    val bands = fixedScaleBands(metric)
    for (band in bands) {
        if (band.upperExclusive == null || value < band.upperExclusive) {
            return band.color
        }
    }
    return bands.last().color
}

private fun relativeColorForMetric(metric: MapMetric, value: Double?, stats: MapMetricStats?): Int {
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

@Composable
private fun MapColorScaleCard(
    mapMetric: MapMetric,
    useRelativeScale: Boolean,
    showGradientOverlay: Boolean,
    stats: MapMetricStats?,
    containerColor: Color,
    contentColor: Color,
    onToggleRelativeScale: (Boolean) -> Unit,
    onToggleGradientOverlay: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = containerColor.copy(alpha = 0.94f),
        tonalElevation = 4.dp,
        shadowElevation = 4.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f))
                        .padding(3.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val fixedSelected = !useRelativeScale
                        Box(
                            modifier = Modifier
                                .height(30.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(
                                    if (fixedSelected) MaterialTheme.colorScheme.primaryContainer
                                    else Color.Transparent
                                )
                                .clickable { if (!fixedSelected) onToggleRelativeScale(false) }
                                .padding(horizontal = 11.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Fest",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (fixedSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (fixedSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    contentColor.copy(alpha = 0.76f)
                                },
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Box(
                            modifier = Modifier
                                .height(30.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(
                                    if (useRelativeScale) MaterialTheme.colorScheme.primaryContainer
                                    else Color.Transparent
                                )
                                .clickable { if (!useRelativeScale) onToggleRelativeScale(true) }
                                .padding(horizontal = 11.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Relativ",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (useRelativeScale) FontWeight.Bold else FontWeight.Medium,
                                color = if (useRelativeScale) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    contentColor.copy(alpha = 0.76f)
                                },
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                Spacer(Modifier.width(6.dp))

                Row(
                    modifier = Modifier
                        .height(30.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(
                            if (showGradientOverlay) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
                            }
                        )
                        .clickable { onToggleGradientOverlay(!showGradientOverlay) }
                        .padding(horizontal = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Layers,
                        contentDescription = "Farbverlauf-Overlay umschalten",
                        tint = if (showGradientOverlay) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            contentColor.copy(alpha = 0.76f)
                        },
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Verlauf",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (showGradientOverlay) FontWeight.Bold else FontWeight.Medium,
                        color = if (showGradientOverlay) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            contentColor.copy(alpha = 0.76f)
                        },
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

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

@Composable
private fun OsmMapView(
    initialCenter: GeoPoint,
    stations: List<Sensor>,
    mapMetric: MapMetric,
    useRelativeScale: Boolean,
    showGradientOverlay: Boolean,
    darkMapEnabled: Boolean,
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
    onManualPinClick: () -> Unit,
    onWidgetPinClick: (Int) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val isDarkMap = darkMapEnabled
    val latestOnCenterChanged by rememberUpdatedState(onCenterChanged)
    val latestOnStationClick by rememberUpdatedState(onStationClick)
    val latestOnManualPinClick by rememberUpdatedState(onManualPinClick)
    val latestOnWidgetPinClick by rememberUpdatedState(onWidgetPinClick)

    val gradientOverlay = remember { RelativeGradientOverlay() }
    val linesLayer = remember { FolderOverlay() }
    val stationsLayer = remember { FolderOverlay() }
    val locationsLayer = remember { FolderOverlay() }
    val doubleTapDragZoomOverlay = remember { DoubleTapDragZoomOverlay(context) }

    val density = context.resources.displayMetrics.density
    val blueGpsDotDrawable = remember(density) {
        BitmapDrawable(context.resources, createBlueGpsDotBitmap(density))
    }
    val redPinDrawable = remember(density) {
        createManualPinDrawable(context, density)
    }

    val mapView = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            isTilesScaledToDpi = true
            isHorizontalMapRepetitionEnabled = false
            isVerticalMapRepetitionEnabled = false
            tileProvider.tileCache.protectedTileComputers.add(MapTileAreaBorderComputer(2))
            tileProvider.tileCache.protectedTileComputers.add(MapTileAreaZoomComputer(1))
            tileProvider.tileCache.protectedTileComputers.add(MapTileAreaZoomComputer(-2))
            tileProvider.tileCache.setAutoEnsureCapacity(true)
            tileProvider.tileCache.setStressedMemory(false)
            overlayManager.tilesOverlay = SmoothTilesOverlay(tileProvider, context).apply {
                setDarkMode(isDarkMap)
            }
            setMultiTouchControls(true)
            controller.setZoom(14.0)
            controller.setCenter(initialCenter)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            overlays.add(gradientOverlay)
            overlays.add(linesLayer)
            overlays.add(stationsLayer)
            overlays.add(locationsLayer)
            overlays.add(doubleTapDragZoomOverlay)
            onMapReady(this)
        }
    }

    LaunchedEffect(isDarkMap) {
        (mapView.overlayManager.tilesOverlay as? SmoothTilesOverlay)?.setDarkMode(isDarkMap)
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

    // Layer 2: Station markers (colored by fixed or relative scale & labeled by active MapMetric; stale sensors muted)
    LaunchedEffect(stations, mapMetric, useRelativeScale, metricStats) {
        stationsLayer.items.clear()
        val nowMs = System.currentTimeMillis()

        stations.forEach { s ->
            val marker = Marker(mapView)
            marker.position = GeoPoint(s.lat, s.lon)
            marker.title = s.name
            marker.infoWindow = null
            val stale = s.isStale(nowMs)

            val rawValue = mapMetric.extractValue(s)
            val color = if (useRelativeScale) {
                relativeColorForMetric(mapMetric, rawValue, metricStats)
            } else {
                fixedColorForMetric(mapMetric, rawValue)
            }
            val text = rawValue?.let {
                formatMapValue(it, minDecimals = mapMetric.minDecimals, suffix = mapMetric.markerSuffix)
            } ?: "–"

            val finalBgColor = if (stale) android.graphics.Color.parseColor("#8D99A6") else color
            val radius = 44f
            val maxTextWidth = (radius - 10f) * 2f
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = when {
                    text.length <= 2 -> 32f
                    text.length == 3 -> 28f
                    text.length == 4 -> 25f
                    else -> 22f
                }
                this.color = android.graphics.Color.WHITE
                textAlign = Paint.Align.CENTER
                typeface = Typeface.DEFAULT_BOLD
            }
            val measuredWidth = paint.measureText(text)
            if (measuredWidth > maxTextWidth && measuredWidth > 0f) {
                paint.textSize = (paint.textSize * (maxTextWidth / measuredWidth)).coerceAtLeast(14f)
            }
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = finalBgColor
                alpha = if (stale) 195 else 255
            }
            val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = if (s.isPinned) {
                    android.graphics.Color.parseColor("#E91E63")
                } else {
                    android.graphics.Color.WHITE
                }
                style = Paint.Style.STROKE
                strokeWidth = if (s.isPinned) 8f else 4f
            }

            val textBounds = Rect()
            paint.getTextBounds(text, 0, text.length, textBounds)

            val showWindArrow = (mapMetric == MapMetric.WIND || mapMetric == MapMetric.GUST) && s.windDirDeg != null
            val arrowPad = if (showWindArrow) 16f else 0f
            val center = radius + arrowPad
            val size = (center * 2f).toInt()
            val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)

            // Wind direction pointer showing where the wind is blowing TO (meteorological windDirDeg + 180°)
            if (showWindArrow) {
                val blowingDeg = ((s.windDirDeg!! + 180.0) % 360.0).toFloat()
                canvas.save()
                canvas.rotate(blowingDeg, center, center)
                val arrowPath = Path().apply {
                    moveTo(center, center - radius - 13f)
                    lineTo(center - 10f, center - radius + 3f)
                    lineTo(center + 10f, center - radius + 3f)
                    close()
                }
                val arrowFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.color = finalBgColor
                    alpha = if (stale) 195 else 255
                    style = Paint.Style.FILL
                }
                val arrowStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.color = android.graphics.Color.WHITE
                    style = Paint.Style.STROKE
                    strokeWidth = 3f
                    strokeJoin = Paint.Join.ROUND
                }
                canvas.drawPath(arrowPath, arrowFillPaint)
                canvas.drawPath(arrowPath, arrowStrokePaint)
                canvas.restore()
            }

            canvas.drawCircle(center, center, radius - 4f, bgPaint)
            canvas.drawCircle(center, center, radius - 4f, outlinePaint)

            val yOffset = textBounds.height() / 2f - textBounds.bottom
            canvas.drawText(text, center, center + yOffset, paint)

            marker.icon = BitmapDrawable(context.resources, bitmap)
            marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            marker.setOnMarkerClickListener { _, _ ->
                latestOnStationClick(s)
                true
            }
            stationsLayer.add(marker)
        }
        mapView.invalidate()
    }

    // Layer 1 (polylines) & Layer 3 (GPS blue dot + manual red pin + per-widget pins)
    LaunchedEffect(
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

        fun addConnectionLines(origin: GeoPoint, targetStations: List<Sensor>, color: Int) {
            targetStations.forEach { station ->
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

        // Static widget pins (violet), GPS (blue), red manual pin (red), and active editing widget pin on top
        widgetManualPins.filter { it.showMarker }.forEach { wPin ->
            addConnectionLines(wPin.location, wPin.nearestStations, wPin.color)
        }

        if (gpsLocation != null) {
            addConnectionLines(gpsLocation, gpsNearestStations, GPS_DOT_COLOR)
        }

        addConnectionLines(activeManualPoint, manualNearestStations, MANUAL_PIN_COLOR)

        widgetManualPins.filter { !it.showMarker }.forEach { wPin ->
            addConnectionLines(wPin.location, wPin.nearestStations, wPin.color)
        }

        locationsLayer.items.clear()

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

        if (showStaticManualPin) {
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

private enum class ChartMetric(
    val label: String,
    val unit: String,
    val decimals: Int,
    val extractor: (HistoryEntry) -> Double?
) {
    TEMPERATURE("Temperatur", "°C", 1, { it.temperature }),
    HUMIDITY("Feuchtigkeit", "%", 0, { it.humidity }),
    WIND("Wind", "m/s", 1, { it.windSpeed }),
    PRESSURE("Luftdruck", "hPa", 0, { it.pressure }),
    SOLAR("Sonne", "W/m²", 0, { it.solarRadiation })
}

private fun formatIsoTimestampLocal(iso: String): String? {
    if (iso.isBlank()) return null
    val patterns = listOf(
        "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
        "yyyy-MM-dd'T'HH:mm:ss'Z'"
    )
    for (p in patterns) {
        try {
            val parser = SimpleDateFormat(p, Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            val date = parser.parse(iso) ?: continue
            return SimpleDateFormat("dd.MM., HH:mm 'Uhr'", Locale.GERMANY).format(date)
        } catch (_: Exception) {
            // Try next pattern
        }
    }
    return null
}

private fun formatNum(value: Double?, decimals: Int = 1): String =
    value?.let { String.format(Locale.GERMANY, "%.${decimals}f", it) } ?: "–"

private fun composeTempColor(temp: Double?): Color {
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

private enum class StationSortMode(val label: String) {
    DISTANCE("Entfernung"),
    COLDEST("Kühlste"),
    WARMEST("Wärmste"),
    WINDIEST("Windigste"),
    SUNNIEST("Sonnigste")
}

@Composable
private fun StationListSheet(
    stations: List<Sensor>,
    referenceLocation: GeoPoint,
    trends: Map<String, Int>,
    onSelectStation: (Sensor) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var sortMode by remember { mutableStateOf(StationSortMode.DISTANCE) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val nowMs = remember { System.currentTimeMillis() }

    LaunchedEffect(sortMode, query) {
        listState.scrollToItem(0)
    }

    val freshStations = remember(stations, nowMs) {
        stations.filter { !it.isStale(nowMs) }.ifEmpty { stations }
    }
    val cityAvgTemp = remember(freshStations) {
        freshStations.mapNotNull { it.temperature }.takeIf { it.isNotEmpty() }?.average()
    }
    val coldestStation = remember(freshStations) {
        freshStations.filter { it.temperature != null }.minByOrNull { it.temperature!! }
    }
    val warmestStation = remember(freshStations) {
        freshStations.filter { it.temperature != null }.maxByOrNull { it.temperature!! }
    }
    val windiestStation = remember(freshStations) {
        freshStations.filter { it.windSpeed != null }.maxByOrNull { it.windSpeed!! }
    }

    val filteredSorted = remember(stations, query, sortMode, referenceLocation) {
        val q = query.trim().lowercase(Locale.GERMANY)
        val withDist = stations.map { s ->
            s.copy(distanceKm = KlimaApi.distanceKm(referenceLocation.latitude, referenceLocation.longitude, s.lat, s.lon))
        }.filter { q.isEmpty() || it.name.lowercase(Locale.GERMANY).contains(q) }

        when (sortMode) {
            StationSortMode.DISTANCE -> withDist.sortedBy { it.distanceKm }
            StationSortMode.COLDEST -> withDist.sortedBy { it.temperature ?: Double.POSITIVE_INFINITY }
            StationSortMode.WARMEST -> withDist.sortedByDescending { it.temperature ?: Double.NEGATIVE_INFINITY }
            StationSortMode.WINDIEST -> withDist.sortedByDescending { it.windSpeed ?: Double.NEGATIVE_INFINITY }
            StationSortMode.SUNNIEST -> withDist.sortedByDescending { it.solarRadiation ?: Double.NEGATIVE_INFINITY }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.88f)
            .navigationBarsPadding()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Klimastationen (${stations.size})",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            if (cityAvgTemp != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = "Ø Aachen ${formatNum(cityAvgTemp, 1)} °C",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Quick Extreme Cards (Coldest, Warmest, Windiest in Aachen)
        if (coldestStation != null || warmestStation != null || windiestStation != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                coldestStation?.let { s ->
                    ExtremeQuickCard(
                        label = "Kühlste",
                        value = "${formatNum(s.temperature, 1)} °C",
                        stationName = s.name,
                        accent = Color(0xFF1E88E5),
                        onClick = { onSelectStation(s) },
                        modifier = Modifier.weight(1f)
                    )
                }
                warmestStation?.let { s ->
                    ExtremeQuickCard(
                        label = "Wärmste",
                        value = "${formatNum(s.temperature, 1)} °C",
                        stationName = s.name,
                        accent = Color(0xFFE53935),
                        onClick = { onSelectStation(s) },
                        modifier = Modifier.weight(1f)
                    )
                }
                windiestStation?.let { s ->
                    ExtremeQuickCard(
                        label = "Windigste",
                        value = "${formatNum(s.windSpeed, 1)} m/s",
                        stationName = s.name,
                        accent = Color(0xFF00897B),
                        onClick = { onSelectStation(s) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Station suchen …") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = if (query.isNotEmpty()) {
                {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Default.Close, contentDescription = "Suche leeren")
                    }
                }
            } else null,
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            StationSortMode.entries.forEach { mode ->
                FilterChip(
                    selected = sortMode == mode,
                    onClick = {
                        if (sortMode == mode) {
                            scope.launch { listState.animateScrollToItem(0) }
                        } else {
                            sortMode = mode
                        }
                    },
                    label = { Text(mode.label) }
                )
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(bottom = 20.dp)
        ) {
            items(filteredSorted, key = { it.name }) { s ->
                val stale = s.isStale(nowMs)
                val trend = trends[s.name]
                Surface(
                    onClick = { onSelectStation(s) },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(if (stale) Color.Gray else composeTempColor(s.temperature))
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = s.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (s.isPinned) {
                                    Spacer(Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.Filled.PushPin,
                                        contentDescription = "Gepinnt",
                                        tint = Color(0xFFE91E63),
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                if (stale) {
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "veraltet",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                            val sub = listOfNotNull(
                                "${formatNum(s.distanceKm, 1)} km",
                                s.humidity?.let { "${formatNum(it, 0)}%" },
                                s.windSpeed?.let { "${formatNum(it, 1)} m/s" },
                                s.solarRadiation?.let { "${formatNum(it, 0)} W/m²" }
                            ).joinToString(" · ")
                            Text(
                                text = sub,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        val arrow = if (!stale && trend != null) " ${trendArrow(trend)}" else ""
                        Text(
                            text = "${formatNum(s.temperature, 1)}°$arrow",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (stale) MaterialTheme.colorScheme.onSurfaceVariant else composeTempColor(s.temperature)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExtremeQuickCard(
    label: String,
    value: String,
    stationName: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1
            )
            Text(
                text = stationName,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StationDetails(
    station: Sensor,
    allStations: List<Sensor>,
    stationTrends: Map<String, Int>,
    referenceLocation: GeoPoint,
    onPinnedChanged: (String, Boolean) -> Unit
) {
    val context = LocalContext.current
    var history24h by remember(station.name) { mutableStateOf<List<HistoryEntry>>(emptyList()) }
    var history30d by remember(station.name) { mutableStateOf<List<HistoryEntry>>(emptyList()) }
    var isLoadingHistory by remember(station.name) { mutableStateOf(true) }
    var pinned by remember(station.name) { mutableStateOf(KlimaStore.pinnedStations(context).contains(station.name)) }
    var show30Days by remember(station.name) { mutableStateOf(false) }
    var selectedMetric by remember(station.name) { mutableStateOf(ChartMetric.TEMPERATURE) }

    // Multi-station comparison state (supports stations + "Ø Stadt Aachen"; cached per key)
    var compareTargets by remember(station.name) { mutableStateOf<List<CompareTarget>>(emptyList()) }
    var showCompareDialog by remember(station.name) { mutableStateOf(false) }
    val compareHistories24h = remember(station.name) { mutableStateMapOf<String, List<HistoryEntry>>() }
    val compareHistories30d = remember(station.name) { mutableStateMapOf<String, List<HistoryEntry>>() }
    val loadingCompareKeys = remember(station.name) { mutableStateMapOf<String, Boolean>() }

    val distanceKm = remember(station, referenceLocation) {
        KlimaApi.distanceKm(referenceLocation.latitude, referenceLocation.longitude, station.lat, station.lon)
    }

    val isStale = remember(station) { station.isStale() }
    val stationTrend = stationTrends[station.name]
    val feelsLikeTemp = remember(station.temperature, station.humidity, station.windSpeed) {
        calculateFeelsLikeC(station.temperature, station.humidity, station.windSpeed)
    }
    val dewPointTemp = remember(station.temperature, station.humidity) {
        calculateDewPointC(station.temperature, station.humidity)
    }

    // City average temperature + coldest/warmest across fresh Aachen stations
    val freshStations = remember(allStations) {
        val now = System.currentTimeMillis()
        allStations.filter { !it.isStale(now) }.ifEmpty { allStations }
    }
    val cityAvgTemp = remember(freshStations) {
        freshStations.mapNotNull { it.temperature }.takeIf { it.isNotEmpty() }?.average()
    }
    val coldestOtherStation = remember(freshStations, station.name) {
        freshStations.filter { it.name != station.name && it.temperature != null }
            .minByOrNull { it.temperature!! }
    }
    val warmestOtherStation = remember(freshStations, station.name) {
        freshStations.filter { it.name != station.name && it.temperature != null }
            .maxByOrNull { it.temperature!! }
    }
    val cityDelta = if (station.temperature != null && cityAvgTemp != null) {
        station.temperature - cityAvgTemp
    } else null

    val compareCandidates = remember(allStations, station.name) {
        allStations.filter { it.name != station.name }
            .sortedWith(compareByDescending<Sensor> { it.isPinned }.thenBy { it.name })
    }

    LaunchedEffect(station.name) {
        isLoadingHistory = true
        history24h = try { KlimaApi.getHistory(station.name) } catch (_: Exception) { emptyList() }
        history30d = try { KlimaApi.getHistory30Days(station.name) } catch (_: Exception) { emptyList() }
        isLoadingHistory = false
    }

    LaunchedEffect(compareTargets) {
        compareTargets.forEach { target ->
            val key = target.key
            if (key !in compareHistories24h && loadingCompareKeys[key] != true) {
                launch {
                    loadingCompareKeys[key] = true
                    try {
                        compareHistories24h[key] = try { KlimaApi.getHistory(key) } catch (_: Exception) { emptyList() }
                        compareHistories30d[key] = try { KlimaApi.getHistory30Days(key) } catch (_: Exception) { emptyList() }
                    } finally {
                        loadingCompareKeys.remove(key)
                    }
                }
            }
        }
    }

    val helixTime = remember(station.observedAtHelix) { formatIsoTimestampLocal(station.observedAtHelix) }
    val windTime = remember(station.observedAtWind) { formatIsoTimestampLocal(station.observedAtWind) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header with station name, distance, coordinates & pin toggle
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = station.name,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${formatNum(distanceKm, 1)} km entfernt · ${formatNum(station.lat, 4)}° N, ${formatNum(station.lon, 4)}° O",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            FilledTonalIconToggleButton(
                checked = pinned,
                onCheckedChange = { newState ->
                    KlimaStore.setPinned(context, station.name, newState)
                    pinned = newState
                    onPinnedChanged(station.name, newState)
                }
            ) {
                Icon(
                    imageVector = if (pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                    contentDescription = if (pinned) "Pin entfernen" else "Station anpinnen",
                    tint = if (pinned) Color(0xFFE91E63) else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Stale sensor warning banner (> 2h old)
        if (isStale) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.errorContainer
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Messwert älter als 2 Stunden – Sensor liefert möglicherweise aktuell keine neuen Daten.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }

        // Hero Temperature & Atmosphere Card
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            ),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Temperatur",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${formatNum(station.temperature, 1)} °C",
                                style = MaterialTheme.typography.headlineLarge,
                                fontWeight = FontWeight.Bold,
                                color = composeTempColor(station.temperature)
                            )
                            if (stationTrend != null && !isStale) {
                                Spacer(Modifier.width(8.dp))
                                val trendText = when {
                                    stationTrend > 0 -> "↗ steigend"
                                    stationTrend < 0 -> "↘ fallend"
                                    else -> "→ stabil"
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f)
                                ) {
                                    Text(
                                        text = trendText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Min: ${formatNum(station.tempMin, 1)} °C",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "Max: ${formatNum(station.tempMax, 1)} °C",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                // Urban Heat Island / Aachen City Average Delta Badge
                if (cityDelta != null && cityAvgTemp != null) {
                    val sign = if (cityDelta >= 0) "+" else ""
                    val deltaDesc = when {
                        cityDelta >= 0.25 -> "wärmer als Stadtschnitt"
                        cityDelta <= -0.25 -> "kühler als Stadtschnitt"
                        else -> "im Aachener Stadtschnitt"
                    }
                    val badgeColor = when {
                        cityDelta >= 0.5 -> Color(0xFFE53935).copy(alpha = 0.14f)
                        cityDelta <= -0.5 -> Color(0xFF1E88E5).copy(alpha = 0.14f)
                        else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
                    }
                    val badgeTextColor = when {
                        cityDelta >= 0.5 -> Color(0xFFD32F2F)
                        cityDelta <= -0.5 -> Color(0xFF1565C0)
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = badgeColor
                    ) {
                        Text(
                            text = "$sign${formatNum(cityDelta, 1)} °C $deltaDesc (Ø ${formatNum(cityAvgTemp, 1)} °C)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            color = badgeTextColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MetricTile(
                        label = "Gefühlt",
                        value = "${formatNum(feelsLikeTemp, 1)} °C",
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = "Taupunkt",
                        value = "${formatNum(dewPointTemp, 1)} °C",
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = "Feuchtigkeit",
                        value = "${formatNum(station.humidity, 1)} %",
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MetricTile(
                        label = "Luftdruck",
                        value = "${formatNum(station.pressure, 0)} hPa",
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = "Sonneneinstrahlung",
                        value = "${formatNum(station.solarRadiation, 0)} W/m²",
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.weight(1f))
                }

                if (helixTime != null) {
                    Text(
                        text = "Klimasensor: $helixTime",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Complete Wind & Gusts Card (all available WFS wind fields)
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            ),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Wind & Böen",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Geschwindigkeit",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val windKmh = station.windSpeed?.let { it * 3.6 }
                        Text(
                            text = "${formatNum(station.windSpeed, 2)} m/s (${formatNum(windKmh, 1)} km/h)",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        if (station.windSpeedDesc.isNotBlank()) {
                            Text(
                                text = station.windSpeedDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        val minStdParts = listOfNotNull(
                            station.windSpeedMin?.let { "Min ${formatNum(it, 1)}" },
                            station.windSpeedStdDev?.let { "σ ${formatNum(it, 1)}" }
                        ).joinToString(" · ")
                        if (minStdParts.isNotEmpty()) {
                            Text(
                                text = "$minStdParts m/s",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Böen",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val gustKmh = station.gust?.let { it * 3.6 }
                        Text(
                            text = "${formatNum(station.gust, 2)} m/s (${formatNum(gustKmh, 1)} km/h)",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        if (station.gustDesc.isNotBlank()) {
                            Text(
                                text = station.gustDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (station.windGust3s != null) {
                            Text(
                                text = "3s-Spitze: ${formatNum(station.windGust3s, 2)} m/s (${formatNum(station.windGust3s * 3.6, 1)} km/h)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Windrichtung",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val dirMain = buildString {
                        append(station.windDir.ifBlank { "–" })
                        station.windDirDeg?.let { append(" · ${formatNum(it, 0)}°") }
                    }
                    Text(
                        text = dirMain,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    val dirExtras = listOfNotNull(
                        if (station.windDirMin != null && station.windDirMax != null) {
                            "Bereich ${formatNum(station.windDirMin, 0)}°–${formatNum(station.windDirMax, 0)}°"
                        } else null,
                        station.windDirGust?.let { "Böe ${formatNum(it, 0)}°" },
                        station.windDirStdDev?.let { "σ ${formatNum(it, 0)}°" }
                    ).joinToString(" · ")
                    if (dirExtras.isNotEmpty()) {
                        Text(
                            text = dirExtras,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (windTime != null) {
                    Text(
                        text = "Windsensor: $windTime",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Interactive History Chart Section + 2-Station Comparison
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Verlauf",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val compareChipLabel = when (compareTargets.size) {
                        0 -> "Vergleich"
                        1 -> compareTargets.first().label
                        else -> "Vergleich (${compareTargets.size})"
                    }
                    FilterChip(
                        selected = compareTargets.isNotEmpty(),
                        onClick = { showCompareDialog = true },
                        label = {
                            Text(
                                text = compareChipLabel,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 112.dp)
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.CompareArrows,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )

                    FilterChip(
                        selected = !show30Days,
                        onClick = { show30Days = false },
                        label = { Text("24h") }
                    )
                    FilterChip(
                        selected = show30Days,
                        onClick = { show30Days = true },
                        label = { Text("30 T") }
                    )
                }
            }

            if (compareTargets.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .height(26.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = station.name,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    compareTargets.forEachIndexed { idx, comp ->
                        val seriesColor = COMPARE_SERIES_COLORS[idx % COMPARE_SERIES_COLORS.size]
                        val isCompLoading = loadingCompareKeys[comp.key] == true
                        Row(
                            modifier = Modifier
                                .height(26.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                                .clickable {
                                    compareTargets = compareTargets.filterNot { it.key == comp.key }
                                }
                                .padding(start = 8.dp, end = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isCompLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(10.dp),
                                    strokeWidth = 1.5.dp,
                                    color = seriesColor
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(seriesColor)
                                )
                            }
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = comp.label,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 135.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "${comp.label} entfernen",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ChartMetric.entries.forEach { metric ->
                    FilterChip(
                        selected = selectedMetric == metric,
                        onClick = { selectedMetric = metric },
                        label = { Text(metric.label) }
                    )
                }
            }

            val activeHistory = if (show30Days) history30d else history24h
            val activeCompareSeries = compareTargets.mapIndexed { idx, comp ->
                val entriesMap = if (show30Days) compareHistories30d else compareHistories24h
                CompareChartSeries(
                    stationName = comp.label,
                    color = COMPARE_SERIES_COLORS[idx % COMPARE_SERIES_COLORS.size],
                    entries = entriesMap[comp.key].orEmpty()
                )
            }
            if (isLoadingHistory) {
                Box(
                    modifier = Modifier.fillMaxWidth().height(200.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(28.dp))
                }
            } else {
                InteractiveClimateChart(
                    entries = activeHistory,
                    metric = selectedMetric,
                    is30Days = show30Days,
                    stationName = station.name,
                    compareSeries = activeCompareSeries
                )
            }
        }
    }

    if (showCompareDialog) {
        var compareQuery by remember { mutableStateOf("") }
        val filteredCandidates = remember(compareCandidates, compareQuery) {
            val q = compareQuery.trim().lowercase(Locale.GERMANY)
            if (q.isEmpty()) compareCandidates
            else compareCandidates.filter { it.name.lowercase(Locale.GERMANY).contains(q) }
        }
        val cityAvgTarget = CompareTarget(KlimaApi.CITY_AVERAGE_KEY, "Ø Stadt Aachen")
        fun toggleTarget(t: CompareTarget) {
            compareTargets = if (compareTargets.any { it.key == t.key }) {
                compareTargets.filterNot { it.key == t.key }
            } else {
                compareTargets + t
            }
        }

        AlertDialog(
            onDismissRequest = { showCompareDialog = false },
            title = { Text("Stationen vergleichen") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = compareQuery,
                        onValueChange = { compareQuery = it },
                        placeholder = { Text("Station suchen …") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = if (compareQuery.isNotEmpty()) {
                            {
                                IconButton(onClick = { compareQuery = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "Suche leeren")
                                }
                            }
                        } else null,
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilterChip(
                            selected = compareTargets.any { it.key == cityAvgTarget.key },
                            onClick = { toggleTarget(cityAvgTarget) },
                            label = { Text("Ø Stadt Aachen") }
                        )
                        coldestOtherStation?.let { c ->
                            val t = CompareTarget(c.name, c.name)
                            FilterChip(
                                selected = compareTargets.any { it.key == t.key },
                                onClick = { toggleTarget(t) },
                                label = { Text("Kühlste (${formatNum(c.temperature, 1)}°)") }
                            )
                        }
                        warmestOtherStation?.let { w ->
                            val t = CompareTarget(w.name, w.name)
                            FilterChip(
                                selected = compareTargets.any { it.key == t.key },
                                onClick = { toggleTarget(t) },
                                label = { Text("Wärmste (${formatNum(w.temperature, 1)}°)") }
                            )
                        }
                    }

                    HorizontalDivider()

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        items(filteredCandidates, key = { it.name }) { candidate ->
                            val selectedIdx = compareTargets.indexOfFirst { it.key == candidate.name }
                            val isSelected = selectedIdx >= 0
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        toggleTarget(CompareTarget(candidate.name, candidate.name))
                                    }
                                    .padding(horizontal = 8.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(COMPARE_SERIES_COLORS[selectedIdx % COMPARE_SERIES_COLORS.size]),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(18.dp)
                                            .border(
                                                width = 1.5.dp,
                                                color = MaterialTheme.colorScheme.outline,
                                                shape = CircleShape
                                            )
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = (if (candidate.isPinned) "📌 " else "") + candidate.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                candidate.temperature?.let { temp ->
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "${formatNum(temp, 1)}°",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showCompareDialog = false }) {
                    Text("Fertig")
                }
            },
            dismissButton = if (compareTargets.isNotEmpty()) {
                {
                    TextButton(
                        onClick = {
                            compareTargets = emptyList()
                            showCompareDialog = false
                        }
                    ) {
                        Text("Alle entfernen")
                    }
                }
            } else null
        )
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}

private data class CompareTarget(
    val key: String,
    val label: String
)

private val COMPARE_SERIES_COLORS = listOf(
    Color(0xFFFB8C00), // Orange
    Color(0xFF00897B), // Teal
    Color(0xFF8E24AA), // Purple
    Color(0xFFE53935), // Red
    Color(0xFF3949AB), // Indigo
    Color(0xFF43A047)  // Green
)

private data class CompareChartSeries(
    val stationName: String,
    val color: Color,
    val entries: List<HistoryEntry>
)

private data class PreparedCompareSeries(
    val stationName: String,
    val color: Color,
    val points: List<Pair<HistoryEntry, Double>>,
    val byTime: Map<Long, Double>
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InteractiveClimateChart(
    entries: List<HistoryEntry>,
    metric: ChartMetric,
    is30Days: Boolean,
    stationName: String = "",
    compareSeries: List<CompareChartSeries> = emptyList()
) {
    val validPoints = remember(entries, metric) {
        entries.mapNotNull { entry ->
            val v = metric.extractor(entry) ?: return@mapNotNull null
            entry to v
        }
    }
    val preparedCompares = remember(compareSeries, metric) {
        compareSeries.mapNotNull { series ->
            val pts = series.entries.mapNotNull { entry ->
                val v = metric.extractor(entry) ?: return@mapNotNull null
                entry to v
            }
            if (pts.isEmpty()) return@mapNotNull null
            PreparedCompareSeries(
                stationName = series.stationName,
                color = series.color,
                points = pts,
                byTime = pts.associate { (e, v) -> e.time to v }
            )
        }
    }
    val hasCompares = preparedCompares.isNotEmpty()

    var selectedIndex by remember(validPoints) { mutableStateOf<Int?>(null) }

    if (validPoints.isEmpty()) {
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Keine Verlaufsdaten für ${metric.label} verfügbar.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp)
            )
        }
        return
    }

    val allYValues = remember(validPoints, preparedCompares, metric) {
        buildList {
            validPoints.forEach { (e, v) ->
                add(v)
                if (metric == ChartMetric.TEMPERATURE && !hasCompares) {
                    e.tempMin?.let { add(it) }
                    e.tempMax?.let { add(it) }
                }
            }
            preparedCompares.forEach { series ->
                series.points.forEach { (_, v) -> add(v) }
            }
        }
    }
    val rawMin = allYValues.minOrNull() ?: 0.0
    val rawMax = allYValues.maxOrNull() ?: 1.0
    val range = (rawMax - rawMin).let { if (it < 0.5) 1.0 else it }
    val minY = rawMin - range * 0.10
    val maxY = rawMax + range * 0.10
    val spanY = (maxY - minY).coerceAtLeast(0.5)

    val lineColor = MaterialTheme.colorScheme.primary
    val bandColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
    val cursorColor = MaterialTheme.colorScheme.secondary
    val dotCenterColor = MaterialTheme.colorScheme.surface

    val minTime = validPoints.first().first.time
    val maxTime = validPoints.last().first.time
    val timeSpan = (maxTime - minTime).coerceAtLeast(1L)

    // Selected-value callout or summary bar (expands cleanly for multi-station values)
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (selectedIndex != null) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            }
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
    ) {
        val sel = selectedIndex?.let { validPoints.getOrNull(it) }
        if (sel != null) {
            val (entry, value) = sel
            val timeFmt = if (is30Days) {
                SimpleDateFormat("dd.MM.yyyy", Locale.GERMANY).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
            } else {
                SimpleDateFormat("dd.MM., HH:mm 'Uhr'", Locale.GERMANY)
            }
            val timeLabel = timeFmt.format(Date(entry.time))
            val compareValuesAtTime = preparedCompares.mapNotNull { series ->
                val cv = series.byTime[entry.time] ?: return@mapNotNull null
                Triple(series.stationName, series.color, cv)
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = timeLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${formatNum(value, metric.decimals)} ${metric.unit}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }

                if (compareValuesAtTime.size == 1) {
                    val (cName, cColor, cVal) = compareValuesAtTime.first()
                    val diff = value - cVal
                    val sign = if (diff >= 0) "+" else ""
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(cColor)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "$cName: ${formatNum(cVal, metric.decimals)} ${metric.unit} (Δ $sign${formatNum(diff, metric.decimals)})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.88f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else if (compareValuesAtTime.size > 1) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        compareValuesAtTime.forEach { (cName, cColor, cVal) ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(cColor)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "$cName: ${formatNum(cVal, metric.decimals)} ${metric.unit}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.88f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                } else {
                    val extra = when (metric) {
                        ChartMetric.TEMPERATURE -> {
                            if (entry.tempMin != null && entry.tempMax != null) {
                                "Min ${formatNum(entry.tempMin, 1)}° · Max ${formatNum(entry.tempMax, 1)}°"
                            } else null
                        }
                        ChartMetric.WIND -> entry.gust?.let { "Böen ${formatNum(it, 1)} m/s" }
                        else -> null
                    }
                    if (extra != null) {
                        Text(
                            text = extra,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        } else {
            val periodMin = validPoints.minOf { it.second }
            val periodMax = validPoints.maxOf { it.second }
            val periodAvg = validPoints.map { it.second }.average()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Tippen oder wischen für Einzelwerte",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Ø ${formatNum(periodAvg, metric.decimals)} ${metric.unit}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (preparedCompares.size == 1) {
                    val c = preparedCompares.first()
                    val cAvg = c.points.map { it.second }.average()
                    val diff = periodAvg - cAvg
                    val sign = if (diff >= 0) "+" else ""
                    Text(
                        text = "$stationName Ø ${formatNum(periodAvg, metric.decimals)} vs. ${c.stationName} Ø ${formatNum(cAvg, metric.decimals)} ($sign${formatNum(diff, metric.decimals)})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.82f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else if (preparedCompares.size > 1) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        preparedCompares.forEach { c ->
                            val cAvg = c.points.map { it.second }.average()
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(c.color)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "${c.stationName} Ø ${formatNum(cAvg, metric.decimals)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = "Min ${formatNum(periodMin, metric.decimals)} · Max ${formatNum(periodMax, metric.decimals)} ${metric.unit}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    // Y-axis + Canvas Chart + Clean Horizontal X-axis
    val yTickCount = 4
    val yTicks = List(yTickCount) { i ->
        maxY - (spanY * i / (yTickCount - 1))
    }

    fun pickIndex(xPx: Float, widthPx: Float): Int {
        if (validPoints.size <= 1 || widthPx <= 0f) return 0
        val fraction = (xPx / widthPx).coerceIn(0f, 1f)
        return (fraction * (validPoints.size - 1)).roundToInt().coerceIn(0, validPoints.lastIndex)
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().height(190.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Y-axis labels
            Column(
                modifier = Modifier.width(46.dp).fillMaxHeight().padding(vertical = 4.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                yTicks.forEach { tick ->
                    Text(
                        text = formatNum(tick, metric.decimals),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }

            Spacer(Modifier.width(8.dp))

            // Interactive Canvas Plot Area
            ComposeCanvas(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(vertical = 8.dp)
                    .pointerInput(validPoints) {
                        detectTapGestures { offset ->
                            val idx = pickIndex(offset.x, size.width.toFloat())
                            selectedIndex = if (selectedIndex == idx) null else idx
                        }
                    }
                    .pointerInput(validPoints) {
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                selectedIndex = pickIndex(offset.x, size.width.toFloat())
                            },
                            onHorizontalDrag = { change, _ ->
                                change.consume()
                                selectedIndex = pickIndex(change.position.x, size.width.toFloat())
                            }
                        )
                    }
            ) {
                val w = size.width
                val h = size.height
                if (w <= 0f || h <= 0f) return@ComposeCanvas

                fun xFor(i: Int): Float =
                    if (validPoints.size <= 1) w / 2f else (i.toFloat() / (validPoints.size - 1)) * w

                fun xForTime(t: Long): Float =
                    if (validPoints.size <= 1) w / 2f else (((t - minTime).toFloat() / timeSpan.toFloat()) * w).coerceIn(0f, w)

                fun yFor(v: Double): Float =
                    (h - ((v - minY) / spanY).toFloat() * h).coerceIn(0f, h)

                // Horizontal grid lines
                for (i in 0 until yTickCount) {
                    val y = h * i / (yTickCount - 1)
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                // Min-Max range band for Temperature (when not comparing stations)
                if (metric == ChartMetric.TEMPERATURE && validPoints.size > 1 && !hasCompares) {
                    val hasRange = validPoints.any { (e, _) -> e.tempMin != null && e.tempMax != null }
                    if (hasRange) {
                        val bandPath = ComposePath().apply {
                            validPoints.forEachIndexed { idx, (e, v) ->
                                val x = xFor(idx)
                                val y = yFor(e.tempMax ?: v)
                                if (idx == 0) moveTo(x, y) else lineTo(x, y)
                            }
                            for (idx in validPoints.lastIndex downTo 0) {
                                val (e, v) = validPoints[idx]
                                lineTo(xFor(idx), yFor(e.tempMin ?: v))
                            }
                            close()
                        }
                        drawPath(path = bandPath, color = bandColor)
                    }
                }

                // Comparison Station Curves (aligned on timestamp axis)
                preparedCompares.forEach { series ->
                    if (series.points.size > 1) {
                        val compPath = ComposePath()
                        series.points.forEachIndexed { idx, (e, v) ->
                            val x = xForTime(e.time)
                            val y = yFor(v)
                            if (idx == 0) compPath.moveTo(x, y) else compPath.lineTo(x, y)
                        }
                        drawPath(
                            path = compPath,
                            color = series.color,
                            style = Stroke(
                                width = 2.1.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    } else if (series.points.size == 1) {
                        val (e, v) = series.points.first()
                        drawCircle(
                            color = series.color,
                            radius = 3.5.dp.toPx(),
                            center = Offset(xForTime(e.time), yFor(v))
                        )
                    }
                }

                // Area gradient fill + main station line
                val linePath = ComposePath()
                val fillPath = ComposePath()
                validPoints.forEachIndexed { idx, (_, v) ->
                    val x = xFor(idx)
                    val y = yFor(v)
                    if (idx == 0) {
                        linePath.moveTo(x, y)
                        fillPath.moveTo(x, h)
                        fillPath.lineTo(x, y)
                    } else {
                        linePath.lineTo(x, y)
                        fillPath.lineTo(x, y)
                    }
                }
                if (validPoints.size > 1) {
                    fillPath.lineTo(xFor(validPoints.lastIndex), h)
                    fillPath.close()
                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(lineColor.copy(alpha = if (!hasCompares) 0.28f else 0.12f), Color.Transparent),
                            startY = 0f,
                            endY = h
                        )
                    )
                    drawPath(
                        path = linePath,
                        color = lineColor,
                        style = Stroke(
                            width = 2.5.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                } else {
                    drawCircle(
                        color = lineColor,
                        radius = 4.dp.toPx(),
                        center = Offset(xFor(0), yFor(validPoints[0].second))
                    )
                }

                // Selected point cursor & highlight markers (primary + all compared stations)
                val selIdx = selectedIndex
                if (selIdx != null && selIdx in validPoints.indices) {
                    val selEntry = validPoints[selIdx].first
                    val sx = xFor(selIdx)
                    val sy = yFor(validPoints[selIdx].second)

                    drawLine(
                        color = cursorColor.copy(alpha = 0.8f),
                        start = Offset(sx, 0f),
                        end = Offset(sx, h),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                    )
                    preparedCompares.forEach { series ->
                        series.byTime[selEntry.time]?.let { cv ->
                            val cy = yFor(cv)
                            drawCircle(color = series.color.copy(alpha = 0.25f), radius = 8.5.dp.toPx(), center = Offset(sx, cy))
                            drawCircle(color = series.color, radius = 4.5.dp.toPx(), center = Offset(sx, cy))
                            drawCircle(color = dotCenterColor, radius = 2.dp.toPx(), center = Offset(sx, cy))
                        }
                    }
                    drawCircle(
                        color = lineColor.copy(alpha = 0.25f),
                        radius = 10.dp.toPx(),
                        center = Offset(sx, sy)
                    )
                    drawCircle(
                        color = lineColor,
                        radius = 5.5.dp.toPx(),
                        center = Offset(sx, sy)
                    )
                    drawCircle(
                        color = dotCenterColor,
                        radius = 2.5.dp.toPx(),
                        center = Offset(sx, sy)
                    )
                }
            }
        }

        // Clean, evenly spaced horizontal X-axis labels (never rotated, never overlapping)
        val xLabelCount = minOf(5, validPoints.size)
        val xLabelIndices = remember(validPoints, xLabelCount) {
            if (xLabelCount <= 1) {
                listOf(0)
            } else {
                List(xLabelCount) { i ->
                    ((i.toFloat() / (xLabelCount - 1)) * validPoints.lastIndex).roundToInt()
                }.distinct()
            }
        }
        val xFmt = remember(is30Days) {
            SimpleDateFormat(if (is30Days) "dd.MM." else "HH:mm", Locale.GERMANY).apply {
                if (is30Days) timeZone = TimeZone.getTimeZone("UTC")
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 54.dp, top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            xLabelIndices.forEach { idx ->
                Text(
                    text = xFmt.format(Date(validPoints[idx].first.time)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    initialWidgetId: Int? = null,
    settingsOpenSeq: Int = 0,
    locationRefreshKey: Int = 0,
    isCheckingUpdate: Boolean = false,
    hasAvailableUpdate: Boolean = false,
    onBack: () -> Unit,
    onCheckForUpdate: () -> Unit = {},
    onOpenInfo: () -> Unit,
    onStationCountChanged: (Int) -> Unit,
    onPickManualLocationOnMap: (widgetId: Int?) -> Unit,
    onWidgetPinsChanged: () -> Unit = {},
    onMapVisualSettingsChanged: () -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val isDark = isSystemInDarkTheme()

    var placedWidgetIds by remember { mutableStateOf(getPlacedWidgetIds(context).toList()) }
    var selectedWidgetId by remember {
        mutableStateOf(if (initialWidgetId != null && initialWidgetId in placedWidgetIds) initialWidgetId else null)
    }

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
    var darkMapEnabled by remember { mutableStateOf(KlimaStore.isDarkMapEnabled(context)) }

    // Alerts state
    var alertsEnabled by remember { mutableStateOf(KlimaStore.isAlertsEnabled(context)) }
    var alertHeatEnabled by remember { mutableStateOf(KlimaStore.isAlertHeatEnabled(context)) }
    var alertHeatC by remember { mutableIntStateOf(KlimaStore.alertHeatThresholdC(context)) }
    var alertFrostEnabled by remember { mutableStateOf(KlimaStore.isAlertFrostEnabled(context)) }
    var alertFrostC by remember { mutableIntStateOf(KlimaStore.alertFrostThresholdC(context)) }
    var alertGustEnabled by remember { mutableStateOf(KlimaStore.isAlertGustEnabled(context)) }
    var alertGustMs by remember { mutableIntStateOf(KlimaStore.alertGustThresholdMs(context)) }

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
    val previewTrends = remember(previewStations) {
        val real = KlimaStore.temperatureTrends(context, previewStations)
        if (real.isNotEmpty()) real else previewStations.associateIndexed { idx, s -> s.name to (if (idx % 2 == 0) 1 else 0) }
    }

    val effectiveManualLoc = remember(selectedWidgetId, widgetConfig, locationRefreshKey) {
        KlimaStore.widgetManualLocationOrDefault(context, selectedWidgetId)
    }

    val previewDisplayState = remember(widgetConfig, excludeStale, previewStations, previewTrends, effectiveManualLoc) {
        val now = System.currentTimeMillis()
        val targetLoc = if (widgetConfig.useFallback) {
            effectiveManualLoc
        } else {
            KlimaStore.gpsLocation(context) ?: effectiveManualLoc
        }
        val sortedByTarget = previewStations.map { s ->
            s.copy(distanceKm = KlimaApi.distanceKm(targetLoc.first, targetLoc.second, s.lat, s.lon))
        }.sortedBy { it.distanceKm }
        val pool = if (excludeStale) sortedByTarget.filter { !it.isStale(now) }.ifEmpty { sortedByTarget } else sortedByTarget
        val nearest = pool.take(widgetConfig.stationCount)
        val nearestNames = nearest.mapTo(mutableSetOf()) { it.name }
        val extraPinned = sortedByTarget.filter { it.isPinned && it.name !in nearestNames }
        val trends = if (widgetConfig.showTrend) previewTrends else emptyMap()
        val avgTrend = if (widgetConfig.showTrend) {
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
            showAverage = widgetConfig.showAverage,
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
    val previewBitmap = remember(previewDisplayState, isDark, cs) {
        renderWidgetLivePreviewBitmap(
            context = context,
            displayState = previewDisplayState,
            widthDp = 330f,
            heightDp = 152f,
            surfaceColor = cs.surface.toArgb(),
            surfaceVariantColor = cs.surfaceVariant.toArgb(),
            outlineColor = cs.outline.toArgb(),
            onSurfaceColor = cs.onSurface.toArgb(),
            onSurfaceVariantColor = cs.onSurfaceVariant.toArgb(),
            isDark = isDark
        )
    }

    val settingsTabs = listOf("Widgets", "Warnungen")
    val settingsPagerState = rememberPagerState(pageCount = { settingsTabs.size })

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
                        IconButton(
                            onClick = onCheckForUpdate,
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
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 28.dp)
                    ) {
                        if (page == 0) {
                // --- LIVE WIDGET PREVIEW ---
                Text(
                    text = "Live-Vorschau",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 6.dp)
                )

                // Stylized wallpaper backdrop behind the rounded widget preview so opacity is immediately visible
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            Brush.linearGradient(
                                colors = if (isDark) {
                                    listOf(Color(0xFF1A2938), Color(0xFF283E32), Color(0xFF1E2433))
                                } else {
                                    listOf(Color(0xFF81B6DF), Color(0xFF9AC59D), Color(0xFF7CA7D6))
                                }
                            )
                        )
                        .padding(12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(cs.surface.copy(alpha = widgetConfig.bgOpacityPercent / 100f))
                            .border(
                                width = 1.dp,
                                color = cs.outline.copy(alpha = 0.25f),
                                shape = RoundedCornerShape(16.dp)
                            )
                            .padding(10.dp)
                    ) {
                        Image(
                            bitmap = previewBitmap.asImageBitmap(),
                            contentDescription = "Live-Vorschau des Klima-Widgets",
                            contentScale = ContentScale.FillBounds,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(152.dp)
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth().height(26.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(13.dp),
                                color = cs.secondaryContainer
                            ) {
                                Text(
                                    text = if (widgetConfig.useFallback) "📍 Manuell" else "🛰 GPS",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = cs.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(Modifier.weight(1f))
                            Text(
                                text = "↻ Stand 14:30",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant
                            )
                            Spacer(Modifier.width(10.dp))
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = null,
                                tint = cs.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }

                // Per-widget instance switcher (when widgets are placed) + Pin Widget button
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (placedWidgetIds.isNotEmpty()) {
                        Text(
                            text = "Konfiguration bearbeiten für:",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = selectedWidgetId == null,
                                onClick = { selectedWidgetId = null },
                                label = { Text("Alle (Standard)") }
                            )
                            placedWidgetIds.forEachIndexed { idx, wid ->
                                val hasCustom = KlimaStore.hasWidgetCustomConfig(context, wid)
                                FilterChip(
                                    selected = selectedWidgetId == wid,
                                    onClick = { selectedWidgetId = wid },
                                    label = {
                                        Text(if (hasCustom) "Widget #${idx + 1} •" else "Widget #${idx + 1}")
                                    }
                                )
                            }
                        }

                        if (selectedWidgetId != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = !widgetConfig.useFallback,
                                        onClick = {
                                            applyWidgetConfig(widgetConfig.copy(useFallback = false))
                                        },
                                        label = { Text("🛰 GPS") }
                                    )
                                    FilterChip(
                                        selected = widgetConfig.useFallback,
                                        onClick = {
                                            applyWidgetConfig(widgetConfig.copy(useFallback = true))
                                        },
                                        label = { Text("📍 Manuell") }
                                    )
                                }
                                if (hasCustomForSelected) {
                                    TextButton(
                                        onClick = {
                                            KlimaStore.clearWidgetInstanceConfig(context, selectedWidgetId!!)
                                            widgetConfig = KlimaStore.widgetConfig(context, selectedWidgetId)
                                            hasCustomForSelected = false
                                            onWidgetPinsChanged()
                                            scope.launch { SensorWidget.syncAndUpdateAll(context) }
                                        }
                                    ) {
                                        Text("Standard nutzen")
                                    }
                                }
                            }

                            // Per-widget manual location selector card
                            val nearestToManual = remember(previewStations, effectiveManualLoc) {
                                previewStations.minByOrNull {
                                    KlimaApi.distanceKm(effectiveManualLoc.first, effectiveManualLoc.second, it.lat, it.lon)
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.LocationOn,
                                            contentDescription = null,
                                            tint = if (widgetConfig.hasCustomManualLocation) {
                                                Color(0xFF5E35B1)
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (widgetConfig.hasCustomManualLocation) {
                                                    "Eigener manueller Standort"
                                                } else {
                                                    "Manueller Standort: Globaler Standard-Pin"
                                                },
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            val locSummary = buildString {
                                                if (nearestToManual != null) {
                                                    append("Nahe ${nearestToManual.name} · ")
                                                }
                                                append(
                                                    String.format(
                                                        Locale.GERMANY,
                                                        "%.4f, %.4f",
                                                        effectiveManualLoc.first,
                                                        effectiveManualLoc.second
                                                    )
                                                )
                                            }
                                            Text(
                                                text = locSummary,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        FilledTonalButton(
                                            onClick = { onPickManualLocationOnMap(selectedWidgetId) },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.LocationOn,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text("Auf Karte wählen")
                                        }
                                        if (widgetConfig.hasCustomManualLocation) {
                                            OutlinedButton(
                                                onClick = {
                                                    val wid = selectedWidgetId!!
                                                    KlimaStore.clearWidgetManualLocation(context, wid)
                                                    widgetConfig = KlimaStore.widgetConfig(context, wid)
                                                    hasCustomForSelected = KlimaStore.hasWidgetCustomConfig(context, wid)
                                                    onWidgetPinsChanged()
                                                    scope.launch { SensorWidget.syncAndUpdateAll(context) }
                                                }
                                            ) {
                                                Text("Standard-Pin")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    FilledTonalButton(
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
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Widgets,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (placedWidgetIds.isEmpty()) {
                                "Widget zum Startbildschirm hinzufügen"
                            } else {
                                "Weiteres Widget hinzufügen"
                            }
                        )
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                // --- STATIONS & AVERAGE ---
                Text(
                    text = "Stationen & Mittelwert",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 4.dp)
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Anzahl nächster Stationen",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = "Legt fest, wie viele nächste Stationen im Widget verwendet werden.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        (1..5).forEach { count ->
                            FilterChip(
                                selected = widgetConfig.stationCount == count,
                                onClick = {
                                    applyWidgetConfig(widgetConfig.copy(stationCount = count))
                                },
                                label = { Text("$count") }
                            )
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                SettingsToggleItem(
                    title = "Mittelwert berechnen",
                    description = "Berechnet und zeigt den Mittelwert der nächsten Stationen im Zentrum der Widget-Grafik an.",
                    checked = widgetConfig.showAverage,
                    onCheckedChange = { enabled ->
                        applyWidgetConfig(widgetConfig.copy(showAverage = enabled))
                    }
                )

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                SettingsToggleItem(
                    title = "Veraltete Sensoren (> 2 Std.) ausblenden",
                    description = "Schließt Sensoren ohne aktuelle Messung automatisch aus der nächsten Stationsauswahl und dem Mittelwert aus.",
                    checked = excludeStale,
                    onCheckedChange = { enabled ->
                        excludeStale = enabled
                        KlimaStore.setExcludeStaleSensors(context, enabled)
                        scope.launch { SensorWidget.syncAndUpdateAll(context) }
                    }
                )

                Spacer(Modifier.height(12.dp))

                // --- WIDGET METRICS ---
                Text(
                    text = "Angezeigte Werte im Widget",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 4.dp)
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Wähle aus, welche Messwerte in den Widget-Boxen und im Mittelwert angezeigt werden (mindestens ein Wert).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        WidgetMetric.entries.forEach { metric ->
                            val isSelected = metric in widgetConfig.metrics
                            FilterChip(
                                selected = isSelected,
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
                                label = { Text(metric.label) },
                                leadingIcon = if (isSelected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(FilterChipDefaults.IconSize)
                                        )
                                    }
                                } else null
                            )
                            if (metric == WidgetMetric.TEMPERATURE) {
                                FilterChip(
                                    selected = widgetConfig.showTrend,
                                    onClick = {
                                        applyWidgetConfig(widgetConfig.copy(showTrend = !widgetConfig.showTrend))
                                    },
                                    label = { Text("Temperatur-Trend (↗/→/↘)") },
                                    leadingIcon = if (widgetConfig.showTrend) {
                                        {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                modifier = Modifier.size(FilterChipDefaults.IconSize)
                                            )
                                        }
                                    } else null
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // --- FONT SCALE & OPACITY ---
                Text(
                    text = "Optik & Schriftgröße",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 4.dp)
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Schriftgröße im Widget",
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Text(
                            text = if (widgetConfig.textScalePercent == 100) "100% (Standard)" else "${widgetConfig.textScalePercent}%",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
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
                        steps = 13
                    )

                    Spacer(Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Hintergrund-Deckkraft",
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Text(
                            text = when (widgetConfig.bgOpacityPercent) {
                                100 -> "100% (Deckend)"
                                0 -> "0% (Transparent)"
                                else -> "${widgetConfig.bgOpacityPercent}%"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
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
                        steps = 19
                    )
                }

                Spacer(Modifier.height(8.dp))

                // --- OVERFLOW MODE ---
                Text(
                    text = "Darstellung bei wenig Platz",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 4.dp)
                )

                Text(
                    text = "Messwerte werden im Widget nie mit „…“ abgeschnitten. Lege fest, wie das Widget bei wenig Platz reagiert:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )

                WidgetOverflowMode.entries.forEach { mode ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (widgetConfig.overflowMode != mode) {
                                    applyWidgetConfig(widgetConfig.copy(overflowMode = mode))
                                }
                            }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = widgetConfig.overflowMode == mode,
                            onClick = {
                                if (widgetConfig.overflowMode != mode) {
                                    applyWidgetConfig(widgetConfig.copy(overflowMode = mode))
                                }
                            }
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = mode.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // --- LOCATION & UPDATE INTERVAL ---
                Text(
                    text = "Widget-Standort & Aktualisierung",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 4.dp)
                )

                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Aktualisierungsintervall im Hintergrund",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(15, 30, 60).forEach { mins ->
                            FilterChip(
                                selected = updateIntervalMin == mins,
                                onClick = {
                                    updateIntervalMin = mins
                                    KlimaStore.setUpdateIntervalMinutes(context, mins)
                                    UpdateWorker.schedule(context, replace = true)
                                },
                                label = { Text("$mins Min.") }
                            )
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                SettingsToggleItem(
                    title = "Automatischer Pin bei fehlendem GPS",
                    description = "Wechselt im Widget automatisch zum manuellen Pin, wenn kein GPS-Signal verfügbar ist.",
                    checked = autoFallbackNoGps,
                    onCheckedChange = { enabled ->
                        autoFallbackNoGps = enabled
                        KlimaStore.setAutoFallbackNoGps(context, enabled)
                        scope.launch { SensorWidget.syncAndUpdateAll(context) }
                    }
                )

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                SettingsToggleItem(
                    title = "Automatischer Pin ab Entfernung",
                    description = "Wechselt im Widget automatisch zum manuellen Pin, wenn die nächste Klimastation weiter als $maxDistanceKm km entfernt ist.",
                    checked = autoFallbackDistance,
                    onCheckedChange = { enabled ->
                        autoFallbackDistance = enabled
                        KlimaStore.setAutoFallbackOutsideAachen(context, enabled)
                        scope.launch { SensorWidget.syncAndUpdateAll(context) }
                    }
                )

                if (autoFallbackDistance) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Maximale Entfernung zur nächsten Station",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "$maxDistanceKm km",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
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
                            steps = 48
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                Text(
                    text = "Karte",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 4.dp)
                )

                SettingsToggleItem(
                    title = "Dunkler Kartenstil",
                    description = "Dunkelt die Hintergrundkarte ab – angenehm bei Nacht oder im Dark Mode.",
                    checked = darkMapEnabled,
                    onCheckedChange = { enabled ->
                        darkMapEnabled = enabled
                        KlimaStore.setDarkMapEnabled(context, enabled)
                        onMapVisualSettingsChanged()
                    }
                )

                Spacer(Modifier.height(12.dp))
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                Spacer(Modifier.height(16.dp))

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
                    Text("Auf Standardwerte zurücksetzen")
                }
                        } else {
                // --- THRESHOLD ALERTS ---
                Text(
                    text = "Klima-Warnungen (Benachrichtigungen)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 4.dp)
                )

                SettingsToggleItem(
                    title = "Schwellenwert-Warnungen aktivieren",
                    description = "Benachrichtigt dich automatisch bei Hitze, Frost oder starken Windböen an deinen nächsten oder gepinnten Stationen.",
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
            title = { Text("Einstellungen zurücksetzen?") },
            text = {
                Text("Alle Einstellungen (Standort-Automatik, Intervall, Stationsanzahl, Mittelwert, Trends, Messwerte, Schriftgröße, Transparenz und Warnungen) werden auf die Standardwerte zurückgesetzt.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        KlimaStore.resetSettingsToDefault(context)
                        placedWidgetIds.forEach { KlimaStore.clearWidgetInstanceConfig(context, it) }
                        widgetConfig = KlimaStore.widgetConfig(context, selectedWidgetId)
                        hasCustomForSelected = false
                        onWidgetPinsChanged()
                        autoFallbackNoGps = KlimaStore.isAutoFallbackNoGps(context)
                        autoFallbackDistance = KlimaStore.isAutoFallbackOutsideAachen(context)
                        maxDistanceKm = KlimaStore.maxStationDistanceKm(context)
                        excludeStale = KlimaStore.isExcludeStaleSensors(context)
                        updateIntervalMin = KlimaStore.updateIntervalMinutes(context)
                        darkMapEnabled = KlimaStore.isDarkMapEnabled(context)
                        onMapVisualSettingsChanged()
                        alertsEnabled = KlimaStore.isAlertsEnabled(context)
                        alertHeatEnabled = KlimaStore.isAlertHeatEnabled(context)
                        alertHeatC = KlimaStore.alertHeatThresholdC(context)
                        alertFrostEnabled = KlimaStore.isAlertFrostEnabled(context)
                        alertFrostC = KlimaStore.alertFrostThresholdC(context)
                        alertGustEnabled = KlimaStore.isAlertGustEnabled(context)
                        alertGustMs = KlimaStore.alertGustThresholdMs(context)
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
    isCheckingUpdate: Boolean = false,
    onCheckForUpdate: () -> Unit = {},
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tabs = listOf("Klimanetz & Links", "Detaillierte Anleitung")
    val pagerState = rememberPagerState(pageCount = { tabs.size })
    var includePreReleases by remember { mutableStateOf(KlimaStore.isIncludePreReleases(context)) }
    val appVersion = remember { AppUpdater.currentVersionName(context) }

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
                                icon = Icons.Default.Public,
                                title = "Kartendaten: OpenStreetMap",
                                description = "Die Hintergrundkarte basiert auf Daten von © OpenStreetMap-Mitwirkenden (ODbL).",
                                urlLabel = "openstreetmap.org/copyright",
                                onClick = {
                                    openExternalUrl("https://www.openstreetmap.org/copyright")
                                }
                            )

                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                ),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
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
                                                text = "App-Updates",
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

                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { openExternalUrl(AppUpdater.REPO_URL) }
                                            .padding(horizontal = 4.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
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
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                            contentDescription = "GitHub-Repository öffnen",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        } else {
                            InfoSectionCard(
                                icon = Icons.Default.Widgets,
                                title = "Klima-Widget zum Startbildschirm hinzufügen",
                                body = "Halte eine freie Stelle auf dem Android-Startbildschirm gedrückt, wähle „Widgets“ und füge das „Aachen Klima“-Widget hinzu. Du kannst die Widget-Größe beliebig anpassen – je größer das Widget ist, desto mehr Messwerte passen pro Station hinein. Über den Schalter unten links im Widget wechselst du direkt zwischen GPS und manuellem Pin. Ein Tipp auf eine Station öffnet deren Details in der App, ein Tipp auf den Mittelwert springt zum aktuellen Standort."
                            )
                            InfoSectionCard(
                                icon = Icons.Default.Tune,
                                title = "Stationen, Mittelwert & Messwerte anpassen",
                                body = "In den Einstellungen (Tab „Widgets“) legst du global oder pro Widget fest, wie viele nächste Stationen (1–5) geladen und verbunden werden, ob der zentrale Mittelwert im Widget berechnet wird und welche Messwerte (Temperatur, Luftfeuchtigkeit, Windgeschwindigkeit, Böen, Luftdruck, Sonneneinstrahlung oder Entfernung) angezeigt werden sollen."
                            )
                            InfoSectionCard(
                                icon = Icons.Default.LocationOn,
                                title = "GPS-Position, Standard-Pin & Widget-Pins",
                                body = "Der blaue Punkt auf der Karte zeigt deine aktuelle GPS-Position (blaue Linien), der rote Pin den manuellen Standard-Standort (rote Linien) und lila nummerierte Pins eigene Standorte einzelner Widgets (lila Linien). Tippe einen Pin oder die Buttons unten rechts an, um direkt heranzuzoomen und den Standort zu verschieben – eigene Widget-Standorte lassen sich dort auch wieder entfernen (zurück auf Standard)."
                            )
                            InfoSectionCard(
                                icon = Icons.Default.Layers,
                                title = "Farbskala, Farbverlauf & Einhand-Zoom",
                                body = "Über den Ebenen-Button unter den Einstellungen wechselst du zwischen fester und relativer Farbskala und blendest bei Bedarf das relative Farbverlauf-Overlay (Abweichungen vom Stadtschnitt) ein. Mit Doppeltippen, gedrückt halten und hoch-/runterziehen zoomst du bequem mit einem Finger."
                            )
                            InfoSectionCard(
                                icon = Icons.Default.PushPin,
                                title = "Stationsdetails, Verläufe & angepinnte Stationen",
                                body = "Tippe auf eine beliebige Station auf der Karte, um alle aktuellen Messwerte sowie interaktive 24-Stunden- und 30-Tage-Graphen anzuzeigen (zum Ablesen einzelner Werte einfach tippen oder wischen; die Detailansicht lässt sich nach oben auf volle Höhe ziehen). Über das Pin-Symbol in den Details kannst du Lieblingsstationen dauerhaft im Widget anzeigen lassen."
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

    /** Applies a hue-preserving dark-map luminance inversion filter when Dark Mode is active. */
    fun setDarkMode(enabled: Boolean) {
        if (enabled) {
            val scale = 0.84f
            val rW = 0.2126f
            val gW = 0.7152f
            val bW = 0.0722f
            val baseOffset = 255f * scale
            val matrix = ColorMatrix(
                floatArrayOf(
                    (1f - 2f * rW) * scale, (-2f * gW) * scale, (-2f * bW) * scale, 0f, baseOffset + 22f,
                    (-2f * rW) * scale, (1f - 2f * gW) * scale, (-2f * bW) * scale, 0f, baseOffset + 25f,
                    (-2f * rW) * scale, (-2f * gW) * scale, (1f - 2f * bW) * scale, 0f, baseOffset + 31f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            val filter = ColorMatrixColorFilter(matrix)
            setColorFilter(filter)
            bitmapPaint.colorFilter = filter
            val darkBg = android.graphics.Color.parseColor("#181C22")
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
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        ),
        shape = RoundedCornerShape(16.dp),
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
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        ),
        shape = RoundedCornerShape(16.dp),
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
                        shape = RoundedCornerShape(12.dp)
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
private fun SettingsToggleItem(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(4.dp))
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
            Text(if (release.isPreRelease) "Vorabversion verfügbar" else "Update verfügbar")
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
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 180.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = release.releaseNotes,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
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

