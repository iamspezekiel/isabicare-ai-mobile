package com.example.ui.components

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.domain.model.Facility
import com.example.domain.model.FacilityType
import com.example.domain.model.MapViewMode
import com.example.ui.theme.EmergencyRed
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.InfoBlue
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.MapsInitializer
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapType
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.math.PI
import kotlin.math.asinh
import kotlin.math.atan
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sinh
import kotlin.math.tan

object GoogleMapsConfig {
    fun isValidApiKey(raw: String?): Boolean {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.length < 20) return false
        if (trimmed.startsWith("YOUR_", ignoreCase = true)) return false
        if (trimmed.contains("PLACEHOLDER", ignoreCase = true)) return false
        if (trimmed.any { it.isWhitespace() }) return false
        return true
    }
}

object MapTileLoader {
    private val client = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    private val memoryCache = object : LinkedHashMap<String, ImageBitmap>(140, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ImageBitmap>?): Boolean =
            size > 120
    }

    @Volatile
    private var tileCacheDir: File? = null

    fun ensureInitialized(context: Context): File {
        tileCacheDir?.let {
            if (!it.exists()) it.mkdirs()
            return it
        }
        val dir = File(context.applicationContext.filesDir, "offline_map_tiles")
        if (!dir.exists()) dir.mkdirs()
        tileCacheDir = dir
        return dir
    }

    fun getCachedTileCount(context: Context): Int {
        val dir = ensureInitialized(context)
        return dir.listFiles { file -> file.isFile && file.name.endsWith(".png") }?.size ?: 0
    }

    fun clearDiskCache(context: Context) {
        synchronized(memoryCache) {
            memoryCache.clear()
        }
        val dir = ensureInitialized(context)
        dir.listFiles()?.forEach { it.delete() }
    }

    suspend fun loadTile(
        context: Context,
        mode: MapViewMode,
        z: Int,
        x: Int,
        y: Int,
        allowNetwork: Boolean = true,
        saveToDisk: Boolean = true
    ): ImageBitmap? {
        val key = "${mode.name}/$z/$x/$y"
        synchronized(memoryCache) {
            memoryCache[key]?.let { return it }
        }

        val dir = ensureInitialized(context)
        val diskFile = File(dir, "${mode.name}_${z}_${x}_${y}.png")

        return withContext(Dispatchers.IO) {
            // 1. Check persistent disk cache first so offline mode works across restarts
            if (diskFile.exists() && diskFile.length() > 0L) {
                try {
                    val bmp = BitmapFactory.decodeFile(diskFile.absolutePath)
                    if (bmp != null) {
                        val img = bmp.asImageBitmap()
                        synchronized(memoryCache) {
                            memoryCache[key] = img
                        }
                        return@withContext img
                    }
                } catch (_: Exception) {
                    diskFile.delete()
                }
            }

            // 2. Stop here when offline or network tile loading is disabled
            if (!allowNetwork) return@withContext null

            // 3. Fetch remote tile & persist to disk when cache enabled
            val url = when (mode) {
                MapViewMode.STANDARD_2D, MapViewMode.EARTH_3D ->
                    "https://tile.openstreetmap.org/$z/$x/$y.png"
                MapViewMode.SATELLITE ->
                    "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/$z/$y/$x"
            }
            try {
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", "IsabiCareAndroid/1.0")
                    .build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@withContext null
                    val bytes = response.body?.bytes() ?: return@withContext null
                    val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@withContext null
                    if (saveToDisk) {
                        try {
                            diskFile.writeBytes(bytes)
                        } catch (_: Exception) {
                            // Ignore disk write failure cleanly
                        }
                    }
                    val img = bmp.asImageBitmap()
                    synchronized(memoryCache) {
                        memoryCache[key] = img
                    }
                    img
                }
            } catch (_: Exception) {
                null
            }
        }
    }

    /**
     * Pre-downloads overview tiles for Nigeria and key medical hubs (Lagos, Abuja, Port Harcourt,
     * Calabar, Uyo, Ibadan, Kano, Enugu, plus user's current GPS coordinates if available).
     */
    suspend fun precacheOfflineMapPack(
        context: Context,
        userLat: Double?,
        userLng: Double?,
        mode: MapViewMode = MapViewMode.STANDARD_2D
    ): Int = withContext(Dispatchers.IO) {
        ensureInitialized(context)
        val targets = mutableListOf(
            9.0820 to 7.3986,   // Abuja / Central Nigeria
            6.5244 to 3.3792,   // Lagos
            4.8156 to 7.0498,   // Port Harcourt
            4.9757 to 8.3417,   // Calabar
            5.0377 to 7.9128,   // Uyo
            7.3775 to 3.9470,   // Ibadan
            6.4584 to 7.5464,   // Enugu
            12.0022 to 8.5920   // Kano
        )
        if (userLat != null && userLng != null) {
            targets.add(0, userLat to userLng)
        }

        val tileCoords = linkedSetOf<Triple<Int, Int, Int>>()
        // Country overview at zoom 6
        for (tx in 32..34) {
            for (ty in 29..31) {
                tileCoords.add(Triple(6, tx, ty))
            }
        }
        // City-level detail at zoom 11 and 13
        for ((lat, lng) in targets) {
            for (z in listOf(11, 13)) {
                val n = 1 shl z
                val cx = floor(lngToNormX(lng) * n).toInt().coerceIn(0, n - 1)
                val cy = floor(latToNormY(lat) * n).toInt().coerceIn(0, n - 1)
                val radius = if (z == 11) 1 else 0
                for (dx in -radius..radius) {
                    for (dy in -radius..radius) {
                        val tx = (cx + dx).coerceIn(0, n - 1)
                        val ty = (cy + dy).coerceIn(0, n - 1)
                        tileCoords.add(Triple(z, tx, ty))
                    }
                }
            }
        }

        var downloaded = 0
        for ((z, x, y) in tileCoords) {
            val loaded = loadTile(
                context = context,
                mode = mode,
                z = z,
                x = x,
                y = y,
                allowNetwork = true,
                saveToDisk = true
            )
            if (loaded != null) downloaded++
        }
        downloaded
    }
}

