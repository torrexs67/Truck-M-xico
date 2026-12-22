package com.example.simulation

import com.example.data.AmericanTruckSpec
import com.example.data.CargoJobPhase
import com.example.data.ControlSettings
import com.example.data.HeadlightMode
import com.example.data.SavedTripProgress
import com.example.data.TrailerCouplingPhase
import com.example.data.TrailerType
import com.example.data.TransmissionMode
import com.example.data.WeatherMode
import com.example.data.WiperMode
import com.example.renderer.HighPolyGeom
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
    val policeSpeedLimitKmh: Int = 90,
    val cloudCoverage: Float = 0.22f,
    val hoodOpen: Boolean = false,
    val hoodOpenAngleDeg: Float = 0f,
    val tollNearby: Boolean = false,
    val tollPlazaName: String = "",
    val tollFeeMxn: Int = 0,
    val tollBannerTimer: Float = 0f,
    val tollBarrierLiftFrac: Float = 0f,
    val leftStalkHandTimer: Float = 0f,
    val rightSwitchHandTimer: Float = 0f,
    val doorHandTimer: Float = 0f,
    val hornHandTimer: Float = 0f,
    val radioHandTimer: Float = 0f,
    val autoClutchDipTimer: Float = 0f,
    val originDockDoorFrac: Float = 1f,
    val originForkliftProgress: Float = 0f,
    val destDockDoorFrac: Float = 0f,
    val destForkliftProgress: Float = 0f,
    val loadingProgress: Float = 0f,
    val isLoadingActive: Boolean = false,
    val loadingCompleted: Boolean = false,
    val unloadingProgress: Float = 0f,
    val isUnloadingActive: Boolean = false,
    val unloadingCompleted: Boolean = false,
    val nearHood: Boolean = false,
    val nearCabDoor: Boolean = false,
    val nearServiceZone: Boolean = false,
    val trailerAttached: Boolean = false,
    val trailerCouplingPhase: TrailerCouplingPhase = TrailerCouplingPhase.DETACHED_AT_ORIGIN,
    val trailerWorldX: Float = 0f,
    val trailerWorldY: Float = 0f,
    val trailerWorldZ: Float = 0f,
    val landingGearDeployFrac: Float = 1f,
    val hosesConnected: Boolean = false,
    val dropBayX: Float = 0f,
    val dropBayY: Float = 0f,
    val dropBayZ: Float = 0f,
    val dropBayHeadingRad: Float = 0f,
    val trailerToBayMeters: Float = 0f,
    val tractorToKingpinMeters: Float = 0f,
    val alignHeadingDiffDeg: Float = 0f,
    val nearCouplingZone: Boolean = false,
    val cruiseControlEnabled: Boolean = false,
    val cruiseTargetSpeedKmh: Float = 0f,
    val engineVibY: Float = 0f,
    val engineVibRollRad: Float = 0f,
    val engineVibPitchRad: Float = 0f,
    val frontSuspLeftY: Float = 0f,
    val frontSuspRightY: Float = 0f,
    val rearSuspLeftY: Float = 0f,
    val rearSuspRightY: Float = 0f,
    val trailerSuspLeftY: Float = 0f,
    val trailerSuspRightY: Float = 0f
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
    fun onEngineCatch() {}
    fun onEngineStop()
    fun onDoorOpenClose(opening: Boolean)
    fun onFootstep()
    fun onRefuelFlow(active: Boolean)
    fun onCargoAction() {}
    fun onRoadBump(intensity: Float) {}
    fun onPoliceSiren(active: Boolean) {}
    fun onTollPaid(feeMxn: Int) {}
    fun onHoodToggle(opening: Boolean) {}
    fun onAutoShiftClutchSpace(isUpshift: Boolean) {}
    fun onNearbyTrafficSemi(
        gain: Float,
        pitch: Float,
        rpmNorm: Float,
        reversing: Boolean,
        brakeHiss: Float
    ) {}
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
    private var prevNearestSemiBraking = false
    private var nearestSemiHissCooldown = 0f
    private var shiftCooldown = 0f
    private var blinkerTimer = 0f
    private var wiperPhase = 0f
    private var weatherClock = 0f
    private var governorArmed = true
    private var sleepPhaseTimer = 0f
    private var sleepTimeOffset = 0f
    private var walkPhaseTimer = 0f
    private var enterStartLeft = 2.68f
    private var enterStartFwd = -0.18f
    private var crankTimer = 0f
    private var engineVibClock = 0f
    private var catchVibTimer = 0f
    private var stopVibTimer = 0f
    private var curVibY = 0f
    private var curVibRoll = 0f
    private var curVibPitch = 0f
    private var footstepAccum = 0f
    private var refuelHoldActive = false
    private var refuelLitersSession = 0f
    private val carSampleScratch = MutableRoadSample()
    private val carLookAheadScratch = MutableRoadSample()
    private val frontAxleScratch = MutableRoadSample()
    private val rearAxleScratch = MutableRoadSample()
    private var suspY = 0f
    private var suspVelY = 0f
    private var trailerSuspY = 0f
    private var trailerSuspVelY = 0f
    private var smoothGroundY = 0f
    private var smoothRearGroundY = 0f
    private var lastBumpS = -999f
    private var lastTrailerBumpS = -999f
    private var potholeRollOffset = 0f
    private var potholeRollVel = 0f
    private var trailerPotholeRollOffset = 0f
    private var trailerPotholeRollVel = 0f
    private var flSuspY = 0f
    private var frSuspY = 0f
    private var rlSuspY = 0f
    private var rrSuspY = 0f
    private var trlSuspY = 0f
    private var trrSuspY = 0f
    private var flSuspVel = 0f
    private var frSuspVel = 0f
    private var rlSuspVel = 0f
    private var rrSuspVel = 0f
    private var trlSuspVel = 0f
    private var trrSuspVel = 0f
    private var wheelSuspClock = 0f
    private var walkVelLeft = 0f
    private var walkVelFwd = 0f
    private var shiftHandTimer = 0f
    private var shiftFromPitch = 0f
    private var shiftFromRoll = 0f
    private var shiftTargetPitch = 0f
    private var shiftTargetRoll = 0f
    private var shiftCurPitch = 0f
    private var shiftCurRoll = 0f
    private var policeStopCooldown = 0f
    private var lastPoliceSirenActive = false
    private var exhaustBlackness = 0.08f
    private var exhaustIntensity = 0.22f
    private var leftStalkHandTimer = 0f
    private var rightSwitchHandTimer = 0f
    private var doorHandTimer = 0f
    private var hornHandTimer = 0f
    private var radioHandTimer = 0f
    private var autoClutchDipTimer = 0f
    private var dockAnimClock = 0f
    private var originDockDoorFrac = 1f
    private var destDockDoorFrac = 0f
    private val loadingDurationSec = 32f
    private var loadingElapsedSec = 0f
    private var loadingCompleted = false
    private val unloadingDurationSec = 28f
    private var unloadingElapsedSec = 0f
    private var unloadingCompleted = false
    private var hoodOpen = false
    private var hoodOpenAngleDeg = 0f
    private var weatherPhase = 0 // 0=SUNNY, 1=BUILDING_CLOUDS, 2=RAINING, 3=CLEARING
    private var weatherPhaseTimer = 0f
    private var weatherPhaseDur = 320f
    private var curCloudCoverage = 0.20f
    private var curRainIntensity = 0f
    private val weatherRng = kotlin.random.Random(2026)
    private val tollPaidSet = HashSet<Int>()
    private var tollBannerTimer = 0f
    private var tollBannerName = ""
    private var tollBannerFee = 0
    private var tollBarrierLiftFrac = 0f
    private val carTollStopTimers = FloatArray(128)
    private val carTollLastIdx = IntArray(128) { -1 }
    private var cruiseEnabled = false
    private var cruiseTargetKmh = 80f
    private var parkedTrailerX = 0f
    private var parkedTrailerY = 0f
    private var parkedTrailerZ = 0f
    private var parkedTrailerHeading = 0f
    private var parkedTrailerPitch = 0f
    private var trailerAttached = false
    private var hosesConnected = false
    private var landingGearTarget = 1f
    private var landingGearCur = 1f
    private var couplingPhase = TrailerCouplingPhase.DETACHED_AT_ORIGIN

    init {
        // Compute exact 1:1 origin factory warehouse dock #5 (localZ=+5.5m, right in front of the 28m open gate).
        // Warehouse prop sits at lat=+48.0m with local +X pointing OUTWARD toward the highway:
        //   outward (lx, lz) = (cos(h), -sin(h)), road-fwd (fx, fz) = (sin(h), cos(h)).
        // Rubber dock bumpers are at warehouse localX=-9.87m; trailer rear bumpers sit at localZ=-11.40m.
        // Putting kingpin at localX=+1.55m with yaw = h + PI/2 backs the trailer flush against the dock pointing OUTWARD!
        val originWhSample = roadWorld.sampleAtDistance(roadWorld.originBaySVal)
        val oH = originWhSample.headingRad
        val oLx = cos(oH); val oLz = -sin(oH)
        val oFx = sin(oH); val oFz = cos(oH)
        val oWhX = originWhSample.x - oLx * 48.0f
        val oWhZ = originWhSample.z - oLz * 48.0f
        val dockOutwardHeading = normalizeAngle(oH + (PI.toFloat() * 0.5f))

        parkedTrailerX = oWhX + oLx * 1.55f + oFx * 5.5f
        parkedTrailerY = originWhSample.y + 0.05f
        parkedTrailerZ = oWhZ + oLz * 1.55f + oFz * 5.5f
        parkedTrailerHeading = dockOutwardHeading
        parkedTrailerPitch = 0f

        // Spawn tractor directly ahead of the docked trailer facing outward toward the yard & open highway gate
        val tractorX = oWhX + oLx * 13.8f + oFx * 5.5f
        val tractorY = originWhSample.y + 0.05f
        val tractorZ = oWhZ + oLz * 13.8f + oFz * 5.5f
        val (tractorNearSample, tractorLat) = roadWorld.findNearestOnSpline(tractorX, tractorZ)
        smoothGroundY = tractorY
        smoothRearGroundY = parkedTrailerY

        // Same exact docked outward orientation for the destination factory drop-off bay (dock #5)
        val destWhSample = roadWorld.sampleAtDistance(roadWorld.destBaySVal)
        val dH = destWhSample.headingRad
        val dLx = cos(dH); val dLz = -sin(dH)
        val dFx = sin(dH); val dFz = cos(dH)
        val dWhX = destWhSample.x - dLx * 48.0f
        val dWhZ = destWhSample.z - dLz * 48.0f
        val dropX = dWhX + dLx * 1.55f + dFx * 5.5f
        val dropY = destWhSample.y + 0.06f
        val dropZ = dWhZ + dLz * 1.55f + dFz * 5.5f
        val dropHeading = normalizeAngle(dH + (PI.toFloat() * 0.5f))

        val initHitchX = tractorX - sin(dockOutwardHeading) * HighPolyGeom.HITCH_OFFSET_M
        val initHitchZ = tractorZ - cos(dockOutwardHeading) * HighPolyGeom.HITCH_OFFSET_M
        val initDist = kotlin.math.hypot((initHitchX - parkedTrailerX).toDouble(), (initHitchZ - parkedTrailerZ).toDouble()).toFloat()

        state = state.copy(
            distanceMeters = tractorNearSample.s,
            worldX = tractorX,
            worldY = tractorY,
            worldZ = tractorZ,
            lateralOffset = tractorLat,
            parkingBrakeEngaged = true,
            truckHeadingRad = dockOutwardHeading,
            trailerHeadingRad = parkedTrailerHeading,
            pitchRad = 0f,
            trailerPitchRad = parkedTrailerPitch,
            roadSlopeRad = tractorNearSample.slopeRad,
            cargoJobPhase = CargoJobPhase.TO_LOAD,
            hasCompanyBay = true,
            companyBayX = parkedTrailerX,
            companyBayY = parkedTrailerY + 0.02f,
            companyBayZ = parkedTrailerZ,
            companyBayHeadingRad = parkedTrailerHeading,
            dropBayX = dropX,
            dropBayY = dropY,
            dropBayZ = dropZ,
            dropBayHeadingRad = dropHeading,
            distanceToBayMeters = initDist,
            tractorToKingpinMeters = initDist,
            trailerAttached = false,
            trailerCouplingPhase = TrailerCouplingPhase.DETACHED_AT_ORIGIN,
            trailerWorldX = parkedTrailerX,
            trailerWorldY = parkedTrailerY,
            trailerWorldZ = parkedTrailerZ,
            landingGearDeployFrac = 1f,
            hosesConnected = false,
            loadingProgress = 0f,
            isLoadingActive = true,
            loadingCompleted = false,
            unloadingProgress = 0f,
            isUnloadingActive = false,
            unloadingCompleted = false,
            inspectionReport = "Cargando mercancía en ${roadWorld.route.originCompany} • Espera a que el montacargas llene el remolque"
        )
        seedYardTrucks()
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
        val resumedInTransit = sample.s > roadWorld.originBaySVal + 65f
        loadingCompleted = resumedInTransit
        loadingElapsedSec = if (resumedInTransit) loadingDurationSec else 0f
        unloadingCompleted = false
        unloadingElapsedSec = 0f
        trailerAttached = resumedInTransit
        hosesConnected = resumedInTransit
        landingGearCur = if (resumedInTransit) 0f else 1f
        landingGearTarget = landingGearCur
        couplingPhase = if (resumedInTransit) TrailerCouplingPhase.COUPLED_IN_TRANSIT else TrailerCouplingPhase.DETACHED_AT_ORIGIN
        if (resumedInTransit) {
            parkedTrailerX = worldX - sin(saved.truckHeadingRad) * HighPolyGeom.HITCH_OFFSET_M
            parkedTrailerY = groundY
            parkedTrailerZ = worldZ - cos(saved.truckHeadingRad) * HighPolyGeom.HITCH_OFFSET_M
            parkedTrailerHeading = saved.trailerHeadingRad
        }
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
            cargoJobPhase = if (resumedInTransit) CargoJobPhase.IN_TRANSIT else CargoJobPhase.TO_LOAD,
            trailerAttached = trailerAttached,
            trailerCouplingPhase = couplingPhase,
            trailerWorldX = parkedTrailerX,
            trailerWorldY = parkedTrailerY,
            trailerWorldZ = parkedTrailerZ,
            landingGearDeployFrac = landingGearCur,
            hosesConnected = hosesConnected,
            parkingBrakeEngaged = true,
            speedMs = 0f,
            speedKmh = 0f,
            cruiseControlEnabled = false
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
            car.trailerHeadingRad = car.headingRad
            car.trailerInitialized = true
            car.trailerYawOffsetRad = 0f
            car.trailerRollOffsetRad = 0f
            car.trailerRollVelRad = 0f
            car.trailerBounceY = 0f
            car.trailerBounceVelY = 0f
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
        rightSwitchHandTimer = 0.62f
        state = state.copy(
            headlightMode = next,
            headlightsOn = next == HeadlightMode.LOW || next == HeadlightMode.HIGH,
            rightSwitchHandTimer = rightSwitchHandTimer
        )
    }

    fun toggleHeadlights() {
        cycleHeadlightMode()
    }

    fun toggleFogLights() {
        rightSwitchHandTimer = 0.58f
        state = state.copy(fogLightsOn = !state.fogLightsOn, rightSwitchHandTimer = rightSwitchHandTimer)
    }

    fun toggleBeaconLights() {
        rightSwitchHandTimer = 0.58f
        state = state.copy(beaconLightsOn = !state.beaconLightsOn, rightSwitchHandTimer = rightSwitchHandTimer)
    }

    fun toggleCabDomeLight() {
        rightSwitchHandTimer = 0.54f
        state = state.copy(cabDomeLightOn = !state.cabDomeLightOn, rightSwitchHandTimer = rightSwitchHandTimer)
    }

    fun triggerRadioHand() {
        radioHandTimer = 0.72f
        state = state.copy(radioHandTimer = radioHandTimer)
    }

    fun cycleWiperMode() {
        val modes = WiperMode.entries
        val next = modes[(state.wiperMode.ordinal + 1) % modes.size]
        leftStalkHandTimer = 0.68f
        state = state.copy(
            wiperMode = next,
            wipersOn = next != WiperMode.OFF,
            leftStalkHandTimer = leftStalkHandTimer
        )
    }

    fun toggleWipers() {
        cycleWiperMode()
    }

    fun toggleHazards() {
        setBlinker(BlinkerState.HAZARDS)
    }

    fun toggleHood(callbacks: TruckAudioCallbacks?): Boolean {
        if (!hoodOpen && state.speedKmh > 6f) {
            state = state.copy(walkHintTimer = 2.2f, inspectionReport = "Detén el tráiler para abrir el cofre")
            return false
        }
        hoodOpen = !hoodOpen
        rightSwitchHandTimer = 0.65f
        callbacks?.onHoodToggle(hoodOpen)
        state = state.copy(
            hoodOpen = hoodOpen,
            rightSwitchHandTimer = rightSwitchHandTimer,
            walkHintTimer = 2.2f,
            inspectionReport = if (hoodOpen) "Cofre abierto • Revisa motor diésel" else "Cofre cerrado y asegurado"
        )
        return true
    }

    fun toggleCruiseControl(): Boolean {
        if (cruiseEnabled) {
            cruiseEnabled = false
            state = state.copy(cruiseControlEnabled = false, inspectionReport = "Control crucero desactivado")
            return false
        }
        if (!state.engineRunning || state.parkingBrakeEngaged || state.gear < 1 || state.speedKmh < 22f) {
            state = state.copy(walkHintTimer = 2.0f, inspectionReport = "Crucero requiere ≥22 km/h en marcha")
            return false
        }
        cruiseEnabled = true
        cruiseTargetKmh = state.speedKmh.coerceIn(25f, truckSpec.maxSpeedKmh)
        rightSwitchHandTimer = 0.55f
        state = state.copy(
            cruiseControlEnabled = true,
            cruiseTargetSpeedKmh = cruiseTargetKmh,
            rightSwitchHandTimer = rightSwitchHandTimer,
            walkHintTimer = 2.0f,
            inspectionReport = "Crucero fijado a ${cruiseTargetKmh.roundToInt()} km/h"
        )
        return true
    }

    fun adjustCruiseSpeed(deltaKmh: Float) {
        if (!cruiseEnabled) return
        cruiseTargetKmh = (cruiseTargetKmh + deltaKmh).coerceIn(25f, truckSpec.maxSpeedKmh)
        state = state.copy(cruiseTargetSpeedKmh = cruiseTargetKmh)
    }

    fun connectHosesAndCouple(callbacks: TruckAudioCallbacks?): Boolean {
        if (state.walkPhase != WalkPhase.WALKING_INSPECT) return false
        if (couplingPhase != TrailerCouplingPhase.ALIGNED_FOR_COUPLING) return false
        if (!loadingCompleted) {
            val pct = ((loadingElapsedSec / loadingDurationSec) * 100f).roundToInt().coerceIn(0, 99)
            state = state.copy(inspectionReport = "Espera a que terminen de llenar el remolque ($pct%)")
            return false
        }
        hosesConnected = true
        trailerAttached = true
        couplingPhase = TrailerCouplingPhase.HOSES_CONNECTED_GEAR_DOWN
        val hitchX = state.worldX - sin(state.truckHeadingRad) * HighPolyGeom.HITCH_OFFSET_M
        val hitchZ = state.worldZ - cos(state.truckHeadingRad) * HighPolyGeom.HITCH_OFFSET_M
        parkedTrailerX = hitchX
        parkedTrailerY = state.worldY
        parkedTrailerZ = hitchZ
        callbacks?.onAirBrakeExhaust(0.75f)
        callbacks?.onCargoAction()
        state = state.copy(
            trailerAttached = true,
            hosesConnected = true,
            trailerCouplingPhase = couplingPhase,
            trailerWorldX = hitchX,
            trailerWorldY = state.worldY,
            trailerWorldZ = hitchZ,
            inspectionReport = "Quinta rueda y mangueras conectadas • Ahora sube las patas"
        )
        return true
    }

    fun raiseLandingGear(callbacks: TruckAudioCallbacks?): Boolean {
        if (state.walkPhase != WalkPhase.WALKING_INSPECT) return false
        if (couplingPhase != TrailerCouplingPhase.HOSES_CONNECTED_GEAR_DOWN) return false
        if (!loadingCompleted) {
            val pct = ((loadingElapsedSec / loadingDurationSec) * 100f).roundToInt().coerceIn(0, 99)
            state = state.copy(inspectionReport = "Aún están cargando ($pct%) • Espera para subir patas")
            return false
        }
        landingGearTarget = 0f
        couplingPhase = TrailerCouplingPhase.COUPLED_IN_TRANSIT
        callbacks?.onGearShift()
        callbacks?.onCargoAction()
        state = state.copy(
            trailerCouplingPhase = couplingPhase,
            cargoJobPhase = CargoJobPhase.IN_TRANSIT,
            inspectionReport = "¡Patas arriba! Sube al camión y sal a ${roadWorld.route.destinationCity}"
        )
        return true
    }

    fun lowerLandingGear(callbacks: TruckAudioCallbacks?): Boolean {
        if (state.walkPhase != WalkPhase.WALKING_INSPECT) return false
        if (couplingPhase != TrailerCouplingPhase.PARKED_IN_DROP_BAY) return false
        landingGearTarget = 1f
        couplingPhase = TrailerCouplingPhase.GEAR_DOWN_NEEDS_UNCOUPLE
        callbacks?.onGearShift()
        state = state.copy(
            trailerCouplingPhase = couplingPhase,
            inspectionReport = if (unloadingCompleted) {
                "Patas abajo • Ahora desconecta mangueras y desengancha"
            } else {
                val pct = ((unloadingElapsedSec / unloadingDurationSec) * 100f).roundToInt().coerceIn(0, 99)
                "Patas abajo • Descargando mercancía ($pct%), espera para desenganchar"
            }
        )
        return true
    }

    fun disconnectHosesAndUncouple(callbacks: TruckAudioCallbacks?): Boolean {
        if (state.walkPhase != WalkPhase.WALKING_INSPECT) return false
        if (couplingPhase != TrailerCouplingPhase.GEAR_DOWN_NEEDS_UNCOUPLE) return false
        if (!unloadingCompleted) {
            val pct = ((unloadingElapsedSec / unloadingDurationSec) * 100f).roundToInt().coerceIn(0, 99)
            state = state.copy(inspectionReport = "Espera a que el montacargas descargue el remolque ($pct%)")
            return false
        }
        hosesConnected = false
        trailerAttached = false
        couplingPhase = TrailerCouplingPhase.DELIVERED
        parkedTrailerX = state.worldX - sin(state.truckHeadingRad) * HighPolyGeom.HITCH_OFFSET_M
        parkedTrailerY = state.worldY
        parkedTrailerZ = state.worldZ - cos(state.truckHeadingRad) * HighPolyGeom.HITCH_OFFSET_M
        parkedTrailerHeading = state.trailerHeadingRad
        parkedTrailerPitch = state.trailerPitchRad
        callbacks?.onAirBrakeExhaust(0.95f)
        callbacks?.onCargoAction()
        state = state.copy(
            trailerAttached = false,
            hosesConnected = false,
            trailerCouplingPhase = couplingPhase,
            cargoJobPhase = CargoJobPhase.COMPLETED,
            deliveryCompleted = true,
            parkingBrakeEngaged = true,
            inspectionReport = "¡Entrega completada en ${roadWorld.route.destinationCompany}!"
        )
        return true
    }

    fun jumpToFifthWheel(): Boolean {
        if (state.walkPhase != WalkPhase.WALKING_INSPECT) return false
        state = state.copy(
            walkerOffsetLeft = 2.05f,
            walkerOffsetForward = -2.45f,
            walkerYawDeg = 92f,
            inspectionReport = "Zona de quinta rueda, mangueras y patas del remolque"
        )
        return true
    }

    fun performCargoAction(callbacks: TruckAudioCallbacks?): Boolean {
        return when (couplingPhase) {
            TrailerCouplingPhase.ALIGNED_FOR_COUPLING -> {
                if (state.walkPhase == WalkPhase.WALKING_INSPECT) connectHosesAndCouple(callbacks)
                else startExitTruck(callbacks)
            }
            TrailerCouplingPhase.HOSES_CONNECTED_GEAR_DOWN -> {
                if (state.walkPhase == WalkPhase.WALKING_INSPECT) raiseLandingGear(callbacks)
                else startExitTruck(callbacks)
            }
            TrailerCouplingPhase.PARKED_IN_DROP_BAY -> {
                if (state.walkPhase == WalkPhase.WALKING_INSPECT) lowerLandingGear(callbacks)
                else startExitTruck(callbacks)
            }
            TrailerCouplingPhase.GEAR_DOWN_NEEDS_UNCOUPLE -> {
                if (state.walkPhase == WalkPhase.WALKING_INSPECT) disconnectHosesAndUncouple(callbacks)
                else startExitTruck(callbacks)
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
        rightSwitchHandTimer = 0.62f
        state = state.copy(parkingBrakeEngaged = next, springBrakeLocked = false, rightSwitchHandTimer = rightSwitchHandTimer)
        callbacks?.onParkingBrakeToggle(next)
    }

    fun toggleEngineIgnition(callbacks: TruckAudioCallbacks?) {
        if (state.sleepPhase != SleepPhase.NONE) return
        rightSwitchHandTimer = 0.70f
        if (state.engineRunning || crankTimer > 0f) {
            val wasRunning = state.engineRunning
            crankTimer = 0f
            catchVibTimer = 0f
            if (wasRunning) stopVibTimer = 0.72f
            state = state.copy(engineRunning = false, engineCranking = false, turboBoostPsi = 0f, rightSwitchHandTimer = rightSwitchHandTimer)
            callbacks?.onEngineStop()
        } else {
            if (state.fuelPercent <= 0.1f) {
                state = state.copy(walkHintTimer = 2.2f, inspectionReport = "¡Sin diésel! Para en gasolinera")
                return
            }
            crankTimer = 1.55f
            stopVibTimer = 0f
            state = state.copy(engineCranking = true, rightSwitchHandTimer = rightSwitchHandTimer)
            callbacks?.onEngineCrank()
        }
    }

    /** Computes realistic diesel block & cab mount vibration for cranking, catch jolt, shutdown shudder & idle tremor. */
    private fun stepEngineVibration(
        dt: Float,
        engineRunningNow: Boolean,
        engineCrankingNow: Boolean,
        rpm: Float,
        throttle: Float
    ) {
        engineVibClock += dt
        if (catchVibTimer > 0f) catchVibTimer = (catchVibTimer - dt).coerceAtLeast(0f)
        if (stopVibTimer > 0f) stopVibTimer = (stopVibTimer - dt).coerceAtLeast(0f)

        var vy = 0f
        var vRoll = 0f
        var vPitch = 0f
        val t = engineVibClock

        if (engineCrankingNow) {
            // Heavy accelerating 24V starter crank chug-chug-chug!
            val p = (1f - crankTimer / 1.55f).coerceIn(0f, 1f)
            val freq = 3.2f + p * 3.0f
            val ph = t * freq * 2f * PI.toFloat()
            val pulse = (sin(ph) * 0.65f + sin(ph * 2f + 0.5f) * 0.35f)
            vy = pulse * 0.0145f
            vRoll = sin(ph * 0.96f + 0.8f) * 0.0112f
            vPitch = cos(ph * 1.15f) * 0.0062f
        } else if (stopVibTimer > 0f) {
            // Deep decaying diesel compression shutdown shudder settling to dead still
            val env = (stopVibTimer / 0.72f).coerceIn(0f, 1f)
            val env2 = env * env
            val freq = 4.5f + env * 5.2f
            val ph = t * freq * 2f * PI.toFloat()
            vy = sin(ph) * 0.0160f * env2
            vRoll = sin(ph * 0.88f + 0.6f) * 0.0135f * env2
            vPitch = cos(ph * 1.1f) * 0.0069f * env2
        } else if (engineRunningNow) {
            // Very gentle steady diesel idle tremor after startup (calm & settled, never jittery!)
            val rpmNorm = ((rpm - 580f) / 1400f).coerceIn(0f, 1f)
            val idleAmt = (1f - rpmNorm * 0.65f) + throttle * 0.18f
            val fireHz = ((rpm / 60f) * 0.5f).coerceIn(7f, 16f)
            val ph = t * fireHz * 2f * PI.toFloat()
            vy = (sin(ph) * 0.68f + sin(ph * 1.57f + 0.9f) * 0.32f) * 0.0014f * idleAmt
            vRoll = (sin(ph * 0.73f + 0.4f) * 0.7f + cos(ph * 1.13f) * 0.3f) * 0.0009f * idleAmt
            vPitch = sin(ph * 0.91f + 1.2f) * 0.0005f * idleAmt
        }

        if (catchVibTimer > 0f) {
            // Crisp short ignition catch torque kick that smoothly settles out
            val env = (catchVibTimer / 0.55f).coerceIn(0f, 1f)
            val env3 = env * env * env
            val kick = sin((1f - env) * PI.toFloat() * 3.0f) * env3
            val rollKick = sin((1f - env) * PI.toFloat() * 2.2f) * env * env
            vy += kick * 0.0138f
            vRoll += rollKick * 0.0102f
            vPitch += kick * 0.0050f
        }

        val blend = min(1f, dt * 32f)
        curVibY += (vy - curVibY) * blend
        curVibRoll += (vRoll - curVibRoll) * blend
        curVibPitch += (vPitch - curVibPitch) * blend
    }

    fun setBlinker(target: BlinkerState) {
        val next = if (state.blinkerState == target) BlinkerState.OFF else target
        leftStalkHandTimer = 0.70f
        state = state.copy(blinkerState = next, leftStalkHandTimer = leftStalkHandTimer)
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
        enterStartLeft = state.walkerOffsetLeft
        enterStartFwd = state.walkerOffsetForward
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

    private fun beginHandGatedShift(targetGear: Int) {
        val (tPitch, tRoll) = shifterAnglesForGear(targetGear)
        shiftFromPitch = shiftCurPitch
        shiftFromRoll = shiftCurRoll
        shiftTargetPitch = tPitch
        shiftTargetRoll = tRoll
        shiftHandTimer = 0.90f
    }

    fun shiftUp(mode: TransmissionMode, clutchInput: Float, callbacks: TruckAudioCallbacks?) {
        val next = (state.gear + 1).coerceAtMost(truckSpec.gearCount)
        if (next != state.gear) {
            if (!canShift(mode, clutchInput, next)) {
                state = state.copy(clutchWarningTimer = 1.6f)
                callbacks?.onGearGrind()
                return
            }
            beginHandGatedShift(next)
            state = state.copy(gear = next, clutchWarningTimer = 0f)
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
            beginHandGatedShift(next)
            state = state.copy(gear = next, clutchWarningTimer = 0f)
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
            beginHandGatedShift(clamped)
            state = state.copy(gear = clamped, clutchWarningTimer = 0f)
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
                catchVibTimer = 0.55f
                callbacks?.onEngineCatch()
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

        val (nearSample, currentLat) = roadWorld.findNearestOnSpline(s.worldX, s.worldZ, s.distanceMeters)
        val effClutch = if (controls.transmissionMode == TransmissionMode.MANUAL_CLUTCH) {
            clutchInput.coerceIn(0f, 1f)
        } else 0f
        val clutchEngagement = (1f - effClutch).coerceIn(0f, 1f)

        // 1. Automatic continuous Day / Afternoon / Night cycle & realistic weather state machine
        weatherClock += dt
        val (rain, fog, baseTod, cloudCov) = computeWeather(s.weatherMode, dynamicWeatherEnabled, s.progressFraction, weatherClock, dt)
        val tod = (baseTod + sleepTimeOffset) % 1.0f
        val manualHeadlightsOn = s.headlightMode == HeadlightMode.LOW || s.headlightMode == HeadlightMode.HIGH

        // Hand action timers decay smoothly
        leftStalkHandTimer = (leftStalkHandTimer - dt).coerceAtLeast(0f)
        rightSwitchHandTimer = (rightSwitchHandTimer - dt).coerceAtLeast(0f)
        doorHandTimer = (doorHandTimer - dt).coerceAtLeast(0f)
        hornHandTimer = if (hornActive) 0.35f else (hornHandTimer - dt).coerceAtLeast(0f)
        radioHandTimer = (radioHandTimer - dt).coerceAtLeast(0f)
        autoClutchDipTimer = (autoClutchDipTimer - dt).coerceAtLeast(0f)
        dockAnimClock = (dockAnimClock + dt) % 1000f
        if (hoodOpen && abs(s.speedKmh) > 10f) {
            hoodOpen = false
            callbacks?.onHoodToggle(false)
        }
        val targetHoodAng = if (hoodOpen) 68f else 0f
        hoodOpenAngleDeg += (targetHoodAng - hoodOpenAngleDeg) * min(1f, dt * 4.5f)

        // 2. Smooth steering with independent turn-in & return-to-center sensitivity
        val speedFactor = (1f - (abs(s.speedMs) / 40f) * 0.35f).coerceIn(0.55f, 1.0f)
        val returningToCenter = abs(steerTargetNorm) < 0.04f && abs(s.steeringAngleNorm) > 0.01f
        val steerRate = if (returningToCenter) {
            3.2f * controls.steeringReturnSpeed.coerceIn(0.4f, 2.2f)
        } else {
            3.4f * controls.steeringSensitivity.coerceIn(0.4f, 2.2f)
        }
        val newSteer = moveToward(s.steeringAngleNorm, steerTargetNorm.coerceIn(-1f, 1f) * speedFactor, steerRate * dt)

        // Apply pedal sensitivity curve to throttle & brake + Cruise Control controller
        val pedalSens = controls.pedalSensitivity.coerceIn(0.5f, 1.8f)
        val rawThrottle = if (s.policeStopActive) 0f else (throttleInput.coerceIn(0f, 1f).pow(1f / pedalSens)).coerceIn(0f, 1f)
        val scaledBrakeInput = if (s.policeStopActive) 0.72f else (brakeInput.coerceIn(0f, 1f).pow(1f / pedalSens)).coerceIn(0f, 1f)

        // Auto-disengage cruise control on brake, parking brake, engine off, reverse, police stop or very low speed
        if (cruiseEnabled && (scaledBrakeInput > 0.08f || s.parkingBrakeEngaged || !engineRunningNow || s.gear < 1 || s.policeStopActive || abs(s.speedKmh) < 14f)) {
            cruiseEnabled = false
        }
        val cruiseThrottle = if (cruiseEnabled && rawThrottle < 0.05f) {
            val errKmh = cruiseTargetKmh - s.speedKmh
            (0.24f + errKmh * 0.085f).coerceIn(0f, 1f)
        } else 0f
        val scaledThrottleInput = max(rawThrottle, cruiseThrottle)

        // 3. Dual Air Brake Tanks (0..126 PSI)
        var airPrimary = s.primaryAirPsi
        var airSecondary = s.secondaryAirPsi
        val brakingNow = scaledBrakeInput > 0.06f

        if (brakingNow && !prevBrakePressed) {
            airPrimary = (airPrimary - 1.4f).coerceAtLeast(0f)
            airSecondary = (airSecondary - 1.1f).coerceAtLeast(0f)
            if (airPrimary > 12f) {
                callbacks?.onAirBrakeExhaust(0.56f * brakeInput.coerceIn(0.55f, 1.0f))
            }
        }
        if (brakingNow) {
            val bleed = (1.55f * brakeInput) * dt
            airPrimary = (airPrimary - bleed).coerceAtLeast(0f)
            airSecondary = (airSecondary - bleed * 0.85f).coerceAtLeast(0f)
        }
        if (!brakingNow && prevBrakePressed) {
            if (airPrimary > 10f) {
                callbacks?.onAirBrakeExhaust(1.0f)
            }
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
        val totalMassKg = truckSpec.chassisMassKg + if (trailerAttached) trailerType.cargoMassKg else 0f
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
                    shiftCooldown = 0.62f
                    autoClutchDipTimer = 0.30f
                    beginHandGatedShift(gear)
                    callbacks?.onAutoShiftClutchSpace(isUpshift = true)
                } else if (estRpm < 1020f && gear > 1) {
                    gear -= 1
                    shiftCooldown = 0.54f
                    autoClutchDipTimer = 0.25f
                    beginHandGatedShift(gear)
                    callbacks?.onAutoShiftClutchSpace(isUpshift = false)
                }
            }
        }

        val autoClutchSpaceFactor = if (autoClutchDipTimer > 0.06f) 0.18f else if (autoClutchDipTimer > 0f) 0.58f else 1.0f
        val wheelRpm = computeWheelRpm(absSpeed, abs(gear).coerceAtLeast(1), truckSpec.gearCount)
        val freeRevRpm = 680f + effThrottle * 1480f
        val targetRpm = when {
            engineCrankingNow -> 230f
            !engineRunningNow -> if (gear != 0 && clutchEngagement > 0.5f) (wheelRpm * 0.4f).coerceAtLeast(0f) else 0f
            gear == 0 -> freeRevRpm
            autoClutchDipTimer > 0.10f -> max(680f, wheelRpm * 0.78f)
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
        val engineTorque = if (engineRunningNow) maxTorqueNm * torqueFactor * effThrottle * clutchEngagement * autoClutchSpaceFactor else 0f
        val loadingBlocksDeparture = !loadingCompleted &&
            couplingPhase != TrailerCouplingPhase.COUPLED_IN_TRANSIT &&
            couplingPhase != TrailerCouplingPhase.DELIVERED &&
            abs(nearSample.s - roadWorld.originBaySVal) <= 140f
        val driveForce = if (!engineRunningNow || gear == 0 || parkingEngaged || clutchEngagement < 0.05f || (loadingBlocksDeparture && gear >= 1)) {
            0f
        } else {
            val rawForce = (engineTorque * gearRatio * finalDrive * 0.90f) / wheelRadius
            val powerCap = if (absSpeed > 2f) (maxPowerWatts * effThrottle * clutchEngagement * autoClutchSpaceFactor) / absSpeed else rawForce
            val capped = min(abs(rawForce), abs(powerCap).coerceAtLeast(12000f))
            if (gear < 0) -capped else capped
        }

        val headingAlign = cos(s.truckHeadingRad - nearSample.headingRad)
        val effectiveSlope = nearSample.slopeRad * headingAlign
        val gravityForce = -totalMassKg * 9.81f * sin(effectiveSlope)

        val curOnPad = roadWorld.isInsideGasStationPad(nearSample.s, currentLat) ||
            roadWorld.isInsideCompanyYardPad(nearSample.s, currentLat)
        val offRoad = !curOnPad && abs(currentLat) > 7.42f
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
        if (loadingBlocksDeparture && nextSpeedMs > 0f) {
            nextSpeedMs = 0f
        } else if (loadingBlocksDeparture) {
            nextSpeedMs = nextSpeedMs.coerceAtLeast(-2.8f)
        }

        // 5. TRUE FREE-ROAM 3D VEHICLE KINEMATICS
        val steerAngleRad = newSteer * 0.52f
        val wheelbase = 6.2f
        val yawDelta = -(nextSpeedMs / wheelbase) * sin(steerAngleRad) * dt
        val nextHeading = normalizeAngle(s.truckHeadingRad + yawDelta)

        var nextX = s.worldX + sin(nextHeading) * nextSpeedMs * dt
        var nextZ = s.worldZ + cos(nextHeading) * nextSpeedMs * dt

        val (updatedSample, updatedLat) = roadWorld.findNearestOnSpline(nextX, nextZ, s.distanceMeters)
        val clampedLat = updatedLat.coerceIn(-85f, 85f)
        if (abs(updatedLat) > 85f) {
            val rx = -cos(updatedSample.headingRad)
            val rz = sin(updatedSample.headingRad)
            nextX = updatedSample.x + rx * clampedLat
            nextZ = updatedSample.z + rz * clampedLat
        }

        val onPad = roadWorld.isInsideGasStationPad(updatedSample.s, clampedLat) ||
            roadWorld.isInsideCompanyYardPad(updatedSample.s, clampedLat)
        val rawOffAbs = abs(clampedLat)
        val (shoulderDropY, shoulderSlopeMag) = if (onPad || rawOffAbs <= 7.40f) {
            0.04f to 0f
        } else if (rawOffAbs <= 7.65f) {
            // Crisp 12 cm drop-off right at the exact edge of the asphalt (±7.40m)
            val t = ((rawOffAbs - 7.40f) / 0.25f).coerceIn(0f, 1f)
            val sm = t * t * (3f - 2f * t)
            (0.04f - sm * 0.12f) to (0.14f * t + 0.06f)
        } else if (rawOffAbs <= 10.20f) {
            val t = ((rawOffAbs - 7.65f) / 2.55f).coerceIn(0f, 1f)
            val sm = t * t * (3f - 2f * t)
            (-0.08f - sm * 0.36f) to (0.12f * sin(t * PI.toFloat()).coerceAtLeast(0.45f))
        } else if (rawOffAbs <= 28.0f) {
            val t = ((rawOffAbs - 10.20f) / 17.8f).coerceIn(0f, 1f)
            (-0.44f - t * 1.04f) to 0.068f
        } else {
            val t = ((rawOffAbs - 28.0f) / 22.0f).coerceIn(0f, 1f)
            (-1.48f - t * 0.36f) to 0.020f
        }
        val rawGroundY = updatedSample.y + shoulderDropY
        // Lock tractor elevation smoothly to the C1 Hermite road + sloped dirt shoulder/embankment profile
        val groundY = rawGroundY
        smoothGroundY = groundY

        val trailerWheelbase = 11.5f
        val headingDiff = normalizeAngle(nextHeading - s.trailerHeadingRad)
        val trailerHeading = if (trailerAttached) {
            normalizeAngle(
                s.trailerHeadingRad + (nextSpeedMs / trailerWheelbase) * sin(headingDiff) * dt * 2.1f
            )
        } else parkedTrailerHeading

        // Exact road-hugging trailer pitch from kingpin height to rear tandem wheel road contact!
        val hitchX = nextX - sin(nextHeading) * HighPolyGeom.HITCH_OFFSET_M
        val hitchZ = nextZ - cos(nextHeading) * HighPolyGeom.HITCH_OFFSET_M
        val rearTandemX = hitchX - sin(trailerHeading) * 9.7f
        val rearTandemZ = hitchZ - cos(trailerHeading) * 9.7f
        val (rearSample, rearLat) = roadWorld.findNearestOnSpline(rearTandemX, rearTandemZ, (updatedSample.s - 12f).coerceAtLeast(0f))
        val rearOnPad = roadWorld.isInsideGasStationPad(rearSample.s, rearLat) ||
            roadWorld.isInsideCompanyYardPad(rearSample.s, rearLat)
        val rearAbs = abs(rearLat)
        val (rearDropY, rearSlopeMag) = if (rearOnPad || rearAbs <= 7.40f) {
            0.04f to 0f
        } else if (rearAbs <= 7.65f) {
            val t = ((rearAbs - 7.40f) / 0.25f).coerceIn(0f, 1f)
            val sm = t * t * (3f - 2f * t)
            (0.04f - sm * 0.12f) to (0.14f * t + 0.06f)
        } else if (rearAbs <= 10.20f) {
            val t = ((rearAbs - 7.65f) / 2.55f).coerceIn(0f, 1f)
            val sm = t * t * (3f - 2f * t)
            (-0.08f - sm * 0.36f) to (0.12f * sin(t * PI.toFloat()).coerceAtLeast(0.45f))
        } else if (rearAbs <= 28.0f) {
            val t = ((rearAbs - 10.20f) / 17.8f).coerceIn(0f, 1f)
            (-0.44f - t * 1.04f) to 0.068f
        } else {
            val t = ((rearAbs - 28.0f) / 22.0f).coerceIn(0f, 1f)
            (-1.48f - t * 0.36f) to 0.020f
        }
        val rawRearGroundY = rearSample.y + rearDropY
        val rearGroundY = rawRearGroundY
        smoothRearGroundY = rearGroundY

        // Side-specific road pothole feel: ONLY the wheel side (left or right) that hits the pothole dips & thuds!
        val absNowMs = abs(nextSpeedMs)
        val wheelTrackHalf = 1.12f
        val leftTrackLat = clampedLat - wheelTrackHalf * headingAlign
        val rightTrackLat = clampedLat + wheelTrackHalf * headingAlign
        if (!onPad && absNowMs > 1.8f && abs(updatedSample.s - lastBumpS) > 3.6f) {
            for (k in roadWorld.roadImperfections.indices) {
                val imp = roadWorld.roadImperfections[k]
                if (abs(imp.s - updatedSample.s) < imp.radius + 1.15f) {
                    val hitRadius = imp.radius * 0.78f + 0.28f
                    val dLeft = abs(imp.laneOffset - leftTrackLat)
                    val dRight = abs(imp.laneOffset - rightTrackLat)
                    val leftHit = dLeft <= hitRadius
                    val rightHit = dRight <= hitRadius
                    if (leftHit || rightHit) {
                        val speedScale = (absNowMs / 22f).coerceIn(0.32f, 1.0f)
                        val intensity = when (imp.kind) {
                            RoadImperfectionKind.POTHOLE -> 0.85f * speedScale
                            RoadImperfectionKind.SAND_SPILL -> 0.24f * speedScale
                            RoadImperfectionKind.ASPHALT_PATCH -> 0.16f * speedScale
                            RoadImperfectionKind.OIL_STREAK -> 0f
                        }
                        if (intensity > 0.08f) {
                            lastBumpS = updatedSample.s
                            // Positive rollRad tips RIGHT down; negative rollRad tips LEFT down!
                            when {
                                leftHit && !rightHit -> potholeRollVel -= intensity * 0.62f
                                rightHit && !leftHit -> potholeRollVel += intensity * 0.62f
                                abs(dLeft - dRight) > 0.18f -> {
                                    if (dLeft < dRight) potholeRollVel -= intensity * 0.56f
                                    else potholeRollVel += intensity * 0.56f
                                }
                            }
                            if (imp.kind == RoadImperfectionKind.POTHOLE) {
                                callbacks?.onRoadBump(intensity)
                            }
                        }
                        break
                    }
                }
            }
        }
        if (trailerAttached && !rearOnPad && absNowMs > 1.8f && abs(rearSample.s - lastTrailerBumpS) > 3.6f) {
            val trLeftLat = rearLat - wheelTrackHalf * headingAlign
            val trRightLat = rearLat + wheelTrackHalf * headingAlign
            for (k in roadWorld.roadImperfections.indices) {
                val imp = roadWorld.roadImperfections[k]
                if (abs(imp.s - rearSample.s) < imp.radius + 1.25f) {
                    val hitRadius = imp.radius * 0.78f + 0.28f
                    val dLeft = abs(imp.laneOffset - trLeftLat)
                    val dRight = abs(imp.laneOffset - trRightLat)
                    val leftHit = dLeft <= hitRadius
                    val rightHit = dRight <= hitRadius
                    if (leftHit || rightHit) {
                        val speedScale = (absNowMs / 22f).coerceIn(0.32f, 1.0f)
                        val intensity = when (imp.kind) {
                            RoadImperfectionKind.POTHOLE -> 0.68f * speedScale
                            RoadImperfectionKind.SAND_SPILL -> 0.18f * speedScale
                            else -> 0f
                        }
                        if (intensity > 0.08f) {
                            lastTrailerBumpS = rearSample.s
                            when {
                                leftHit && !rightHit -> trailerPotholeRollVel -= intensity * 0.48f
                                rightHit && !leftHit -> trailerPotholeRollVel += intensity * 0.48f
                                abs(dLeft - dRight) > 0.18f -> {
                                    if (dLeft < dRight) trailerPotholeRollVel -= intensity * 0.42f
                                    else trailerPotholeRollVel += intensity * 0.42f
                                }
                            }
                        }
                        break
                    }
                }
            }
        }
        // Fast critically-damped lateral roll springs strictly for single-side pothole dips (zero vertical jump!)
        potholeRollVel += (-potholeRollOffset * 92f - potholeRollVel * 12.5f) * dt
        potholeRollOffset = (potholeRollOffset + potholeRollVel * dt).coerceIn(-0.048f, 0.048f)
        trailerPotholeRollVel += (-trailerPotholeRollOffset * 72f - trailerPotholeRollVel * 10.5f) * dt
        trailerPotholeRollOffset = (trailerPotholeRollOffset + trailerPotholeRollVel * dt).coerceIn(-0.042f, 0.042f)

        val isEuroRig = truckSpec.hoodStyle == com.example.data.HoodStyle.EURO_COE_SCANYO ||
            truckSpec.hoodStyle == com.example.data.HoodStyle.EURO_COE_FH16 ||
            truckSpec.hoodStyle == com.example.data.HoodStyle.EURO_COE_ACTROS ||
            truckSpec.hoodStyle == com.example.data.HoodStyle.EURO_COE_MANO ||
            truckSpec.hoodStyle == com.example.data.HoodStyle.EURO_COE_DAFO
        // Keep vertical suspension offsets locked to zero so wheels and trailer stay 100% glued to asphalt
        suspVelY = 0f
        suspY = 0f
        trailerSuspVelY = 0f
        trailerSuspY = 0f

        // 6. ADVANCED TRAFFIC AI (ZERO SIDEWAYS SKATING: velocity-coupled steering + exact heading!)
        var bumpTimer = (s.collisionBumpTimer - dt).coerceAtLeast(0f)
        var damagePct = s.damagePercent
        val traffic = roadWorld.traffic

        // 6a. Pairwise AI-to-AI solid collision detection across BOTH Tractors AND full Articulated 12m Trailers (highway & yard!)
        for (i in traffic.indices) {
            val a = traffic[i]
            val aX: Float
            val aZ: Float
            if (a.yardState != 0) {
                aX = a.yardX; aZ = a.yardZ
                val dxP = aX - updatedSample.x
                val dzP = aZ - updatedSample.z
                if (dxP * dxP + dzP * dzP > 360f * 360f) continue
            } else {
                if (abs(a.s - updatedSample.s) > 360f) continue
                roadWorld.sampleInto(a.s, carSampleScratch)
                aX = carSampleScratch.x - cos(carSampleScratch.headingRad) * a.laneOffset
                aZ = carSampleScratch.z + sin(carSampleScratch.headingRad) * a.laneOffset
            }
            val aLen = vehicleCollisionLength(a.type) * 0.5f
            val aWid = if (a.type == TrafficVehicleType.SEDAN) 0.98f else 1.24f
            val aTrYaw = a.headingRad + a.trailerYawOffsetRad
            val aTrX = aX - sin(a.headingRad) * 1.45f - sin(aTrYaw) * 4.5f
            val aTrZ = aZ - cos(a.headingRad) * 1.45f - cos(aTrYaw) * 4.5f

            for (j in i + 1 until traffic.size) {
                val b = traffic[j]
                // Skip collision only if both vehicles are parked far from each other at different factories
                if (a.yardState != 0 && b.yardState != 0 && a.yardIsOrigin != b.yardIsOrigin) continue
                if (a.yardState == 0 && b.yardState == 0 && abs(b.s - a.s) > 28f) continue

                val bX: Float
                val bZ: Float
                val bRoadHeading: Float
                if (b.yardState != 0) {
                    bX = b.yardX; bZ = b.yardZ; bRoadHeading = b.headingRad
                } else {
                    roadWorld.sampleInto(b.s, carSampleScratch)
                    bRoadHeading = carSampleScratch.headingRad
                    bX = carSampleScratch.x - cos(bRoadHeading) * b.laneOffset
                    bZ = carSampleScratch.z + sin(bRoadHeading) * b.laneOffset
                }
                val broadDx = bX - aX
                val broadDz = bZ - aZ
                if (broadDx * broadDx + broadDz * broadDz > 26f * 26f) continue

                val bLen = vehicleCollisionLength(b.type) * 0.5f
                val bWid = if (b.type == TrafficVehicleType.SEDAN) 0.98f else 1.24f
                val bTrYaw = b.headingRad + b.trailerYawOffsetRad
                val bTrX = bX - sin(b.headingRad) * 1.45f - sin(bTrYaw) * 4.5f
                val bTrZ = bZ - cos(b.headingRad) * 1.45f - cos(bTrYaw) * 4.5f

                // Test all 4 body combinations: Tractor-Tractor, Tractor-Trailer, Trailer-Tractor, Trailer-Trailer!
                var mtv = resolveBoxOverlap(aX, aZ, aLen, aWid, bX, bZ, b.headingRad, bLen, bWid)
                var hitAOnTrailer = false
                var hitBOnTrailer = false
                if (mtv == null && b.type == TrafficVehicleType.TRAILER_TRUCK) {
                    mtv = resolveBoxOverlap(aX, aZ, aLen, aWid, bTrX, bTrZ, bTrYaw, 5.75f, 1.30f)
                    if (mtv != null) hitBOnTrailer = true
                }
                if (mtv == null && a.type == TrafficVehicleType.TRAILER_TRUCK) {
                    mtv = resolveBoxOverlap(aTrX, aTrZ, 5.75f, 1.30f, bX, bZ, b.headingRad, bLen, bWid)
                    if (mtv != null) hitAOnTrailer = true
                }
                if (mtv == null && a.type == TrafficVehicleType.TRAILER_TRUCK && b.type == TrafficVehicleType.TRAILER_TRUCK) {
                    mtv = resolveBoxOverlap(aTrX, aTrZ, 5.75f, 1.30f, bTrX, bTrZ, bTrYaw, 5.75f, 1.30f)
                    if (mtv != null) {
                        hitAOnTrailer = true
                        hitBOnTrailer = true
                    }
                }

                if (mtv != null) {
                    val (pushX, pushZ) = mtv
                    val mA = vehicleMassRatio(a.type)
                    val mB = vehicleMassRatio(b.type)
                    val invSum = 1f / (mA + mB)
                    val shareA = mB * invSum
                    val shareB = mA * invSum

                    if (a.yardState != 0) {
                        a.yardX += pushX * shareA
                        a.yardZ += pushZ * shareA
                    } else {
                        roadWorld.sampleInto(a.s, carSampleScratch)
                        val afx = sin(carSampleScratch.headingRad)
                        val afz = cos(carSampleScratch.headingRad)
                        val arx = -cos(carSampleScratch.headingRad)
                        val arz = sin(carSampleScratch.headingRad)
                        a.s = (a.s + (pushX * afx + pushZ * afz) * shareA).coerceIn(20f, roadWorld.totalLength - 20f)
                        a.laneOffset = (a.laneOffset + (pushX * arx + pushZ * arz) * shareA).coerceIn(-16f, 48f)
                    }
                    if (b.yardState != 0) {
                        b.yardX -= pushX * shareB
                        b.yardZ -= pushZ * shareB
                    } else {
                        val bfx = sin(bRoadHeading)
                        val bfz = cos(bRoadHeading)
                        val brx = -cos(bRoadHeading)
                        val brz = sin(bRoadHeading)
                        b.s = (b.s - (pushX * bfx + pushZ * bfz) * shareB).coerceIn(20f, roadWorld.totalLength - 20f)
                        b.laneOffset = (b.laneOffset - (pushX * brx + pushZ * brz) * shareB).coerceIn(-16f, 48f)
                    }

                    // Dynamic trailer whip, roll & bounce impulses when trailers or tractors strike each other!
                    val sideImp = (pushX * (-cos(a.headingRad)) + pushZ * sin(a.headingRad)).coerceIn(-1f, 1f)
                    if (a.type == TrafficVehicleType.TRAILER_TRUCK) {
                        val whip = if (hitAOnTrailer) 0.42f else 0.16f
                        a.trailerRollVelRad += sideImp * whip * 2.2f
                        a.trailerBounceVelY += 0.35f
                        a.trailerYawOffsetRad = (a.trailerYawOffsetRad - sideImp * whip * 0.25f).coerceIn(-0.56f, 0.56f)
                        a.trailerHeadingRad = normalizeAngle(a.headingRad + a.trailerYawOffsetRad)
                    }
                    if (b.type == TrafficVehicleType.TRAILER_TRUCK) {
                        val whip = if (hitBOnTrailer) 0.42f else 0.16f
                        b.trailerRollVelRad -= sideImp * whip * 2.2f
                        b.trailerBounceVelY += 0.35f
                        b.trailerYawOffsetRad = (b.trailerYawOffsetRad + sideImp * whip * 0.25f).coerceIn(-0.56f, 0.56f)
                        b.trailerHeadingRad = normalizeAngle(b.headingRad + b.trailerYawOffsetRad)
                    }

                    val relSpeed = abs(a.speedMs - b.speedMs)
                    val momSpeed = (a.speedMs * mA + b.speedMs * mB) * invSum
                    a.speedMs = (a.speedMs * 0.40f + momSpeed * 0.60f) * (if (relSpeed > 3f) 0.62f else 0.85f)
                    b.speedMs = (b.speedMs * 0.40f + momSpeed * 0.60f) * (if (relSpeed > 3f) 0.62f else 0.85f)
                    a.isBraking = true
                    b.isBraking = true

                    if (a.yardState == 0 && b.yardState == 0 && (!a.hasCrashed || !b.hasCrashed) && relSpeed > 2.5f) {
                        val relDist = abs(a.s - updatedSample.s)
                        a.hasCrashed = true
                        b.hasCrashed = true
                        a.crashPulloverTimer = 14f
                        b.crashPulloverTimer = 14f
                        a.targetLaneOffset = if (a.isOncoming) -5.8f else 5.8f
                        b.targetLaneOffset = if (b.isOncoming) -5.8f else 5.8f
                        if (relDist < 140f) {
                            callbacks?.onCollisionImpact((relSpeed / 18f).coerceIn(0.35f, 0.90f))
                            callbacks?.onAiHorn(a.type, relDist)
                        }
                    } else if (relSpeed > 2.2f) {
                        val dx = aX - updatedSample.x
                        val dz = aZ - updatedSample.z
                        if (dx * dx + dz * dz < 140f * 140f) {
                            callbacks?.onCollisionImpact((relSpeed / 20f).coerceIn(0.28f, 0.72f))
                        }
                    }
                }
            }
        }

        var anyTrafficBlinker = false
        var originYardOccupied = false
        var destYardOccupied = false
        for (k in traffic.indices) {
            val tv = traffic[k]
            if (tv.yardState != 0) {
                if (tv.yardIsOrigin) originYardOccupied = true else destYardOccupied = true
            }
        }
        for (i in traffic.indices) {
            val car = traffic[i]
            if (car.honkCooldown > 0f) car.honkCooldown -= dt
            if (car.yardCooldown > 0f) car.yardCooldown -= dt
            car.isReversing = false

            // Live factory yard pull-in -> reverse alley-dock maneuver -> loading -> gate exit -> seamless merge onto real highway!
            if (car.yardState != 0) {
                val mergedBack = stepYardTruck(car, dt, i, updatedSample.s, clampedLat, traffic)
                if (car.blinkerLeft || car.blinkerRight) anyTrafficBlinker = true
                // Check solid player-vs-yard-truck collision (both tractor & articulated 12m trailer!)
                val yTrYaw = car.headingRad + car.trailerYawOffsetRad
                val yTrX = car.yardX - sin(car.headingRad) * 1.45f - sin(yTrYaw) * 4.5f
                val yTrZ = car.yardZ - cos(car.headingRad) * 1.45f - cos(yTrYaw) * 4.5f
                val rigCx = nextX + sin(nextHeading) * 1.2f
                val rigCz = nextZ + cos(nextHeading) * 1.2f
                var hitYard = resolveBoxOverlap(
                    carX = car.yardX, carZ = car.yardZ,
                    carHalfLen = 3.65f, carHalfWid = 1.24f,
                    rigX = rigCx, rigZ = rigCz,
                    rigHeading = nextHeading, rigHalfLen = 3.85f, rigHalfWid = 1.32f
                )
                var hitYardTrailer = false
                if (hitYard == null && car.type == TrafficVehicleType.TRAILER_TRUCK) {
                    hitYard = resolveBoxOverlap(
                        carX = yTrX, carZ = yTrZ,
                        carHalfLen = 5.75f, carHalfWid = 1.30f,
                        rigX = rigCx, rigZ = rigCz,
                        rigHeading = nextHeading, rigHalfLen = 3.85f, rigHalfWid = 1.32f
                    )
                    if (hitYard != null) hitYardTrailer = true
                }
                if (hitYard != null) {
                    val pushScale = if (car.yardState == 5) 0.15f else 0.45f
                    car.yardX += hitYard.first * pushScale
                    car.yardZ += hitYard.second * pushScale
                    nextX -= hitYard.first * (1f - pushScale)
                    nextZ -= hitYard.second * (1f - pushScale)
                    car.speedMs *= 0.45f
                    nextSpeedMs *= 0.65f
                    if (car.type == TrafficVehicleType.TRAILER_TRUCK) {
                        val sideImp = (hitYard.first * (-cos(car.headingRad)) + hitYard.second * sin(car.headingRad)).coerceIn(-1f, 1f)
                        car.trailerRollVelRad += sideImp * (if (hitYardTrailer) 0.95f else 0.35f)
                        car.trailerBounceVelY += 0.30f
                    }
                    if (bumpTimer <= 0.05f) {
                        bumpTimer = 0.65f
                        callbacks?.onCollisionImpact(0.42f)
                        callbacks?.onAiHorn(car.type, 5f)
                    }
                }
                if (!mergedBack) continue
            }

            // Occasionally peel a passing highway semi-truck off into an empty factory yard gate!
            if (!car.isOncoming &&
                car.type == TrafficVehicleType.TRAILER_TRUCK &&
                car.yardState == 0 &&
                car.yardCooldown <= 0f &&
                car.gasStopState == 0 &&
                !car.hasCrashed
            ) {
                val dOrig = roadWorld.originBaySVal - car.s
                val dDest = roadWorld.destBaySVal - car.s
                val pickOrigin = !originYardOccupied && dOrig in 42f..92f
                val pickDest = !destYardOccupied && dDest in 42f..92f
                if (pickOrigin || pickDest) {
                    val isOrig = pickOrigin
                    car.yardState = 1
                    car.yardIsOrigin = isOrig
                    car.yardTimer = 0f
                    roadWorld.sampleInto(car.s, carSampleScratch)
                    car.yardX = carSampleScratch.x - cos(carSampleScratch.headingRad) * car.laneOffset
                    car.yardY = carSampleScratch.y + 0.04f
                    car.yardZ = carSampleScratch.z + sin(carSampleScratch.headingRad) * car.laneOffset
                    car.headingRad = carSampleScratch.headingRad
                    if (!car.trailerInitialized) {
                        car.trailerHeadingRad = car.headingRad
                        car.trailerInitialized = true
                    }
                    if (isOrig) originYardOccupied = true else destYardOccupied = true
                    continue
                }
            }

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

            // Look-ahead curvature & weather-aware cruising speed (brake smoothly BEFORE curves, slow in heavy rain!)
            val lookDir = if (car.isOncoming) -1f else 1f
            val lookAheadS = (car.s + lookDir * 38f).coerceIn(20f, roadWorld.totalLength - 20f)
            roadWorld.sampleInto(lookAheadS, carLookAheadScratch)
            val maxCurv = max(abs(carSampleScratch.curvature), abs(carLookAheadScratch.curvature))
            val gradeFactor = when (car.type) {
                TrafficVehicleType.TRAILER_TRUCK -> (1f - sin(carSampleScratch.slopeRad) * 3.6f).coerceIn(0.48f, 1.14f)
                TrafficVehicleType.COACH_BUS -> (1f - sin(carSampleScratch.slopeRad) * 2.2f).coerceIn(0.66f, 1.10f)
                else -> (1f - sin(carSampleScratch.slopeRad) * 0.9f).coerceIn(0.86f, 1.08f)
            }
            val curvFactor = (1f - maxCurv * 82f).coerceIn(0.50f, 1.0f)
            val weatherFactor = (1f - s.rainIntensity * 0.16f).coerceIn(0.82f, 1.0f)
            var targetSpeed = car.desiredSpeedMs * gradeFactor * curvFactor * weatherFactor
            val nearRestrictedZone = run {
                var restricted = maxCurv > 0.0080f
                if (!restricted) {
                    val tps = roadWorld.tollPlazas
                    for (ti in tps.indices) {
                        if (abs(car.s - tps[ti].s) < 95f) { restricted = true; break }
                    }
                }
                if (!restricted) {
                    val cps = roadWorld.policeCheckpoints
                    for (ci in cps.indices) {
                        if (abs(car.s - cps[ci].s) < 88f) { restricted = true; break }
                    }
                }
                if (!restricted) {
                    val accs = roadWorld.accidentScenes
                    for (ai in accs.indices) {
                        if (abs(car.s - accs[ai].s) < 95f) { restricted = true; break }
                    }
                }
                restricted
            }
            car.isBraking = maxCurv > 0.010f && abs(car.speedMs) > abs(targetSpeed) + 2.2f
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

                    val playerRigOverlap = abs(clampedLat - 3.4f) < 3.4f &&
                        car.s in (playerRearS - 14f)..(updatedSample.s + 14f)
                    if (car.overtakeTimer > 0f) {
                        // Abort safely if entering a curve/restricted zone or oncoming vehicle approaches
                        var dangerOncoming = nearRestrictedZone ||
                            (abs(clampedLat - (-2.55f)) < 3.1f &&
                                updatedSample.s > car.s - 18f && playerRearS < car.s + 64f)
                        if (!dangerOncoming) {
                            for (j in traffic.indices) {
                                val o = traffic[j]
                                if (o.isOncoming && !o.hasCrashed && o.s > car.s - 14f && o.s < car.s + 240f) {
                                    dangerOncoming = true
                                    break
                                }
                            }
                        }
                        if (dangerOncoming) {
                            car.blinkerRight = true
                            car.isBraking = true
                            // NEVER cut sideways into the player rig or another car when aborting!
                            var rightMergeBlocked = playerRigOverlap
                            if (!rightMergeBlocked) {
                                for (j in traffic.indices) {
                                    if (i == j) continue
                                    val o = traffic[j]
                                    if (abs(o.laneOffset - 3.4f) < 2.7f && abs(o.s - car.s) < 22f) {
                                        rightMergeBlocked = true
                                        break
                                    }
                                }
                            }
                            if (rightMergeBlocked) {
                                // Stay cleanly in the passing lane while braking behind the player rig before sliding back right!
                                car.targetLaneOffset = -2.55f
                                targetSpeed = min(aheadSpeed - 5.5f, nextSpeedMs - 6.0f).coerceAtLeast(0f)
                                car.overtakeTimer = 0.35f
                            } else {
                                car.overtakeTimer = 0f
                                car.targetLaneOffset = 3.4f
                                targetSpeed = min(targetSpeed, aheadSpeed * 0.72f)
                            }
                        } else {
                            car.overtakeTimer -= dt
                            car.targetLaneOffset = -2.55f
                            car.blinkerLeft = true
                            targetSpeed *= 1.18f
                        }
                    } else {
                        var stayOutForSideOverlap = abs(car.laneOffset - 3.4f) > 1.2f && playerRigOverlap
                        if (!stayOutForSideOverlap && abs(car.laneOffset - 3.4f) > 1.2f) {
                            for (j in traffic.indices) {
                                if (i == j) continue
                                val o = traffic[j]
                                if (abs(o.laneOffset - 3.4f) < 2.7f && abs(o.s - car.s) < 22f) {
                                    stayOutForSideOverlap = true
                                    break
                                }
                            }
                        }
                        if (stayOutForSideOverlap) {
                            car.targetLaneOffset = -2.55f
                            car.blinkerRight = true
                            car.isBraking = true
                            targetSpeed = min(targetSpeed, nextSpeedMs - 5.5f).coerceAtLeast(0f)
                        } else {
                            car.targetLaneOffset = 3.4f
                        }
                    }

                    val rainHeadway = 1.18f + s.rainIntensity * 0.45f
                    if (minGap < 66f && targetSpeed > aheadSpeed + 1.2f) {
                        val playerBlockingPass = abs(clampedLat - (-2.55f)) < 3.2f &&
                            car.s in (playerRearS - 32f)..(updatedSample.s + 32f)
                        var oncomingThreat = nearRestrictedZone
                        var sameDirPassBusy = false
                        if (!oncomingThreat) {
                            for (j in traffic.indices) {
                                if (i == j) continue
                                val other = traffic[j]
                                if (other.isOncoming && !other.hasCrashed && other.s > car.s - 16f && other.s < car.s + 275f) {
                                    oncomingThreat = true
                                }
                                if (abs(other.laneOffset - (-2.55f)) < 2.65f && abs(other.s - car.s) < 42f) {
                                    sameDirPassBusy = true
                                }
                                if (oncomingThreat && sameDirPassBusy) break
                            }
                        }
                        val hasPassSpeedMargin = targetSpeed > aheadSpeed + 3.0f
                        if (!oncomingThreat && !playerBlockingPass && !sameDirPassBusy && hasPassSpeedMargin &&
                            car.type != TrafficVehicleType.TRAILER_TRUCK && car.overtakeTimer <= 0f
                        ) {
                            car.overtakeTimer = 6.2f
                            car.targetLaneOffset = -2.55f
                            car.blinkerLeft = true
                        } else {
                            // Smooth IDM-inspired car-following spacing (weather-aware headway + clean toll queuing)
                            val safeStopGap = 10.5f + max(0f, car.speedMs) * rainHeadway
                            if (minGap < 6.0f) {
                                targetSpeed = 0f
                                car.isBraking = true
                            } else if (minGap < safeStopGap) {
                                val rawRatio = ((minGap - 6.0f) / (safeStopGap - 6.0f).coerceAtLeast(1f)).coerceIn(0f, 1f)
                                val blend = rawRatio * rawRatio * (3f - 2f * rawRatio)
                                targetSpeed = min(targetSpeed, aheadSpeed * (0.35f + 0.65f * blend) + targetSpeed * blend * 0.10f)
                                if (minGap < safeStopGap * 0.76f) car.isBraking = true
                            }
                        }
                    } else if (abs(car.laneOffset - 3.4f) > 0.4f && car.overtakeTimer <= 0f) {
                        // Ensure full clearance past passed vehicles & player's 13.5m trailer before merging back right
                        var rightLaneBusy = abs(clampedLat - 3.4f) < 3.2f &&
                            car.s in (playerRearS - 28f)..(updatedSample.s + 28f)
                        if (!rightLaneBusy) {
                            for (j in traffic.indices) {
                                if (i == j) continue
                                val o = traffic[j]
                                if (abs(o.laneOffset - 3.4f) < 2.6f && abs(o.s - car.s) < 32f) {
                                    rightLaneBusy = true
                                    break
                                }
                            }
                        }
                        if (!rightLaneBusy) {
                            car.targetLaneOffset = 3.4f
                            car.blinkerRight = true
                        } else {
                            car.overtakeTimer = 0.65f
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
                    if (gap in -1f..72f && abs(other.laneOffset - car.laneOffset) < 2.55f) {
                        if (gap < minGap) {
                            minGap = max(0f, gap)
                            aheadSpeed = min(0f, other.speedMs)
                        }
                    }
                }
                val playerInOncomingPath = car.s > (updatedSample.s - 20f) &&
                    (car.s - updatedSample.s) < 120f && abs(clampedLat - (-3.4f)) < 3.1f
                if (playerInOncomingPath) {
                    car.targetLaneOffset = -5.85f
                    targetSpeed *= 0.26f
                    car.isBraking = true
                    car.blinkerRight = true
                    if (car.honkCooldown <= 0f) {
                        car.honkCooldown = 3.6f
                        callbacks?.onAiHorn(car.type, abs(car.s - updatedSample.s))
                    }
                } else {
                    car.targetLaneOffset = -3.4f
                    val safeStopGap = 10.5f + abs(car.speedMs) * (1.18f + s.rainIntensity * 0.45f)
                    if (minGap < 6.5f) {
                        targetSpeed = 0f
                        car.isBraking = true
                    } else if (minGap < safeStopGap) {
                        val rawRatio = ((minGap - 6.5f) / (safeStopGap - 6.5f).coerceAtLeast(1f)).coerceIn(0f, 1f)
                        val blend = rawRatio * rawRatio * (3f - 2f * rawRatio)
                        targetSpeed = max(targetSpeed, aheadSpeed * (0.35f + 0.65f * blend))
                        if (minGap < safeStopGap * 0.78f) car.isBraking = true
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

            // Realistic Toll Plaza paying stop for AI traffic!
            if (i < carTollStopTimers.size && car.gasStopState == 0) {
                val tollPlazas = roadWorld.tollPlazas
                for (tIdx in tollPlazas.indices) {
                    val tp = tollPlazas[tIdx]
                    val distToGate = if (car.isOncoming) (car.s - (tp.s + 5.5f)) else ((tp.s - 5.5f) - car.s)
                    if (distToGate in -2.5f..52f) {
                        if (carTollLastIdx[i] != tIdx) {
                            val approachSpeed = ((distToGate / 34f) * 11f).coerceIn(0f, 11f)
                            targetSpeed = if (car.isOncoming) max(targetSpeed, -approachSpeed) else min(targetSpeed, approachSpeed)
                            if (distToGate < 26f) car.isBraking = true
                            if (distToGate < 3.6f && abs(car.speedMs) < 1.8f) {
                                carTollStopTimers[i] += dt
                                targetSpeed = 0f
                                car.speedMs = 0f
                                car.isBraking = true
                                if (carTollStopTimers[i] >= 1.55f) {
                                    carTollLastIdx[i] = tIdx
                                    carTollStopTimers[i] = 0f
                                }
                            }
                        } else if (distToGate < 0f && distToGate > -10f) {
                            // Pulling smoothly past raised toll barrier
                            targetSpeed = if (car.isOncoming) max(targetSpeed, -8.5f) else min(targetSpeed, 8.5f)
                        }
                        break
                    } else if (carTollLastIdx[i] == tIdx && abs(car.s - tp.s) > 95f) {
                        carTollLastIdx[i] = -1
                    }
                }
            }

            if (car.blinkerLeft || car.blinkerRight) {
                anyTrafficBlinker = true
            }

            val prevCarSpeed = car.speedMs
            val accelRate = if (car.isBraking) 13.0f else 5.4f
            car.speedMs = moveToward(car.speedMs, targetSpeed, accelRate * dt)

            // Smooth proportional eased lane steering coupled strictly to forward speed (never snaps or slides!)
            val maxLatRate = min(2.4f, abs(car.speedMs) * 0.30f)
            val latErr = car.targetLaneOffset - car.laneOffset
            val easedLatStep = (latErr * 2.15f).coerceIn(-maxLatRate, maxLatRate)
            car.laneOffset += easedLatStep * dt
            car.s += car.speedMs * dt

            // Continuous full-road traffic recycling passing cleanly past BOTH origin and destination factories!
            val wrapFront = (updatedSample.s + 680f).coerceAtMost(roadWorld.totalLength - 30f)
            val wrapBack = (updatedSample.s - 460f).coerceAtLeast(30f)
            if (car.s > updatedSample.s + 700f || (car.s >= roadWorld.totalLength - 32f && !car.isOncoming)) {
                car.s = wrapBack - (i % 7) * 18f
                car.laneOffset = if (car.isOncoming) -3.4f else 3.4f
                car.targetLaneOffset = car.laneOffset
                car.overtakeTimer = 0f
                car.gasStopState = 0
                car.gasStopStationS = -1f
                car.gasStopTimer = 0f
                car.suspensionY = 0f
                car.suspensionVelY = 0f
                car.trailerYawOffsetRad = 0f
                car.trailerInitialized = false
                car.trailerRollOffsetRad = 0f
                car.trailerRollVelRad = 0f
                car.trailerBounceY = 0f
                car.trailerBounceVelY = 0f
                car.speedMs = car.desiredSpeedMs * 0.92f
            } else if (car.s < updatedSample.s - 500f || (car.s <= 32f && car.isOncoming)) {
                car.s = wrapFront + (i % 7) * 18f
                car.laneOffset = if (car.isOncoming) -3.4f else 3.4f
                car.targetLaneOffset = car.laneOffset
                car.overtakeTimer = 0f
                car.gasStopState = 0
                car.gasStopStationS = -1f
                car.gasStopTimer = 0f
                car.suspensionY = 0f
                car.suspensionVelY = 0f
                car.trailerYawOffsetRad = 0f
                car.trailerInitialized = false
                car.trailerRollOffsetRad = 0f
                car.trailerRollVelRad = 0f
                car.trailerBounceY = 0f
                car.trailerBounceVelY = 0f
                car.speedMs = car.desiredSpeedMs * 0.92f
            }
            car.s = car.s.coerceIn(28f, roadWorld.totalLength - 28f)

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
            val bumpRipple = sin(car.s * 0.85f + i * 1.7f) * 0.003f * (abs(car.speedMs) / 24f).coerceIn(0f, 1f)
            car.suspensionVelY += (-(car.suspensionY - bumpRipple) * 32f - car.suspensionVelY * 8.2f) * dt
            car.suspensionY = (car.suspensionY + car.suspensionVelY * dt).coerceIn(-0.04f, 0.04f)
            if (car.type == TrafficVehicleType.TRAILER_TRUCK) {
                if (!car.trailerInitialized) {
                    car.trailerHeadingRad = car.headingRad
                    car.trailerPitchRad = car.pitchRad
                    car.trailerInitialized = true
                }
                // True fifth-wheel hitch kinematic articulation ODE so every traffic semi-trailer trails smoothly & swings around curves!
                val trWheelbase = 7.4f
                val hitchDiff = normalizeAngle(car.headingRad - car.trailerHeadingRad)
                val trYawDelta = (car.speedMs / trWheelbase) * sin(hitchDiff) * dt * 1.15f
                car.trailerHeadingRad = normalizeAngle(car.trailerHeadingRad + trYawDelta)
                val relYaw = normalizeAngle(car.trailerHeadingRad - car.headingRad).coerceIn(-0.56f, 0.56f)
                // Re-clamp absolute heading to prevent jackknife glitch on sharp teleports
                car.trailerHeadingRad = normalizeAngle(car.headingRad + relYaw)
                car.trailerYawOffsetRad = relYaw

                // Spring-damper lateral roll sway from cornering g-force, lane changes & highway crosswind
                val windGust = sin(dockAnimClock * 1.65f + i * 2.4f) * 0.011f * (abs(car.speedMs) / 24f).coerceIn(0f, 1.2f)
                val targetTrRoll = (latForce * 2.35f + windGust - relYaw * 0.08f).coerceIn(-0.075f, 0.075f)
                car.trailerRollVelRad += ((targetTrRoll - car.trailerRollOffsetRad) * 15.5f - car.trailerRollVelRad * 3.9f) * dt
                car.trailerRollOffsetRad = (car.trailerRollOffsetRad + car.trailerRollVelRad * dt).coerceIn(-0.085f, 0.085f)

                // Independent rear tandem spring-damper bounce & dynamic pitch difference vs tractor
                val rearRipple = (
                    sin((car.s - 8.8f) * 0.58f + i * 2.1f) * 0.018f +
                        sin((car.s - 8.8f) * 1.35f + i * 0.7f) * 0.008f
                    ) * (abs(car.speedMs) / 20f).coerceIn(0.10f, 1.25f)
                car.trailerBounceVelY += ((rearRipple - car.trailerBounceY) * 26.0f - car.trailerBounceVelY * 5.2f) * dt
                car.trailerBounceY = (car.trailerBounceY + car.trailerBounceVelY * dt).coerceIn(-0.085f, 0.085f)
                val targetTrPitch = carSlopePitch * 0.85f + (car.suspensionY - car.trailerBounceY) * 0.22f
                car.trailerPitchRad += (targetTrPitch - car.trailerPitchRad) * min(1f, dt * 6.5f)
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
            val hitchBackX = nextX - sin(nextHeading) * HighPolyGeom.HITCH_OFFSET_M
            val hitchBackZ = nextZ - cos(nextHeading) * HighPolyGeom.HITCH_OFFSET_M
            val hitTrailer = if (hitTractor == null && trailerAttached) {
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

        // Track closest AI highway or factory-yard semi-trailer for live spatialized passing diesel,
        // Doppler pitch shift, distant backup beeper, and distant air-brake hiss (zero allocations!).
        if (nearestSemiHissCooldown > 0f) nearestSemiHissCooldown -= dt
        var bestSemiDistSq = 76f * 76f
        var bestSemiCar: TrafficVehicle? = null
        var bestSemiX = 0f
        var bestSemiZ = 0f
        for (i in traffic.indices) {
            val tv = traffic[i]
            if (tv.type != TrafficVehicleType.TRAILER_TRUCK) continue
            val tx: Float
            val tz: Float
            if (tv.yardState != 0) {
                tx = tv.yardX; tz = tv.yardZ
            } else {
                if (abs(tv.s - updatedSample.s) > 80f) continue
                roadWorld.sampleInto(tv.s, carSampleScratch)
                tx = carSampleScratch.x - cos(carSampleScratch.headingRad) * tv.laneOffset
                tz = carSampleScratch.z + sin(carSampleScratch.headingRad) * tv.laneOffset
            }
            val dx = tx - nextX
            val dz = tz - nextZ
            val d2 = dx * dx + dz * dz
            if (d2 < bestSemiDistSq) {
                bestSemiDistSq = d2
                bestSemiCar = tv
                bestSemiX = tx
                bestSemiZ = tz
            }
        }
        val nearSemi = bestSemiCar
        if (nearSemi != null) {
            val dist = kotlin.math.sqrt(bestSemiDistSq.toDouble()).toFloat().coerceAtLeast(1f)
            val atten = (1f - dist / 76f).coerceIn(0f, 1f)
            val gain = atten * atten
            val ux = (bestSemiX - nextX) / dist
            val uz = (bestSemiZ - nextZ) / dist
            val pVx = sin(nextHeading) * nextSpeedMs
            val pVz = cos(nextHeading) * nextSpeedMs
            val tVx = sin(nearSemi.headingRad) * nearSemi.speedMs
            val tVz = cos(nearSemi.headingRad) * nearSemi.speedMs
            // Positive closingSpeed = semi approaching player -> pitch up (Doppler)
            val closingSpeed = (pVx - tVx) * ux + (pVz - tVz) * uz
            val doppler = (1f + closingSpeed / 190f).coerceIn(0.84f, 1.16f)
            val rpmNorm = (abs(nearSemi.speedMs) / 26f).coerceIn(0.16f, 1f)
            val brakeHiss = if (nearSemi.isBraking && !prevNearestSemiBraking && nearestSemiHissCooldown <= 0f && dist < 48f) {
                nearestSemiHissCooldown = 2.6f
                (0.42f * atten).coerceIn(0.08f, 0.38f)
            } else 0f
            prevNearestSemiBraking = nearSemi.isBraking
            callbacks?.onNearbyTrafficSemi(gain, doppler, rpmNorm, nearSemi.isReversing, brakeHiss)
        } else {
            prevNearestSemiBraking = false
            callbacks?.onNearbyTrafficSemi(0f, 1f, 0.2f, false, 0f)
        }

        // Smooth road-following pitch (zero noisy frame-to-frame accel spikes!) with subtle damped roll
        val yawVel = yawDelta / dt
        roadWorld.sampleInto((updatedSample.s + 2.6f).coerceAtMost(roadWorld.totalLength - 0.1f), frontAxleScratch)
        roadWorld.sampleInto((updatedSample.s - 3.0f).coerceAtLeast(0f), rearAxleScratch)
        val tractorRoadSlope = atan2(frontAxleScratch.y - rearAxleScratch.y, 5.6f) * headingAlign
        val rollCompliance = if (isEuroRig) 0.0018f else 0.0024f
        val targetPitch = -tractorRoadSlope
        val cornerRoll = (-nextSpeedMs * yawVel * rollCompliance) + (-newSteer * (nextSpeedMs / 28f) * rollCompliance * 0.65f)
        val embankmentRoll = (if (clampedLat >= 0f) shoulderSlopeMag else -shoulderSlopeMag) * headingAlign
        val targetRoll = (cornerRoll + embankmentRoll).coerceIn(-0.14f, 0.14f)
        val pitchRad = s.pitchRad + (targetPitch - s.pitchRad) * min(1f, dt * 16f)
        val baseRollRad = (s.rollRad - potholeRollOffset) + (targetRoll - (s.rollRad - potholeRollOffset)) * min(1f, dt * 6.5f)
        val rollRad = (baseRollRad + potholeRollOffset).coerceIn(-0.16f, 0.16f)

        val hitchWorldY = groundY + HighPolyGeom.HITCH_OFFSET_M * sin(pitchRad)
        val targetTrailerPitch = -atan2(hitchWorldY - rearGroundY, 9.7f)
        val trailerPitchRad = if (trailerAttached) {
            s.trailerPitchRad + (targetTrailerPitch - s.trailerPitchRad) * min(1f, dt * 16f)
        } else {
            parkedTrailerPitch
        }

        // Subtle damped trailer roll in turns plus off-road embankment slope & side-specific pothole dip
        val cargoRollMult = when (trailerType) {
            TrailerType.TANKER, TrailerType.REEFER, TrailerType.CAR_HAULER -> 1.30f
            TrailerType.DRY_VAN, TrailerType.GRAIN_HOPPER -> 1.15f
            TrailerType.FLATBED, TrailerType.FLATBED_MACHINERY, TrailerType.LOWBOY -> 0.85f
        }
        val trailerYawRate = normalizeAngle(trailerHeading - s.trailerHeadingRad) / dt
        val fifthWheelSway = -sin(headingDiff) * (abs(nextSpeedMs) / 28f) * 0.024f
        val trailerEmbankmentRoll = (if (rearLat >= 0f) rearSlopeMag else -rearSlopeMag) * headingAlign
        val targetTrailerRoll = (
            (((-nextSpeedMs * trailerYawRate * 0.0024f) + fifthWheelSway * 0.12f) * cargoRollMult +
                baseRollRad * 0.22f).coerceIn(-0.015f, 0.015f) + trailerEmbankmentRoll
        ).coerceIn(-0.14f, 0.14f)
        val baseTrailerRoll = if (trailerAttached) {
            (s.trailerRollRad - trailerPotholeRollOffset) + (targetTrailerRoll - (s.trailerRollRad - trailerPotholeRollOffset)) * min(1f, dt * 5.0f)
        } else 0f
        val trailerRollRad = if (trailerAttached) (baseTrailerRoll + trailerPotholeRollOffset).coerceIn(-0.16f, 0.16f) else 0f

        // 3-stage hand-gated gear shifter: lever ONLY moves while right hand grips knob (shiftHandTimer in 0.68..0.30)!
        val (gearRestPitch, gearRestRoll) = shifterAnglesForGear(gear)
        if (shiftHandTimer > 0f) {
            if (shiftHandTimer in 0.30f..0.68f) {
                val gripT = ((0.68f - shiftHandTimer) / 0.38f).coerceIn(0f, 1f)
                val smoothT = gripT * gripT * (3f - 2f * gripT)
                shiftCurPitch = shiftFromPitch + (shiftTargetPitch - shiftFromPitch) * smoothT
                shiftCurRoll = shiftFromRoll + (shiftTargetRoll - shiftFromRoll) * smoothT
            } else if (shiftHandTimer < 0.30f) {
                shiftCurPitch = shiftTargetPitch
                shiftCurRoll = shiftTargetRoll
            }
        } else {
            shiftCurPitch = gearRestPitch
            shiftCurRoll = gearRestRoll
        }
        val shifterPitch = shiftCurPitch
        val shifterRoll = shiftCurRoll

        val turboTarget = if (engineRunningNow && effThrottle > 0.2f && rpm > 1050f) {
            ((rpm - 900f) / 1100f) * 28f * effThrottle
        } else 0f
        val turbo = s.turboBoostPsi + (turboTarget - s.turboBoostPsi) * min(1f, dt * 5f)
        if (prevTurboPsi > 14f && effThrottle < 0.08f && turbo < prevTurboPsi - 1.4f) {
            callbacks?.onTurboBlowOff((prevTurboPsi / 30f).coerceIn(0.25f, 0.85f))
        }
        prevTurboPsi = turbo

        // Wipers are 100% MANUAL — smoothly park flat down at the bottom cowl edge (-1f) when turned OFF!
        val manualWipersOn = s.wiperMode != WiperMode.OFF
        val wiperAngle = if (manualWipersOn) {
            wiperPhase += dt * s.wiperMode.speedMult
            sin(wiperPhase)
        } else {
            wiperPhase = -PI.toFloat() * 0.5f
            moveToward(s.wiperAngleNorm, -1f, dt * 3.2f)
        }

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
            stopVibTimer = 0.72f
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

        // Smoothly animate landing gear retract/deploy
        landingGearCur += (landingGearTarget - landingGearCur) * min(1f, dt * 3.8f)

        // Yard Coupling & Specific Drop-Off Bay Alignment Logic (dock #5 facing outward perpendicular to warehouse)
        val destBayS = roadWorld.destBaySVal
        val speedKmhNow = abs(nextSpeedMs) * 3.6f
        val destSample = roadWorld.sampleAtDistance(destBayS)
        val dH = destSample.headingRad
        val dLx = cos(dH); val dLz = -sin(dH)
        val dFx = sin(dH); val dFz = cos(dH)
        val dWhX = destSample.x - dLx * 48.0f
        val dWhZ = destSample.z - dLz * 48.0f
        val dropX = dWhX + dLx * 1.55f + dFx * 5.5f
        val dropY = destSample.y + 0.06f
        val dropZ = dWhZ + dLz * 1.55f + dFz * 5.5f
        val dropHeading = normalizeAngle(dH + (PI.toFloat() * 0.5f))

        val tractorFifthWheelX = nextX - sin(nextHeading) * HighPolyGeom.HITCH_OFFSET_M
        val tractorFifthWheelZ = nextZ - cos(nextHeading) * HighPolyGeom.HITCH_OFFSET_M
        val curTrailerX = if (trailerAttached) tractorFifthWheelX else parkedTrailerX
        val curTrailerY = if (trailerAttached) groundY else parkedTrailerY
        val curTrailerZ = if (trailerAttached) tractorFifthWheelZ else parkedTrailerZ

        val distToKingpin = kotlin.math.hypot((tractorFifthWheelX - parkedTrailerX).toDouble(), (tractorFifthWheelZ - parkedTrailerZ).toDouble()).toFloat()
        val alignAngleDeg = abs(Math.toDegrees(normalizeAngle(nextHeading - parkedTrailerHeading).toDouble())).toFloat()
        val trailerToDropBay = kotlin.math.hypot((curTrailerX - dropX).toDouble(), (curTrailerZ - dropZ).toDouble()).toFloat()
        val dropAngleDeg = abs(Math.toDegrees(normalizeAngle(trailerHeading - dropHeading).toDouble())).toFloat()

        when (couplingPhase) {
            TrailerCouplingPhase.DETACHED_AT_ORIGIN -> {
                if (distToKingpin <= 3.3f && alignAngleDeg <= 28f && speedKmhNow < 6.0f) {
                    couplingPhase = TrailerCouplingPhase.ALIGNED_FOR_COUPLING
                }
            }
            TrailerCouplingPhase.ALIGNED_FOR_COUPLING -> {
                if (distToKingpin > 3.8f || alignAngleDeg > 32f) {
                    couplingPhase = TrailerCouplingPhase.DETACHED_AT_ORIGIN
                }
            }
            TrailerCouplingPhase.COUPLED_IN_TRANSIT -> {
                if (kotlin.math.abs(updatedSample.s - destBayS) <= 150f && trailerToDropBay <= 5.4f && dropAngleDeg <= 28f && speedKmhNow < 4.5f) {
                    couplingPhase = TrailerCouplingPhase.PARKED_IN_DROP_BAY
                }
            }
            TrailerCouplingPhase.PARKED_IN_DROP_BAY -> {
                if (trailerToDropBay > 6.5f || dropAngleDeg > 34f) {
                    couplingPhase = TrailerCouplingPhase.COUPLED_IN_TRANSIT
                }
            }
            else -> Unit
        }

        val cargoPhase = when (couplingPhase) {
            TrailerCouplingPhase.DETACHED_AT_ORIGIN -> CargoJobPhase.TO_LOAD
            TrailerCouplingPhase.ALIGNED_FOR_COUPLING, TrailerCouplingPhase.HOSES_CONNECTED_GEAR_DOWN -> CargoJobPhase.READY_TO_LOAD
            TrailerCouplingPhase.COUPLED_IN_TRANSIT -> CargoJobPhase.IN_TRANSIT
            TrailerCouplingPhase.PARKED_IN_DROP_BAY, TrailerCouplingPhase.GEAR_DOWN_NEEDS_UNCOUPLE -> CargoJobPhase.READY_TO_UNLOAD
            TrailerCouplingPhase.DELIVERED -> CargoJobPhase.COMPLETED
        }
        val showOriginBay = couplingPhase == TrailerCouplingPhase.DETACHED_AT_ORIGIN ||
            couplingPhase == TrailerCouplingPhase.ALIGNED_FOR_COUPLING ||
            couplingPhase == TrailerCouplingPhase.HOSES_CONNECTED_GEAR_DOWN
        val bayX = if (showOriginBay) parkedTrailerX else dropX
        val bayY = if (showOriginBay) parkedTrailerY + 0.02f else dropY
        val bayZ = if (showOriginBay) parkedTrailerZ else dropZ
        val bayHeading = if (showOriginBay) parkedTrailerHeading else dropHeading
        val distToBay = if (showOriginBay) distToKingpin else trailerToDropBay
        val hasCompanyBay = couplingPhase != TrailerCouplingPhase.DELIVERED && (
            showOriginBay || kotlin.math.abs(updatedSample.s - destBayS) <= 260f
            )
        val delivered = couplingPhase == TrailerCouplingPhase.DELIVERED

        // Animated factory roll-up dock door + long forklift loading (32s origin) & unloading (28s dest) with departure lock!
        val originLoadingActive = !loadingCompleted &&
            (couplingPhase == TrailerCouplingPhase.DETACHED_AT_ORIGIN ||
                couplingPhase == TrailerCouplingPhase.ALIGNED_FOR_COUPLING ||
                couplingPhase == TrailerCouplingPhase.HOSES_CONNECTED_GEAR_DOWN) &&
            abs(updatedSample.s - roadWorld.originBaySVal) <= 140f
        var driveInspectionReport = s.inspectionReport
        if (originLoadingActive) {
            loadingElapsedSec = (loadingElapsedSec + dt).coerceAtMost(loadingDurationSec)
            if (loadingElapsedSec >= loadingDurationSec) {
                loadingCompleted = true
                callbacks?.onCargoAction()
                driveInspectionReport = "¡Remolque lleno al 100%! Ya puedes enganchar, subir patas y salir"
            }
        }
        val destUnloadingActive = !unloadingCompleted &&
            (couplingPhase == TrailerCouplingPhase.PARKED_IN_DROP_BAY ||
                couplingPhase == TrailerCouplingPhase.GEAR_DOWN_NEEDS_UNCOUPLE) &&
            abs(updatedSample.s - destBayS) <= 140f
        if (destUnloadingActive) {
            unloadingElapsedSec = (unloadingElapsedSec + dt).coerceAtMost(unloadingDurationSec)
            if (unloadingElapsedSec >= unloadingDurationSec) {
                unloadingCompleted = true
                callbacks?.onCargoAction()
                driveInspectionReport = "¡Descarga completa! Ya puedes desconectar mangueras y entregar"
            }
        }
        val originLoadProg = (loadingElapsedSec / loadingDurationSec).coerceIn(0f, 1f)
        val destUnloadProg = (unloadingElapsedSec / unloadingDurationSec).coerceIn(0f, 1f)
        originDockDoorFrac += ((if (originLoadingActive) 1f else 0f) - originDockDoorFrac) * min(1f, dt * 1.1f)
        destDockDoorFrac += ((if (destUnloadingActive) 1f else 0f) - destDockDoorFrac) * min(1f, dt * 1.1f)
        val originForkProg = if (originLoadingActive) ((originLoadProg * 5f) % 1f) else 0f
        val destForkProg = if (destUnloadingActive) ((destUnloadProg * 4f) % 1f) else 0f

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

        // Player Toll Plaza detection, auto payment at gate, and dynamic barrier arm lifting
        tollBannerTimer = (tollBannerTimer - dt).coerceAtLeast(0f)
        var tollNearby = false
        var activeTollName = if (tollBannerTimer > 0f) tollBannerName else ""
        var activeTollFee = if (tollBannerTimer > 0f) tollBannerFee else 0
        var targetBarrierLift = 0f
        for (tIdx in roadWorld.tollPlazas.indices) {
            val tp = roadWorld.tollPlazas[tIdx]
            val dist = abs(updatedSample.s - tp.s)
            if (dist < 130f) {
                tollNearby = true
                if (tollBannerTimer <= 0f) {
                    activeTollName = tp.name
                    activeTollFee = tp.feeMxn
                }
                if (dist < 16f && !tollPaidSet.contains(tIdx)) {
                    tollPaidSet.add(tIdx)
                    tollBannerTimer = 3.2f
                    tollBannerName = "Cuota pagada: ${tp.name}"
                    tollBannerFee = tp.feeMxn
                    activeTollName = tollBannerName
                    activeTollFee = tollBannerFee
                    callbacks?.onTollPaid(tp.feeMxn)
                }
                if (tollPaidSet.contains(tIdx) && dist < 38f) {
                    targetBarrierLift = 1f
                }
                break
            } else if (tollPaidSet.contains(tIdx) && dist > 220f) {
                tollPaidSet.remove(tIdx)
            }
        }
        // Also lift barrier when AI traffic finishes paying right at the gate
        if (targetBarrierLift < 0.5f) {
            for (k in traffic.indices) {
                val c = traffic[k]
                if (k < carTollLastIdx.size && carTollLastIdx[k] >= 0) {
                    val tp = roadWorld.tollPlazas.getOrNull(carTollLastIdx[k]) ?: continue
                    if (abs(c.s - tp.s) < 20f && abs(tp.s - updatedSample.s) < 160f) {
                        targetBarrierLift = 1f
                        break
                    }
                }
            }
        }
        tollBarrierLiftFrac += (targetBarrierLift - tollBarrierLiftFrac) * min(1f, dt * 4.5f)

        stepEngineVibration(dt, engineRunningNow, engineCrankingNow, rpm, effThrottle)

        // Independent per-wheel spring-damper suspension (braking dive, throttle squat, cornering transfer, road bumps & curb travel!)
        wheelSuspClock += dt * (1f + (abs(nextSpeedMs) * 0.35f).coerceAtMost(8f))
        val accelLong = ((nextSpeedMs - s.speedMs) / dt).coerceIn(-6.5f, 4.5f)
        val diveFront = (-accelLong * 0.0085f).coerceIn(-0.042f, 0.052f)
        val squatRear = (accelLong * 0.0072f).coerceIn(-0.036f, 0.040f)
        val latLoad = (cornerRoll * 0.95f).coerceIn(-0.045f, 0.045f)
        val roughAmp = if (offRoad) 0.028f else (0.0045f + (abs(nextSpeedMs) / 30f).coerceAtMost(1f) * 0.0055f)
        val phBase = wheelSuspClock * 2.1f
        val flTarget = (diveFront + latLoad + potholeRollOffset * 0.85f + sin(phBase) * roughAmp).coerceIn(-0.085f, 0.105f)
        val frTarget = (diveFront - latLoad - potholeRollOffset * 0.85f + sin(phBase + 2.1f) * roughAmp).coerceIn(-0.085f, 0.105f)
        val rlTarget = (squatRear + latLoad * 0.85f + potholeRollOffset * 0.65f + sin(phBase + 4.0f) * roughAmp).coerceIn(-0.085f, 0.105f)
        val rrTarget = (squatRear - latLoad * 0.85f - potholeRollOffset * 0.65f + sin(phBase + 5.2f) * roughAmp).coerceIn(-0.085f, 0.105f)
        val trLatLoad = (targetTrailerRoll * 0.65f).coerceIn(-0.042f, 0.042f)
        val trRough = if (!rearOnPad && rearAbs > 7.42f) 0.026f else roughAmp * 0.85f
        val trlTarget = (trLatLoad + trailerPotholeRollOffset * 0.85f + sin(phBase + 1.1f) * trRough).coerceIn(-0.085f, 0.105f)
        val trrTarget = (-trLatLoad - trailerPotholeRollOffset * 0.85f + sin(phBase + 3.7f) * trRough).coerceIn(-0.085f, 0.105f)
        val kSusp = 86f; val cSusp = 13.5f
        flSuspVel += ((flTarget - flSuspY) * kSusp - flSuspVel * cSusp) * dt; flSuspY = (flSuspY + flSuspVel * dt).coerceIn(-0.085f, 0.105f)
        frSuspVel += ((frTarget - frSuspY) * kSusp - frSuspVel * cSusp) * dt; frSuspY = (frSuspY + frSuspVel * dt).coerceIn(-0.085f, 0.105f)
        rlSuspVel += ((rlTarget - rlSuspY) * kSusp - rlSuspVel * cSusp) * dt; rlSuspY = (rlSuspY + rlSuspVel * dt).coerceIn(-0.085f, 0.105f)
        rrSuspVel += ((rrTarget - rrSuspY) * kSusp - rrSuspVel * cSusp) * dt; rrSuspY = (rrSuspY + rrSuspVel * dt).coerceIn(-0.085f, 0.105f)
        trlSuspVel += ((trlTarget - trlSuspY) * 72f - trlSuspVel * 11.5f) * dt; trlSuspY = (trlSuspY + trlSuspVel * dt).coerceIn(-0.085f, 0.105f)
        trrSuspVel += ((trrTarget - trrSuspY) * 72f - trrSuspVel * 11.5f) * dt; trrSuspY = (trrSuspY + trrSuspVel * dt).coerceIn(-0.085f, 0.105f)

        state = s.copy(
            distanceMeters = updatedSample.s,
            speedMs = nextSpeedMs,
            speedKmh = speedKmhNow,
            rpm = rpm,
            turboBoostPsi = turbo,
            engineRunning = engineRunningNow,
            engineCranking = engineCrankingNow,
            engineVibY = curVibY,
            engineVibRollRad = curVibRoll,
            engineVibPitchRad = curVibPitch,
            frontSuspLeftY = flSuspY,
            frontSuspRightY = frSuspY,
            rearSuspLeftY = rlSuspY,
            rearSuspRightY = rrSuspY,
            trailerSuspLeftY = trlSuspY,
            trailerSuspRightY = trrSuspY,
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
            companyBayHeadingRad = bayHeading,
            distanceToBayMeters = distToBay,
            suspensionOffsetY = 0f,
            trailerSuspensionOffsetY = 0f,
            exhaustSmokeIntensity = exhaustIntensity,
            exhaustSmokeBlackness = exhaustBlackness,
            shiftHandActiveTimer = shiftHandTimer,
            policeNearby = policeNearby,
            policeStopActive = policeStopActive,
            policeStopReason = policeStopReason,
            policeFineMxn = policeFineMxn,
            policeSpeedLimitKmh = activePoliceLimit,
            cloudCoverage = cloudCov,
            hoodOpen = hoodOpen,
            hoodOpenAngleDeg = hoodOpenAngleDeg,
            tollNearby = tollNearby,
            tollPlazaName = activeTollName,
            tollFeeMxn = activeTollFee,
            tollBannerTimer = tollBannerTimer,
            tollBarrierLiftFrac = tollBarrierLiftFrac,
            leftStalkHandTimer = leftStalkHandTimer,
            rightSwitchHandTimer = rightSwitchHandTimer,
            doorHandTimer = doorHandTimer,
            hornHandTimer = hornHandTimer,
            radioHandTimer = radioHandTimer,
            autoClutchDipTimer = autoClutchDipTimer,
            originDockDoorFrac = originDockDoorFrac,
            originForkliftProgress = originForkProg,
            destDockDoorFrac = destDockDoorFrac,
            destForkliftProgress = destForkProg,
            loadingProgress = originLoadProg,
            isLoadingActive = originLoadingActive,
            loadingCompleted = loadingCompleted,
            unloadingProgress = destUnloadProg,
            isUnloadingActive = destUnloadingActive,
            unloadingCompleted = unloadingCompleted,
            inspectionReport = driveInspectionReport,
            trailerAttached = trailerAttached,
            trailerCouplingPhase = couplingPhase,
            trailerWorldX = curTrailerX,
            trailerWorldY = curTrailerY,
            trailerWorldZ = curTrailerZ,
            landingGearDeployFrac = landingGearCur,
            hosesConnected = hosesConnected,
            dropBayX = dropX,
            dropBayY = dropY,
            dropBayZ = dropZ,
            dropBayHeadingRad = dropHeading,
            trailerToBayMeters = trailerToDropBay,
            tractorToKingpinMeters = distToKingpin,
            alignHeadingDiffDeg = if (showOriginBay) alignAngleDeg else dropAngleDeg,
            nearCouplingZone = false,
            cruiseControlEnabled = cruiseEnabled,
            cruiseTargetSpeedKmh = cruiseTargetKmh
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

        val maxDoorAngleDeg = 78f
        val doorStageLeft = 2.68f
        val doorStageFwd = -0.18f

        when (s.walkPhase) {
            WalkPhase.OPENING_DOOR_EXIT -> {
                phaseDur = 0.85f
                val p = (walkPhaseTimer / phaseDur).coerceIn(0f, 1f)
                val ease = p * p * (3f - 2f * p)
                offLeft = 0.48f
                offFwd = 0.14f
                doorAngle = ease * maxDoorAngleDeg
                if (walkPhaseTimer >= phaseDur) {
                    doorAngle = maxDoorAngleDeg
                    nextPhase = WalkPhase.STEPPING_OUT
                    walkPhaseTimer = 0f
                }
            }
            WalkPhase.STEPPING_OUT -> {
                phaseDur = 1.15f
                val p = (walkPhaseTimer / phaseDur).coerceIn(0f, 1f)
                // Exit fully behind the open door first (0..0.72), then close door safely while outside (0.72..1.0)
                val exitT = (p / 0.72f).coerceIn(0f, 1f)
                val exitEase = exitT * exitT * (3f - 2f * exitT)
                offLeft = 0.48f + (doorStageLeft - 0.48f) * exitEase
                offFwd = 0.14f + (doorStageFwd - 0.14f) * exitEase
                doorAngle = if (p <= 0.72f) {
                    maxDoorAngleDeg
                } else {
                    val closeT = ((p - 0.72f) / 0.28f).coerceIn(0f, 1f)
                    val closeEase = closeT * closeT * (3f - 2f * closeT)
                    maxDoorAngleDeg * (1f - closeEase)
                }
                if (walkPhaseTimer >= phaseDur) {
                    offLeft = doorStageLeft
                    offFwd = doorStageFwd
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

                val walkSpeed = 4.6f
                val targetVelLeft = (lookFwdX * walkForwardInput + strafeLeftX * walkStrafeLeftInput) * walkSpeed
                val targetVelFwd = (lookFwdZ * walkForwardInput + strafeLeftZ * walkStrafeLeftInput) * walkSpeed
                val accelBlend = min(1f, dt * 14f)
                walkVelLeft += (targetVelLeft - walkVelLeft) * accelBlend
                walkVelFwd += (targetVelFwd - walkVelFwd) * accelBlend

                val maxLatWalk = if (s.nearGasStation) 34f else 18f
                val maxFwdWalk = if (s.nearGasStation) 28f else 12f
                val minFwdWalk = if (trailerAttached) -20f else -14f
                var candLeft = (offLeft + walkVelLeft * dt).coerceIn(-maxLatWalk, maxLatWalk)
                var candFwd = (offFwd + walkVelFwd * dt).coerceIn(minFwdWalk, maxFwdWalk)

                // Separate tractor & attached-trailer hitboxes with smooth sliding push-out (walk cleanly around fifth-wheel & tires!)
                fun slideOutOfBox(halfX: Float, minZ: Float, maxZ: Float) {
                    if (abs(candLeft) < halfX && candFwd > minZ && candFwd < maxZ) {
                        val penLeft = halfX - candLeft
                        val penRight = halfX + candLeft
                        val penFront = maxZ - candFwd
                        val penBack = candFwd - minZ
                        val minPen = minOf(penLeft, penRight, penFront, penBack)
                        when (minPen) {
                            penLeft -> candLeft = halfX
                            penRight -> candLeft = -halfX
                            penFront -> candFwd = maxZ
                            else -> candFwd = minZ
                        }
                    }
                }
                slideOutOfBox(halfX = 1.48f, minZ = -2.85f, maxZ = 3.35f)
                if (trailerAttached) {
                    slideOutOfBox(halfX = 1.48f, minZ = -14.15f, maxZ = -3.65f)
                }

                val moved = kotlin.math.hypot((candLeft - offLeft).toDouble(), (candFwd - offFwd).toDouble()).toFloat()
                offLeft = candLeft
                offFwd = candFwd
                if (moved > 0.002f) {
                    footstepAccum += moved
                    if (footstepAccum >= 1.25f) {
                        footstepAccum = 0f
                        callbacks?.onFootstep()
                    }
                }
            }
            WalkPhase.OPENING_DOOR_ENTER -> {
                phaseDur = 0.95f
                val p = (walkPhaseTimer / phaseDur).coerceIn(0f, 1f)
                val ease = p * p * (3f - 2f * p)
                // Walk cleanly outside the door swing arc to the rear doorway spot before stepping in
                offLeft = enterStartLeft + (doorStageLeft - enterStartLeft) * ease
                offFwd = enterStartFwd + (doorStageFwd - enterStartFwd) * ease
                val openT = ((p - 0.14f) / 0.86f).coerceIn(0f, 1f)
                val openEase = openT * openT * (3f - 2f * openT)
                doorAngle = openEase * maxDoorAngleDeg
                if (walkPhaseTimer >= phaseDur) {
                    offLeft = doorStageLeft
                    offFwd = doorStageFwd
                    doorAngle = maxDoorAngleDeg
                    nextPhase = WalkPhase.STEPPING_IN
                    walkPhaseTimer = 0f
                    report = "Subiendo a la cabina..."
                }
            }
            WalkPhase.STEPPING_IN -> {
                phaseDur = 1.05f
                val p = (walkPhaseTimer / phaseDur).coerceIn(0f, 1f)
                val ease = p * p * (3f - 2f * p)
                // Door stays wide open at 78 deg; climb straight through clear rear doorway corridor
                doorAngle = maxDoorAngleDeg
                offLeft = doorStageLeft + (0.48f - doorStageLeft) * ease
                offFwd = doorStageFwd + (0.18f - doorStageFwd) * ease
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
                offLeft = 0.48f
                offFwd = 0.18f
                doorAngle = maxDoorAngleDeg * (1f - ease)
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

        // Keep hood opening/closing fluidly during walk-around inspection and track door hand animation!
        val targetHoodAng = if (hoodOpen) 68f else 0f
        hoodOpenAngleDeg += (targetHoodAng - hoodOpenAngleDeg) * min(1f, dt * 4.5f)
        doorHandTimer = when (nextPhase) {
            WalkPhase.OPENING_DOOR_EXIT, WalkPhase.OPENING_DOOR_ENTER, WalkPhase.CLOSING_DOOR_ENTER -> 0.50f
            else -> (doorHandTimer - dt).coerceAtLeast(0f)
        }
        leftStalkHandTimer = (leftStalkHandTimer - dt).coerceAtLeast(0f)
        rightSwitchHandTimer = (rightSwitchHandTimer - dt).coerceAtLeast(0f)
        hornHandTimer = (hornHandTimer - dt).coerceAtLeast(0f)
        radioHandTimer = (radioHandTimer - dt).coerceAtLeast(0f)
        dockAnimClock = (dockAnimClock + dt) % 1000f
        val walkOriginLoad = !loadingCompleted &&
            (couplingPhase == TrailerCouplingPhase.DETACHED_AT_ORIGIN ||
                couplingPhase == TrailerCouplingPhase.ALIGNED_FOR_COUPLING ||
                couplingPhase == TrailerCouplingPhase.HOSES_CONNECTED_GEAR_DOWN) &&
            abs(s.distanceMeters - roadWorld.originBaySVal) <= 140f
        if (walkOriginLoad) {
            loadingElapsedSec = (loadingElapsedSec + dt).coerceAtMost(loadingDurationSec)
            if (loadingElapsedSec >= loadingDurationSec) {
                loadingCompleted = true
                callbacks?.onCargoAction()
                report = "¡Remolque lleno al 100%! Ya puedes enganchar, subir patas y salir"
            }
        }
        val walkDestUnload = !unloadingCompleted &&
            (couplingPhase == TrailerCouplingPhase.PARKED_IN_DROP_BAY ||
                couplingPhase == TrailerCouplingPhase.GEAR_DOWN_NEEDS_UNCOUPLE)
        if (walkDestUnload) {
            unloadingElapsedSec = (unloadingElapsedSec + dt).coerceAtMost(unloadingDurationSec)
            if (unloadingElapsedSec >= unloadingDurationSec) {
                unloadingCompleted = true
                callbacks?.onCargoAction()
                report = "¡Descarga completa! Ya puedes desconectar mangueras y entregar"
            }
        }
        val walkOriginProg = (loadingElapsedSec / loadingDurationSec).coerceIn(0f, 1f)
        val walkDestProg = (unloadingElapsedSec / unloadingDurationSec).coerceIn(0f, 1f)
        originDockDoorFrac += ((if (walkOriginLoad) 1f else 0f) - originDockDoorFrac) * min(1f, dt * 1.1f)
        destDockDoorFrac += ((if (walkDestUnload) 1f else 0f) - destDockDoorFrac) * min(1f, dt * 1.1f)
        // Advance weather smoothly while walking around too
        weatherClock += dt
        val (walkRain, walkFog, walkBaseTod, walkCloud) = computeWeather(s.weatherMode, true, s.progressFraction, weatherClock, dt)
        val walkTod = (walkBaseTod + sleepTimeOffset) % 1.0f

        // Smoothly animate landing gear retract/deploy while standing outside!
        landingGearCur += (landingGearTarget - landingGearCur) * min(1f, dt * 3.8f)
        val walkingFree = nextPhase == WalkPhase.WALKING_INSPECT
        val nearCoupling = walkingFree && abs(offLeft) <= 4.1f && offFwd in -5.8f..-0.6f
        val nearHood = walkingFree && abs(offLeft) <= 3.0f && offFwd in 2.2f..6.5f
        val nearCabDoor = walkingFree && abs(offLeft) in 0.9f..3.9f && offFwd in -1.7f..2.0f
        val nearServiceZone = walkingFree && (
            (abs(offLeft) <= 3.2f && offFwd in 1.6f..6.4f) || // front engine / radiator
                (abs(offLeft) in 1.2f..3.9f && offFwd in -12.8f..-1.5f) // axles / tires / trailer
            )

        stepEngineVibration(dt, engineRunningNow, engineCrankingNow, rpm, 0f)
        // Gently relax per-wheel springs back to static rest when parked during walk-around
        val relax = min(1f, dt * 8f)
        flSuspY += (0f - flSuspY) * relax; frSuspY += (0f - frSuspY) * relax
        rlSuspY += (0f - rlSuspY) * relax; rrSuspY += (0f - rrSuspY) * relax
        trlSuspY += (0f - trlSuspY) * relax; trrSuspY += (0f - trrSuspY) * relax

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
            engineVibY = curVibY,
            engineVibRollRad = curVibRoll,
            engineVibPitchRad = curVibPitch,
            frontSuspLeftY = flSuspY,
            frontSuspRightY = frSuspY,
            rearSuspLeftY = rlSuspY,
            rearSuspRightY = rrSuspY,
            trailerSuspLeftY = trlSuspY,
            trailerSuspRightY = trrSuspY,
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
            pumpAnchorZ = pumpAnchor?.third ?: 0f,
            hoodOpen = hoodOpen,
            hoodOpenAngleDeg = hoodOpenAngleDeg,
            doorHandTimer = doorHandTimer,
            leftStalkHandTimer = leftStalkHandTimer,
            rightSwitchHandTimer = rightSwitchHandTimer,
            hornHandTimer = hornHandTimer,
            radioHandTimer = radioHandTimer,
            originDockDoorFrac = originDockDoorFrac,
            originForkliftProgress = if (walkOriginLoad) ((walkOriginProg * 5f) % 1f) else 0f,
            destDockDoorFrac = destDockDoorFrac,
            destForkliftProgress = if (walkDestUnload) ((walkDestProg * 4f) % 1f) else 0f,
            loadingProgress = walkOriginProg,
            isLoadingActive = walkOriginLoad,
            loadingCompleted = loadingCompleted,
            unloadingProgress = walkDestProg,
            isUnloadingActive = walkDestUnload,
            unloadingCompleted = unloadingCompleted,
            nearHood = nearHood,
            nearCabDoor = nearCabDoor,
            nearServiceZone = nearServiceZone,
            rainIntensity = walkRain,
            fogDensity = walkFog,
            timeOfDay = walkTod,
            cloudCoverage = walkCloud,
            landingGearDeployFrac = landingGearCur,
            nearCouplingZone = nearCoupling,
            trailerAttached = trailerAttached,
            hosesConnected = hosesConnected,
            trailerCouplingPhase = couplingPhase,
            cruiseControlEnabled = false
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
     * Converts factory yard local (lx, lz) into world (x, y, z, headingRad).
     * Exact same frame as TruckGLRenderer: wh = roadSample + right * 48m, yaw = roadHeading.
     */
    private fun yardLocalToWorld(isOrigin: Boolean, lx: Float, lz: Float): FloatArray {
        val bayS = if (isOrigin) roadWorld.originBaySVal else roadWorld.destBaySVal
        roadWorld.sampleInto(bayS, carSampleScratch)
        val h = carSampleScratch.headingRad
        val cosH = cos(h)
        val sinH = sin(h)
        val whX = carSampleScratch.x - cosH * 48.0f
        val whY = carSampleScratch.y + 0.06f
        val whZ = carSampleScratch.z + sinH * 48.0f
        val wx = whX + cosH * lx + sinH * lz
        val wz = whZ - sinH * lx + cosH * lz
        return floatArrayOf(wx, whY, wz, h)
    }

    /**
     * Seeds 1 real TrafficVehicle TRAILER_TRUCK already maneuvering in the origin yard and 1 entering the destination yard.
     * They stay in roadWorld.traffic permanently and merge right back onto the live highway when done!
     */
    private fun seedYardTrucks() {
        val traffic = roadWorld.traffic
        var seededOrigin = false
        var seededDest = false
        for (car in traffic) {
            if (car.isOncoming || car.type != TrafficVehicleType.TRAILER_TRUCK) continue
            if (!seededOrigin) {
                val p = yardLocalToWorld(true, 26f, -10.5f)
                car.yardState = 2
                car.yardIsOrigin = true
                car.yardTimer = 0f
                car.yardX = p[0]; car.yardY = p[1]; car.yardZ = p[2]
                car.headingRad = normalizeAngle(p[3] - 1.55f)
                car.trailerHeadingRad = car.headingRad
                car.trailerInitialized = true
                car.speedMs = 4.2f
                car.s = roadWorld.originBaySVal
                seededOrigin = true
            } else if (!seededDest) {
                val p = yardLocalToWorld(false, 42f, -5.5f)
                car.yardState = 1
                car.yardIsOrigin = false
                car.yardTimer = 0f
                car.yardX = p[0]; car.yardY = p[1]; car.yardZ = p[2]
                car.headingRad = normalizeAngle(p[3] - 1.50f)
                car.trailerHeadingRad = car.headingRad
                car.trailerInitialized = true
                car.speedMs = 5.5f
                car.s = roadWorld.destBaySVal
                seededDest = true
                break
            }
        }
    }

    /**
     * Advances a real TrafficVehicle semi-truck executing a realistic factory yard entry, wide pull-up turn,
     * hazard-flashing reverse alley-dock maneuver with live fifth-wheel trailer physics, loading pause,
     * gate exit, and seamless merge back onto the live highway spline (returns true when merged to road!).
     */
    private fun stepYardTruck(
        car: TrafficVehicle,
        dt: Float,
        idx: Int,
        playerS: Float,
        playerLat: Float,
        traffic: List<TrafficVehicle>
    ): Boolean {
        val bayS = if (car.yardIsOrigin) roadWorld.originBaySVal else roadWorld.destBaySVal
        car.blinkerLeft = false
        car.blinkerRight = false
        car.isBraking = false
        car.isReversing = false
        car.yardTimer += dt

        when (car.yardState) {
            1 -> { // Enter through wide open 28m gate toward yard apron center
                car.blinkerRight = true
                val gate = yardLocalToWorld(car.yardIsOrigin, 28.0f, -8.0f)
                val dx = gate[0] - car.yardX
                val dz = gate[2] - car.yardZ
                val dist = kotlin.math.hypot(dx.toDouble(), dz.toDouble()).toFloat()
                val tgtHeading = atan2(dx, dz)
                car.headingRad = lerpAngle(car.headingRad, tgtHeading, min(1f, dt * 2.1f))
                car.speedMs = moveToward(car.speedMs, 5.6f, 4.5f * dt)
                car.yardX += sin(car.headingRad) * car.speedMs * dt
                car.yardZ += cos(car.headingRad) * car.speedMs * dt
                car.yardY = gate[1]
                if (dist < 4.5f) {
                    car.yardState = 2
                    car.yardTimer = 0f
                }
            }
            2 -> { // Wide forward pull-up turn swinging nose outward to align for alley-dock reverse
                val subTarget = if (car.yardTimer < 4.5f) {
                    yardLocalToWorld(car.yardIsOrigin, 20.5f, -24.5f)
                } else {
                    yardLocalToWorld(car.yardIsOrigin, 23.0f, -18.5f)
                }
                val dx = subTarget[0] - car.yardX
                val dz = subTarget[2] - car.yardZ
                val dist = kotlin.math.hypot(dx.toDouble(), dz.toDouble()).toFloat()
                val tgtHeading = if (car.yardTimer < 4.5f) {
                    atan2(dx, dz)
                } else {
                    normalizeAngle(subTarget[3] + 1.82f) // nose pointing ~+104° toward gate
                }
                car.headingRad = lerpAngle(car.headingRad, tgtHeading, min(1f, dt * 1.45f))
                car.speedMs = moveToward(car.speedMs, 3.8f, 3.2f * dt)
                car.yardX += sin(car.headingRad) * car.speedMs * dt
                car.yardZ += cos(car.headingRad) * car.speedMs * dt
                car.yardY = subTarget[1]
                if (car.yardTimer >= 4.5f && dist < 3.6f) {
                    car.yardState = 3
                    car.yardTimer = 0f
                    car.speedMs = 0f
                } else if (car.yardTimer > 11.5f) {
                    car.yardState = 3
                    car.yardTimer = 0f
                    car.speedMs = 0f
                }
            }
            3 -> { // Brief pause shifting into reverse (brake lights + amber hazards ON)
                car.speedMs = 0f
                car.isBraking = true
                car.blinkerLeft = true
                car.blinkerRight = true
                if (car.yardTimer >= 1.8f) {
                    car.yardState = 4
                    car.yardTimer = 0f
                }
            }
            4 -> { // Slow realistic reverse alley-dock backing smoothly into dock bay z = -16.5m!
                car.isReversing = true
                car.blinkerLeft = true
                car.blinkerRight = true
                val dock = yardLocalToWorld(car.yardIsOrigin, 10.6f, -16.5f)
                val dx = dock[0] - car.yardX
                val dz = dock[2] - car.yardZ
                val dist = kotlin.math.hypot(dx.toDouble(), dz.toDouble()).toFloat()
                // Smoothly straighten tractor nose toward +90° (facing highway gate) while backing in
                val dockFacing = normalizeAngle(dock[3] + PI.toFloat() * 0.5f)
                val backDir = atan2(-dx, -dz)
                val blendAlign = (1f - (dist / 12f).coerceIn(0f, 1f))
                val steerTarget = lerpAngle(backDir, dockFacing, 0.45f + blendAlign * 0.55f)
                car.headingRad = lerpAngle(car.headingRad, steerTarget, min(1f, dt * 1.55f))
                val backSpeed = -(if (dist < 3.5f) 1.4f else 2.2f)
                car.speedMs = moveToward(car.speedMs, backSpeed, 2.8f * dt)
                car.yardX += sin(car.headingRad) * car.speedMs * dt
                car.yardZ += cos(car.headingRad) * car.speedMs * dt
                car.yardY = dock[1]
                // Gently straighten trailer into bay as tractor locks flush
                if (dist < 1.2f || car.yardTimer > 9.5f) {
                    car.yardX = dock[0]; car.yardZ = dock[2]
                    car.headingRad = dockFacing
                    car.trailerHeadingRad = dockFacing
                    car.trailerYawOffsetRad = 0f
                    car.speedMs = 0f
                    car.yardState = 5
                    car.yardTimer = 0f
                }
            }
            5 -> { // Parked flush at dock bay loading/unloading
                car.speedMs = 0f
                car.isBraking = true
                if (car.yardTimer >= 12.0f) {
                    car.yardState = 6
                    car.yardTimer = 0f
                }
            }
            6 -> { // Pull out forward through wide open 28m gate back toward live highway
                car.blinkerLeft = true
                val exitGate = yardLocalToWorld(car.yardIsOrigin, 44.5f, -3.5f)
                val dx = exitGate[0] - car.yardX
                val dz = exitGate[2] - car.yardZ
                val dist = kotlin.math.hypot(dx.toDouble(), dz.toDouble()).toFloat()
                val tgtHeading = atan2(dx, dz)
                car.headingRad = lerpAngle(car.headingRad, tgtHeading, min(1f, dt * 1.85f))
                car.speedMs = moveToward(car.speedMs, 6.4f, 3.8f * dt)
                car.yardX += sin(car.headingRad) * car.speedMs * dt
                car.yardZ += cos(car.headingRad) * car.speedMs * dt
                car.yardY = exitGate[1]
                if (dist < 4.5f || car.yardTimer > 11.0f) {
                    car.yardState = 7
                    car.yardTimer = 0f
                }
            }
            7 -> { // Merge smoothly onto highway right lane — NEVER disappears!
                car.blinkerLeft = true
                val mergeTargetS = (bayS + 42f).coerceAtMost(roadWorld.totalLength - 40f)
                roadWorld.sampleInto(mergeTargetS, carSampleScratch)
                val mRx = -cos(carSampleScratch.headingRad)
                val mRz = sin(carSampleScratch.headingRad)
                val mx = carSampleScratch.x + mRx * 3.4f
                val mz = carSampleScratch.z + mRz * 3.4f
                val dx = mx - car.yardX
                val dz = mz - car.yardZ
                val dist = kotlin.math.hypot(dx.toDouble(), dz.toDouble()).toFloat()
                // Yield briefly if player truck is right next to the factory exit lane
                val playerTooClose = abs(playerLat - 3.4f) < 3.6f && abs(playerS - bayS) < 22f
                val tgtSpeed = if (playerTooClose && dist > 12f) 1.5f else 10.5f
                if (playerTooClose && dist > 12f) car.isBraking = true
                val tgtHeading = atan2(dx, dz)
                car.headingRad = lerpAngle(car.headingRad, tgtHeading, min(1f, dt * 2.2f))
                car.speedMs = moveToward(car.speedMs, tgtSpeed, 4.2f * dt)
                car.yardX += sin(car.headingRad) * car.speedMs * dt
                car.yardZ += cos(car.headingRad) * car.speedMs * dt
                car.yardY = carSampleScratch.y + 0.04f

                if (dist < 5.5f || car.yardTimer > 20.0f) {
                    val (nearS, nearLat) = roadWorld.findNearestOnSpline(car.yardX, car.yardZ, bayS)
                    car.s = nearS.s.coerceIn(30f, roadWorld.totalLength - 35f)
                    car.laneOffset = nearLat.coerceIn(-4.5f, 18f)
                    car.targetLaneOffset = 3.4f
                    car.yardState = 0
                    car.yardCooldown = 65f
                    car.isReversing = false
                    car.speedMs = max(car.speedMs, 9.0f)
                    // Keep trailer smoothly aligned into merge transition
                    return true
                }
            }
        }

        // Authentic continuous fifth-wheel trailer kinematics while maneuvering in yard (both forward & reverse!)
        if (!car.trailerInitialized) {
            car.trailerHeadingRad = car.headingRad
            car.trailerInitialized = true
        }
        val trWheelbase = 7.4f
        val hitchDiff = normalizeAngle(car.headingRad - car.trailerHeadingRad)
        val artGain = if (car.speedMs < 0f) 0.52f else 1.15f
        car.trailerHeadingRad = normalizeAngle(car.trailerHeadingRad + (car.speedMs / trWheelbase) * sin(hitchDiff) * dt * artGain)
        val relYaw = normalizeAngle(car.trailerHeadingRad - car.headingRad).coerceIn(-0.62f, 0.62f)
        car.trailerHeadingRad = normalizeAngle(car.headingRad + relYaw)
        car.trailerYawOffsetRad = relYaw
        car.trailerRollVelRad += ((0f - car.trailerRollOffsetRad) * 16.0f - car.trailerRollVelRad * 4.8f) * dt
        car.trailerRollOffsetRad = (car.trailerRollOffsetRad + car.trailerRollVelRad * dt).coerceIn(-0.18f, 0.18f)
        car.trailerBounceVelY += ((0f - car.trailerBounceY) * 28.0f - car.trailerBounceVelY * 6.5f) * dt
        car.trailerBounceY = (car.trailerBounceY + car.trailerBounceVelY * dt).coerceIn(-0.18f, 0.18f)
        car.pitchRad += (0f - car.pitchRad) * min(1f, dt * 6f)
        car.rollRad += (0f - car.rollRad) * min(1f, dt * 6f)
        car.trailerPitchRad += (0f - car.trailerPitchRad) * min(1f, dt * 6f)
        car.wheelSpinRad += (car.speedMs / 0.40f) * dt
        car.s = bayS
        return false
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

    private data class WeatherSample(
        val rain: Float,
        val fog: Float,
        val tod: Float,
        val cloudCoverage: Float
    )

    private fun computeWeather(
        mode: WeatherMode,
        dynamicEnabled: Boolean,
        routeProgress: Float,
        clock: Float,
        dt: Float
    ): WeatherSample {
        // Ultra-long realistic Day -> Golden Afternoon -> Sunset -> Night -> Dawn cycle (~60 real minutes full 24h)
        val tod = (0.28f + clock * 0.00028f + routeProgress * 0.025f) % 1.0f

        if (dynamicEnabled) {
            weatherPhaseTimer += dt
            if (weatherPhaseTimer >= weatherPhaseDur) {
                weatherPhaseTimer = 0f
                when (weatherPhase) {
                    0 -> { // SUNNY finished -> storm clouds roll in
                        weatherPhase = 1
                        weatherPhaseDur = 60f + weatherRng.nextFloat() * 25f
                    }
                    1 -> { // Clouds built up -> long realistic steady rain
                        weatherPhase = 2
                        weatherPhaseDur = 140f + weatherRng.nextFloat() * 85f
                    }
                    2 -> { // Rain tapering off -> clouds drift away
                        weatherPhase = 3
                        weatherPhaseDur = 65f + weatherRng.nextFloat() * 25f
                    }
                    else -> { // Long sunny stretch
                        weatherPhase = 0
                        weatherPhaseDur = 280f + weatherRng.nextFloat() * 140f
                    }
                }
            }
            val p = (weatherPhaseTimer / weatherPhaseDur).coerceIn(0f, 1f)
            val smoothP = p * p * (3f - 2f * p)
            val targetClouds = when (weatherPhase) {
                0 -> 0.14f + sin(clock * 0.015f) * 0.08f
                1 -> 0.22f + smoothP * 0.76f
                2 -> 0.98f
                else -> 0.98f - smoothP * 0.78f
            }
            val targetRain = when (weatherPhase) {
                0 -> 0f
                1 -> if (p > 0.72f) ((p - 0.72f) / 0.28f) * 0.28f else 0f
                2 -> 0.62f + sin(clock * 0.05f) * 0.22f
                else -> (1f - smoothP) * 0.40f
            }
            curCloudCoverage += (targetClouds.coerceIn(0.10f, 1.0f) - curCloudCoverage) * min(1f, dt * 0.35f)
            curRainIntensity += (targetRain.coerceIn(0f, 0.92f) - curRainIntensity) * min(1f, dt * 0.45f)
        } else {
            curCloudCoverage += (0.20f - curCloudCoverage) * min(1f, dt * 0.5f)
            curRainIntensity += (0f - curRainIntensity) * min(1f, dt * 0.5f)
        }

        val fog = 0.0012f + curRainIntensity * 0.0040f + if (tod in 0.14f..0.24f) 0.0014f else 0f
        return WeatherSample(curRainIntensity, fog, tod, curCloudCoverage)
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
