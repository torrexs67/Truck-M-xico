package com.example.simulation

import com.example.data.AmericanTruckSpec
import com.example.data.CargoJobPhase
import com.example.data.ControlSettings
import com.example.data.HeadlightMode
import com.example.data.SavedTripProgress
import com.example.data.TrailerType
import com.example.data.TransmissionMode
import com.example.data.WeatherMode
import com.example.data.WiperMode
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

enum class BlinkerState {
    OFF, LEFT, RIGHT, HAZARDS
}

enum class SleepPhase {
    NONE,
    STANDING_UP,
    LYING_DOWN,
    SLEEPING,
    WAKING_UP,
    SITTING_BACK
}

enum class WalkPhase {
    INSIDE_CAB,
    OPENING_DOOR_EXIT,
    STEPPING_OUT,
    WALKING_INSPECT,
    OPENING_DOOR_ENTER,
    STEPPING_IN,
    CLOSING_DOOR_ENTER
}

enum class FuelHoseState {
    HOLSTERED,
    HOLDING_NOZZLE,
    REFUELING
}

data class TruckSimulationState(
    val distanceMeters: Float = 0f,
    val totalRouteMeters: Float = 425_000f,
    val speedKmh: Float = 0f,
    val speedMs: Float = 0f,
    val rpm: Float = 680f,
    val turboBoostPsi: Float = 0f,
    val engineRunning: Boolean = true,
    val engineCranking: Boolean = false,
    val gear: Int = 1, // -1 = R, 0 = N, 1..maxGears
    val maxGears: Int = 18,
    val shifterPitchDeg: Float = -9f,
    val shifterRollDeg: Float = -7f,
    val steeringAngleNorm: Float = 0f,
    val wheelRotationRad: Float = 0f,
    val throttleInput: Float = 0f,
    val brakeInput: Float = 0f,
    val clutchInput: Float = 0f,
    val clutchWarningTimer: Float = 0f,
    val jakeBrakeStage: Int = 0,
    val jakeBrakeActiveNow: Boolean = false,
    val parkingBrakeEngaged: Boolean = false,
    val primaryAirPsi: Float = 118f,
    val secondaryAirPsi: Float = 118f,
    val lowAirWarning: Boolean = false,
    val springBrakeLocked: Boolean = false,
    val fuelPercent: Float = 94f,
    val fatiguePercent: Float = 8f,
    val engineTempC: Float = 82f,
    val damagePercent: Float = 0f,
    val nearGasStation: Boolean = false,
    val sleepPhase: SleepPhase = SleepPhase.NONE,
    val sleepProgress: Float = 0f,
    val sleepEyelidAlpha: Float = 0f,
    val sleepHintTimer: Float = 0f,
    val walkPhase: WalkPhase = WalkPhase.INSIDE_CAB,
    val walkProgress: Float = 0f,
    val doorOpenAngleDeg: Float = 0f,
    val walkerOffsetLeft: Float = 2.45f,
    val walkerOffsetForward: Float = 0.70f,
    val walkerYawDeg: Float = -115f,
    val walkHintTimer: Float = 0f,
    val inspectionReport: String = "",
    val headlightsOn: Boolean = false,
    val headlightMode: HeadlightMode = HeadlightMode.OFF,
    val fogLightsOn: Boolean = false,
    val beaconLightsOn: Boolean = false,
    val cabDomeLightOn: Boolean = false,
    val wipersOn: Boolean = false,
    val wiperMode: WiperMode = WiperMode.OFF,
    val wiperAngleNorm: Float = 0f,
    val blinkerState: BlinkerState = BlinkerState.OFF,
    val blinkerLit: Boolean = false,
    val hornActive: Boolean = false,
    val worldX: Float = 0f,
    val worldY: Float = 0f,
    val worldZ: Float = 0f,
    val truckHeadingRad: Float = 0f,
    val trailerHeadingRad: Float = 0f,
    val pitchRad: Float = 0f,
    val trailerPitchRad: Float = 0f,
    val rollRad: Float = 0f,
    val trailerRollRad: Float = 0f,
    val lateralOffset: Float = 3.2f,
    val isOffRoad: Boolean = false,
    val roadSlopeRad: Float = 0f,
    val aheadGradePercent: Int = 0,
    val aheadCurveStrength: Float = 0f,
    val weatherMode: WeatherMode = WeatherMode.AUTO_DYNAMIC,
    val rainIntensity: Float = 0f,
    val fogDensity: Float = 0.0018f,
    val timeOfDay: Float = 0.28f,
    val deliveryCompleted: Boolean = false,
    val collisionBumpTimer: Float = 0f,
    val odometerMeters: Float = 0f,
    val fuelHoseState: FuelHoseState = FuelHoseState.HOLSTERED,
    val nearFuelPump: Boolean = false,
    val nearFuelTank: Boolean = false,
    val refuelCostMxn: Int = 0,
    val hasPumpAnchor: Boolean = false,
    val pumpAnchorX: Float = 0f,
    val pumpAnchorY: Float = 0f,
    val pumpAnchorZ: Float = 0f,
    val cargoJobPhase: CargoJobPhase = CargoJobPhase.READY_TO_LOAD,
    val cargoActionProgress: Float = 0f,
    val hasCompanyBay: Boolean = false,
    val companyBayX: Float = 0f,
    val companyBayY: Float = 0f,
    val companyBayZ: Float = 0f,
    val companyBayHeadingRad: Float = 0f,
    val distanceToBayMeters: Float = 0f,
    val suspensionOffsetY: Float = 0f,
    val trailerSuspensionOffsetY: Float = 0f,
    val exhaustSmokeIntensity: Float = 0.22f,
    val exhaustSmokeBlackness: Float = 0.08f,
    val shiftHandActiveTimer: Float = 0f,
    val policeNearby: Boolean = false,
    val policeStopActive: Boolean = false,
    val policeStopReason: String = "",
    val policeFineMxn: Int = 0,
    val policeSpeedLimitKmh: Int = 90
) {
    val progressFraction: Float
        get() = (distanceMeters / totalRouteMeters.coerceAtLeast(1f)).coerceIn(0f, 1f)
}

interface TruckAudioCallbacks {
    fun onAirBrakeExhaust(intensity: Float)
    fun onGovernorSneeze()
    fun onParkingBrakeToggle(engaged: Boolean)
    fun onGearShift()
    fun onGearGrind()
    fun onBlinkerTick(onPhase: Boolean)
    fun onTurboBlowOff(intensity: Float)
    fun onCollisionImpact(intensity: Float)
    fun onAiHorn(vehicleType: TrafficVehicleType, distanceMeters: Float)
    fun onRefuelComplete()
    fun onEngineCrank()
    fun onEngineStop()
    fun onDoorOpenClose(opening: Boolean)
    fun onFootstep()
    fun onRefuelFlow(active: Boolean)
    fun onCargoAction() {}
    fun onRoadBump(intensity: Float) {}
    fun onPoliceSiren(active: Boolean) {}
}

