package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.RectF
import android.graphics.drawable.BitmapDrawable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.ActiveDriver
import com.example.data.Ride
import com.example.geo.GeoHash
import com.example.geo.LatLng
import com.example.geo.ServiceArea
import com.example.ui.theme.MapGround
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polygon
import org.osmdroid.views.overlay.Polyline
import java.io.File

enum class MapPickTarget {
    NONE,
    PICKUP,
    DROPOFF,
    HOME,
    WORK
}

private object CargoTileSources {
    val CartoDarkMatter = XYTileSource(
        "CartoDBDarkMatter",
        0,
        20,
        256,
        ".png",
        arrayOf(
            "https://a.basemaps.cartocdn.com/dark_all/",
            "https://b.basemaps.cartocdn.com/dark_all/",
            "https://c.basemaps.cartocdn.com/dark_all/",
            "https://d.basemaps.cartocdn.com/dark_all/"
        ),
        "© OpenStreetMap contributors © CARTO"
    )
}

@Composable
fun LiveOsmMap(
    pickup: LatLng?,
    dropoff: LatLng?,
    driverPosition: LatLng?,
    driverBearing: Double = 0.0,
    routePoints: List<LatLng> = emptyList(),
    approachRoutePoints: List<LatLng> = emptyList(),
    nearbyDrivers: List<ActiveDriver> = emptyList(),
    radarRides: List<Ride> = emptyList(),
    showGeohashGrid: Boolean = false,
    userLocation: LatLng = GeoHash.DEFAULT_CITY_CENTER,
    useDarkTiles: Boolean = true,
    pickTarget: MapPickTarget = MapPickTarget.NONE,
    canQuickTapMap: Boolean = false,
    fitTrigger: Int = 0,
    recenterTrigger: Int = 0,
    onMapTap: (LatLng) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnMapTap by rememberUpdatedState(onMapTap)
    val currentPickTarget by rememberUpdatedState(pickTarget)
    val currentCanQuickTapMap by rememberUpdatedState(canQuickTapMap)

    // Configure osmdroid cache inside app cacheDir (zero storage permission required)
    remember(context) {
        val cfg = Configuration.getInstance()
        cfg.userAgentValue = context.packageName
        val base = File(context.cacheDir, "osmdroid")
        val tiles = File(base, "tiles")
        if (!tiles.exists()) tiles.mkdirs()
        cfg.osmdroidBasePath = base
        cfg.osmdroidTileCache = tiles
        cfg.tileFileSystemCacheMaxBytes = 80L * 1024L * 1024L
        cfg.tileFileSystemCacheTrimBytes = 60L * 1024L * 1024L
        cfg.expirationExtendedDuration = 14L * 24L * 60L * 60L * 1000L
        cfg.tileDownloadThreads = 2
        true
    }

    val drawables = remember(context) {
        MapMarkerDrawables(
            userPin = createCirclePinDrawable(context, 0xFFFF5A1F.toInt(), 0x44FF5A1F, 28),
            pickupPin = createPickupBadgeDrawable(context),
            dropoffPin = createFlagBadgeDrawable(context),
            radarPin = createCirclePinDrawable(context, 0xFFFF7A4A.toInt(), 0x55FF5A1F, 26),
            nearbyCar = createCarDrawable(context, 0xFF22C55E.toInt()),
            activeDriverArrow = createDriverArrowDrawable(context),
            landmarkHub = createLandmarkPinDrawable(context, 0xFF3B82F6.toInt(), "★"),
            landmarkEdu = createLandmarkPinDrawable(context, 0xFFA855F7.toInt(), "U"),
            landmarkMall = createLandmarkPinDrawable(context, 0xFFF59E0B.toInt(), "M"),
            landmarkHealth = createLandmarkPinDrawable(context, 0xFF10B981.toInt(), "+")
        )
    }

    val mapView = remember(context) {
        MapView(context).apply {
            setTileSource(if (useDarkTiles) CargoTileSources.CartoDarkMatter else TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            minZoomLevel = 11.0
            maxZoomLevel = 19.5
            isTilesScaledToDpi = true
            setScrollableAreaLimitDouble(
                BoundingBox(
                    ServiceArea.MAP_SCROLL_MAX_LAT,
                    ServiceArea.MAP_SCROLL_MAX_LNG,
                    ServiceArea.MAP_SCROLL_MIN_LAT,
                    ServiceArea.MAP_SCROLL_MIN_LNG
                )
            )
            controller.setZoom(14.2)
            val initialCenter = if (ServiceArea.contains(userLocation)) userLocation else ServiceArea.PRIMARY_HUB
            controller.setCenter(GeoPoint(initialCenter.lat, initialCenter.lng))
            setBackgroundColor(android.graphics.Color.parseColor("#0E1014"))
        }
    }

    // Map tap listener overlay (works both in explicit Pick mode and via direct tap on map in Rider idle mode)
    val eventsOverlay = remember {
        MapEventsOverlay(object : MapEventsReceiver {
            override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean {
                if (p != null && (currentPickTarget != MapPickTarget.NONE || currentCanQuickTapMap)) {
                    currentOnMapTap(LatLng(p.latitude, p.longitude))
                    return true
                }
                return false
            }

            override fun longPressHelper(p: GeoPoint?): Boolean {
                if (p != null) {
                    currentOnMapTap(LatLng(p.latitude, p.longitude))
                    return true
                }
                return false
            }
        })
    }

    // Keep MapView synchronized with Compose/Activity lifecycle
    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        mapView.onResume()
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onPause()
            mapView.onDetach()
        }
    }

    // Toggle between Carto Dark Matter & standard OpenStreetMap tiles
    LaunchedEffect(useDarkTiles) {
        val target = if (useDarkTiles) CargoTileSources.CartoDarkMatter else TileSourceFactory.MAPNIK
        if (mapView.tileProvider.tileSource.name() != target.name()) {
            mapView.setTileSource(target)
            mapView.invalidate()
        }
    }

    // Explicit camera recenter on user live GPS (stays inside active service zone)
    LaunchedEffect(recenterTrigger) {
        if (recenterTrigger > 0) {
            val target = if (ServiceArea.contains(userLocation)) userLocation else ServiceArea.PRIMARY_HUB
            mapView.controller.animateTo(GeoPoint(target.lat, target.lng), 15.5, 550L)
        }
    }

    // Auto-fit bounding box when route/pickup/dropoff/trip status updates or user taps Fit Route
    LaunchedEffect(fitTrigger) {
        if (fitTrigger > 0) {
            val pts = buildList {
                if (routePoints.size >= 2) addAll(routePoints)
                if (approachRoutePoints.size >= 2) addAll(approachRoutePoints)
                pickup?.let { add(it) }
                dropoff?.let { add(it) }
                driverPosition?.let { add(it) }
            }
            fitPointsOnMap(mapView, pts, userLocation)
        }
    }

    Box(modifier = modifier.fillMaxSize().background(MapGround)) {
        AndroidView(
            factory = { mapView },
            update = { map ->
                map.overlays.clear()
                map.overlays.add(eventsOverlay)

                // 0. Active Cargo service area boundary (El-Mostakbal, El Shorouk, Obour)
                val serviceZoneOverlay = Polygon(map).apply {
                    points = ServiceArea.POLYGON.map { GeoPoint(it.lat, it.lng) }
                    fillPaint.color = 0x0DFF5A1F
                    outlinePaint.color = 0xCCFF5A1F.toInt()
                    outlinePaint.strokeWidth = 5f
                    outlinePaint.pathEffect = android.graphics.DashPathEffect(floatArrayOf(18f, 10f), 0f)
                    infoWindow = null
                }
                map.overlays.add(serviceZoneOverlay)

                // 1. Hexagonal 7-cell Ring-1 Spatial Grid (uniform radial matching without square distortion)
                if (showGeohashGrid) {
                    GeoHash.neighborHexPolygons(userLocation.lat, userLocation.lng).forEach { (isCenter, vertices) ->
                        val poly = Polygon(map).apply {
                            points = vertices.map { GeoPoint(it.lat, it.lng) }
                            fillPaint.color = if (isCenter) 0x22FF5A1F else 0x0CFF5A1F
                            outlinePaint.color = if (isCenter) 0xCCFF5A1F.toInt() else 0x55FF5A1F
                            outlinePaint.strokeWidth = if (isCenter) 4.5f else 2.2f
                            infoWindow = null
                        }
                        map.overlays.add(poly)
                    }
                }

                // 2. Main trip road route (Ember Orange glow halo + crisp core)
                val mainGeo = if (routePoints.size >= 2) {
                    routePoints.map { GeoPoint(it.lat, it.lng) }
                } else if (pickup != null && dropoff != null) {
                    listOf(GeoPoint(pickup.lat, pickup.lng), GeoPoint(dropoff.lat, dropoff.lng))
                } else emptyList()

                if (mainGeo.size >= 2) {
                    val halo = Polyline(map).apply {
                        setPoints(mainGeo)
                        outlinePaint.color = 0x55FF5A1F
                        outlinePaint.strokeWidth = 22f
                        outlinePaint.strokeCap = Paint.Cap.ROUND
                        outlinePaint.strokeJoin = Paint.Join.ROUND
                        infoWindow = null
                    }
                    val core = Polyline(map).apply {
                        setPoints(mainGeo)
                        outlinePaint.color = 0xFFFF5A1F.toInt()
                        outlinePaint.strokeWidth = 10f
                        outlinePaint.strokeCap = Paint.Cap.ROUND
                        outlinePaint.strokeJoin = Paint.Join.ROUND
                        infoWindow = null
                    }
                    map.overlays.add(halo)
                    map.overlays.add(core)
                }

                // 3. Live captain approach / tracking route (Signal Green)
                val approachGeo = if (approachRoutePoints.size >= 2) {
                    approachRoutePoints.map { GeoPoint(it.lat, it.lng) }
                } else if (driverPosition != null && pickup != null) {
                    listOf(GeoPoint(driverPosition.lat, driverPosition.lng), GeoPoint(pickup.lat, pickup.lng))
                } else emptyList()

                if (approachGeo.size >= 2) {
                    val line = Polyline(map).apply {
                        setPoints(approachGeo)
                        outlinePaint.color = 0xFF22C55E.toInt()
                        outlinePaint.strokeWidth = 10f
                        outlinePaint.strokeCap = Paint.Cap.ROUND
                        outlinePaint.strokeJoin = Paint.Join.ROUND
                        infoWindow = null
                    }
                    map.overlays.add(line)
                }

                // 3.5 Verified city landmarks inside boundary (Universities, Malls, Hospitals, Clubs, LRT Stations)
                ServiceArea.SERVICE_AREA_LANDMARKS.forEach { landmark ->
                    val lmIcon = when (ServiceArea.landmarkTypeOf(landmark.id)) {
                        ServiceArea.LandmarkType.EDUCATION -> drawables.landmarkEdu
                        ServiceArea.LandmarkType.MALL_MARKET -> drawables.landmarkMall
                        ServiceArea.LandmarkType.HEALTH_CLUB -> drawables.landmarkHealth
                        ServiceArea.LandmarkType.HUB_TRANSIT -> drawables.landmarkHub
                    }
                    val m = Marker(map).apply {
                        position = GeoPoint(landmark.lat, landmark.lng)
                        icon = lmIcon
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        title = landmark.name
                        snippet = landmark.subtitle
                        setOnMarkerClickListener { marker, _ ->
                            if (currentPickTarget != MapPickTarget.NONE) {
                                currentOnMapTap(LatLng(landmark.lat, landmark.lng))
                            } else {
                                marker.showInfoWindow()
                            }
                            true
                        }
                    }
                    map.overlays.add(m)
                }

                // 4. Open radar ride pins (Captain mode)
                radarRides.forEach { ride ->
                    val m = Marker(map).apply {
                        position = GeoPoint(ride.pickupLat, ride.pickupLng)
                        icon = drawables.radarPin
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        title = "${ride.pickupName} → ${ride.dropoffName}"
                    }
                    map.overlays.add(m)
                }

                // 5. Nearby online captains (Rider mode)
                nearbyDrivers.forEach { drv ->
                    val m = Marker(map).apply {
                        position = GeoPoint(drv.lat, drv.lng)
                        icon = drawables.nearbyCar
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        rotation = -drv.bearing.toFloat()
                        isFlat = true
                        title = drv.driverName.ifBlank { "Captain" }
                    }
                    map.overlays.add(m)
                }

                // 6. User live GPS dot
                val userMarker = Marker(map).apply {
                    position = GeoPoint(userLocation.lat, userLocation.lng)
                    icon = drawables.userPin
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                    infoWindow = null
                }
                map.overlays.add(userMarker)

                // 7. Pickup pin
                pickup?.let {
                    val m = Marker(map).apply {
                        position = GeoPoint(it.lat, it.lng)
                        icon = drawables.pickupPin
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        infoWindow = null
                    }
                    map.overlays.add(m)
                }

                // 8. Drop-off pin
                dropoff?.let {
                    val m = Marker(map).apply {
                        position = GeoPoint(it.lat, it.lng)
                        icon = drawables.dropoffPin
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        infoWindow = null
                    }
                    map.overlays.add(m)
                }

                // 9. Active assigned captain arrow (live tracking)
                driverPosition?.let {
                    val m = Marker(map).apply {
                        position = GeoPoint(it.lat, it.lng)
                        icon = drawables.activeDriverArrow
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        rotation = -driverBearing.toFloat()
                        isFlat = true
                        infoWindow = null
                    }
                    map.overlays.add(m)
                }

                map.invalidate()
            },
            modifier = Modifier.fillMaxSize()
        )

        // Subtle required OpenStreetMap / CARTO attribution badge
        Text(
            text = if (useDarkTiles) "© OpenStreetMap · CARTO" else "© OpenStreetMap",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = if (useDarkTiles) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f) else MaterialTheme.colorScheme.background.copy(alpha = 0.80f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 8.dp, bottom = 6.dp)
                .background(
                    color = if (useDarkTiles) MaterialTheme.colorScheme.background.copy(alpha = 0.55f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(6.dp)
                )
                .padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

private fun fitPointsOnMap(map: MapView, points: List<LatLng>, fallback: LatLng) {
    if (points.isEmpty()) {
        map.controller.animateTo(GeoPoint(fallback.lat, fallback.lng), 15.0, 450L)
        return
    }
    if (points.size == 1) {
        map.controller.animateTo(GeoPoint(points[0].lat, points[0].lng), 15.5, 450L)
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
    val latSpan = (maxLat - minLat).coerceAtLeast(0.004)
    val lngSpan = (maxLng - minLng).coerceAtLeast(0.004)
    val box = BoundingBox(
        (maxLat + latSpan * 0.15).coerceAtMost(85.0),
        (maxLng + lngSpan * 0.15).coerceAtMost(180.0),
        (minLat - latSpan * 0.15).coerceAtLeast(-85.0),
        (minLng - lngSpan * 0.15).coerceAtLeast(-180.0)
    )
    map.post {
        try {
            map.zoomToBoundingBox(box, true, 48)
        } catch (_: Exception) {
            map.controller.animateTo(GeoPoint((minLat + maxLat) / 2.0, (minLng + maxLng) / 2.0), 14.0, 400L)
        }
    }
}

private data class MapMarkerDrawables(
    val userPin: BitmapDrawable,
    val pickupPin: BitmapDrawable,
    val dropoffPin: BitmapDrawable,
    val radarPin: BitmapDrawable,
    val nearbyCar: BitmapDrawable,
    val activeDriverArrow: BitmapDrawable,
    val landmarkHub: BitmapDrawable,
    val landmarkEdu: BitmapDrawable,
    val landmarkMall: BitmapDrawable,
    val landmarkHealth: BitmapDrawable
)

private fun createLandmarkPinDrawable(
    context: Context,
    fillColor: Int,
    glyph: String
): BitmapDrawable {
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
    return BitmapDrawable(context.resources, bmp)
}

private fun dpToPx(context: Context, dp: Int): Int =
    (dp * context.resources.displayMetrics.density).toInt().coerceAtLeast(1)

private fun createCirclePinDrawable(
    context: Context,
    coreColor: Int,
    haloColor: Int,
    sizeDp: Int
): BitmapDrawable {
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
    return BitmapDrawable(context.resources, bmp)
}

private fun createPickupBadgeDrawable(context: Context): BitmapDrawable {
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
    // Minimal person head + shoulders
    canvas.drawCircle(c, c - px * 0.10f, px * 0.08f, paint)
    val shoulders = AndroidPath().apply {
        moveTo(c - px * 0.16f, c + px * 0.16f)
        quadTo(c, c - px * 0.01f, c + px * 0.16f, c + px * 0.16f)
        close()
    }
    canvas.drawPath(shoulders, paint)
    return BitmapDrawable(context.resources, bmp)
}

private fun createFlagBadgeDrawable(context: Context): BitmapDrawable {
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
    // Pole + Flag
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
    return BitmapDrawable(context.resources, bmp)
}

private fun createCarDrawable(context: Context, color: Int): BitmapDrawable {
    val w = dpToPx(context, 22)
    val h = dpToPx(context, 32)
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bmp)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    paint.color = 0x55000000
    canvas.drawRoundRect(RectF(2f, 2f, w - 2f, h - 2f), w * 0.35f, w * 0.35f, paint)
    paint.color = android.graphics.Color.WHITE
    canvas.drawRoundRect(RectF(w * 0.16f, h * 0.14f, w * 0.84f, h * 0.86f), w * 0.28f, w * 0.28f, paint)
    paint.color = color
    canvas.drawRoundRect(RectF(w * 0.24f, h * 0.20f, w * 0.76f, h * 0.80f), w * 0.22f, w * 0.22f, paint)
    return BitmapDrawable(context.resources, bmp)
}

private fun createDriverArrowDrawable(context: Context): BitmapDrawable {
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
    return BitmapDrawable(context.resources, bmp)
}
