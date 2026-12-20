package com.example.simulation

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import com.example.data.AudioSettings
import com.example.data.EngineSoundProfile
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * 44.1 kHz ultra-low-latency procedural DSP audio synthesizer for American heavy-duty diesel semi-trucks.
 * Layers:
 * - Authentic 6-cylinder Diesel compression ignition + dual-pole resonant exhaust muffler + injector clatter
 * - Starter motor cranking & key-off diesel shutdown shudder
 * - Thermostatic radiator cooling fan + air compressor chug
 * - Subtle muffled turbocharger air spool (no piercing high-frequency whistle)
 * - Deep staccato Jake Brake (Freno de motor)
 * - Dual-stage pneumatic air brake treadle apply puff + relay-valve exhaust hiss + Maxi pop + governor sneeze
 * - Heavy cab door latch/slam + exterior walk-around footsteps
 * - Road tire hum, wind rush, off-road gravel crunch, rain patter, and distant thunder
 */
class TruckAudioEngine : TruckAudioCallbacks {
    private val sampleRate = 44100
    private val bufferSamples = 256 // ~5.8 ms synth slice for instant zero-lag action response!

    @Volatile private var running = false
    @Volatile private var paused = false
    @Volatile private var audioThread: Thread? = null

    @Volatile private var currentRpm = 680f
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
    @Volatile private var engineVol = 0.85f
    @Volatile private var effectsVol = 0.90f

