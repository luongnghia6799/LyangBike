package com.biek.cycling.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.biek.cycling.model.RoutePoint
import com.biek.cycling.ui.theme.CardWhite
import com.biek.cycling.ui.theme.InkBlack
import com.biek.cycling.ui.theme.SkyRouteCore
import com.biek.cycling.ui.theme.SkyRouteGlow
import com.biek.cycling.ui.theme.SunYellow
import com.biek.cycling.ui.theme.SurfaceCream
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory.circleColor
import org.maplibre.android.style.layers.PropertyFactory.circleOpacity
import org.maplibre.android.style.layers.PropertyFactory.circleRadius
import org.maplibre.android.style.layers.PropertyFactory.lineCap
import org.maplibre.android.style.layers.PropertyFactory.lineColor
import org.maplibre.android.style.layers.PropertyFactory.lineJoin
import org.maplibre.android.style.layers.PropertyFactory.lineOpacity
import org.maplibre.android.style.layers.PropertyFactory.lineWidth
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point
import kotlin.math.max

private const val ROUTE_SOURCE_ID = "biek-route-source"
private const val ROUTE_GLOW_LAYER_ID = "biek-route-glow"
private const val ROUTE_CORE_LAYER_ID = "biek-route-core"
private const val USER_SOURCE_ID = "biek-user-source"
private const val USER_HALO_LAYER_ID = "biek-user-halo"
private const val USER_RING_LAYER_ID = "biek-user-ring"
private const val USER_DOT_LAYER_ID = "biek-user-dot"

private data class MapStyleOption(
    val label: String,
    val styleUri: String? = null,
    val styleJson: String? = null
)

private val SATELLITE_HYBRID_STYLE_JSON = """
{
  "version": 8,
  "name": "Esri Satellite Hybrid",
  "sources": {
    "esri-imagery": {
      "type": "raster",
      "tiles": [
        "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}"
      ],
      "tileSize": 256,
      "maxzoom": 19
    },
    "esri-roads": {
      "type": "raster",
      "tiles": [
        "https://server.arcgisonline.com/ArcGIS/rest/services/Reference/World_Transportation/MapServer/tile/{z}/{y}/{x}"
      ],
      "tileSize": 256,
      "maxzoom": 19
    },
    "esri-places": {
      "type": "raster",
      "tiles": [
        "https://server.arcgisonline.com/ArcGIS/rest/services/Reference/World_Boundaries_and_Places/MapServer/tile/{z}/{y}/{x}"
      ],
      "tileSize": 256,
      "maxzoom": 19
    }
  },
  "layers": [
    { "id": "imagery-layer", "type": "raster", "source": "esri-imagery" },
    { "id": "roads-layer", "type": "raster", "source": "esri-roads" },
    { "id": "places-layer", "type": "raster", "source": "esri-places" }
  ]
}
""".trimIndent()

private val MapStyleOptions = listOf(
    MapStyleOption(label = "Đường phố 2D", styleUri = "https://tiles.openfreemap.org/styles/bright"),
    MapStyleOption(label = "Vệ tinh", styleJson = SATELLITE_HYBRID_STYLE_JSON),
    MapStyleOption(label = "Tối giản", styleUri = "https://tiles.openfreemap.org/styles/positron")
)