private const val NIGERIA_CENTER_LAT = 9.0820
private const val NIGERIA_CENTER_LNG = 7.3986
private const val INITIAL_NIGERIA_ZOOM = 6.0f

private data class OfflineCityLandmark(
    val name: String,
    val lat: Double,
    val lng: Double
)

private val OFFLINE_NIGERIA_LANDMARKS = listOf(
    OfflineCityLandmark("Lagos", 6.5244, 3.3792),
    OfflineCityLandmark("Abuja", 9.0765, 7.3986),
    OfflineCityLandmark("Port Harcourt", 4.8156, 7.0498),
    OfflineCityLandmark("Calabar", 4.9757, 8.3417),
    OfflineCityLandmark("Uyo", 5.0377, 7.9128),
    OfflineCityLandmark("Ibadan", 7.3775, 3.9470),
    OfflineCityLandmark("Enugu", 6.4584, 7.5464),
    OfflineCityLandmark("Kano", 12.0022, 8.5920),
    OfflineCityLandmark("Benin City", 6.3350, 5.6037),
    OfflineCityLandmark("Kaduna", 10.5105, 7.4165)
)

// Simplified Nigeria border polygon for clean offline vector map fallback
private val NIGERIA_BORDER_POINTS = listOf(
    13.70 to 4.10,
    13.85 to 5.45,
    13.20 to 7.80,
    13.65 to 13.45,
    12.40 to 14.35,
    10.40 to 13.35,
    8.60 to 12.15,
    6.70 to 9.85,
    4.95 to 8.55,
    4.30 to 6.20,
    5.40 to 5.05,
    6.35 to 2.75,
    9.10 to 2.70,
    11.75 to 3.60
)

data class MapFocusTarget(
    val id: String,
    val label: String,
    val lat: Double,
    val lng: Double,
    val zoom: Float,
    val trigger: Int
)

