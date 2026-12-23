package com.example.simulation

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import com.example.data.AudioSettings
import com.example.data.EngineSoundProfile
import kotlin.math.PI
import kotlin.math.cos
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
    private val bufferSamples = 1024 // ~23 ms glitch-free synth slice (eliminates underrun crackle)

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
    @Volatile private var engineVol = 0.86f
    @Volatile private var effectsVol = 0.90f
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
                .setBufferSizeInBytes((minBufBytes * 2).coerceAtLeast(bufferSamples * 8))
                .setTransferMode(AudioTrack.MODE_STREAM)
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
        var jakeTonePhase = 0f
        var compPhase = 0f
        var puffEnv = 0f
        var cylIdx = 0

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
                runCatching { Thread.sleep(60L) }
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
                    // Authentic 1.55s heavy 24V diesel startup cranking (zero white noise/static — pure compression chug!)
                    crankProgress = (crankProgress + dt / 1.55f).coerceIn(0f, 1f)
                    val crankHz = 3.0f + crankProgress * 2.9f + sin(crankProgress * PI.toFloat()) * 0.35f
                    crankPhase += crankHz * dt
                    if (crankPhase >= 1f) crankPhase -= 1f
                    starterPhase += (104f + crankProgress * 64f) * dt
                    if (starterPhase >= 1f) starterPhase -= 1f

                    // Deep piston compression thumps + soft low geared 24V starter motor whirr
                    val cp = crankPhase
                    val compPulse = (0.5f - 0.5f * kotlin.math.cos(cp * twoPi))
                    val chugBody = (sin(cp * twoPi) * 0.52f +
                        sin(cp * 2f * twoPi + 0.4f) * 0.34f +
                        sin(cp * 3f * twoPi) * 0.16f) * (0.35f + 0.65f * compPulse)
                    val heavyThump = tanh((chugBody * 1.55f).toDouble()).toFloat()
                    val starterGear = (sin(starterPhase * twoPi) * 0.11f +
                        sin(starterPhase * 2f * twoPi) * 0.04f) * (0.65f + 0.35f * compPulse)
                    // First faint diesel catches right before starter releases
                    val preCatch = if (crankProgress > 0.72f) {
                        val f = (crankProgress - 0.72f) / 0.28f
                        sin(cp * 4f * twoPi) * f * f * 0.38f
                    } else 0f
                    dieselLp1 += ((heavyThump * 0.85f + preCatch) - dieselLp1) * 0.065f
                    dieselSample = (dieselLp1 * 1.15f + starterGear * 0.68f) * 0.90f
                } else if (engOn || smoothRpm > 120f) {
                    // Authentic diesel ignition catch flare right after starter releases!
                    var catchRpmBoost = 0f
                    var catchVolBoost = 1f
                    if (engineCatchTimer > 0f) {
                        engineCatchTimer -= dt
                        val p = (engineCatchTimer / 0.92f).coerceIn(0f, 1f)
                        val flare = sin(p * PI.toFloat())
                        catchRpmBoost = 280f * flare
                        catchVolBoost = 1f + 0.58f * flare
                    }

                    val effRpm = (smoothRpm + catchRpmBoost).coerceAtLeast(180f)
                    val rpmFrac = ((effRpm - 550f) / 1600f).coerceIn(0f, 1f)
                    val loadBright = (rpmFrac * 0.62f + smoothThrottle * 0.38f).coerceIn(0f, 1f)

                    // Deep heavy diesel firing pulses: calm "grr... grrr..." at idle, blending into thick continuous overlapping roar on throttle!
                    val baseIdleHz = if (prof.isV8) 42f else 34f
                    val rpmScale = (effRpm / 600f).coerceIn(0.36f, 3.2f)
                    val engineFundHz = (baseIdleHz * rpmScale * prof.baseFreqMult.coerceIn(0.86f, 1.06f)).coerceIn(22f, 155f)
                    val subFreq = engineFundHz * 0.50f
                    val grrHz = (if (prof.isV8) 6.4f else 5.2f) * rpmScale.coerceIn(0.85f, 2.55f)

                    prevEnginePhase = enginePhase
                    enginePhase += engineFundHz * dt
                    if (enginePhase >= 1f) {
                        enginePhase -= 1f
                        cylIdx = (cylIdx + 1) % cylCount
                    }
                    subPhase += subFreq * dt; if (subPhase >= 1f) subPhase -= 1f
                    lopePhase += grrHz * dt; if (lopePhase >= 1f) lopePhase -= 1f

                    // Smooth raised-cosine chug at idle; smoothly overlaps into solid continuous diesel roar when accelerating!
                    val c = 0.5f + 0.5f * cos((lopePhase - 0.5f) * twoPi)
                    val c2 = c * c
                    val beatEnv = c2 * (0.42f + 0.58f * c)
                    val accelOverlap = ((smoothThrottle - 0.10f) / 0.42f).coerceIn(0f, 1f)
                    val pulseFloor = if (inNeutral && smoothThrottle < 0.08f) {
                        0.24f // Distinct deep idle "grr... grrr..."
                    } else {
                        0.24f + accelOverlap * 0.68f // Smoothly fuses together on acceleration for thick overlapping roar!
                    }
                    val pulseDepth = pulseFloor + (1f - pulseFloor) * beatEnv

                    // Deep booming fundamental + heavy sub-octave + warm harmonics
                    val h1 = sin(enginePhase * twoPi)
                    val h2 = sin(enginePhase * 2f * twoPi)
                    val h3 = sin(enginePhase * 3f * twoPi)
                    val h4 = sin(enginePhase * 4f * twoPi)
                    val subThump = sin(subPhase * twoPi)
                    val v8Cross = if (prof.isV8) sin((enginePhase * 1.5f) * twoPi) * (0.34f + loadBright * 0.16f) else 0f

                    // Dense overlapping second cylinder layer kicks in when accelerating
                    val overlapRoar = if (accelOverlap > 0.02f) {
                        (sin((enginePhase + 0.33f) * twoPi) * 0.42f +
                            sin((enginePhase * 2f + 0.25f) * twoPi) * 0.26f +
                            sin((subPhase + 0.5f) * twoPi) * 0.32f) * accelOverlap * 0.55f
                    } else 0f

                    val g2 = 0.48f + loadBright * 0.26f
                    val g3 = 0.18f + loadBright * 0.22f
                    val g4 = 0.04f + loadBright * 0.14f

                    val harmonicMix = (when (prof.engineChar) {
                        1, 7 -> subThump * 0.64f + h1 * 0.78f + h2 * (g2 * 1.05f) + h3 * (g3 * 0.86f) + h4 * g4
                        4 -> subThump * 0.58f + h1 * 0.72f + h2 * (g2 * 1.00f) + h3 * (g3 * 1.00f) + h4 * (g4 * 0.85f) + v8Cross
                        0, 6 -> subThump * 0.60f + h1 * 0.76f + h2 * (g2 * 0.96f) + h3 * g3 + h4 * g4
                        else -> subThump * 0.62f + h1 * 0.80f + h2 * (g2 * 0.90f) + h3 * (g3 * 0.82f) + h4 * (g4 * 0.72f)
                    } * pulseDepth) + overlapRoar

                    // Warm deep muffler low-pass tuned to preserve heavy diesel chest bass
                    val mufflerCut = (0.044f + loadBright * 0.095f) *
                        prof.mufflerCutoff.coerceIn(0.88f, 1.12f) *
                        (if (hoodOpenNow) 1.18f else 1.0f)
                    val safeCut = mufflerCut.coerceIn(0.038f, 0.165f)
                    dieselLp1 += (harmonicMix - dieselLp1) * safeCut
                    dieselLp2 += (dieselLp1 - dieselLp2) * (safeCut * 1.14f)
                    dieselLp3 += (dieselLp2 - dieselLp3) * 0.42f

                    // Deep chest-thump exhaust stack resonance
                    val stackCut = (0.018f + loadBright * 0.012f).coerceIn(0.014f, 0.034f)
                    stackRes1 += (dieselLp2 - stackRes1) * stackCut
                    val exhaustWarmth = stackRes1 * (0.38f + smoothThrottle * 0.24f)

                    // Strong, deep, always-present engine sound even at idle; roaring swell on throttle!
                    val engFade = ((smoothRpm - 100f) / 420f).coerceIn(0f, 1f)
                    val speedPresence = (speedKmh / 100f).coerceIn(0f, 1f) * 0.16f
                    val throttleDynamics = if (inNeutral && smoothThrottle < 0.08f) {
                        0.78f // Strong, deep steady diesel idle
                    } else {
                        0.82f + smoothThrottle * 0.56f + speedPresence + rpmFrac * 0.24f
                    }

                    // Brief smooth torque-interrupt space on auto shifts
                    val clutchDipMult = if (autoClutchTimer > 0f) {
                        val frac = 1f - (autoClutchTimer / autoClutchDur).coerceIn(0f, 1f)
                        when {
                            frac < 0.28f -> 1f - (frac / 0.28f) * 0.62f
                            frac < 0.62f -> 0.38f
                            else -> 0.38f + ((frac - 0.62f) / 0.38f) * 0.62f
                        }
                    } else 1f

                    dieselSample = (dieselLp3 * 1.12f + exhaustWarmth) *
                        throttleDynamics * catchVolBoost * engFade * clutchDipMult * 1.22f

                    // Deep, booming, MUCH louder two-tone Jake Brake ("TO... CO... TO... CO...")!
                    if (jake) {
                        val jakeCycleHz = (2.6f + rpmFrac * 2.8f).coerceIn(2.6f, 5.4f)
                        jakeModPhase += jakeCycleHz * dt
                        if (jakeModPhase >= 1f) jakeModPhase -= 1f

                        var popEnv = 0f
                        var popHz = 68f
                        if (jakeModPhase < 0.36f) {
                            // Deep booming "TO" compression burst
                            val u = jakeModPhase / 0.36f
                            popEnv = sin(u * PI.toFloat()) * (1f - u * 0.28f)
                            popHz = 82f - u * 26f
                        } else if (jakeModPhase in 0.48f..0.84f) {
                            // Punchy deep "CO" compression burst
                            val u = (jakeModPhase - 0.48f) / 0.36f
                            popEnv = sin(u * PI.toFloat()) * (1f - u * 0.28f)
                            popHz = 114f - u * 34f
                        }

                        val jakeWave = if (popEnv > 0.001f) {
                            jakeTonePhase += popHz * dt
                            if (jakeTonePhase >= 1f) jakeTonePhase -= 1f
                            val rawJake = (sin(jakeTonePhase * 0.5f * twoPi) * 0.56f +
                                sin(jakeTonePhase * twoPi) * 0.78f +
                                sin(jakeTonePhase * 2f * twoPi) * 0.26f) * (0.45f + 0.55f * popEnv)
                            tanh((rawJake * 1.45f).toDouble()).toFloat() * popEnv
                        } else {
                            jakeTonePhase = 0f
                            0f
                        }
                        // Duck normal diesel low so deep booming "TO... CO... TO... CO..." hits hard and loud!
                        dieselSample = dieselSample * 0.12f + jakeWave * 1.42f * prof.jakeMul.coerceIn(0.95f, 1.32f)
                    } else {
                        jakeModPhase = 0f
                        jakeTonePhase = 0f
                    }

                    // Subtle warm turbocharger spool only under real boost/load (zero harsh piercing whistle!)
                    val turboDrive = (smoothThrottle * 0.60f + (turbo / 34f).coerceIn(0f, 1f) * 0.80f).coerceIn(0f, 1f)
                    if (!inNeutral && turboDrive > 0.16f && rpmFrac > 0.14f) {
                        val turboFreq = 560f + rpmFrac * 520f + turbo * 20f
                        turboPhase += turboFreq * dt; if (turboPhase >= 1f) turboPhase -= 1f
                        val spoolGain = ((turboDrive - 0.12f) / 0.88f).coerceIn(0f, 1f)
                        turboSample = sin(turboPhase * twoPi) * spoolGain * spoolGain * 0.048f * prof.turboMul.coerceIn(0.65f, 1.30f)
                    }
                    if (blowOffTimer > 0f) {
                        blowOffTimer -= dt
                        val env = (blowOffTimer / 0.44f).coerceIn(0f, 1f)
                        val flutter = 0.58f + 0.42f * sin(blowOffTimer * 28f)
                        turboSample += sin(turboPhase * twoPi) * env * flutter * blowOffStrength * 0.045f
                    }
                }

                // Heavy descending diesel block spin-down shudder on key-off
                if (shutdownShudderTimer > 0f) {
                    shutdownShudderTimer -= dt
                    val env = (shutdownShudderTimer / 0.72f).coerceIn(0f, 1f)
                    val dropHz = 18f + env * 28f
                    subPhase += dropHz * dt; if (subPhase >= 1f) subPhase -= 1f
                    val pulse = sin(subPhase * twoPi) * 0.68f + sin(subPhase * 2f * twoPi) * 0.32f
                    dieselSample += pulse * env * env * 0.62f
                }

                var fxSample = 0f

                // Heavy starter solenoid brass relay CLUNK (clean mechanical tone, zero static!)
                if (starterClickTimer > 0f) {
                    starterClickTimer -= dt
                    val p = (starterClickTimer / 0.11f).coerceIn(0f, 1f)
                    val t = 0.11f - starterClickTimer
                    val clunk = sin(t * 140f) * 0.50f * p * p + sin(t * 280f) * 0.18f * p * p * p
                    fxSample += clunk * 0.92f
                }

                // Heavy cab door latch / air-sealed slam (clean mechanical thump, zero hiss crackle!)
                if (doorTimer > 0f) {
                    doorTimer -= dt
                    val env = (doorTimer / 0.24f).coerceIn(0f, 1f)
                    val t = 0.24f - doorTimer
                    if (doorOpening) {
                        val latch = if (t < 0.045f) sin(t * 520f) * 0.32f * (1f - t / 0.045f) else 0f
                        val creak = sin(t * 240f + sin(t * 36f) * 2.0f) * 0.10f * env
                        fxSample += (latch + creak)
                    } else {
                        val thump = sin(t * 115f) * 0.54f * env * env + sin(t * 62f) * 0.30f * env
                        fxSample += thump * 1.08f
                    }
                }

                // Footsteps during inspection walk-around
                if (footstepTimer > 0f) {
                    footstepTimer -= dt
                    val env = (footstepTimer / 0.09f).coerceIn(0f, 1f)
                    fxSample += (rumbleLp * 0.80f + noiseLp * 0.45f) * env * env * 0.78f
                }

                // Keep paved highway completely clean so only the diesel engine & turbo are heard (gravel crunch only off-road)
                val speedNorm = (speedKmh / 110f).coerceIn(0f, 1.2f)
                if (speedNorm > 0.04f && offRoad) {
                    val crunch = if (rng.nextFloat() < 0.05f) noiseLp * 0.36f else 0f
                    fxSample += crunch * speedNorm
                }

                // Authentic Pneumatic Air Brake Exhaust (silky smooth low-passed relay valve "PSSSSSS")
                if (hissTimer > 0f) {
                    hissTimer -= dt
                    val dur = hissDuration.coerceAtLeast(0.15f)
                    val p = (hissTimer / dur).coerceIn(0f, 1f)
                    val t = dur - hissTimer
                    val attack = (t / 0.028f).coerceIn(0f, 1f)
                    val initialPop = if (t < 0.04f) sin(t * 130f) * 0.26f * (1f - t / 0.04f) else 0f
                    val shapedAir = noiseLp * 0.72f + airBandLp * 0.22f
                    val decay = p * p * 0.55f + p * 0.45f
                    fxSample += (initialPop + shapedAir * decay * attack) * hissStrength * 0.95f
                }

                // Suspension pothole / bump thud
                if (roadBumpTimer > 0f) {
                    roadBumpTimer -= dt
                    val env = (roadBumpTimer / 0.24f).coerceIn(0f, 1f)
                    val t = 0.24f - roadBumpTimer
                    val suspThump = sin(t * 72f + (1f - env) * 5f) * 0.55f * env * env
                    fxSample += (suspThump + rumbleLp * 1.05f * env) * roadBumpStrength * 1.02f
                }

                // Subtle federal police patrol siren
                if (policeSirenActive) {
                    sirenPhase = (sirenPhase + dt) % 1.15f
                    val sirenFreq = if (sirenPhase < 0.57f) 640f else 860f
                    sirenOsc += sirenFreq * dt
                    if (sirenOsc >= 1f) sirenOsc -= 1f
                    fxSample += sin(sirenOsc * twoPi) * 0.16f
                }

                // Maxi parking knob mechanical pop (clean valve click, zero static!)
                if (parkingPopTimer > 0f) {
                    parkingPopTimer -= dt
                    val p = (parkingPopTimer / 0.08f).coerceIn(0f, 1f)
                    val t = 0.08f - parkingPopTimer
                    fxSample += (sin(t * 180f) * 0.36f + sin(t * 420f) * 0.14f) * p * p * 1.05f
                }

                // Air dryer governor sneeze (smooth pneumatic puff)
                if (sneezeTimer > 0f) {
                    sneezeTimer -= dt
                    val p = (sneezeTimer / 0.34f).coerceIn(0f, 1f)
                    val attack = ((0.34f - sneezeTimer) / 0.018f).coerceIn(0f, 1f)
                    fxSample += (noiseLp * 0.65f + airBandLp * 0.18f) * p * p * attack * 0.86f
                }

                // Smooth AMT auto-shift pneumatic clutch sigh (silky, zero harsh noise)
                if (shiftClunkTimer > 0f) shiftClunkTimer = 0f
                if (autoClutchTimer > 0f) {
                    autoClutchTimer -= dt
                    val frac = 1f - (autoClutchTimer / autoClutchDur).coerceIn(0f, 1f)
                    val airEnv = sin(frac * PI.toFloat())
                    val breath = noiseLp * (if (autoClutchIsUpshift) 0.18f else 0.14f) * airEnv * airEnv
                    val softThump = if (frac in 0.16f..0.28f) sin(((frac - 0.16f) / 0.12f) * PI.toFloat()) * 0.22f else 0f
                    fxSample += breath + softThump
                }

                // Loading/unloading dock hydraulic release + soft chime
                if (cargoActionTimer > 0f) {
                    cargoActionTimer -= dt
                    val t = 0.55f - cargoActionTimer
                    val env = (cargoActionTimer / 0.55f).coerceIn(0f, 1f)
                    val airHiss = if (t < 0.25f) (airBandLp * 0.42f + rumbleLp * 0.34f) * (1f - t / 0.25f) else 0f
                    val chimeFreq = when {
                        t < 0.18f -> 523.25f
                        t < 0.34f -> 659.25f
                        else -> 783.99f
                    }
                    fxSample += airHiss + sin(t * chimeFreq * twoPi) * 0.20f * env
                }

                // Metallic gear grind
                if (grindTimer > 0f) {
                    grindTimer -= dt
                    val env = (grindTimer / 0.24f).coerceIn(0f, 1f)
                    fxSample += sin(grindTimer * 220f) * (0.5f + 0.5f * hpNoise) * env * 0.56f
                }

                // Collision impact (metallic crunch + deep frame thud)
                if (collisionTimer > 0f) {
                    collisionTimer -= dt
                    val env = (collisionTimer / 0.40f).coerceIn(0f, 1f)
                    val frameThud = sin((0.40f - collisionTimer) * 84f) * 0.52f * env
                    fxSample += (rumbleLp * 1.80f + frameThud + hpNoise * 0.52f) * env * env * collisionStrength * 1.22f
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
                            f1 = 408f; f2 = 512f; f3 = 816f; hornCutoff = 0.22f; hornVol = 0.34f
                        }
                        TrafficVehicleType.PICKUP -> {
                            f1 = 330f; f2 = 415f; f3 = 660f; hornCutoff = 0.18f; hornVol = 0.38f
                        }
                        TrafficVehicleType.COACH_BUS -> {
                            f1 = 196f; f2 = 247f; f3 = 294f; hornCutoff = 0.13f; hornVol = 0.46f
                        }
                        TrafficVehicleType.TRAILER_TRUCK -> {
                            f1 = 138.6f; f2 = 174.6f; f3 = 207.7f; hornCutoff = 0.11f; hornVol = 0.54f
                        }
                    }

                    aiHornPhase1 += f1 * dt; if (aiHornPhase1 >= 1f) aiHornPhase1 -= 1f
                    aiHornPhase2 += f2 * dt; if (aiHornPhase2 >= 1f) aiHornPhase2 -= 1f
                    aiHornPhase3 += f3 * dt; if (aiHornPhase3 >= 1f) aiHornPhase3 -= 1f

                    val b1 = (aiHornPhase1 * 2f - 1f) * 0.52f + sin(aiHornPhase1 * twoPi) * 0.48f
                    val b2 = (aiHornPhase2 * 2f - 1f) * 0.46f + sin(aiHornPhase2 * twoPi) * 0.54f
                    val b3 = sin(aiHornPhase3 * twoPi) * 0.36f
                    val rawHorn = b1 + b2 + b3
                    aiHornLp += (rawHorn - aiHornLp) * hornCutoff
                    fxSample += aiHornLp * hornVol * env * aiHornGain
                }

                // Refuel / service soft chime
                if (refuelChimeTimer > 0f) {
                    refuelChimeTimer -= dt
                    val t = 0.35f - refuelChimeTimer
                    val freq = if (t < 0.17f) 660f else 880f
                    fxSample += sin(t * freq * twoPi) * 0.24f * (refuelChimeTimer / 0.35f)
                }

                // Electronic toll booth beep
                if (tollBeepTimer > 0f) {
                    tollBeepTimer -= dt
                    val t = 0.28f - tollBeepTimer
                    val freq = if (t < 0.11f) 1120f else 1480f
                    fxSample += sin(t * freq * twoPi) * 0.25f * (tollBeepTimer / 0.28f)
                }

                // Heavy fiberglass hood latch pop / drop clunk (clean mechanical tone)
                if (hoodLatchTimer > 0f) {
                    hoodLatchTimer -= dt
                    val env = (hoodLatchTimer / 0.24f).coerceIn(0f, 1f)
                    val t = 0.24f - hoodLatchTimer
                    if (hoodOpening) {
                        val spring = sin(t * 155f) * 0.34f * env
                        val pop = if (t < 0.05f) sin(t * 480f) * 0.26f * (1f - t / 0.05f) else 0f
                        fxSample += pop + spring
                    } else {
                        val slam = sin(t * 88f) * 0.56f * env * env
                        fxSample += slam * 1.08f
                    }
                }

                // Diesel fuel hose pouring sound
                if (refuelFlowActive) {
                    refuelPhase += dt * 18f
                    if (refuelPhase > twoPi) refuelPhase -= twoPi
                    val glug = 0.62f + 0.38f * sin(refuelPhase)
                    fxSample += (noiseLp * 0.42f + rumbleLp * 0.36f) * glug
                }

                // Soft turn signal tic-tac
                if (blinkerTickTimer > 0f) {
                    blinkerTickTimer -= dt
                    val freq = if (blinkerHighTone) 1280f else 900f
                    relayPhase += freq * dt; if (relayPhase >= 1f) relayPhase -= 1f
                    fxSample += sin(relayPhase * twoPi) * (blinkerTickTimer / 0.032f) * 0.28f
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
                    val rawAirHorn = t1 * 0.95f + t2 * 0.85f + t3 * 0.72f + t4
                    hornBellLp1 += (rawAirHorn - hornBellLp1) * 0.105f
                    hornBellLp2 += (hornBellLp1 - hornBellLp2) * 0.145f
                    fxSample += hornBellLp2 * 0.88f * hornTail * hornTail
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
                        fxSample += warmPiezo * 0.30f * beepEnv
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
                        fxSample += (sin(buzzerPhase * twoPi) * 0.78f + (if (buzzerPhase < 0.5f) 0.22f else -0.22f)) * 0.24f * edge
                    }
                }

                // Rich rain patter + deep thunder rumble
                if (rain > 0.05f) {
                    fxSample += (noiseLp * 0.28f + midNoiseLp * 0.14f) * rain
                    rainDropCooldown -= dt
                    if (rainDropCooldown <= 0f) {
                        rainDropTimer = 0.024f
                        rainDropFreq = 1050f + rng.nextFloat() * 1200f
                        rainDropCooldown = (0.045f + rng.nextFloat() * 0.10f) / rain.coerceAtLeast(0.25f)
                    }
                    if (rainDropTimer > 0f) {
                        rainDropTimer -= dt
                        rainDropPhase += rainDropFreq * dt; if (rainDropPhase >= 1f) rainDropPhase -= 1f
                        fxSample += sin(rainDropPhase * twoPi) * (rainDropTimer / 0.024f) * 0.11f * rain
                    }
                }
                if (thunderTimer > 0f) {
                    thunderTimer -= dt
                    val tEnv = (thunderTimer / 2.6f).coerceIn(0f, 1f)
                    fxSample += rumbleLp * tEnv * tEnv * 1.18f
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
                    fxSample += aiSemiLp2 * 0.58f * aiSemiSmoothGain

                    if (aiSemiReversing) {
                        aiSemiRevClock = (aiSemiRevClock + dt) % 0.84f
                        if (aiSemiRevClock < 0.38f) {
                            val env = (aiSemiRevClock / 0.015f).coerceIn(0f, 1f) *
                                ((0.38f - aiSemiRevClock) / 0.022f).coerceIn(0f, 1f)
                            aiSemiBeepPhase += (980f * aiSemiPitch) * dt
                            if (aiSemiBeepPhase >= 1f) aiSemiBeepPhase -= 1f
                            fxSample += sin(aiSemiBeepPhase * twoPi) * 0.17f * env * aiSemiSmoothGain
                        }
                    } else {
                        aiSemiRevClock = 0f
                    }
                }
                if (aiSemiHissTimer > 0f) {
                    aiSemiHissTimer -= dt
                    val p = (aiSemiHissTimer / 0.48f).coerceIn(0f, 1f)
                    fxSample += (airBandLp * 0.78f + noiseLp * 0.38f) * p * p * aiSemiHissStrength
                }

                // Loud, full, clean master bus with transparent soft-knee peak guard (zero clipping/crackle)
                val preMix = ((dieselSample + turboSample) * eVol * 1.45f) + (fxSample * sVol * 1.38f)
                val mag = kotlin.math.abs(preMix)
                val cleanOut = if (mag > 0.82f) {
                    val excess = mag - 0.82f
                    val limited = 0.82f + excess / (1f + excess * 5.2f)
                    if (preMix >= 0f) limited else -limited
                } else {
                    preMix
                }
                val finalSample = cleanOut * 0.96f * muteGain
                pcm[i] = (finalSample.coerceIn(-0.99f, 0.99f) * 32767f).toInt().toShort()
            }

            runCatching { track.write(pcm, 0, bufferSamples) }.onFailure { break }
        }

        runCatching {
            track.stop()
            track.release()
        }
    }
}
