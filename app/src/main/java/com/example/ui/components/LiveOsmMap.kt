package com.example.ui.components

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.RectF
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.animation.LinearInterpolator
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.ActiveDriver
import com.example.data.Ride
import com.example.geo.CityPlace
import com.example.geo.GeoHash
import com.example.geo.LatLng
import com.example.geo.ServiceArea
import com.example.ui.theme.CoalBorder
import com.example.ui.theme.CoalCard
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.EmberOrangeGlow
import com.example.ui.theme.LocalMotionConfig
import com.example.ui.theme.MapGround
import com.example.ui.theme.TextSecondary
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng as MlLatLng
import org.maplibre.android.geometry.LatLngBounds as MlLatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.FillExtrusionLayer
import org.maplibre.android.style.layers.FillLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point
import org.maplibre.geojson.Polygon
import kotlin.math.abs

enum class MapPickTarget {
    NONE,
    PICKUP,
    DROPOFF,
    HOME,
    WORK
}

/**
 * Centralized OpenFreeMap / MapLibre style configuration so switching between public
 * OpenFreeMap vector tiles and a self-hosted Planetiler/OpenFreeMap endpoint is a 1-line change.
 */
object CargoMapStyleConfig {
    var darkStyleUrl: String = "https://tiles.openfreemap.org/styles/dark"
    var lightStyleUrl: String = "https://tiles.openfreemap.org/styles/liberty"

    fun styleUrl(useDarkTiles: Boolean): String =
        if (useDarkTiles) darkStyleUrl else lightStyleUrl

    fun fallbackStyleJson(useDarkTiles: Boolean): String {
        val bg = if (useDarkTiles) "#0E1014" else "#F2F4F8"
        return """
            {
              "version": 8,
              "name": "cargo-offline-fallback",
              "sources": {},
              "layers": [
                {
                  "id": "background",
                  "type": "background",
                  "paint": { "background-color": "$bg" }
                }
              ]
            }
        """.trimIndent()
    }
}

private object MapLayerIds {
    const val BUILDINGS_3D_LAYER = "cargo-3d-buildings"

    const val SERVICE_ZONE_SOURCE = "cargo-service-zone-src"
    const val SERVICE_ZONE_FILL = "cargo-service-zone-fill"
    const val SERVICE_ZONE_LINE = "cargo-service-zone-line"

    const val HEX_GRID_SOURCE = "cargo-hex-grid-src"
    const val HEX_GRID_FILL = "cargo-hex-grid-fill"
    const val HEX_GRID_LINE = "cargo-hex-grid-line"

    const val ALT_ROUTE_SOURCE = "cargo-alt-route-src"
    const val ALT_ROUTE_LINE = "cargo-alt-route-line"

    const val MAIN_ROUTE_SOURCE = "cargo-main-route-src"
    const val MAIN_ROUTE_HALO = "cargo-main-route-halo"
    const val MAIN_ROUTE_CORE = "cargo-main-route-core"

    const val APPROACH_ROUTE_SOURCE = "cargo-approach-route-src"
    const val APPROACH_ROUTE_HALO = "cargo-approach-route-halo"
    const val APPROACH_ROUTE_CORE = "cargo-approach-route-core"

    const val LANDMARKS_SOURCE = "cargo-landmarks-src"
    const val LANDMARKS_LAYER = "cargo-landmarks-layer"

    const val RADAR_SOURCE = "cargo-radar-src"
    const val RADAR_LAYER = "cargo-radar-layer"

    const val NEARBY_DRIVERS_SOURCE = "cargo-nearby-drivers-src"
    const val NEARBY_DRIVERS_LAYER = "cargo-nearby-drivers-layer"

    const val USER_SOURCE = "cargo-user-src"
    const val USER_LAYER = "cargo-user-layer"

    const val PINS_SOURCE = "cargo-pins-src"
    const val PINS_LAYER = "cargo-pins-layer"

    const val ACTIVE_DRIVER_SOURCE = "cargo-active-driver-src"
    const val ACTIVE_DRIVER_LAYER = "cargo-active-driver-layer"
}

private object MapIconIds {
    const val USER_PIN = "cargo_icon_user"
    const val PICKUP_PIN = "cargo_icon_pickup"
    const val DROPOFF_PIN = "cargo_icon_dropoff"
    const val RADAR_PIN = "cargo_icon_radar"
    const val NEARBY_CAR = "cargo_icon_nearby_car"
    const val ACTIVE_DRIVER_ARROW = "cargo_icon_driver_arrow"
    const val LANDMARK_HUB = "cargo_icon_lm_hub"
    const val LANDMARK_EDU = "cargo_icon_lm_edu"
    const val LANDMARK_MALL = "cargo_icon_lm_mall"
    const val LANDMARK_HEALTH = "cargo_icon_lm_health"
}

private class MapControllerState {
    var map: MapLibreMap? = null
    var loadedDarkStyle: Boolean? = null
    var usingFallbackStyle: Boolean = false
    var isDestroyed: Boolean = false

    var currentUserAnimated: LatLng? = null
    var userAnimator: ValueAnimator? = null

    var currentDriverAnimated: LatLng? = null
    var currentDriverBearingAnimated: Double = 0.0
    var driverAnimator: ValueAnimator? = null
    var onTouchInteractionChanged: ((Boolean) -> Unit)? = null
    val touchHandler = Handler(Looper.getMainLooper())
}

