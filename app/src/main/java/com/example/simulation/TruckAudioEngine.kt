package com.example.simulation

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import com.example.data.AudioSettings
import com.example.data.EngineSoundProfile
import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

/**
 * 44.1 kHz ultra-lightweight (0 KB asset footprint) heavy-duty diesel semi-truck audio synthesizer.
 *
 * Tuned for warm, soft, non-fatiguing phone speaker playback with authentic big-rig acoustics:
 * - Deep, throaty 15L inline-6 / V8 diesel with per-cylinder compression imbalance, half-order idle
 *   lope, resonant chrome exhaust stack cavity, and load-dependent throttle growl (zero motorcycle buzz).
 * - Multi-stage diesel ignition: heavy solenoid clunk, accelerating 24V starter cranking turns,
 *   deep compression catch flare, and diesel shutdown shudder.
 * - Dual-band pneumatic air brake treadle puff, lush relay-valve release "PSSSSS", Maxi knob pop,
 *   and air dryer governor sneeze.
 * - Massive deep triple-chime brass semi air horn (C3/E3/G3) with bell resonance and air-line tail.
 * - Warm commercial backup alarm ("bip bip") active whenever Reverse gear is engaged with engine on.
 * - Click-free master mute toggle and soft-knee warm limiter.
 */
class TruckAudioEngine : TruckAudioCallbacks {
    private val sampleRate = 44100
    private val bufferSamples = 256 // ~5.8 ms synth slice for instant response

    @Volatile private var running = false
    @Volatile private var paused = false
    @Volatile private var audioThread: Thread? = null

    @Volatile private var currentRpm = 640f
    @Volatile private var currentThrottle = 0f
    @Volatile private var currentTurbo = 0f
    @Volatile private var currentSpeedKmh = 0f
    @Volatile private var engineRunning = true
    @Volatile private var engineCranking = false
    @Volatile private var isOffRoad = false
    @Volatile private var jakeActive = false
    @Volatile private var hornActive = false
    @Volatile private var reverseGear = false
    @Volatile private var lowAirAlarm = false
    @Volatile private var rainIntensity = 0f
    @Volatile private var fanActive = false
    @Volatile private var compressorCharging = false
    @Volatile private var engineVol = 0.55f
    @Volatile private var effectsVol = 0.58f
    @Volatile private var soundMuted = false
    @Volatile private var inNeutral = false

    // One-shot impulse timers
    @Volatile private var hissTimer = 0f
    @Volatile private var hissDuration = 0.72f
    @Volatile private var hissStrength = 0f
    @Volatile private var sneezeTimer = 0f
    @Volatile private var shiftClunkTimer = 0f
    @Volatile private var blinkerTickTimer = 0f
    @Volatile private var blinkerHighTone = true
    @Volatile private var blowOffTimer = 0f
    @Volatile private var blowOffStrength = 0f
    @Volatile private var parkingPopTimer = 0f
    @Volatile private var grindTimer = 0f
    @Volatile private var collisionTimer = 0f
    @Volatile private var collisionStrength = 0f
    @Volatile private var aiHornTimer = 0f
    @Volatile private var aiHornTotalDur = 0.55f
    @Volatile private var aiHornType = TrafficVehicleType.SEDAN
    @Volatile private var aiHornGain = 1.0f
    @Volatile private var aiHornDoubleTap = false
    @Volatile private var refuelChimeTimer = 0f
    @Volatile private var starterClickTimer = 0f
    @Volatile private var crankProgress = 0f
    @Volatile private var engineCatchTimer = 0f
    @Volatile private var shutdownShudderTimer = 0f
    @Volatile private var doorTimer = 0f
    @Volatile private var doorOpening = true
    @Volatile private var footstepTimer = 0f
    @Volatile private var rainDropTimer = 0f
    @Volatile private var rainDropFreq = 1200f
    @Volatile private var refuelFlowActive = false
    @Volatile private var cargoActionTimer = 0f
    @Volatile private var roadBumpTimer = 0f
    @Volatile private var roadBumpStrength = 0f
    @Volatile private var policeSirenActive = false
    @Volatile private var hoodOpenNow = false
    @Volatile private var tollBeepTimer = 0f
    @Volatile private var hoodLatchTimer = 0f
    @Volatile private var hoodOpening = true
    @Volatile private var autoClutchTimer = 0f
    @Volatile private var autoClutchDur = 0.28f
    @Volatile private var autoClutchIsUpshift = true
    @Volatile private var soundProfile = EngineSoundProfile(
        baseFreqMult = 1.0f,
        subWeight = 0.72f,
        gritWeight = 0.18f,
        secondHarm = 0.30f,
        injWeight = 0.12f,
        jakeMul = 1.1f,
        turboMul = 0.36f,
        isV8 = false,
        mufflerCutoff = 1.0f,
        engineChar = 0
    )

    // Live ambient passing/yard AI semi-trailer acoustics (zero allocations)
    @Volatile private var aiSemiGain = 0f
    @Volatile private var aiSemiPitch = 1f
    @Volatile private var aiSemiRpmNorm = 0.2f
    @Volatile private var aiSemiReversing = false
    @Volatile private var aiSemiHissTimer = 0f
    @Volatile private var aiSemiHissStrength = 0f

    // Subtle real-world per-cylinder compression variance (gives authentic diesel chug instead of synth buzz!)
    private val cylWeights6 = floatArrayOf(1.04f, 0.90f, 1.08f, 0.92f, 1.02f, 0.89f)
    private val cylWeights8 = floatArrayOf(1.05f, 0.88f, 1.02f, 0.94f, 1.08f, 0.89f, 1.00f, 0.93f)

    fun setEngineProfile(profile: EngineSoundProfile) {
        soundProfile = profile
    }

    fun start() {
        if (running) return
        running = true
        paused = false
        audioThread = Thread { runSynthLoop() }.apply {
            name = "TractoAudio44k"
            priority = Thread.MAX_PRIORITY
            start()
        }
    }