@Composable
fun OsmRideMap(
    points: List<RoutePoint>,
    centerLat: Double,
    centerLng: Double,
    distanceKm: Double,
    bottomControlsPadding: androidx.compose.ui.unit.Dp = 14.dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var mapInstance by remember { mutableStateOf<MapLibreMap?>(null) }
    var styleReady by remember { mutableStateOf(false) }
    var styleIndex by remember { mutableIntStateOf(0) }

    val mapView = remember {
        val options = MapLibreMapOptions.createFromAttributes(context)
            .textureMode(true)
        MapView(context, options).apply {
            onCreate(null)
        }
    }

    // Properly bind MapView lifecycle to Compose LifecycleOwner (TextureView prevents blank white on resume!)
    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> {
                    mapView.onResume()
                    mapView.invalidate()
                }
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        mapView.onStart()
        mapView.onResume()
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onPause()
            mapView.onStop()
            mapView.onDestroy()
        }
    }

    // Load or switch map style (OpenFreeMap Liberty / Esri Satellite Hybrid / Positron)
    LaunchedEffect(mapInstance, styleIndex) {
        val map = mapInstance ?: return@LaunchedEffect
        styleReady = false
        val option = MapStyleOptions[styleIndex % MapStyleOptions.size]
        val builder = if (option.styleUri != null) {
            Style.Builder().fromUri(option.styleUri)
        } else {
            Style.Builder().fromJson(option.styleJson!!)
        }
        map.setStyle(builder) { style ->
            ensureOverlayLayers(style)
            updateGeoJsonSources(style, points, centerLat, centerLng)
            styleReady = true
        }
    }

    // Update live glowing route & current location dot whenever GPS updates
    LaunchedEffect(points, centerLat, centerLng, styleReady) {
        val map = mapInstance ?: return@LaunchedEffect
        if (!styleReady) return@LaunchedEffect
        val style = map.style ?: return@LaunchedEffect
        updateGeoJsonSources(style, points, centerLat, centerLng)

        if (points.size >= 2) {
            val last = points.last()
            map.animateCamera(
                CameraUpdateFactory.newLatLng(LatLng(last.lat, last.lng)),
                450
            )
        }
    }

    Box(
        modifier = modifier.background(SurfaceCream)
    ) {
        AndroidView(
            factory = {
                mapView.getMapAsync { map ->
                    map.uiSettings.apply {
                        isCompassEnabled = false
                        isLogoEnabled = false
                        isAttributionEnabled = false
                    }
                    map.cameraPosition = CameraPosition.Builder()
                        .target(LatLng(centerLat, centerLng))
                        .zoom(15.5)
                        .build()
                    mapInstance = map
                }
                mapView
            },
            modifier = Modifier.fillMaxSize()
        )

        // Yellow floating distance milestone pill (inspired by 1000m / 1200m / 1500m markers)
        if (distanceKm >= 0.05) {
            val meters = (distanceKm * 1000).toInt()
            val label = if (meters >= 1000) String.format("%.2f km", distanceKm) else "$meters m"
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = 52.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(SunYellow)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = label,
                    color = InkBlack,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Bottom-left Liquid Glass pill to switch Đường phố / Vệ tinh / Tối giản
        val currentStyleLabel = MapStyleOptions[styleIndex % MapStyleOptions.size].label
        GlassCard(
            cornerRadius = 20.dp,
            onClick = { styleIndex = (styleIndex + 1) % MapStyleOptions.size },
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 14.dp, bottom = bottomControlsPadding)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Layers,
                    contentDescription = "Đổi kiểu bản đồ",
                    tint = com.biek.cycling.ui.theme.RevoOrange,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = currentStyleLabel,
                    color = InkBlack,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Floating circular map controls on right (My Location / + / -)
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 14.dp, bottom = bottomControlsPadding)
        ) {
            MapCircleButton(icon = Icons.Outlined.MyLocation, contentDesc = "Vị trí của tôi") {
                val map = mapInstance ?: return@MapCircleButton
                val target = if (points.isNotEmpty()) {
                    LatLng(points.last().lat, points.last().lng)
                } else {
                    LatLng(centerLat, centerLng)
                }
                map.animateCamera(
                    CameraUpdateFactory.newLatLngZoom(target, 16.0),
                    500
                )
            }
            MapCircleButton(icon = Icons.Outlined.Add, contentDesc = "Phóng to") {
                mapInstance?.animateCamera(CameraUpdateFactory.zoomIn(), 250)
            }
            MapCircleButton(icon = Icons.Outlined.Remove, contentDesc = "Thu nhỏ") {
                mapInstance?.animateCamera(CameraUpdateFactory.zoomOut(), 250)
            }
        }
    }
}

