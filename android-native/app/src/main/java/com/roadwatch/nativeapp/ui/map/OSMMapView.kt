package com.roadwatch.nativeapp.ui.map

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.drawable.BitmapDrawable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.roadwatch.nativeapp.data.model.Report
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker

/**
 * Severity-based marker colors matching the web app's MapMarker.tsx:
 * - critical -> #EF4444 (Red)
 * - moderate -> #F59E0B (Amber)
 * - low      -> #22C55E (Green)
 * - default  -> #3B82F6 (Blue)
 */
private fun getSeverityMarkerColor(severity: String): Int {
    return when (severity.lowercase()) {
        "critical" -> 0xFFEF4444.toInt()
        "moderate" -> 0xFFF59E0B.toInt()
        "low" -> 0xFF22C55E.toInt()
        else -> 0xFF3B82F6.toInt()
    }
}

/**
 * Creates a custom map pin bitmap matching the web app's severity-colored pin markers.
 * Draws a teardrop pin shape with the severity color and a white center dot.
 */
private fun createPinBitmap(context: Context, color: Int): BitmapDrawable {
    val width = 32
    val height = 42
    val density = context.resources.displayMetrics.density
    val pxW = (width * density).toInt()
    val pxH = (height * density).toInt()

    val bitmap = android.graphics.Bitmap.createBitmap(pxW, pxH, android.graphics.Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    paint.color = color
    paint.style = Paint.Style.FILL

    // Draw teardrop pin shape
    val centerX = pxW / 2f
    val circleRadius = pxW / 2f - 2 * density
    val circleY = circleRadius + 2 * density

    // Circle head
    canvas.drawCircle(centerX, circleY, circleRadius, paint)

    // Pointed bottom triangle
    val path = Path()
    val angle = Math.toRadians(35.0)
    val leftX = centerX - (circleRadius * Math.sin(angle)).toFloat()
    val leftY = circleY + (circleRadius * Math.cos(angle)).toFloat()
    val rightX = centerX + (circleRadius * Math.sin(angle)).toFloat()
    val rightY = leftY
    path.moveTo(leftX, leftY)
    path.lineTo(centerX, pxH.toFloat() - density)
    path.lineTo(rightX, rightY)
    path.close()
    canvas.drawPath(path, paint)

    // White center dot
    paint.color = 0xFFFFFFFF.toInt()
    canvas.drawCircle(centerX, circleY, circleRadius * 0.35f, paint)

    return BitmapDrawable(context.resources, bitmap)
}

@Composable
fun OSMMapView(
    modifier: Modifier = Modifier,
    reports: List<Report> = emptyList(),
    centerLocation: GeoPoint? = GeoPoint(19.0760, 72.8777), // Default Mumbai
    zoomLevel: Double = 12.0,
    onMapCenterChanged: ((GeoPoint) -> Unit)? = null,
    onMarkerClick: ((Report) -> Unit)? = null
) {
    val context = LocalContext.current

    // Initialize OSMDroid config
    remember {
        Configuration.getInstance().load(context, context.getSharedPreferences("osm_prefs", Context.MODE_PRIVATE))
        Configuration.getInstance().userAgentValue = context.packageName
    }

    val mapView = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            controller.setZoom(zoomLevel)
            if (centerLocation != null) {
                controller.setCenter(centerLocation)
            }
        }
    }

    AndroidView(
        factory = { mapView },
        modifier = modifier,
        update = { view ->
            if (centerLocation != null) {
                val currentCenter = view.mapCenter
                // Only animate to new center if it's significantly different (not caused by micro-drags)
                val latDiff = Math.abs(currentCenter.latitude - centerLocation.latitude)
                val lonDiff = Math.abs(currentCenter.longitude - centerLocation.longitude)
                if (latDiff > 0.0001 || lonDiff > 0.0001) {
                    view.controller.animateTo(centerLocation)
                }
            }

            // Clear existing markers
            view.overlays.clear()

            // Add severity-colored markers for reports
            reports.forEach { report ->
                if (report.lat != 0.0 || report.lng != 0.0) {
                    val marker = Marker(view)
                    marker.position = GeoPoint(report.lat, report.lng)
                    marker.title = report.title
                    marker.snippet = "${report.severity.replaceFirstChar { it.uppercase() }} · ${report.status.replace("_", " ").replaceFirstChar { it.uppercase() }}"
                    marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)

                    // Custom severity-colored pin
                    val pinColor = getSeverityMarkerColor(report.severity)
                    marker.icon = createPinBitmap(context, pinColor)

                    // Handle marker click
                    if (onMarkerClick != null) {
                        marker.setOnMarkerClickListener { _, _ ->
                            onMarkerClick(report)
                            true
                        }
                    }

                    view.overlays.add(marker)
                }
            }

            // Inform caller of center changes (for picker mode)
            if (onMapCenterChanged != null) {
                view.addMapListener(object : org.osmdroid.events.MapListener {
                    override fun onScroll(event: org.osmdroid.events.ScrollEvent?): Boolean {
                        val center = view.mapCenter
                        onMapCenterChanged(GeoPoint(center.latitude, center.longitude))
                        return true
                    }
                    override fun onZoom(event: org.osmdroid.events.ZoomEvent?): Boolean = true
                })
            }

            view.invalidate()
        }
    )

    DisposableEffect(Unit) {
        onDispose {
            mapView.onDetach()
        }
    }
}