@Composable
fun LiveOsmMap(
    pickup: LatLng?,
    dropoff: LatLng?,
    driverPosition: LatLng?,
    driverBearing: Double = 0.0,
    routePoints: List<LatLng> = emptyList(),
    alternativeRoutePoints: List<List<LatLng>> = emptyList(),
    approachRoutePoints: List<LatLng> = emptyList(),
    nearbyDrivers: List<ActiveDriver> = emptyList(),
    radarRides: List<Ride> = emptyList(),
    showGeohashGrid: Boolean = false,
    isSearchingDrivers: Boolean = false,
    userLocation: LatLng = GeoHash.DEFAULT_CITY_CENTER,
    useDarkTiles: Boolean = true,
    pickTarget: MapPickTarget = MapPickTarget.NONE,
    canQuickTapMap: Boolean = false,
    fitTrigger: Int = 0,
    recenterTrigger: Int = 0,
    attributionBottomPadding: Dp = 6.dp,
    onMapInteractionChanged: (Boolean) -> Unit = {},
    onMapTap: (LatLng) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnMapTap by rememberUpdatedState(onMapTap)
    val currentOnMapInteractionChanged by rememberUpdatedState(onMapInteractionChanged)
    val currentPickTarget by rememberUpdatedState(pickTarget)
    val currentCanQuickTapMap by rememberUpdatedState(canQuickTapMap)
    val currentUseDarkTiles by rememberUpdatedState(useDarkTiles)
    val motionConfig = LocalMotionConfig.current

    var tappedPoiCallout by remember { mutableStateOf<Pair<String, String>?>(null) }

    // Latest snapshot references for async style completion
    val latestPickup by rememberUpdatedState(pickup)
    val latestDropoff by rememberUpdatedState(dropoff)
    val latestDriverPos by rememberUpdatedState(driverPosition)
    val latestDriverBearing by rememberUpdatedState(driverBearing)
    val latestMainRoute by rememberUpdatedState(routePoints)
    val latestAltRoutes by rememberUpdatedState(alternativeRoutePoints)
    val latestApproachRoute by rememberUpdatedState(approachRoutePoints)
    val latestNearbyDrivers by rememberUpdatedState(nearbyDrivers)
    val latestRadarRides by rememberUpdatedState(radarRides)
    val latestShowGrid by rememberUpdatedState(showGeohashGrid)
    val latestUserLoc by rememberUpdatedState(userLocation)

    remember(context) {
        MapLibre.getInstance(context.applicationContext)
        true
    }

    val bitmaps = remember(context) {
        MapMarkerBitmaps(
            userPin = createCirclePinBitmap(context, 0xFFFF5A1F.toInt(), 0x44FF5A1F, 28),
            pickupPin = createPickupBadgeBitmap(context),
            dropoffPin = createFlagBadgeBitmap(context),
            radarPin = createCirclePinBitmap(context, 0xFFFF7A4A.toInt(), 0x55FF5A1F, 26),
            nearbyCar = createCarBitmap(context, 0xFF22C55E.toInt()),
            activeDriverArrow = createDriverArrowBitmap(context),
            landmarkHub = createLandmarkPinBitmap(context, 0xFF3B82F6.toInt(), "★"),
            landmarkEdu = createLandmarkPinBitmap(context, 0xFFA855F7.toInt(), "U"),
            landmarkMall = createLandmarkPinBitmap(context, 0xFFF59E0B.toInt(), "M"),
            landmarkHealth = createLandmarkPinBitmap(context, 0xFF10B981.toInt(), "+")
        )
    }

    val controller = remember { MapControllerState() }
    SideEffect {
        controller.onTouchInteractionChanged = currentOnMapInteractionChanged
    }

    val mapView = remember(context) {
        val touchSlop = ViewConfiguration.get(context).scaledTouchSlop.toFloat()
        object : MapView(context) {
            private var pointerDown = false
            private var isInteracting = false
            private var downX = 0f
            private var downY = 0f

            private val holdRunnable = Runnable {
                if (pointerDown && !isInteracting) {
                    isInteracting = true
                    controller.onTouchInteractionChanged?.invoke(true)
                }
            }
            private val releaseRunnable = Runnable {
                if (!pointerDown && isInteracting) {
                    isInteracting = false
                    controller.onTouchInteractionChanged?.invoke(false)
                }
            }

            override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
                when (ev.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        pointerDown = true
                        downX = ev.x
                        downY = ev.y
                        controller.touchHandler.removeCallbacks(releaseRunnable)
                        controller.touchHandler.removeCallbacks(holdRunnable)
                        controller.touchHandler.postDelayed(holdRunnable, 75L)
                    }
                    MotionEvent.ACTION_POINTER_DOWN -> {
                        pointerDown = true
                        controller.touchHandler.removeCallbacks(releaseRunnable)
                        controller.touchHandler.removeCallbacks(holdRunnable)
                        if (!isInteracting) {
                            isInteracting = true
                            controller.onTouchInteractionChanged?.invoke(true)
                        }
                    }
                    MotionEvent.ACTION_MOVE -> {
                        if (pointerDown && !isInteracting) {
                            val dx = abs(ev.x - downX)
                            val dy = abs(ev.y - downY)
                            if (dx > touchSlop || dy > touchSlop) {
                                controller.touchHandler.removeCallbacks(holdRunnable)
                                isInteracting = true
                                controller.onTouchInteractionChanged?.invoke(true)
                            }
                        }
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        pointerDown = false
                        controller.touchHandler.removeCallbacks(holdRunnable)
                        if (isInteracting) {
                            controller.touchHandler.removeCallbacks(releaseRunnable)
                            controller.touchHandler.postDelayed(releaseRunnable, 95L)
                        }
                    }
                }
                return super.dispatchTouchEvent(ev)
            }
        }.apply {
            onCreate(null)
            setBackgroundColor(android.graphics.Color.parseColor("#0E1014"))
        }
    }

    fun pushAllOverlayData(style: Style) {
        if (!style.isFullyLoaded) return

        // Service Area Boundary
        style.getSourceAs<GeoJsonSource>(MapLayerIds.SERVICE_ZONE_SOURCE)?.setGeoJson(
            buildServiceZoneFeatureCollection()
        )

        // 7-Hex Spatial Grid
        style.getSourceAs<GeoJsonSource>(MapLayerIds.HEX_GRID_SOURCE)?.setGeoJson(
            if (latestShowGrid) buildHexGridFeatureCollection(latestUserLoc)
            else FeatureCollection.fromFeatures(emptyList())
        )

        // Alternative Routes
        style.getSourceAs<GeoJsonSource>(MapLayerIds.ALT_ROUTE_SOURCE)?.setGeoJson(
            buildAlternativeRoutesFeatureCollection(latestAltRoutes)
        )

        // Main Trip Route
        val mainPts = when {
            latestMainRoute.size >= 2 -> latestMainRoute
            latestPickup != null && latestDropoff != null -> listOf(latestPickup!!, latestDropoff!!)
            else -> emptyList()
        }
        style.getSourceAs<GeoJsonSource>(MapLayerIds.MAIN_ROUTE_SOURCE)?.setGeoJson(
            buildLineFeatureCollection(mainPts)
        )

        // Captain Approach Route
        val approachPts = when {
            latestApproachRoute.size >= 2 -> latestApproachRoute
            latestDriverPos != null && latestPickup != null -> listOf(latestDriverPos!!, latestPickup!!)
            else -> emptyList()
        }
        style.getSourceAs<GeoJsonSource>(MapLayerIds.APPROACH_ROUTE_SOURCE)?.setGeoJson(
            buildLineFeatureCollection(approachPts)
        )

        // Zoom-Tiered Landmarks (Cities, Gates, Malls, Hospitals, Universities, Madinaty B1-B12)
        style.getSourceAs<GeoJsonSource>(MapLayerIds.LANDMARKS_SOURCE)?.setGeoJson(
            buildLandmarksFeatureCollection()
        )

        // Radar Rides
        style.getSourceAs<GeoJsonSource>(MapLayerIds.RADAR_SOURCE)?.setGeoJson(
            buildRadarFeatureCollection(latestRadarRides)
        )

        // Nearby Drivers
        style.getSourceAs<GeoJsonSource>(MapLayerIds.NEARBY_DRIVERS_SOURCE)?.setGeoJson(
            buildNearbyDriversFeatureCollection(latestNearbyDrivers)
        )

        // Pickup / Dropoff Pins
        style.getSourceAs<GeoJsonSource>(MapLayerIds.PINS_SOURCE)?.setGeoJson(
            buildPinsFeatureCollection(latestPickup, latestDropoff)
        )

        // User Live Position (initial snap if not animating)
        val userSnap = controller.currentUserAnimated ?: latestUserLoc
        controller.currentUserAnimated = userSnap
        style.getSourceAs<GeoJsonSource>(MapLayerIds.USER_SOURCE)?.setGeoJson(
            buildSinglePointFeatureCollection(userSnap)
        )

        // Active Driver Position (initial snap if not animating)
        val drvTarget = latestDriverPos
        val drvSnap = controller.currentDriverAnimated ?: drvTarget
        if (drvSnap != null) {
            controller.currentDriverAnimated = drvSnap
            style.getSourceAs<GeoJsonSource>(MapLayerIds.ACTIVE_DRIVER_SOURCE)?.setGeoJson(
                buildActiveDriverFeatureCollection(drvSnap, controller.currentDriverBearingAnimated)
            )
        } else {
            controller.currentDriverAnimated = null
            style.getSourceAs<GeoJsonSource>(MapLayerIds.ACTIVE_DRIVER_SOURCE)?.setGeoJson(
                FeatureCollection.fromFeatures(emptyList())
            )
        }
    }

    fun applyStyle(mlMap: MapLibreMap, dark: Boolean, forceFallback: Boolean = false) {
        if (controller.isDestroyed) return
        controller.loadedDarkStyle = dark
        controller.usingFallbackStyle = forceFallback
        val builder = if (forceFallback) {
            Style.Builder().fromJson(CargoMapStyleConfig.fallbackStyleJson(dark))
        } else {
            Style.Builder().fromUri(CargoMapStyleConfig.styleUrl(dark))
        }
        mlMap.setStyle(builder) { style ->
            installCargoStyleLayers(style, bitmaps, dark)
            pushAllOverlayData(style)
        }
    }

    // Initialize MapLibre async controller once
    LaunchedEffect(mapView) {
        mapView.addOnDidFailLoadingMapListener { _ ->
            val mlMap = controller.map ?: return@addOnDidFailLoadingMapListener
            if (!controller.usingFallbackStyle && !controller.isDestroyed) {
                applyStyle(mlMap, currentUseDarkTiles, forceFallback = true)
            }
        }
        mapView.getMapAsync { mlMap ->
            controller.map = mlMap
            mlMap.uiSettings.apply {
                isCompassEnabled = true
                isLogoEnabled = false
                isAttributionEnabled = false
                isRotateGesturesEnabled = true
                isTiltGesturesEnabled = true
                isDoubleTapGesturesEnabled = true
            }
            mlMap.setMinZoomPreference(10.5)
            mlMap.setMaxZoomPreference(19.5)
            mlMap.setPrefetchZoomDelta(0)
            mlMap.setLatLngBoundsForCameraTarget(
                MlLatLngBounds.from(
                    ServiceArea.MAP_SCROLL_MAX_LAT,
                    ServiceArea.MAP_SCROLL_MAX_LNG,
                    ServiceArea.MAP_SCROLL_MIN_LAT,
                    ServiceArea.MAP_SCROLL_MIN_LNG
                )
            )
            val initialCenter = if (ServiceArea.contains(latestUserLoc)) latestUserLoc else ServiceArea.PRIMARY_HUB
            mlMap.cameraPosition = CameraPosition.Builder()
                .target(MlLatLng(initialCenter.lat, initialCenter.lng))
                .zoom(14.0)
                .tilt(0.0)
                .build()

            mlMap.addOnMapClickListener { clickedLatLng ->
                val screenPt = mlMap.projection.toScreenLocation(clickedLatLng)
                val hitFeatures = mlMap.queryRenderedFeatures(
                    screenPt,
                    MapLayerIds.LANDMARKS_LAYER,
                    MapLayerIds.RADAR_LAYER
                )
                if (currentPickTarget != MapPickTarget.NONE || currentCanQuickTapMap) {
                    val tappedCoord = hitFeatures.firstOrNull()?.geometry()?.let { geom ->
                        (geom as? Point)?.let { LatLng(it.latitude(), it.longitude()) }
                    } ?: LatLng(clickedLatLng.latitude, clickedLatLng.longitude)
                    tappedPoiCallout = null
                    currentOnMapTap(tappedCoord)
                    return@addOnMapClickListener true
                }
                val poi = hitFeatures.firstOrNull()
                if (poi != null) {
                    val title = poi.getStringProperty("title").orEmpty()
                    val subtitle = poi.getStringProperty("subtitle").orEmpty()
                    if (title.isNotBlank()) {
                        tappedPoiCallout = title to subtitle
                        return@addOnMapClickListener true
                    }
                }
                tappedPoiCallout = null
                false
            }

            mlMap.addOnMapLongClickListener { clickedLatLng ->
                tappedPoiCallout = null
                currentOnMapTap(LatLng(clickedLatLng.latitude, clickedLatLng.longitude))
                true
            }

            applyStyle(mlMap, currentUseDarkTiles, forceFallback = false)
        }
    }

    // Lifecycle bridge with double-destroy guard
    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> if (!controller.isDestroyed) mapView.onStart()
                Lifecycle.Event.ON_RESUME -> if (!controller.isDestroyed) mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> if (!controller.isDestroyed) mapView.onPause()
                Lifecycle.Event.ON_STOP -> if (!controller.isDestroyed) mapView.onStop()
                Lifecycle.Event.ON_DESTROY -> {
                    if (!controller.isDestroyed) {
                        controller.isDestroyed = true
                        controller.driverAnimator?.cancel()
                        controller.userAnimator?.cancel()
                        mapView.onDestroy()
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        mapView.onStart()
        mapView.onResume()
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            controller.touchHandler.removeCallbacksAndMessages(null)
            controller.onTouchInteractionChanged = null
            controller.driverAnimator?.cancel()
            controller.userAnimator?.cancel()
            if (!controller.isDestroyed) {
                controller.isDestroyed = true
                runCatching { mapView.onPause() }
                runCatching { mapView.onStop() }
                runCatching { mapView.onDestroy() }
            }
        }
    }

    // Switch Day / Night vector styles smoothly
    LaunchedEffect(useDarkTiles) {
        val mlMap = controller.map ?: return@LaunchedEffect
        if (controller.loadedDarkStyle != useDarkTiles) {
            applyStyle(mlMap, useDarkTiles, forceFallback = false)
        }
    }

    // Smoothly animate User GPS marker
    LaunchedEffect(userLocation) {
        val mlMap = controller.map ?: return@LaunchedEffect
        val start = controller.currentUserAnimated ?: userLocation
        if (GeoHash.exactHaversineMeters(start, userLocation) < 2.0) {
            controller.currentUserAnimated = userLocation
            mlMap.style?.takeIf { it.isFullyLoaded }?.getSourceAs<GeoJsonSource>(MapLayerIds.USER_SOURCE)
                ?.setGeoJson(buildSinglePointFeatureCollection(userLocation))
            return@LaunchedEffect
        }
        controller.userAnimator?.cancel()
        controller.userAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 520L
            interpolator = LinearInterpolator()
            addUpdateListener { anim ->
                val t = anim.animatedFraction.toDouble()
                val lat = start.lat + (userLocation.lat - start.lat) * t
                val lng = start.lng + (userLocation.lng - start.lng) * t
                val interp = LatLng(lat, lng)
                controller.currentUserAnimated = interp
                mlMap.style?.takeIf { it.isFullyLoaded }?.getSourceAs<GeoJsonSource>(MapLayerIds.USER_SOURCE)
                    ?.setGeoJson(buildSinglePointFeatureCollection(interp))
            }
            start()
        }
    }

    // Smoothly animate Active Driver marker position & bearing
    LaunchedEffect(driverPosition, driverBearing) {
        val mlMap = controller.map ?: return@LaunchedEffect
        val target = driverPosition
        if (target == null) {
            controller.driverAnimator?.cancel()
            controller.currentDriverAnimated = null
            mlMap.style?.takeIf { it.isFullyLoaded }?.getSourceAs<GeoJsonSource>(MapLayerIds.ACTIVE_DRIVER_SOURCE)
                ?.setGeoJson(FeatureCollection.fromFeatures(emptyList()))
            return@LaunchedEffect
        }
        val start = controller.currentDriverAnimated ?: target
        val startBearing = controller.currentDriverBearingAnimated
        val deltaBearing = shortestBearingDelta(startBearing, driverBearing)
        if (GeoHash.exactHaversineMeters(start, target) < 2.0 && abs(deltaBearing) < 2.0) {
            controller.currentDriverAnimated = target
            controller.currentDriverBearingAnimated = driverBearing
            mlMap.style?.takeIf { it.isFullyLoaded }?.getSourceAs<GeoJsonSource>(MapLayerIds.ACTIVE_DRIVER_SOURCE)
                ?.setGeoJson(buildActiveDriverFeatureCollection(target, driverBearing))
            return@LaunchedEffect
        }
        controller.driverAnimator?.cancel()
        controller.driverAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 580L
            interpolator = LinearInterpolator()
            addUpdateListener { anim ->
                val t = anim.animatedFraction.toDouble()
                val interpPos = LatLng(
                    start.lat + (target.lat - start.lat) * t,
                    start.lng + (target.lng - start.lng) * t
                )
                val interpBearing = ((startBearing + deltaBearing * t) % 360.0 + 360.0) % 360.0
                controller.currentDriverAnimated = interpPos
                controller.currentDriverBearingAnimated = interpBearing
                mlMap.style?.takeIf { it.isFullyLoaded }?.getSourceAs<GeoJsonSource>(MapLayerIds.ACTIVE_DRIVER_SOURCE)
                    ?.setGeoJson(buildActiveDriverFeatureCollection(interpPos, interpBearing))
            }
            start()
        }
    }

    // Update non-animated overlay GeoJson sources cleanly without clearing style
    LaunchedEffect(
        pickup,
        dropoff,
        routePoints,
        alternativeRoutePoints,
        approachRoutePoints,
        nearbyDrivers,
        radarRides,
        showGeohashGrid
    ) {
        val style = controller.map?.style ?: return@LaunchedEffect
        if (style.isFullyLoaded) {
            pushAllOverlayData(style)
        }
    }

    // Explicit camera recenter on user live GPS
    LaunchedEffect(recenterTrigger) {
        if (recenterTrigger > 0) {
            val mlMap = controller.map ?: return@LaunchedEffect
            val target = if (ServiceArea.contains(userLocation)) userLocation else ServiceArea.PRIMARY_HUB
            val update = CameraUpdateFactory.newCameraPosition(
                CameraPosition.Builder()
                    .target(MlLatLng(target.lat, target.lng))
                    .zoom(15.4)
                    .build()
            )
            if (motionConfig.isSimplified) {
                mlMap.moveCamera(update)
            } else {
                mlMap.animateCamera(update, 360)
            }
        }
    }

    // Auto-fit route / pickup / dropoff / driver camera bounds
    LaunchedEffect(fitTrigger) {
        if (fitTrigger > 0) {
            val mlMap = controller.map ?: return@LaunchedEffect
            val pts = buildList {
                if (routePoints.size >= 2) addAll(routePoints)
                if (approachRoutePoints.size >= 2) addAll(approachRoutePoints)
                pickup?.let { add(it) }
                dropoff?.let { add(it) }
                driverPosition?.let { add(it) }
            }
            fitPointsOnMapLibre(mlMap, pts, userLocation, instant = motionConfig.isSimplified)
        }
    }

    Box(modifier = modifier.fillMaxSize().background(MapGround)) {
        AndroidView(
            factory = { mapView },
            update = { _ -> },
            modifier = Modifier.fillMaxSize()
        )

        // Concentric expanding search pulse rings anchored directly to the pickup pin
        if (isSearchingDrivers && pickup != null) {
            PickupSearchPulseOverlay(
                map = controller.map,
                pickup = pickup,
                simplified = motionConfig.isSimplified
            )
        }

        // Optional lightweight POI callout when user taps a landmark/ride pin in browse mode
        AnimatedVisibility(
            visible = tappedPoiCallout != null && pickTarget == MapPickTarget.NONE,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 12.dp, bottom = attributionBottomPadding + 28.dp)
        ) {
            val info = tappedPoiCallout
            if (info != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CoalCard.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, EmberOrange.copy(alpha = 0.6f)),
                    shadowElevation = motionConfig.elevation(6.dp),
                    modifier = Modifier.widthIn(max = 260.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Place,
                            contentDescription = info.first,
                            tint = EmberOrangeGlow,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = info.first,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (info.second.isNotBlank()) {
                                Text(
                                    text = info.second,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        IconButton(onClick = { tappedPoiCallout = null }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close",
                                tint = TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        // OpenStreetMap + OpenFreeMap attribution badge
        Text(
            text = if (controller.usingFallbackStyle) "© OpenStreetMap (Offline)" else "© OpenStreetMap · OpenFreeMap",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = if (useDarkTiles) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.74f) else MaterialTheme.colorScheme.background.copy(alpha = 0.82f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 8.dp, bottom = attributionBottomPadding)
                .background(
                    color = if (useDarkTiles) MaterialTheme.colorScheme.background.copy(alpha = 0.58f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
                    shape = RoundedCornerShape(6.dp)
                )
                .padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

private fun installCargoStyleLayers(style: Style, bitmaps: MapMarkerBitmaps, useDarkTiles: Boolean) {
    style.addImage(MapIconIds.USER_PIN, bitmaps.userPin)
    style.addImage(MapIconIds.PICKUP_PIN, bitmaps.pickupPin)
    style.addImage(MapIconIds.DROPOFF_PIN, bitmaps.dropoffPin)
    style.addImage(MapIconIds.RADAR_PIN, bitmaps.radarPin)
    style.addImage(MapIconIds.NEARBY_CAR, bitmaps.nearbyCar)
    style.addImage(MapIconIds.ACTIVE_DRIVER_ARROW, bitmaps.activeDriverArrow)
    style.addImage(MapIconIds.LANDMARK_HUB, bitmaps.landmarkHub)
    style.addImage(MapIconIds.LANDMARK_EDU, bitmaps.landmarkEdu)
    style.addImage(MapIconIds.LANDMARK_MALL, bitmaps.landmarkMall)
    style.addImage(MapIconIds.LANDMARK_HEALTH, bitmaps.landmarkHealth)

    // 0. 3D Buildings extrusion over OpenFreeMap vector source ("openmaptiles")
    if (style.getSource("openmaptiles") != null && style.getLayer(MapLayerIds.BUILDINGS_3D_LAYER) == null) {
        val extrusion = FillExtrusionLayer(MapLayerIds.BUILDINGS_3D_LAYER, "openmaptiles").apply {
            sourceLayer = "building"
            minZoom = 14.8f
            setProperties(
                PropertyFactory.fillExtrusionColor(
                    android.graphics.Color.parseColor(if (useDarkTiles) "#1E222B" else "#D5DAE3")
                ),
                PropertyFactory.fillExtrusionHeight(
                    Expression.coalesce(Expression.get("render_height"), Expression.literal(10))
                ),
                PropertyFactory.fillExtrusionBase(
                    Expression.coalesce(Expression.get("render_min_height"), Expression.literal(0))
                ),
                PropertyFactory.fillExtrusionOpacity(0.72f)
            )
        }
        style.addLayer(extrusion)
    }

    // 1. Service Area Geofence
    style.addSource(GeoJsonSource(MapLayerIds.SERVICE_ZONE_SOURCE))
    style.addLayer(
        FillLayer(MapLayerIds.SERVICE_ZONE_FILL, MapLayerIds.SERVICE_ZONE_SOURCE).withProperties(
            PropertyFactory.fillColor(android.graphics.Color.parseColor("#FF5A1F")),
            PropertyFactory.fillOpacity(0.05f)
        )
    )
    style.addLayer(
        LineLayer(MapLayerIds.SERVICE_ZONE_LINE, MapLayerIds.SERVICE_ZONE_SOURCE).withProperties(
            PropertyFactory.lineColor(android.graphics.Color.parseColor("#FF5A1F")),
            PropertyFactory.lineWidth(2.4f),
            PropertyFactory.lineOpacity(0.78f),
            PropertyFactory.lineDasharray(arrayOf(4.0f, 2.5f))
        )
    )

    // 2. Hexagonal Grid (Driver Online Mode)
    style.addSource(GeoJsonSource(MapLayerIds.HEX_GRID_SOURCE))
    style.addLayer(
        FillLayer(MapLayerIds.HEX_GRID_FILL, MapLayerIds.HEX_GRID_SOURCE).withProperties(
            PropertyFactory.fillColor(android.graphics.Color.parseColor("#FF5A1F")),
            PropertyFactory.fillOpacity(
                Expression.switchCase(
                    Expression.toBool(Expression.get("isCenter")),
                    Expression.literal(0.06f),
                    Expression.literal(0.02f)
                )
            )
        )
    )
    style.addLayer(
        LineLayer(MapLayerIds.HEX_GRID_LINE, MapLayerIds.HEX_GRID_SOURCE).withProperties(
            PropertyFactory.lineColor(android.graphics.Color.parseColor("#FF5A1F")),
            PropertyFactory.lineWidth(
                Expression.switchCase(
                    Expression.toBool(Expression.get("isCenter")),
                    Expression.literal(2.0f),
                    Expression.literal(1.0f)
                )
            ),
            PropertyFactory.lineOpacity(0.45f)
        )
    )

    // 3. Alternative Routes (subtle comparison line below main route)
    style.addSource(GeoJsonSource(MapLayerIds.ALT_ROUTE_SOURCE))
    style.addLayer(
        LineLayer(MapLayerIds.ALT_ROUTE_LINE, MapLayerIds.ALT_ROUTE_SOURCE).withProperties(
            PropertyFactory.lineColor(android.graphics.Color.parseColor("#94A3B8")),
            PropertyFactory.lineWidth(4.0f),
            PropertyFactory.lineOpacity(0.55f),
            PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
            PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
            PropertyFactory.lineDasharray(arrayOf(2.5f, 1.8f))
        )
    )

    // 4. Main Route (Ember Glow Halo + Crisp Core)
    style.addSource(GeoJsonSource(MapLayerIds.MAIN_ROUTE_SOURCE))
    style.addLayer(
        LineLayer(MapLayerIds.MAIN_ROUTE_HALO, MapLayerIds.MAIN_ROUTE_SOURCE).withProperties(
            PropertyFactory.lineColor(android.graphics.Color.parseColor("#FF5A1F")),
            PropertyFactory.lineWidth(12f),
            PropertyFactory.lineOpacity(0.32f),
            PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
            PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)
        )
    )
    style.addLayer(
        LineLayer(MapLayerIds.MAIN_ROUTE_CORE, MapLayerIds.MAIN_ROUTE_SOURCE).withProperties(
            PropertyFactory.lineColor(android.graphics.Color.parseColor("#FF5A1F")),
            PropertyFactory.lineWidth(5.5f),
            PropertyFactory.lineOpacity(0.96f),
            PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
            PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)
        )
    )

    // 5. Captain Approach Route (Signal Green)
    style.addSource(GeoJsonSource(MapLayerIds.APPROACH_ROUTE_SOURCE))
    style.addLayer(
        LineLayer(MapLayerIds.APPROACH_ROUTE_HALO, MapLayerIds.APPROACH_ROUTE_SOURCE).withProperties(
            PropertyFactory.lineColor(android.graphics.Color.parseColor("#22C55E")),
            PropertyFactory.lineWidth(10f),
            PropertyFactory.lineOpacity(0.28f),
            PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
            PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)
        )
    )
    style.addLayer(
        LineLayer(MapLayerIds.APPROACH_ROUTE_CORE, MapLayerIds.APPROACH_ROUTE_SOURCE).withProperties(
            PropertyFactory.lineColor(android.graphics.Color.parseColor("#22C55E")),
            PropertyFactory.lineWidth(5f),
            PropertyFactory.lineOpacity(0.96f),
            PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
            PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)
        )
    )

    // 6. Zoom-Tiered Cargo Landmarks & Madinaty Hubs
    style.addSource(GeoJsonSource(MapLayerIds.LANDMARKS_SOURCE))
    style.addLayer(
        SymbolLayer(MapLayerIds.LANDMARKS_LAYER, MapLayerIds.LANDMARKS_SOURCE)
            .withFilter(Expression.gte(Expression.zoom(), Expression.get("minZoom")))
            .withProperties(
                PropertyFactory.iconImage(Expression.get("icon")),
                PropertyFactory.iconSize(0.85f),
                PropertyFactory.iconAnchor(Property.ICON_ANCHOR_CENTER),
                PropertyFactory.iconAllowOverlap(false),
                PropertyFactory.textField(Expression.get("title")),
                PropertyFactory.textSize(11f),
                PropertyFactory.textColor(
                    android.graphics.Color.parseColor(if (useDarkTiles) "#F3F4F6" else "#111827")
                ),
                PropertyFactory.textHaloColor(
                    android.graphics.Color.parseColor(if (useDarkTiles) "#0E1014" else "#FFFFFF")
                ),
                PropertyFactory.textHaloWidth(1.5f),
                PropertyFactory.textOffset(arrayOf(0f, 1.35f)),
                PropertyFactory.textAnchor(Property.TEXT_ANCHOR_TOP),
                PropertyFactory.textOptional(true),
                PropertyFactory.textAllowOverlap(false)
            )
    )

    // 7. Radar Rides (Captain Mode)
    style.addSource(GeoJsonSource(MapLayerIds.RADAR_SOURCE))
    style.addLayer(
        SymbolLayer(MapLayerIds.RADAR_LAYER, MapLayerIds.RADAR_SOURCE).withProperties(
            PropertyFactory.iconImage(MapIconIds.RADAR_PIN),
            PropertyFactory.iconAllowOverlap(true),
            PropertyFactory.iconIgnorePlacement(true)
        )
    )

    // 8. Nearby Online Drivers (Rider Mode)
    style.addSource(GeoJsonSource(MapLayerIds.NEARBY_DRIVERS_SOURCE))
    style.addLayer(
        SymbolLayer(MapLayerIds.NEARBY_DRIVERS_LAYER, MapLayerIds.NEARBY_DRIVERS_SOURCE).withProperties(
            PropertyFactory.iconImage(MapIconIds.NEARBY_CAR),
            PropertyFactory.iconRotate(Expression.get("bearing")),
            PropertyFactory.iconRotationAlignment(Property.ICON_ROTATION_ALIGNMENT_MAP),
            PropertyFactory.iconAllowOverlap(true),
            PropertyFactory.iconIgnorePlacement(true)
        )
    )

    // 9. User GPS Dot
    style.addSource(GeoJsonSource(MapLayerIds.USER_SOURCE))
    style.addLayer(
        SymbolLayer(MapLayerIds.USER_LAYER, MapLayerIds.USER_SOURCE).withProperties(
            PropertyFactory.iconImage(MapIconIds.USER_PIN),
            PropertyFactory.iconAllowOverlap(true),
            PropertyFactory.iconIgnorePlacement(true)
        )
    )

    // 10. Pickup & Dropoff Badges
    style.addSource(GeoJsonSource(MapLayerIds.PINS_SOURCE))
    style.addLayer(
        SymbolLayer(MapLayerIds.PINS_LAYER, MapLayerIds.PINS_SOURCE).withProperties(
            PropertyFactory.iconImage(Expression.get("icon")),
            PropertyFactory.iconAllowOverlap(true),
            PropertyFactory.iconIgnorePlacement(true)
        )
    )

    // 11. Active Assigned Driver Arrow (top-most)
    style.addSource(GeoJsonSource(MapLayerIds.ACTIVE_DRIVER_SOURCE))
    style.addLayer(
        SymbolLayer(MapLayerIds.ACTIVE_DRIVER_LAYER, MapLayerIds.ACTIVE_DRIVER_SOURCE).withProperties(
            PropertyFactory.iconImage(MapIconIds.ACTIVE_DRIVER_ARROW),
            PropertyFactory.iconRotate(Expression.get("bearing")),
            PropertyFactory.iconRotationAlignment(Property.ICON_ROTATION_ALIGNMENT_MAP),
            PropertyFactory.iconAllowOverlap(true),
            PropertyFactory.iconIgnorePlacement(true)
        )
    )
}

private fun buildServiceZoneFeatureCollection(): FeatureCollection {
    val ring = (ServiceArea.POLYGON + ServiceArea.POLYGON.first()).map {
        Point.fromLngLat(it.lng, it.lat)
    }
    val feat = Feature.fromGeometry(Polygon.fromLngLats(listOf(ring)))
    return FeatureCollection.fromFeatures(listOf(feat))
}

private fun buildHexGridFeatureCollection(center: LatLng): FeatureCollection {
    val features = GeoHash.neighborHexPolygons(center.lat, center.lng).map { (isCenter, verts) ->
        val ring = (verts + verts.first()).map { Point.fromLngLat(it.lng, it.lat) }
        Feature.fromGeometry(Polygon.fromLngLats(listOf(ring))).apply {
            addBooleanProperty("isCenter", isCenter)
        }
    }
    return FeatureCollection.fromFeatures(features)
}

private fun buildLineFeatureCollection(points: List<LatLng>): FeatureCollection {
    if (points.size < 2) return FeatureCollection.fromFeatures(emptyList())
    val line = LineString.fromLngLats(points.map { Point.fromLngLat(it.lng, it.lat) })
    return FeatureCollection.fromFeatures(listOf(Feature.fromGeometry(line)))
}

private fun buildAlternativeRoutesFeatureCollection(routes: List<List<LatLng>>): FeatureCollection {
    val features = routes.filter { it.size >= 2 }.map { pts ->
        Feature.fromGeometry(LineString.fromLngLats(pts.map { Point.fromLngLat(it.lng, it.lat) }))
    }
    return FeatureCollection.fromFeatures(features)
}

private fun buildLandmarksFeatureCollection(): FeatureCollection {
    val majorTierIds = setOf(
        "mostakbal_center", "madinaty_center", "shorouk_center", "obour_center",
        "mall_open_air", "edu_bue", "edu_miu", "med_imc", "lrt_future", "lrt_shorouk", "lrt_obour"
    )
    val items = ServiceArea.allKnownPlaces().filterNot { it.id.startsWith("bldg_") }
    val features = items.map { place: CityPlace ->
        val iconId = when (ServiceArea.landmarkTypeOf(place.id)) {
            ServiceArea.LandmarkType.EDUCATION -> MapIconIds.LANDMARK_EDU
            ServiceArea.LandmarkType.MALL_MARKET -> MapIconIds.LANDMARK_MALL
            ServiceArea.LandmarkType.HEALTH_CLUB -> MapIconIds.LANDMARK_HEALTH
            ServiceArea.LandmarkType.HUB_TRANSIT -> MapIconIds.LANDMARK_HUB
        }
        val minZoom = when {
            place.id in majorTierIds -> 10.5
            place.id.startsWith("madinaty_b") -> 14.0
            else -> 12.6
        }
        Feature.fromGeometry(Point.fromLngLat(place.lng, place.lat)).apply {
            addStringProperty("id", place.id)
            addStringProperty("icon", iconId)
            addStringProperty("title", place.name)
            addStringProperty("subtitle", place.subtitle)
            addNumberProperty("minZoom", minZoom)
        }
    }
    return FeatureCollection.fromFeatures(features)
}

private fun buildRadarFeatureCollection(rides: List<Ride>): FeatureCollection {
    val features = rides.map { ride ->
        Feature.fromGeometry(Point.fromLngLat(ride.pickupLng, ride.pickupLat)).apply {
            addStringProperty("title", "${ride.pickupName} → ${ride.dropoffName}")
            addStringProperty("subtitle", "${"%.0f".format(ride.riderOfferFare)} EGP")
        }
    }
    return FeatureCollection.fromFeatures(features)
}

private fun buildNearbyDriversFeatureCollection(drivers: List<ActiveDriver>): FeatureCollection {
    val features = drivers.map { drv ->
        Feature.fromGeometry(Point.fromLngLat(drv.lng, drv.lat)).apply {
            addNumberProperty("bearing", ((drv.bearing % 360.0) + 360.0) % 360.0)
            addStringProperty("title", drv.driverName.ifBlank { "Captain" })
        }
    }
    return FeatureCollection.fromFeatures(features)
}

private fun buildPinsFeatureCollection(pickup: LatLng?, dropoff: LatLng?): FeatureCollection {
    val features = ArrayList<Feature>(2)
    pickup?.let {
        features.add(
            Feature.fromGeometry(Point.fromLngLat(it.lng, it.lat)).apply {
                addStringProperty("icon", MapIconIds.PICKUP_PIN)
            }
        )
    }
    dropoff?.let {
        features.add(
            Feature.fromGeometry(Point.fromLngLat(it.lng, it.lat)).apply {
                addStringProperty("icon", MapIconIds.DROPOFF_PIN)
            }
        )
    }
    return FeatureCollection.fromFeatures(features)
}

private fun buildSinglePointFeatureCollection(point: LatLng): FeatureCollection =
    FeatureCollection.fromFeatures(listOf(Feature.fromGeometry(Point.fromLngLat(point.lng, point.lat))))

private fun buildActiveDriverFeatureCollection(point: LatLng, bearing: Double): FeatureCollection {
    val feat = Feature.fromGeometry(Point.fromLngLat(point.lng, point.lat)).apply {
        addNumberProperty("bearing", ((bearing % 360.0) + 360.0) % 360.0)
    }
    return FeatureCollection.fromFeatures(listOf(feat))
}

private fun shortestBearingDelta(from: Double, to: Double): Double {
    val normFrom = ((from % 360.0) + 360.0) % 360.0
    val normTo = ((to % 360.0) + 360.0) % 360.0
    var diff = normTo - normFrom
    if (diff > 180.0) diff -= 360.0
    if (diff < -180.0) diff += 360.0
    return diff
}

private fun fitPointsOnMapLibre(
    map: MapLibreMap,
    points: List<LatLng>,
    fallback: LatLng,
    instant: Boolean = false
) {
    fun applyCamera(update: org.maplibre.android.camera.CameraUpdate, durationMs: Int) {
        if (instant) map.moveCamera(update) else map.animateCamera(update, durationMs)
    }
    if (points.isEmpty()) {
        applyCamera(
            CameraUpdateFactory.newCameraPosition(
                CameraPosition.Builder().target(MlLatLng(fallback.lat, fallback.lng)).zoom(14.8).build()
            ),
            340
        )
        return
    }
    if (points.size == 1) {
        applyCamera(
            CameraUpdateFactory.newCameraPosition(
                CameraPosition.Builder().target(MlLatLng(points[0].lat, points[0].lng)).zoom(15.4).build()
            ),
            340
        )
        return
    }
    var minLat = Double.MAX_VALUE
    var maxLat = -Double.MAX_VALUE
    var minLng = Double.MAX_VALUE
    var maxLng = -Double.MAX_VALUE
    points.forEach { p ->
        if (p.lat < minLat) minLat = p.lat
        if (p.lat > maxLat) maxLat = p.lat
        if (p.lng < minLng) minLng = p.lng
        if (p.lng > maxLng) maxLng = p.lng
    }
    val bounds = MlLatLngBounds.from(
        maxLat.coerceAtMost(85.0),
        maxLng.coerceAtMost(180.0),
        minLat.coerceAtLeast(-85.0),
        minLng.coerceAtLeast(-180.0)
    )
    runCatching {
        applyCamera(CameraUpdateFactory.newLatLngBounds(bounds, 120, 220, 120, 260), 380)
    }.onFailure {
        applyCamera(
            CameraUpdateFactory.newCameraPosition(
                CameraPosition.Builder()
                    .target(MlLatLng((minLat + maxLat) / 2.0, (minLng + maxLng) / 2.0))
                    .zoom(13.5)
                    .build()
            ),
            340
        )
    }
}

private data class MapMarkerBitmaps(
    val userPin: Bitmap,
    val pickupPin: Bitmap,
    val dropoffPin: Bitmap,
    val radarPin: Bitmap,
    val nearbyCar: Bitmap,
    val activeDriverArrow: Bitmap,
    val landmarkHub: Bitmap,
    val landmarkEdu: Bitmap,
    val landmarkMall: Bitmap,
    val landmarkHealth: Bitmap
)

private fun dpToPx(context: Context, dp: Int): Int =
    (dp * context.resources.displayMetrics.density).toInt().coerceAtLeast(1)

private fun createLandmarkPinBitmap(context: Context, fillColor: Int, glyph: String): Bitmap {
    val px = dpToPx(context, 22)
    val bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bmp)
    val c = px / 2f
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    paint.color = 0x55000000
    canvas.drawCircle(c, c + dpToPx(context, 1), px * 0.44f, paint)
    paint.color = fillColor
    canvas.drawCircle(c, c, px * 0.42f, paint)
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = dpToPx(context, 2).toFloat()
    paint.color = android.graphics.Color.WHITE
    canvas.drawCircle(c, c, px * 0.40f, paint)
    paint.style = Paint.Style.FILL
    paint.color = android.graphics.Color.WHITE
    paint.textAlign = Paint.Align.CENTER
    paint.textSize = px * 0.46f
    paint.isFakeBoldText = true
    val fm = paint.fontMetrics
    val textY = c - (fm.ascent + fm.descent) / 2f
    canvas.drawText(glyph, c, textY, paint)
    return bmp
}

private fun createCirclePinBitmap(
    context: Context,
    coreColor: Int,
    haloColor: Int,
    sizeDp: Int
): Bitmap {
    val px = dpToPx(context, sizeDp)
    val bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bmp)
    val cx = px / 2f
    val cy = px / 2f
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    paint.color = haloColor
    canvas.drawCircle(cx, cy, px * 0.48f, paint)
    paint.color = android.graphics.Color.WHITE
    canvas.drawCircle(cx, cy, px * 0.29f, paint)
    paint.color = coreColor
    canvas.drawCircle(cx, cy, px * 0.20f, paint)
    return bmp
}