@Composable
fun InteractiveNigeriaMap(
    facilities: List<Facility>,
    userLat: Double?,
    userLng: Double?,
    selectedFacility: Facility?,
    routeDestination: Facility?,
    mapMode: MapViewMode,
    recenterTrigger: Int,
    hasLocationPermission: Boolean = false,
    isOfflineMode: Boolean = false,
    saveTilesToDisk: Boolean = true,
    focusTarget: MapFocusTarget? = null,
    zoomRequest: Pair<Int, Float>? = null,
    onFacilitySelected: (Facility) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val hasValidMapsApiKey = remember { GoogleMapsConfig.isValidApiKey(BuildConfig.GOOGLE_MAPS_API_KEY) }
    val hasPlayServices = remember(context) {
        try {
            GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context) == ConnectionResult.SUCCESS
        } catch (_: Exception) {
            false
        }
    }

    var forceFallbackMap by remember { mutableStateOf(false) }

    if (!isOfflineMode && hasValidMapsApiKey && hasPlayServices && !forceFallbackMap) {
        NativeGoogleNigeriaMap(
            facilities = facilities,
            userLat = userLat,
            userLng = userLng,
            selectedFacility = selectedFacility,
            routeDestination = routeDestination,
            mapMode = mapMode,
            recenterTrigger = recenterTrigger,
            hasLocationPermission = hasLocationPermission,
            focusTarget = focusTarget,
            zoomRequest = zoomRequest,
            onFacilitySelected = onFacilitySelected,
            onSwitchToFallback = { forceFallbackMap = true },
            modifier = modifier
        )
    } else {
        Box(modifier = modifier) {
            OfflineFallbackNigeriaMap(
                facilities = facilities,
                userLat = userLat,
                userLng = userLng,
                selectedFacility = selectedFacility,
                routeDestination = routeDestination,
                mapMode = mapMode,
                recenterTrigger = recenterTrigger,
                isOfflineMode = isOfflineMode,
                saveTilesToDisk = saveTilesToDisk,
                focusTarget = focusTarget,
                zoomRequest = zoomRequest,
                onFacilitySelected = onFacilitySelected,
                modifier = Modifier.fillMaxSize()
            )

            if (!isOfflineMode && (forceFallbackMap || !hasValidMapsApiKey || !hasPlayServices)) {
                val noticeText = when {
                    forceFallbackMap -> "Fallback map • Tap to retry Google Maps"
                    !hasValidMapsApiKey -> "Add GOOGLE_MAPS_API_KEY in Secrets for Google Maps"
                    else -> "Fallback map • Play Services unavailable"
                }
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                        .then(
                            if (forceFallbackMap) {
                                Modifier.clickable { forceFallbackMap = false }
                            } else {
                                Modifier
                            }
                        )
                        .testTag("google_maps_fallback_notice")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = noticeText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NativeGoogleNigeriaMap(
    facilities: List<Facility>,
    userLat: Double?,
    userLng: Double?,
    selectedFacility: Facility?,
    routeDestination: Facility?,
    mapMode: MapViewMode,
    recenterTrigger: Int,
    hasLocationPermission: Boolean,
    focusTarget: MapFocusTarget?,
    zoomRequest: Pair<Int, Float>?,
    onFacilitySelected: (Facility) -> Unit,
    onSwitchToFallback: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(
            LatLng(NIGERIA_CENTER_LAT, NIGERIA_CENTER_LNG),
            INITIAL_NIGERIA_ZOOM
        )
    }
    var isSdkReady by remember { mutableStateOf(false) }
    var isMapLoaded by remember { mutableStateOf(false) }
    var showTileFallbackHint by remember { mutableStateOf(false) }
    var hasCenteredOnUser by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        runCatching {
            MapsInitializer.initialize(context.applicationContext, MapsInitializer.Renderer.LATEST) {
                isSdkReady = true
            }
        }
    }

    LaunchedEffect(isMapLoaded) {
        if (isMapLoaded) {
            showTileFallbackHint = false
        } else {
            delay(6000L)
            if (!isMapLoaded) {
                showTileFallbackHint = true
            }
        }
    }

    val isCameraReady = isSdkReady || isMapLoaded

    LaunchedEffect(isCameraReady, userLat, userLng, recenterTrigger) {
        if (!isCameraReady) return@LaunchedEffect
        if (userLat != null && userLng != null && (hasCenteredOnUser == 0 || recenterTrigger > 0)) {
            hasCenteredOnUser = 1
            runCatching {
                cameraPositionState.animate(
                    update = CameraUpdateFactory.newLatLngZoom(LatLng(userLat, userLng), 13.8f),
                    durationMs = 650
                )
            }
        }
    }

    LaunchedEffect(isCameraReady, focusTarget?.trigger) {
        if (!isCameraReady) return@LaunchedEffect
        focusTarget?.let { target ->
            runCatching {
                cameraPositionState.animate(
                    update = CameraUpdateFactory.newLatLngZoom(LatLng(target.lat, target.lng), target.zoom),
                    durationMs = 600
                )
            }
        }
    }

    LaunchedEffect(isCameraReady, zoomRequest?.first) {
        if (!isCameraReady) return@LaunchedEffect
        zoomRequest?.let { (_, delta) ->
            val targetZoom = (cameraPositionState.position.zoom + delta).coerceIn(5.2f, 19.0f)
            runCatching {
                cameraPositionState.animate(
                    update = CameraUpdateFactory.zoomTo(targetZoom),
                    durationMs = 250
                )
            }
        }
    }

    LaunchedEffect(isCameraReady, mapMode) {
        if (!isCameraReady) return@LaunchedEffect
        val currentPos = cameraPositionState.position
        val desiredTilt = if (mapMode == MapViewMode.EARTH_3D) 52f else 0f
        val desiredZoom = if (mapMode == MapViewMode.EARTH_3D && currentPos.zoom < 16f) 16.2f else currentPos.zoom
        if (currentPos.tilt != desiredTilt || currentPos.zoom != desiredZoom) {
            val nextCam = CameraPosition.Builder(currentPos)
                .tilt(desiredTilt)
                .zoom(desiredZoom)
                .build()
            runCatching {
                cameraPositionState.animate(
                    update = CameraUpdateFactory.newCameraPosition(nextCam),
                    durationMs = 550
                )
            }
        }
    }

    LaunchedEffect(isCameraReady, selectedFacility?.id) {
        if (!isCameraReady) return@LaunchedEffect
        selectedFacility?.let { fac ->
            runCatching {
                cameraPositionState.animate(
                    update = CameraUpdateFactory.newLatLngZoom(LatLng(fac.latitude, fac.longitude), 15.2f),
                    durationMs = 500
                )
            }
        }
    }

    val mapProperties = remember(mapMode, hasLocationPermission) {
        MapProperties(
            isBuildingEnabled = mapMode == MapViewMode.EARTH_3D,
            isMyLocationEnabled = hasLocationPermission,
            mapType = when (mapMode) {
                MapViewMode.STANDARD_2D -> MapType.NORMAL
                MapViewMode.SATELLITE, MapViewMode.EARTH_3D -> MapType.HYBRID
            }
        )
    }

    val uiSettings = remember {
        MapUiSettings(
            compassEnabled = true,
            myLocationButtonEnabled = false,
            zoomControlsEnabled = false,
            mapToolbarEnabled = false,
            tiltGesturesEnabled = true,
            rotationGesturesEnabled = true
        )
    }

    Box(modifier = modifier) {
        GoogleMap(
            modifier = Modifier
                .fillMaxSize()
                .testTag("google_maps_view"),
            cameraPositionState = cameraPositionState,
            properties = mapProperties,
            uiSettings = uiSettings,
            contentPadding = PaddingValues(start = 72.dp, bottom = 10.dp),
            onMapLoaded = { isMapLoaded = true }
        ) {
            if (isCameraReady) {
                facilities.forEach { facility ->
                    val isRouteDest = routeDestination?.id == facility.id
                    val isSelected = selectedFacility?.id == facility.id
                    val hue = when {
                        isRouteDest -> BitmapDescriptorFactory.HUE_RED
                        isSelected -> BitmapDescriptorFactory.HUE_AZURE
                        facility.type == FacilityType.HOSPITAL || facility.type == FacilityType.SPECIALIST_CENTER ->
                            BitmapDescriptorFactory.HUE_VIOLET
                        facility.type == FacilityType.PHARMACY -> BitmapDescriptorFactory.HUE_GREEN
                        else -> BitmapDescriptorFactory.HUE_BLUE
                    }
                    val markerIcon = remember(hue) {
                        runCatching { BitmapDescriptorFactory.defaultMarker(hue) }.getOrNull()
                    }
                    val markerState = remember(facility.id, facility.latitude, facility.longitude) {
                        MarkerState(position = LatLng(facility.latitude, facility.longitude))
                    }

                    Marker(
                        state = markerState,
                        title = facility.name,
                        snippet = "${facility.type.displayName} • ${facility.state}",
                        icon = markerIcon,
                        onClick = {
                            onFacilitySelected(facility)
                            true
                        }
                    )
                }

                if (routeDestination != null) {
                    val startLat = userLat ?: NIGERIA_CENTER_LAT
                    val startLng = userLng ?: NIGERIA_CENTER_LNG
                    Polyline(
                        points = listOf(
                            LatLng(startLat, startLng),
                            LatLng(routeDestination.latitude, routeDestination.longitude)
                        ),
                        color = IndigoPrimary,
                        width = 12f,
                        geodesic = true
                    )
                }
            }
        }

        if (showTileFallbackHint) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                shadowElevation = 5.dp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
                    .clickable(onClick = onSwitchToFallback)
                    .testTag("google_maps_auth_fallback_chip")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Map key unauthorized • Use Fallback Map",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun OfflineFallbackNigeriaMap(
    facilities: List<Facility>,
    userLat: Double?,
    userLng: Double?,
    selectedFacility: Facility?,
    routeDestination: Facility?,
    mapMode: MapViewMode,
    recenterTrigger: Int,
    isOfflineMode: Boolean = false,
    saveTilesToDisk: Boolean = true,
    focusTarget: MapFocusTarget? = null,
    zoomRequest: Pair<Int, Float>? = null,
    onFacilitySelected: (Facility) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()

    val cameraLat = remember { Animatable(NIGERIA_CENTER_LAT.toFloat()) }
    val cameraLng = remember { Animatable(NIGERIA_CENTER_LNG.toFloat()) }
    val cameraZoom = remember { Animatable(INITIAL_NIGERIA_ZOOM) }
    var hasCenteredOnUser by remember { mutableIntStateOf(0) }

    LaunchedEffect(userLat, userLng, recenterTrigger) {
        if (userLat != null && userLng != null && (hasCenteredOnUser == 0 || recenterTrigger > 0)) {
            hasCenteredOnUser = 1
            launch { cameraLat.animateTo(userLat.toFloat(), tween(650)) }
            launch { cameraLng.animateTo(userLng.toFloat(), tween(650)) }
            launch { cameraZoom.animateTo(13.8f, tween(650)) }
        }
    }

    LaunchedEffect(focusTarget?.trigger) {
        focusTarget?.let { target ->
            launch { cameraLat.animateTo(target.lat.toFloat(), tween(600)) }
            launch { cameraLng.animateTo(target.lng.toFloat(), tween(600)) }
            launch { cameraZoom.animateTo(target.zoom, tween(600)) }
        }
    }

    LaunchedEffect(zoomRequest?.first) {
        zoomRequest?.let { (_, delta) ->
            val targetZ = (cameraZoom.value + delta).coerceIn(5.2f, 18.0f)
            cameraZoom.animateTo(targetZ, tween(250))
        }
    }

    LaunchedEffect(mapMode) {
        if (mapMode == MapViewMode.EARTH_3D && cameraZoom.value < 16f) {
            cameraZoom.animateTo(16.2f, tween(600))
        }
    }

    LaunchedEffect(selectedFacility?.id) {
        selectedFacility?.let { fac ->
            launch { cameraLat.animateTo(fac.latitude.toFloat(), tween(500)) }
            launch { cameraLng.animateTo(fac.longitude.toFloat(), tween(500)) }
            launch { cameraZoom.animateTo(15.2f, tween(500)) }
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "gps_pulse")
    val pulseRadius by pulseTransition.animateFloat(
        initialValue = 11f,
        targetValue = 26f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_radius"
    )
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_alpha"
    )

    val loadedTiles = remember { mutableStateMapOf<String, ImageBitmap>() }
    val tileSizePx = 256f * density.density

    BoxWithConstraints(
        modifier = modifier
            .background(
                if (mapMode == MapViewMode.SATELLITE) Color(0xFF102030)
                else Color(0xFFE3E9FA)
            )
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = {
                        scope.launch {
                            val nextZ = (cameraZoom.value + 1.4f).coerceIn(5.2f, 18.0f)
                            cameraZoom.animateTo(nextZ, tween(260))
                        }
                    }
                )
            }
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    scope.launch {
                        val currentZ = cameraZoom.value
                        val newZ = (currentZ + (ln(zoom.toDouble()) / ln(2.0)).toFloat())
                            .coerceIn(5.2f, 18.0f)
                        cameraZoom.snapTo(newZ)

                        val worldSize = tileSizePx * 2f.pow(newZ)
                        val curX = lngToNormX(cameraLng.value.toDouble()) * worldSize
                        val curY = latToNormY(cameraLat.value.toDouble()) * worldSize
                        val nextX = (curX - pan.x).coerceIn(0.0, worldSize.toDouble())
                        val nextY = (curY - pan.y).coerceIn(0.0, worldSize.toDouble())

                        val nextLng = normXToLng(nextX / worldSize).toFloat()
                        val nextLat = normYToLat(nextY / worldSize).coerceIn(-80.0, 80.0).toFloat()
                        cameraLng.snapTo(nextLng)
                        cameraLat.snapTo(nextLat)
                    }
                }
            }
    ) {
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }

        val z = cameraZoom.value
        val intZoom = floor(z).toInt().coerceIn(5, 18)
        val scaleForZoom = 2f.pow(z - intZoom)
        val effectiveTilePx = tileSizePx * scaleForZoom
        val numTiles = 1 shl intZoom

        val centerNormX = lngToNormX(cameraLng.value.toDouble())
        val centerNormY = latToNormY(cameraLat.value.toDouble())
        val centerWorldX = centerNormX * numTiles * effectiveTilePx
        val centerWorldY = centerNormY * numTiles * effectiveTilePx

        val minTileX = floor((centerWorldX - widthPx / 2f) / effectiveTilePx).toInt().coerceIn(0, numTiles - 1)
        val maxTileX = floor((centerWorldX + widthPx / 2f) / effectiveTilePx).toInt().coerceIn(0, numTiles - 1)
        val minTileY = floor((centerWorldY - heightPx / 2f) / effectiveTilePx).toInt().coerceIn(0, numTiles - 1)
        val maxTileY = floor((centerWorldY + heightPx / 2f) / effectiveTilePx).toInt().coerceIn(0, numTiles - 1)

        LaunchedEffect(mapMode, intZoom, minTileX, maxTileX, minTileY, maxTileY, isOfflineMode, saveTilesToDisk) {
            val currentPrefix = "${mapMode.name}/$intZoom/"
            for (tx in minTileX..maxTileX) {
                for (ty in minTileY..maxTileY) {
                    val key = "$currentPrefix$tx/$ty"
                    if (!loadedTiles.containsKey(key)) {
                        launch {
                            MapTileLoader.loadTile(
                                context = context,
                                mode = mapMode,
                                z = intZoom,
                                x = tx,
                                y = ty,
                                allowNetwork = !isOfflineMode,
                                saveToDisk = saveTilesToDisk
                            )?.let { bmp ->
                                if (loadedTiles.size >= 120) {
                                    val victim = loadedTiles.keys.firstOrNull { !it.startsWith(currentPrefix) }
                                        ?: loadedTiles.keys.firstOrNull()
                                    if (victim != null) {
                                        loadedTiles.remove(victim)
                                    }
                                }
                                loadedTiles[key] = bmp
                            }
                        }
                    }
                }
            }
        }

        val tiltModifier = if (mapMode == MapViewMode.EARTH_3D) {
            Modifier.graphicsLayer {
                rotationX = 42f
                scaleX = 1.18f
                scaleY = 1.18f
                cameraDistance = 18f * density.density
            }
        } else {
            Modifier
        }

        Box(modifier = Modifier.matchParentSize().then(tiltModifier)) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val isSat = mapMode == MapViewMode.SATELLITE
                val gridColor = if (isSat) {
                    Color.White.copy(alpha = 0.08f)
                } else {
                    Color(0xFFC5CEE8).copy(alpha = 0.45f)
                }
                val step = 64f
                var gx = 0f
                while (gx < size.width) {
                    drawLine(gridColor, Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 1f)
                    gx += step
                }
                var gy = 0f
                while (gy < size.height) {
                    drawLine(gridColor, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1f)
                    gy += step
                }

                // Offline Vector Base Map (Nigeria outline + major city labels when tiles aren't loaded)
                drawOfflineVectorBase(
                    textMeasurer = textMeasurer,
                    isSatellite = isSat,
                    numTiles = numTiles,
                    tilePx = effectiveTilePx,
                    centerWorldX = centerWorldX,
                    centerWorldY = centerWorldY,
                    viewportW = size.width,
                    viewportH = size.height
                )

                for (tx in minTileX..maxTileX) {
                    for (ty in minTileY..maxTileY) {
                        val key = "${mapMode.name}/$intZoom/$tx/$ty"
                        val tile = loadedTiles[key]
                        if (tile != null) {
                            val left = (tx * effectiveTilePx - centerWorldX + size.width / 2f).roundToInt()
                            val top = (ty * effectiveTilePx - centerWorldY + size.height / 2f).roundToInt()
                            val tileDrawSize = effectiveTilePx.roundToInt() + 1
                            drawImage(
                                image = tile,
                                dstOffset = IntOffset(left, top),
                                dstSize = IntSize(tileDrawSize, tileDrawSize)
                            )
                        }
                    }
                }

                if (routeDestination != null) {
                    val startLat = userLat ?: NIGERIA_CENTER_LAT
                    val startLng = userLng ?: NIGERIA_CENTER_LNG
                    val startPx = latLngToScreen(
                        startLat, startLng, numTiles, effectiveTilePx, centerWorldX, centerWorldY, size.width, size.height
                    )
                    val endPx = latLngToScreen(
                        routeDestination.latitude, routeDestination.longitude,
                        numTiles, effectiveTilePx, centerWorldX, centerWorldY, size.width, size.height
                    )
                    drawLine(
                        color = IndigoPrimary.copy(alpha = 0.35f),
                        start = startPx,
                        end = endPx,
                        strokeWidth = 16f
                    )
                    drawLine(
                        color = IndigoPrimary,
                        start = startPx,
                        end = endPx,
                        strokeWidth = 7f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(22f, 12f), 0f)
                    )
                }

                if (userLat != null && userLng != null) {
                    val userPx = latLngToScreen(
                        userLat, userLng, numTiles, effectiveTilePx, centerWorldX, centerWorldY, size.width, size.height
                    )
                    drawCircle(
                        color = InfoBlue.copy(alpha = pulseAlpha),
                        radius = pulseRadius * density.density,
                        center = userPx
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 8f * density.density,
                        center = userPx
                    )
                    drawCircle(
                        color = InfoBlue,
                        radius = 5.5f * density.density,
                        center = userPx
                    )
                }
            }

            // Crisp Teardrop Map Pins matching care.isabi.cloud (with 48dp accessible hit box)
            facilities.forEach { facility ->
                val screenPos = latLngToScreen(
                    facility.latitude, facility.longitude,
                    numTiles, effectiveTilePx, centerWorldX, centerWorldY, widthPx, heightPx
                )
                if (screenPos.x in -100f..(widthPx + 100f) && screenPos.y in -100f..(heightPx + 100f)) {
                    val isSelected = selectedFacility?.id == facility.id || routeDestination?.id == facility.id
                    val touchBoxPx = with(density) { 48.dp.toPx() }
                    val pinW = if (isSelected) 34.dp else 28.dp
                    val pinH = if (isSelected) 44.dp else 36.dp
                    val pinColor = if (routeDestination?.id == facility.id) EmergencyRed else IndigoPrimary

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (screenPos.x - touchBoxPx / 2f).roundToInt(),
                                    (screenPos.y - touchBoxPx * 0.78f).roundToInt()
                                )
                            }
                            .size(48.dp)
                            .clickable { onFacilitySelected(facility) }
                            .testTag("map_pin_${facility.id}")
                    ) {
                        TeardropPin(
                            color = pinColor,
                            isSelected = isSelected,
                            modifier = Modifier.size(width = pinW, height = pinH)
                        )
                    }

                    if (isSelected) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                            shadowElevation = 4.dp,
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        (screenPos.x - with(density) { 75.dp.toPx() }).roundToInt(),
                                        (screenPos.y + with(density) { 10.dp.toPx() }).roundToInt()
                                    )
                                }
                                .widthIn(max = 160.dp)
                        ) {
                            Text(
                                text = facility.name,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawOfflineVectorBase(
    textMeasurer: TextMeasurer,
    isSatellite: Boolean,
    numTiles: Int,
    tilePx: Float,
    centerWorldX: Double,
    centerWorldY: Double,
    viewportW: Float,
    viewportH: Float
) {
    val borderPath = Path()
    NIGERIA_BORDER_POINTS.forEachIndexed { idx, (lat, lng) ->
        val pt = latLngToScreen(lat, lng, numTiles, tilePx, centerWorldX, centerWorldY, viewportW, viewportH)
        if (idx == 0) borderPath.moveTo(pt.x, pt.y) else borderPath.lineTo(pt.x, pt.y)
    }
    borderPath.close()

    drawPath(
        path = borderPath,
        color = if (isSatellite) Color(0xFF1A2F44) else Color(0xFFEEF2FC)
    )
    drawPath(
        path = borderPath,
        color = if (isSatellite) Color.White.copy(alpha = 0.28f) else IndigoPrimary.copy(alpha = 0.30f),
        style = Stroke(width = 3f)
    )

    val labelStyle = TextStyle(
        color = if (isSatellite) Color.White.copy(alpha = 0.7f) else Color(0xFF4B5B88),
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold
    )
    val dotColor = if (isSatellite) Color.White.copy(alpha = 0.55f) else IndigoPrimary.copy(alpha = 0.50f)

    OFFLINE_NIGERIA_LANDMARKS.forEach { city ->
        val pt = latLngToScreen(city.lat, city.lng, numTiles, tilePx, centerWorldX, centerWorldY, viewportW, viewportH)
        if (pt.x in -60f..(viewportW + 60f) && pt.y in -60f..(viewportH + 60f)) {
            drawCircle(color = dotColor, radius = 5f, center = pt)
            val measured = textMeasurer.measure(text = city.name, style = labelStyle)
            drawText(
                textLayoutResult = measured,
                topLeft = Offset(pt.x + 8f, pt.y - measured.size.height / 2f)
            )
        }
    }
}

@Composable
private fun TeardropPin(
    color: Color,
    isSelected: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val r = w * 0.46f
        val cx = w * 0.5f
        val cy = r + w * 0.04f

        val pinPath = Path().apply {
            moveTo(cx, h * 0.96f)
            cubicTo(cx - w * 0.20f, h * 0.72f, cx - r, cy + r * 0.55f, cx - r, cy)
            cubicTo(cx - r, cy - r * 0.92f, cx + r, cy - r * 0.92f, cx + r, cy)
            cubicTo(cx + r, cy + r * 0.55f, cx + w * 0.20f, h * 0.72f, cx, h * 0.96f)
            close()
        }

        // Soft drop shadow beneath tip
        drawCircle(
            color = Color.Black.copy(alpha = 0.18f),
            radius = w * 0.22f,
            center = Offset(cx, h * 0.95f)
        )
        drawPath(pinPath, color = color)
        if (isSelected) {
            drawPath(pinPath, color = Color.White, style = Stroke(width = w * 0.09f))
        }
        drawCircle(
            color = Color.White,
            radius = r * 0.50f,
            center = Offset(cx, cy)
        )
    }
}

private fun lngToNormX(lng: Double): Double = (lng + 180.0) / 360.0

private fun latToNormY(lat: Double): Double {
    val rad = Math.toRadians(lat.coerceIn(-85.0, 85.0))
    return (1.0 - asinh(tan(rad)) / PI) / 2.0
}

private fun normXToLng(normX: Double): Double = normX * 360.0 - 180.0

private fun normYToLat(normY: Double): Double {
    val n = PI * (1.0 - 2.0 * normY)
    return Math.toDegrees(atan(sinh(n)))
}

private fun latLngToScreen(
    lat: Double,
    lng: Double,
    numTiles: Int,
    tilePx: Float,
    centerWorldX: Double,
    centerWorldY: Double,
    viewportW: Float,
    viewportH: Float
): Offset {
    val wx = lngToNormX(lng) * numTiles * tilePx
    val wy = latToNormY(lat) * numTiles * tilePx
    return Offset(
        x = (wx - centerWorldX + viewportW / 2f).toFloat(),
        y = (wy - centerWorldY + viewportH / 2f).toFloat()
    )
}
