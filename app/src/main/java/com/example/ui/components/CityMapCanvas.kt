package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.example.data.ActiveDriver
import com.example.data.Ride
import com.example.geo.GeoHash
import com.example.geo.LatLng
import com.example.ui.theme.Bone
import com.example.ui.theme.CoalBorder
import com.example.ui.theme.CoalCard
import com.example.ui.theme.CoalVoid
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.EmberOrangeGlow
import com.example.ui.theme.MapBlock
import com.example.ui.theme.MapGround
import com.example.ui.theme.MapPark
import com.example.ui.theme.MapRoadHighway
import com.example.ui.theme.MapRoadMajor
import com.example.ui.theme.MapRoadMinor
import com.example.ui.theme.MapWater
import com.example.ui.theme.SignalGreen

/**
 * Custom Graphite, Bone & Ignition Orange GPS vector map canvas.
 * Projects real latitude/longitude coordinates cleanly onto an atmospheric urban night grid
 * with zero external API key dependencies. Can be swapped seamlessly for Google Maps SDK later.
 */
@Composable
fun CityMapCanvas(
    pickup: LatLng?,
    dropoff: LatLng?,
    driverPosition: LatLng?,
    driverBearing: Double = 0.0,
    nearbyDrivers: List<ActiveDriver> = emptyList(),
    radarRides: List<Ride> = emptyList(),
    showGeohashGrid: Boolean = false,
    userLocation: LatLng = GeoHash.DEFAULT_CITY_CENTER,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "mapPulse")
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulsePhase"
    )

    // Geographic bounding box centered over the city landmarks / live points
    val minLat = 37.7560
    val maxLat = 37.8015
    val minLng = -122.4375
    val maxLng = -122.3810

    Box(modifier = modifier.fillMaxSize().background(MapGround)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            fun project(lat: Double, lng: Double): Offset {
                val xNorm = ((lng - minLng) / (maxLng - minLng)).coerceIn(0.06, 0.94)
                val yNorm = (1.0 - (lat - minLat) / (maxLat - minLat)).coerceIn(0.08, 0.86)
                return Offset((xNorm * w).toFloat(), (yNorm * h).toFloat())
            }

            // 1. Waterfront bay strip on top-right
            val waterPath = Path().apply {
                moveTo(w * 0.72f, 0f)
                lineTo(w, 0f)
                lineTo(w, h * 0.54f)
                cubicTo(w * 0.85f, h * 0.42f, w * 0.88f, h * 0.22f, w * 0.72f, 0f)
                close()
            }
            drawPath(waterPath, color = MapWater)

            // 2. Subtle dark city park zones
            drawRoundRect(
                color = MapPark,
                topLeft = Offset(w * 0.08f, h * 0.16f),
                size = Size(w * 0.18f, h * 0.14f),
                cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx())
            )
            drawRoundRect(
                color = MapPark,
                topLeft = Offset(w * 0.52f, h * 0.52f),
                size = Size(w * 0.16f, h * 0.12f),
                cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
            )

            // 3. City block footprints
            val cols = 9
            val rows = 13
            val cellW = w / cols
            val cellH = h / rows
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    if ((r * 3 + c) % 4 == 0) continue
                    val bx = c * cellW + 4.dp.toPx()
                    val by = r * cellH + 4.dp.toPx()
                    drawRoundRect(
                        color = MapBlock,
                        topLeft = Offset(bx, by),
                        size = Size(cellW - 8.dp.toPx(), cellH - 8.dp.toPx()),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                }
            }

            // 4. Minor street grid
            for (i in 0..cols) {
                val x = i * cellW
                drawLine(MapRoadMinor, Offset(x, 0f), Offset(x, h), strokeWidth = 1.6.dp.toPx())
            }
            for (j in 0..rows) {
                val y = j * cellH
                drawLine(MapRoadMinor, Offset(0f, y), Offset(w, y), strokeWidth = 1.6.dp.toPx())
            }

            // 5. Major avenues & diagonal Market artery
            drawLine(MapRoadMajor, Offset(w * 0.25f, 0f), Offset(w * 0.25f, h), strokeWidth = 4.dp.toPx())
            drawLine(MapRoadMajor, Offset(w * 0.62f, 0f), Offset(w * 0.62f, h), strokeWidth = 4.dp.toPx())
            drawLine(MapRoadMajor, Offset(0f, h * 0.34f), Offset(w, h * 0.34f), strokeWidth = 4.dp.toPx())
            drawLine(MapRoadHighway, Offset(0f, h * 0.66f), Offset(w, h * 0.14f), strokeWidth = 6.dp.toPx(), cap = StrokeCap.Round)
            drawLine(MapRoadMajor, Offset(w * 0.08f, h * 0.18f), Offset(w * 0.88f, h * 0.72f), strokeWidth = 3.5.dp.toPx())

            // 6. Optional 3x3 Geohash Sector overlay (Driver Radar mode)
            if (showGeohashGrid) {
                val userPt = project(userLocation.lat, userLocation.lng)
                val gridSize = w * 0.20f
                for (dx in -1..1) {
                    for (dy in -1..1) {
                        val topLeft = Offset(
                            userPt.x + (dx - 0.5f) * gridSize,
                            userPt.y + (dy - 0.5f) * gridSize
                        )
                        val isCenter = dx == 0 && dy == 0
                        drawRect(
                            color = if (isCenter) EmberOrange.copy(alpha = 0.10f) else EmberOrange.copy(alpha = 0.04f),
                            topLeft = topLeft,
                            size = Size(gridSize, gridSize)
                        )
                        drawRect(
                            color = if (isCenter) EmberOrange.copy(alpha = 0.55f) else EmberOrange.copy(alpha = 0.22f),
                            topLeft = topLeft,
                            size = Size(gridSize, gridSize),
                            style = Stroke(
                                width = if (isCenter) 1.5.dp.toPx() else 1.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                            )
                        )
                    }
                }
            }

            // 7. Route polyline between pickup & drop-off
            if (pickup != null && dropoff != null) {
                val pPt = project(pickup.lat, pickup.lng)
                val dPt = project(dropoff.lat, dropoff.lng)
                val mid = Offset((pPt.x + dPt.x) / 2f + 18.dp.toPx(), (pPt.y + dPt.y) / 2f - 24.dp.toPx())
                val routePath = Path().apply {
                    moveTo(pPt.x, pPt.y)
                    quadraticTo(mid.x, mid.y, dPt.x, dPt.y)
                }
                // Soft ember glow halo
                drawPath(
                    path = routePath,
                    color = EmberOrange.copy(alpha = 0.28f),
                    style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                // Crisp orange core route
                drawPath(
                    path = routePath,
                    brush = Brush.linearGradient(
                        colors = listOf(EmberOrangeGlow, EmberOrange),
                        start = pPt,
                        end = dPt
                    ),
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            // 8. Driver-to-pickup approach dashed path when assigned driver is en route
            if (driverPosition != null && pickup != null) {
                val drvPt = project(driverPosition.lat, driverPosition.lng)
                val pPt = project(pickup.lat, pickup.lng)
                drawLine(
                    color = SignalGreen.copy(alpha = 0.78f),
                    start = drvPt,
                    end = pPt,
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
                )
            }

            // 9. Radar open ride pins (Driver Mode)
            radarRides.forEach { ride ->
                val pt = project(ride.pickupLat, ride.pickupLng)
                drawCircle(
                    color = EmberOrange.copy(alpha = (1f - pulse) * 0.45f),
                    radius = (12.dp.toPx() + pulse * 18.dp.toPx()),
                    center = pt
                )
                drawCircle(color = CoalCard, radius = 9.dp.toPx(), center = pt)
                drawCircle(color = EmberOrange, radius = 6.dp.toPx(), center = pt)
            }

            // 10. Nearby online drivers (Rider Mode)
            nearbyDrivers.forEach { drv ->
                val pt = project(drv.lat, drv.lng)
                drawCircle(color = SignalGreen.copy(alpha = 0.22f), radius = 12.dp.toPx(), center = pt)
                rotate(degrees = drv.bearing.toFloat(), pivot = pt) {
                    drawRoundRect(
                        color = CoalVoid,
                        topLeft = Offset(pt.x - 5.dp.toPx(), pt.y - 8.dp.toPx()),
                        size = Size(10.dp.toPx(), 16.dp.toPx()),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                    )
                    drawRoundRect(
                        color = SignalGreen,
                        topLeft = Offset(pt.x - 3.dp.toPx(), pt.y - 6.dp.toPx()),
                        size = Size(6.dp.toPx(), 12.dp.toPx()),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                    )
                }
            }

            // 11. Active landmark dots (subtle city context)
            GeoHash.CITY_LANDMARKS.forEach { spot ->
                val pt = project(spot.lat, spot.lng)
                drawCircle(color = CoalBorder, radius = 2.5.dp.toPx(), center = pt)
            }

            // 12. User / Driver live pulsing location pin
            val userPt = project(userLocation.lat, userLocation.lng)
            drawCircle(
                color = EmberOrange.copy(alpha = (1f - pulse) * 0.30f),
                radius = 10.dp.toPx() + pulse * 18.dp.toPx(),
                center = userPt
            )
            drawCircle(color = Bone, radius = 6.dp.toPx(), center = userPt)
            drawCircle(color = EmberOrange, radius = 4.dp.toPx(), center = userPt)

            // 13. Pickup pin
            if (pickup != null) {
                val pPt = project(pickup.lat, pickup.lng)
                drawCircle(color = SignalGreen.copy(alpha = 0.25f), radius = 15.dp.toPx(), center = pPt)
                drawCircle(color = Bone, radius = 8.dp.toPx(), center = pPt)
                drawCircle(color = SignalGreen, radius = 5.dp.toPx(), center = pPt)
            }

            // 14. Drop-off pin
            if (dropoff != null) {
                val dPt = project(dropoff.lat, dropoff.lng)
                drawCircle(color = EmberOrange.copy(alpha = 0.28f), radius = 16.dp.toPx(), center = dPt)
                drawRoundRect(
                    color = Bone,
                    topLeft = Offset(dPt.x - 8.dp.toPx(), dPt.y - 8.dp.toPx()),
                    size = Size(16.dp.toPx(), 16.dp.toPx()),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
                drawRoundRect(
                    color = EmberOrange,
                    topLeft = Offset(dPt.x - 5.dp.toPx(), dPt.y - 5.dp.toPx()),
                    size = Size(10.dp.toPx(), 10.dp.toPx()),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                )
            }

            // 15. Assigned driver live vehicle marker
            if (driverPosition != null) {
                val drvPt = project(driverPosition.lat, driverPosition.lng)
                drawCircle(
                    color = EmberOrangeGlow.copy(alpha = (1f - pulse) * 0.42f),
                    radius = 12.dp.toPx() + pulse * 16.dp.toPx(),
                    center = drvPt
                )
                rotate(degrees = driverBearing.toFloat(), pivot = drvPt) {
                    val arrow = Path().apply {
                        moveTo(drvPt.x, drvPt.y - 12.dp.toPx())
                        lineTo(drvPt.x + 9.dp.toPx(), drvPt.y + 9.dp.toPx())
                        lineTo(drvPt.x, drvPt.y + 4.dp.toPx())
                        lineTo(drvPt.x - 9.dp.toPx(), drvPt.y + 9.dp.toPx())
                        close()
                    }
                    drawPath(arrow, color = Bone, style = Stroke(width = 3.dp.toPx(), join = StrokeJoin.Round))
                    drawPath(arrow, color = EmberOrange)
                }
            }

            // 16. Atmospheric vignette blending edges seamlessly into graphite sheet
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xBB17181B), Color.Transparent, Color.Transparent, Color(0xDD17181B)),
                    startY = 0f,
                    endY = h
                )
            )
        }
    }
}