    fun setPaused(isPaused: Boolean) {
        paused = isPaused
        if (isPaused) {
            hornActive = false
        }
    }

    fun stop() {
        running = false
        paused = false
        runCatching { audioThread?.join(300) }
        audioThread = null
    }

    fun updateFromPhysics(sim: TruckSimulationState, settings: AudioSettings) {
        currentRpm = sim.rpm
        currentThrottle = sim.throttleInput
        currentTurbo = sim.turboBoostPsi
        currentSpeedKmh = sim.speedKmh
        engineRunning = sim.engineRunning
        engineCranking = sim.engineCranking
        isOffRoad = sim.isOffRoad
        jakeActive = sim.jakeBrakeActiveNow
        hornActive = sim.hornActive
        // Real commercial backup alarm sounds immediately whenever Reverse is selected with ignition on
        reverseGear = sim.gear < 0 && sim.engineRunning
        inNeutral = sim.gear == 0
        lowAirAlarm = sim.lowAirWarning
        rainIntensity = sim.rainIntensity
        fanActive = sim.engineRunning && sim.engineTempC > 94f
        compressorCharging = sim.engineRunning && sim.primaryAirPsi < 120f
        hoodOpenNow = sim.hoodOpen
        engineVol = settings.engineVolume
        effectsVol = settings.effectsVolume
        soundMuted = settings.muted
    }

    override fun onAirBrakeExhaust(intensity: Float) {
        val clamped = intensity.coerceIn(0.30f, 1.0f)
        hissStrength = clamped
        hissDuration = if (clamped >= 0.85f) 0.78f else 0.42f
        hissTimer = hissDuration
    }

    override fun onGovernorSneeze() {
        sneezeTimer = 0.34f
    }

    override fun onParkingBrakeToggle(engaged: Boolean) {
        hissStrength = if (engaged) 1.0f else 0.86f
        hissDuration = 0.82f
        hissTimer = hissDuration
        parkingPopTimer = 0.08f
    }

    override fun onGearShift() {
        shiftClunkTimer = 0f
    }

    override fun onAutoShiftClutchSpace(isUpshift: Boolean) {
        autoClutchIsUpshift = isUpshift
        autoClutchDur = if (isUpshift) 0.30f else 0.25f
        autoClutchTimer = autoClutchDur
    }

    override fun onGearGrind() {
        grindTimer = 0.24f
    }

    override fun onBlinkerTick(onPhase: Boolean) {
        blinkerHighTone = onPhase
        blinkerTickTimer = 0.032f
    }

    override fun onTurboBlowOff(intensity: Float) {
        blowOffStrength = intensity
        blowOffTimer = 0.44f
    }

    override fun onCollisionImpact(intensity: Float) {
        collisionStrength = intensity.coerceIn(0.25f, 1.0f)
        collisionTimer = 0.40f
    }

    override fun onAiHorn(vehicleType: TrafficVehicleType, distanceMeters: Float) {
        if (aiHornTimer <= 0.04f) {
            aiHornType = vehicleType
            val distAtten = (1f - (distanceMeters / 135f)).coerceIn(0.18f, 1.0f)
            aiHornGain = distAtten * distAtten
            val isDouble = vehicleType == TrafficVehicleType.SEDAN || vehicleType == TrafficVehicleType.PICKUP
            aiHornDoubleTap = isDouble
            aiHornTotalDur = when (vehicleType) {
                TrafficVehicleType.SEDAN -> if (isDouble) 0.62f else 0.36f
                TrafficVehicleType.PICKUP -> if (isDouble) 0.68f else 0.42f
                TrafficVehicleType.COACH_BUS -> 0.78f
                TrafficVehicleType.TRAILER_TRUCK -> 1.05f
            }
            aiHornTimer = aiHornTotalDur
        }
    }

    override fun onRefuelComplete() {
        refuelChimeTimer = 0.35f
    }

    override fun onEngineCrank() {
        starterClickTimer = 0.11f
        crankProgress = 0f
    }

    override fun onEngineCatch() {
        engineCatchTimer = 0.92f
    }

    override fun onEngineStop() {
        shutdownShudderTimer = 0.72f
        crankProgress = 0f
    }

    override fun onDoorOpenClose(opening: Boolean) {
        doorOpening = opening
        doorTimer = 0.24f
    }

    override fun onFootstep() {
        footstepTimer = 0.09f
    }

    override fun onRefuelFlow(active: Boolean) {
        refuelFlowActive = active
    }

    override fun onCargoAction() {
        cargoActionTimer = 0.55f
    }

    override fun onRoadBump(intensity: Float) {
        roadBumpStrength = intensity.coerceIn(0.2f, 1.0f)
        roadBumpTimer = 0.24f
    }

    override fun onPoliceSiren(active: Boolean) {
        policeSirenActive = active
    }

    override fun onTollPaid(feeMxn: Int) {
        tollBeepTimer = 0.28f
    }

    override fun onHoodToggle(opening: Boolean) {
        hoodOpening = opening
        hoodLatchTimer = 0.24f
    }

    override fun onNearbyTrafficSemi(
        gain: Float,
        pitch: Float,
        rpmNorm: Float,
        reversing: Boolean,
        brakeHiss: Float
    ) {
        aiSemiGain = gain.coerceIn(0f, 1f)
        aiSemiPitch = pitch.coerceIn(0.84f, 1.16f)
        aiSemiRpmNorm = rpmNorm.coerceIn(0.16f, 1f)
        aiSemiReversing = reversing
        if (brakeHiss > 0.04f && aiSemiHissTimer <= 0.08f) {
            aiSemiHissStrength = brakeHiss.coerceIn(0.08f, 0.42f)
            aiSemiHissTimer = 0.48f
        }
    }