class TruckPhysicsEngine(
    private val truckSpec: AmericanTruckSpec,
    private val trailerType: TrailerType,
    private val roadWorld: MexicoRoadWorld
) {
    private var state = TruckSimulationState(
        totalRouteMeters = roadWorld.totalLength,
        maxGears = truckSpec.gearCount,
        weatherMode = roadWorld.route.defaultWeather
    )

    private var prevBrakePressed = false
    private var prevTurboPsi = 0f
    private var shiftCooldown = 0f
    private var blinkerTimer = 0f
    private var wiperPhase = 0f
    private var weatherClock = 0f
    private var governorArmed = true
    private var sleepPhaseTimer = 0f
    private var sleepTimeOffset = 0f
    private var walkPhaseTimer = 0f
    private var crankTimer = 0f
    private var footstepAccum = 0f
    private var refuelHoldActive = false
    private var refuelLitersSession = 0f
    private val carSampleScratch = MutableRoadSample()
    private val frontAxleScratch = MutableRoadSample()
    private val rearAxleScratch = MutableRoadSample()
    private var suspY = 0f
    private var suspVelY = 0f
    private var trailerSuspY = 0f
    private var trailerSuspVelY = 0f
    private var smoothGroundY = 0f
    private var smoothRearGroundY = 0f
    private var lastBumpS = -999f
    private var shiftHandTimer = 0f
    private var policeStopCooldown = 0f
    private var lastPoliceSirenActive = false
    private var exhaustBlackness = 0.08f
    private var exhaustIntensity = 0.22f

    init {
        // Spawn directly inside the 1:1 origin company warehouse yard (lat=+21.5m), never blocking highway traffic!
        val baySample = roadWorld.sampleAtDistance(28f)
        val brx = -cos(baySample.headingRad)
        val brz = sin(baySample.headingRad)
        val bayX = baySample.x + brx * 21.5f
        val bayY = baySample.y + 0.04f
        val bayZ = baySample.z + brz * 21.5f
        smoothGroundY = bayY
        smoothRearGroundY = bayY
        state = state.copy(
            distanceMeters = 28f,
            worldX = bayX,
            worldY = bayY,
            worldZ = bayZ,
            lateralOffset = 21.5f,
            parkingBrakeEngaged = true,
            truckHeadingRad = baySample.headingRad,
            trailerHeadingRad = baySample.headingRad,
            pitchRad = -baySample.slopeRad,
            trailerPitchRad = -baySample.slopeRad,
            roadSlopeRad = baySample.slopeRad,
            cargoJobPhase = CargoJobPhase.READY_TO_LOAD,
            hasCompanyBay = true,
            companyBayX = bayX,
            companyBayY = baySample.y + 0.06f,
            companyBayZ = bayZ,
            companyBayHeadingRad = baySample.headingRad,
            distanceToBayMeters = 0f,
            inspectionReport = "En patio de ${roadWorld.route.originCompany} • Carga y sal a la carretera"
        )
    }

    fun currentState(): TruckSimulationState = state

    fun restoreFromSave(saved: SavedTripProgress) {
        val sample = roadWorld.sampleAtDistance(saved.distanceMeters.coerceIn(16f, roadWorld.totalLength - 80f))
        val clampedLat = saved.lateralOffset.coerceIn(-80f, 80f)
        val rx = -cos(sample.headingRad)
        val rz = sin(sample.headingRad)
        val worldX = sample.x + rx * clampedLat
        val worldZ = sample.z + rz * clampedLat
        val onPadRestore = roadWorld.isInsideGasStationPad(sample.s, clampedLat) ||
            roadWorld.isInsideCompanyYardPad(sample.s, clampedLat)
        val offRoadBlend = if (onPadRestore) 0f else ((abs(clampedLat) - 9.5f) / 14f).coerceIn(0f, 1f)
        val groundY = sample.y - offRoadBlend * 1.45f + 0.04f
        smoothGroundY = groundY
        smoothRearGroundY = groundY
        suspY = 0f
        suspVelY = 0f
        trailerSuspY = 0f
        trailerSuspVelY = 0f
        state = state.copy(
            distanceMeters = sample.s,
            worldX = worldX,
            worldY = groundY,
            worldZ = worldZ,
            truckHeadingRad = saved.truckHeadingRad,
            trailerHeadingRad = saved.trailerHeadingRad,
            pitchRad = -sample.slopeRad,
            trailerPitchRad = -sample.slopeRad,
            roadSlopeRad = sample.slopeRad,
            lateralOffset = clampedLat,
            fuelPercent = saved.fuelPercent.coerceIn(5f, 100f),
            fatiguePercent = saved.fatiguePercent.coerceIn(0f, 100f),
            damagePercent = saved.damagePercent.coerceIn(0f, 100f),
            engineTempC = saved.engineTempC.coerceIn(34f, 108f),
            primaryAirPsi = saved.primaryAirPsi.coerceIn(60f, 126f),
            secondaryAirPsi = saved.secondaryAirPsi.coerceIn(60f, 126f),
            timeOfDay = saved.timeOfDay.coerceIn(0f, 0.999f),
            weatherMode = saved.weatherMode,
            gear = saved.gear.coerceIn(-1, truckSpec.gearCount),
            odometerMeters = saved.odometerMeters.coerceAtLeast(0f),
            cargoJobPhase = if (sample.s > 90f) CargoJobPhase.IN_TRANSIT else CargoJobPhase.TO_LOAD,
            parkingBrakeEngaged = true,
            speedMs = 0f,
            speedKmh = 0f
        )
        // Re-seed traffic safely around the resumed truck position
        val traffic = roadWorld.traffic
        for (i in traffic.indices) {
            val car = traffic[i]
            val offset = if (i % 2 == 0) 90f + i * 58f else -80f - i * 48f
            car.s = (sample.s + offset).coerceIn(25f, roadWorld.totalLength - 25f)
            car.laneOffset = if (car.isOncoming) -3.4f else 3.4f
            car.targetLaneOffset = car.laneOffset
            car.hasCrashed = false
            car.overtakeTimer = 0f
            car.speedMs = car.desiredSpeedMs
            roadWorld.sampleInto(car.s, carSampleScratch)
            car.headingRad = if (car.isOncoming) normalizeAngle(carSampleScratch.headingRad + PI.toFloat()) else carSampleScratch.headingRad
        }
    }

    fun exportTripProgress(): SavedTripProgress = SavedTripProgress(
        routeId = roadWorld.route.id,
        distanceMeters = state.distanceMeters,
        worldX = state.worldX,
        worldY = state.worldY,
        worldZ = state.worldZ,
        truckHeadingRad = state.truckHeadingRad,
        trailerHeadingRad = state.trailerHeadingRad,
        lateralOffset = state.lateralOffset,
        fuelPercent = state.fuelPercent,
        fatiguePercent = state.fatiguePercent,
        damagePercent = state.damagePercent,
        engineTempC = state.engineTempC,
        primaryAirPsi = state.primaryAirPsi,
        secondaryAirPsi = state.secondaryAirPsi,
        timeOfDay = state.timeOfDay,
        weatherMode = state.weatherMode,
        gear = state.gear,
        odometerMeters = state.odometerMeters,
        savedAtEpochMs = System.currentTimeMillis()
    )

    fun setWeatherMode(mode: WeatherMode) {
        state = state.copy(weatherMode = mode)
    }

    fun cycleHeadlightMode() {
        val modes = HeadlightMode.entries
        val next = modes[(state.headlightMode.ordinal + 1) % modes.size]
        state = state.copy(
            headlightMode = next,
            headlightsOn = next == HeadlightMode.LOW || next == HeadlightMode.HIGH
        )
    }

    fun toggleHeadlights() {
        cycleHeadlightMode()
    }

    fun toggleFogLights() {
        state = state.copy(fogLightsOn = !state.fogLightsOn)
    }

    fun toggleBeaconLights() {
        state = state.copy(beaconLightsOn = !state.beaconLightsOn)
    }

    fun toggleCabDomeLight() {
        state = state.copy(cabDomeLightOn = !state.cabDomeLightOn)
    }

    fun cycleWiperMode() {
        val modes = WiperMode.entries
        val next = modes[(state.wiperMode.ordinal + 1) % modes.size]
        state = state.copy(
            wiperMode = next,
            wipersOn = next != WiperMode.OFF
        )
    }

    fun toggleWipers() {
        cycleWiperMode()
    }

    fun toggleHazards() {
        setBlinker(BlinkerState.HAZARDS)
    }

    fun performCargoAction(callbacks: TruckAudioCallbacks?): Boolean {
        return when (state.cargoJobPhase) {
            CargoJobPhase.READY_TO_LOAD -> {
                callbacks?.onCargoAction()
                state = state.copy(
                    cargoJobPhase = CargoJobPhase.IN_TRANSIT,
                    cargoActionProgress = 1f,
                    inspectionReport = "Carga asegurada en ${roadWorld.route.originCompany} • Rumbo a ${roadWorld.route.destinationCity}",
                    walkHintTimer = 3.0f
                )
                true
            }
            CargoJobPhase.READY_TO_UNLOAD -> {
                callbacks?.onCargoAction()
                state = state.copy(
                    cargoJobPhase = CargoJobPhase.COMPLETED,
                    cargoActionProgress = 1f,
                    deliveryCompleted = true,
                    parkingBrakeEngaged = true,
                    inspectionReport = "Descarga completada en ${roadWorld.route.destinationCompany}"
                )
                true
            }
            else -> false
        }
    }

    fun cycleJakeBrake() {
        state = state.copy(jakeBrakeStage = (state.jakeBrakeStage + 1) % 3)
    }

    fun toggleParkingBrake(callbacks: TruckAudioCallbacks?) {
        val next = !state.parkingBrakeEngaged
        if (!next && state.primaryAirPsi < 32f) return
        state = state.copy(parkingBrakeEngaged = next, springBrakeLocked = false)
        callbacks?.onParkingBrakeToggle(next)
    }

    fun toggleEngineIgnition(callbacks: TruckAudioCallbacks?) {
        if (state.sleepPhase != SleepPhase.NONE) return
        if (state.engineRunning || crankTimer > 0f) {
            crankTimer = 0f
            state = state.copy(engineRunning = false, engineCranking = false, turboBoostPsi = 0f)
            callbacks?.onEngineStop()
        } else {
            if (state.fuelPercent <= 0.1f) {
                state = state.copy(walkHintTimer = 2.2f, inspectionReport = "¡Sin diésel! Para en gasolinera")
                return
            }
            crankTimer = 1.05f
            state = state.copy(engineCranking = true)
            callbacks?.onEngineCrank()
        }
    }

    fun setBlinker(target: BlinkerState) {
        val next = if (state.blinkerState == target) BlinkerState.OFF else target
        state = state.copy(blinkerState = next)
    }

    fun startSleepSequence(): Boolean {
        if (state.sleepPhase != SleepPhase.NONE || state.walkPhase != WalkPhase.INSIDE_CAB) return false
        if (state.speedKmh > 4f) {
            state = state.copy(sleepHintTimer = 2.2f)
            return false
        }
        sleepPhaseTimer = 0f
        state = state.copy(
            sleepPhase = SleepPhase.STANDING_UP,
            sleepProgress = 0f,
            sleepEyelidAlpha = 0f,
            parkingBrakeEngaged = true,
            sleepHintTimer = 0f
        )
        return true
    }

    fun startExitTruck(callbacks: TruckAudioCallbacks?): Boolean {
        if (state.sleepPhase != SleepPhase.NONE || state.walkPhase != WalkPhase.INSIDE_CAB) return false
        if (state.speedKmh > 4f) {
            state = state.copy(walkHintTimer = 2.2f, inspectionReport = "¡Detén el tráiler antes de bajar!")
            return false
        }
        walkPhaseTimer = 0f
        state = state.copy(
            walkPhase = WalkPhase.OPENING_DOOR_EXIT,
            walkProgress = 0f,
            parkingBrakeEngaged = true,
            walkHintTimer = 0f,
            inspectionReport = "Abriendo puerta del conductor..."
        )
        callbacks?.onDoorOpenClose(opening = true)
        return true
    }

    fun startEnterTruck(callbacks: TruckAudioCallbacks?): Boolean {
        if (state.walkPhase != WalkPhase.WALKING_INSPECT) return false
        walkPhaseTimer = 0f
        refuelHoldActive = false
        callbacks?.onRefuelFlow(false)
        state = state.copy(
            walkPhase = WalkPhase.OPENING_DOOR_ENTER,
            walkProgress = 0f,
            doorOpenAngleDeg = 0f,
            fuelHoseState = FuelHoseState.HOLSTERED,
            inspectionReport = "Abriendo puerta para subir..."
        )
        callbacks?.onDoorOpenClose(opening = true)
        return true
    }

    fun grabFuelHose(callbacks: TruckAudioCallbacks?): Boolean {
        if (state.walkPhase != WalkPhase.WALKING_INSPECT || !state.nearFuelPump) return false
        refuelHoldActive = false
        refuelLitersSession = 0f
        state = state.copy(
            fuelHoseState = FuelHoseState.HOLDING_NOZZLE,
            refuelCostMxn = 0,
            inspectionReport = "Manguera lista • Camina al tanque del tráiler"
        )
        callbacks?.onGearShift()
        return true
    }

    fun hangFuelHose(callbacks: TruckAudioCallbacks?): Boolean {
        if (state.fuelHoseState == FuelHoseState.HOLSTERED) return false
        refuelHoldActive = false
        callbacks?.onRefuelFlow(false)
        state = state.copy(
            fuelHoseState = FuelHoseState.HOLSTERED,
            inspectionReport = "Manguera colgada en la bomba"
        )
        callbacks?.onGearShift()
        return true
    }

    fun setRefuelingHeld(held: Boolean) {
        refuelHoldActive = held
    }

    fun jumpToInspectZone(offsetLeft: Float, offsetForward: Float, yawDeg: Float, report: String) {
        if (state.walkPhase != WalkPhase.WALKING_INSPECT) return
        state = state.copy(
            walkerOffsetLeft = offsetLeft,
            walkerOffsetForward = offsetForward,
            walkerYawDeg = yawDeg,
            inspectionReport = report
        )
    }

    fun jumpToFuelPump(): Boolean {
        if (state.walkPhase != WalkPhase.WALKING_INSPECT || !state.hasPumpAnchor) return false
        val dx = state.pumpAnchorX - state.worldX
        val dz = state.pumpAnchorZ - state.worldZ
        val sinH = sin(state.truckHeadingRad)
        val cosH = cos(state.truckHeadingRad)
        // Project world delta onto truck axes (+Left = (cosH, -sinH), +Fwd = (sinH, cosH))
        val pumpLeft = dx * cosH - dz * sinH
        val pumpFwd = dx * sinH + dz * cosH
        // Stand slightly closer toward the road facing the pump island
        val standLeft = (pumpLeft - 1.6f).coerceIn(-19.5f, 19.5f)
        val standFwd = pumpFwd.coerceIn(-16.0f, 11.5f)
        state = state.copy(
            walkerOffsetLeft = standLeft,
            walkerOffsetForward = standFwd,
            walkerYawDeg = -85f,
            inspectionReport = "En la bomba de diésel • Agarra la manguera"
        )
        return true
    }

    fun inspectAndServiceTruck(callbacks: TruckAudioCallbacks?) {
        val status = buildString {
            append("Aire ${state.primaryAirPsi.roundToInt()} PSI • ")
            append("Temp ${state.engineTempC.roundToInt()}°C • ")
            append("Diésel ${state.fuelPercent.roundToInt()}% • ")
            append(if (state.damagePercent > 1f) "Daño reparado" else "Llantas y ejes OK")
        }
        state = state.copy(
            damagePercent = 0f,
            primaryAirPsi = max(state.primaryAirPsi, 112f),
            secondaryAirPsi = max(state.secondaryAirPsi, 112f),
            inspectionReport = status
        )
        callbacks?.onRefuelComplete()
    }

    fun refuelDiesel(callbacks: TruckAudioCallbacks?) {
        state = state.copy(fuelPercent = 100f)
        callbacks?.onRefuelComplete()
    }

    fun repairTruck(callbacks: TruckAudioCallbacks?) {
        state = state.copy(damagePercent = 0f, engineTempC = 80f)
        callbacks?.onRefuelComplete()
    }

    private fun canShift(mode: TransmissionMode, clutchInput: Float, targetGear: Int): Boolean {
        if (mode != TransmissionMode.MANUAL_CLUTCH) return true
        if (targetGear == 0) return true
        return clutchInput >= 0.30f
    }

    fun shiftUp(mode: TransmissionMode, clutchInput: Float, callbacks: TruckAudioCallbacks?) {
        val next = (state.gear + 1).coerceAtMost(truckSpec.gearCount)
        if (next != state.gear) {
            if (!canShift(mode, clutchInput, next)) {
                state = state.copy(clutchWarningTimer = 1.6f)
                callbacks?.onGearGrind()
                return
            }
            state = state.copy(gear = next, clutchWarningTimer = 0f)
            shiftHandTimer = 0.72f
            callbacks?.onGearShift()
        }
    }

    fun shiftDown(mode: TransmissionMode, clutchInput: Float, callbacks: TruckAudioCallbacks?) {
        val next = (state.gear - 1).coerceAtLeast(-1)
        if (next != state.gear) {
            if (!canShift(mode, clutchInput, next)) {
                state = state.copy(clutchWarningTimer = 1.6f)
                callbacks?.onGearGrind()
                return
            }
            state = state.copy(gear = next, clutchWarningTimer = 0f)
            shiftHandTimer = 0.72f
            callbacks?.onGearShift()
        }
    }

    fun setGearDirect(gear: Int, mode: TransmissionMode, clutchInput: Float, callbacks: TruckAudioCallbacks?) {
        val clamped = gear.coerceIn(-1, truckSpec.gearCount)
        if (clamped != state.gear) {
            if (!canShift(mode, clutchInput, clamped)) {
                state = state.copy(clutchWarningTimer = 1.6f)
                callbacks?.onGearGrind()
                return
            }
            state = state.copy(gear = clamped, clutchWarningTimer = 0f)
            shiftHandTimer = 0.72f
            callbacks?.onGearShift()
        }
    }

    fun payPoliceFineAndContinue(callbacks: TruckAudioCallbacks?): Int {
        val fine = state.policeFineMxn
        policeStopCooldown = 38f
        lastPoliceSirenActive = false
        callbacks?.onPoliceSiren(false)
        state = state.copy(
            policeStopActive = false,
            policeStopReason = "",
            policeFineMxn = 0,
            parkingBrakeEngaged = false,
            walkHintTimer = 2.6f,
            inspectionReport = "Patrulla liberó el paso • Respeta el límite de velocidad"
        )
        return fine
    }

    fun step(
        dtRaw: Float,
        steerTargetNorm: Float,
        throttleInput: Float,
        brakeInput: Float,
        clutchInput: Float,
        hornActive: Boolean,
        walkForwardInput: Float,
        walkStrafeLeftInput: Float,
        walkerCameraYawDeg: Float,
        controls: ControlSettings,
        dynamicWeatherEnabled: Boolean,
        callbacks: TruckAudioCallbacks?
    ): TruckSimulationState {
        val dt = dtRaw.coerceIn(0.001f, 0.05f)
        if (state.deliveryCompleted) return state

        val s = state
        if (s.sleepPhase != SleepPhase.NONE) {
            return advanceSleepSequence(dt, callbacks)
        }

        // Handle starter cranking transition
        var engineRunningNow = s.engineRunning
        var engineCrankingNow = false
        if (crankTimer > 0f) {
            crankTimer = (crankTimer - dt).coerceAtLeast(0f)
            if (crankTimer > 0f) {
                engineCrankingNow = true
            } else {
                engineRunningNow = true
                engineCrankingNow = false
            }
        }

        // Advance door exit/enter or ground walk-around inspection
        if (s.walkPhase != WalkPhase.INSIDE_CAB) {
            return advanceWalkAndInspect(
                dt = dt,
                walkForwardInput = walkForwardInput,
                walkStrafeLeftInput = walkStrafeLeftInput,
                walkerCameraYawDeg = walkerCameraYawDeg,
                engineRunningNow = engineRunningNow,
                engineCrankingNow = engineCrankingNow,
                callbacks = callbacks
            )
        }

        val (nearSample, currentLat) = roadWorld.findNearestOnSpline(s.worldX, s.worldZ)
        val effClutch = if (controls.transmissionMode == TransmissionMode.MANUAL_CLUTCH) {
            clutchInput.coerceIn(0f, 1f)
        } else 0f
        val clutchEngagement = (1f - effClutch).coerceIn(0f, 1f)

        // 1. Automatic continuous Day / Afternoon / Night cycle & dynamic weather (ALL lights/wipers stay strictly manual!)
        weatherClock += dt
        val (rain, fog, baseTod) = computeWeather(s.weatherMode, dynamicWeatherEnabled, s.progressFraction, weatherClock)
        val tod = (baseTod + sleepTimeOffset) % 1.0f
        val manualHeadlightsOn = s.headlightMode == HeadlightMode.LOW || s.headlightMode == HeadlightMode.HIGH

        // 2. Smooth steering with independent turn-in & return-to-center sensitivity
        val speedFactor = (1f - (abs(s.speedMs) / 40f) * 0.35f).coerceIn(0.55f, 1.0f)
        val returningToCenter = abs(steerTargetNorm) < 0.04f && abs(s.steeringAngleNorm) > 0.01f
        val steerRate = if (returningToCenter) {
            3.2f * controls.steeringReturnSpeed.coerceIn(0.4f, 2.2f)
        } else {
            3.4f * controls.steeringSensitivity.coerceIn(0.4f, 2.2f)
        }
        val newSteer = moveToward(s.steeringAngleNorm, steerTargetNorm.coerceIn(-1f, 1f) * speedFactor, steerRate * dt)

        // Apply pedal sensitivity curve to throttle & brake
        val pedalSens = controls.pedalSensitivity.coerceIn(0.5f, 1.8f)
        val scaledThrottleInput = if (s.policeStopActive) 0f else (throttleInput.coerceIn(0f, 1f).pow(1f / pedalSens)).coerceIn(0f, 1f)
        val scaledBrakeInput = if (s.policeStopActive) 0.72f else (brakeInput.coerceIn(0f, 1f).pow(1f / pedalSens)).coerceIn(0f, 1f)

        // 3. Dual Air Brake Tanks (0..126 PSI)
        var airPrimary = s.primaryAirPsi
        var airSecondary = s.secondaryAirPsi
        val brakingNow = scaledBrakeInput > 0.06f

        if (brakingNow && !prevBrakePressed) {
            airPrimary = (airPrimary - 1.4f).coerceAtLeast(0f)
            airSecondary = (airSecondary - 1.1f).coerceAtLeast(0f)
            if (airPrimary > 12f) {
                callbacks?.onAirBrakeExhaust(0.38f * brakeInput.coerceIn(0.45f, 1.0f))
            }
        }
        if (brakingNow) {
            val bleed = (1.55f * brakeInput) * dt
            airPrimary = (airPrimary - bleed).coerceAtLeast(0f)
            airSecondary = (airSecondary - bleed * 0.85f).coerceAtLeast(0f)
        }
        if (!brakingNow && prevBrakePressed) {
            callbacks?.onAirBrakeExhaust(0.95f)
        }
        prevBrakePressed = brakingNow

        // Air compressor charges only while engine is running!
        if (engineRunningNow && s.rpm > 620f && airPrimary < 126f) {
            val chargeRate = 2.8f + ((s.rpm - 620f) / 1500f) * 5.2f
            airPrimary = (airPrimary + chargeRate * dt).coerceAtMost(126f)
            airSecondary = (airSecondary + chargeRate * 0.95f * dt).coerceAtMost(126f)
        }
        if (airPrimary >= 125.5f && governorArmed) {
            governorArmed = false
            callbacks?.onGovernorSneeze()
        } else if (airPrimary < 110f) {
            governorArmed = true
        }

        val lowAir = airPrimary < 60f || airSecondary < 60f
        var parkingEngaged = s.parkingBrakeEngaged
        var springLocked = s.springBrakeLocked
        if (airPrimary < 30f && !parkingEngaged) {
            parkingEngaged = true
            springLocked = true
            callbacks?.onParkingBrakeToggle(true)
        }

        // 4. Drivetrain, ignition state & transmission
        val totalMassKg = truckSpec.chassisMassKg + trailerType.cargoMassKg
        val maxPowerWatts = truckSpec.horsePower * 745.7f
        val maxTorqueNm = truckSpec.torqueLbFt * 1.3558f

        var gear = s.gear
        val speedMs = s.speedMs
        val absSpeed = abs(speedMs)
        val effThrottle = if (engineRunningNow && s.fuelPercent > 0.05f) scaledThrottleInput else 0f

        shiftHandTimer = (shiftHandTimer - dt).coerceAtLeast(0f)
        if (engineRunningNow && controls.transmissionMode == TransmissionMode.AUTOMATIC && gear >= 1) {
            shiftCooldown = (shiftCooldown - dt).coerceAtLeast(0f)
            if (shiftCooldown <= 0f) {
                val estRpm = computeWheelRpm(absSpeed, gear, truckSpec.gearCount)
                if (estRpm > 1780f && gear < truckSpec.gearCount && effThrottle > 0.1f) {
                    gear += 1
                    shiftCooldown = 0.42f
                    shiftHandTimer = 0.68f
                    callbacks?.onGearShift()
                } else if (estRpm < 1020f && gear > 1) {
                    gear -= 1
                    shiftCooldown = 0.35f
                    shiftHandTimer = 0.68f
                    callbacks?.onGearShift()
                }
            }
        }

        val wheelRpm = computeWheelRpm(absSpeed, abs(gear).coerceAtLeast(1), truckSpec.gearCount)
        val freeRevRpm = 680f + effThrottle * 1480f
        val targetRpm = when {
            engineCrankingNow -> 230f
            !engineRunningNow -> if (gear != 0 && clutchEngagement > 0.5f) (wheelRpm * 0.4f).coerceAtLeast(0f) else 0f
            gear == 0 -> freeRevRpm
            effClutch > 0.35f -> freeRevRpm * effClutch + max(680f, wheelRpm) * (1f - effClutch)
            absSpeed < 1.2f && effThrottle > 0.05f -> 960f + effThrottle * 650f
            else -> max(680f, wheelRpm)
        }.coerceIn(0f, 2200f)
        val rpmLerpSpeed = if (engineRunningNow) 8.5f else 4.2f
        val rpm = s.rpm + (targetRpm - s.rpm) * min(1f, dt * rpmLerpSpeed)

        val gearRatio = gearRatioFor(gear, truckSpec.gearCount)
        val finalDrive = 3.55f
        val wheelRadius = 0.52f
        val torqueFactor = (1f - abs(rpm - 1450f) / 1500f).coerceIn(0.45f, 1.0f)
        val engineTorque = if (engineRunningNow) maxTorqueNm * torqueFactor * effThrottle * clutchEngagement else 0f
        val driveForce = if (!engineRunningNow || gear == 0 || parkingEngaged || clutchEngagement < 0.05f) {
            0f
        } else {
            val rawForce = (engineTorque * gearRatio * finalDrive * 0.90f) / wheelRadius
            val powerCap = if (absSpeed > 2f) (maxPowerWatts * effThrottle * clutchEngagement) / absSpeed else rawForce
            val capped = min(abs(rawForce), abs(powerCap).coerceAtLeast(12000f))
            if (gear < 0) -capped else capped
        }

        val headingAlign = cos(s.truckHeadingRad - nearSample.headingRad)
        val effectiveSlope = nearSample.slopeRad * headingAlign
        val gravityForce = -totalMassKg * 9.81f * sin(effectiveSlope)

        val curOnPad = roadWorld.isInsideGasStationPad(nearSample.s, currentLat) ||
            roadWorld.isInsideCompanyYardPad(nearSample.s, currentLat)
        val offRoad = !curOnPad && abs(currentLat) > 7.6f
        val rollCoeff = if (offRoad) 0.032f else 0.0075f
        val rollingResist = totalMassKg * 9.81f * rollCoeff * (if (speedMs >= 0f) 1f else -1f)
        val aeroDrag = 0.5f * 1.225f * 6.8f * 0.65f * speedMs * absSpeed

        val airEffectiveness = (airPrimary / 95f).coerceIn(0.15f, 1.0f)
        val tractionMult = (1.0f - rain * 0.22f) * (if (offRoad) 0.85f else 1.0f)
        val serviceBrakeForceMag = if (brakingNow) {
            215000f * scaledBrakeInput * airEffectiveness * tractionMult
        } else 0f
        val parkingBrakeForceMag = if (parkingEngaged) 175000f * tractionMult else 0f

        val jakeActive = engineRunningNow && s.jakeBrakeStage > 0 && effThrottle < 0.05f && speedMs > 3.5f && gear >= 1 && clutchEngagement > 0.5f
        val jakeForceMag = if (jakeActive) {
            val stageMult = if (s.jakeBrakeStage == 1) 0.55f else 1.0f
            val rpmScale = ((rpm - 800f) / 1200f).coerceIn(0.2f, 1.15f)
            68000f * stageMult * rpmScale
        } else 0f

        val brakingTotalMag = serviceBrakeForceMag + parkingBrakeForceMag + jakeForceMag
        val netPropulsion = driveForce + gravityForce - (if (absSpeed > 0.1f) rollingResist + aeroDrag else 0f)

        var nextSpeedMs = speedMs + (netPropulsion / totalMassKg) * dt
        if (brakingTotalMag > 0f) {
            val decel = (brakingTotalMag / totalMassKg) * dt
            nextSpeedMs = if (abs(nextSpeedMs) <= decel) 0f
            else nextSpeedMs - decel * (if (nextSpeedMs > 0f) 1f else -1f)
        } else if (abs(nextSpeedMs) < 0.15f && effThrottle < 0.02f && abs(effectiveSlope) < 0.015f) {
            nextSpeedMs = 0f
        }

        val maxMs = truckSpec.maxSpeedKmh / 3.6f
        nextSpeedMs = nextSpeedMs.coerceIn(-9f, maxMs)

        // 5. TRUE FREE-ROAM 3D VEHICLE KINEMATICS
        val steerAngleRad = newSteer * 0.52f
        val wheelbase = 6.2f
        val yawDelta = -(nextSpeedMs / wheelbase) * sin(steerAngleRad) * dt
        val nextHeading = normalizeAngle(s.truckHeadingRad + yawDelta)

        var nextX = s.worldX + sin(nextHeading) * nextSpeedMs * dt
        var nextZ = s.worldZ + cos(nextHeading) * nextSpeedMs * dt

        val (updatedSample, updatedLat) = roadWorld.findNearestOnSpline(nextX, nextZ)
        val clampedLat = updatedLat.coerceIn(-85f, 85f)
        if (abs(updatedLat) > 85f) {
            val rx = -cos(updatedSample.headingRad)
            val rz = sin(updatedSample.headingRad)
            nextX = updatedSample.x + rx * clampedLat
            nextZ = updatedSample.z + rz * clampedLat
        }

        val onPad = roadWorld.isInsideGasStationPad(updatedSample.s, clampedLat) ||
            roadWorld.isInsideCompanyYardPad(updatedSample.s, clampedLat)
        val offRoadBlend = if (onPad) 0f else ((abs(clampedLat) - 9.5f) / 14f).coerceIn(0f, 1f)
        val rawGroundY = updatedSample.y - offRoadBlend * 1.45f + 0.04f
        // Smooth vertical ground tracking removes micro stair-steps/jumps on hills and slopes!
        smoothGroundY += (rawGroundY - smoothGroundY) * min(1f, dt * 11.5f)

        val trailerWheelbase = 11.5f
        val headingDiff = normalizeAngle(nextHeading - s.trailerHeadingRad)
        val trailerHeading = normalizeAngle(
            s.trailerHeadingRad + (nextSpeedMs / trailerWheelbase) * sin(headingDiff) * dt * 2.1f
        )

        // Exact road-hugging trailer pitch from kingpin height to rear tandem wheel road contact!
        val hitchX = nextX - sin(nextHeading) * 2.5f
        val hitchZ = nextZ - cos(nextHeading) * 2.5f
        val rearTandemX = hitchX - sin(trailerHeading) * 9.7f
        val rearTandemZ = hitchZ - cos(trailerHeading) * 9.7f
        val (rearSample, rearLat) = roadWorld.findNearestOnSpline(rearTandemX, rearTandemZ)
        val rearOnPad = roadWorld.isInsideGasStationPad(rearSample.s, rearLat) ||
            roadWorld.isInsideCompanyYardPad(rearSample.s, rearLat)
        val rearOffBlend = if (rearOnPad) 0f else ((abs(rearLat) - 9.5f) / 14f).coerceIn(0f, 1f)
        val rawRearGroundY = rearSample.y - rearOffBlend * 1.45f + 0.04f
        smoothRearGroundY += (rawRearGroundY - smoothRearGroundY) * min(1f, dt * 11.5f)

        // Road imperfections (potholes, spilled sand, patches) -> damped vertical suspension jolt + thud sound
        val absNowMs = abs(nextSpeedMs)
        var bumpImpulse = 0f
        if (!onPad && absNowMs > 2.2f && abs(updatedSample.s - lastBumpS) > 4.5f) {
            for (k in roadWorld.roadImperfections.indices) {
                val imp = roadWorld.roadImperfections[k]
                if (abs(imp.s - updatedSample.s) < imp.radius + 1.4f && abs(imp.laneOffset - clampedLat) < imp.radius + 1.3f) {
                    bumpImpulse = when (imp.kind) {
                        RoadImperfectionKind.POTHOLE -> 0.85f * (absNowMs / 24f).coerceIn(0.3f, 1.0f)
                        RoadImperfectionKind.SAND_SPILL -> 0.30f * (absNowMs / 24f).coerceIn(0.25f, 0.8f)
                        RoadImperfectionKind.ASPHALT_PATCH -> 0.22f
                        RoadImperfectionKind.OIL_STREAK -> 0f
                    }
                    if (bumpImpulse > 0.1f) {
                        lastBumpS = updatedSample.s
                        suspVelY -= bumpImpulse * 1.05f
                        trailerSuspVelY -= bumpImpulse * 0.65f
                        if (imp.kind == RoadImperfectionKind.POTHOLE) {
                            callbacks?.onRoadBump(bumpImpulse)
                        }
                    }
                    break
                }
            }
        }
        // Spring-damper suspension integration for tractor and trailer
        val roadRough = if (offRoad) sin(updatedSample.s * 2.1f) * 0.032f else 0f
        val suspK = 36f
        val suspDamp = 8.4f
        suspVelY += (-(suspY - roadRough) * suspK - suspVelY * suspDamp) * dt
        suspY = (suspY + suspVelY * dt).coerceIn(-0.14f, 0.14f)
        trailerSuspVelY += (-(trailerSuspY - roadRough * 0.6f) * 28f - trailerSuspVelY * 7.2f) * dt
        trailerSuspY = (trailerSuspY + trailerSuspVelY * dt).coerceIn(-0.14f, 0.14f)
        val groundY = smoothGroundY
        val rearGroundY = smoothRearGroundY

        // 6. ADVANCED TRAFFIC AI (ZERO SIDEWAYS SKATING: velocity-coupled steering + exact heading!)
        var bumpTimer = (s.collisionBumpTimer - dt).coerceAtLeast(0f)
        var damagePct = s.damagePercent
        val traffic = roadWorld.traffic

        // 6a. Pairwise AI-to-AI solid collision detection & mass-weighted physical separation
        for (i in traffic.indices) {
            val a = traffic[i]
            if (abs(a.s - updatedSample.s) > 360f) continue
            for (j in i + 1 until traffic.size) {
                val b = traffic[j]
                val minLen = (vehicleCollisionLength(a.type) + vehicleCollisionLength(b.type)) * 0.5f + 0.6f
                val ds = b.s - a.s
                val dLat = b.laneOffset - a.laneOffset
                if (abs(ds) < minLen && abs(dLat) < 2.35f) {
                    val mA = vehicleMassRatio(a.type)
                    val mB = vehicleMassRatio(b.type)
                    val invSum = 1f / (mA + mB)
                    val shareA = mB * invSum
                    val shareB = mA * invSum
                    val overlapS = minLen - abs(ds)
                    val pushSign = if (ds >= 0f) 1f else -1f
                    a.s = (a.s - pushSign * overlapS * shareA).coerceIn(20f, roadWorld.totalLength - 20f)
                    b.s = (b.s + pushSign * overlapS * shareB).coerceIn(20f, roadWorld.totalLength - 20f)

                    if (!a.hasCrashed || !b.hasCrashed) {
                        val relDist = abs(a.s - updatedSample.s)
                        a.hasCrashed = true
                        b.hasCrashed = true
                        a.crashPulloverTimer = 14f
                        b.crashPulloverTimer = 14f
                        val momSpeed = (a.speedMs * mA + b.speedMs * mB) * invSum
                        a.speedMs = (a.speedMs * 0.35f + momSpeed * 0.65f) * 0.55f
                        b.speedMs = (b.speedMs * 0.35f + momSpeed * 0.65f) * 0.55f
                        a.targetLaneOffset = if (a.isOncoming) -5.8f else 5.8f
                        b.targetLaneOffset = if (b.isOncoming) -5.8f else 5.8f
                        if (relDist < 120f) {
                            callbacks?.onCollisionImpact(0.60f)
                            callbacks?.onAiHorn(a.type, relDist)
                        }
                    } else {
                        val avg = (a.speedMs * mA + b.speedMs * mB) * invSum
                        a.speedMs = avg
                        b.speedMs = avg
                    }
                }
            }
        }

        var anyTrafficBlinker = false
        for (i in traffic.indices) {
            val car = traffic[i]
            if (car.honkCooldown > 0f) car.honkCooldown -= dt

            val prevLat = car.laneOffset
            roadWorld.sampleInto(car.s, carSampleScratch)

            if (car.hasCrashed) {
                car.crashPulloverTimer -= dt
                car.targetLaneOffset = if (car.isOncoming) -5.6f else 5.6f
                // Only steer laterally while rolling forward (never skate sideways when stopped!)
                val rollSpeed = abs(car.speedMs)
                val maxLat = min(2.2f, rollSpeed * 0.45f)
                car.laneOffset = moveToward(car.laneOffset, car.targetLaneOffset, maxLat * dt)
                val pullTargetSpeed = if (abs(car.laneOffset - car.targetLaneOffset) > 0.45f) {
                    if (car.isOncoming) -5.5f else 5.5f
                } else 0f
                car.speedMs = moveToward(car.speedMs, pullTargetSpeed, 6.5f * dt)
                car.s = (car.s + car.speedMs * dt).coerceIn(20f, roadWorld.totalLength - 20f)
                car.isBraking = true
                car.blinkerLeft = true
                car.blinkerRight = true
                anyTrafficBlinker = true

                val latVel = (car.laneOffset - prevLat) / dt
                if (abs(car.speedMs) > 0.7f) {
                    car.headingRad = normalizeAngle(carSampleScratch.headingRad + atan2(-latVel, car.speedMs))
                } else {
                    val parkedYaw = if (car.isOncoming) carSampleScratch.headingRad + PI.toFloat() else carSampleScratch.headingRad
                    car.headingRad = lerpAngle(car.headingRad, normalizeAngle(parkedYaw), min(1f, dt * 4f))
                }

                if (car.crashPulloverTimer <= 0f || abs(car.s - updatedSample.s) > 420f) {
                    car.hasCrashed = false
                    car.s = (updatedSample.s + 470f).coerceIn(20f, roadWorld.totalLength - 20f)
                    car.laneOffset = if (car.isOncoming) -3.4f else 3.4f
                    car.targetLaneOffset = car.laneOffset
                    car.speedMs = car.desiredSpeedMs
                    roadWorld.sampleInto(car.s, carSampleScratch)
                    car.headingRad = if (car.isOncoming) normalizeAngle(carSampleScratch.headingRad + PI.toFloat()) else carSampleScratch.headingRad
                }
                continue
            }

            val gradeFactor = when (car.type) {
                TrafficVehicleType.TRAILER_TRUCK -> (1f - sin(carSampleScratch.slopeRad) * 3.8f).coerceIn(0.45f, 1.15f)
                TrafficVehicleType.COACH_BUS -> (1f - sin(carSampleScratch.slopeRad) * 2.4f).coerceIn(0.65f, 1.12f)
                else -> (1f - sin(carSampleScratch.slopeRad) * 1.0f).coerceIn(0.85f, 1.10f)
            }
            // Realistic curve speed braking so traffic leans naturally through Sierra curves
            val curvFactor = (1f - abs(carSampleScratch.curvature) * 78f).coerceIn(0.56f, 1.0f)
            var targetSpeed = car.desiredSpeedMs * gradeFactor * curvFactor
            car.isBraking = false
            car.blinkerLeft = false
            car.blinkerRight = false

            if (!car.isOncoming) {
                car.gasStopCooldown = (car.gasStopCooldown - dt).coerceAtLeast(0f)

                // Gas station pull-in / fueling / merge-out AI state machine
                if (car.gasStopState == 0 && car.gasStopCooldown <= 0f && car.overtakeTimer <= 0f) {
                    val stations = roadWorld.gasStationDistances
                    for (k in stations.indices) {
                        val stS = stations[k]
                        val distAhead = stS - car.s
                        if (distAhead in 65f..170f) {
                            if (((i * 13 + (stS.toInt() / 100)) % 3) == 0) {
                                car.gasStopState = 1
                                car.gasStopStationS = stS
                                car.gasLaneOffset = when (car.type) {
                                    TrafficVehicleType.SEDAN, TrafficVehicleType.PICKUP -> 14.8f
                                    else -> if (i % 2 == 0) 22.6f else 31.0f
                                }
                            } else {
                                car.gasStopCooldown = 28f
                            }
                            break
                        }
                    }
                }

                if (car.gasStopState != 0) {
                    val distToPump = car.gasStopStationS - car.s
                    val playerRearS = updatedSample.s - 13.5f
                    when (car.gasStopState) {
                        1 -> {
                            // Entering 1:1 gas station apron and braking gently toward pump lane
                            car.blinkerRight = true
                            car.targetLaneOffset = car.gasLaneOffset
                            val stopApproach = (distToPump / 24f).coerceIn(0f, 1f)
                            targetSpeed = min(targetSpeed * 0.55f, 12.5f * stopApproach)
                            if (distToPump < 28f) car.isBraking = true
                            if (abs(distToPump) < 4.5f && abs(car.speedMs) < 1.2f) {
                                car.gasStopState = 2
                                car.gasStopTimer = 4.5f + (i % 4) * 1.2f
                                car.speedMs = 0f
                            } else if (distToPump < -22f) {
                                // Overshot station, merge back cleanly
                                car.gasStopState = 3
                            }
                        }
                        2 -> {
                            // Stopped fueling at the pump
                            car.gasStopTimer -= dt
                            targetSpeed = 0f
                            car.speedMs = 0f
                            car.isBraking = true
                            car.blinkerRight = false
                            car.blinkerLeft = false
                            car.targetLaneOffset = car.gasLaneOffset
                            if (car.gasStopTimer <= 0f) {
                                car.gasStopState = 3
                            }
                        }
                        3 -> {
                            // Signal left, verify highway right lane is clear before merging out
                            car.blinkerLeft = true
                            var laneClear = !(abs(clampedLat - 3.4f) < 3.1f &&
                                car.s in (playerRearS - 26f)..(updatedSample.s + 26f))
                            if (laneClear) {
                                for (j in traffic.indices) {
                                    if (i == j) continue
                                    val o = traffic[j]
                                    if (abs(o.laneOffset - 3.4f) < 2.6f && abs(o.s - car.s) < 26f) {
                                        laneClear = false
                                        break
                                    }
                                }
                            }
                            if (laneClear) {
                                car.targetLaneOffset = 3.4f
                                targetSpeed = max(targetSpeed * 0.72f, 8.5f)
                                if (abs(car.laneOffset - 3.4f) < 0.45f) {
                                    car.gasStopState = 0
                                    car.gasStopStationS = -1f
                                    car.gasStopCooldown = 55f
                                }
                            } else {
                                car.targetLaneOffset = car.gasLaneOffset
                                targetSpeed = 0f
                                car.isBraking = true
                            }
                        }
                    }
                } else {
                    var minGap = 999f
                    var aheadSpeed = targetSpeed

                    val playerRearS = updatedSample.s - 13.5f
                    val playerGap = playerRearS - (car.s + vehicleCollisionLength(car.type) * 0.5f)
                    if (playerGap in -2f..76f && abs(clampedLat - car.laneOffset) < 2.95f) {
                        minGap = max(0f, playerGap)
                        aheadSpeed = max(0f, nextSpeedMs)
                    }

                    for (j in traffic.indices) {
                        if (i == j) continue
                        val other = traffic[j]
                        if (other.gasStopState == 2) continue
                        val gap = (other.s - car.s) - (vehicleCollisionLength(other.type) + vehicleCollisionLength(car.type)) * 0.5f
                        if (gap in -1f..72f && abs(other.laneOffset - car.laneOffset) < 2.45f) {
                            if (gap < minGap) {
                                minGap = max(0f, gap)
                                aheadSpeed = max(0f, other.speedMs)
                            }
                        }
                    }

                    if (playerGap in 2f..28f && abs(clampedLat - car.laneOffset) < 2.8f &&
                        car.speedMs - nextSpeedMs > 4.2f && car.honkCooldown <= 0f
                    ) {
                        car.honkCooldown = 4.2f
                        val distToPlayer = abs(car.s - updatedSample.s)
                        if (distToPlayer < 110f) {
                            callbacks?.onAiHorn(car.type, distToPlayer)
                        }
                    }

                    if (car.overtakeTimer > 0f) {
                        // Check full player rig (front tractor AND rear trailer tail!) before passing or merging
                        var dangerOncoming = abs(clampedLat - (-2.6f)) < 2.9f &&
                            updatedSample.s > car.s - 16f && playerRearS < car.s + 54f
                        if (!dangerOncoming) {
                            for (j in traffic.indices) {
                                val o = traffic[j]
                                if (o.isOncoming && !o.hasCrashed && o.s > car.s - 14f && o.s < car.s + 165f) {
                                    dangerOncoming = true
                                    break
                                }
                            }
                        }
                        if (dangerOncoming) {
                            car.overtakeTimer = 0f
                            car.targetLaneOffset = 3.4f
                            car.blinkerRight = true
                            car.isBraking = true
                            targetSpeed = aheadSpeed * 0.78f
                        } else {
                            car.overtakeTimer -= dt
                            car.targetLaneOffset = -2.55f
                            car.blinkerLeft = true
                            targetSpeed *= 1.15f
                        }
                    } else {
                        car.targetLaneOffset = 3.4f
                    }

                    if (minGap < 56f && targetSpeed > aheadSpeed + 1.5f) {
                        val playerBlockingPass = abs(clampedLat - (-2.55f)) < 3.0f &&
                            car.s in (playerRearS - 24f)..(updatedSample.s + 24f)
                        var oncomingThreat = false
                        var sameDirPassBusy = false
                        for (j in traffic.indices) {
                            if (i == j) continue
                            val other = traffic[j]
                            if (other.isOncoming && !other.hasCrashed && other.s > car.s - 16f && other.s < car.s + 210f) {
                                oncomingThreat = true
                            }
                            if (abs(other.laneOffset - (-2.55f)) < 2.45f && abs(other.s - car.s) < 36f) {
                                sameDirPassBusy = true
                            }
                            if (oncomingThreat && sameDirPassBusy) break
                        }
                        if (!oncomingThreat && !playerBlockingPass && !sameDirPassBusy &&
                            car.type != TrafficVehicleType.TRAILER_TRUCK && car.overtakeTimer <= 0f
                        ) {
                            car.overtakeTimer = 5.6f
                            car.targetLaneOffset = -2.55f
                            car.blinkerLeft = true
                        } else {
                            // Smoother IDM-inspired car-following spacing
                            val safeStopGap = 12f + max(0f, car.speedMs) * 1.15f
                            if (minGap < 6.5f) {
                                targetSpeed = min(aheadSpeed, 0f)
                                car.isBraking = true
                            } else if (minGap < safeStopGap) {
                                val rawRatio = ((minGap - 6.5f) / (safeStopGap - 6.5f).coerceAtLeast(1f)).coerceIn(0f, 1f)
                                val blend = rawRatio * rawRatio * (3f - 2f * rawRatio)
                                targetSpeed = min(targetSpeed, aheadSpeed * blend + targetSpeed * (1f - blend) * 0.15f)
                                if (minGap < safeStopGap * 0.72f) car.isBraking = true
                            }
                        }
                    } else if (abs(car.laneOffset - 3.4f) > 0.4f && car.overtakeTimer <= 0f) {
                        // Ensure complete clearance past the player's 13.5m trailer before merging back right!
                        var rightLaneBusy = abs(clampedLat - 3.4f) < 2.95f &&
                            car.s in (playerRearS - 24f)..(updatedSample.s + 24f)
                        if (!rightLaneBusy) {
                            for (j in traffic.indices) {
                                if (i == j) continue
                                val o = traffic[j]
                                if (abs(o.laneOffset - 3.4f) < 2.4f && abs(o.s - car.s) < 28f) {
                                    rightLaneBusy = true
                                    break
                                }
                            }
                        }
                        if (!rightLaneBusy) {
                            car.targetLaneOffset = 3.4f
                            car.blinkerRight = true
                        } else {
                            car.overtakeTimer = 0.85f
                        }
                    }
                }
            } else {
                var minGap = 999f
                var aheadSpeed = targetSpeed
                for (j in traffic.indices) {
                    if (i == j) continue
                    val other = traffic[j]
                    val gap = (car.s - other.s) - (vehicleCollisionLength(other.type) + vehicleCollisionLength(car.type)) * 0.5f
                    if (gap in -1f..62f && abs(other.laneOffset - car.laneOffset) < 2.45f) {
                        if (gap < minGap) {
                            minGap = max(0f, gap)
                            aheadSpeed = min(0f, other.speedMs)
                        }
                    }
                }
                val playerInOncomingPath = car.s > (updatedSample.s - 18f) &&
                    (car.s - updatedSample.s) < 105f && abs(clampedLat - (-3.4f)) < 3.0f
                if (playerInOncomingPath) {
                    car.targetLaneOffset = -5.7f
                    targetSpeed *= 0.28f
                    car.isBraking = true
                    car.blinkerRight = true
                    if (car.honkCooldown <= 0f) {
                        car.honkCooldown = 3.6f
                        callbacks?.onAiHorn(car.type, abs(car.s - updatedSample.s))
                    }
                } else {
                    car.targetLaneOffset = -3.4f
                    if (minGap < 10f) {
                        targetSpeed = 0f
                        car.isBraking = true
                    } else if (minGap < 40f) {
                        targetSpeed = max(targetSpeed, aheadSpeed * (minGap / 40f).coerceIn(0f, 1f))
                        car.isBraking = true
                    }
                }
            }

            // Emergency-aware AI: slow down & blink hazards near accident scenes and police checkpoints!
            car.slowedByEmergency = false
            for (aIdx in roadWorld.accidentScenes.indices) {
                val acc = roadWorld.accidentScenes[aIdx]
                val ds = abs(car.s - acc.s)
                if (ds < 88f) {
                    car.slowedByEmergency = true
                    targetSpeed = min(targetSpeed, if (car.isOncoming) -8.5f else 8.5f)
                    if (ds < 48f) {
                        car.isBraking = true
                        car.blinkerLeft = true
                        car.blinkerRight = true
                        // Shift subtly away from the crashed shoulder side
                        if (!car.isOncoming && acc.sideLat > 0f && car.gasStopState == 0) {
                            car.targetLaneOffset = 1.6f
                        }
                    }
                    break
                }
            }
            if (!car.slowedByEmergency) {
                for (pIdx in roadWorld.policeCheckpoints.indices) {
                    val cp = roadWorld.policeCheckpoints[pIdx]
                    val ds = abs(car.s - cp.s)
                    if (ds < 70f) {
                        car.slowedByEmergency = true
                        val limMs = (cp.speedLimitKmh * 0.72f) / 3.6f
                        targetSpeed = if (car.isOncoming) max(targetSpeed, -limMs) else min(targetSpeed, limMs)
                        if (ds < 32f) {
                            car.isBraking = true
                            car.blinkerRight = true
                        }
                        break
                    }
                }
            }

            if (car.blinkerLeft || car.blinkerRight) {
                anyTrafficBlinker = true
            }

            val prevCarSpeed = car.speedMs
            val accelRate = if (car.isBraking) 16f else 6.0f
            car.speedMs = moveToward(car.speedMs, targetSpeed, accelRate * dt)

            // Speed-coupled lateral steering: cars NEVER slide sideways faster than steering geometry allows!
            val maxLatRate = min(2.6f, abs(car.speedMs) * 0.34f)
            car.laneOffset = moveToward(car.laneOffset, car.targetLaneOffset, maxLatRate * dt)
            car.s += car.speedMs * dt

            if (car.s > updatedSample.s + 660f) {
                car.s = updatedSample.s - 430f
                car.laneOffset = if (car.isOncoming) -3.4f else 3.4f
                car.targetLaneOffset = car.laneOffset
                car.overtakeTimer = 0f
                car.gasStopState = 0
                car.gasStopStationS = -1f
                car.gasStopTimer = 0f
                car.suspensionY = 0f
                car.suspensionVelY = 0f
                car.trailerYawOffsetRad = 0f
            } else if (car.s < updatedSample.s - 480f) {
                car.s = updatedSample.s + 620f
                car.laneOffset = if (car.isOncoming) -3.4f else 3.4f
                car.targetLaneOffset = car.laneOffset
                car.overtakeTimer = 0f
                car.gasStopState = 0
                car.gasStopStationS = -1f
                car.gasStopTimer = 0f
                car.suspensionY = 0f
                car.suspensionVelY = 0f
                car.trailerYawOffsetRad = 0f
            }
            car.s = car.s.coerceIn(20f, roadWorld.totalLength - 20f)

            roadWorld.sampleInto(car.s, carSampleScratch)
            val latVel = (car.laneOffset - prevLat) / dt
            if (abs(car.speedMs) > 0.6f) {
                val targetCarYaw = normalizeAngle(carSampleScratch.headingRad + atan2(-latVel, car.speedMs))
                car.headingRad = lerpAngle(car.headingRad, targetCarYaw, min(1f, dt * 10f))
            } else {
                val neutralYaw = if (car.isOncoming) carSampleScratch.headingRad + PI.toFloat() else carSampleScratch.headingRad
                car.headingRad = lerpAngle(car.headingRad, normalizeAngle(neutralYaw), min(1f, dt * 5f))
            }

            // Realistic traffic suspension dynamics + pothole bounce + articulated AI trailer sway
            val carAccel = (car.speedMs - prevCarSpeed) / dt
            val carSlopePitch = if (car.isOncoming) carSampleScratch.slopeRad else -carSampleScratch.slopeRad
            val targetCarPitch = carSlopePitch - (carAccel * 0.0022f).coerceIn(-0.015f, 0.015f)
            val latForce = (carSampleScratch.curvature * car.speedMs * car.speedMs * 0.014f) + (latVel * car.speedMs * 0.0012f)
            val targetCarRoll = latForce.coerceIn(-0.022f, 0.022f)
            car.pitchRad += (targetCarPitch - car.pitchRad) * min(1f, dt * 8f)
            car.rollRad += (targetCarRoll - car.rollRad) * min(1f, dt * 6.5f)
            val bumpRipple = sin(car.s * 0.85f + i * 1.7f) * 0.016f * (abs(car.speedMs) / 24f).coerceIn(0f, 1f)
            car.suspensionVelY += (-(car.suspensionY - bumpRipple) * 32f - car.suspensionVelY * 7.8f) * dt
            car.suspensionY = (car.suspensionY + car.suspensionVelY * dt).coerceIn(-0.08f, 0.08f)
            if (car.type == TrafficVehicleType.TRAILER_TRUCK) {
                val targetTrYaw = (-latVel * 0.036f - carSampleScratch.curvature * 14f).coerceIn(-0.18f, 0.18f)
                val targetTrRoll = (latForce * 1.55f).coerceIn(-0.032f, 0.032f)
                car.trailerYawOffsetRad += (targetTrYaw - car.trailerYawOffsetRad) * min(1f, dt * 4.0f)
                car.trailerRollOffsetRad += (targetTrRoll - car.trailerRollOffsetRad) * min(1f, dt * 4.8f)
            }
            car.wheelSpinRad += (car.speedMs / 0.40f) * dt

            // SOLID AI-to-Player Collision Resolution against BOTH Tractor AND full 12m Trailer (ZERO pass-through!)
            val carHalfLen = vehicleCollisionLength(car.type) * 0.5f
            val carHalfWid = if (car.type == TrafficVehicleType.SEDAN) 0.98f else 1.22f
            val crx = -cos(carSampleScratch.headingRad)
            val crz = sin(carSampleScratch.headingRad)
            val cx = carSampleScratch.x + crx * car.laneOffset
            val cz = carSampleScratch.z + crz * car.laneOffset

            val hitTractor = resolveBoxOverlap(
                carX = cx, carZ = cz, carHalfLen = carHalfLen, carHalfWid = carHalfWid,
                rigX = nextX + sin(nextHeading) * 1.2f,
                rigZ = nextZ + cos(nextHeading) * 1.2f,
                rigHeading = nextHeading, rigHalfLen = 3.85f, rigHalfWid = 1.32f
            )
            val hitchBackX = nextX - sin(nextHeading) * 2.5f
            val hitchBackZ = nextZ - cos(nextHeading) * 2.5f
            val hitTrailer = if (hitTractor == null) {
                resolveBoxOverlap(
                    carX = cx, carZ = cz, carHalfLen = carHalfLen, carHalfWid = carHalfWid,
                    rigX = hitchBackX - sin(trailerHeading) * 5.8f,
                    rigZ = hitchBackZ - cos(trailerHeading) * 5.8f,
                    rigHeading = trailerHeading, rigHalfLen = 5.95f, rigHalfWid = 1.34f
                )
            } else null

            val hitMtv = hitTractor ?: hitTrailer
            if (hitMtv != null) {
                val (pushX, pushZ) = hitMtv
                // Convert world MTV push back onto spline (s, laneOffset) using mass-weighted collision impulses!
                val cfX = sin(carSampleScratch.headingRad)
                val cfZ = cos(carSampleScratch.headingRad)
                val pushS = pushX * cfX + pushZ * cfZ
                val pushLat = pushX * crx + pushZ * crz
                val carMass = vehicleMassRatio(car.type)
                val playerMass = 12.0f
                val carShare = playerMass / (playerMass + carMass)
                val playerShare = carMass / (playerMass + carMass)
                car.s = (car.s + pushS * carShare).coerceIn(20f, roadWorld.totalLength - 20f)
                val maxCarLat = if (car.gasStopState != 0 || roadWorld.isInsideGasStationPad(car.s, car.laneOffset)) 36f else 9.5f
                car.laneOffset = (car.laneOffset + pushLat * carShare).coerceIn(-9.5f, maxCarLat)
                nextX -= pushX * playerShare * 0.65f
                nextZ -= pushZ * playerShare * 0.65f

                val relSpeed = abs(nextSpeedMs - car.speedMs)
                if (abs(pushS) >= abs(pushLat)) {
                    if (pushS > 0f && car.speedMs < nextSpeedMs) car.speedMs = max(nextSpeedMs * 0.92f, 0f)
                    if (pushS < 0f && car.speedMs > nextSpeedMs) car.speedMs = min(nextSpeedMs * 0.92f, 0f)
                    nextSpeedMs *= if (relSpeed > 4f) (1f - 0.50f * playerShare).coerceIn(0.45f, 0.92f) else 0.90f
                } else {
                    car.targetLaneOffset = if (pushLat >= 0f) 5.8f else -5.8f
                    car.speedMs *= 0.62f
                    car.rollRad += (if (pushLat >= 0f) 0.08f else -0.08f)
                }

                if (bumpTimer <= 0.05f && relSpeed > 2.2f) {
                    bumpTimer = 0.70f
                    damagePct = (damagePct + (relSpeed * 0.38f).coerceIn(1.5f, 16f)).coerceAtMost(100f)
                    car.hasCrashed = true
                    car.crashPulloverTimer = 11f
                    car.blinkerLeft = true
                    car.blinkerRight = true
                    anyTrafficBlinker = true
                    callbacks?.onCollisionImpact((relSpeed / 24f).coerceIn(0.32f, 1.0f))
                    callbacks?.onAiHorn(car.type, 4f)
                }
            }
        }

        // 7. Realistic subtle tractor & trailer tilt + smooth flush climb/descent pitch
        val accelMs2 = (nextSpeedMs - speedMs) / dt
        val yawVel = yawDelta / dt
        roadWorld.sampleInto((updatedSample.s + 2.6f).coerceAtMost(roadWorld.totalLength - 0.1f), frontAxleScratch)
        roadWorld.sampleInto((updatedSample.s - 3.0f).coerceAtLeast(0f), rearAxleScratch)
        val tractorRoadSlope = atan2(frontAxleScratch.y - rearAxleScratch.y, 5.6f) * headingAlign
        val targetPitch = (-accelMs2 * 0.0008f).coerceIn(-0.004f, 0.004f) - tractorRoadSlope
        val shoulderTilt = if (offRoad) (if (clampedLat >= 0f) 0.015f else -0.015f) else 0f
        val cornerRoll = (-nextSpeedMs * yawVel * 0.0020f) + (-newSteer * (nextSpeedMs / 28f) * 0.0018f)
        val targetRoll = (cornerRoll + shoulderTilt * 0.12f).coerceIn(-0.0040f, 0.0040f)
        val pitchRad = s.pitchRad + (targetPitch - s.pitchRad) * min(1f, dt * 14f)
        val rollRad = s.rollRad + (targetRoll - s.rollRad) * min(1f, dt * 7.2f)

        val hitchWorldY = groundY + 2.5f * sin(pitchRad)
        val targetTrailerPitch = -atan2(hitchWorldY - rearGroundY, 9.7f) - (accelMs2 * 0.0004f).coerceIn(-0.002f, 0.002f)
        val trailerPitchRad = s.trailerPitchRad + (targetTrailerPitch - s.trailerPitchRad) * min(1f, dt * 14f)

        // Subtle 10% heavy-trailer body roll proportional to load height
        val cargoRollMult = when (trailerType) {
            TrailerType.TANKER, TrailerType.REEFER -> 1.22f
            TrailerType.DRY_VAN -> 1.08f
            TrailerType.FLATBED, TrailerType.LOWBOY -> 0.85f
        }
        val trailerYawRate = normalizeAngle(trailerHeading - s.trailerHeadingRad) / dt
        val fifthWheelSway = -sin(headingDiff) * (abs(nextSpeedMs) / 28f) * 0.022f
        val trailerShoulderTilt = if (!rearOnPad && abs(rearLat) > 7.6f) (if (rearLat >= 0f) 0.020f else -0.020f) else 0f
        val targetTrailerRoll = (
            ((-nextSpeedMs * trailerYawRate * 0.0024f) + fifthWheelSway * 0.10f) * cargoRollMult +
                rollRad * 0.20f + trailerShoulderTilt * 0.12f
        ).coerceIn(-0.0055f, 0.0055f)
        val trailerRollRad = s.trailerRollRad + (targetTrailerRoll - s.trailerRollRad) * min(1f, dt * 5.2f)

        val (targetShiftPitch, targetShiftRoll) = shifterAnglesForGear(gear)
        val shifterPitch = s.shifterPitchDeg + (targetShiftPitch - s.shifterPitchDeg) * min(1f, dt * 15f)
        val shifterRoll = s.shifterRollDeg + (targetShiftRoll - s.shifterRollDeg) * min(1f, dt * 15f)

        val turboTarget = if (engineRunningNow && effThrottle > 0.2f && rpm > 1050f) {
            ((rpm - 900f) / 1100f) * 28f * effThrottle
        } else 0f
        val turbo = s.turboBoostPsi + (turboTarget - s.turboBoostPsi) * min(1f, dt * 5f)
        if (prevTurboPsi > 14f && effThrottle < 0.08f && turbo < prevTurboPsi - 1.4f) {
            callbacks?.onTurboBlowOff((prevTurboPsi / 30f).coerceIn(0.25f, 0.85f))
        }
        prevTurboPsi = turbo

        // Wipers are 100% MANUAL — never turn on automatically in rain
        val manualWipersOn = s.wiperMode != WiperMode.OFF
        if (manualWipersOn) {
            wiperPhase += dt * s.wiperMode.speedMult
        }
        val wiperAngle = if (manualWipersOn) sin(wiperPhase) else -1f

        var blinkerLit = s.blinkerLit
        if (s.blinkerState != BlinkerState.OFF || anyTrafficBlinker) {
            blinkerTimer += dt
            if (blinkerTimer >= 0.42f) {
                blinkerTimer = 0f
                blinkerLit = !blinkerLit
                if (s.blinkerState != BlinkerState.OFF) {
                    callbacks?.onBlinkerTick(blinkerLit)
                }
            }
        } else {
            blinkerLit = false
            blinkerTimer = 0f
        }

        val fuelUsed = if (engineRunningNow) (0.0010f + effThrottle * 0.0072f) * dt else 0f
        val pumpAnchor = roadWorld.gasStationAnchorNear(updatedSample.s, maxDistMeters = 85f)
        val nearGas = pumpAnchor != null
        val nextFuel = (s.fuelPercent - fuelUsed).coerceAtLeast(0f)
        if (nextFuel <= 0.05f && engineRunningNow) {
            engineRunningNow = false
            callbacks?.onEngineStop()
        }
        // Manual refueling ONLY: players exit the cab, grab the hose at the pump, and hold to fill their tank!

        val nightFactor = if (tod > 0.72f || tod < 0.16f) 1.35f else 1.0f
        val fatigueRate = (0.055f + (absSpeed / 30f) * 0.11f) * nightFactor
        val nextFatigue = (s.fatiguePercent + fatigueRate * dt).coerceIn(0f, 100f)

        val targetTemp = if (engineRunningNow) {
            (76f + (effThrottle * 19f) + (abs(sin(effectiveSlope)) * 110f) + (damagePct * 0.14f)).coerceIn(72f, 109f)
        } else 34f
        val tempRate = if (engineRunningNow) 0.35f else 0.06f
        val nextTemp = s.engineTempC + (targetTemp - s.engineTempC) * min(1f, dt * tempRate)

        // Company yard loading & unloading phases (drive in, stop, press Load/Unload!)
        val originBayS = 28f
        val destBayS = (roadWorld.totalLength - 42f).coerceAtLeast(120f)
        val speedKmhNow = abs(nextSpeedMs) * 3.6f
        val targetBayS = when (s.cargoJobPhase) {
            CargoJobPhase.TO_LOAD, CargoJobPhase.READY_TO_LOAD -> originBayS
            CargoJobPhase.IN_TRANSIT, CargoJobPhase.READY_TO_UNLOAD -> destBayS
            CargoJobPhase.COMPLETED -> destBayS
        }
        val baySample = roadWorld.sampleAtDistance(targetBayS)
        val bayRx = -cos(baySample.headingRad)
        val bayRz = sin(baySample.headingRad)
        val bayX = baySample.x + bayRx * 21.5f
        val bayY = baySample.y + 0.06f
        val bayZ = baySample.z + bayRz * 21.5f
        val distToBay = kotlin.math.hypot((nextX - bayX).toDouble(), (nextZ - bayZ).toDouble()).toFloat()
        val hasCompanyBay = s.cargoJobPhase != CargoJobPhase.COMPLETED && (
            s.cargoJobPhase == CargoJobPhase.TO_LOAD ||
                s.cargoJobPhase == CargoJobPhase.READY_TO_LOAD ||
                updatedSample.s >= roadWorld.totalLength - 260f
            )
        var cargoPhase = s.cargoJobPhase
        if (cargoPhase == CargoJobPhase.TO_LOAD || cargoPhase == CargoJobPhase.READY_TO_LOAD) {
            val inOriginZone = updatedSample.s <= 110f && distToBay <= 30f
            if (inOriginZone && speedKmhNow < 4.5f) {
                cargoPhase = CargoJobPhase.READY_TO_LOAD
            } else if (updatedSample.s > 115f) {
                // Player left without loading — keep phase as TO_LOAD until they load
                cargoPhase = CargoJobPhase.TO_LOAD
            } else {
                cargoPhase = CargoJobPhase.TO_LOAD
            }
        } else if (cargoPhase == CargoJobPhase.IN_TRANSIT || cargoPhase == CargoJobPhase.READY_TO_UNLOAD) {
            val inDestZone = updatedSample.s >= roadWorld.totalLength - 135f && distToBay <= 30f
            cargoPhase = if (inDestZone && speedKmhNow < 4.5f) {
                CargoJobPhase.READY_TO_UNLOAD
            } else {
                CargoJobPhase.IN_TRANSIT
            }
        }
        val delivered = cargoPhase == CargoJobPhase.COMPLETED

        // Dynamic exhaust smoke physics: pale white/gray at idle, turning thick black diesel soot under throttle & climb load!
        val targetSmokeInt = if (!engineRunningNow) 0f else (0.20f + effThrottle * 0.78f + (abs(sin(effectiveSlope)) * 2.2f)).coerceIn(0f, 1.0f)
        val targetSmokeBlk = if (!engineRunningNow) 0f else (
            0.05f + effThrottle * 0.82f + (rpm / 2200f) * 0.14f + (abs(sin(effectiveSlope)) * 1.8f)
            ).coerceIn(0.04f, 0.96f)
        exhaustIntensity += (targetSmokeInt - exhaustIntensity) * min(1f, dt * 5.0f)
        exhaustBlackness += (targetSmokeBlk - exhaustBlackness) * min(1f, dt * 4.2f)

        // Police patrol checkpoint & speeding pull-over system
        policeStopCooldown = (policeStopCooldown - dt).coerceAtLeast(0f)
        var policeNearby = false
        var activePoliceLimit = 90
        var policeStopActive = s.policeStopActive
        var policeStopReason = s.policeStopReason
        var policeFineMxn = s.policeFineMxn
        for (pIdx in roadWorld.policeCheckpoints.indices) {
            val cp = roadWorld.policeCheckpoints[pIdx]
            val dist = abs(updatedSample.s - cp.s)
            if (dist < 140f) {
                policeNearby = true
                activePoliceLimit = cp.speedLimitKmh
                if (!policeStopActive && policeStopCooldown <= 0f && dist < 34f &&
                    speedKmhNow > cp.speedLimitKmh + 14f && !onPad
                ) {
                    policeStopActive = true
                    policeStopReason = "Exceso de velocidad en retén federal (${speedKmhNow.roundToInt()} km/h en zona de ${cp.speedLimitKmh} km/h)"
                    policeFineMxn = 1850
                    parkingEngaged = false
                }
                break
            }
        }
        val sirenWanted = policeStopActive || (policeNearby && speedKmhNow > activePoliceLimit + 8f)
        if (sirenWanted != lastPoliceSirenActive) {
            lastPoliceSirenActive = sirenWanted
            callbacks?.onPoliceSiren(sirenWanted)
        }

        state = s.copy(
            distanceMeters = updatedSample.s,
            speedMs = nextSpeedMs,
            speedKmh = speedKmhNow,
            rpm = rpm,
            turboBoostPsi = turbo,
            engineRunning = engineRunningNow,
            engineCranking = engineCrankingNow,
            gear = gear,
            shifterPitchDeg = shifterPitch,
            shifterRollDeg = shifterRoll,
            steeringAngleNorm = newSteer,
            wheelRotationRad = s.wheelRotationRad + (nextSpeedMs / wheelRadius) * dt,
            throttleInput = effThrottle,
            brakeInput = scaledBrakeInput,
            clutchInput = effClutch,
            clutchWarningTimer = (s.clutchWarningTimer - dt).coerceAtLeast(0f),
            sleepHintTimer = (s.sleepHintTimer - dt).coerceAtLeast(0f),
            walkHintTimer = (s.walkHintTimer - dt).coerceAtLeast(0f),
            jakeBrakeActiveNow = jakeActive,
            parkingBrakeEngaged = parkingEngaged,
            primaryAirPsi = airPrimary,
            secondaryAirPsi = airSecondary,
            lowAirWarning = lowAir,
            springBrakeLocked = springLocked,
            fuelPercent = nextFuel,
            fatiguePercent = nextFatigue,
            engineTempC = nextTemp,
            damagePercent = damagePct,
            nearGasStation = nearGas,
            headlightsOn = manualHeadlightsOn,
            wipersOn = manualWipersOn,
            wiperAngleNorm = wiperAngle,
            blinkerLit = blinkerLit,
            hornActive = hornActive,
            worldX = nextX,
            worldY = groundY,
            worldZ = nextZ,
            truckHeadingRad = nextHeading,
            trailerHeadingRad = trailerHeading,
            pitchRad = pitchRad,
            trailerPitchRad = trailerPitchRad,
            rollRad = rollRad,
            trailerRollRad = trailerRollRad,
            lateralOffset = clampedLat,
            isOffRoad = offRoad,
            roadSlopeRad = effectiveSlope,
            aheadGradePercent = updatedSample.aheadGradePercent,
            aheadCurveStrength = updatedSample.aheadCurveStrength,
            rainIntensity = rain,
            fogDensity = fog,
            timeOfDay = tod,
            deliveryCompleted = delivered,
            collisionBumpTimer = bumpTimer,
            odometerMeters = s.odometerMeters + abs(nextSpeedMs) * dt,
            hasPumpAnchor = pumpAnchor != null,
            pumpAnchorX = pumpAnchor?.first ?: 0f,
            pumpAnchorY = pumpAnchor?.second ?: 0f,
            pumpAnchorZ = pumpAnchor?.third ?: 0f,
            cargoJobPhase = cargoPhase,
            hasCompanyBay = hasCompanyBay,
            companyBayX = bayX,
            companyBayY = bayY,
            companyBayZ = bayZ,
            companyBayHeadingRad = baySample.headingRad,
            distanceToBayMeters = distToBay,
            suspensionOffsetY = suspY,
            trailerSuspensionOffsetY = trailerSuspY,
            exhaustSmokeIntensity = exhaustIntensity,
            exhaustSmokeBlackness = exhaustBlackness,
            shiftHandActiveTimer = shiftHandTimer,
            policeNearby = policeNearby,
            policeStopActive = policeStopActive,
            policeStopReason = policeStopReason,
            policeFineMxn = policeFineMxn,
            policeSpeedLimitKmh = activePoliceLimit
        )
        return state
    }

    private fun advanceWalkAndInspect(
        dt: Float,
        walkForwardInput: Float,
        walkStrafeLeftInput: Float,
        walkerCameraYawDeg: Float,
        engineRunningNow: Boolean,
        engineCrankingNow: Boolean,
        callbacks: TruckAudioCallbacks?
    ): TruckSimulationState {
        walkPhaseTimer += dt
        val s = state
        var nextPhase = s.walkPhase
        var doorAngle = s.doorOpenAngleDeg
        var phaseDur = 0.85f
        var offLeft = s.walkerOffsetLeft
        var offFwd = s.walkerOffsetForward
        var report = s.inspectionReport

        when (s.walkPhase) {
            WalkPhase.OPENING_DOOR_EXIT -> {
                phaseDur = 0.85f
                val p = (walkPhaseTimer / phaseDur).coerceIn(0f, 1f)
                val ease = p * p * (3f - 2f * p)
                doorAngle = ease * 68f
                if (walkPhaseTimer >= phaseDur) {
                    nextPhase = WalkPhase.STEPPING_OUT
                    walkPhaseTimer = 0f
                }
            }
            WalkPhase.STEPPING_OUT -> {
                phaseDur = 1.05f
                val p = (walkPhaseTimer / phaseDur).coerceIn(0f, 1f)
                val ease = p * p * (3f - 2f * p)
                doorAngle = if (p > 0.65f) 68f * (1f - (p - 0.65f) / 0.35f) else 68f
                offLeft = 0.48f + ease * 2.15f
                offFwd = 0.18f + ease * 0.55f
                if (walkPhaseTimer >= phaseDur) {
                    doorAngle = 0f
                    nextPhase = WalkPhase.WALKING_INSPECT
                    walkPhaseTimer = 0f
                    report = "Caminando fuera • Revisa motor, llantas y remolque"
                    callbacks?.onDoorOpenClose(opening = false)
                }
            }
            WalkPhase.WALKING_INSPECT -> {
                phaseDur = 1f
                doorAngle = 0f
                val yawRad = Math.toRadians(walkerCameraYawDeg.toDouble()).toFloat()
                // Relative to truck axes (+Left, +Forward): looking yaw=0 is +Fwd; yaw>0 turns Right (-Left)
                val lookFwdX = -sin(yawRad) // +Left component
                val lookFwdZ = cos(yawRad)  // +Fwd component
                val strafeLeftX = cos(yawRad)
                val strafeLeftZ = sin(yawRad)

                val walkSpeed = 3.6f
                val dLeft = (lookFwdX * walkForwardInput + strafeLeftX * walkStrafeLeftInput) * walkSpeed * dt
                val dFwd = (lookFwdZ * walkForwardInput + strafeLeftZ * walkStrafeLeftInput) * walkSpeed * dt
                val maxLatWalk = if (s.nearGasStation) 32f else 10f
                val maxFwdWalk = if (s.nearGasStation) 26f else 6.5f
                var candLeft = (offLeft + dLeft).coerceIn(-maxLatWalk, maxLatWalk)
                var candFwd = (offFwd + dFwd).coerceIn(-16.5f, maxFwdWalk)

                // Keep walker outside the truck & trailer hitbox!
                if (abs(candLeft) < 1.55f && candFwd in -14.2f..3.4f) {
                    if (abs(offLeft) >= 1.55f) candLeft = offLeft else candFwd = offFwd
                }
                val moved = abs(candLeft - offLeft) + abs(candFwd - offFwd)
                offLeft = candLeft
                offFwd = candFwd
                if (moved > 0.002f) {
                    footstepAccum += moved
                    if (footstepAccum >= 1.15f) {
                        footstepAccum = 0f
                        callbacks?.onFootstep()
                    }
                }
            }
            WalkPhase.OPENING_DOOR_ENTER -> {
                phaseDur = 0.85f
                val p = (walkPhaseTimer / phaseDur).coerceIn(0f, 1f)
                val ease = p * p * (3f - 2f * p)
                // Walk up right beside the driver door and watch it swing wide open first!
                offLeft = s.walkerOffsetLeft + (2.05f - s.walkerOffsetLeft) * ease * 0.18f
                offFwd = s.walkerOffsetForward + (0.65f - s.walkerOffsetForward) * ease * 0.18f
                doorAngle = ease * 68f
                if (walkPhaseTimer >= phaseDur) {
                    offLeft = 2.05f
                    offFwd = 0.65f
                    doorAngle = 68f
                    nextPhase = WalkPhase.STEPPING_IN
                    walkPhaseTimer = 0f
                    report = "Subiendo a la cabina..."
                }
            }
            WalkPhase.STEPPING_IN -> {
                phaseDur = 1.05f
                val p = (walkPhaseTimer / phaseDur).coerceIn(0f, 1f)
                val ease = p * p * (3f - 2f * p)
                doorAngle = 68f // Door stays fully open while climbing inside!
                offLeft = 2.05f + (0.48f - 2.05f) * ease
                offFwd = 0.65f + (0.18f - 0.65f) * ease
                if (walkPhaseTimer >= phaseDur) {
                    offLeft = 0.48f
                    offFwd = 0.18f
                    nextPhase = WalkPhase.CLOSING_DOOR_ENTER
                    walkPhaseTimer = 0f
                    report = "Cerrando puerta..."
                    callbacks?.onDoorOpenClose(opening = false)
                }
            }
            WalkPhase.CLOSING_DOOR_ENTER -> {
                phaseDur = 0.78f
                val p = (walkPhaseTimer / phaseDur).coerceIn(0f, 1f)
                val ease = p * p * (3f - 2f * p)
                doorAngle = 68f * (1f - ease)
                if (walkPhaseTimer >= phaseDur) {
                    doorAngle = 0f
                    nextPhase = WalkPhase.INSIDE_CAB
                    walkPhaseTimer = 0f
                    report = ""
                }
            }
            WalkPhase.INSIDE_CAB -> Unit
        }

        // Manual Diesel Refueling distance checks & pouring logic
        val pumpAnchor = roadWorld.gasStationAnchorNear(s.distanceMeters, maxDistMeters = 85f)
        val sinH = sin(s.truckHeadingRad)
        val cosH = cos(s.truckHeadingRad)
        val walkerWX = s.worldX + cosH * offLeft + sinH * offFwd
        val walkerWZ = s.worldZ - sinH * offLeft + cosH * offFwd
        val nearPump = if (pumpAnchor != null && nextPhase == WalkPhase.WALKING_INSPECT) {
            val dx = walkerWX - pumpAnchor.first
            val dz = walkerWZ - pumpAnchor.third
            (dx * dx + dz * dz) <= 4.4f * 4.4f
        } else false
        val nearTank = nextPhase == WalkPhase.WALKING_INSPECT &&
            abs(offLeft) in 1.20f..3.90f && offFwd in -2.10f..1.65f

        var hoseState = s.fuelHoseState
        var nextFuel = s.fuelPercent
        var costMxn = s.refuelCostMxn
        var isFlowing = false
        if (nextPhase == WalkPhase.WALKING_INSPECT && hoseState != FuelHoseState.HOLSTERED) {
            if (nearTank && refuelHoldActive && nextFuel < 99.9f) {
                hoseState = FuelHoseState.REFUELING
                isFlowing = true
                val fillPct = 12.5f * dt
                val actualAdd = min(fillPct, 100f - nextFuel)
                nextFuel += actualAdd
                val litersAdded = (actualAdd / 100f) * truckSpec.fuelCapacityLiters
                refuelLitersSession += litersAdded
                costMxn = (refuelLitersSession * 24.6f).toInt()
                report = "Llenando diésel: ${nextFuel.roundToInt()}% • \$$costMxn MXN"
                if (nextFuel >= 99.9f) {
                    nextFuel = 100f
                    isFlowing = false
                    hoseState = FuelHoseState.HOLDING_NOZZLE
                    callbacks?.onRefuelComplete()
                    report = "¡Tanque lleno! Cuelga la manguera"
                }
            } else if (hoseState == FuelHoseState.REFUELING) {
                hoseState = FuelHoseState.HOLDING_NOZZLE
            }
        }
        callbacks?.onRefuelFlow(isFlowing)

        val idleTargetRpm = when {
            engineCrankingNow -> 230f
            engineRunningNow -> 680f
            else -> 0f
        }
        val rpm = s.rpm + (idleTargetRpm - s.rpm) * min(1f, dt * 6f)

        state = s.copy(
            walkPhase = nextPhase,
            walkProgress = (walkPhaseTimer / phaseDur).coerceIn(0f, 1f),
            doorOpenAngleDeg = doorAngle,
            walkerOffsetLeft = offLeft,
            walkerOffsetForward = offFwd,
            walkerYawDeg = walkerCameraYawDeg,
            inspectionReport = report,
            engineRunning = engineRunningNow,
            engineCranking = engineCrankingNow,
            rpm = rpm,
            speedMs = 0f,
            speedKmh = 0f,
            fuelPercent = nextFuel,
            nearGasStation = pumpAnchor != null,
            fuelHoseState = hoseState,
            nearFuelPump = nearPump,
            nearFuelTank = nearTank,
            refuelCostMxn = costMxn,
            hasPumpAnchor = pumpAnchor != null,
            pumpAnchorX = pumpAnchor?.first ?: 0f,
            pumpAnchorY = pumpAnchor?.second ?: 0f,
            pumpAnchorZ = pumpAnchor?.third ?: 0f
        )
        return state
    }

    private fun advanceSleepSequence(dt: Float, callbacks: TruckAudioCallbacks?): TruckSimulationState {
        sleepPhaseTimer += dt
        val s = state
        var nextPhase = s.sleepPhase
        var phaseDuration = 1.15f
        var eyelid = s.sleepEyelidAlpha
        var fatigue = s.fatiguePercent
        var temp = s.engineTempC
        var air1 = s.primaryAirPsi
        var air2 = s.secondaryAirPsi

        when (s.sleepPhase) {
            SleepPhase.STANDING_UP -> {
                phaseDuration = 1.15f
                eyelid = 0f
                if (sleepPhaseTimer >= phaseDuration) {
                    nextPhase = SleepPhase.LYING_DOWN
                    sleepPhaseTimer = 0f
                }
            }
            SleepPhase.LYING_DOWN -> {
                phaseDuration = 1.25f
                val p = (sleepPhaseTimer / phaseDuration).coerceIn(0f, 1f)
                eyelid = p
                if (sleepPhaseTimer >= phaseDuration) {
                    nextPhase = SleepPhase.SLEEPING
                    sleepPhaseTimer = 0f
                }
            }
            SleepPhase.SLEEPING -> {
                phaseDuration = 1.45f
                eyelid = 1f
                fatigue = 0f
                temp = 75f
                air1 = 122f
                air2 = 122f
                if (sleepPhaseTimer >= phaseDuration) {
                    sleepTimeOffset = (sleepTimeOffset + 0.28f) % 1.0f
                    nextPhase = SleepPhase.WAKING_UP
                    sleepPhaseTimer = 0f
                    callbacks?.onRefuelComplete()
                }
            }
            SleepPhase.WAKING_UP -> {
                phaseDuration = 1.20f
                val p = (sleepPhaseTimer / phaseDuration).coerceIn(0f, 1f)
                eyelid = 1f - p
                if (sleepPhaseTimer >= phaseDuration) {
                    nextPhase = SleepPhase.SITTING_BACK
                    sleepPhaseTimer = 0f
                }
            }
            SleepPhase.SITTING_BACK -> {
                phaseDuration = 1.10f
                eyelid = 0f
                if (sleepPhaseTimer >= phaseDuration) {
                    nextPhase = SleepPhase.NONE
                    sleepPhaseTimer = 0f
                }
            }
            SleepPhase.NONE -> Unit
        }

        val progress = (sleepPhaseTimer / phaseDuration).coerceIn(0f, 1f)
        state = s.copy(
            sleepPhase = nextPhase,
            sleepProgress = progress,
            sleepEyelidAlpha = eyelid,
            fatiguePercent = fatigue,
            engineTempC = temp,
            primaryAirPsi = air1,
            secondaryAirPsi = air2,
            timeOfDay = (s.timeOfDay + if (s.sleepPhase == SleepPhase.SLEEPING && nextPhase == SleepPhase.WAKING_UP) 0.28f else 0f) % 1.0f
        )
        return state
    }

    private fun vehicleCollisionLength(type: TrafficVehicleType): Float = when (type) {
        TrafficVehicleType.SEDAN -> 4.3f
        TrafficVehicleType.PICKUP -> 4.8f
        TrafficVehicleType.COACH_BUS -> 10.6f
        TrafficVehicleType.TRAILER_TRUCK -> 11.8f
    }

    private fun vehicleMassRatio(type: TrafficVehicleType): Float = when (type) {
        TrafficVehicleType.SEDAN -> 1.0f
        TrafficVehicleType.PICKUP -> 1.65f
        TrafficVehicleType.COACH_BUS -> 5.6f
        TrafficVehicleType.TRAILER_TRUCK -> 9.2f
    }

    /**
     * Computes exact Minimum Translation Vector (pushX, pushZ) in world space to eject an AI car
     * outside the player tractor/trailer oriented box. Returns null if no overlap.
     */
    private fun resolveBoxOverlap(
        carX: Float,
        carZ: Float,
        carHalfLen: Float,
        carHalfWid: Float,
        rigX: Float,
        rigZ: Float,
        rigHeading: Float,
        rigHalfLen: Float,
        rigHalfWid: Float
    ): Pair<Float, Float>? {
        val sinR = sin(rigHeading)
        val cosR = cos(rigHeading)
        val dx = carX - rigX
        val dz = carZ - rigZ
        // Express car center in rig local space (+fwd along rigHeading, +right perpendicular)
        val localFwd = dx * sinR + dz * cosR
        val localLat = dx * (-cosR) + dz * sinR
        val penFwd = (rigHalfLen + carHalfLen) - abs(localFwd)
        if (penFwd <= 0f) return null
        val penLat = (rigHalfWid + carHalfWid) - abs(localLat)
        if (penLat <= 0f) return null

        return if (penLat < penFwd) {
            val sign = if (localLat >= 0f) 1f else -1f
            val push = penLat + 0.08f
            (-cosR * sign * push) to (sinR * sign * push)
        } else {
            val sign = if (localFwd >= 0f) 1f else -1f
            val push = penFwd + 0.08f
            (sinR * sign * push) to (cosR * sign * push)
        }
    }

    /**
     * Compact, crisp H-pattern shifter angles (±9° pitch, ±7° roll) so chrome stick never touches dash or seats.
     */
    private fun shifterAnglesForGear(gear: Int): Pair<Float, Float> = when {
        gear < 0 -> -9f to -8f
        gear == 0 -> 0f to 0f
        else -> {
            val slot = (gear - 1) % 6
            val rowPitch = if (slot % 2 == 0) -9f else 9f
            val colRoll = when (slot / 2) {
                0 -> -7f
                1 -> 0f
                else -> 7f
            }
            rowPitch to colRoll
        }
    }

    private fun normalizeAngle(a: Float): Float {
        var r = a % (2f * PI.toFloat())
        if (r > PI.toFloat()) r -= 2f * PI.toFloat()
        if (r < -PI.toFloat()) r += 2f * PI.toFloat()
        return r
    }

    private fun lerpAngle(a: Float, b: Float, t: Float): Float {
        val diff = normalizeAngle(b - a)
        return normalizeAngle(a + diff * t)
    }

    private fun computeWeather(
        mode: WeatherMode,
        dynamicEnabled: Boolean,
        routeProgress: Float,
        clock: Float
    ): Triple<Float, Float, Float> {
        // Smooth long automatic Day → Golden Afternoon → Sunset → Night → Dawn cycle (~28.7 min full 24h)
        val tod = (0.28f + clock * 0.00058f + routeProgress * 0.08f) % 1.0f
        val stormWave = sin(clock * 0.036f + routeProgress * 14f)
        val rain = ((stormWave - 0.32f) * 1.50f).coerceIn(0f, 0.92f)
        val fog = 0.0014f + rain * 0.0044f + if (tod in 0.14f..0.24f) 0.0016f else 0f
        return Triple(rain, fog, tod)
    }

    private fun computeWheelRpm(absSpeedMs: Float, gear: Int, maxGears: Int): Float {
        val ratio = gearRatioFor(gear, maxGears)
        val wheelRps = absSpeedMs / (2f * PI.toFloat() * 0.52f)
        return wheelRps * 60f * ratio * 3.55f
    }

    private fun gearRatioFor(gear: Int, maxGears: Int): Float {
        if (gear == 0) return 0f
        if (gear < 0) return 11.8f
        val norm = (gear - 1).toFloat() / (maxGears - 1).coerceAtLeast(1).toFloat()
        return 14.4f * 0.051.pow(norm.toDouble()).toFloat()
    }

    private fun moveToward(current: Float, target: Float, maxDelta: Float): Float {
        val diff = target - current
        return if (abs(diff) <= maxDelta) target else current + maxDelta * (if (diff > 0f) 1f else -1f)
    }

    private fun Float.roundToInt(): Int = kotlin.math.round(this).toInt()
}