private fun ensureOverlayLayers(style: Style) {
    if (style.getSource(ROUTE_SOURCE_ID) == null) {
        style.addSource(GeoJsonSource(ROUTE_SOURCE_ID))
    }
    if (style.getLayer(ROUTE_GLOW_LAYER_ID) == null) {
        style.addLayer(
            LineLayer(ROUTE_GLOW_LAYER_ID, ROUTE_SOURCE_ID).withProperties(
                lineColor("#FF6B2B"),
                lineOpacity(0.35f),
                lineWidth(15f),
                lineCap(Property.LINE_CAP_ROUND),
                lineJoin(Property.LINE_JOIN_ROUND)
            )
        )
    }
    if (style.getLayer(ROUTE_CORE_LAYER_ID) == null) {
        style.addLayer(
            LineLayer(ROUTE_CORE_LAYER_ID, ROUTE_SOURCE_ID).withProperties(
                lineColor("#F15A1C"),
                lineWidth(6f),
                lineCap(Property.LINE_CAP_ROUND),
                lineJoin(Property.LINE_JOIN_ROUND)
            )
        )
    }

    if (style.getSource(USER_SOURCE_ID) == null) {
        style.addSource(GeoJsonSource(USER_SOURCE_ID))
    }
    if (style.getLayer(USER_HALO_LAYER_ID) == null) {
        style.addLayer(
            CircleLayer(USER_HALO_LAYER_ID, USER_SOURCE_ID).withProperties(
                circleColor("#F15A1C"),
                circleOpacity(0.28f),
                circleRadius(18f)
            )
        )
    }
    if (style.getLayer(USER_RING_LAYER_ID) == null) {
        style.addLayer(
            CircleLayer(USER_RING_LAYER_ID, USER_SOURCE_ID).withProperties(
                circleColor("#FFFFFF"),
                circleRadius(9.5f)
            )
        )
    }
    if (style.getLayer(USER_DOT_LAYER_ID) == null) {
        style.addLayer(
            CircleLayer(USER_DOT_LAYER_ID, USER_SOURCE_ID).withProperties(
                circleColor("#F15A1C"),
                circleRadius(6.5f)
            )
        )
    }
}

private fun updateGeoJsonSources(
    style: Style,
    points: List<RoutePoint>,
    centerLat: Double,
    centerLng: Double
) {
    val routeSource = style.getSourceAs<GeoJsonSource>(ROUTE_SOURCE_ID)
    if (routeSource != null) {
        if (points.size >= 2) {
            val coords = points.map { Point.fromLngLat(it.lng, it.lat) }
            routeSource.setGeoJson(Feature.fromGeometry(LineString.fromLngLats(coords)))
        } else {
            routeSource.setGeoJson(Feature.fromGeometry(LineString.fromLngLats(emptyList())))
        }
    }

    val userSource = style.getSourceAs<GeoJsonSource>(USER_SOURCE_ID)
    if (userSource != null) {
        val current = points.lastOrNull()
        val lat = current?.lat ?: centerLat
        val lng = current?.lng ?: centerLng
        userSource.setGeoJson(Feature.fromGeometry(Point.fromLngLat(lng, lat)))
    }
}

@Composable
private fun MapCircleButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDesc: String,
    onClick: () -> Unit
) {
    GlassCard(
        cornerRadius = 20.dp,
        onClick = onClick,
        modifier = Modifier.size(40.dp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Icon(
                imageVector = icon,
                contentDescription = contentDesc,
                tint = InkBlack,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

/**
 * Clean glowing sky-blue route thumbnail for ride history cards & detail dialogs.
 */
@Composable
fun MiniRoutePreview(
    points: List<RoutePoint>,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFFF3F6F9))
    ) {
        if (points.size < 2) {
            val p = Path().apply {
                moveTo(size.width * 0.15f, size.height * 0.7f)
                cubicTo(
                    size.width * 0.35f, size.height * 0.2f,
                    size.width * 0.65f, size.height * 0.8f,
                    size.width * 0.85f, size.height * 0.3f
                )
            }
            drawPath(p, color = SkyRouteGlow, style = Stroke(width = 12f, cap = StrokeCap.Round))
            drawPath(p, color = SkyRouteCore, style = Stroke(width = 5f, cap = StrokeCap.Round))
            return@Canvas
        }

        val minLat = points.minOf { it.lat }
        val maxLat = points.maxOf { it.lat }
        val minLng = points.minOf { it.lng }
        val maxLng = points.maxOf { it.lng }
        val latSpan = max(0.0005, maxLat - minLat)
        val lngSpan = max(0.0005, maxLng - minLng)

        val pad = 14f
        val drawW = size.width - pad * 2
        val drawH = size.height - pad * 2

        val mapped = points.map { pt ->
            val x = pad + ((pt.lng - minLng) / lngSpan).toFloat() * drawW
            val y = pad + (1f - ((pt.lat - minLat) / latSpan).toFloat()) * drawH
            Offset(x, y)
        }

        val path = Path().apply {
            moveTo(mapped.first().x, mapped.first().y)
            for (i in 1 until mapped.size) {
                lineTo(mapped[i].x, mapped[i].y)
            }
        }

        drawPath(
            path = path,
            color = SkyRouteGlow,
            style = Stroke(width = 14f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawPath(
            path = path,
            color = SkyRouteCore,
            style = Stroke(width = 5.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawCircle(color = Color(0xFF4CAF50), radius = 5.5f, center = mapped.first())
        drawCircle(color = InkBlack, radius = 5.5f, center = mapped.last())
    }
}
