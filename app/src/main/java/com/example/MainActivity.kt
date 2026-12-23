package com.example

import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.CameraMode
import com.example.data.TruckCatalog
import com.example.ui.screens.DriveScreen
import com.example.ui.screens.GarageScreen
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.MexicoMapScreen
import com.example.ui.screens.MusicManagerScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.AsphaltDark
import com.example.ui.theme.TractoMexicoTheme
import com.example.viewmodel.AppScreen
import com.example.viewmodel.GameViewModel

class MainActivity : ComponentActivity() {

    private fun hideSystemBars() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        hideSystemBars()
        setContent {
            TractoMexicoTheme {
                val vm: GameViewModel = viewModel()

                val screen by vm.currentScreen.collectAsStateWithLifecycle()
                val graphics by vm.graphicsSettings.collectAsStateWithLifecycle()
                val controls by vm.controlSettings.collectAsStateWithLifecycle()
                val audio by vm.audioSettings.collectAsStateWithLifecycle()
                val truckId by vm.selectedTruckId.collectAsStateWithLifecycle()
                val liveryId by vm.selectedLiveryId.collectAsStateWithLifecycle()
                val trailer by vm.selectedTrailer.collectAsStateWithLifecycle()
                val routeId by vm.selectedRouteId.collectAsStateWithLifecycle()
                val currentCity by vm.currentCity.collectAsStateWithLifecycle()
                val career by vm.careerStats.collectAsStateWithLifecycle()
                val musicState by vm.musicState.collectAsStateWithLifecycle()
                val sim by vm.simState.collectAsStateWithLifecycle()
                val fps by vm.measuredFps.collectAsStateWithLifecycle()
                val cameraMode by vm.cameraMode.collectAsStateWithLifecycle()
                val freeCamZoom by vm.freeCamZoom.collectAsStateWithLifecycle()
                val isPaused by vm.isPaused.collectAsStateWithLifecycle()
                val renderer by vm.activeRenderer.collectAsStateWithLifecycle()
                val savedTrip by vm.savedTrip.collectAsStateWithLifecycle()
                val activeRoadWorld by vm.activeRoadWorld.collectAsStateWithLifecycle()
                val lastAutoSaveEpochMs by vm.lastAutoSaveEpochMs.collectAsStateWithLifecycle()
                val lastMusicScanQuery by vm.lastMusicScanQuery.collectAsStateWithLifecycle()

                val lifecycleOwner = LocalLifecycleOwner.current
                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        when (event) {
                            Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> vm.setAppBackgroundPaused(true)
                            Lifecycle.Event.ON_RESUME -> {
                                hideSystemBars()
                                vm.setAppBackgroundPaused(false)
                            }
                            Lifecycle.Event.ON_DESTROY -> vm.setAppBackgroundPaused(true)
                            else -> Unit
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }

                LaunchedEffect(Unit) {
                    requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                }

                BackHandler(enabled = screen != AppScreen.MAIN_MENU) {
                    if (screen == AppScreen.DRIVING && !isPaused) {
                        vm.setPaused(true)
                    } else {
                        vm.navigateTo(AppScreen.MAIN_MENU)
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = AsphaltDark
                ) {
                    AnimatedContent(
                        targetState = screen,
                        label = "screen_transition"
                    ) { current ->
                        when (current) {
                            AppScreen.MAIN_MENU -> {
                                MainMenuScreen(
                                    selectedTruck = TruckCatalog.truckById(truckId),
                                    selectedLivery = TruckCatalog.liveryById(liveryId),
                                    selectedTrailer = trailer,
                                    selectedRoute = TruckCatalog.routeById(routeId),
                                    careerStats = career,
                                    mp3Count = musicState.tracks.size,
                                    savedTrip = savedTrip,
                                    onStartDrive = { vm.startRouteDrive(resumeSaved = false) },
                                    onResumeSavedTrip = { vm.startRouteDrive(resumeSaved = true) },
                                    onNavigate = { vm.navigateTo(it) },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            AppScreen.MEXICO_MAP -> {
                                MexicoMapScreen(
                                    currentCity = currentCity,
                                    selectedRouteId = routeId,
                                    savedTrip = savedTrip,
                                    onRelocateCity = { vm.relocateCity(it) },
                                    onSelectRoute = { vm.selectRoute(it) },
                                    onStartRoute = { vm.startRouteDrive(routeOverride = it, resumeSaved = savedTrip?.routeId == it.id) },
                                    onBack = { vm.navigateTo(AppScreen.MAIN_MENU) }
                                )
                            }
                            AppScreen.GARAGE -> {
                                GarageScreen(
                                    selectedTruckId = truckId,
                                    selectedLiveryId = liveryId,
                                    selectedTrailer = trailer,
                                    onSelectTruck = { vm.selectTruck(it) },
                                    onSelectLivery = { vm.selectLivery(it) },
                                    onSelectTrailer = { vm.selectTrailer(it) },
                                    onBack = { vm.navigateTo(AppScreen.MAIN_MENU) }
                                )
                            }
                            AppScreen.MUSIC_STUDIO -> {
                                MusicManagerScreen(
                                    musicState = musicState,
                                    audioSettings = audio,
                                    onImportUris = { vm.importMp3Files(it) },
                                    onPlayAt = { vm.musicRepo.playTrackAt(it) },
                                    onTogglePlay = { vm.musicRepo.togglePlayPause() },
                                    onNext = { vm.musicRepo.nextTrack() },
                                    onPrev = { vm.musicRepo.previousTrack() },
                                    onSeekTo = { vm.musicRepo.seekTo(it) },
                                    onToggleShuffle = { vm.musicRepo.toggleShuffle() },
                                    onToggleRepeat = { vm.musicRepo.toggleRepeat() },
                                    onClearAllTracks = { vm.musicRepo.clearAllTracks() },
                                    onRemoveTrack = { vm.musicRepo.removeTrack(it) },
                                    onMusicVolumeChange = { vm.updateAudioSettings(audio.copy(musicVolume = it)) },
                                    onBack = { vm.navigateTo(AppScreen.MAIN_MENU) }
                                )
                            }
                            AppScreen.SETTINGS -> {
                                SettingsScreen(
                                    graphics = graphics,
                                    controls = controls,
                                    audio = audio,
                                    onApplyPreset = { vm.applyGraphicsPreset(it) },
                                    onUpdateGraphics = { vm.updateGraphicsSettings(it) },
                                    onUpdateControls = { vm.updateControlSettings(it) },
                                    onUpdateAudio = { vm.updateAudioSettings(it) },
                                    onBack = { vm.navigateTo(AppScreen.MAIN_MENU) }
                                )
                            }
                            AppScreen.DRIVING -> {
                                DriveScreen(
                                    renderer = renderer,
                                    roadWorld = activeRoadWorld,
                                    route = TruckCatalog.routeById(routeId),
                                    trailer = trailer,
                                    sim = sim,
                                    fps = fps,
                                    cameraMode = cameraMode,
                                    freeCamZoom = freeCamZoom,
                                    graphics = graphics,
                                    controls = controls,
                                    musicState = musicState,
                                    isPaused = isPaused,
                                    lastAutoSaveEpochMs = lastAutoSaveEpochMs,
                                    onCabLookDelta = { dy, dp -> vm.adjustCabLook(dy, dp) },
                                    onZoomDelta = { factor -> vm.adjustFreeCamZoom(factor) },
                                    onCycleCamera = { vm.cycleCameraMode() },
                                    onToggleIgnition = { vm.toggleEngineIgnition() },
                                    onToggleHood = { vm.toggleHood() },
                                    onExitTruck = { vm.startExitTruck() },
                                    onEnterTruck = { vm.startEnterTruck() },
                                    onWalkMoveChanged = { fwd, left ->
                                        vm.walkForwardInput = fwd
                                        vm.walkStrafeLeftInput = left
                                    },
                                    onInspectService = { vm.inspectAndServiceTruck() },
                                    onJumpInspectZone = { l, f, y, msg -> vm.jumpToInspectZone(l, f, y, msg) },
                                    onSleepInCab = { vm.startSleepSequence() },
                                    onRepairTruck = { vm.repairTruck() },
                                    onGrabFuelHose = { vm.grabFuelHose() },
                                    onHangFuelHose = { vm.hangFuelHose() },
                                    onRefuelHoldChanged = { vm.refuelHoldInput = it },
                                    onJumpToFuelPump = { vm.jumpToFuelPump() },
                                    onResetCabView = {
                                        vm.setCameraPreset(CameraMode.CAB_DRIVER, yawDeg = 0f, pitchDeg = 0f)
                                    },
                                    onSteerChanged = { vm.steerTargetNorm = it },
                                    onThrottleChanged = { vm.throttleInput = it },
                                    onBrakeChanged = { vm.brakeInput = it },
                                    onClutchChanged = { vm.clutchInput = it },
                                    onHornChanged = { vm.hornInput = it },
                                    onToggleBlinker = { vm.setBlinker(it) },
                                    onToggleHazards = { vm.toggleHazards() },
                                    onCycleHeadlights = { vm.cycleHeadlightMode() },
                                    onToggleFogLights = { vm.toggleFogLights() },
                                    onToggleBeaconLights = { vm.toggleBeaconLights() },
                                    onToggleCabDomeLight = { vm.toggleCabDomeLight() },
                                    onCycleWipers = { vm.cycleWiperMode() },
                                    onCycleWeather = { vm.cycleWeatherMode() },
                                    onPerformCargoAction = { vm.performCargoAction() },
                                    onToggleCruise = { vm.toggleCruiseControl() },
                                    onAdjustCruiseSpeed = { vm.adjustCruiseSpeed(it) },
                                    onConnectHoses = { vm.connectHosesAndCouple() },
                                    onRaiseLandingGear = { vm.raiseLandingGear() },
                                    onLowerLandingGear = { vm.lowerLandingGear() },
                                    onDisconnectHoses = { vm.disconnectHosesAndUncouple() },
                                    onJumpToFifthWheel = { vm.jumpToFifthWheel() },
                                    onPayPoliceFine = { vm.payPoliceFineAndContinue() },
                                    onCycleJakeBrake = { vm.cycleJakeBrake() },
                                    onToggleParkingBrake = { vm.toggleParkingBrake() },
                                    onShiftDown = { vm.shiftDown() },
                                    onShiftUp = { vm.shiftUp() },
                                    onSetReverse = {
                                        vm.setGearDirect(if (sim.gear < 0) 1 else -1)
                                    },
                                    onSetNeutral = { vm.setGearDirect(0) },
                                    onSetGearDirect = { vm.setGearDirect(it) },
                                    onUpdateControls = { vm.updateControlSettings(it) },
                                    onUpdateGraphics = { vm.updateGraphicsSettings(it) },
                                    onToggleMusic = {
                                        vm.musicRepo.togglePlayPause()
                                        vm.triggerRadioHand()
                                    },
                                    onNextMusic = {
                                        vm.musicRepo.nextTrack()
                                        vm.triggerRadioHand()
                                    },
                                    onPauseChanged = { vm.setPaused(it) },
                                    onOpenQuickSettings = { vm.navigateTo(AppScreen.SETTINGS) },
                                    onExitToMenu = { vm.navigateTo(AppScreen.MAIN_MENU) },
                                    soundMuted = audio.muted,
                                    onToggleSoundMuted = { vm.toggleSoundMuted() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        hideSystemBars()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }
}