private fun createPickupBadgeBitmap(context: Context): Bitmap {
    val px = dpToPx(context, 38)
    val bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bmp)
    val c = px / 2f
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    paint.color = 0x4422C55E
    canvas.drawCircle(c, c, px * 0.48f, paint)
    val r = px * 0.34f
    paint.color = 0xFF1E2024.toInt()
    canvas.drawRoundRect(RectF(c - r, c - r, c + r, c + r), px * 0.16f, px * 0.16f, paint)
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = dpToPx(context, 2).toFloat()
    paint.color = 0xFF22C55E.toInt()
    canvas.drawRoundRect(RectF(c - r, c - r, c + r, c + r), px * 0.16f, px * 0.16f, paint)
    paint.style = Paint.Style.FILL
    paint.color = 0xFFECE8E1.toInt()
    canvas.drawCircle(c, c - px * 0.10f, px * 0.08f, paint)
    val shoulders = AndroidPath().apply {
        moveTo(c - px * 0.16f, c + px * 0.16f)
        quadTo(c, c - px * 0.01f, c + px * 0.16f, c + px * 0.16f)
        close()
    }
    canvas.drawPath(shoulders, paint)
    return bmp
}

private fun createFlagBadgeBitmap(context: Context): Bitmap {
    val px = dpToPx(context, 38)
    val bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bmp)
    val c = px / 2f
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    paint.color = 0x44FF5A1F
    canvas.drawCircle(c, c, px * 0.48f, paint)
    val r = px * 0.34f
    paint.color = 0xFF1E2024.toInt()
    canvas.drawRoundRect(RectF(c - r, c - r, c + r, c + r), px * 0.16f, px * 0.16f, paint)
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = dpToPx(context, 2).toFloat()
    paint.color = 0xFFFF5A1F.toInt()
    canvas.drawRoundRect(RectF(c - r, c - r, c + r, c + r), px * 0.16f, px * 0.16f, paint)
    paint.style = Paint.Style.FILL
    paint.color = 0xFFFF7A4A.toInt()
    canvas.drawRect(c - px * 0.12f, c - px * 0.17f, c - px * 0.07f, c + px * 0.18f, paint)
    val flag = AndroidPath().apply {
        moveTo(c - px * 0.07f, c - px * 0.17f)
        lineTo(c + px * 0.17f, c - px * 0.09f)
        lineTo(c - px * 0.07f, c + px * 0.01f)
        close()
    }
    canvas.drawPath(flag, paint)
    return bmp
}