    private fun runSynthLoop() {
        val minBufBytes = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(bufferSamples * 4)

        val track = runCatching {
            val builder = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBufBytes)
                .setTransferMode(AudioTrack.MODE_STREAM)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                builder.setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
            }
            builder.build()
        }.getOrNull() ?: return

        runCatching { track.play() }.onFailure {
            track.release()
            return
        }

        val pcm = ShortArray(bufferSamples)
        val rng = Random(1337)

        // Diesel oscillators & filter states
        var enginePhase = 0f
        var prevEnginePhase = 0f
        var subPhase = 0f
        var lopePhase = 0f
        var cylIndex = 0
        var crankPhase = 0f
        var starterPhase = 0f
        var turboPhase = 0f
        var jakeModPhase = 0f
        var compPhase = 0f
        var puffEnv = 0f

        // Smooth envelopes (avoid zipper/clicks!)
        var smoothThrottle = 0f
        var smoothRpm = 640f
        var muteGain = 1f

        // Air horn oscillators & bell filter
        var hornPhase1 = 0f
        var hornPhase2 = 0f
        var hornPhase3 = 0f
        var hornPhase4 = 0f
        var hornBellLp1 = 0f
        var hornBellLp2 = 0f
        var hornTail = 0f

        // AI horn
        var aiHornPhase1 = 0f
        var aiHornPhase2 = 0f
        var aiHornPhase3 = 0f
        var aiHornLp = 0f

        // Utility clocks & phases
        var buzzerPhase = 0f
        var relayPhase = 0f
        var alarmClock = 0f
        var reverseClock = 0f
        var thunderCooldown = 8f
        var thunderTimer = 0f
        var rainDropPhase = 0f
        var rainDropCooldown = 0.08f
        var refuelPhase = 0f
        var sirenPhase = 0f
        var sirenOsc = 0f

        // Multi-stage acoustic filters (muffler body + exhaust stack resonance + air-brake bandpass)
        var dieselLp1 = 0f
        var dieselLp2 = 0f
        var dieselLp3 = 0f
        var stackRes1 = 0f
        var stackRes2 = 0f
        var subLp = 0f
        var noiseLp = 0f
        var midNoiseLp = 0f
        var rumbleLp = 0f
        var airBandLp = 0f
        var airBandHpPrev = 0f
        var prevNoise = 0f
        var aiSemiPhase = 0f
        var aiSemiSubPhase = 0f
        var aiSemiLp1 = 0f
        var aiSemiLp2 = 0f
        var aiSemiSmoothGain = 0f
        var aiSemiRevClock = 0f
        var aiSemiBeepPhase = 0f

        val dt = 1f / sampleRate
        val twoPi = 2f * PI.toFloat()
        var wasTrackPaused = false

        while (running) {
            if (paused) {
                if (!wasTrackPaused) {
                    runCatching {
                        track.pause()
                        track.flush()
                    }
                    wasTrackPaused = true
                }
                runCatching { Thread.sleep(24L) }
                continue
            } else if (wasTrackPaused) {
                runCatching { track.play() }
                wasTrackPaused = false
            }

            val targetRpm = currentRpm
            val targetThrottle = currentThrottle.coerceIn(0f, 1f)
            val turbo = currentTurbo
            val speedKmh = currentSpeedKmh
            val engOn = engineRunning
            val crank = engineCranking
            val offRoad = isOffRoad
            val jake = jakeActive
            val horn = hornActive
            val rev = reverseGear
            val lowAir = lowAirAlarm
            val rain = rainIntensity
            val fanOn = fanActive
            val compOn = compressorCharging
            val hoodBoost = if (hoodOpenNow) 1.24f else 1.0f
            val eVol = engineVol.coerceIn(0f, 1f) * hoodBoost
            val sVol = effectsVol.coerceIn(0f, 1f)
            val muteTarget = if (soundMuted) 0f else 1f
            val prof = soundProfile
            val cylCount = if (prof.isV8) 8 else 6
            val cylWeights = if (prof.isV8) cylWeights8 else cylWeights6
            val cylFactor = if (prof.isV8) 4.0f else 3.0f

            if (rain > 0.6f) {
                thunderCooldown -= bufferSamples * dt
                if (thunderCooldown <= 0f) {
                    thunderTimer = 2.6f
                    thunderCooldown = 9f + rng.nextFloat() * 10f
                }
            }

            for (i in 0 until bufferSamples) {
                // Smooth control tracking to prevent abrupt jumps
                smoothThrottle += (targetThrottle - smoothThrottle) * 0.0028f
                smoothRpm += (targetRpm - smoothRpm) * 0.0022f
                muteGain += (muteTarget - muteGain) * 0.0045f

                // Fast exit when fully muted
                if (muteGain < 0.0005f && muteTarget == 0f) {
                    pcm[i] = 0
                    continue
                }

                // Multi-band noise sources
                val white = rng.nextFloat() * 2f - 1f
                noiseLp += (white - noiseLp) * 0.22f        // soft warm hiss
                midNoiseLp += (white - midNoiseLp) * 0.085f // deep air / detonation body
                rumbleLp += (white - rumbleLp) * 0.022f     // deep sub rumble (< 160 Hz)
                val hpNoise = white - prevNoise
                prevNoise = white * 0.78f

                // Smooth pneumatic air-brake bandpass noise (~1.6–3.4 kHz, airy and real, never harsh!)
                val airHp = white - airBandHpPrev
                airBandHpPrev += (white - airBandHpPrev) * 0.26f
                airBandLp += (airHp - airBandLp) * 0.34f

                var dieselSample = 0f
                var turboSample = 0f

                if (crank) {
                    // Authentic 1.55s heavy 24V diesel startup cranking (accelerating chug-chug-chug!)
                    crankProgress = (crankProgress + dt / 1.55f).coerceIn(0f, 1f)
                    val crankHz = 3.1f + crankProgress * 2.8f + sin(crankProgress * PI.toFloat()) * 0.4f
                    crankPhase += crankHz * dt
                    if (crankPhase >= 1f) crankPhase -= 1f
                    starterPhase += (138f + crankProgress * 72f) * dt
                    if (starterPhase >= 1f) starterPhase -= 1f

                    // Slow heavy compression turn pulses + geared 24V starter hum
                    val compShape = sin(crankPhase * twoPi)
                    val compressDip = if (compShape > 0.15f) 1.0f else 0.18f
                    val heavyChug = (rumbleLp * 2.6f + midNoiseLp * 0.65f +
                        sin(crankPhase * twoPi) * 0.38f +
                        sin(crankPhase * 2f * twoPi) * 0.20f) * compressDip
                    val starterGear = (sin(starterPhase * twoPi) * 0.16f +
                        sin(starterPhase * 2f * twoPi) * 0.07f) * (0.68f + 0.32f * compressDip)
                    val preCatch = if (crankProgress > 0.74f) {
                        val f = (crankProgress - 0.74f) / 0.26f
                        midNoiseLp * f * f * 0.65f
                    } else 0f
                    dieselSample = (heavyChug * 0.85f + starterGear * 0.72f + preCatch) * 0.92f
                } else if (engOn || smoothRpm > 120f) {
                    // Authentic diesel ignition catch flare right after starter releases!
                    var catchRpmBoost = 0f
                    var catchVolBoost = 1f
                    if (engineCatchTimer > 0f) {
                        engineCatchTimer -= dt
                        val p = (engineCatchTimer / 0.92f).coerceIn(0f, 1f)
                        val flare = sin(p * PI.toFloat())
                        catchRpmBoost = 290f * flare
                        catchVolBoost = 1f + 0.62f * flare
                    }

                    val effRpm = (smoothRpm + catchRpmBoost).coerceAtLeast(180f)
                    val rpmFrac = ((effRpm - 550f) / 1600f).coerceIn(0f, 1f)
                    val accelBright = (rpmFrac * 0.72f + smoothThrottle * 0.28f).coerceIn(0f, 1f)

                    // Smooth clean pitch climb from deep bass idle ("grave") up to fuller crisp tone ("agudo") as you accelerate!
                    val pitchScale = 0.78f + rpmFrac * 0.92f + smoothThrottle * 0.14f
                    val baseIdleHz = when (prof.engineChar) {
                        1, 7 -> 36f // CAT C15 / Mack MP8 extra-deep heavy diesel
                        4 -> 42f    // Scania DC16 V8 deep rhythmic rumble
                        0, 6 -> 40f // Cummins ISX15 / MAN D26 punchy mid-low
                        else -> 38f // Detroit / Volvo / Mercedes smooth warm idle
                    }
                    val fireFreq = baseIdleHz * pitchScale * prof.baseFreqMult.coerceIn(0.84f, 1.14f)
                    val subFreq = fireFreq * 0.50f
                    val lopeFreq = fireFreq / cylCount.toFloat()

                    prevEnginePhase = enginePhase
                    enginePhase += fireFreq * dt; if (enginePhase >= 1f) enginePhase -= 1f
                    subPhase += subFreq * dt; if (subPhase >= 1f) subPhase -= 1f
                    lopePhase += lopeFreq * dt; if (lopePhase >= 1f) lopePhase -= 1f

                    // PURE HARMONIC DIESEL (ZERO white noise, ZERO static, ZERO AM-radio crackle!)
                    val h05 = sin(subPhase * twoPi)                    // Deep chest sub-bass
                    val h10 = sin(enginePhase * twoPi)                 // Clean main cylinder tone
                    val h15 = sin((subPhase * 3f) * twoPi)             // Warm low diesel growl
                    val h20 = sin((enginePhase * 2f) * twoPi)          // Rising pitch clarity when accelerating
                    val h30 = sin((enginePhase * 3f) * twoPi)          // Subtle bright tone at high RPM

                    // Smooth unique harmonic voicing per truck engine (engineChar 0..7)
                    val brightMix = 0.12f + accelBright * 0.44f
                    val highMix = accelBright * accelBright * 0.18f
                    val cleanBody = when (prof.engineChar) {
                        4 -> { // Scania DC16 V8: silky smooth cross-plane V8 dual-bank rumble
                            val bank2 = sin((enginePhase + 0.37f) * twoPi)
                            h05 * 0.46f + (h10 * 0.55f + bank2 * 0.38f) * 0.72f +
                                h15 * (0.28f + accelBright * 0.14f) + h20 * (brightMix * 0.95f) + h30 * (highMix * 0.90f)
                        }
                        1 -> { // CAT C15: extra-deep hollow smooth diesel bass
                            h05 * 0.62f + h10 * 0.68f + h15 * (0.22f + accelBright * 0.12f) +
                                h20 * (brightMix * 0.78f) + h30 * (highMix * 0.55f)
                        }
                        7 -> { // Mack MP8: heavy deep lugging straight-6
                            h05 * 0.58f + h10 * 0.66f + h15 * (0.24f + accelBright * 0.12f) +
                                h20 * (brightMix * 0.82f) + h30 * (highMix * 0.60f)
                        }
                        0 -> { // Cummins ISX15 / X15: punchy clean American inline-6
                            h05 * 0.50f + h10 * 0.68f + h15 * (0.20f + accelBright * 0.12f) +
                                h20 * (brightMix * 0.98f) + h30 * (highMix * 0.85f)
                        }
                        6 -> { // MAN D26 / D38: crisp clean Euro inline-6
                            h05 * 0.44f + h10 * 0.66f + h15 * (0.18f + accelBright * 0.10f) +
                                h20 * (brightMix * 1.02f) + h30 * (highMix * 0.82f)
                        }
                        else -> { // Detroit DD15 / Volvo D13-16 / Mercedes OM471 / PACCAR MX-13: ultra-smooth refined diesel
                            h05 * 0.48f + h10 * 0.70f + h15 * (0.14f + accelBright * 0.08f) +
                                h20 * (brightMix * 0.76f) + h30 * (highMix * 0.55f)
                        }
                    }

                    // In Neutral: rock-steady, calm, quiet, even idle purr (zero wobble or sputter!).
                    // In gear: very subtle smooth breathing motion at low RPM only.
                    val lopeAmt = if (inNeutral) 0.0f else (1f - rpmFrac) * 0.055f
                    val smoothMod = 1f + sin(lopePhase * twoPi) * lopeAmt

                    // Clean 2-pole gentle tone filter (keeps it smooth & rich, opens cleanly from bass to brighter high-RPM)
                    val toneCut = (0.042f + accelBright * 0.115f) *
                        prof.mufflerCutoff.coerceIn(0.88f, 1.16f) *
                        (if (hoodOpenNow) 1.22f else 1.0f)
                    val safeCut = toneCut.coerceIn(0.036f, 0.22f)
                    dieselLp1 += (cleanBody * smoothMod - dieselLp1) * safeCut
                    dieselLp2 += (dieselLp1 - dieselLp2) * (safeCut * 1.25f)

                    // Quiet steady purr in Neutral; smooth dynamic swell from slow to floored gas!
                    val engFade = ((smoothRpm - 100f) / 500f).coerceIn(0f, 1f)
                    val speedPresence = (speedKmh / 100f).coerceIn(0f, 1f) * 0.14f
                    val throttleDynamics = if (inNeutral && smoothThrottle < 0.08f) {
                        0.26f // Calm, quiet, steady Neutral idle
                    } else {
                        0.32f + smoothThrottle * 0.62f + speedPresence + rpmFrac * 0.18f
                    }

                    // Brief smooth torque-interrupt space on auto shifts
                    val clutchDipMult = if (autoClutchTimer > 0f) {
                        val frac = 1f - (autoClutchTimer / autoClutchDur).coerceIn(0f, 1f)
                        when {
                            frac < 0.28f -> 1f - (frac / 0.28f) * 0.72f
                            frac < 0.62f -> 0.28f
                            else -> 0.28f + ((frac - 0.62f) / 0.38f) * 0.72f
                        }
                    } else 1f

                    dieselSample = dieselLp2 * throttleDynamics * catchVolBoost * engFade * clutchDipMult * 0.72f

                    // Clean harmonic Jake Brake compression pulse (ZERO white noise static!)
                    if (jake) {
                        jakeModPhase += (fireFreq * 0.45f) * dt
                        if (jakeModPhase >= 1f) jakeModPhase -= 1f
                        val jEnv = 0.55f + 0.45f * sin(jakeModPhase * twoPi)
                        val jBody = (h05 * 0.55f + h10 * 0.52f + h15 * 0.28f)
                        dieselSample = dieselSample * 0.55f + jBody * jEnv * 0.38f * prof.jakeMul
                    }

                    // Pure clean whistling turbocharger spool (100% pure sine sweep, ZERO static hiss!)
                    val turboDrive = (smoothThrottle * 0.65f + (turbo / 34f).coerceIn(0f, 1f) * 0.75f).coerceIn(0f, 1f)
                    if (!inNeutral && (turboDrive > 0.12f || rpmFrac > 0.22f)) {
                        val turboFreq = 680f + rpmFrac * 620f + turbo * 26f
                        turboPhase += turboFreq * dt; if (turboPhase >= 1f) turboPhase -= 1f
                        val spoolGain = (turboDrive * 0.72f + rpmFrac * 0.28f).coerceIn(0f, 1f)
                        turboSample = (sin(turboPhase * twoPi) * 0.80f + sin(turboPhase * 2f * twoPi) * 0.20f) *
                            spoolGain * spoolGain * 0.036f * prof.turboMul.coerceIn(0.65f, 1.35f)
                    }
                    if (blowOffTimer > 0f) {
                        blowOffTimer -= dt
                        val env = (blowOffTimer / 0.44f).coerceIn(0f, 1f)
                        val flutter = 0.58f + 0.42f * sin(blowOffTimer * 30f)
                        turboSample += sin(turboPhase * twoPi) * env * flutter * blowOffStrength * 0.025f
                    }
                }

                // Clean deep key-off diesel spin-down shudder (no harsh white noise!)
                if (shutdownShudderTimer > 0f) {
                    shutdownShudderTimer -= dt
                    val env = (shutdownShudderTimer / 0.72f).coerceIn(0f, 1f)
                    val dropHz = 18f + env * 22f
                    subPhase += dropHz * dt; if (subPhase >= 1f) subPhase -= 1f
                    dieselSample += sin(subPhase * twoPi) * env * env * 0.34f
                }

                var fxSample = 0f

                // Heavy starter solenoid brass relay CLUNK!
                if (starterClickTimer > 0f) {
                    starterClickTimer -= dt
                    val p = (starterClickTimer / 0.11f).coerceIn(0f, 1f)
                    val t = 0.11f - starterClickTimer
                    val clunk = sin(t * 140f) * 0.55f * p * p
                    fxSample += (clunk + rumbleLp * 1.25f * p + hpNoise * 0.28f * p * p) * 0.65f
                }

                // Heavy cab door latch / air-sealed slam
                if (doorTimer > 0f) {
                    doorTimer -= dt
                    val env = (doorTimer / 0.24f).coerceIn(0f, 1f)
                    if (doorOpening) {
                        val t = 0.24f - doorTimer
                        val latchClick = if (t < 0.045f) hpNoise * 0.52f * (1f - t / 0.045f) else 0f
                        val creak = sin(t * 240f + sin(t * 36f) * 2.0f) * 0.08f * env
                        fxSample += (latchClick + creak + rumbleLp * 0.38f * env)
                    } else {
                        val thump = sin((0.24f - doorTimer) * 120f) * 0.46f * env * env
                        fxSample += (rumbleLp * 1.75f + thump + hpNoise * 0.25f) * env * 0.80f
                    }
                }

                // Footsteps during inspection walk-around
                if (footstepTimer > 0f) {
                    footstepTimer -= dt
                    val env = (footstepTimer / 0.09f).coerceIn(0f, 1f)
                    fxSample += (rumbleLp * 0.80f + noiseLp * 0.45f) * env * env * 0.42f
                }

                // Keep paved highway completely clean so only the diesel engine & turbo are heard (gravel crunch only off-road)
                val speedNorm = (speedKmh / 110f).coerceIn(0f, 1.2f)
                if (speedNorm > 0.04f && offRoad) {
                    val crunch = if (rng.nextFloat() < 0.04f) noiseLp * 0.16f else 0f
                    fxSample += crunch * speedNorm
                }

                // Authentic Pneumatic Air Brake Exhaust ("PSSSSSSSHHHT!" — dual-band relay valve!)
                if (hissTimer > 0f) {
                    hissTimer -= dt
                    val dur = hissDuration.coerceAtLeast(0.15f)
                    val p = (hissTimer / dur).coerceIn(0f, 1f)
                    val t = dur - hissTimer
                    val attack = (t / 0.022f).coerceIn(0f, 1f)
                    val initialPop = if (t < 0.05f) rumbleLp * 1.45f * (1f - t / 0.05f) else 0f
                    val shapedAir = airBandLp * 0.72f + noiseLp * 0.24f + midNoiseLp * 0.20f
                    val decay = p * p * 0.55f + p * 0.45f
                    fxSample += (initialPop + shapedAir * decay * attack) * hissStrength * 0.76f
                }

                // Suspension pothole / bump thud
                if (roadBumpTimer > 0f) {
                    roadBumpTimer -= dt
                    val env = (roadBumpTimer / 0.24f).coerceIn(0f, 1f)
                    val t = 0.24f - roadBumpTimer
                    val suspThump = sin(t * 72f + (1f - env) * 5f) * 0.55f * env * env
                    fxSample += (suspThump + rumbleLp * 1.05f * env) * roadBumpStrength * 0.68f
                }

                // Subtle federal police patrol siren
                if (policeSirenActive) {
                    sirenPhase = (sirenPhase + dt) % 1.15f
                    val sirenFreq = if (sirenPhase < 0.57f) 640f else 860f
                    sirenOsc += sirenFreq * dt
                    if (sirenOsc >= 1f) sirenOsc -= 1f
                    fxSample += sin(sirenOsc * twoPi) * 0.065f
                }

                // Maxi parking knob mechanical pop
                if (parkingPopTimer > 0f) {
                    parkingPopTimer -= dt
                    val p = (parkingPopTimer / 0.08f).coerceIn(0f, 1f)
                    fxSample += (rumbleLp * 1.65f + hpNoise * 0.36f) * p * 0.80f
                }

                // Air dryer governor sneeze ("PSSSH-tu!")
                if (sneezeTimer > 0f) {
                    sneezeTimer -= dt
                    val p = (sneezeTimer / 0.34f).coerceIn(0f, 1f)
                    val attack = ((0.34f - sneezeTimer) / 0.015f).coerceIn(0f, 1f)
                    fxSample += (airBandLp * 0.76f + noiseLp * 0.28f + rumbleLp * 0.35f) * p * p * attack * 0.72f
                }

                // Smooth AMT auto-shift pneumatic clutch sigh
                if (shiftClunkTimer > 0f) shiftClunkTimer = 0f
                if (autoClutchTimer > 0f) {
                    autoClutchTimer -= dt
                    val frac = 1f - (autoClutchTimer / autoClutchDur).coerceIn(0f, 1f)
                    val airEnv = sin(frac * PI.toFloat())
                    val breath = if (autoClutchIsUpshift) {
                        (airBandLp * 0.16f + noiseLp * 0.10f) * airEnv * airEnv
                    } else {
                        (noiseLp * 0.12f + rumbleLp * 0.22f) * airEnv
                    }
                    val softThump = if (frac in 0.16f..0.28f) rumbleLp * 0.30f * sin(((frac - 0.16f) / 0.12f) * PI.toFloat()) else 0f
                    fxSample += breath + softThump
                }

                // Loading/unloading dock hydraulic release + soft chime
                if (cargoActionTimer > 0f) {
                    cargoActionTimer -= dt
                    val t = 0.55f - cargoActionTimer
                    val env = (cargoActionTimer / 0.55f).coerceIn(0f, 1f)
                    val airHiss = if (t < 0.25f) (airBandLp * 0.28f + rumbleLp * 0.20f) * (1f - t / 0.25f) else 0f
                    val chimeFreq = when {
                        t < 0.18f -> 523.25f
                        t < 0.34f -> 659.25f
                        else -> 783.99f
                    }
                    fxSample += airHiss + sin(t * chimeFreq * twoPi) * 0.085f * env
                }

                // Metallic gear grind
                if (grindTimer > 0f) {
                    grindTimer -= dt
                    val env = (grindTimer / 0.24f).coerceIn(0f, 1f)
                    fxSample += sin(grindTimer * 220f) * (0.5f + 0.5f * hpNoise) * env * 0.34f
                }

                // Collision impact (metallic crunch + deep frame thud)
                if (collisionTimer > 0f) {
                    collisionTimer -= dt
                    val env = (collisionTimer / 0.40f).coerceIn(0f, 1f)
                    val frameThud = sin((0.40f - collisionTimer) * 84f) * 0.45f * env
                    fxSample += (rumbleLp * 1.65f + frameThud + hpNoise * 0.50f) * env * env * collisionStrength * 0.88f
                }

                // Vehicle-specific Traffic Horns (huge deep air horns for passing semis!)
                if (aiHornTimer > 0f) {
                    aiHornTimer -= dt
                    val t = aiHornTotalDur - aiHornTimer
                    val env: Float = if (aiHornDoubleTap) {
                        val tap1 = if (t < 0.22f) (t / 0.018f).coerceAtMost(1f) * ((0.22f - t) / 0.03f).coerceIn(0f, 1f) else 0f
                        val gapStart = 0.31f
                        val tap2 = if (t >= gapStart && t < aiHornTotalDur) {
                            ((t - gapStart) / 0.018f).coerceAtMost(1f) * ((aiHornTotalDur - t) / 0.045f).coerceIn(0f, 1f)
                        } else 0f
                        if (tap1 > tap2) tap1 else tap2
                    } else {
                        (t / 0.032f).coerceIn(0f, 1f) * (aiHornTimer / 0.16f).coerceIn(0f, 1f)
                    }

                    val f1: Float; val f2: Float; val f3: Float; val hornCutoff: Float; val hornVol: Float
                    when (aiHornType) {
                        TrafficVehicleType.SEDAN -> {
                            f1 = 408f; f2 = 512f; f3 = 816f; hornCutoff = 0.22f; hornVol = 0.20f
                        }
                        TrafficVehicleType.PICKUP -> {
                            f1 = 330f; f2 = 415f; f3 = 660f; hornCutoff = 0.18f; hornVol = 0.22f
                        }
                        TrafficVehicleType.COACH_BUS -> {
                            f1 = 196f; f2 = 247f; f3 = 294f; hornCutoff = 0.13f; hornVol = 0.28f
                        }
                        TrafficVehicleType.TRAILER_TRUCK -> {
                            f1 = 138.6f; f2 = 174.6f; f3 = 207.7f; hornCutoff = 0.11f; hornVol = 0.32f
                        }
                    }

                    aiHornPhase1 += f1 * dt; if (aiHornPhase1 >= 1f) aiHornPhase1 -= 1f
                    aiHornPhase2 += f2 * dt; if (aiHornPhase2 >= 1f) aiHornPhase2 -= 1f
                    aiHornPhase3 += f3 * dt; if (aiHornPhase3 >= 1f) aiHornPhase3 -= 1f

                    val b1 = (aiHornPhase1 * 2f - 1f) * 0.52f + sin(aiHornPhase1 * twoPi) * 0.48f
                    val b2 = (aiHornPhase2 * 2f - 1f) * 0.46f + sin(aiHornPhase2 * twoPi) * 0.54f
                    val b3 = sin(aiHornPhase3 * twoPi) * 0.36f
                    val rawHorn = b1 + b2 + b3 + midNoiseLp * 0.08f
                    aiHornLp += (rawHorn - aiHornLp) * hornCutoff
                    fxSample += aiHornLp * hornVol * env * aiHornGain
                }

                // Refuel / service soft chime
                if (refuelChimeTimer > 0f) {
                    refuelChimeTimer -= dt
                    val t = 0.35f - refuelChimeTimer
                    val freq = if (t < 0.17f) 660f else 880f
                    fxSample += sin(t * freq * twoPi) * 0.10f * (refuelChimeTimer / 0.35f)
                }

                // Electronic toll booth beep
                if (tollBeepTimer > 0f) {
                    tollBeepTimer -= dt
                    val t = 0.28f - tollBeepTimer
                    val freq = if (t < 0.11f) 1120f else 1480f
                    fxSample += sin(t * freq * twoPi) * 0.11f * (tollBeepTimer / 0.28f)
                }

                // Heavy fiberglass hood latch pop / drop clunk
                if (hoodLatchTimer > 0f) {
                    hoodLatchTimer -= dt
                    val env = (hoodLatchTimer / 0.24f).coerceIn(0f, 1f)
                    val t = 0.24f - hoodLatchTimer
                    if (hoodOpening) {
                        val pop = if (t < 0.05f) hpNoise * 0.42f else 0f
                        val spring = sin(t * 155f) * 0.18f * env
                        fxSample += pop + spring + rumbleLp * 0.42f * env
                    } else {
                        val slam = sin(t * 88f) * 0.52f * env * env
                        fxSample += (slam + rumbleLp * 1.45f * env) * 0.78f
                    }
                }

                // Diesel fuel hose pouring sound
                if (refuelFlowActive) {
                    refuelPhase += dt * 18f
                    if (refuelPhase > twoPi) refuelPhase -= twoPi
                    val glug = 0.62f + 0.38f * sin(refuelPhase)
                    fxSample += (noiseLp * 0.24f + rumbleLp * 0.20f) * glug
                }

                // Soft turn signal tic-tac
                if (blinkerTickTimer > 0f) {
                    blinkerTickTimer -= dt
                    val freq = if (blinkerHighTone) 1280f else 900f
                    relayPhase += freq * dt; if (relayPhase >= 1f) relayPhase -= 1f
                    fxSample += sin(relayPhase * twoPi) * (blinkerTickTimer / 0.032f) * 0.14f
                }

                // Deep Authentic Semi Air Horn (Nathan/Grover triple-chime brass chord: C3 + E3 + G3 + subtle air breath!)
                if (horn) {
                    hornTail = (hornTail + dt * 12f).coerceAtMost(1f) // pneumatic attack
                } else {
                    hornTail = (hornTail - dt * 2.8f).coerceAtLeast(0f) // rich air-line echo tail
                }
                if (hornTail > 0.008f) {
                    // Slight authentic pneumatic pitch sag as tail decays
                    val droop = 0.985f + 0.015f * hornTail
                    hornPhase1 += (130.8f * droop) * dt; if (hornPhase1 >= 1f) hornPhase1 -= 1f
                    hornPhase2 += (164.8f * droop) * dt; if (hornPhase2 >= 1f) hornPhase2 -= 1f
                    hornPhase3 += (196.0f * droop) * dt; if (hornPhase3 >= 1f) hornPhase3 -= 1f
                    hornPhase4 += (261.6f * droop) * dt; if (hornPhase4 >= 1f) hornPhase4 -= 1f

                    // Brass diaphragm wave: rich odd/even harmonics filtered by twin horn-bell low-pass
                    val t1 = (hornPhase1 * 2f - 1f) * 0.56f + sin(hornPhase1 * twoPi) * 0.44f
                    val t2 = (hornPhase2 * 2f - 1f) * 0.50f + sin(hornPhase2 * twoPi) * 0.50f
                    val t3 = (hornPhase3 * 2f - 1f) * 0.44f + sin(hornPhase3 * twoPi) * 0.56f
                    val t4 = sin(hornPhase4 * twoPi) * 0.24f
                    val airBreath = airBandLp * 0.08f
                    val rawAirHorn = t1 * 0.95f + t2 * 0.85f + t3 * 0.72f + t4 + airBreath
                    hornBellLp1 += (rawAirHorn - hornBellLp1) * 0.105f
                    hornBellLp2 += (hornBellLp1 - hornBellLp2) * 0.145f
                    fxSample += hornBellLp2 * 0.56f * hornTail * hornTail
                }

                // Authentic Commercial Truck Backup Alarm ("bip... bip... bip..." @ warm 1000 Hz!)
                if (rev) {
                    reverseClock = (reverseClock + dt) % 0.82f
                    if (reverseClock < 0.40f) {
                        val edgeIn = (reverseClock / 0.015f).coerceIn(0f, 1f)
                        val edgeOut = ((0.40f - reverseClock) / 0.022f).coerceIn(0f, 1f)
                        val beepEnv = edgeIn * edgeOut
                        buzzerPhase += 1000f * dt; if (buzzerPhase >= 1f) buzzerPhase -= 1f
                        val warmPiezo = sin(buzzerPhase * twoPi) * 0.82f + sin(buzzerPhase * 4f * PI.toFloat()) * 0.18f
                        fxSample += warmPiezo * 0.16f * beepEnv
                    }
                } else {
                    reverseClock = 0f
                }

                // Low air warning buzzer
                if (lowAir) {
                    alarmClock = (alarmClock + dt) % 0.48f
                    if (alarmClock < 0.24f) {
                        val edge = ((0.24f - alarmClock) / 0.02f).coerceIn(0f, 1f) * (alarmClock / 0.012f).coerceIn(0f, 1f)
                        buzzerPhase += 840f * dt; if (buzzerPhase >= 1f) buzzerPhase -= 1f
                        fxSample += (sin(buzzerPhase * twoPi) * 0.78f + (if (buzzerPhase < 0.5f) 0.22f else -0.22f)) * 0.10f * edge
                    }
                }

                // Soft rain patter + distant thunder
                if (rain > 0.05f) {
                    fxSample += (noiseLp * 0.13f + midNoiseLp * 0.06f) * rain
                    rainDropCooldown -= dt
                    if (rainDropCooldown <= 0f) {
                        rainDropTimer = 0.024f
                        rainDropFreq = 1050f + rng.nextFloat() * 1200f
                        rainDropCooldown = (0.05f + rng.nextFloat() * 0.12f) / rain.coerceAtLeast(0.25f)
                    }
                    if (rainDropTimer > 0f) {
                        rainDropTimer -= dt
                        rainDropPhase += rainDropFreq * dt; if (rainDropPhase >= 1f) rainDropPhase -= 1f
                        fxSample += sin(rainDropPhase * twoPi) * (rainDropTimer / 0.024f) * 0.045f * rain
                    }
                }
                if (thunderTimer > 0f) {
                    thunderTimer -= dt
                    val tEnv = (thunderTimer / 2.6f).coerceIn(0f, 1f)
                    fxSample += rumbleLp * tEnv * tEnv * 0.78f
                }

                // Live ambient passing/yard AI semi-trailer acoustics (clean pure harmonic Doppler diesel — ZERO static!)
                aiSemiSmoothGain += (aiSemiGain - aiSemiSmoothGain) * 0.0018f
                if (aiSemiSmoothGain > 0.008f) {
                    val aiHz = (34f + aiSemiRpmNorm * 58f) * aiSemiPitch
                    aiSemiPhase += aiHz * dt; if (aiSemiPhase >= 1f) aiSemiPhase -= 1f
                    aiSemiSubPhase += (aiHz * 0.5f) * dt; if (aiSemiSubPhase >= 1f) aiSemiSubPhase -= 1f
                    val aiClean = sin(aiSemiPhase * twoPi) * 0.54f +
                        sin(aiSemiSubPhase * twoPi) * 0.44f +
                        sin(aiSemiPhase * 2f * twoPi) * 0.14f
                    aiSemiLp1 += (aiClean - aiSemiLp1) * 0.060f
                    aiSemiLp2 += (aiSemiLp1 - aiSemiLp2) * 0.080f
                    fxSample += aiSemiLp2 * 0.34f * aiSemiSmoothGain

                    if (aiSemiReversing) {
                        aiSemiRevClock = (aiSemiRevClock + dt) % 0.84f
                        if (aiSemiRevClock < 0.38f) {
                            val env = (aiSemiRevClock / 0.015f).coerceIn(0f, 1f) *
                                ((0.38f - aiSemiRevClock) / 0.022f).coerceIn(0f, 1f)
                            aiSemiBeepPhase += (980f * aiSemiPitch) * dt
                            if (aiSemiBeepPhase >= 1f) aiSemiBeepPhase -= 1f
                            fxSample += sin(aiSemiBeepPhase * twoPi) * 0.075f * env * aiSemiSmoothGain
                        }
                    } else {
                        aiSemiRevClock = 0f
                    }
                }
                if (aiSemiHissTimer > 0f) {
                    aiSemiHissTimer -= dt
                    val p = (aiSemiHissTimer / 0.48f).coerceIn(0f, 1f)
                    fxSample += (airBandLp * 0.55f + noiseLp * 0.25f) * p * p * aiSemiHissStrength
                }

                // Clean warm master bus (zero crackle, soft comfortable volume!)
                val preMix = ((dieselSample + turboSample) * eVol * 0.85f) + (fxSample * sVol * 0.72f)
                val warmLimited = tanh(preMix * 1.02f.toDouble()).toFloat() * 0.58f * muteGain
                pcm[i] = (warmLimited.coerceIn(-0.88f, 0.88f) * 32767f).toInt().toShort()
            }

            runCatching { track.write(pcm, 0, bufferSamples) }.onFailure { break }
        }

        runCatching {
            track.stop()
            track.release()
        }
    }
}
