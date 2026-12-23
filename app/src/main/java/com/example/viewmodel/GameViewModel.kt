package com.example.viewmodel

import android.app.Application
import android.net.Uri
import android.view.Choreographer
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AudioSettings
import com.example.data.CameraMode
import com.example.data.CareerStats
import com.example.data.ControlSettings
import com.example.data.GraphicsQuality
import com.example.data.GraphicsSettings
import com.example.data.MexicoRoute
import com.example.data.MusicPlayerState
import com.example.data.MusicRepository
import com.example.data.SavedTripProgress
import com.example.data.SettingsRepository
import com.example.data.TrailerType
import com.example.data.TruckCatalog
import com.example.data.TruckModelId
import com.example.data.WeatherMode
import com.example.renderer.TruckGLRenderer
import com.example.simulation.BlinkerState
import com.example.simulation.MexicoRoadGenerator
import com.example.simulation.MexicoRoadWorld
import com.example.simulation.TruckAudioEngine
import com.example.simulation.TruckPhysicsEngine
import com.example.simulation.TruckSimulationState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class AppScreen {
    MAIN_MENU,
    MEXICO_MAP,
    GARAGE,
    MUSIC_STUDIO,
    SETTINGS,
    DRIVING
}

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val settingsRepo = SettingsRepository(application)
    val musicRepo = MusicRepository(application)
    private val audioEngine = TruckAudioEngine()

    private val _currentScreen = MutableStateFlow(AppScreen.MAIN_MENU)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _graphicsSettings = MutableStateFlow(settingsRepo.loadGraphicsSettings())
    val graphicsSettings: StateFlow<GraphicsSettings> = _graphicsSettings.asStateFlow()

    private val _controlSettings = MutableStateFlow(settingsRepo.loadControlSettings())
    val controlSettings: StateFlow<ControlSettings> = _controlSettings.asStateFlow()

    private val _audioSettings = MutableStateFlow(settingsRepo.loadAudioSettings())
    val audioSettings: StateFlow<AudioSettings> = _audioSettings.asStateFlow()

    private val _selectedTruckId = MutableStateFlow(settingsRepo.loadSelectedTruckId())
    val selectedTruckId: StateFlow<TruckModelId> = _selectedTruckId.asStateFlow()

    private val _selectedLiveryId = MutableStateFlow(settingsRepo.loadSelectedLiveryId())
    val selectedLiveryId: StateFlow<String> = _selectedLiveryId.asStateFlow()

    private val _selectedTrailer = MutableStateFlow(settingsRepo.loadSelectedTrailer())
    val selectedTrailer: StateFlow<TrailerType> = _selectedTrailer.asStateFlow()

    private val _selectedRouteId = MutableStateFlow(settingsRepo.loadSelectedRouteId())
    val selectedRouteId: StateFlow<String> = _selectedRouteId.asStateFlow()

    private val _currentCity = MutableStateFlow(settingsRepo.loadCurrentCity())
    val currentCity: StateFlow<String> = _currentCity.asStateFlow()

    private val _careerStats = MutableStateFlow(settingsRepo.loadCareerStats())
    val careerStats: StateFlow<CareerStats> = _careerStats.asStateFlow()

    val musicState: StateFlow<MusicPlayerState> = musicRepo.state

    // Active driving simulation state
    private val _simState = MutableStateFlow(TruckSimulationState())
    val simState: StateFlow<TruckSimulationState> = _simState.asStateFlow()

    private val _cameraMode = MutableStateFlow(CameraMode.CAB_DRIVER)
    val cameraMode: StateFlow<CameraMode> = _cameraMode.asStateFlow()

    private val _freeCamZoom = MutableStateFlow(1.0f)
    val freeCamZoom: StateFlow<Float> = _freeCamZoom.asStateFlow()

    private val _measuredFps = MutableStateFlow(60)
    val measuredFps: StateFlow<Int> = _measuredFps.asStateFlow()

    private val _isPaused = MutableStateFlow(false)
    val isPaused: StateFlow<Boolean> = _isPaused.asStateFlow()

    private val _activeRenderer = MutableStateFlow<TruckGLRenderer?>(null)
    val activeRenderer: StateFlow<TruckGLRenderer?> = _activeRenderer.asStateFlow()

    private val _savedTrip = MutableStateFlow(settingsRepo.loadSavedTrip())
    val savedTrip: StateFlow<SavedTripProgress?> = _savedTrip.asStateFlow()

    private val _activeRoadWorld = MutableStateFlow<MexicoRoadWorld?>(null)
    val activeRoadWorld: StateFlow<MexicoRoadWorld?> = _activeRoadWorld.asStateFlow()

    private val _lastAutoSaveEpochMs = MutableStateFlow(0L)
    val lastAutoSaveEpochMs: StateFlow<Long> = _lastAutoSaveEpochMs.asStateFlow()

    private val _lastMusicScanQuery = MutableStateFlow(settingsRepo.loadLastMusicScanQuery())
    val lastMusicScanQuery: StateFlow<String> = _lastMusicScanQuery.asStateFlow()

    private var physicsEngine: TruckPhysicsEngine? = null
    private var simLoopJob: Job? = null
    private var vsyncCallback: Choreographer.FrameCallback? = null
    private var deliveryRewarded = false

    // Live touch inputs (volatile for 60Hz loop)
    @Volatile
    var steerTargetNorm: Float = 0f

    @Volatile
    var throttleInput: Float = 0f

    @Volatile
    var brakeInput: Float = 0f

    @Volatile
    var clutchInput: Float = 0f

    @Volatile
    var hornInput: Boolean = false

    @Volatile
    var walkForwardInput: Float = 0f

    @Volatile
    var walkStrafeLeftInput: Float = 0f

    @Volatile
    var refuelHoldInput: Boolean = false

    private var cabLookYaw = 0f
    private var cabLookPitch = 0f

    init {
        musicRepo.setVolume(_audioSettings.value.musicVolume)
    }

    fun navigateTo(screen: AppScreen) {
        if (screen != AppScreen.DRIVING && _currentScreen.value == AppScreen.DRIVING) {
            stopDrivingSession()
        }
        _currentScreen.value = screen
    }

    fun startRouteDrive(routeOverride: MexicoRoute? = null, resumeSaved: Boolean = false) {
        val currentSaved = _savedTrip.value
        val targetRoute = when {
            routeOverride != null -> routeOverride
            resumeSaved && currentSaved != null -> TruckCatalog.routeById(currentSaved.routeId)
            else -> TruckCatalog.routeById(_selectedRouteId.value)
        }
        _selectedRouteId.value = targetRoute.id
        settingsRepo.saveSelectedRouteId(targetRoute.id)

        stopDrivingSession(saveProgress = false)

        val truck = TruckCatalog.truckById(_selectedTruckId.value)
        val livery = TruckCatalog.liveryById(_selectedLiveryId.value)
        val trailer = _selectedTrailer.value
        val gfx = _graphicsSettings.value

        val roadWorld = MexicoRoadGenerator.generate(
            route = targetRoute,
            trafficCount = gfx.quality.trafficCount,
            propDensity = gfx.quality.propDensity
        )
        val engine = TruckPhysicsEngine(truck, trailer, roadWorld)
        if (resumeSaved && currentSaved != null && currentSaved.routeId == targetRoute.id) {
            engine.restoreFromSave(currentSaved)
        } else {
            clearSavedTrip()
        }
        physicsEngine = engine
        _activeRoadWorld.value = roadWorld
        deliveryRewarded = false
        _isPaused.value = false
        _cameraMode.value = CameraMode.CAB_DRIVER
        _freeCamZoom.value = 1.0f
        cabLookYaw = 0f
        cabLookPitch = 0f
        steerTargetNorm = 0f
        throttleInput = 0f
        brakeInput = 0f
        clutchInput = 0f
        hornInput = false
        walkForwardInput = 0f
        walkStrafeLeftInput = 0f
        refuelHoldInput = false

        val renderer = TruckGLRenderer(
            truckSpec = truck,
            livery = livery,
            trailerType = trailer,
            roadWorld = roadWorld,
            onFpsMeasured = { fps -> _measuredFps.value = fps }
        ).apply {
            graphicsSettings = gfx
            exhaustSmokeEnabled = _controlSettings.value.exhaustSmokeEnabled
            cameraMode = _cameraMode.value
            freeCamZoom = _freeCamZoom.value
            simState = engine.currentState()
        }

        _activeRenderer.value = renderer
        _simState.value = engine.currentState()
        _currentScreen.value = AppScreen.DRIVING

        audioEngine.setEngineProfile(truck.soundProfile)
        audioEngine.start()
        startPhysicsLoop(engine, renderer)
    }

    private fun startPhysicsLoop(engine: TruckPhysicsEngine, renderer: TruckGLRenderer) {
        simLoopJob?.cancel()
        simLoopJob = null
        vsyncCallback?.let { Choreographer.getInstance().removeFrameCallback(it) }

        var lastNs = 0L
        var lastSaveNs = 0L
        var smoothDt = 1f / 60f
        var frameParity = 0
        var uiTickCounter = 0

        val callback = object : Choreographer.FrameCallback {
            override fun doFrame(frameTimeNanos: Long) {
                if (vsyncCallback !== this) return
                Choreographer.getInstance().postFrameCallback(this)

                if (lastNs == 0L) {
                    lastNs = frameTimeNanos
                    lastSaveNs = frameTimeNanos
                    return
                }
                val rawDt = ((frameTimeNanos - lastNs) / 1_000_000_000f).coerceIn(0.008f, 0.033f)
                val targetLowFps = _graphicsSettings.value.targetFps <= 35
                frameParity++
                if (targetLowFps && (frameParity and 1) == 1) {
                    return
                }
                lastNs = frameTimeNanos
                smoothDt += (rawDt - smoothDt) * 0.25f
                val dt = smoothDt.coerceIn(0.008f, 0.033f)

                if (_isPaused.value) return

                val gfx = _graphicsSettings.value
                engine.setRefuelingHeld(refuelHoldInput)
                val physicsCallbacks = object : com.example.simulation.TruckAudioCallbacks by audioEngine {
                    override fun onTollPaid(feeMxn: Int) {
                        audioEngine.onTollPaid(feeMxn)
                        if (feeMxn > 0) {
                            val old = _careerStats.value
                            val updated = old.copy(balanceMxn = (old.balanceMxn - feeMxn).coerceAtLeast(0))
                            _careerStats.value = updated
                            settingsRepo.saveCareerStats(updated)
                        }
                    }
                }
                val nextState = engine.step(
                    dtRaw = dt,
                    steerTargetNorm = steerTargetNorm,
                    throttleInput = throttleInput,
                    brakeInput = brakeInput,
                    clutchInput = clutchInput,
                    hornActive = hornInput,
                    walkForwardInput = walkForwardInput,
                    walkStrafeLeftInput = walkStrafeLeftInput,
                    walkerCameraYawDeg = cabLookYaw,
                    controls = _controlSettings.value,
                    dynamicWeatherEnabled = true,
                    callbacks = physicsCallbacks
                )

                renderer.simState = nextState
                renderer.graphicsSettings = gfx
                renderer.exhaustSmokeEnabled = _controlSettings.value.exhaustSmokeEnabled
                renderer.cameraMode = _cameraMode.value
                renderer.cabLookYawDeg = cabLookYaw
                renderer.cabLookPitchDeg = cabLookPitch
                renderer.freeCamZoom = _freeCamZoom.value

                audioEngine.updateFromPhysics(nextState, _audioSettings.value)

                uiTickCounter++
                val prevUi = _simState.value
                val discreteChanged = nextState.gear != prevUi.gear ||
                    nextState.engineRunning != prevUi.engineRunning ||
                    nextState.engineCranking != prevUi.engineCranking ||
                    nextState.parkingBrakeEngaged != prevUi.parkingBrakeEngaged ||
                    nextState.headlightsOn != prevUi.headlightsOn ||
                    nextState.headlightMode != prevUi.headlightMode ||
                    nextState.fogLightsOn != prevUi.fogLightsOn ||
                    nextState.beaconLightsOn != prevUi.beaconLightsOn ||
                    nextState.cabDomeLightOn != prevUi.cabDomeLightOn ||
                    nextState.wipersOn != prevUi.wipersOn ||
                    nextState.wiperMode != prevUi.wiperMode ||
                    nextState.jakeBrakeStage != prevUi.jakeBrakeStage ||
                    nextState.blinkerState != prevUi.blinkerState ||
                    nextState.blinkerLit != prevUi.blinkerLit ||
                    nextState.walkPhase != prevUi.walkPhase ||
                    nextState.sleepPhase != prevUi.sleepPhase ||
                    nextState.nearGasStation != prevUi.nearGasStation ||
                    nextState.fuelHoseState != prevUi.fuelHoseState ||
                    nextState.nearFuelPump != prevUi.nearFuelPump ||
                    nextState.nearFuelTank != prevUi.nearFuelTank ||
                    nextState.refuelCostMxn != prevUi.refuelCostMxn ||
                    nextState.cargoJobPhase != prevUi.cargoJobPhase ||
                    nextState.lowAirWarning != prevUi.lowAirWarning ||
                    nextState.springBrakeLocked != prevUi.springBrakeLocked ||
                    nextState.policeNearby != prevUi.policeNearby ||
                    nextState.policeStopActive != prevUi.policeStopActive ||
                    nextState.policeFineMxn != prevUi.policeFineMxn ||
                    nextState.hoodOpen != prevUi.hoodOpen ||
                    nextState.tollNearby != prevUi.tollNearby ||
                    nextState.tollPlazaName != prevUi.tollPlazaName ||
                    nextState.tollFeeMxn != prevUi.tollFeeMxn ||
                    (nextState.tollBannerTimer > 0f) != (prevUi.tollBannerTimer > 0f) ||
                    nextState.trailerAttached != prevUi.trailerAttached ||
                    nextState.trailerCouplingPhase != prevUi.trailerCouplingPhase ||
                    nextState.hosesConnected != prevUi.hosesConnected ||
                    nextState.nearCouplingZone != prevUi.nearCouplingZone ||
                    nextState.cruiseControlEnabled != prevUi.cruiseControlEnabled ||
                    nextState.cruiseTargetSpeedKmh != prevUi.cruiseTargetSpeedKmh ||
                    nextState.deliveryCompleted != prevUi.deliveryCompleted

                if (discreteChanged || targetLowFps || (uiTickCounter and 1) == 0) {
                    _simState.value = nextState
                }

                if (nextState.deliveryCompleted && !deliveryRewarded) {
                    deliveryRewarded = true
                    awardDeliveryReward()
                    clearSavedTrip()
                } else if (!nextState.deliveryCompleted && (frameTimeNanos - lastSaveNs) >= 4_000_000_000L) {
                    lastSaveNs = frameTimeNanos
                    saveActiveTripNow()
                }
            }
        }
        vsyncCallback = callback
        Choreographer.getInstance().postFrameCallback(callback)
    }

    private fun awardDeliveryReward() {
        val route = TruckCatalog.routeById(_selectedRouteId.value)
        val trailer = _selectedTrailer.value
        val payout = (route.basePayoutMxn * trailer.payoutMultiplier).toInt()
        val old = _careerStats.value
        val updated = old.copy(
            totalKmDriven = old.totalKmDriven + route.realWorldKm,
            deliveriesCompleted = old.deliveriesCompleted + 1,
            balanceMxn = old.balanceMxn + payout
        )
        _careerStats.value = updated
        settingsRepo.saveCareerStats(updated)

        val newCity = route.destinationCity
        _currentCity.value = newCity
        settingsRepo.saveCurrentCity(newCity)
        val nextRoute = TruckCatalog.routesFromCity(newCity).firstOrNull()
        if (nextRoute != null) {
            _selectedRouteId.value = nextRoute.id
            settingsRepo.saveSelectedRouteId(nextRoute.id)
        }
    }

    fun saveActiveTripNow() {
        val engine = physicsEngine ?: return
        val st = engine.currentState()
        if (st.deliveryCompleted || deliveryRewarded) return
        val progress = engine.exportTripProgress()
        settingsRepo.saveTripProgress(progress)
        _savedTrip.value = progress
        _lastAutoSaveEpochMs.value = progress.savedAtEpochMs
    }

    fun clearSavedTrip() {
        settingsRepo.clearSavedTrip()
        _savedTrip.value = null
    }

    fun stopDrivingSession(saveProgress: Boolean = true) {
        if (saveProgress) {
            saveActiveTripNow()
        }
        simLoopJob?.cancel()
        simLoopJob = null
        vsyncCallback?.let { Choreographer.getInstance().removeFrameCallback(it) }
        vsyncCallback = null
        audioEngine.stop()
        musicRepo.resumeAfterGamePause()
        _isPaused.value = false
        physicsEngine = null
        _activeRenderer.value = null
        _activeRoadWorld.value = null
    }

    fun setPaused(paused: Boolean) {
        if (paused) {
            saveActiveTripNow()
            hornInput = false
            throttleInput = 0f
            brakeInput = 0f
            walkForwardInput = 0f
            walkStrafeLeftInput = 0f
            refuelHoldInput = false
            audioEngine.setPaused(true)
            _activeRenderer.value?.isPaused = true
            musicRepo.pauseForGamePause()
        } else {
            audioEngine.setPaused(false)
            _activeRenderer.value?.isPaused = false
            musicRepo.resumeAfterGamePause()
        }
        _isPaused.value = paused
    }

    fun setAppBackgroundPaused(backgroundPaused: Boolean) {
        if (backgroundPaused) {
            saveActiveTripNow()
            hornInput = false
            throttleInput = 0f
            brakeInput = 0f
            walkForwardInput = 0f
            walkStrafeLeftInput = 0f
            refuelHoldInput = false
            // Unregister vsync physics loop completely so zero CPU/battery runs in background!
            vsyncCallback?.let { Choreographer.getInstance().removeFrameCallback(it) }
            vsyncCallback = null
            simLoopJob?.cancel()
            simLoopJob = null
            audioEngine.stop()
            _activeRenderer.value?.isPaused = true
            musicRepo.pauseForGamePause()
        } else {
            if (_currentScreen.value == AppScreen.DRIVING && !_isPaused.value) {
                audioEngine.start()
                audioEngine.setPaused(false)
                _activeRenderer.value?.isPaused = false
                val engine = physicsEngine
                val renderer = _activeRenderer.value
                if (engine != null && renderer != null && vsyncCallback == null) {
                    startPhysicsLoop(engine, renderer)
                }
                musicRepo.resumeAfterGamePause()
            } else if (_currentScreen.value != AppScreen.DRIVING) {
                musicRepo.resumeAfterGamePause()
            }
        }
    }

    fun cycleCameraMode() {
        val modes = CameraMode.entries
        val next = modes[(modes.indexOf(_cameraMode.value) + 1) % modes.size]
        _cameraMode.value = next
        _freeCamZoom.value = 1.0f
        cabLookYaw = if (next == CameraMode.CAB_SLEEPER) 165f else 0f
        cabLookPitch = 0f
    }

    fun setCameraPreset(mode: CameraMode, yawDeg: Float = 0f, pitchDeg: Float = 0f) {
        _cameraMode.value = mode
        _freeCamZoom.value = 1.0f
        cabLookYaw = yawDeg
        cabLookPitch = pitchDeg
    }

    fun adjustCabLook(deltaYaw: Float, deltaPitch: Float) {
        val sens = _controlSettings.value.cameraLookSensitivity.coerceIn(0.4f, 2.2f)
        cabLookYaw = (cabLookYaw + deltaYaw * sens)
        if (cabLookYaw > 180f) cabLookYaw -= 360f
        if (cabLookYaw < -180f) cabLookYaw += 360f
        cabLookPitch = (cabLookPitch + deltaPitch * sens).coerceIn(-45f, 45f)
    }

    fun payPoliceFineAndContinue() {
        val fine = physicsEngine?.payPoliceFineAndContinue(audioEngine) ?: return
        if (fine > 0) {
            val old = _careerStats.value
            val updated = old.copy(balanceMxn = (old.balanceMxn - fine).coerceAtLeast(0))
            _careerStats.value = updated
            settingsRepo.saveCareerStats(updated)
        }
        physicsEngine?.let { _simState.value = it.currentState() }
        saveActiveTripNow()
    }

    /** Pinch-out scaleFactor > 1 zooms IN (decreases camera distance multiplier). */
    fun adjustFreeCamZoom(scaleFactor: Float) {
        val updated = (_freeCamZoom.value / scaleFactor.coerceIn(0.6f, 1.6f)).coerceIn(0.32f, 2.8f)
        _freeCamZoom.value = updated
    }

    fun toggleHeadlights() = physicsEngine?.cycleHeadlightMode()
    fun cycleHeadlightMode() = physicsEngine?.cycleHeadlightMode()
    fun toggleFogLights() = physicsEngine?.toggleFogLights()
    fun toggleBeaconLights() = physicsEngine?.toggleBeaconLights()
    fun toggleCabDomeLight() = physicsEngine?.toggleCabDomeLight()
    fun toggleWipers() = physicsEngine?.cycleWiperMode()
    fun cycleWiperMode() = physicsEngine?.cycleWiperMode()
    fun toggleHazards() = physicsEngine?.toggleHazards()
    fun performCargoAction(): Boolean = physicsEngine?.performCargoAction(audioEngine) ?: false
    fun cycleJakeBrake() = physicsEngine?.cycleJakeBrake()
    fun toggleParkingBrake() = physicsEngine?.toggleParkingBrake(audioEngine)
    fun toggleEngineIgnition() = physicsEngine?.toggleEngineIgnition(audioEngine)
    fun toggleHood(): Boolean = physicsEngine?.toggleHood(audioEngine) ?: false
    fun toggleCruiseControl(): Boolean = physicsEngine?.toggleCruiseControl() ?: false
    fun adjustCruiseSpeed(deltaKmh: Float) { physicsEngine?.adjustCruiseSpeed(deltaKmh) }
    fun connectHosesAndCouple(): Boolean = physicsEngine?.connectHosesAndCouple(audioEngine) ?: false
    fun raiseLandingGear(): Boolean = physicsEngine?.raiseLandingGear(audioEngine) ?: false
    fun lowerLandingGear(): Boolean = physicsEngine?.lowerLandingGear(audioEngine) ?: false
    fun disconnectHosesAndUncouple(): Boolean = physicsEngine?.disconnectHosesAndUncouple(audioEngine) ?: false
    fun jumpToFifthWheel() {
        val ok = physicsEngine?.jumpToFifthWheel() ?: false
        if (ok) {
            cabLookYaw = -90f
            cabLookPitch = -8f
        }
    }
    fun setBlinker(blinker: BlinkerState) = physicsEngine?.setBlinker(blinker)
    fun startSleepSequence(): Boolean = physicsEngine?.startSleepSequence() ?: false

    fun startExitTruck(): Boolean {
        val ok = physicsEngine?.startExitTruck(audioEngine) ?: false
        if (ok) {
            steerTargetNorm = 0f
            throttleInput = 0f
            brakeInput = 0f
            clutchInput = 0f
            hornInput = false
            walkForwardInput = 0f
            walkStrafeLeftInput = 0f
            cabLookYaw = 62f
            cabLookPitch = -4f
        }
        return ok
    }

    fun startEnterTruck(): Boolean {
        val ok = physicsEngine?.startEnterTruck(audioEngine) ?: false
        if (ok) {
            walkForwardInput = 0f
            walkStrafeLeftInput = 0f
            refuelHoldInput = false
            cabLookYaw = 0f
            cabLookPitch = 0f
        }
        return ok
    }

    fun grabFuelHose() {
        physicsEngine?.grabFuelHose(audioEngine)
    }

    fun hangFuelHose() {
        refuelHoldInput = false
        physicsEngine?.hangFuelHose(audioEngine)
    }

    fun jumpToFuelPump() {
        val ok = physicsEngine?.jumpToFuelPump() ?: false
        if (ok) {
            cabLookYaw = -85f
            cabLookPitch = -6f
        }
    }

    fun jumpToInspectZone(offsetLeft: Float, offsetForward: Float, yawDeg: Float, report: String) {
        physicsEngine?.jumpToInspectZone(offsetLeft, offsetForward, yawDeg, report)
        cabLookYaw = yawDeg
        cabLookPitch = -4f
    }

    fun inspectAndServiceTruck() {
        physicsEngine?.inspectAndServiceTruck(audioEngine)
        saveActiveTripNow()
    }
    fun refuelDiesel() {
        physicsEngine?.refuelDiesel(audioEngine)
        saveActiveTripNow()
    }
    fun repairTruck() {
        physicsEngine?.repairTruck(audioEngine)
        saveActiveTripNow()
    }
    fun shiftUp() = physicsEngine?.shiftUp(_controlSettings.value.transmissionMode, clutchInput, audioEngine)
    fun shiftDown() = physicsEngine?.shiftDown(_controlSettings.value.transmissionMode, clutchInput, audioEngine)
    fun setGearDirect(gear: Int) = physicsEngine?.setGearDirect(gear, _controlSettings.value.transmissionMode, clutchInput, audioEngine)
    fun triggerRadioHand() = physicsEngine?.triggerRadioHand()
    fun setWeatherMode(mode: WeatherMode) = physicsEngine?.setWeatherMode(mode)
    fun cycleWeatherMode() = physicsEngine?.cycleWeatherMode()

    // Settings & Garage mutators
    fun selectTruck(id: TruckModelId) {
        _selectedTruckId.value = id
        settingsRepo.saveSelectedTruckId(id)
        if (id == TruckModelId.KENVORT_T680_46) {
            _selectedLiveryId.value = "gunmetal_46"
            settingsRepo.saveSelectedLiveryId("gunmetal_46")
        }
    }

    fun selectLivery(id: String) {
        _selectedLiveryId.value = id
        settingsRepo.saveSelectedLiveryId(id)
    }

    fun selectTrailer(trailer: TrailerType) {
        _selectedTrailer.value = trailer
        settingsRepo.saveSelectedTrailer(trailer)
    }

    fun selectRoute(routeId: String) {
        _selectedRouteId.value = routeId
        settingsRepo.saveSelectedRouteId(routeId)
    }

    fun relocateCity(city: String) {
        _currentCity.value = city
        settingsRepo.saveCurrentCity(city)
        val firstFromCity = TruckCatalog.routesFromCity(city).firstOrNull()
        if (firstFromCity != null) {
            _selectedRouteId.value = firstFromCity.id
            settingsRepo.saveSelectedRouteId(firstFromCity.id)
        }
    }

    fun applyGraphicsPreset(quality: GraphicsQuality) {
        val updated = _graphicsSettings.value.copy(
            quality = quality,
            drawDistanceMeters = quality.drawDistanceMeters,
            renderScale = quality.renderScale
        )
        _graphicsSettings.value = updated
        settingsRepo.saveGraphicsSettings(updated)
    }

    fun updateGraphicsSettings(updated: GraphicsSettings) {
        _graphicsSettings.value = updated
        settingsRepo.saveGraphicsSettings(updated)
    }

    fun updateControlSettings(updated: ControlSettings) {
        _controlSettings.value = updated
        settingsRepo.saveControlSettings(updated)
    }

    fun updateAudioSettings(updated: AudioSettings) {
        _audioSettings.value = updated
        settingsRepo.saveAudioSettings(updated)
        musicRepo.setVolume(updated.musicVolume)
    }

    fun toggleSoundMuted() {
        val current = _audioSettings.value
        updateAudioSettings(current.copy(muted = !current.muted))
    }

    fun importMp3Files(uris: List<Uri>) {
        viewModelScope.launch {
            musicRepo.importAudioUris(uris)
        }
    }

    fun scanFolderMusic(treeUri: Uri) {
        viewModelScope.launch {
            musicRepo.scanLocalFolderTree(treeUri)
        }
    }

    fun scanBitChordGitHub(repoOrUrl: String) {
        val cleaned = repoOrUrl.trim()
        if (cleaned.isNotEmpty()) {
            _lastMusicScanQuery.value = cleaned
            settingsRepo.saveLastMusicScanQuery(cleaned)
        }
        viewModelScope.launch {
            musicRepo.scanBitChordGitHub(cleaned)
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopDrivingSession()
        musicRepo.release()
    }
}