@Composable
private fun PickupSearchPulseOverlay(
    map: MapLibreMap?,
    pickup: LatLng,
    simplified: Boolean
) {
    var centerOffset by remember { mutableStateOf<Offset?>(null) }

    fun refreshProjection() {
        val mlMap = map ?: return
        val pt = runCatching {
            mlMap.projection.toScreenLocation(MlLatLng(pickup.lat, pickup.lng))
        }.getOrNull() ?: return
        centerOffset = Offset(pt.x, pt.y)
    }

    LaunchedEffect(map, pickup) {
        refreshProjection()
    }

    DisposableEffect(map, pickup) {
        val mlMap = map
        val moveListener = MapLibreMap.OnCameraMoveListener { refreshProjection() }
        val idleListener = MapLibreMap.OnCameraIdleListener { refreshProjection() }
        if (mlMap != null) {
            mlMap.addOnCameraMoveListener(moveListener)
            mlMap.addOnCameraIdleListener(idleListener)
        }
        onDispose {
            if (mlMap != null) {
                mlMap.removeOnCameraMoveListener(moveListener)
                mlMap.removeOnCameraIdleListener(idleListener)
            }
        }
    }

    val center = centerOffset ?: return
    val ringColor = EmberOrangeGlow
    val coreFill = EmberOrange

    if (simplified) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val base = 115.dp.toPx()
            drawCircle(
                color = ringColor.copy(alpha = 0.08f),
                radius = base,
                center = center
            )
            drawCircle(
                color = ringColor.copy(alpha = 0.34f),
                radius = base,
                center = center,
                style = Stroke(width = 2.dp.toPx())
            )
            drawCircle(
                color = coreFill.copy(alpha = 0.14f),
                radius = base * 0.56f,
                center = center
            )
            drawCircle(
                color = ringColor.copy(alpha = 0.48f),
                radius = base * 0.56f,
                center = center,
                style = Stroke(width = 1.5.dp.toPx())
            )
        }
    } else {
        val transition = rememberInfiniteTransition(label = "cargo_search_pulse")
        val phase by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "cargo_search_phase"
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            val maxRadius = 158.dp.toPx()
            val minRadius = 22.dp.toPx()
            val strokePx = 2.dp.toPx()
            // Three staggered expanding rings computed strictly inside onDraw (zero recomposition per frame)
            for (i in 0 until 3) {
                val p = (phase + i / 3f) % 1f
                val eased = 1f - (1f - p) * (1f - p)
                val radius = minRadius + (maxRadius - minRadius) * eased
                val alpha = (1f - p).coerceIn(0f, 1f)
                drawCircle(
                    color = coreFill.copy(alpha = alpha * 0.14f),
                    radius = radius,
                    center = center
                )
                drawCircle(
                    color = ringColor.copy(alpha = alpha * 0.58f),
                    radius = radius,
                    center = center,
                    style = Stroke(width = strokePx * (0.75f + 0.5f * (1f - p)))
                )
            }
            // Crisp glowing anchor halo directly under the pickup badge
            drawCircle(
                color = coreFill.copy(alpha = 0.24f),
                radius = 24.dp.toPx(),
                center = center
            )
        }
    }
}