    // One-shot impulse timers
    @Volatile private var hissTimer = 0f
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
        reverseGear = sim.gear < 0 && sim.speedMs < -0.2f
        lowAirAlarm = sim.lowAirWarning
        rainIntensity = sim.rainIntensity
        fanActive = sim.engineRunning && sim.engineTempC > 94f
        compressorCharging = sim.engineRunning && sim.primaryAirPsi < 120f
        hoodOpenNow = sim.hoodOpen
        engineVol = settings.engineVolume
        effectsVol = settings.effectsVolume
    }

    override fun onAirBrakeExhaust(intensity: Float) {
        hissStrength = intensity.coerceIn(0.25f, 1.0f)
        hissTimer = 0.42f
    }

    override fun onGovernorSneeze() {
        sneezeTimer = 0.30f
    }

    override fun onParkingBrakeToggle(engaged: Boolean) {
        hissStrength = if (engaged) 1.0f else 0.78f
        hissTimer = 0.48f
        parkingPopTimer = 0.06f
    }

    override fun onGearShift() {
        // Silenced mechanical clunk; smooth RPM & clutch space handles transitions.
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
        blowOffTimer = 0.40f
    }

    override fun onCollisionImpact(intensity: Float) {
        collisionStrength = intensity.coerceIn(0.25f, 1.0f)
        collisionTimer = 0.38f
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
                TrafficVehicleType.COACH_BUS -> 0.72f
                TrafficVehicleType.TRAILER_TRUCK -> 0.92f
            }
            aiHornTimer = aiHornTotalDur
        }
    }

    override fun onRefuelComplete() {
        refuelChimeTimer = 0.35f
    }

    override fun onEngineCrank() {
        starterClickTimer = 0.08f
    }

    override fun onEngineStop() {
        shutdownShudderTimer = 0.52f
    }

    override fun onDoorOpenClose(opening: Boolean) {
        doorOpening = opening
        doorTimer = 0.22f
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
        roadBumpTimer = 0.22f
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
        val rng = Random(42)

        var enginePhase = 0f
        var subPhase = 0f
        var crankPhase = 0f
        var injectorPhase = 0f
        var turboPhase = 0f
        var jakeModPhase = 0f
        var compPhase = 0f
        var hornPhase1 = 0f
        var hornPhase2 = 0f
        var hornPhase3 = 0f
        var aiHornPhase1 = 0f
        var aiHornPhase2 = 0f
        var aiHornPhase3 = 0f
        var aiHornLp = 0f
        var hornTail = 0f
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

        var lp1 = 0f
        var lp2 = 0f
        var exhRes = 0f
        var noiseLp = 0f
        var rumbleLp = 0f
        var prevNoise = 0f

        val dt = 1f / sampleRate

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

            val rpm = currentRpm
            val throttle = currentThrottle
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
            val eVol = engineVol * (if (hoodOpenNow) 1.24f else 1.0f)
            val sVol = effectsVol

            val effRpm = rpm.coerceAtLeast(180f)
            val prof = soundProfile
            val cylFactor = if (prof.isV8) 4.0f else 3.0f
            // Real diesel firing freq: Inline-6 @ 1400 RPM = 70 Hz; Scania V8 DC16 @ 1400 RPM = 93.3 Hz
            val fireFreq = (effRpm / 60f) * cylFactor * prof.baseFreqMult
            val subFreq = fireFreq * 0.5f
            val injFreq = fireFreq * (if (prof.isV8) 3.0f else 4.0f)
            val turboFreq = 640f + turbo * 19f // Soft, deep, subtle turbo air breath

            if (rain > 0.6f) {
                thunderCooldown -= bufferSamples * dt
                if (thunderCooldown <= 0f) {
                    thunderTimer = 2.6f
                    thunderCooldown = 9f + rng.nextFloat() * 10f
                }
            }

            for (i in 0 until bufferSamples) {
                val white = rng.nextFloat() * 2f - 1f
                noiseLp += (white - noiseLp) * 0.24f
                rumbleLp += (white - rumbleLp) * 0.035f
                val highPassNoise = white - prevNoise
                prevNoise = white * 0.75f

                var dieselSample = 0f
                var turboSample = 0f

                if (crank) {
                    // Realistic starter solenoid + rhythmic compression cranking
                    crankPhase += 4.2f * dt; if (crankPhase >= 1f) crankPhase -= 1f
                    enginePhase += 11.5f * dt; if (enginePhase >= 1f) enginePhase -= 1f
                    val compPulse = sin(crankPhase * 2f * PI.toFloat())
                    val starterWhine = sin(enginePhase * 22f * PI.toFloat()) * 0.14f
                    val chug = (if (compPulse > 0.1f) 0.52f else 0.16f) * (rumbleLp * 1.4f + sin(enginePhase * 2f * PI.toFloat()) * 0.42f)
                    dieselSample = chug + starterWhine
                } else if (engOn || rpm > 140f) {
                    enginePhase += fireFreq * dt; if (enginePhase >= 1f) enginePhase -= 1f
                    subPhase += subFreq * dt; if (subPhase >= 1f) subPhase -= 1f
                    injectorPhase += injFreq * dt; if (injectorPhase >= 1f) injectorPhase -= 1f
                    turboPhase += turboFreq * dt; if (turboPhase >= 1f) turboPhase -= 1f

                    // Distinct acoustic combustion signature per real diesel engine family:
                    // 0=Cummins ISX15, 1=CAT C15, 2=Detroit DD15, 3=Volvo D13, 4=Scania V8, 5=MB OM471, 6=MAN D26, 7=Mack MP8
                    val combPulse = when (prof.engineChar) {
                        4 -> { // Scania DC16 V8: dual-bank offset staccato bubbling rumble
                            val bank2 = (enginePhase + 0.37f) % 1f
                            (if (enginePhase < 0.24f) 1.0f else -0.42f) * 0.58f +
                                (if (bank2 < 0.24f) 0.96f else -0.38f) * 0.42f
                        }
                        1 -> { // CAT C15: hollow deep resonant growl
                            (if (enginePhase < 0.34f) 1.08f else -0.52f) + sin(subPhase * 2f * PI.toFloat()) * 0.22f
                        }
                        2 -> { // Detroit DD15: smoother muffled turbine-like inline-6
                            sin(enginePhase * 2f * PI.toFloat()) * 0.72f + (if (enginePhase < 0.28f) 0.34f else -0.18f)
                        }
                        3 -> { // Volvo D13: quiet CGI-block damped European hum
                            sin(enginePhase * 2f * PI.toFloat()) * 0.68f + sin(subPhase * 2f * PI.toFloat()) * 0.25f
                        }
                        5 -> { // Mercedes OM471: refined smooth Euro inline-6 with tight exhaust
                            sin(enginePhase * 2f * PI.toFloat()) * 0.64f + (if (enginePhase < 0.25f) 0.42f else -0.22f)
                        }
                        6 -> { // MAN D26: crisp punchy Euro inline-6
                            (if (enginePhase < 0.26f) 0.92f else -0.38f) * 0.78f + sin(enginePhase * 4f * PI.toFloat()) * 0.16f
                        }
                        7 -> { // Mack MP8: heavy lugging American deep thump
                            (if (enginePhase < 0.32f) 1.02f else -0.48f) + sin(subPhase * 2f * PI.toFloat()) * 0.18f
                        }
                        else -> { // Cummins ISX15 / X15: sharp industrial American bark
                            if (enginePhase < 0.24f) 1.05f else -0.46f
                        }
                    }
                    val exhaustSaw = enginePhase * 2f - 1f
                    val subHarmonic = sin(subPhase * 2f * PI.toFloat())
                    val secondHarm = sin(enginePhase * 4f * PI.toFloat()) * prof.secondHarm
                    val injBoost = if (hoodOpenNow) 1.65f else 1.0f
                    val injClatter = sin(injectorPhase * 2f * PI.toFloat()) * (prof.injWeight + throttle * 0.13f) * injBoost
                    val exhaustGrit = rumbleLp * (prof.gritWeight * 0.22f + throttle * 0.03f)

                    val rawDiesel = combPulse * 0.44f +
                        exhaustSaw * 0.26f +
                        subHarmonic * prof.subWeight +
                        secondHarm +
                        injClatter +
                        exhaustGrit
                    val baseCut = (0.044f + throttle * 0.115f + (rpm / 2200f) * 0.068f) * prof.mufflerCutoff * (if (hoodOpenNow) 1.32f else 1.0f)
                    val cutoff = baseCut.coerceIn(0.030f, 0.32f)
                    lp1 += (rawDiesel - lp1) * cutoff
                    lp2 += (lp1 - lp2) * (cutoff * 1.25f)
                    exhRes += ((lp1 - lp2) - exhRes) * (if (prof.isV8) 0.072f else if (prof.engineChar == 1) 0.065f else 0.095f)

                    val engGain = ((rpm - 120f) / 540f).coerceIn(0f, 1f)
                    // Brief automatic transmission clutch-disengage torque-interrupt space (unload dip + smooth re-engage swell!)
                    val clutchDipMult = if (autoClutchTimer > 0f) {
                        val frac = 1f - (autoClutchTimer / autoClutchDur).coerceIn(0f, 1f)
                        when {
                            frac < 0.28f -> 1f - (frac / 0.28f) * 0.72f
                            frac < 0.62f -> 0.28f
                            else -> 0.28f + ((frac - 0.62f) / 0.38f) * 0.72f
                        }
                    } else 1f
                    dieselSample = (lp2 * 0.84f + exhRes * 0.48f) * (0.48f + throttle * 0.52f) * engGain * clutchDipMult

                    // Deep staccato Jake Brake / VEB compression-release bark tailored per engine
                    if (jake) {
                        jakeModPhase += (fireFreq * 0.50f) * dt
                        if (jakeModPhase >= 1f) jakeModPhase -= 1f
                        val duty = if (prof.engineChar == 3 || prof.engineChar == 5) 0.42f else 0.28f
                        val env = if (jakeModPhase < duty) 1.95f else 0.15f
                        val bark = sin(subPhase * 2f * PI.toFloat()) * 0.48f + exhaustSaw * 0.36f + noiseLp * 0.22f
                        dieselSample = (dieselSample * env * 0.68f) + bark * env * 0.46f * prof.jakeMul
                    }

                    // Air compressor subtle rhythmic chug + radiator clutch fan
                    if (compOn) {
                        compPhase += ((effRpm / 60f) * 1.1f) * dt
                        if (compPhase >= 1f) compPhase -= 1f
                        val compPulse = if (compPhase < 0.22f) 0.055f else 0f
                        dieselSample += rumbleLp * compPulse
                    }
                    if (fanOn) {
                        dieselSample += rumbleLp * 0.022f * (0.5f + 0.5f * (rpm / 2000f))
                    }

                    // Clean muted turbo air turbine hum (zero white-noise rain hiss!)
                    val spoolTone = sin(turboPhase * 2f * PI.toFloat())
                    turboSample = spoolTone * ((turbo - 10.0f) / 26f).coerceIn(0f, 1f) * 0.0055f * prof.turboMul
                    if (blowOffTimer > 0f) {
                        blowOffTimer -= dt
                        val env = (blowOffTimer / 0.40f).coerceIn(0f, 1f)
                        val flutter = 0.50f + 0.50f * sin(blowOffTimer * 36f)
                        turboSample += sin(turboPhase * 1.1f * PI.toFloat()) *
                            env * flutter * blowOffStrength * 0.010f * prof.turboMul
                    }
                }

                // Engine key-off compression shudder
                if (shutdownShudderTimer > 0f) {
                    shutdownShudderTimer -= dt
                    val env = (shutdownShudderTimer / 0.52f).coerceIn(0f, 1f)
                    val wobble = sin(shutdownShudderTimer * 36f)
                    dieselSample += rumbleLp * (0.85f + wobble * 0.4f) * env * 0.55f
                }

                var fxSample = 0f

                // Starter relay metallic click
                if (starterClickTimer > 0f) {
                    starterClickTimer -= dt
                    fxSample += highPassNoise * 0.45f * (starterClickTimer / 0.08f)
                }

                // Heavy cab door metallic latch + hinge creak (open) / air-sealed steel slam (close)
                if (doorTimer > 0f) {
                    doorTimer -= dt
                    val env = (doorTimer / 0.22f).coerceIn(0f, 1f)
                    if (doorOpening) {
                        val t = 0.22f - doorTimer
                        val latchClick = if (t < 0.045f) highPassNoise * 0.65f * (1f - t / 0.045f) else 0f
                        val creak = sin(t * 280f + sin(t * 42f) * 2.2f) * 0.14f * env
                        fxSample += (latchClick + creak + rumbleLp * 0.42f * env)
                    } else {
                        val thump = sin((0.22f - doorTimer) * 145f) * 0.45f * env * env
                        fxSample += (rumbleLp * 1.95f + thump + highPassNoise * 0.34f) * env * 0.92f
                    }
                }

                // Gravel/asphalt footsteps during trailer walk-around inspection
                if (footstepTimer > 0f) {
                    footstepTimer -= dt
                    val env = (footstepTimer / 0.09f).coerceIn(0f, 1f)
                    fxSample += (rumbleLp * 0.85f + noiseLp * 0.55f) * env * env * 0.48f
                }

                // Road tire bass drone + off-road gravel crunch (zero rain-like wind hiss on asphalt!)
                val speedNorm = (speedKmh / 110f).coerceIn(0f, 1.2f)
                if (speedNorm > 0.04f) {
                    fxSample += rumbleLp * speedNorm * 0.14f
                    if (offRoad) {
                        val crunch = if (rng.nextFloat() < 0.07f) noiseLp * 0.32f else 0f
                        fxSample += (rumbleLp * 0.14f + crunch) * speedNorm
                    }
                }

                // Dual-band Realistic Semi Air Brake Exhaust (initial valve thump + pressurized relay-valve PSSSSSH)
                if (hissTimer > 0f) {
                    hissTimer -= dt
                    val p = (hissTimer / 0.42f).coerceIn(0f, 1f)
                    val initialPop = if (p > 0.84f) rumbleLp * 1.75f * ((p - 0.84f) / 0.16f) else 0f
                    val shapedAir = highPassNoise * 0.58f + noiseLp * 0.42f
                    val valveSweep = sin((1f - p) * 118f) * 0.08f * p
                    fxSample += (initialPop + shapedAir * (p * p * 0.66f + p * 0.34f) + valveSweep) * hissStrength * 0.72f
                }

                // Suspension pothole / rough-road bump thud
                if (roadBumpTimer > 0f) {
                    roadBumpTimer -= dt
                    val env = (roadBumpTimer / 0.22f).coerceIn(0f, 1f)
                    val t = 0.22f - roadBumpTimer
                    val suspThump = sin(t * 78f + (1f - env) * 6f) * 0.62f * env * env
                    val crunch = rumbleLp * 1.15f * env
                    fxSample += (suspThump + crunch) * roadBumpStrength * 0.75f
                }

                // Subtle alternating federal police patrol siren when near checkpoint / stopped
                if (policeSirenActive) {
                    sirenPhase = (sirenPhase + dt) % 1.10f
                    val sirenFreq = if (sirenPhase < 0.55f) 680f else 920f
                    sirenOsc += sirenFreq * dt
                    if (sirenOsc >= 1f) sirenOsc -= 1f
                    val wave = sin(sirenOsc * 2f * PI.toFloat()) * 0.78f + (sirenOsc * 2f - 1f) * 0.18f
                    fxSample += wave * 0.085f
                }

                // Maxis parking knob mechanical pop + air lock burst
                if (parkingPopTimer > 0f) {
                    parkingPopTimer -= dt
                    val p = (parkingPopTimer / 0.06f).coerceIn(0f, 1f)
                    fxSample += (rumbleLp * 1.85f + highPassNoise * 0.55f) * p
                }

                // Governor air dryer sneeze ("PSSSH-tu!")
                if (sneezeTimer > 0f) {
                    sneezeTimer -= dt
                    val env = (sneezeTimer / 0.30f).coerceIn(0f, 1f)
                    fxSample += (highPassNoise * 0.68f + noiseLp * 0.44f + rumbleLp * 0.40f) * env * env * 0.62f
                }

                // Gear shift mechanical clunk removed intentionally; play crisp AMT clutch-space breath on auto shifts
                if (shiftClunkTimer > 0f) {
                    shiftClunkTimer = 0f
                }
                if (autoClutchTimer > 0f) {
                    autoClutchTimer -= dt
                    val frac = 1f - (autoClutchTimer / autoClutchDur).coerceIn(0f, 1f)
                    // Subtle pneumatic clutch-actuator sigh + soft flywheel coast rumble in the quiet gap
                    val airEnv = sin(frac * PI.toFloat())
                    val breath = if (autoClutchIsUpshift) {
                        (noiseLp * 0.16f + highPassNoise * 0.055f) * airEnv * airEnv
                    } else {
                        (noiseLp * 0.12f + rumbleLp * 0.24f) * airEnv
                    }
                    val softThump = if (frac in 0.16f..0.28f) rumbleLp * 0.36f * sin(((frac - 0.16f) / 0.12f) * PI.toFloat()) else 0f
                    fxSample += breath + softThump
                }

                // Loading/unloading dock hydraulic release + confirmation chime
                if (cargoActionTimer > 0f) {
                    cargoActionTimer -= dt
                    val t = 0.55f - cargoActionTimer
                    val env = (cargoActionTimer / 0.55f).coerceIn(0f, 1f)
                    val airHiss = if (t < 0.25f) (noiseLp * 0.35f + rumbleLp * 0.25f) * (1f - t / 0.25f) else 0f
                    val chimeFreq = when {
                        t < 0.18f -> 523.25f
                        t < 0.34f -> 659.25f
                        else -> 783.99f
                    }
                    fxSample += airHiss + sin(t * chimeFreq * 2f * PI.toFloat()) * 0.11f * env
                }

                // Metallic gear grind
                if (grindTimer > 0f) {
                    grindTimer -= dt
                    val env = (grindTimer / 0.24f).coerceIn(0f, 1f)
                    val chatter = sin(grindTimer * 240f) * (0.5f + 0.5f * highPassNoise)
                    fxSample += chatter * env * 0.46f
                }

                // Collision impact (metallic crunch + deep frame thud)
                if (collisionTimer > 0f) {
                    collisionTimer -= dt
                    val env = (collisionTimer / 0.38f).coerceIn(0f, 1f)
                    val frameThud = sin((0.38f - collisionTimer) * 95f) * 0.42f * env
                    fxSample += (rumbleLp * 1.75f + frameThud + highPassNoise * 0.68f) * env * env * collisionStrength * 0.98f
                }

                // Authentic Vehicle-Specific Traffic Horns (harmonic dual-tone/triple-trumpet brass + double-tap!)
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
                        val attack = (t / 0.028f).coerceIn(0f, 1f)
                        val release = (aiHornTimer / 0.14f).coerceIn(0f, 1f)
                        attack * release
                    }

                    val f1: Float; val f2: Float; val f3: Float; val hornCutoff: Float; val hornVol: Float
                    when (aiHornType) {
                        TrafficVehicleType.SEDAN -> {
                            f1 = 408f; f2 = 512f; f3 = 816f; hornCutoff = 0.26f; hornVol = 0.24f
                        }
                        TrafficVehicleType.PICKUP -> {
                            f1 = 330f; f2 = 415f; f3 = 660f; hornCutoff = 0.22f; hornVol = 0.27f
                        }
                        TrafficVehicleType.COACH_BUS -> {
                            f1 = 262f; f2 = 330f; f3 = 392f; hornCutoff = 0.18f; hornVol = 0.31f
                        }
                        TrafficVehicleType.TRAILER_TRUCK -> {
                            f1 = 185f; f2 = 233f; f3 = 294f; hornCutoff = 0.16f; hornVol = 0.34f
                        }
                    }

                    aiHornPhase1 += f1 * dt; if (aiHornPhase1 >= 1f) aiHornPhase1 -= 1f
                    aiHornPhase2 += f2 * dt; if (aiHornPhase2 >= 1f) aiHornPhase2 -= 1f
                    aiHornPhase3 += f3 * dt; if (aiHornPhase3 >= 1f) aiHornPhase3 -= 1f

                    // Brass diaphragm wave = sawtooth + odd harmonic richness shaped through horn bell low-pass
                    val b1 = (aiHornPhase1 * 2f - 1f) * 0.50f + sin(aiHornPhase1 * 2f * PI.toFloat()) * 0.50f
                    val b2 = (aiHornPhase2 * 2f - 1f) * 0.45f + sin(aiHornPhase2 * 2f * PI.toFloat()) * 0.55f
                    val b3 = sin(aiHornPhase3 * 2f * PI.toFloat()) * 0.32f
                    val rawHorn = b1 + b2 + b3 + noiseLp * 0.06f
                    aiHornLp += (rawHorn - aiHornLp) * hornCutoff
                    fxSample += aiHornLp * hornVol * env * aiHornGain
                }

                // Refuel / inspection chime
                if (refuelChimeTimer > 0f) {
                    refuelChimeTimer -= dt
                    val t = 0.35f - refuelChimeTimer
                    val freq = if (t < 0.17f) 660f else 880f
                    fxSample += sin(t * freq * 2f * PI.toFloat()) * 0.14f * (refuelChimeTimer / 0.35f)
                }

                // Electronic IAVE / CAPUFE toll booth confirmation beep
                if (tollBeepTimer > 0f) {
                    tollBeepTimer -= dt
                    val t = 0.28f - tollBeepTimer
                    val freq = if (t < 0.11f) 1180f else 1560f
                    fxSample += sin(t * freq * 2f * PI.toFloat()) * 0.16f * (tollBeepTimer / 0.28f)
                }

                // Heavy fiberglass hood latch pop / drop clunk
                if (hoodLatchTimer > 0f) {
                    hoodLatchTimer -= dt
                    val env = (hoodLatchTimer / 0.24f).coerceIn(0f, 1f)
                    val t = 0.24f - hoodLatchTimer
                    if (hoodOpening) {
                        val pop = if (t < 0.05f) highPassNoise * 0.55f else 0f
                        val spring = sin(t * 165f) * 0.22f * env
                        fxSample += pop + spring + rumbleLp * 0.45f * env
                    } else {
                        val slam = sin(t * 92f) * 0.58f * env * env
                        fxSample += (slam + rumbleLp * 1.6f * env) * 0.85f
                    }
                }

                // Continuous diesel fuel hose pouring/glugging sound while manually holding nozzle trigger
                if (refuelFlowActive) {
                    refuelPhase += dt * 19f
                    if (refuelPhase > 6.283185f) refuelPhase -= 6.283185f
                    val glug = 0.62f + 0.38f * sin(refuelPhase)
                    fxSample += (noiseLp * 0.28f + rumbleLp * 0.22f) * glug
                }

                // Turn signal tic-tac
                if (blinkerTickTimer > 0f) {
                    blinkerTickTimer -= dt
                    val freq = if (blinkerHighTone) 1450f else 980f
                    relayPhase += freq * dt; if (relayPhase >= 1f) relayPhase -= 1f
                    fxSample += sin(relayPhase * 2f * PI.toFloat()) * (blinkerTickTimer / 0.032f) * 0.22f
                }

                // Triple-chime Semi Air Horn
                if (horn) {
                    hornTail = (hornTail + dt * 16f).coerceAtMost(1f)
                } else {
                    hornTail = (hornTail - dt * 5.5f).coerceAtLeast(0f)
                }
                if (hornTail > 0.01f) {
                    hornPhase1 += 277.2f * dt; if (hornPhase1 >= 1f) hornPhase1 -= 1f
                    hornPhase2 += 349.2f * dt; if (hornPhase2 >= 1f) hornPhase2 -= 1f
                    hornPhase3 += 440.0f * dt; if (hornPhase3 >= 1f) hornPhase3 -= 1f
                    val h1 = sin(hornPhase1 * 2f * PI.toFloat()) * 0.55f + (hornPhase1 * 2f - 1f) * 0.35f
                    val h2 = sin(hornPhase2 * 2f * PI.toFloat()) * 0.55f + (hornPhase2 * 2f - 1f) * 0.35f
                    val h3 = sin(hornPhase3 * 2f * PI.toFloat()) * 0.45f
                    fxSample += (h1 + h2 + h3) * 0.24f * hornTail
                }

                // Reverse beeper
                if (rev) {
                    reverseClock = (reverseClock + dt) % 0.72f
                    if (reverseClock < 0.30f) {
                        buzzerPhase += 1220f * dt; if (buzzerPhase >= 1f) buzzerPhase -= 1f
                        fxSample += sin(buzzerPhase * 2f * PI.toFloat()) * 0.16f
                    }
                }

                // Low air warning buzzer
                if (lowAir) {
                    alarmClock = (alarmClock + dt) % 0.48f
                    if (alarmClock < 0.25f) {
                        buzzerPhase += 880f * dt; if (buzzerPhase >= 1f) buzzerPhase -= 1f
                        fxSample += (if (buzzerPhase < 0.5f) 1f else -1f) * 0.12f
                    }
                }

                // Rain patter on cab roof/glass + discrete droplet pings + distant rolling thunder
                if (rain > 0.05f) {
                    fxSample += (noiseLp * 0.17f + highPassNoise * 0.05f) * rain
                    rainDropCooldown -= dt
                    if (rainDropCooldown <= 0f) {
                        rainDropTimer = 0.026f
                        rainDropFreq = 1100f + rng.nextFloat() * 1400f
                        rainDropCooldown = (0.045f + rng.nextFloat() * 0.12f) / rain.coerceAtLeast(0.25f)
                    }
                    if (rainDropTimer > 0f) {
                        rainDropTimer -= dt
                        rainDropPhase += rainDropFreq * dt; if (rainDropPhase >= 1f) rainDropPhase -= 1f
                        fxSample += sin(rainDropPhase * 2f * PI.toFloat()) * (rainDropTimer / 0.026f) * 0.065f * rain
                    }
                }
                if (thunderTimer > 0f) {
                    thunderTimer -= dt
                    val tEnv = (thunderTimer / 2.6f).coerceIn(0f, 1f)
                    fxSample += rumbleLp * tEnv * tEnv * 0.92f
                }

                val mixed = ((dieselSample + turboSample) * eVol) + (fxSample * sVol)
                pcm[i] = (mixed.coerceIn(-0.95f, 0.95f) * 32767f).toInt().toShort()
            }

            runCatching { track.write(pcm, 0, bufferSamples) }.onFailure { break }
        }

        runCatching {
            track.stop()
            track.release()
        }
    }
}
