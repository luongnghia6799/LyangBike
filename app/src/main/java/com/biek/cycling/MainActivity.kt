package com.biek.cycling

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.biek.cycling.ui.components.AppTab
import com.biek.cycling.ui.components.FloatingPillBottomNav
import com.biek.cycling.ui.screens.HomeScreen
import com.biek.cycling.ui.screens.RideScreen
import com.biek.cycling.ui.screens.SafetySettingsScreen
import com.biek.cycling.ui.screens.StatsScreen
import com.biek.cycling.ui.theme.DapChieuTheme
import com.biek.cycling.ui.theme.DividerSoft
import com.biek.cycling.ui.theme.InkBlack
import com.biek.cycling.ui.theme.InkMuted
import com.biek.cycling.ui.theme.RevoOrange
import com.biek.cycling.ui.theme.SurfaceCream
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as BiekApp
        setContent {
            val settings by app.preferencesManager.settings.collectAsState()
            DapChieuTheme(
                themeMode = settings.themeMode,
                paletteId = settings.colorPalette
            ) {
                DapChieuRoot(app = app)
            }
        }
    }
}

@Composable
private fun DapChieuRoot(app: BiekApp) {
    val settings by app.preferencesManager.settings.collectAsState()
    val rides by app.rideDatabase.rides.collectAsState()
    val weather by app.weatherRepository.weather.collectAsState()
    val isWeatherLoading by app.weatherRepository.isLoading.collectAsState()
    val rideState by app.rideTrackingManager.state.collectAsState()

    var selectedTab by rememberSaveable { mutableStateOf(AppTab.HOME) }
    var visitedTabs by remember { mutableStateOf(setOf(AppTab.HOME, selectedTab)) }
    var showPreload by rememberSaveable { mutableStateOf(true) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(selectedTab) {
        if (selectedTab !in visitedTabs) {
            visitedTabs = visitedTabs + selectedTab
        }
    }

    val selectTab: (AppTab) -> Unit = { tab ->
        if (tab !in visitedTabs) {
            visitedTabs = visitedTabs + tab
        }
        selectedTab = tab
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        app.rideTrackingManager.fetchLastKnownLocation()
        val s = app.rideTrackingManager.state.value
        scope.launch {
            app.weatherRepository.fetchAfternoonWeather(s.lastKnownLat, s.lastKnownLng)
        }
    }

    LaunchedEffect(Unit) {
        // Preload location & afternoon weather in parallel during splash
        app.rideTrackingManager.fetchLastKnownLocation()
        launch {
            app.weatherRepository.fetchAfternoonWeather(rideState.lastKnownLat, rideState.lastKnownLng)
        }
        if (showPreload) {
            delay(1050L)
            showPreload = false
        }
        val perms = buildList {
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        permissionLauncher.launch(perms.toTypedArray())
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceCream)
    ) {
        // Keep visited tabs alive in memory (especially MapLibre MapView!) so switching tabs is 0ms silky smooth!
        TabContainer(visible = selectedTab == AppTab.HOME) {
            HomeScreen(
                settings = settings,
                weather = weather,
                isWeatherLoading = isWeatherLoading,
                rides = rides,
                rideState = rideState,
                onStartRideClick = { selectTab(AppTab.RIDE) },
                onOpenRemindersClick = { selectTab(AppTab.SAFETY) },
                onRefreshWeather = {
                    scope.launch {
                        app.weatherRepository.fetchAfternoonWeather(
                            rideState.lastKnownLat,
                            rideState.lastKnownLng
                        )
                    }
                }
            )
        }

        if (AppTab.RIDE in visitedTabs) {
            TabContainer(visible = selectedTab == AppTab.RIDE) {
                RideScreen(
                    rideState = rideState,
                    settings = settings,
                    onStartRide = { app.rideTrackingManager.startRide() },
                    onPauseRide = { app.rideTrackingManager.pauseRide() },
                    onResumeRide = { app.rideTrackingManager.resumeRide() },
                    onFinishRide = { app.rideTrackingManager.finishAndSaveRide() },
                    onToggleDemoMode = { app.rideTrackingManager.setDemoMode(it) },
                    onAcknowledgeHydration = { app.rideTrackingManager.acknowledgeHydration() }
                )
            }
        }

        if (AppTab.STATS in visitedTabs) {
            TabContainer(visible = selectedTab == AppTab.STATS) {
                StatsScreen(
                    rides = rides,
                    settings = settings,
                    onDeleteRide = { app.rideDatabase.deleteRide(it) },
                    onLoadFullPoints = { app.rideDatabase.getFullPointsForRide(it) }
                )
            }
        }

        if (AppTab.SAFETY in visitedTabs) {
            TabContainer(visible = selectedTab == AppTab.SAFETY) {
                SafetySettingsScreen(
                    settings = settings,
                    rideState = rideState,
                    rides = rides,
                    onUpdateSettings = { app.preferencesManager.updateSettings(it) }
                )
            }
        }

        // Smooth 2D Floating Pill Bottom Navigation Bar
        FloatingPillBottomNav(
            selectedTab = selectedTab,
            onSelect = selectTab,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .zIndex(10f)
                .navigationBarsPadding()
                .padding(bottom = 14.dp)
        )

        // Smooth 2D Editorial Preload Splash Overlay
        AnimatedVisibility(
            visible = showPreload,
            exit = fadeOut(tween(280, easing = FastOutSlowInEasing)),
            modifier = Modifier
                .fillMaxSize()
                .zIndex(50f)
        ) {
            PreloadSplashOverlay(riderName = settings.riderName)
        }
    }
}

@Composable
private fun PreloadSplashOverlay(riderName: String) {
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { started = true }

    val logoScale by animateFloatAsState(
        targetValue = if (started) 1f else 0.84f,
        animationSpec = tween(420, easing = FastOutSlowInEasing),
        label = "preloadScale"
    )
    val logoAlpha by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(320, easing = FastOutSlowInEasing),
        label = "preloadAlpha"
    )
    val progress by animateFloatAsState(
        targetValue = if (started) 1f else 0.08f,
        animationSpec = tween(920, easing = FastOutSlowInEasing),
        label = "preloadBar"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceCream)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.graphicsLayer {
                alpha = logoAlpha
                scaleX = logoScale
                scaleY = logoScale
            }
        ) {
            Image(
                painter = painterResource(id = R.drawable.app_logo),
                contentDescription = "LyangBike",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(104.dp)
                    .clip(RoundedCornerShape(28.dp))
            )
            Spacer(Modifier.height(18.dp))
            Text(
                text = "LyangBike",
                color = InkBlack,
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.5).sp
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Hành trình buổi chiều của $riderName",
                color = InkMuted,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(Modifier.height(26.dp))
            Box(
                modifier = Modifier
                    .width(120.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(DividerSoft)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .background(RevoOrange)
                )
            }
        }
    }
}

@Composable
private fun TabContainer(
    visible: Boolean,
    content: @Composable () -> Unit
) {
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 160),
        label = "tabFade"
    )
    val scale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.985f,
        animationSpec = tween(durationMillis = 160),
        label = "tabScale"
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(if (visible) 1f else 0f)
            .graphicsLayer {
                this.alpha = alpha
                scaleX = scale
                scaleY = scale
                translationY = if (visible) 0f else 100_000f
            }
    ) {
        content()
    }
}