private fun createCarBitmap(context: Context, color: Int): Bitmap {
    val w = dpToPx(context, 24)
    val h = dpToPx(context, 38)
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bmp)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    // Soft ground shadow
    paint.color = 0x55000000
    canvas.drawRoundRect(RectF(w * 0.08f, h * 0.06f, w * 0.92f, h * 0.96f), w * 0.36f, w * 0.36f, paint)
    // Outer chassis body (clean ivory/bone top-down silhouette)
    paint.color = 0xFFECE8E1.toInt()
    canvas.drawRoundRect(RectF(w * 0.14f, h * 0.08f, w * 0.86f, h * 0.90f), w * 0.34f, w * 0.24f, paint)
    // Subtle dark body trim border
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = dpToPx(context, 1).toFloat().coerceAtLeast(1f)
    paint.color = 0xFF23252B.toInt()
    canvas.drawRoundRect(RectF(w * 0.14f, h * 0.08f, w * 0.86f, h * 0.90f), w * 0.34f, w * 0.24f, paint)
    paint.style = Paint.Style.FILL
    // Dark tinted front windshield
    paint.color = 0xFF17181B.toInt()
    canvas.drawRoundRect(RectF(w * 0.23f, h * 0.22f, w * 0.77f, h * 0.38f), w * 0.16f, w * 0.12f, paint)
    // Rear glass
    canvas.drawRoundRect(RectF(w * 0.26f, h * 0.67f, w * 0.74f, h * 0.78f), w * 0.14f, w * 0.10f, paint)
    // Accent roof cabin tinted with captain status color
    paint.color = color
    canvas.drawRoundRect(RectF(w * 0.25f, h * 0.39f, w * 0.75f, h * 0.65f), w * 0.14f, w * 0.10f, paint)
    // Subtle front headlights
    paint.color = 0xFFFFE7A0.toInt()
    canvas.drawRoundRect(RectF(w * 0.21f, h * 0.10f, w * 0.36f, h * 0.15f), w * 0.06f, w * 0.06f, paint)
    canvas.drawRoundRect(RectF(w * 0.64f, h * 0.10f, w * 0.79f, h * 0.15f), w * 0.06f, w * 0.06f, paint)
    return bmp
}

private fun createDriverArrowBitmap(context: Context): Bitmap {
    val px = dpToPx(context, 38)
    val bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bmp)
    val c = px / 2f
    val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x44FB923C }
    canvas.drawCircle(c, c, px * 0.46f, haloPaint)

    val path = AndroidPath().apply {
        moveTo(c, px * 0.12f)
        lineTo(px * 0.78f, px * 0.80f)
        lineTo(c, px * 0.64f)
        lineTo(px * 0.22f, px * 0.80f)
        close()
    }
    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = dpToPx(context, 3).toFloat()
        strokeJoin = Paint.Join.ROUND
    }
    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFF5A1F.toInt()
        style = Paint.Style.FILL
    }
    canvas.drawPath(path, strokePaint)
    canvas.drawPath(path, fillPaint)
    return bmp
}
