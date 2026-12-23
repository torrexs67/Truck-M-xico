package com.example.renderer

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.GLUtils
import android.opengl.Matrix
import com.example.data.AmericanTruckSpec
import com.example.data.CameraMode
import com.example.data.GraphicsSettings
import com.example.data.HeadlightMode
import com.example.data.HoodStyle
import com.example.data.TrailerType
import com.example.data.TruckPaintLivery
import com.example.simulation.BlinkerState
import com.example.simulation.FuelHoseState
import com.example.simulation.MexicoRoadWorld
import com.example.simulation.MutableRoadSample
import com.example.simulation.PropKind
import com.example.simulation.RoadImperfectionKind
import com.example.simulation.SceneryProp
import com.example.simulation.SleepPhase
import com.example.simulation.TrafficVehicleType
import com.example.simulation.TruckSimulationState
import com.example.simulation.WalkPhase
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

class TruckGLRenderer(
    private val truckSpec: AmericanTruckSpec,
    private val livery: TruckPaintLivery,
    private val trailerType: TrailerType,
    private val roadWorld: MexicoRoadWorld,
    private val onFpsMeasured: (Int) -> Unit
) : GLSurfaceView.Renderer {

    @Volatile
    var simState: TruckSimulationState = TruckSimulationState()

    @Volatile
    var cameraMode: CameraMode = CameraMode.CAB_DRIVER

    @Volatile
    var graphicsSettings: GraphicsSettings = GraphicsSettings()

    @Volatile
    var cabLookYawDeg: Float = 0f

    @Volatile
    var cabLookPitchDeg: Float = 0f

    @Volatile
    var freeCamZoom: Float = 1.0f

    @Volatile
    var isPaused: Boolean = false

    @Volatile
    var exhaustSmokeEnabled: Boolean = true

    @Volatile
    var windshieldScreenQuad: FloatArray? = null

    @Volatile
    var wiperPivotsScreen: FloatArray? = null

    @Volatile
    var sunScreenX: Float = 0.5f

    @Volatile
    var sunScreenY: Float = 0.25f

    @Volatile
    var sunGlareStrength: Float = 0f

    private var sunDirX = 0.45f
    private var sunDirY = 0.78f
    private var sunDirZ = 0.42f
    private val sunClipPt = FloatArray(4)
    private val headSides = floatArrayOf(-1f, 1f)
    private val roofXsEuro = floatArrayOf(-0.88f, -0.44f, 0f, 0.44f, 0.88f)
    private val roofXsUs = floatArrayOf(-0.74f, -0.37f, 0f, 0.37f, 0.74f)
    private val tailSides = floatArrayOf(-0.92f, 0.92f)
    private val trailerSideBlinkZs = floatArrayOf(-2.8f, -6.2f, -9.6f)
    private val trailerSideMarkerZs = floatArrayOf(-1.6f, -5.6f, -10.0f)
    private val trailerSideMarkerXs = floatArrayOf(-1.26f, 1.26f)
    private val parkedDockZs = floatArrayOf(-38.5f, -27.5f, -16.5f, 16.5f, 27.5f, 38.5f)
    private val yardSampleScratch = MutableRoadSample()
    private val yardMatScratch = FloatArray(16)
    private val yardSubMatScratch = FloatArray(16)

    private val wsLocalPts = FloatArray(16)
    private val wsClipPt = FloatArray(4)
    private val wsMvpScratch = FloatArray(16)
    private val wsQuadOutA = FloatArray(8)
    private val wsQuadOutB = FloatArray(8)
    private val wsWiperOutA = FloatArray(4)
    private val wsWiperOutB = FloatArray(4)
    private var wsSwapToggle = false

    private var program = 0
    private var lineProgram = 0
    private var mirrorProgram = 0
    private var shadowProgram = 0
    private var shadowCastProgram = 0
    private var waterProgram = 0
    private var stencilBits = 0

    private var uMvpHandle = 0
    private var uModelHandle = 0
    private var uLightDirHandle = 0
    private var uSkyColorHandle = 0
    private var uFogColorHandle = 0
    private var uFogDensityHandle = 0
    private var uSunTintHandle = 0
    private var uCamPosHandle = 0
    private var uQualityTierHandle = 0
    private var uRainHandle = 0
    private var uHeadlightsOnHandle = 0
    private var uLightLevelHandle = 0
    private var uFogLightsHandle = 0
    private var uIsCabInteriorHandle = 0
    private var uCabDomeLightHandle = 0
    private var uEmissiveHandle = 0
    private var uTruckPosHandle = 0
    private var uTruckFwdHandle = 0
    private var aPosHandle = 0
    private var aNormalHandle = 0
    private var aColorHandle = 0

    private var uLineMvpHandle = 0
    private var uLineColorHandle = 0
    private var aLinePosHandle = 0

    private var uMirrorMvpHandle = 0
    private var uMirrorTexHandle = 0
    private var aMirrorPosHandle = 0
    private var aMirrorUvHandle = 0

    private var uShadowMvpHandle = 0
    private var uShadowAlphaHandle = 0
    private var aShadowPosHandle = 0
    private var aShadowUvHandle = 0

    private var uScVpHandle = 0
    private var uScModelHandle = 0
    private var uScSunDirHandle = 0
    private var uScPlanePointHandle = 0
    private var uScPlaneNormalHandle = 0
    private var uScAlphaHandle = 0
    private var aScPosHandle = 0

    private var uWaterMvpHandle = 0
    private var uWaterModelHandle = 0
    private var uWaterTimeHandle = 0
    private var uWaterSkyHandle = 0
    private var uWaterSunTintHandle = 0
    private var uWaterFogColorHandle = 0
    private var uWaterFogDensityHandle = 0
    private var uWaterCamPosHandle = 0
    private var aWaterPosHandle = 0

    private var sunRayBuf: FloatBuffer? = null
    private var sunRayVertCount = 0

    @Volatile
    var externalLowMemory: Boolean = false
    private var ramPressureLevel = 0
    private var lastRamCheckFrame = -100
    private var lastRamPressureLevel = 0
    private var avgFrameMs = 16.7f

    // Mirror FBO resources (GL_RGBA + separate depth RBs for universal driver/emulator compatibility)
    private var mirrorResAllocated = 0
    private var leftMirrorFbo = 0
    private var rightMirrorFbo = 0
    private var leftMirrorTex = 0
    private var rightMirrorTex = 0
    private var leftDepthRb = 0
    private var rightDepthRb = 0
    private var mirrorQuadBuf: FloatBuffer? = null
    private var dashQuadBuf: FloatBuffer? = null

    // Live multi-gauge digital cockpit OLED cluster (512x256 reused Bitmap, updated only when quantized values change!)
    private var dashTexId = 0
    private var dashBitmap: Bitmap? = null
    private var dashCanvas: Canvas? = null
    private var dashSpeedPaint: Paint? = null
    private var dashUnitPaint: Paint? = null
    private var dashBorderPaint: Paint? = null
    private var dashBarBgPaint: Paint? = null
    private var dashFillPaint: Paint? = null
    private var dashArcRect = RectF()
    private var lastDashKey = Int.MIN_VALUE
    private var lastDashUpdateFrame = -10L

    // Streaming 1:1 road/terrain window cache
    private val chunkSizeMeters = 160f
    private val streamChunks = HashMap<Int, MeshData>(10)
    private var cachedProps: List<SceneryProp> = emptyList()
    private var lastStreamChunkIndex = Int.MIN_VALUE

    private lateinit var groundPlaneMesh: MeshData
    private lateinit var skyDomeMesh: MeshData
    private lateinit var cloudsMesh: MeshData
    private lateinit var stormCloudsMesh: MeshData
    private lateinit var tractorMesh: MeshData
    private lateinit var dieselEngineBayMesh: MeshData
    private lateinit var truckHoodMesh: MeshData
    private lateinit var tollBarrierArmMesh: MeshData
    private lateinit var trailerMesh: MeshData
    private lateinit var landingGearMesh: MeshData
    private lateinit var exteriorMirrorsMesh: MeshData
    private lateinit var steerWheelMesh: MeshData
    private lateinit var driveWheelMesh: MeshData
    private lateinit var darkSteerWheelMesh: MeshData
    private lateinit var darkDriveWheelMesh: MeshData
    private lateinit var cabInteriorMesh: MeshData
    private lateinit var cabDoorMesh: MeshData
    private lateinit var steeringWheelMesh: MeshData
    private lateinit var speedNeedleMesh: MeshData
    private lateinit var rpmNeedleMesh: MeshData
    private lateinit var gearShifterMesh: MeshData
    private lateinit var wiperMesh: MeshData
    private lateinit var brakeLightMesh: MeshData
    private lateinit var blinkerLightMesh: MeshData
    private lateinit var whiteLightMesh: MeshData
    private lateinit var waterQuadMesh: MeshData
    private lateinit var fuelNozzleMesh: MeshData
    private lateinit var driverArmMesh: MeshData
    private lateinit var driverRightArmMesh: MeshData
    private lateinit var driverBodyMesh: MeshData
    private lateinit var driverHeadMesh: MeshData
    private lateinit var cabPedalMesh: MeshData
    private lateinit var cabGasPedalMesh: MeshData
    private lateinit var forkliftMesh: MeshData
    private lateinit var cargoPalletMesh: MeshData
    private lateinit var dockDoorMesh: MeshData
    private lateinit var redStrobeMesh: MeshData
    private lateinit var blueStrobeMesh: MeshData
    private var propMeshes: Map<PropKind, MeshData> = emptyMap()
    private var trafficMeshes: Map<TrafficVehicleType, List<MeshData>> = emptyMap()
    private var trafficTrailerMeshes: List<MeshData> = emptyList()
    private val signTextureCache = RoadSignTextureCache(maxEntries = 18)
    private val smokeSystem = ExhaustSmokeSystem(maxPuffs = 64, maxTrafficPuffs = 56)
    private var lastSmokeDt = 0.016f
    private var smokeProgram = 0
    private var uSmokeMvpHandle = 0
    private var uSmokeColorHandle = 0
    private var aSmokePosHandle = 0
    private var aSmokeUvHandle = 0
    private var smokeQuadBuf: FloatBuffer? = null
    private var lastSmokeNs = System.nanoTime()
    private var rainBuffer: FloatBuffer? = null
    private var hoseBuffer: FloatBuffer? = null
    private var airHoseBuffer: FloatBuffer? = null
    private var bayLineBuffer: FloatBuffer? = null
    private var sunQuadBuf: FloatBuffer? = null
    private var celestialDiscBuf: FloatBuffer? = null
    private var starTrisBuf: FloatBuffer? = null
    private var shadowQuadBuf: FloatBuffer? = null
    private val isEuroCoe: Boolean = truckSpec.hoodStyle == HoodStyle.EURO_COE_SCANYO ||
        truckSpec.hoodStyle == HoodStyle.EURO_COE_FH16 ||
        truckSpec.hoodStyle == HoodStyle.EURO_COE_ACTROS ||
        truckSpec.hoodStyle == HoodStyle.EURO_COE_MANO ||
        truckSpec.hoodStyle == HoodStyle.EURO_COE_DAFO

    private val projMatrix = FloatArray(16)
    private val mirrorProjMatrix = FloatArray(16)
    private val mirrorViewMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val tempMat = FloatArray(16)
    private val cabParentMatrix = FloatArray(16)
    private val childMatrixScratch = FloatArray(16)
    private val carParentMatrix = FloatArray(16)
    private val rollMatScratch = FloatArray(16)
    private val carSampleScratch = MutableRoadSample()

    // Fluid damped driver-hand positions & orientations inside the 3D cab
    private var smoothLhX = 0.70f
    private var smoothLhY = 2.14f
    private var smoothLhZ = 0.59f
    private var smoothLhPitch = -14f
    private var smoothLhYaw = -16f
    private var smoothRhX = 0.26f
    private var smoothRhY = 2.14f
    private var smoothRhZ = 0.59f
    private var smoothRhPitch = -18f
    private var smoothRhYaw = 18f
    private var lastHandAnimNs = System.nanoTime()

    private var skyR = 0.45f
    private var skyG = 0.68f
    private var skyB = 0.90f
    private var skySunBoost = 1.0f

    private var camEyeX = 0f
    private var camEyeY = 2.54f
    private var camEyeZ = 0f

    private var viewWidth = 1
    private var viewHeight = 1
    private var frameCount = 0
    private var totalFrames = 0
    private var lastFpsTime = System.nanoTime()
    private var rainTime = 0f
    private var animFrames = 0L

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)
        val sBits = IntArray(1)
        GLES20.glGetIntegerv(GLES20.GL_STENCIL_BITS, sBits, 0)
        stencilBits = sBits[0]

        program = compileProgram(VERTEX_SHADER, FRAGMENT_SHADER)
        uMvpHandle = GLES20.glGetUniformLocation(program, "uMVP")
        uModelHandle = GLES20.glGetUniformLocation(program, "uModel")
        uLightDirHandle = GLES20.glGetUniformLocation(program, "uLightDir")
        uSkyColorHandle = GLES20.glGetUniformLocation(program, "uSkyColor")
        uFogColorHandle = GLES20.glGetUniformLocation(program, "uFogColor")
        uFogDensityHandle = GLES20.glGetUniformLocation(program, "uFogDensity")
        uSunTintHandle = GLES20.glGetUniformLocation(program, "uSunTint")
        uCamPosHandle = GLES20.glGetUniformLocation(program, "uCamPos")
        uQualityTierHandle = GLES20.glGetUniformLocation(program, "uQualityTier")
        uRainHandle = GLES20.glGetUniformLocation(program, "uRain")
        uHeadlightsOnHandle = GLES20.glGetUniformLocation(program, "uHeadlightsOn")
        uLightLevelHandle = GLES20.glGetUniformLocation(program, "uLightLevel")
        uFogLightsHandle = GLES20.glGetUniformLocation(program, "uFogLights")
        uIsCabInteriorHandle = GLES20.glGetUniformLocation(program, "uIsCabInterior")
        uCabDomeLightHandle = GLES20.glGetUniformLocation(program, "uCabDomeLight")
        uEmissiveHandle = GLES20.glGetUniformLocation(program, "uEmissive")
        uTruckPosHandle = GLES20.glGetUniformLocation(program, "uTruckPos")
        uTruckFwdHandle = GLES20.glGetUniformLocation(program, "uTruckFwd")
        aPosHandle = GLES20.glGetAttribLocation(program, "aPos")
        aNormalHandle = GLES20.glGetAttribLocation(program, "aNormal")
        aColorHandle = GLES20.glGetAttribLocation(program, "aColor")

        lineProgram = compileProgram(LINE_VERTEX_SHADER, LINE_FRAGMENT_SHADER)
        uLineMvpHandle = GLES20.glGetUniformLocation(lineProgram, "uMVP")
        uLineColorHandle = GLES20.glGetUniformLocation(lineProgram, "uColor")
        aLinePosHandle = GLES20.glGetAttribLocation(lineProgram, "aPos")

        mirrorProgram = compileProgram(MIRROR_VERTEX_SHADER, MIRROR_FRAGMENT_SHADER)
        uMirrorMvpHandle = GLES20.glGetUniformLocation(mirrorProgram, "uMVP")
        uMirrorTexHandle = GLES20.glGetUniformLocation(mirrorProgram, "uTex")
        aMirrorPosHandle = GLES20.glGetAttribLocation(mirrorProgram, "aPos")
        aMirrorUvHandle = GLES20.glGetAttribLocation(mirrorProgram, "aUV")

        shadowProgram = compileProgram(SHADOW_VERTEX_SHADER, SHADOW_FRAGMENT_SHADER)
        uShadowMvpHandle = GLES20.glGetUniformLocation(shadowProgram, "uMVP")
        uShadowAlphaHandle = GLES20.glGetUniformLocation(shadowProgram, "uAlpha")
        aShadowPosHandle = GLES20.glGetAttribLocation(shadowProgram, "aPos")
        aShadowUvHandle = GLES20.glGetAttribLocation(shadowProgram, "aUV")

        shadowCastProgram = compileProgram(SHADOW_CAST_VERTEX_SHADER, SHADOW_CAST_FRAGMENT_SHADER)
        uScVpHandle = GLES20.glGetUniformLocation(shadowCastProgram, "uVP")
        uScModelHandle = GLES20.glGetUniformLocation(shadowCastProgram, "uModel")
        uScSunDirHandle = GLES20.glGetUniformLocation(shadowCastProgram, "uSunDir")
        uScPlanePointHandle = GLES20.glGetUniformLocation(shadowCastProgram, "uPlanePoint")
        uScPlaneNormalHandle = GLES20.glGetUniformLocation(shadowCastProgram, "uPlaneNormal")
        uScAlphaHandle = GLES20.glGetUniformLocation(shadowCastProgram, "uAlpha")
        aScPosHandle = GLES20.glGetAttribLocation(shadowCastProgram, "aPos")

        waterProgram = compileProgram(WATER_VERTEX_SHADER, WATER_FRAGMENT_SHADER)
        uWaterMvpHandle = GLES20.glGetUniformLocation(waterProgram, "uMVP")
        uWaterModelHandle = GLES20.glGetUniformLocation(waterProgram, "uModel")
        uWaterTimeHandle = GLES20.glGetUniformLocation(waterProgram, "uTime")
        uWaterSkyHandle = GLES20.glGetUniformLocation(waterProgram, "uSkyColor")
        uWaterSunTintHandle = GLES20.glGetUniformLocation(waterProgram, "uSunTint")
        uWaterFogColorHandle = GLES20.glGetUniformLocation(waterProgram, "uFogColor")
        uWaterFogDensityHandle = GLES20.glGetUniformLocation(waterProgram, "uFogDensity")
        uWaterCamPosHandle = GLES20.glGetUniformLocation(waterProgram, "uCamPos")
        aWaterPosHandle = GLES20.glGetAttribLocation(waterProgram, "aPos")

        releaseGpuResources()
        lastStreamChunkIndex = Int.MIN_VALUE
        smokeSystem.reset()
        lastSmokeNs = System.nanoTime()
        initModernDashTexture()

        smokeProgram = compileProgram(SMOKE_VERTEX_SHADER, SMOKE_FRAGMENT_SHADER)
        uSmokeMvpHandle = GLES20.glGetUniformLocation(smokeProgram, "uMVP")
        uSmokeColorHandle = GLES20.glGetUniformLocation(smokeProgram, "uColor")
        aSmokePosHandle = GLES20.glGetAttribLocation(smokeProgram, "aPos")
        aSmokeUvHandle = GLES20.glGetAttribLocation(smokeProgram, "aUV")

        groundPlaneMesh = LowPolyMeshBuilder.buildBiomeGroundPlane(roadWorld.route.biome)
        skyDomeMesh = LowPolyMeshBuilder.buildSkyDomeMesh()
        cloudsMesh = LowPolyMeshBuilder.buildCloudsMesh()
        stormCloudsMesh = LowPolyMeshBuilder.buildStormCloudsMesh()
        tractorMesh = LowPolyMeshBuilder.buildAmericanTractor(truckSpec, livery, includeWheels = false, includeHood = false)
        dieselEngineBayMesh = LowPolyMeshBuilder.buildDieselEngineBayMesh(truckSpec)
        truckHoodMesh = LowPolyMeshBuilder.buildTruckHoodMesh(truckSpec, livery)
        tollBarrierArmMesh = LowPolyMeshBuilder.buildTollBarrierArmMesh()
        trailerMesh = LowPolyMeshBuilder.buildTrailer(trailerType, livery, includeWheels = false)
        landingGearMesh = LowPolyMeshBuilder.buildTrailerLandingGearMesh()
        exteriorMirrorsMesh = LowPolyMeshBuilder.buildExteriorMirrorsMesh(truckSpec)
        steerWheelMesh = LowPolyMeshBuilder.buildTruckWheelMesh(0.30f, 0.52f)
        driveWheelMesh = LowPolyMeshBuilder.buildTruckWheelMesh(0.42f, 0.52f)
        darkSteerWheelMesh = LowPolyMeshBuilder.buildTruckWheelMesh(0.30f, 0.52f, darkAlloy = true)
        darkDriveWheelMesh = LowPolyMeshBuilder.buildTruckWheelMesh(0.42f, 0.52f, darkAlloy = true)
        cabInteriorMesh = LowPolyMeshBuilder.buildCabInteriorAndSleeper(truckSpec, livery, includeExteriorHood = false)
        cabDoorMesh = LowPolyMeshBuilder.buildCabDoorMesh(livery)
        steeringWheelMesh = LowPolyMeshBuilder.buildSteeringWheelMesh(truckSpec)
        speedNeedleMesh = LowPolyMeshBuilder.buildGaugeNeedleMesh(0.18f, 0.88f, 1.0f)
        rpmNeedleMesh = LowPolyMeshBuilder.buildGaugeNeedleMesh(1.0f, 0.34f, 0.14f)
        gearShifterMesh = LowPolyMeshBuilder.buildGearShifterMesh()
        wiperMesh = LowPolyMeshBuilder.buildWiperMesh()
        brakeLightMesh = LowPolyMeshBuilder.buildLightQuadMesh(1.0f, 0.10f, 0.08f)
        blinkerLightMesh = LowPolyMeshBuilder.buildLightQuadMesh(1.0f, 0.65f, 0.05f)
        whiteLightMesh = LowPolyMeshBuilder.buildLightQuadMesh(1.0f, 0.96f, 0.80f)
        redStrobeMesh = LowPolyMeshBuilder.buildLightQuadMesh(1.0f, 0.08f, 0.08f)
        blueStrobeMesh = LowPolyMeshBuilder.buildLightQuadMesh(0.08f, 0.42f, 1.0f)
        waterQuadMesh = LowPolyMeshBuilder.buildWaterQuadMesh()
        fuelNozzleMesh = LowPolyMeshBuilder.buildFuelNozzleMesh()
        driverArmMesh = LowPolyMeshBuilder.buildDriverArmMesh(isLeft = true)
        driverRightArmMesh = LowPolyMeshBuilder.buildDriverArmMesh(isLeft = false)
        driverBodyMesh = LowPolyMeshBuilder.buildDriverBodyMesh()
        driverHeadMesh = LowPolyMeshBuilder.buildDriverHeadMesh()
        cabPedalMesh = LowPolyMeshBuilder.buildCabPedalMesh(isWideGas = false)
        cabGasPedalMesh = LowPolyMeshBuilder.buildCabPedalMesh(isWideGas = true)
        forkliftMesh = LowPolyMeshBuilder.buildForkliftMesh()
        cargoPalletMesh = LowPolyMeshBuilder.buildCargoPalletMesh()
        dockDoorMesh = LowPolyMeshBuilder.buildDockRollUpDoorMesh()
        propMeshes = LowPolyMeshBuilder.buildPropMeshes()

        val palette = listOf(
            floatArrayOf(0.86f, 0.22f, 0.22f),
            floatArrayOf(0.22f, 0.52f, 0.84f),
            floatArrayOf(0.92f, 0.92f, 0.94f),
            floatArrayOf(0.92f, 0.68f, 0.14f),
            floatArrayOf(0.25f, 0.58f, 0.36f)
        )
        trafficMeshes = TrafficVehicleType.entries.associateWith { vType ->
            palette.map { LowPolyMeshBuilder.buildTrafficVehicle(vType, it) }
        }
        trafficTrailerMeshes = palette.map { LowPolyMeshBuilder.buildTrafficTrailerMesh(it) }

        // Textured mirror quad (-0.5..0.5 in X/Y, facing -Z toward driver)
        val mq = floatArrayOf(
            -0.5f, -0.5f, 0f, 1f, 0f,
            0.5f, -0.5f, 0f, 0f, 0f,
            0.5f, 0.5f, 0f, 0f, 1f,
            -0.5f, -0.5f, 0f, 1f, 0f,
            0.5f, 0.5f, 0f, 0f, 1f,
            -0.5f, 0.5f, 0f, 1f, 1f
        )
        mirrorQuadBuf = ByteBuffer.allocateDirect(mq.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().put(mq).apply { position(0) }

        // Upright digital dash quad facing -Z toward driver (+X is driver-left, Bitmap v=0 is top)
        val dq = floatArrayOf(
            -0.5f, -0.5f, 0f, 1f, 1f,
            0.5f, -0.5f, 0f, 0f, 1f,
            0.5f, 0.5f, 0f, 0f, 0f,
            -0.5f, -0.5f, 0f, 1f, 1f,
            0.5f, 0.5f, 0f, 0f, 0f,
            -0.5f, 0.5f, 0f, 1f, 0f
        )
        dashQuadBuf = ByteBuffer.allocateDirect(dq.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().put(dq).apply { position(0) }

        val sunQ = floatArrayOf(
            -14f, -14f, 0f, 14f, -14f, 0f, 14f, 14f, 0f,
            -14f, -14f, 0f, 14f, 14f, 0f, -14f, 14f, 0f
        )
        sunQuadBuf = ByteBuffer.allocateDirect(sunQ.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().put(sunQ).apply { position(0) }

        // Tapered radial crepuscular sun god-ray fan (14 volumetric light shafts in XY plane)
        val rayCount = 14
        val rayFloats = FloatArray(rayCount * 9)
        val rayRng = Random(137)
        for (i in 0 until rayCount) {
            val baseAng = i * (2f * PI.toFloat() / rayCount) + (rayRng.nextFloat() - 0.5f) * 0.14f
            val halfSpan = 0.042f + rayRng.nextFloat() * 0.055f
            val len = 0.62f + rayRng.nextFloat() * 0.72f
            val b = i * 9
            rayFloats[b] = 0f; rayFloats[b + 1] = 0f; rayFloats[b + 2] = 0f
            rayFloats[b + 3] = cos(baseAng - halfSpan) * len
            rayFloats[b + 4] = sin(baseAng - halfSpan) * len
            rayFloats[b + 5] = 0f
            rayFloats[b + 6] = cos(baseAng + halfSpan) * len
            rayFloats[b + 7] = sin(baseAng + halfSpan) * len
            rayFloats[b + 8] = 0f
        }
        sunRayVertCount = rayCount * 3
        sunRayBuf = ByteBuffer.allocateDirect(rayFloats.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().put(rayFloats).apply { position(0) }

        // Soft contact shadow unit quad in XZ plane facing +Y (CCW winding)
        val shQ = floatArrayOf(
            -0.5f, 0f, -0.5f, 0f, 0f,
            -0.5f, 0f, 0.5f, 0f, 1f,
            0.5f, 0f, 0.5f, 1f, 1f,
            -0.5f, 0f, -0.5f, 0f, 0f,
            0.5f, 0f, 0.5f, 1f, 1f,
            0.5f, 0f, -0.5f, 1f, 0f
        )
        shadowQuadBuf = ByteBuffer.allocateDirect(shQ.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().put(shQ).apply { position(0) }

        val smQ = floatArrayOf(
            -0.5f, -0.5f, 0f, 0f, 0f,
            0.5f, -0.5f, 0f, 1f, 0f,
            0.5f, 0.5f, 0f, 1f, 1f,
            -0.5f, -0.5f, 0f, 0f, 0f,
            0.5f, 0.5f, 0f, 1f, 1f,
            -0.5f, 0.5f, 0f, 0f, 1f
        )
        smokeQuadBuf = ByteBuffer.allocateDirect(smQ.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().put(smQ).apply { position(0) }

        val rainMax = 160
        rainBuffer = ByteBuffer.allocateDirect(rainMax * 6 * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
        hoseBuffer = ByteBuffer.allocateDirect(17 * 3 * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
        airHoseBuffer = ByteBuffer.allocateDirect(25 * 3 * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
        bayLineBuffer = ByteBuffer.allocateDirect(5 * 3 * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()

        // Smooth 24-segment circular disc (radius 1.0 in XY plane) for Sun, Moon, halos & crater shade
        val discSegs = 24
        val discFloats = FloatArray(discSegs * 3 * 3)
        for (i in 0 until discSegs) {
            val a0 = (i.toFloat() / discSegs) * 2f * PI.toFloat()
            val a1 = ((i + 1).toFloat() / discSegs) * 2f * PI.toFloat()
            val o = i * 9
            discFloats[o] = 0f; discFloats[o + 1] = 0f; discFloats[o + 2] = 0f
            discFloats[o + 3] = cos(a0); discFloats[o + 4] = sin(a0); discFloats[o + 5] = 0f
            discFloats[o + 6] = cos(a1); discFloats[o + 7] = sin(a1); discFloats[o + 8] = 0f
        }
        celestialDiscBuf = ByteBuffer.allocateDirect(discFloats.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().put(discFloats).apply { position(0) }

        // 70 crisp upper-hemisphere star triangles (deterministic, zero flicker jitter)
        val starRng = Random(1337)
        val starCount = 70
        val starFloats = FloatArray(starCount * 9)
        for (i in 0 until starCount) {
            val az = starRng.nextFloat() * 2f * PI.toFloat()
            val el = 0.22f + starRng.nextFloat() * 1.15f
            val r = 420f
            val sx = cos(el) * sin(az) * r
            val sy = sin(el) * r
            val sz = cos(el) * cos(az) * r
            val sSize = 1.6f + starRng.nextFloat() * 2.2f
            // Tangent vectors roughly perpendicular to radial vector
            val tx = cos(az) * sSize
            val tz = -sin(az) * sSize
            val o = i * 9
            starFloats[o] = sx - tx; starFloats[o + 1] = sy - sSize * 0.6f; starFloats[o + 2] = sz - tz
            starFloats[o + 3] = sx + tx; starFloats[o + 4] = sy - sSize * 0.6f; starFloats[o + 5] = sz + tz
            starFloats[o + 6] = sx; starFloats[o + 7] = sy + sSize * 1.1f; starFloats[o + 8] = sz
        }
        starTrisBuf = ByteBuffer.allocateDirect(starFloats.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().put(starFloats).apply { position(0) }
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewWidth = width.coerceAtLeast(1)
        viewHeight = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, viewWidth, viewHeight)
        val aspect = viewWidth.toFloat() / viewHeight.toFloat()
        val fovY = if (aspect < 1.0f) 74f else 68f
        Matrix.perspectiveM(projMatrix, 0, fovY, aspect, 0.12f, 1400f)
    }

    private fun ensureMirrorFbos(res: Int) {
        if (res == mirrorResAllocated && leftMirrorFbo != 0) return
        if (leftMirrorFbo != 0) {
            val fbos = intArrayOf(leftMirrorFbo, rightMirrorFbo)
            val texs = intArrayOf(leftMirrorTex, rightMirrorTex)
            val rbs = intArrayOf(leftDepthRb, rightDepthRb)
            GLES20.glDeleteFramebuffers(2, fbos, 0)
            GLES20.glDeleteTextures(2, texs, 0)
            GLES20.glDeleteRenderbuffers(2, rbs, 0)
        }
        mirrorResAllocated = res
        val w = res
        val h = (res * 1.45f).toInt()

        val fboArr = IntArray(2)
        val texArr = IntArray(2)
        val rbArr = IntArray(2)
        GLES20.glGenFramebuffers(2, fboArr, 0)
        GLES20.glGenTextures(2, texArr, 0)
        GLES20.glGenRenderbuffers(2, rbArr, 0)

        leftMirrorFbo = fboArr[0]
        rightMirrorFbo = fboArr[1]
        leftMirrorTex = texArr[0]
        rightMirrorTex = texArr[1]
        leftDepthRb = rbArr[0]
        rightDepthRb = rbArr[1]

        for (idx in 0..1) {
            GLES20.glBindRenderbuffer(GLES20.GL_RENDERBUFFER, rbArr[idx])
            GLES20.glRenderbufferStorage(GLES20.GL_RENDERBUFFER, GLES20.GL_DEPTH_COMPONENT16, w, h)

            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texArr[idx])
            GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGBA, w, h, 0, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, null)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)

            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, fboArr[idx])
            GLES20.glFramebufferTexture2D(GLES20.GL_FRAMEBUFFER, GLES20.GL_COLOR_ATTACHMENT0, GLES20.GL_TEXTURE_2D, texArr[idx], 0)
            GLES20.glFramebufferRenderbuffer(GLES20.GL_FRAMEBUFFER, GLES20.GL_DEPTH_ATTACHMENT, GLES20.GL_RENDERBUFFER, rbArr[idx])
        }
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
        GLES20.glBindRenderbuffer(GLES20.GL_RENDERBUFFER, 0)
    }

    private fun updateRamBudget() {
        if (totalFrames - lastRamCheckFrame < 75 && !externalLowMemory) return
        lastRamCheckFrame = totalFrames
        val rt = Runtime.getRuntime()
        val maxMem = rt.maxMemory().coerceAtLeast(1L)
        val usedMem = (rt.totalMemory() - rt.freeMemory()).coerceAtLeast(0L)
        val heapRatio = usedMem.toFloat() / maxMem.toFloat()
        ramPressureLevel = when {
            externalLowMemory || heapRatio > 0.80f || avgFrameMs > 54f -> 2
            heapRatio > 0.66f || avgFrameMs > 39f -> 1
            else -> 0
        }
        if (ramPressureLevel >= 2) {
            signTextureCache.release()
        }
    }

    private fun updateStreamingWindow(truckS: Float, drawDist: Float) {
        val currentIdx = (truckS / chunkSizeMeters).toInt().coerceAtLeast(0)
        val maxIdx = (roadWorld.totalLength / chunkSizeMeters).toInt()
        val backCount = if (ramPressureLevel >= 1) 1 else 2
        val aheadBase = ((drawDist / chunkSizeMeters).toInt() + 2).coerceIn(3, 5)
        val aheadCount = when (ramPressureLevel) {
            2 -> 2
            1 -> aheadBase.coerceAtMost(3)
            else -> aheadBase
        }
        val minKeep = (currentIdx - backCount).coerceAtLeast(0)
        val maxKeep = (currentIdx + aheadCount).coerceAtMost(maxIdx)

        val pressureChanged = ramPressureLevel > lastRamPressureLevel
        lastRamPressureLevel = ramPressureLevel

        if (currentIdx != lastStreamChunkIndex || streamChunks.isEmpty() || pressureChanged) {
            lastStreamChunkIndex = currentIdx

            val iter = streamChunks.entries.iterator()
            while (iter.hasNext()) {
                val entry = iter.next()
                if (entry.key < minKeep || entry.key > maxKeep) {
                    deleteVbo(entry.value)
                    iter.remove()
                }
            }

            for (idx in minKeep..maxKeep) {
                if (!streamChunks.containsKey(idx)) {
                    val startS = idx * chunkSizeMeters
                    val endS = ((idx + 1) * chunkSizeMeters).coerceAtMost(roadWorld.totalLength)
                    if (endS > startS + 1f) {
                        val nodes = roadWorld.buildWindowNodes(startS, endS, 10f)
                        streamChunks[idx] = LowPolyMeshBuilder.buildRoadChunk(nodes, roadWorld.route.biome)
                    }
                }
            }

            val padBack = if (ramPressureLevel >= 1) 90f else 160f
            val padAhead = if (ramPressureLevel >= 2) 110f else if (ramPressureLevel == 1) 160f else 220f
            val propStart = (minKeep * chunkSizeMeters - padBack).coerceAtLeast(0f)
            val propEnd = ((maxKeep + 1) * chunkSizeMeters + padAhead).coerceAtMost(roadWorld.totalLength)
            cachedProps = roadWorld.generateWindowProps(propStart, propEnd)
        }
    }

    override fun onDrawFrame(gl: GL10?) {
        val state = simState
        val gfx = graphicsSettings
        val drawDist = (gfx.drawDistanceMeters * 1.38f).coerceAtLeast(380f)
        val truckS = state.distanceMeters
        val tier = gfx.quality.shaderTier
        totalFrames++
        val nowNs = System.nanoTime()
        val smokeDt = ((nowNs - lastSmokeNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastSmokeNs = nowNs
        lastSmokeDt = smokeDt
        avgFrameMs = avgFrameMs * 0.92f + (smokeDt * 1000f) * 0.08f
        updateRamBudget()
        if (!isPaused) {
            animFrames++
            smokeSystem.update(
                dt = smokeDt,
                truckX = state.worldX,
                truckY = state.worldY,
                truckZ = state.worldZ,
                truckHeadingRad = state.truckHeadingRad,
                truckPitchRad = state.pitchRad,
                truckRollRad = state.rollRad,
                truckSpeedMs = state.speedMs,
                hoodStyle = truckSpec.hoodStyle,
                engineRunning = state.engineRunning,
                smokeIntensity = state.exhaustSmokeIntensity,
                smokeBlackness = state.exhaustSmokeBlackness,
                enabled = exhaustSmokeEnabled
            )
        }

        val effectiveDrawDist = when (ramPressureLevel) {
            2 -> drawDist * 0.62f
            1 -> drawDist * 0.80f
            else -> drawDist
        }.coerceAtLeast(240f)
        updateStreamingWindow(truckS, effectiveDrawDist)

        val tod = state.timeOfDay
        val rain = state.rainIntensity
        val clouds = state.cloudCoverage.coerceIn(0f, 1f)
        updateSkyAtmosphere(tod, rain, clouds)

        val isWalkMode = state.walkPhase != WalkPhase.INSIDE_CAB
        val isCabView = !isWalkMode && (cameraMode == CameraMode.CAB_DRIVER || cameraMode == CameraMode.CAB_SLEEPER)

        // 0. Render real-time Side Mirrors into offscreen FBOs (alternating on Low for 60 FPS lock!)
        if (gfx.mirrorsEnabled && isCabView && state.sleepPhase == SleepPhase.NONE) {
            val res = gfx.quality.mirrorResolution
            ensureMirrorFbos(res)
            val mW = res
            val mH = (res * 1.45f).toInt()
            if (tier <= 1) {
                if (totalFrames % 2 == 0) {
                    renderMirrorPass(state, leftMirrorFbo, mW, mH, isLeft = true)
                } else {
                    renderMirrorPass(state, rightMirrorFbo, mW, mH, isLeft = false)
                }
            } else {
                renderMirrorPass(state, leftMirrorFbo, mW, mH, isLeft = true)
                renderMirrorPass(state, rightMirrorFbo, mW, mH, isLeft = false)
            }
        }

        // Restore main framebuffer & viewport
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0)
        GLES20.glViewport(0, 0, viewWidth, viewHeight)
        GLES20.glFrontFace(GLES20.GL_CCW)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthMask(true)
        GLES20.glEnable(GLES20.GL_CULL_FACE)

        GLES20.glClearColor(skyR, skyG, skyB, 1.0f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT or GLES20.GL_STENCIL_BUFFER_BIT)

        setupCamera(state)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        // Cars LP Open World Sky Dome & Drifting Clouds (rendered without fog or depth write)
        bindWorldShaderUniforms(state, tier, drawDist)
        GLES20.glUniform1f(uFogDensityHandle, 0.0f)
        GLES20.glDepthMask(false)
        setModelTransform(modelMatrix, camEyeX, camEyeY - 14f, camEyeZ, 0f)
        drawMesh(skyDomeMesh)
        // Route clouds through the dedicated neutral cloud shader branch so blue sky never bleeds onto them
        GLES20.glUniform1f(uFogDensityHandle, -1.0f)
        val cloudDriftRad = ((animFrames * 0.00035f) % (2f * PI.toFloat()))
        setModelTransform(modelMatrix, camEyeX, camEyeY - 8f - clouds * 4f, camEyeZ, cloudDriftRad)
        drawMesh(cloudsMesh)
        if (clouds > 0.28f) {
            val stormFrac = ((clouds - 0.28f) / 0.72f).coerceIn(0f, 1f)
            val stormY = camEyeY + (1f - stormFrac) * 44f - 8f
            setModelTransform(modelMatrix, camEyeX, stormY, camEyeZ, cloudDriftRad * 1.45f)
            drawMesh(stormCloudsMesh)
        }
        GLES20.glDepthMask(true)

        drawCelestialDisc(tod, clouds, rain)

        bindWorldShaderUniforms(state, tier, drawDist)

        // 1. Continuous biome ground plane
        setModelTransform(modelMatrix, state.worldX, state.worldY - 3.6f, state.worldZ, 0f)
        drawMesh(groundPlaneMesh)

        // 2. Streamed road & terrain chunks
        for ((_, mesh) in streamChunks) {
            Matrix.setIdentityM(modelMatrix, 0)
            drawMesh(mesh)
        }

        // 3. Streamed Mexican props (curve-safe angular culling + automatic RAM-pressure tightening)
        val effPropDist = effectiveDrawDist
        val baseLimitSq = effPropDist * effPropDist
        val smallLimit = effPropDist * when {
            ramPressureLevel >= 2 -> 0.42f
            ramPressureLevel == 1 -> 0.58f
            isWalkMode -> 0.62f
            tier <= 1 -> 0.80f
            else -> 0.96f
        }
        val smallLimitSq = smallLimit * smallLimit
        val mtnLimit = effPropDist + if (ramPressureLevel >= 2) 130f else 260f
        val mtnLimitSq = mtnLimit * mtnLimit
        val landmarkLimit = effPropDist + 180f
        val landmarkLimitSq = landmarkLimit * landmarkLimit
        val cityLimit = effPropDist + if (ramPressureLevel >= 1) 70f else 130f
        val cityLimitSq = cityLimit * cityLimit
        val behindDistSq = if (ramPressureLevel >= 1) 1444f else 2601f
        val behindDotRatio = if (ramPressureLevel >= 1) 0.10f else 0.18f
        val camFwdX = -viewMatrix[2]
        val camFwdZ = -viewMatrix[10]
        val fwdLenSq = (camFwdX * camFwdX + camFwdZ * camFwdZ).coerceAtLeast(0.001f)
        val invFwdLen = 1f / kotlin.math.sqrt(fwdLenSq)
        val cfX = camFwdX * invFwdLen
        val cfZ = camFwdZ * invFwdLen
        for (i in cachedProps.indices) {
            val prop = cachedProps[i]
            val dx = prop.x - camEyeX
            val dz = prop.z - camEyeZ
            val distSq = dx * dx + dz * dz
            val isLarge = prop.kind == PropKind.MOUNTAIN_PEAK ||
                prop.kind == PropKind.COMPANY_WAREHOUSE ||
                prop.kind == PropKind.GAS_STATION ||
                prop.kind == PropKind.CITY_BUILDING ||
                prop.kind == PropKind.PUEBLO_CHURCH
            if (!isLarge && distSq > behindDistSq) {
                val dot = dx * cfX + dz * cfZ
                // Strictly cull objects behind the camera (tighter when RAM is constrained)
                if (dot < 0f && dot * dot > distSq * behindDotRatio) continue
            } else if (isLarge && ramPressureLevel >= 2 && distSq > 4900f) {
                val dot = dx * cfX + dz * cfZ
                if (dot < 0f && dot * dot > distSq * 0.35f) continue
            }
            val limitSq = when (prop.kind) {
                PropKind.MOUNTAIN_PEAK -> mtnLimitSq
                PropKind.COMPANY_WAREHOUSE, PropKind.GAS_STATION -> landmarkLimitSq
                PropKind.CITY_BUILDING, PropKind.PUEBLO_CHURCH -> cityLimitSq
                PropKind.CACTUS_NOPAL, PropKind.BUSH_SHRUB, PropKind.GRASS_CLUMP, PropKind.STREET_LAMP -> smallLimitSq
                else -> baseLimitSq
            }
            if (distSq <= limitSq) {
                val mesh = propMeshes[prop.kind] ?: continue
                setModelTransform(modelMatrix, prop.x, prop.y, prop.z, prop.yawRad, scale = prop.scale)
                drawMesh(mesh)
            }
        }

        // 3b. Animated shimmering water rivers & lagoons (dual-wave normal + Fresnel sky reflection!)
        drawWaterBodies(state, drawDist)

        // 3b2. Flush road imperfections (potholes, spilled sand, asphalt patches, oil streaks)
        drawRoadImperfections(truckS, drawDist)

        // 3b3. Emergency accident scenes (crashed car, patrol car, ambulance, tow truck, cones, strobes)
        drawAccidentScenesAndCheckpoints(state, truckS, drawDist)

        // 3b3b. Animated CAPUFE toll plaza barrier arms
        drawTollBarrierArms(state, truckS, drawDist)

        // 3b4. Functional readable Canvas-textured highway signs
        drawFunctionalRoadSigns(state, truckS, drawDist)

        // 3c. Glowing company loading/unloading bay ground marker
        if (state.hasCompanyBay) {
            drawCompanyBayMarker(state)
        }

        // 3c2. Living Mexican factory yards: parked trailers, parked tractors, animated dock door, forklift loading/unloading & spaced AI yard trucks!
        drawFactoryYardActivity(state, truckS, drawDist)

        // 3d. Lightweight sun-projected soft shadows under player rig, nearby traffic, parked rigs & trees/buildings
        drawContactShadows(state, truckS, rain, drawDist)

        // 4. Traffic AI with exact velocity heading, suspension bounce, lights & articulated swaying trailers
        drawTrafficVehicles(state, drawDist, truckS)

        // 5. Player tractor / 3D Cabin + Rotating Steering Wheel + Functional Driver Hands + Gear Shifter + Door + Mirrors
        val tractorY = state.worldY + state.engineVibY
        val tractorPitch = state.pitchRad + state.engineVibPitchRad
        val tractorRoll = state.rollRad + state.engineVibRollRad
        if (!isCabView) {
            GLES20.glDisable(GLES20.GL_CULL_FACE)
            GLES20.glUniform1f(uIsCabInteriorHandle, 0.0f)
            GLES20.glUniform1f(uCabDomeLightHandle, 0.0f)
            setModelTransform(
                modelMatrix,
                state.worldX, tractorY, state.worldZ,
                state.truckHeadingRad,
                tractorPitch,
                tractorRoll
            )
            drawMesh(tractorMesh)
            System.arraycopy(modelMatrix, 0, cabParentMatrix, 0, 16)
            // 3D Diesel Engine Bay (visible whenever hood tilts open)
            drawMesh(dieselEngineBayMesh)
            // Articulated hinged hood / Euro grille panel
            if (isEuroCoe) {
                val euroGrilleZ = if (truckSpec.hoodStyle == HoodStyle.EURO_COE_DAFO) 2.30f else 2.14f
                Matrix.translateM(childMatrixScratch, 0, cabParentMatrix, 0, 0f, 2.02f, euroGrilleZ)
                Matrix.rotateM(childMatrixScratch, 0, -state.hoodOpenAngleDeg, 1f, 0f, 0f)
            } else {
                Matrix.translateM(childMatrixScratch, 0, cabParentMatrix, 0, 0f, 1.08f, 2.94f)
                Matrix.rotateM(childMatrixScratch, 0, state.hoodOpenAngleDeg, 1f, 0f, 0f)
            }
            System.arraycopy(childMatrixScratch, 0, modelMatrix, 0, 16)
            drawMesh(truckHoodMesh)
            // Animated spinning & steering tractor wheels
            drawTractorWheels(cabParentMatrix, state)
            // Live front headlights, fog lights, blinkers & roof amber beacons
            drawTractorLights(cabParentMatrix, state)
            // Real exterior side mirrors mounted strictly OUTSIDE cab doors/hood
            GLES20.glUniform1f(uIsCabInteriorHandle, 0.0f)
            GLES20.glUniform1f(uCabDomeLightHandle, 0.0f)
            System.arraycopy(cabParentMatrix, 0, modelMatrix, 0, 16)
            drawMesh(exteriorMirrorsMesh)

            // FPS BOOST: in walk mode outside the truck with the door closed, skip expensive cab interior, pedals, shifter & dynamic dash bitmap redraw!
            val showOutsideCabDetails = !isWalkMode || state.doorOpenAngleDeg >= 2f
            if (showOutsideCabDetails) {
                GLES20.glUniform1f(uIsCabInteriorHandle, 1.0f)
                GLES20.glUniform1f(uCabDomeLightHandle, if (state.cabDomeLightOn) 1.0f else 0.0f)
                System.arraycopy(cabParentMatrix, 0, modelMatrix, 0, 16)
                drawMesh(cabInteriorMesh)

                val extWheelRotDeg = state.steeringAngleNorm * 380f
                Matrix.translateM(childMatrixScratch, 0, cabParentMatrix, 0, 0.48f, 2.09f, 0.64f)
                Matrix.rotateM(childMatrixScratch, 0, 58f, 1f, 0f, 0f)
                Matrix.rotateM(childMatrixScratch, 0, extWheelRotDeg, 0f, 0f, 1f)
                System.arraycopy(childMatrixScratch, 0, modelMatrix, 0, 16)
                drawMesh(steeringWheelMesh)

                if (!isWalkMode) {
                    System.arraycopy(cabParentMatrix, 0, modelMatrix, 0, 16)
                    drawMesh(driverBodyMesh)
                    drawMesh(driverHeadMesh)
                    drawCabDriverHands(cabParentMatrix, state, extWheelRotDeg)
                }
                drawCabPedals(cabParentMatrix, state)

                Matrix.translateM(childMatrixScratch, 0, cabParentMatrix, 0, 0.04f, 1.56f, 0.45f)
                Matrix.rotateM(childMatrixScratch, 0, state.shifterPitchDeg, 1f, 0f, 0f)
                Matrix.rotateM(childMatrixScratch, 0, state.shifterRollDeg, 0f, 0f, 1f)
                System.arraycopy(childMatrixScratch, 0, modelMatrix, 0, 16)
                drawMesh(gearShifterMesh)

                updateModernDashTextureIfNeeded(state)
                if (dashTexId != 0) {
                    drawCabDashScreen(cabParentMatrix, 0.48f, 2.20f, 0.862f, 0.48f, 0.20f, dashTexId)
                }
                drawAnalogDashNeedles(cabParentMatrix, state)

                GLES20.glUniform1f(uIsCabInteriorHandle, 0.0f)
                GLES20.glUniform1f(uCabDomeLightHandle, 0.0f)
            }

            // Driver Door (always rendered — flush on Euro COE side wall at ±1.19 or US cab at ±1.12!)
            val doorX = if (isEuroCoe) 1.19f else 1.12f
            Matrix.translateM(childMatrixScratch, 0, cabParentMatrix, 0, doorX, 1.42f, 1.08f)
            Matrix.rotateM(childMatrixScratch, 0, -state.doorOpenAngleDeg, 0f, 1f, 0f)
            System.arraycopy(childMatrixScratch, 0, modelMatrix, 0, 16)
            drawMesh(cabDoorMesh)
            if (state.doorOpenAngleDeg > 0.5f && (
                    state.walkPhase == WalkPhase.OPENING_DOOR_ENTER ||
                    state.walkPhase == WalkPhase.OPENING_DOOR_EXIT ||
                    state.walkPhase == WalkPhase.CLOSING_DOOR_ENTER
                )
            ) {
                val isInsideClose = state.walkPhase == WalkPhase.CLOSING_DOOR_ENTER
                val handX = if (isInsideClose) -0.06f else 0.14f
                val handY = 0.62f
                val handZ = -0.78f
                Matrix.translateM(tempMat, 0, childMatrixScratch, 0, handX, handY, handZ)
                Matrix.rotateM(tempMat, 0, if (isInsideClose) -12f else 8f, 1f, 0f, 0f)
                Matrix.rotateM(tempMat, 0, if (isInsideClose) -32f else 18f, 0f, 1f, 0f)
                System.arraycopy(tempMat, 0, modelMatrix, 0, 16)
                drawMesh(driverArmMesh)
            }
            GLES20.glEnable(GLES20.GL_CULL_FACE)
            windshieldScreenQuad = null
            wiperPivotsScreen = null
        } else {
            GLES20.glDisable(GLES20.GL_CULL_FACE)
            // Eliminate outdoor sun specular blowout inside the cab & apply warm optional dome light
            GLES20.glUniform1f(uIsCabInteriorHandle, 1.0f)
            GLES20.glUniform1f(uCabDomeLightHandle, if (state.cabDomeLightOn) 1.0f else 0.0f)
            setModelTransform(
                modelMatrix,
                state.worldX, tractorY, state.worldZ,
                state.truckHeadingRad,
                tractorPitch,
                tractorRoll
            )
            drawMesh(cabInteriorMesh)

            System.arraycopy(modelMatrix, 0, cabParentMatrix, 0, 16)

            // Visible real articulated hood & diesel engine bay from the driver's seat too!
            GLES20.glUniform1f(uIsCabInteriorHandle, 0.0f)
            GLES20.glUniform1f(uCabDomeLightHandle, 0.0f)
            drawMesh(dieselEngineBayMesh)
            if (isEuroCoe) {
                val euroGrilleZ = if (truckSpec.hoodStyle == HoodStyle.EURO_COE_DAFO) 2.30f else 2.14f
                Matrix.translateM(childMatrixScratch, 0, cabParentMatrix, 0, 0f, 2.02f, euroGrilleZ)
                Matrix.rotateM(childMatrixScratch, 0, -state.hoodOpenAngleDeg, 1f, 0f, 0f)
            } else {
                Matrix.translateM(childMatrixScratch, 0, cabParentMatrix, 0, 0f, 1.08f, 2.94f)
                Matrix.rotateM(childMatrixScratch, 0, state.hoodOpenAngleDeg, 1f, 0f, 0f)
            }
            System.arraycopy(childMatrixScratch, 0, modelMatrix, 0, 16)
            drawMesh(truckHoodMesh)
            GLES20.glUniform1f(uIsCabInteriorHandle, 1.0f)
            GLES20.glUniform1f(uCabDomeLightHandle, if (state.cabDomeLightOn) 1.0f else 0.0f)

            // Animated Left Driver Door (pivots outward from A-pillar hinge matching exterior)
            val doorXIn = if (isEuroCoe) 1.19f else 1.12f
            Matrix.translateM(childMatrixScratch, 0, cabParentMatrix, 0, doorXIn, 1.42f, 1.08f)
            Matrix.rotateM(childMatrixScratch, 0, -state.doorOpenAngleDeg, 0f, 1f, 0f)
            System.arraycopy(childMatrixScratch, 0, modelMatrix, 0, 16)
            drawMesh(cabDoorMesh)

            // Enlarged sculpted 3D Steering Wheel tilted forward (+58 deg) & clear of seated driver body
            val wheelRotDeg = state.steeringAngleNorm * 380f
            Matrix.translateM(childMatrixScratch, 0, cabParentMatrix, 0, 0.48f, 2.09f, 0.64f)
            Matrix.rotateM(childMatrixScratch, 0, 58f, 1f, 0f, 0f)
            Matrix.rotateM(childMatrixScratch, 0, wheelRotDeg, 0f, 0f, 1f)
            System.arraycopy(childMatrixScratch, 0, modelMatrix, 0, 16)
            drawMesh(steeringWheelMesh)

            // 3D seated driver body (hide head only in first-person CAB_DRIVER so camera view is unobstructed)
            System.arraycopy(cabParentMatrix, 0, modelMatrix, 0, 16)
            drawMesh(driverBodyMesh)
            if (cameraMode == CameraMode.CAB_SLEEPER) {
                drawMesh(driverHeadMesh)
            }

            // Functional 3D driver hands & forearms gripping the enlarged wheel & shifting gears!
            drawCabDriverHands(cabParentMatrix, state, wheelRotDeg)

            // Live pivoting 3D clutch, brake & throttle pedals in the footwell
            drawCabPedals(cabParentMatrix, state)

            // Live multi-gauge Digital Cockpit Screen + flanking analog 3D gauge needles
            updateModernDashTextureIfNeeded(state)
            if (dashTexId != 0) {
                drawCabDashScreen(cabParentMatrix, 0.48f, 2.20f, 0.862f, 0.48f, 0.20f, dashTexId)
            }
            drawAnalogDashNeedles(cabParentMatrix, state)

            // Non-clipping Animated 3D H-Pattern Gear Shifter between seats (z = 0.45)
            Matrix.translateM(childMatrixScratch, 0, cabParentMatrix, 0, 0.04f, 1.56f, 0.45f)
            Matrix.rotateM(childMatrixScratch, 0, state.shifterPitchDeg, 1f, 0f, 0f)
            Matrix.rotateM(childMatrixScratch, 0, state.shifterRollDeg, 0f, 0f, 1f)
            System.arraycopy(childMatrixScratch, 0, modelMatrix, 0, 16)
            drawMesh(gearShifterMesh)

            // Windshield wipers parked nearly horizontal at the very bottom cowl edge (-84° OFF -> +24° sweep!)
            val wiperDeg = -84f + (state.wiperAngleNorm + 1f) * 54f
            Matrix.translateM(childMatrixScratch, 0, cabParentMatrix, 0, -0.46f, 2.13f, 1.20f)
            Matrix.rotateM(childMatrixScratch, 0, wiperDeg, 0f, 0f, 1f)
            System.arraycopy(childMatrixScratch, 0, modelMatrix, 0, 16)
            drawMesh(wiperMesh)

            Matrix.translateM(childMatrixScratch, 0, cabParentMatrix, 0, 0.36f, 2.13f, 1.20f)
            Matrix.rotateM(childMatrixScratch, 0, wiperDeg, 0f, 0f, 1f)
            System.arraycopy(childMatrixScratch, 0, modelMatrix, 0, 16)
            drawMesh(wiperMesh)

            // Real Exterior Side Mirrors mounted strictly OUTSIDE cab doors/windows
            GLES20.glUniform1f(uIsCabInteriorHandle, 0.0f)
            GLES20.glUniform1f(uCabDomeLightHandle, 0.0f)
            System.arraycopy(cabParentMatrix, 0, modelMatrix, 0, 16)
            drawMesh(exteriorMirrorsMesh)
            GLES20.glUniform1f(uIsCabInteriorHandle, 1.0f)
            GLES20.glUniform1f(uCabDomeLightHandle, if (state.cabDomeLightOn) 1.0f else 0.0f)

            // Live FBO Mirror Glass strictly OUTSIDE cab doors aligned on exterior mirror housings!
            if (gfx.mirrorsEnabled && leftMirrorTex != 0) {
                if (isEuroCoe) {
                    val armZ = (if (truckSpec.hoodStyle == HoodStyle.EURO_COE_DAFO) 2.26f else 2.10f) - 0.14f
                    if (truckSpec.hoodStyle == HoodStyle.EURO_COE_ACTROS) {
                        drawCabMirrorAssembly(cabParentMatrix, 1.50f, 2.72f, armZ - 0.08f, yawDeg = 20f, 0.10f, 0.16f, leftMirrorTex)
                        drawCabMirrorAssembly(cabParentMatrix, -1.50f, 2.72f, armZ - 0.08f, yawDeg = -22f, 0.10f, 0.16f, rightMirrorTex)
                    } else {
                        drawCabMirrorAssembly(cabParentMatrix, 1.45f, 2.45f, armZ - 0.11f, yawDeg = 22f, 0.19f, 0.48f, leftMirrorTex)
                        drawCabMirrorAssembly(cabParentMatrix, -1.45f, 2.45f, armZ - 0.11f, yawDeg = -24f, 0.19f, 0.48f, rightMirrorTex)
                        drawCabMirrorAssembly(cabParentMatrix, 1.45f, 2.02f, armZ - 0.09f, yawDeg = 22f, 0.16f, 0.15f, leftMirrorTex)
                        drawCabMirrorAssembly(cabParentMatrix, -1.45f, 2.02f, armZ - 0.09f, yawDeg = -24f, 0.16f, 0.15f, rightMirrorTex)
                    }
                } else {
                    drawCabMirrorAssembly(cabParentMatrix, 1.42f, 2.38f, 0.985f, yawDeg = 20f, 0.20f, 0.46f, leftMirrorTex)
                    drawCabMirrorAssembly(cabParentMatrix, -1.42f, 2.38f, 0.985f, yawDeg = -22f, 0.20f, 0.46f, rightMirrorTex)
                    drawCabMirrorAssembly(cabParentMatrix, 1.42f, 1.96f, 0.985f, yawDeg = 20f, 0.16f, 0.16f, leftMirrorTex)
                    drawCabMirrorAssembly(cabParentMatrix, -1.42f, 1.96f, 0.985f, yawDeg = -22f, 0.16f, 0.16f, rightMirrorTex)
                    if (truckSpec.hoodStyle != HoodStyle.AERO_T680_46) {
                        drawCabMirrorAssembly(cabParentMatrix, -1.06f, 1.90f, 2.105f, yawDeg = -28f, 0.19f, 0.19f, rightMirrorTex)
                    }
                }
            }

            if (cameraMode == CameraMode.CAB_DRIVER) {
                updateWindshieldScreenProjection(cabParentMatrix)
            } else {
                windshieldScreenQuad = null
                wiperPivotsScreen = null
            }

            GLES20.glEnable(GLES20.GL_CULL_FACE)
            GLES20.glUniform1f(uIsCabInteriorHandle, 0.0f)
            GLES20.glUniform1f(uCabDomeLightHandle, 0.0f)
        }

        // Articulated 3D Trailer: either coupled at fifth wheel OR parked in its company bay!
        val trX: Float
        val trY: Float
        val trZ: Float
        val trHeading: Float
        val trPitch: Float
        val trRoll: Float
        if (state.trailerAttached) {
            trX = state.worldX - sin(state.truckHeadingRad) * HighPolyGeom.HITCH_OFFSET_M * cos(state.pitchRad)
            trY = state.worldY + HighPolyGeom.HITCH_OFFSET_M * sin(state.pitchRad)
            trZ = state.worldZ - cos(state.truckHeadingRad) * HighPolyGeom.HITCH_OFFSET_M * cos(state.pitchRad)
            trHeading = state.trailerHeadingRad
            trPitch = state.trailerPitchRad
            trRoll = state.trailerRollRad
        } else {
            trX = state.trailerWorldX
            trY = state.trailerWorldY
            trZ = state.trailerWorldZ
            trHeading = state.trailerHeadingRad
            trPitch = state.trailerPitchRad
            trRoll = 0f
        }
        setModelTransform(modelMatrix, trX, trY, trZ, trHeading, trPitch, trRoll)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        drawMesh(trailerMesh)
        System.arraycopy(modelMatrix, 0, cabParentMatrix, 0, 16)
        // Articulated landing gear legs raise smoothly from y=0 (on asphalt) to y=+0.44m (stowed)
        val gearRaiseY = (1f - state.landingGearDeployFrac.coerceIn(0f, 1f)) * 0.44f
        Matrix.translateM(childMatrixScratch, 0, cabParentMatrix, 0, 0f, gearRaiseY, 0f)
        System.arraycopy(childMatrixScratch, 0, modelMatrix, 0, 16)
        drawMesh(landingGearMesh)
        drawTrailerWheels(cabParentMatrix, state)
        if (state.hosesConnected) {
            drawTrailerLights(cabParentMatrix, state)
        }
        GLES20.glEnable(GLES20.GL_CULL_FACE)

        // Draw coiled Red (Emergency), Blue (Service) & Green (Electrical) hoses when coupled
        if (state.hosesConnected) {
            drawCouplingAirHoses(state, trX, trY, trZ, trHeading)
        }

        // 5b. Dynamic exhaust stack smoke puffs (white/pale gray idle -> thick black soot under throttle/climb!)
        if (exhaustSmokeEnabled && !isCabView) {
            drawExhaustSmoke()
        }
        // 5c. Soft 360-degree additive glow halos for active headlights, fog lights, taillights, blinkers & beacons
        if (!isCabView) {
            drawActiveLightHalos(state, trX, trY, trZ, trHeading, trPitch, trRoll)
        }

        // Manual Diesel Refueling 3D Catenary Hose & Nozzle
        if (state.walkPhase == WalkPhase.WALKING_INSPECT &&
            state.fuelHoseState != FuelHoseState.HOLSTERED &&
            state.hasPumpAnchor
        ) {
            drawFuelHoseAndNozzle(state)
        }

        // 6. Dynamic Rain streaks
        if (rain > 0.08f) {
            drawRain(state, rain, gfx.quality.rainParticles)
        }

        frameCount++
        val now = System.nanoTime()
        if (now - lastFpsTime >= 500_000_000L) {
            val fps = ((frameCount * 1_000_000_000.0) / (now - lastFpsTime)).toInt()
            onFpsMeasured(fps)
            frameCount = 0
            lastFpsTime = now
        }
    }

    private fun renderMirrorPass(
        state: TruckSimulationState,
        fboId: Int,
        w: Int,
        h: Int,
        isLeft: Boolean
    ) {
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, fboId)
        GLES20.glViewport(0, 0, w, h)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthMask(true)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glClearColor(skyR, skyG, skyB, 1.0f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        val aspect = w.toFloat() / h.toFloat()
        // Slightly wider FOV & longer far plane so the entire trailer flank, rear tandems, tail & approaching traffic read clearly
        Matrix.perspectiveM(mirrorProjMatrix, 0, 64f, aspect, 0.25f, 195f)
        Matrix.scaleM(mirrorProjMatrix, 0, -1f, 1f, 1f)
        GLES20.glFrontFace(GLES20.GL_CW)

        val sinH = sin(state.truckHeadingRad)
        val cosH = cos(state.truckHeadingRad)
        val leftX = cosH
        val leftZ = -sinH
        val sideSign = if (isLeft) 1.68f else -1.68f

        val eyeX = state.worldX + leftX * sideSign + sinH * 1.06f
        val eyeY = state.worldY + 2.48f
        val eyeZ = state.worldZ + leftZ * sideSign + cosH * 1.06f
        // Aim nearly straight back along the trailer body (tiny outward cant) so the rear flank & tail stay framed!
        val aimBackAngle = state.truckHeadingRad + PI.toFloat() + (if (isLeft) 0.022f else -0.022f)
        val targetX = eyeX + sin(aimBackAngle) * 22f
        val targetY = eyeY - 0.56f
        val targetZ = eyeZ + cos(aimBackAngle) * 22f
        Matrix.setLookAtM(mirrorViewMatrix, 0, eyeX, eyeY, eyeZ, targetX, targetY, targetZ, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, mirrorProjMatrix, 0, mirrorViewMatrix, 0)

        bindWorldShaderUniforms(state, tier = 0, drawDist = 160f)

        setModelTransform(modelMatrix, state.worldX, state.worldY - 3.6f, state.worldZ, 0f)
        drawMesh(groundPlaneMesh)

        for ((_, mesh) in streamChunks) {
            Matrix.setIdentityM(modelMatrix, 0)
            drawMesh(mesh)
        }

        // Draw roadside houses/trees in mirrors (cull tiny ground foliage for speed)
        val mirrorPropDistSq = 105f * 105f
        for (i in cachedProps.indices) {
            val prop = cachedProps[i]
            if (prop.kind == PropKind.MOUNTAIN_PEAK || prop.kind == PropKind.CACTUS_NOPAL || prop.kind == PropKind.GRASS_CLUMP) continue
            val dx = prop.x - state.worldX
            val dz = prop.z - state.worldZ
            if (dx * dx + dz * dz <= mirrorPropDistSq) {
                val mesh = propMeshes[prop.kind] ?: continue
                setModelTransform(modelMatrix, prop.x, prop.y, prop.z, prop.yawRad, scale = prop.scale)
                drawMesh(mesh)
            }
        }

        // Draw own trailer flank, rear tandems & rear doors clearly on inner mirror edge (attached or parked)
        val mTrX = if (state.trailerAttached) state.worldX - sinH * HighPolyGeom.HITCH_OFFSET_M * cos(state.pitchRad) else state.trailerWorldX
        val mTrY = if (state.trailerAttached) state.worldY + HighPolyGeom.HITCH_OFFSET_M * sin(state.pitchRad) else state.trailerWorldY
        val mTrZ = if (state.trailerAttached) state.worldZ - cosH * HighPolyGeom.HITCH_OFFSET_M * cos(state.pitchRad) else state.trailerWorldZ
        setModelTransform(modelMatrix, mTrX, mTrY, mTrZ, state.trailerHeadingRad, state.trailerPitchRad, if (state.trailerAttached) state.trailerRollRad else 0f)
        drawMesh(trailerMesh)
        System.arraycopy(modelMatrix, 0, cabParentMatrix, 0, 16)
        drawTrailerWheels(cabParentMatrix, state)

        // Draw nearby AI vehicles & articulated semi-trailers with true heading, pitch & roll
        val traffic = roadWorld.traffic
        for (i in traffic.indices) {
            val car = traffic[i]
            if (car.yardState != 0 || abs(car.s - state.distanceMeters) <= 135f) {
                val cx: Float
                val cy: Float
                val cz: Float
                if (car.yardState != 0) {
                    cx = car.yardX; cy = car.yardY; cz = car.yardZ
                } else {
                    roadWorld.sampleInto(car.s, carSampleScratch)
                    val rx = -cos(carSampleScratch.headingRad)
                    val rz = sin(carSampleScratch.headingRad)
                    cx = carSampleScratch.x + rx * car.laneOffset
                    cy = carSampleScratch.y + 0.04f
                    cz = carSampleScratch.z + rz * car.laneOffset
                }
                val mesh = trafficMeshes[car.type]?.getOrNull(car.colorIndex) ?: continue
                setModelTransform(modelMatrix, cx, cy, cz, car.headingRad, car.pitchRad, car.rollRad)
                drawMesh(mesh)
                if (car.type == TrafficVehicleType.TRAILER_TRUCK) {
                    val trMesh = trafficTrailerMeshes.getOrNull(car.colorIndex)
                    if (trMesh != null) {
                        val hitchX = cx - sin(car.headingRad) * 0.35f
                        val hitchZ = cz - cos(car.headingRad) * 0.35f
                        val hitchY = cy + car.trailerBounceY
                        setModelTransform(
                            modelMatrix,
                            hitchX, hitchY, hitchZ,
                            car.headingRad + car.trailerYawOffsetRad,
                            car.trailerPitchRad,
                            car.trailerRollOffsetRad
                        )
                        drawMesh(trMesh)
                    }
                }
            }
        }
    }

    private fun drawCabMirrorAssembly(
        baseCabMatrix: FloatArray,
        localX: Float,
        localY: Float,
        localZ: Float,
        yawDeg: Float,
        width: Float,
        height: Float,
        texId: Int
    ) {
        val buf = mirrorQuadBuf ?: return
        Matrix.translateM(childMatrixScratch, 0, baseCabMatrix, 0, localX, localY, localZ)
        Matrix.rotateM(childMatrixScratch, 0, yawDeg, 0f, 1f, 0f)
        Matrix.scaleM(childMatrixScratch, 0, width, height, 1f)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, childMatrixScratch, 0)

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        GLES20.glDisableVertexAttribArray(aPosHandle)
        GLES20.glDisableVertexAttribArray(aNormalHandle)
        GLES20.glDisableVertexAttribArray(aColorHandle)

        GLES20.glUseProgram(mirrorProgram)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
        GLES20.glUniform1i(uMirrorTexHandle, 0)
        GLES20.glUniformMatrix4fv(uMirrorMvpHandle, 1, false, mvpMatrix, 0)

        buf.position(0)
        GLES20.glEnableVertexAttribArray(aMirrorPosHandle)
        GLES20.glVertexAttribPointer(aMirrorPosHandle, 3, GLES20.GL_FLOAT, false, 20, buf)

        buf.position(3)
        GLES20.glEnableVertexAttribArray(aMirrorUvHandle)
        GLES20.glVertexAttribPointer(aMirrorUvHandle, 2, GLES20.GL_FLOAT, false, 20, buf)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 6)

        GLES20.glDisableVertexAttribArray(aMirrorPosHandle)
        GLES20.glDisableVertexAttribArray(aMirrorUvHandle)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
        GLES20.glUseProgram(program)
    }

    private fun drawAnalogDashNeedles(cabBase: FloatArray, state: TruckSimulationState) {
        // Left round 3D dial (0.80, 2.20, 0.858): Live RPM Tachometer needle (-135° at 0 RPM .. +135° at 2200 RPM)
        val rpmFrac = if (state.engineRunning) (state.rpm / 2200f).coerceIn(0f, 1f) else 0f
        val rpmAngleDeg = 135f - rpmFrac * 270f
        Matrix.translateM(childMatrixScratch, 0, cabBase, 0, 0.80f, 2.20f, 0.858f)
        Matrix.rotateM(childMatrixScratch, 0, rpmAngleDeg, 0f, 0f, 1f)
        Matrix.scaleM(childMatrixScratch, 0, 0.92f, 0.92f, 1f)
        System.arraycopy(childMatrixScratch, 0, modelMatrix, 0, 16)
        drawMesh(rpmNeedleMesh)

        // Right round 3D dial (0.16, 2.20, 0.858): Live Turbo Boost / Air Pressure needle
        val boostFrac = if (state.engineRunning) (state.turboBoostPsi / 32f).coerceIn(0f, 1f) else 0f
        val boostAngleDeg = 135f - boostFrac * 270f
        Matrix.translateM(childMatrixScratch, 0, cabBase, 0, 0.16f, 2.20f, 0.858f)
        Matrix.rotateM(childMatrixScratch, 0, boostAngleDeg, 0f, 0f, 1f)
        Matrix.scaleM(childMatrixScratch, 0, 0.92f, 0.92f, 1f)
        System.arraycopy(childMatrixScratch, 0, modelMatrix, 0, 16)
        drawMesh(speedNeedleMesh)
    }

    private fun initModernDashTexture() {
        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        dashTexId = ids[0]
        if (dashTexId == 0) return

        dashBitmap ?: Bitmap.createBitmap(512, 256, Bitmap.Config.ARGB_8888).also {
            dashBitmap = it
            dashCanvas = Canvas(it)
            dashSpeedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textAlign = Paint.Align.CENTER
                textSize = 86f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            dashUnitPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textAlign = Paint.Align.CENTER
                textSize = 20f
                letterSpacing = 0.08f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            dashBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 4f
                color = AndroidColor.rgb(46, 78, 108)
            }
            dashBarBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = AndroidColor.rgb(22, 32, 46)
            }
            dashFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
            }
        }
        lastDashKey = Int.MIN_VALUE
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, dashTexId)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
        updateModernDashTextureIfNeeded(TruckSimulationState())
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
    }

    private fun updateModernDashTextureIfNeeded(state: TruckSimulationState) {
        val texId = dashTexId
        val bmp = dashBitmap ?: return
        val canvas = dashCanvas ?: return
        val sPaint = dashSpeedPaint ?: return
        val uPaint = dashUnitPaint ?: return
        val bPaint = dashBorderPaint ?: return
        val bgPaint = dashBarBgPaint ?: return
        val fPaint = dashFillPaint ?: return
        if (texId == 0) return

        val spd = state.speedKmh.toInt().coerceIn(0, 199)
        val rpmBucket = (state.rpm / 45f).toInt().coerceIn(0, 50)
        val fuelInt = state.fuelPercent.toInt().coerceIn(0, 100)
        val airInt = state.primaryAirPsi.toInt().coerceIn(0, 150)
        val turboInt = state.turboBoostPsi.toInt().coerceIn(0, 40)
        val tempInt = state.engineTempC.toInt().coerceIn(0, 130)
        val leftBlinkOn = state.blinkerLit && (state.blinkerState == BlinkerState.LEFT || state.blinkerState == BlinkerState.HAZARDS)
        val rightBlinkOn = state.blinkerLit && (state.blinkerState == BlinkerState.RIGHT || state.blinkerState == BlinkerState.HAZARDS)
        val flags = (if (state.engineRunning) 1 else 0) or
            (if (state.cruiseControlEnabled) 2 else 0) or
            (if (state.parkingBrakeEngaged) 4 else 0) or
            (if (leftBlinkOn) 8 else 0) or
            (if (rightBlinkOn) 16 else 0) or
            (state.headlightMode.ordinal shl 5)
        val key = spd xor (rpmBucket shl 8) xor ((state.gear + 2) shl 14) xor (fuelInt shl 19) xor
            ((airInt / 3) shl 25) xor (flags * 1315423911)
        if (key == lastDashKey || (lastDashUpdateFrame >= 0L && animFrames - lastDashUpdateFrame < 5L)) return
        val firstUpload = lastDashKey == Int.MIN_VALUE
        lastDashKey = key
        lastDashUpdateFrame = animFrames

        // Full multi-gauge OLED instrument cluster (RPM tach + Speed + Gear + Fuel + Air + Turbo + Temp + Lamps)
        canvas.drawColor(AndroidColor.rgb(7, 12, 20))
        bPaint.style = Paint.Style.STROKE
        bPaint.strokeWidth = 4f
        bPaint.color = AndroidColor.rgb(44, 74, 104)
        canvas.drawRoundRect(4f, 4f, 508f, 252f, 18f, 18f, bPaint)

        // Top warning & indicator strip
        uPaint.textAlign = Paint.Align.CENTER
        uPaint.textSize = 26f
        uPaint.color = if (leftBlinkOn) AndroidColor.rgb(52, 211, 153) else AndroidColor.rgb(34, 48, 62)
        canvas.drawText("◄", 38f, 36f, uPaint)
        uPaint.color = if (rightBlinkOn) AndroidColor.rgb(52, 211, 153) else AndroidColor.rgb(34, 48, 62)
        canvas.drawText("►", 474f, 36f, uPaint)

        uPaint.textSize = 18f
        if (state.parkingBrakeEngaged) {
            uPaint.color = AndroidColor.rgb(248, 113, 113)
            canvas.drawText("(P)", 102f, 34f, uPaint)
        }
        if (state.headlightMode != HeadlightMode.OFF) {
            uPaint.color = if (state.headlightMode == HeadlightMode.HIGH) AndroidColor.rgb(56, 189, 248) else AndroidColor.rgb(52, 211, 153)
            canvas.drawText(if (state.headlightMode == HeadlightMode.HIGH) "HI" else "LO", 156f, 34f, uPaint)
        }
        if (state.cruiseControlEnabled) {
            uPaint.color = AndroidColor.rgb(52, 211, 153)
            canvas.drawText("CC ${state.cruiseTargetSpeedKmh.toInt()}", 364f, 34f, uPaint)
        }
        if (state.primaryAirPsi < 70f && state.engineRunning) {
            uPaint.color = AndroidColor.rgb(239, 68, 68)
            canvas.drawText("AIR!", 256f, 34f, uPaint)
        }

        // Left: Live RPM Tachometer Arc + sweeping needle + numeric readout
        dashArcRect.set(28f, 56f, 168f, 196f)
        bPaint.strokeWidth = 10f
        bPaint.color = AndroidColor.rgb(26, 38, 54)
        canvas.drawArc(dashArcRect, 135f, 270f, false, bPaint)
        bPaint.color = AndroidColor.rgb(34, 197, 94) // Eco green band
        canvas.drawArc(dashArcRect, 135f + 115f, 75f, false, bPaint)
        bPaint.color = AndroidColor.rgb(239, 68, 68) // Redline
        canvas.drawArc(dashArcRect, 135f + 225f, 45f, false, bPaint)
        val rpmFrac = if (state.engineRunning) (state.rpm / 2200f).coerceIn(0f, 1f) else 0f
        val rRad = Math.toRadians((135f + rpmFrac * 270f).toDouble())
        bPaint.strokeWidth = 5f
        bPaint.color = AndroidColor.rgb(251, 146, 60)
        canvas.drawLine(98f, 126f, 98f + (cos(rRad) * 56f).toFloat(), 126f + (sin(rRad) * 56f).toFloat(), bPaint)
        uPaint.textSize = 18f
        uPaint.color = AndroidColor.rgb(226, 232, 240)
        canvas.drawText(if (state.engineRunning) "${state.rpm.toInt()}" else "0", 98f, 166f, uPaint)
        uPaint.textSize = 13f
        uPaint.color = AndroidColor.rgb(148, 163, 184)
        canvas.drawText("RPM", 98f, 186f, uPaint)

        // Center: Big digital Speedometer + Gear badge
        if (!state.engineRunning) {
            sPaint.color = AndroidColor.rgb(100, 116, 139)
            canvas.drawText("--", 256f, 136f, sPaint)
            uPaint.textSize = 20f
            uPaint.color = AndroidColor.rgb(239, 68, 68)
            canvas.drawText("OFF", 256f, 168f, uPaint)
        } else {
            sPaint.color = if (spd >= 110) AndroidColor.rgb(245, 158, 11) else AndroidColor.rgb(244, 248, 252)
            canvas.drawText(spd.toString(), 256f, 136f, sPaint)
            uPaint.textSize = 18f
            uPaint.color = AndroidColor.rgb(56, 189, 248)
            canvas.drawText("KM/H", 256f, 162f, uPaint)
            val gearStr = when {
                state.gear < 0 -> "R"
                state.gear == 0 -> "N"
                else -> "G${state.gear}"
            }
            fPaint.color = AndroidColor.rgb(20, 44, 68)
            canvas.drawRoundRect(220f, 174f, 292f, 212f, 8f, 8f, fPaint)
            uPaint.textSize = 22f
            uPaint.color = AndroidColor.rgb(250, 204, 21)
            canvas.drawText(gearStr, 256f, 201f, uPaint)
        }

        // Right: Live vertical bar gauges for Fuel, Air PSI, Turbo PSI & Engine Temp °C
        fun drawGaugeBar(x: Float, label: String, valueText: String, frac: Float, colorInt: Int) {
            val top = 62f; val bottom = 182f; val bw = 20f
            canvas.drawRoundRect(x, top, x + bw, bottom, 5f, 5f, bgPaint)
            val fillTop = bottom - (bottom - top) * frac.coerceIn(0f, 1f)
            fPaint.color = colorInt
            canvas.drawRoundRect(x, fillTop, x + bw, bottom, 5f, 5f, fPaint)
            uPaint.textSize = 13f
            uPaint.color = AndroidColor.rgb(226, 232, 240)
            canvas.drawText(valueText, x + bw * 0.5f, 202f, uPaint)
            uPaint.textSize = 12f
            uPaint.color = AndroidColor.rgb(148, 163, 184)
            canvas.drawText(label, x + bw * 0.5f, 220f, uPaint)
        }
        drawGaugeBar(344f, "DSL", "$fuelInt%", fuelInt / 100f, if (fuelInt < 18) AndroidColor.rgb(239, 68, 68) else AndroidColor.rgb(245, 158, 11))
        drawGaugeBar(382f, "AIR", "$airInt", airInt / 130f, if (airInt < 70) AndroidColor.rgb(239, 68, 68) else AndroidColor.rgb(56, 189, 248))
        drawGaugeBar(420f, "TRB", "$turboInt", turboInt / 32f, AndroidColor.rgb(52, 211, 153))
        drawGaugeBar(458f, "°C", "$tempInt", ((tempInt - 30f) / 85f), if (tempInt > 98) AndroidColor.rgb(239, 68, 68) else AndroidColor.rgb(251, 191, 36))

        // Bottom subtle odometer strip
        uPaint.textSize = 15f
        uPaint.color = AndroidColor.rgb(125, 168, 196)
        canvas.drawText(String.format("%.1f KM", state.odometerMeters / 1000f), 112f, 234f, uPaint)

        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
        if (firstUpload) {
            GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
        } else {
            GLUtils.texSubImage2D(GLES20.GL_TEXTURE_2D, 0, 0, 0, bmp)
        }
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
    }

    private fun drawCabDashScreen(
        baseCabMatrix: FloatArray,
        localX: Float,
        localY: Float,
        localZ: Float,
        width: Float,
        height: Float,
        texId: Int
    ) {
        val buf = dashQuadBuf ?: return
        Matrix.translateM(childMatrixScratch, 0, baseCabMatrix, 0, localX, localY, localZ)
        Matrix.scaleM(childMatrixScratch, 0, width, height, 1f)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, childMatrixScratch, 0)

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        GLES20.glDisableVertexAttribArray(aPosHandle)
        GLES20.glDisableVertexAttribArray(aNormalHandle)
        GLES20.glDisableVertexAttribArray(aColorHandle)

        GLES20.glUseProgram(mirrorProgram)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
        GLES20.glUniform1i(uMirrorTexHandle, 0)
        GLES20.glUniformMatrix4fv(uMirrorMvpHandle, 1, false, mvpMatrix, 0)

        buf.position(0)
        GLES20.glEnableVertexAttribArray(aMirrorPosHandle)
        GLES20.glVertexAttribPointer(aMirrorPosHandle, 3, GLES20.GL_FLOAT, false, 20, buf)

        buf.position(3)
        GLES20.glEnableVertexAttribArray(aMirrorUvHandle)
        GLES20.glVertexAttribPointer(aMirrorUvHandle, 2, GLES20.GL_FLOAT, false, 20, buf)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 6)

        GLES20.glDisableVertexAttribArray(aMirrorPosHandle)
        GLES20.glDisableVertexAttribArray(aMirrorUvHandle)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
        GLES20.glUseProgram(program)
    }

    private fun drawCelestialDisc(tod: Float, clouds: Float, rain: Float) {
        val discBuf = celestialDiscBuf ?: return
        val cloudFade = (1f - clouds * 0.95f - rain * 0.7f).coerceIn(0f, 1f)
        if (cloudFade <= 0.05f) return

        val orbitRad = (tod - 0.14f) / 0.66f * PI.toFloat()
        val sunElev = sin(orbitRad)
        val sunHoriz = cos(orbitRad)
        val dist = 360f

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        GLES20.glDisableVertexAttribArray(aPosHandle)
        GLES20.glDisableVertexAttribArray(aNormalHandle)
        GLES20.glDisableVertexAttribArray(aColorHandle)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glDepthMask(false)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glUseProgram(lineProgram)
        GLES20.glEnableVertexAttribArray(aLinePosHandle)

        // 1. Twinkling Stars during twilight & night
        val nightAlpha = when {
            tod > 0.74f -> ((tod - 0.74f) / 0.08f).coerceIn(0f, 1f)
            tod < 0.16f -> ((0.16f - tod) / 0.10f).coerceIn(0f, 1f)
            else -> 0f
        } * cloudFade
        val sBuf = starTrisBuf
        if (nightAlpha > 0.06f && sBuf != null) {
            val twinkle = 0.80f + 0.20f * sin(animFrames * 0.06f)
            setModelTransform(modelMatrix, camEyeX, camEyeY, camEyeZ, 0f)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(uLineMvpHandle, 1, false, mvpMatrix, 0)
            GLES20.glUniform4f(uLineColorHandle, 0.94f, 0.97f, 1.0f, nightAlpha * twinkle * 0.88f)
            sBuf.position(0)
            GLES20.glVertexAttribPointer(aLinePosHandle, 3, GLES20.GL_FLOAT, false, 0, sBuf)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 70 * 3)
        }

        // 2. Orbiting Sun with warm golden corona halo + screen-space glare ray projection
        var computedGlare = 0f
        if (sunElev > -0.10f) {
            val sx = camEyeX + sunHoriz * dist * 0.72f
            val sy = camEyeY + sunElev * dist * 0.78f + 16f
            val sz = camEyeZ + dist * 0.68f
            val billYaw = atan2(camEyeX - sx, camEyeZ - sz)
            val lowWarm = (1f - sunElev.coerceIn(0f, 1f))
            val alpha = ((sunElev + 0.10f) / 0.22f).coerceIn(0f, 1f) * cloudFade

            // Project sun disc position to screen space [0..1] for blinding glare rays when driving toward it
            sunClipPt[0] = sx; sunClipPt[1] = sy; sunClipPt[2] = sz; sunClipPt[3] = 1f
            Matrix.multiplyMV(wsClipPt, 0, vpMatrix, 0, sunClipPt, 0)
            if (wsClipPt[3] > 0.1f && sunElev > 0.02f) {
                val ndcX = wsClipPt[0] / wsClipPt[3]
                val ndcY = wsClipPt[1] / wsClipPt[3]
                val dirToSunX = sx - camEyeX; val dirToSunY = sy - camEyeY; val dirToSunZ = sz - camEyeZ
                val dLen = kotlin.math.sqrt(dirToSunX * dirToSunX + dirToSunY * dirToSunY + dirToSunZ * dirToSunZ).coerceAtLeast(0.01f)
                val camFwdX = -viewMatrix[2]; val camFwdY = -viewMatrix[6]; val camFwdZ = -viewMatrix[10]
                val alignDot = ((dirToSunX * camFwdX + dirToSunY * camFwdY + dirToSunZ * camFwdZ) / dLen).coerceIn(0f, 1f)
                if (alignDot > 0.50f && kotlin.math.abs(ndcX) < 1.35f && kotlin.math.abs(ndcY) < 1.35f) {
                    sunScreenX = (ndcX * 0.5f + 0.5f).coerceIn(-0.15f, 1.15f)
                    sunScreenY = (0.5f - ndcY * 0.5f).coerceIn(-0.15f, 1.15f)
                    val alignPow = ((alignDot - 0.50f) / 0.50f)
                    computedGlare = (alignPow * alignPow * (0.45f + 0.55f * lowWarm) * alpha).coerceIn(0f, 1f)
                }
            }

            // Volumetric additive sun god rays (crepuscular shafts radiating from orbiting sun disc)
            val rBuf = sunRayBuf
            if (rBuf != null && sunRayVertCount > 0 && sunElev > -0.02f) {
                GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
                val rayAlpha = alpha * (0.14f + 0.14f * lowWarm) * (1f - rain * 0.85f)
                val rayRoll = animFrames * 0.04f
                // Outer long soft shafts
                setModelTransform(modelMatrix, sx, sy, sz, billYaw, scale = 128f)
                Matrix.rotateM(modelMatrix, 0, rayRoll, 0f, 0f, 1f)
                Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
                GLES20.glUniformMatrix4fv(uLineMvpHandle, 1, false, mvpMatrix, 0)
                GLES20.glUniform4f(uLineColorHandle, 1.0f, 0.90f - lowWarm * 0.26f, 0.56f - lowWarm * 0.24f, rayAlpha * 0.55f)
                rBuf.position(0)
                GLES20.glVertexAttribPointer(aLinePosHandle, 3, GLES20.GL_FLOAT, false, 0, rBuf)
                GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, sunRayVertCount)

                // Counter-rotating brighter inner golden shafts
                setModelTransform(modelMatrix, sx, sy, sz, billYaw, scale = 72f)
                Matrix.rotateM(modelMatrix, 0, -rayRoll * 0.6f + 14f, 0f, 0f, 1f)
                Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
                GLES20.glUniformMatrix4fv(uLineMvpHandle, 1, false, mvpMatrix, 0)
                GLES20.glUniform4f(uLineColorHandle, 1.0f, 0.94f - lowWarm * 0.18f, 0.68f - lowWarm * 0.22f, rayAlpha * 0.72f)
                rBuf.position(0)
                GLES20.glVertexAttribPointer(aLinePosHandle, 3, GLES20.GL_FLOAT, false, 0, rBuf)
                GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, sunRayVertCount)

                // Wide golden atmospheric bloom halo
                setModelTransform(modelMatrix, sx, sy, sz, billYaw, scale = 58f)
                Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
                GLES20.glUniformMatrix4fv(uLineMvpHandle, 1, false, mvpMatrix, 0)
                GLES20.glUniform4f(uLineColorHandle, 1.0f, 0.86f - lowWarm * 0.28f, 0.46f - lowWarm * 0.20f, alpha * 0.16f)
                discBuf.position(0)
                GLES20.glVertexAttribPointer(aLinePosHandle, 3, GLES20.GL_FLOAT, false, 0, discBuf)
                GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 24 * 3)
                GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
            }

            // Outer corona glow
            setModelTransform(modelMatrix, sx, sy, sz, billYaw, scale = 34f)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(uLineMvpHandle, 1, false, mvpMatrix, 0)
            GLES20.glUniform4f(uLineColorHandle, 1.0f, 0.86f - lowWarm * 0.30f, 0.48f - lowWarm * 0.22f, alpha * 0.28f)
            discBuf.position(0)
            GLES20.glVertexAttribPointer(aLinePosHandle, 3, GLES20.GL_FLOAT, false, 0, discBuf)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 24 * 3)

            // Inner glowing disc
            setModelTransform(modelMatrix, sx, sy, sz, billYaw, scale = 15.5f)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(uLineMvpHandle, 1, false, mvpMatrix, 0)
            GLES20.glUniform4f(uLineColorHandle, 1.0f, 0.96f - lowWarm * 0.18f, 0.78f - lowWarm * 0.28f, alpha * 0.98f)
            discBuf.position(0)
            GLES20.glVertexAttribPointer(aLinePosHandle, 3, GLES20.GL_FLOAT, false, 0, discBuf)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 24 * 3)
        }
        sunGlareStrength = computedGlare

        // 3. Orbiting Moon opposite the sun with cool silver halo & subtle crescent shadow
        val moonElev = -sunElev
        if (moonElev > -0.08f) {
            val mx = camEyeX - sunHoriz * dist * 0.68f
            val my = camEyeY + (moonElev.coerceAtLeast(0.02f) * 0.78f + 0.08f) * dist
            val mz = camEyeZ + dist * 0.70f
            val billYaw = atan2(camEyeX - mx, camEyeZ - mz)
            val mAlpha = ((moonElev + 0.08f) / 0.20f).coerceIn(0f, 1f) * cloudFade

            // Cool lunar glow
            setModelTransform(modelMatrix, mx, my, mz, billYaw, scale = 24f)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(uLineMvpHandle, 1, false, mvpMatrix, 0)
            GLES20.glUniform4f(uLineColorHandle, 0.70f, 0.80f, 0.98f, mAlpha * 0.22f)
            discBuf.position(0)
            GLES20.glVertexAttribPointer(aLinePosHandle, 3, GLES20.GL_FLOAT, false, 0, discBuf)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 24 * 3)

            // Crisp silver Moon disc
            setModelTransform(modelMatrix, mx, my, mz, billYaw, scale = 11.5f)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(uLineMvpHandle, 1, false, mvpMatrix, 0)
            GLES20.glUniform4f(uLineColorHandle, 0.90f, 0.94f, 1.0f, mAlpha * 0.96f)
            discBuf.position(0)
            GLES20.glVertexAttribPointer(aLinePosHandle, 3, GLES20.GL_FLOAT, false, 0, discBuf)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 24 * 3)

            // Offset sky-tinted shadow disc to give an atmospheric waxing gibbous moon silhouette
            setModelTransform(modelMatrix, mx - 4.8f, my + 2.2f, mz - 0.5f, billYaw, scale = 9.2f)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(uLineMvpHandle, 1, false, mvpMatrix, 0)
            GLES20.glUniform4f(uLineColorHandle, skyR, skyG, skyB, mAlpha * 0.72f)
            discBuf.position(0)
            GLES20.glVertexAttribPointer(aLinePosHandle, 3, GLES20.GL_FLOAT, false, 0, discBuf)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 24 * 3)
        }

        GLES20.glDisableVertexAttribArray(aLinePosHandle)
        GLES20.glDisable(GLES20.GL_BLEND)
        GLES20.glDepthMask(true)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
    }

    private fun drawCouplingAirHoses(
        state: TruckSimulationState,
        trX: Float,
        trY: Float,
        trZ: Float,
        trHeading: Float
    ) {
        val buf = airHoseBuffer ?: return
        val sinT = sin(state.truckHeadingRad)
        val cosT = cos(state.truckHeadingRad)
        val rxT = -cosT; val rzT = sinT

        val sinTr = sin(trHeading)
        val cosTr = cos(trHeading)
        val rxTr = -cosTr; val rzTr = sinTr

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        GLES20.glDisableVertexAttribArray(aPosHandle)
        GLES20.glDisableVertexAttribArray(aNormalHandle)
        GLES20.glDisableVertexAttribArray(aColorHandle)
        GLES20.glUseProgram(lineProgram)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(uLineMvpHandle, 1, false, mvpMatrix, 0)
        GLES20.glLineWidth(7f)
        GLES20.glEnableVertexAttribArray(aLinePosHandle)

        // Red (Emergency), Blue (Service), Green (7-way Electrical)
        // Anchor directly at the visible pogo-stick T-bar sockets behind the sleeper (ZERO sleeper-wall clipping!)
        val isT680_46 = truckSpec.hoodStyle == HoodStyle.AERO_T680_46
        val pogoBackZ = if (isT680_46) 2.85f else 2.82f
        val pogoY = 1.92f
        val sinP = sin(state.pitchRad + state.engineVibPitchRad)
        val rollTilt = sin(state.rollRad + state.engineVibRollRad)

        val offsets = floatArrayOf(-0.24f, 0f, 0.24f)
        val colors = arrayOf(
            floatArrayOf(0.92f, 0.16f, 0.16f),
            floatArrayOf(0.18f, 0.52f, 0.96f),
            floatArrayOf(0.18f, 0.84f, 0.34f)
        )
        val segs = 24
        for (hIdx in 0..2) {
            val lat = offsets[hIdx]
            val sx = state.worldX - rxT * lat - sinT * pogoBackZ
            val sy = state.worldY + state.engineVibY + pogoY + sinP * pogoBackZ + rollTilt * lat
            val sz = state.worldZ - rzT * lat - cosT * pogoBackZ
            val ex = trX - rxTr * lat + sinTr * 0.11f
            val ey = trY + 1.38f
            val ez = trZ - rzTr * lat + cosTr * 0.11f

            buf.clear()
            for (i in 0..segs) {
                val t = i.toFloat() / segs.toFloat()
                val arc = 4f * t * (1f - t)
                val helixPhase = t * PI.toFloat() * 14f
                val coilLat = sin(helixPhase) * 0.036f * arc
                val coilY = cos(helixPhase) * 0.022f * arc
                val sag = 0.28f + hIdx * 0.055f
                buf.put(sx + (ex - sx) * t - rxT * coilLat)
                buf.put(sy + (ey - sy) * t - arc * sag + coilY)
                buf.put(sz + (ez - sz) * t - rzT * coilLat)
            }
            buf.position(0)
            val c = colors[hIdx]
            GLES20.glUniform4f(uLineColorHandle, c[0], c[1], c[2], 1.0f)
            GLES20.glVertexAttribPointer(aLinePosHandle, 3, GLES20.GL_FLOAT, false, 0, buf)
            GLES20.glDrawArrays(GLES20.GL_LINE_STRIP, 0, segs + 1)
        }
        GLES20.glLineWidth(1f)
        GLES20.glDisableVertexAttribArray(aLinePosHandle)
        GLES20.glUseProgram(program)
    }

    private fun bindWorldShaderUniforms(
        state: TruckSimulationState,
        tier: Int,
        drawDist: Float
    ) {
        val lightLevel = when (state.headlightMode) {
            HeadlightMode.OFF -> 0.0f
            HeadlightMode.MARKERS -> 0.25f
            HeadlightMode.LOW -> 0.78f
            HeadlightMode.HIGH -> 1.18f
        }
        GLES20.glUseProgram(program)
        GLES20.glUniform3f(uLightDirHandle, sunDirX, sunDirY, sunDirZ)
        GLES20.glUniform3f(uSkyColorHandle, skyR * 0.48f, skyG * 0.48f, skyB * 0.56f)
        GLES20.glUniform3f(uFogColorHandle, skyR, skyG, skyB)
        GLES20.glUniform1f(uFogDensityHandle, state.fogDensity * (290f / drawDist.coerceAtLeast(220f)))
        GLES20.glUniform3f(uSunTintHandle, skySunBoost, skySunBoost * 0.96f, skySunBoost * (0.90f - state.rainIntensity * 0.1f))
        GLES20.glUniform3f(uCamPosHandle, camEyeX, camEyeY, camEyeZ)
        GLES20.glUniform1i(uQualityTierHandle, tier)
        GLES20.glUniform1f(uRainHandle, state.rainIntensity)
        GLES20.glUniform1f(uHeadlightsOnHandle, if (state.headlightsOn) 1.0f else 0.0f)
        GLES20.glUniform1f(uLightLevelHandle, lightLevel)
        GLES20.glUniform1f(uFogLightsHandle, if (state.fogLightsOn) 1.0f else 0.0f)
        GLES20.glUniform1f(uIsCabInteriorHandle, 0.0f)
        GLES20.glUniform1f(uCabDomeLightHandle, 0.0f)
        GLES20.glUniform1f(uEmissiveHandle, 0.0f)
        GLES20.glUniform3f(uTruckPosHandle, state.worldX, state.worldY, state.worldZ)
        GLES20.glUniform3f(uTruckFwdHandle, sin(state.truckHeadingRad), 0f, cos(state.truckHeadingRad))
    }

    private fun drawWaterBodies(state: TruckSimulationState, drawDist: Float) {
        val bodies = roadWorld.waterBodies
        if (bodies.isEmpty() || waterProgram == 0) return
        val maxDistSq = (drawDist + 180f) * (drawDist + 180f)
        ensureVbo(waterQuadMesh)
        if (waterQuadMesh.vboId == 0) return

        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glDisable(GLES20.GL_CULL_FACE)

        GLES20.glUseProgram(waterProgram)
        GLES20.glUniform1f(uWaterTimeHandle, (animFrames * 0.016f) % 1000f)
        GLES20.glUniform3f(uWaterSkyHandle, skyR, skyG, skyB)
        GLES20.glUniform3f(uWaterSunTintHandle, skySunBoost, skySunBoost * 0.96f, skySunBoost * 0.88f)
        GLES20.glUniform3f(uWaterFogColorHandle, skyR, skyG, skyB)
        GLES20.glUniform1f(uWaterFogDensityHandle, state.fogDensity * (320f / drawDist.coerceAtLeast(150f)))
        GLES20.glUniform3f(uWaterCamPosHandle, camEyeX, camEyeY, camEyeZ)

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, waterQuadMesh.vboId)
        GLES20.glEnableVertexAttribArray(aWaterPosHandle)
        GLES20.glVertexAttribPointer(aWaterPosHandle, 3, GLES20.GL_FLOAT, false, 9 * 4, 0)

        for (i in bodies.indices) {
            val w = bodies[i]
            val dx = w.x - state.worldX
            val dz = w.z - state.worldZ
            if (dx * dx + dz * dz > maxDistSq) continue
            setModelTransform(modelMatrix, w.x, w.y, w.z, w.yawRad)
            Matrix.scaleM(modelMatrix, 0, w.width, 1f, w.length)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(uWaterMvpHandle, 1, false, mvpMatrix, 0)
            GLES20.glUniformMatrix4fv(uWaterModelHandle, 1, false, modelMatrix, 0)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, waterQuadMesh.vertexCount)
        }

        GLES20.glDisableVertexAttribArray(aWaterPosHandle)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glDisable(GLES20.GL_BLEND)
        GLES20.glUseProgram(program)
    }

    private fun drawCompanyBayMarker(state: TruckSimulationState) {
        val buf = bayLineBuffer ?: return
        val sinH = sin(state.companyBayHeadingRad)
        val cosH = cos(state.companyBayHeadingRad)
        val rx = -cosH; val rz = sinH
        val fx = sinH; val fz = cosH
        val hw = 2.35f
        val frontOff = 0.8f
        val backOff = -12.0f
        val bx = state.companyBayX; val by = state.companyBayY + 0.14f; val bz = state.companyBayZ
        buf.clear()
        buf.put(bx - rx * hw + fx * backOff); buf.put(by); buf.put(bz - rz * hw + fz * backOff)
        buf.put(bx + rx * hw + fx * backOff); buf.put(by); buf.put(bz + rz * hw + fz * backOff)
        buf.put(bx + rx * hw + fx * frontOff); buf.put(by); buf.put(bz + rz * hw + fz * frontOff)
        buf.put(bx - rx * hw + fx * frontOff); buf.put(by); buf.put(bz - rz * hw + fz * frontOff)
        buf.put(bx - rx * hw + fx * backOff); buf.put(by); buf.put(bz - rz * hw + fz * backOff)
        buf.position(0)

        val ready = state.trailerCouplingPhase == com.example.data.TrailerCouplingPhase.ALIGNED_FOR_COUPLING ||
            state.trailerCouplingPhase == com.example.data.TrailerCouplingPhase.PARKED_IN_DROP_BAY ||
            state.trailerCouplingPhase == com.example.data.TrailerCouplingPhase.GEAR_DOWN_NEEDS_UNCOUPLE ||
            (state.distanceToBayMeters <= 12f && state.speedKmh < 4.5f)
        val pulse = 0.65f + 0.35f * sin(animFrames * 0.10f)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        GLES20.glUseProgram(lineProgram)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(uLineMvpHandle, 1, false, mvpMatrix, 0)
        if (ready) {
            GLES20.glUniform4f(uLineColorHandle, 0.12f, 0.96f, 0.48f, pulse)
        } else {
            GLES20.glUniform4f(uLineColorHandle, 0.98f, 0.72f, 0.10f, pulse)
        }
        GLES20.glLineWidth(6f)
        GLES20.glEnableVertexAttribArray(aLinePosHandle)
        GLES20.glVertexAttribPointer(aLinePosHandle, 3, GLES20.GL_FLOAT, false, 0, buf)
        GLES20.glDrawArrays(GLES20.GL_LINE_STRIP, 0, 5)
        GLES20.glLineWidth(1f)
        GLES20.glDisableVertexAttribArray(aLinePosHandle)
        GLES20.glUseProgram(program)
    }

    private fun drawTractorLights(parentMat: FloatArray, state: TruckSimulationState) {
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        val isAeroUs = truckSpec.hoodStyle == HoodStyle.AERO_SLOPED ||
            truckSpec.hoodStyle == HoodStyle.AERO_VOLVOX_US ||
            truckSpec.hoodStyle == HoodStyle.AERO_T680_46
        val isDafo = truckSpec.hoodStyle == HoodStyle.EURO_COE_DAFO
        val cabFrontZ = if (isDafo) 2.26f else 2.10f
        val headX = if (isEuroCoe) 1.00f else 0.99f
        val headY = when {
            isEuroCoe -> 0.86f
            isAeroUs -> 1.16f
            else -> 1.24f
        }
        val headZ = if (isEuroCoe) cabFrontZ + 0.11f else 3.07f
        val blinkX = when {
            isEuroCoe -> 1.21f
            isAeroUs -> 1.19f
            else -> 1.21f
        }
        val blinkZ = if (isEuroCoe) cabFrontZ + 0.09f else 2.99f
        val (fogX, fogY, fogZ) = when (truckSpec.hoodStyle) {
            HoodStyle.CLASSIC_SQUARE -> Triple(0.92f, 0.50f, 3.32f)
            HoodStyle.LONG_NOSE_389 -> Triple(1.04f, 0.48f, 3.47f)
            HoodStyle.RETRO_LONESTAR -> Triple(1.04f, 0.48f, 3.31f)
            HoodStyle.AERO_SLOPED, HoodStyle.AERO_VOLVOX_US, HoodStyle.AERO_T680_46 -> Triple(0.96f, 0.48f, 3.36f)
            HoodStyle.CHISELED_MACKO -> Triple(0.94f, 0.46f, 3.36f)
            HoodStyle.MUSCLE_WESTERNO -> Triple(0.98f, 0.42f, 3.39f)
            HoodStyle.EURO_COE_DAFO -> Triple(0.98f, 0.50f, 2.55f)
            else -> Triple(0.98f, 0.50f, 2.39f)
        }

        val headLit = state.headlightMode == HeadlightMode.LOW || state.headlightMode == HeadlightMode.HIGH
        val markerLit = state.headlightMode != HeadlightMode.OFF
        val leftBlink = state.blinkerLit && (state.blinkerState == BlinkerState.LEFT || state.blinkerState == BlinkerState.HAZARDS)
        val rightBlink = state.blinkerLit && (state.blinkerState == BlinkerState.RIGHT || state.blinkerState == BlinkerState.HAZARDS)

        GLES20.glUniform1f(uEmissiveHandle, 1.0f)
        if (headLit) {
            val sX = if (state.headlightMode == HeadlightMode.HIGH) 1.32f else 1.08f
            val sY = if (state.headlightMode == HeadlightMode.HIGH) 1.02f else 0.88f
            for (side in headSides) {
                Matrix.translateM(childMatrixScratch, 0, parentMat, 0, side * headX, headY, headZ - 0.015f)
                Matrix.scaleM(childMatrixScratch, 0, sX, sY, 0.85f)
                System.arraycopy(childMatrixScratch, 0, modelMatrix, 0, 16)
                drawMesh(whiteLightMesh)
            }
        }
        if (state.fogLightsOn) {
            for (side in headSides) {
                Matrix.translateM(childMatrixScratch, 0, parentMat, 0, side * fogX, fogY, fogZ - 0.015f)
                Matrix.scaleM(childMatrixScratch, 0, 0.86f, 0.72f, 0.80f)
                System.arraycopy(childMatrixScratch, 0, modelMatrix, 0, 16)
                drawMesh(blinkerLightMesh)
            }
        }
        if (markerLit) {
            val roofY = when (truckSpec.hoodStyle) {
                HoodStyle.EURO_COE_ACTROS, HoodStyle.EURO_COE_SCANYO -> 3.86f
                HoodStyle.EURO_COE_DAFO -> 3.80f
                HoodStyle.EURO_COE_FH16, HoodStyle.EURO_COE_MANO -> 3.72f
                else -> 3.00f
            }
            val roofZ = if (isEuroCoe) cabFrontZ - 0.10f else 1.08f
            val roofXs = if (isEuroCoe) roofXsEuro else roofXsUs
            for (lx in roofXs) {
                Matrix.translateM(childMatrixScratch, 0, parentMat, 0, lx, roofY, roofZ)
                Matrix.scaleM(childMatrixScratch, 0, 0.42f, 0.36f, 0.65f)
                System.arraycopy(childMatrixScratch, 0, modelMatrix, 0, 16)
                drawMesh(blinkerLightMesh)
            }
        }
        if (leftBlink) {
            Matrix.translateM(childMatrixScratch, 0, parentMat, 0, blinkX, headY, blinkZ - 0.01f)
            Matrix.scaleM(childMatrixScratch, 0, 0.66f, 0.62f, 0.80f)
            System.arraycopy(childMatrixScratch, 0, modelMatrix, 0, 16)
            drawMesh(blinkerLightMesh)
        }
        if (rightBlink) {
            Matrix.translateM(childMatrixScratch, 0, parentMat, 0, -blinkX, headY, blinkZ - 0.01f)
            Matrix.scaleM(childMatrixScratch, 0, 0.66f, 0.62f, 0.80f)
            System.arraycopy(childMatrixScratch, 0, modelMatrix, 0, 16)
            drawMesh(blinkerLightMesh)
        }
        if (state.beaconLightsOn) {
            val isSingleBeacon = truckSpec.hoodStyle == HoodStyle.AERO_T680_46
            if (isSingleBeacon) {
                // Kenworth T680-X #46 has ONE single center amber roof strobe dome at (0, 3.68, 0.14) — round dome lens, never flash two!
                val strobeTick = animFrames % 22L
                val lit = strobeTick in 0L..2L || strobeTick in 5L..7L
                if (lit) {
                    Matrix.translateM(childMatrixScratch, 0, parentMat, 0, 0f, 3.68f, 0.14f)
                    Matrix.scaleM(childMatrixScratch, 0, 1.05f, 1.05f, 1.65f)
                    System.arraycopy(childMatrixScratch, 0, modelMatrix, 0, 16)
                    drawMesh(blinkerLightMesh)
                }
            } else {
                val flash = ((animFrames / 10L) % 2L) == 0L
                val bx = if (flash) 0.88f else -0.88f
                val by = if (isEuroCoe) 3.84f else 3.16f
                val bz = if (isEuroCoe) 1.68f else 0.72f
                Matrix.translateM(childMatrixScratch, 0, parentMat, 0, bx, by, bz)
                Matrix.scaleM(childMatrixScratch, 0, 0.92f, 0.92f, 1.45f)
                System.arraycopy(childMatrixScratch, 0, modelMatrix, 0, 16)
                drawMesh(blinkerLightMesh)
            }
        }
        GLES20.glUniform1f(uEmissiveHandle, 0.0f)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
    }

    private fun drawActiveLightHalos(
        state: TruckSimulationState,
        trX: Float,
        trY: Float,
        trZ: Float,
        trHeading: Float,
        trPitch: Float,
        trRoll: Float
    ) {
        val buf = smokeQuadBuf ?: return
        if (smokeProgram == 0) return
        val headLit = state.headlightMode == HeadlightMode.LOW || state.headlightMode == HeadlightMode.HIGH
        val runningOn = state.headlightMode != HeadlightMode.OFF
        val braking = state.brakeInput > 0.08f
        val leftBlink = state.blinkerLit && (state.blinkerState == BlinkerState.LEFT || state.blinkerState == BlinkerState.HAZARDS)
        val rightBlink = state.blinkerLit && (state.blinkerState == BlinkerState.RIGHT || state.blinkerState == BlinkerState.HAZARDS)
        if (!headLit && !state.fogLightsOn && !runningOn && !braking && !leftBlink && !rightBlink && !state.beaconLightsOn) return

        val sinH = sin(state.truckHeadingRad); val cosH = cos(state.truckHeadingRad)
        val isAeroUs = truckSpec.hoodStyle == HoodStyle.AERO_SLOPED ||
            truckSpec.hoodStyle == HoodStyle.AERO_VOLVOX_US ||
            truckSpec.hoodStyle == HoodStyle.AERO_T680_46
        val isDafo = truckSpec.hoodStyle == HoodStyle.EURO_COE_DAFO
        val cabFrontZ = if (isDafo) 2.26f else 2.10f
        val headX = if (isEuroCoe) 1.00f else 0.99f
        val headY = when {
            isEuroCoe -> 0.86f
            isAeroUs -> 1.16f
            else -> 1.24f
        }
        val headZ = if (isEuroCoe) cabFrontZ + 0.16f else 3.12f
        val (fogX, fogY, fogZ) = when (truckSpec.hoodStyle) {
            HoodStyle.CLASSIC_SQUARE -> Triple(0.92f, 0.50f, 3.36f)
            HoodStyle.LONG_NOSE_389 -> Triple(1.04f, 0.48f, 3.51f)
            HoodStyle.RETRO_LONESTAR -> Triple(1.04f, 0.48f, 3.35f)
            HoodStyle.AERO_SLOPED, HoodStyle.AERO_VOLVOX_US, HoodStyle.AERO_T680_46 -> Triple(0.96f, 0.48f, 3.40f)
            HoodStyle.CHISELED_MACKO -> Triple(0.94f, 0.46f, 3.40f)
            HoodStyle.MUSCLE_WESTERNO -> Triple(0.98f, 0.42f, 3.43f)
            HoodStyle.EURO_COE_DAFO -> Triple(0.98f, 0.50f, 2.59f)
            else -> Triple(0.98f, 0.50f, 2.43f)
        }
        val rightX = -cosH; val rightZ = sinH
        val fwdX = sinH; val fwdZ = cosH
        val baseY = state.worldY

        // Full 3D camera-facing billboard basis from viewMatrix so light halos NEVER shear or clip from any angle!
        val crx = viewMatrix[0]; val cry = viewMatrix[4]; val crz = viewMatrix[8]
        val cux = viewMatrix[1]; val cuy = viewMatrix[5]; val cuz = viewMatrix[9]
        val cfx = viewMatrix[2]; val cfy = viewMatrix[6]; val cfz = viewMatrix[10]

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        GLES20.glDisableVertexAttribArray(aPosHandle)
        GLES20.glDisableVertexAttribArray(aNormalHandle)
        GLES20.glDisableVertexAttribArray(aColorHandle)
        GLES20.glUseProgram(smokeProgram)
        GLES20.glEnableVertexAttribArray(aSmokePosHandle)
        GLES20.glVertexAttribPointer(aSmokePosHandle, 3, GLES20.GL_FLOAT, false, 20, buf)
        GLES20.glEnableVertexAttribArray(aSmokeUvHandle)
        GLES20.glVertexAttribPointer(aSmokeUvHandle, 2, GLES20.GL_FLOAT, false, 20, buf)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
        GLES20.glDepthMask(false)
        GLES20.glDisable(GLES20.GL_CULL_FACE)

        fun emitHalo(wx: Float, wy: Float, wz: Float, size: Float, r: Float, g: Float, b: Float, a: Float) {
            tempMat[0] = crx * size; tempMat[1] = cry * size; tempMat[2] = crz * size; tempMat[3] = 0f
            tempMat[4] = cux * size; tempMat[5] = cuy * size; tempMat[6] = cuz * size; tempMat[7] = 0f
            tempMat[8] = cfx; tempMat[9] = cfy; tempMat[10] = cfz; tempMat[11] = 0f
            tempMat[12] = wx; tempMat[13] = wy; tempMat[14] = wz; tempMat[15] = 1f
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, tempMat, 0)
            GLES20.glUniformMatrix4fv(uSmokeMvpHandle, 1, false, mvpMatrix, 0)
            GLES20.glUniform4f(uSmokeColorHandle, r, g, b, a)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 6)
        }

        val isNight = state.timeOfDay > 0.68f || state.timeOfDay < 0.23f || state.rainIntensity > 0.35f
        val glowMult = if (isNight) 1.0f else 0.45f
        val sinP = sin(state.pitchRad)
        val rollTilt = sin(state.rollRad)

        // Compute directional facing dot(lampDir, toCamDir) so lights ONLY shine where they actually point!
        val camPosX = camEyeX
        val camPosY = camEyeY
        val camPosZ = camEyeZ
        fun directionalFacing(wx: Float, wy: Float, wz: Float, dx: Float, dy: Float, dz: Float): Float {
            val vx = camPosX - wx
            val vy = camPosY - wy
            val vz = camPosZ - wz
            val inv = 1f / kotlin.math.sqrt((vx * vx + vy * vy + vz * vz).toDouble()).toFloat().coerceAtLeast(0.01f)
            val d = (vx * dx + vy * dy + vz * dz) * inv
            return ((d - 0.08f) / 0.52f).coerceIn(0f, 1f)
        }

        if (headLit) {
            val hSize = if (state.headlightMode == HeadlightMode.HIGH) 2.15f else 1.55f
            val hAlpha = (if (state.headlightMode == HeadlightMode.HIGH) 0.44f else 0.32f) * glowMult
            for (side in headSides) {
                val lx = side * headX
                val wx = state.worldX - rightX * lx + fwdX * headZ
                val wy = baseY + headY - sinP * headZ + rollTilt * lx
                val wz = state.worldZ - rightZ * lx + fwdZ * headZ
                val face = directionalFacing(wx, wy, wz, fwdX, -sinP, fwdZ)
                if (face > 0.01f) {
                    emitHalo(wx, wy, wz, hSize, 1.0f, 0.95f, 0.80f, hAlpha * face)
                }
            }
        }
        if (state.fogLightsOn) {
            for (side in headSides) {
                val lx = side * fogX
                val wx = state.worldX - rightX * lx + fwdX * fogZ
                val wy = baseY + fogY - sinP * fogZ + rollTilt * lx
                val wz = state.worldZ - rightZ * lx + fwdZ * fogZ
                val face = directionalFacing(wx, wy, wz, fwdX, -sinP, fwdZ)
                if (face > 0.01f) {
                    emitHalo(wx, wy, wz, 1.32f, 1.0f, 0.82f, 0.34f, 0.30f * glowMult * face)
                }
            }
        }
        if (state.beaconLightsOn) {
            // Roof warning beacons genuinely emit 360 degrees
            val isSingleBeacon = truckSpec.hoodStyle == HoodStyle.AERO_T680_46
            if (isSingleBeacon) {
                // Single centered strobe double-flash directly over the #46 roof dome!
                val strobeTick = animFrames % 22L
                val lit = strobeTick in 0L..2L || strobeTick in 5L..7L
                if (lit) {
                    val bzOff = 0.14f
                    val by = 3.71f
                    emitHalo(state.worldX + fwdX * bzOff, baseY + state.engineVibY + by - sinP * bzOff, state.worldZ + fwdZ * bzOff, 2.15f, 1.0f, 0.60f, 0.08f, 0.54f)
                }
            } else {
                val flash = ((animFrames / 10L) % 2L) == 0L
                val lx = if (flash) 0.88f else -0.88f
                val by = if (isEuroCoe) 3.92f else 3.24f
                val bzOff = if (isEuroCoe) 1.68f else 0.72f
                emitHalo(state.worldX - rightX * lx + fwdX * bzOff, baseY + state.engineVibY + by - sinP * bzOff, state.worldZ - rightZ * lx + fwdZ * bzOff, 1.90f, 1.0f, 0.64f, 0.08f, 0.48f)
            }
        }
        if (state.hosesConnected && ((runningOn && isNight) || braking || leftBlink || rightBlink)) {
            val tSin = sin(trHeading); val tCos = cos(trHeading)
            val tRx = -tCos; val tRz = tSin
            val rearZ = -11.46f
            val tailY = if (trailerType == TrailerType.LOWBOY) 1.08f else 1.32f
            val rxBase = trX + tSin * rearZ
            val rzBase = trZ + tCos * rearZ
            val ryBase = trY - sin(trPitch) * rearZ + tailY
            val trRollTilt = sin(trRoll)
            val backDirX = -tSin; val backDirY = sin(trPitch); val backDirZ = -tCos
            // Rear running taillights ONLY glow softly (medium) at night, never forward or in daylight!
            if ((runningOn && isNight) || braking) {
                val sz = if (braking) 1.55f else 0.86f
                val al = if (braking) 0.44f * glowMult else 0.16f
                for (lx in tailSides) {
                    val wx = rxBase - tRx * lx
                    val wy = ryBase + trRollTilt * lx
                    val wz = rzBase - tRz * lx
                    val face = directionalFacing(wx, wy, wz, backDirX, backDirY, backDirZ)
                    if (face > 0.01f) {
                        emitHalo(wx, wy, wz, sz, 1.0f, 0.12f, 0.08f, al * face)
                    }
                }
            }
            if (leftBlink) {
                val wx = rxBase - tRx * 1.04f; val wy = ryBase + 0.20f + trRollTilt * 1.04f; val wz = rzBase - tRz * 1.04f
                val face = directionalFacing(wx, wy, wz, backDirX, backDirY, backDirZ)
                if (face > 0.01f) emitHalo(wx, wy, wz, 1.15f, 1.0f, 0.65f, 0.06f, 0.36f * glowMult * face)
            }
            if (rightBlink) {
                val wx = rxBase + tRx * 1.04f; val wy = ryBase + 0.20f - trRollTilt * 1.04f; val wz = rzBase - tRz * 1.04f
                val face = directionalFacing(wx, wy, wz, backDirX, backDirY, backDirZ)
                if (face > 0.01f) emitHalo(wx, wy, wz, 1.15f, 1.0f, 0.65f, 0.06f, 0.36f * glowMult * face)
            }
        }

        GLES20.glDepthMask(true)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glDisable(GLES20.GL_BLEND)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glDisableVertexAttribArray(aSmokePosHandle)
        GLES20.glDisableVertexAttribArray(aSmokeUvHandle)
        GLES20.glUseProgram(program)
    }

    private fun drawTrailerLights(parentMat: FloatArray, state: TruckSimulationState) {
        val rearZ = -11.345f
        val tailY = if (trailerType == TrailerType.LOWBOY) 1.06f else 1.32f
        val isNight = state.timeOfDay > 0.68f || state.timeOfDay < 0.23f || state.rainIntensity > 0.35f
        val runningNight = isNight && state.headlightMode != HeadlightMode.OFF
        val braking = state.brakeInput > 0.08f
        val leftBlink = state.blinkerLit && (state.blinkerState == BlinkerState.LEFT || state.blinkerState == BlinkerState.HAZARDS)
        val rightBlink = state.blinkerLit && (state.blinkerState == BlinkerState.RIGHT || state.blinkerState == BlinkerState.HAZARDS)

        // Round domed taillight lenses seated cleanly inside the round bezel housings (medium at night, bright braking!)
        if (runningNight || braking) {
            GLES20.glUniform1f(uEmissiveHandle, if (braking) 1.0f else 0.38f)
            val scale = if (braking) 0.92f else 0.78f
            for (lx in tailSides) {
                Matrix.translateM(childMatrixScratch, 0, parentMat, 0, lx, tailY, rearZ)
                Matrix.scaleM(childMatrixScratch, 0, scale, scale, 0.85f)
                System.arraycopy(childMatrixScratch, 0, modelMatrix, 0, 16)
                drawMesh(brakeLightMesh)
            }
            if (braking && trailerType != TrailerType.FLATBED && trailerType != TrailerType.FLATBED_MACHINERY &&
                trailerType != TrailerType.LOWBOY && trailerType != TrailerType.CAR_HAULER
            ) {
                for (ix in floatArrayOf(-0.18f, 0f, 0.18f)) {
                    Matrix.translateM(childMatrixScratch, 0, parentMat, 0, ix, 3.76f, -11.31f)
                    Matrix.scaleM(childMatrixScratch, 0, 0.44f, 0.44f, 0.70f)
                    System.arraycopy(childMatrixScratch, 0, modelMatrix, 0, 16)
                    drawMesh(brakeLightMesh)
                }
            }
        }
        GLES20.glUniform1f(uEmissiveHandle, 1.0f)
        // Working amber turn signals / 4-way hazards — round lenses recessed flush inside rear & side!
        if (leftBlink) {
            Matrix.translateM(childMatrixScratch, 0, parentMat, 0, 1.06f, tailY + 0.18f, rearZ)
            Matrix.scaleM(childMatrixScratch, 0, 0.68f, 0.68f, 0.85f)
            System.arraycopy(childMatrixScratch, 0, modelMatrix, 0, 16)
            drawMesh(blinkerLightMesh)
            for (sz in trailerSideBlinkZs) {
                Matrix.translateM(childMatrixScratch, 0, parentMat, 0, 1.268f, tailY + 0.04f, sz)
                Matrix.rotateM(childMatrixScratch, 0, 90f, 0f, 1f, 0f)
                Matrix.scaleM(childMatrixScratch, 0, 0.50f, 0.44f, 0.75f)
                System.arraycopy(childMatrixScratch, 0, modelMatrix, 0, 16)
                drawMesh(blinkerLightMesh)
            }
        }
        if (rightBlink) {
            Matrix.translateM(childMatrixScratch, 0, parentMat, 0, -1.06f, tailY + 0.18f, rearZ)
            Matrix.scaleM(childMatrixScratch, 0, 0.68f, 0.68f, 0.85f)
            System.arraycopy(childMatrixScratch, 0, modelMatrix, 0, 16)
            drawMesh(blinkerLightMesh)
            for (sz in trailerSideBlinkZs) {
                Matrix.translateM(childMatrixScratch, 0, parentMat, 0, -1.268f, tailY + 0.04f, sz)
                Matrix.rotateM(childMatrixScratch, 0, 90f, 0f, 1f, 0f)
                Matrix.scaleM(childMatrixScratch, 0, 0.50f, 0.44f, 0.75f)
                System.arraycopy(childMatrixScratch, 0, modelMatrix, 0, 16)
                drawMesh(blinkerLightMesh)
            }
        }
        if (runningNight) {
            GLES20.glUniform1f(uEmissiveHandle, 0.45f)
            for (sz in trailerSideMarkerZs) {
                for (side in trailerSideMarkerXs) {
                    Matrix.translateM(childMatrixScratch, 0, parentMat, 0, side, tailY + 0.02f, sz)
                    Matrix.rotateM(childMatrixScratch, 0, 90f, 0f, 1f, 0f)
                    Matrix.scaleM(childMatrixScratch, 0, 0.34f, 0.34f, 0.70f)
                    System.arraycopy(childMatrixScratch, 0, modelMatrix, 0, 16)
                    drawMesh(blinkerLightMesh)
                }
            }
        }
        GLES20.glUniform1f(uEmissiveHandle, 0.0f)
    }

    /**
     * Renders living origin & destination Mexican factory yards:
     * - Parked standalone semi-trailers backed flush into adjacent loading docks
     * - Parked tractors staged neatly on the concrete apron
     * - Animated roll-up dock door #5 + yellow 3D forklift carrying pallets IN (start/load) or OUT (arrival/unload)
     * - Coordinated AI tractor-trailers entering/exiting through the 28m open gate with strict headway spacing (no pile-ups!)
     */
    private fun drawFactoryYardActivity(state: TruckSimulationState, truckS: Float, drawDist: Float) {
        val showRange = (drawDist + 140f)
        val origins = booleanArrayOf(true, false)
        for (isOrigin in origins) {
            val bayS = if (isOrigin) roadWorld.originBaySVal else roadWorld.destBaySVal
            if (abs(bayS - truckS) > showRange) continue
            roadWorld.sampleInto(bayS, yardSampleScratch)
            val h = yardSampleScratch.headingRad
            val rx = -cos(h)
            val rz = sin(h)
            val whX = yardSampleScratch.x + rx * 48.0f
            val whY = yardSampleScratch.y + 0.06f
            val whZ = yardSampleScratch.z + rz * 48.0f
            setModelTransform(yardMatScratch, whX, whY, whZ, h)

            // 1. Parked standalone semi-trailers backed neatly into adjacent loading docks (leaving dock #5 open for player!)
            val trMeshes = trafficTrailerMeshes
            if (trMeshes.isNotEmpty()) {
                for (di in parkedDockZs.indices) {
                    val dz = parkedDockZs[di]
                    // Leave dock dz = -16.5f occasionally pulsing for arriving AI truck
                    if (di == 2) continue
                    Matrix.translateM(yardSubMatScratch, 0, yardMatScratch, 0, 1.55f, 0f, dz)
                    Matrix.rotateM(yardSubMatScratch, 0, 90f, 0f, 1f, 0f)
                    System.arraycopy(yardSubMatScratch, 0, modelMatrix, 0, 16)
                    drawMesh(trMeshes[(di + if (isOrigin) 0 else 2) % trMeshes.size])
                }
            }

            // 2. Parked tractors neatly staged on the far side of the concrete yard apron (never blocking player dock #5!)
            val truckMeshes = trafficMeshes[TrafficVehicleType.TRAILER_TRUCK]
            if (!truckMeshes.isNullOrEmpty()) {
                Matrix.translateM(yardSubMatScratch, 0, yardMatScratch, 0, 16.5f, 0f, 27.5f)
                Matrix.rotateM(yardSubMatScratch, 0, 90f, 0f, 1f, 0f)
                System.arraycopy(yardSubMatScratch, 0, modelMatrix, 0, 16)
                drawMesh(truckMeshes[if (isOrigin) 1 else 3])

                Matrix.translateM(yardSubMatScratch, 0, yardMatScratch, 0, 16.5f, 0f, -27.5f)
                Matrix.rotateM(yardSubMatScratch, 0, 90f, 0f, 1f, 0f)
                System.arraycopy(yardSubMatScratch, 0, modelMatrix, 0, 16)
                drawMesh(truckMeshes[if (isOrigin) 2 else 0])
                // Note: Entering/maneuvering/exiting semi-trucks are now REAL TrafficVehicles in TruckPhysicsEngine
                // that peel off the live highway, reverse-dock with full fifth-wheel physics, and merge back onto the road!
            }

            // 4. Animated roll-up dock door #5 + yellow 3D forklift carrying cargo pallets IN (long 32s load) or OUT (28s unload)!
            val doorFrac = if (isOrigin) state.originDockDoorFrac else state.destDockDoorFrac
            val forkProg = if (isOrigin) state.originForkliftProgress else state.destForkliftProgress
            val jobProg = if (isOrigin) state.loadingProgress else state.unloadingProgress
            Matrix.translateM(yardSubMatScratch, 0, yardMatScratch, 0, -10.18f, 1.05f + doorFrac * 3.85f, 5.5f)
            System.arraycopy(yardSubMatScratch, 0, modelMatrix, 0, 16)
            drawMesh(dockDoorMesh)

            if (doorFrac > 0.30f) {
                val loadCycle = if (forkProg < 0.5f) forkProg * 2f else (1f - forkProg) * 2f
                val smoothMove = loadCycle * loadCycle * (3f - 2f * loadCycle)
                // Forklift drives along localX between inside warehouse (-12.8m) and rear of docked trailer (-7.2m)
                val fx = -12.8f + smoothMove * 5.6f
                val carryingPallet = if (isOrigin) forkProg < 0.5f else forkProg >= 0.5f
                Matrix.translateM(yardSubMatScratch, 0, yardMatScratch, 0, fx, 1.06f, 5.5f)
                Matrix.rotateM(yardSubMatScratch, 0, 90f, 0f, 1f, 0f)
                System.arraycopy(yardSubMatScratch, 0, modelMatrix, 0, 16)
                drawMesh(forkliftMesh)
                if (carryingPallet) {
                    val liftY = 0.24f + smoothMove * 0.14f
                    Matrix.translateM(yardSubMatScratch, 0, yardSubMatScratch, 0, 0f, liftY, 1.56f)
                    System.arraycopy(yardSubMatScratch, 0, modelMatrix, 0, 16)
                    drawMesh(cargoPalletMesh)
                }

                // Multi-pallet growing stack (loading) or shrinking stack (unloading) visible inside the dock mouth!
                val palletCount = if (isOrigin) {
                    (jobProg * 4.5f).toInt().coerceIn(0, 4)
                } else {
                    ((1f - jobProg) * 4.5f).toInt().coerceIn(0, 4)
                }
                for (p in 0 until palletCount) {
                    val stackX = if (isOrigin) -6.95f else -12.55f
                    val stackZ = 5.5f + (if (p % 2 == 0) -0.46f else 0.46f)
                    val stackY = 1.12f + (p / 2) * 0.68f
                    Matrix.translateM(yardSubMatScratch, 0, yardMatScratch, 0, stackX, stackY, stackZ)
                    System.arraycopy(yardSubMatScratch, 0, modelMatrix, 0, 16)
                    drawMesh(cargoPalletMesh)
                }
            }
        }
    }

    private fun drawContactShadows(state: TruckSimulationState, truckS: Float, rain: Float, drawDist: Float) {
        val dayStrength = (sunDirY * 1.50f).coerceIn(0.24f, 1.0f)
        val hasStencil = stencilBits > 0
        // Slightly lower alpha if stencil buffer is unavailable so overlapping shadow triangles never look ink-black
        val rawAlpha = ((0.44f - rain * 0.20f) * dayStrength).coerceIn(0.14f, 0.44f)
        val alphaBase = if (hasStencil) rawAlpha else rawAlpha * 0.58f

        GLES20.glDisableVertexAttribArray(aPosHandle)
        GLES20.glDisableVertexAttribArray(aNormalHandle)
        GLES20.glDisableVertexAttribArray(aColorHandle)

        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glDepthMask(false)
        GLES20.glDepthFunc(GLES20.GL_LEQUAL)
        if (hasStencil) {
            GLES20.glEnable(GLES20.GL_STENCIL_TEST)
            GLES20.glStencilFunc(GLES20.GL_EQUAL, 0, 0xFF)
            GLES20.glStencilOp(GLES20.GL_KEEP, GLES20.GL_KEEP, GLES20.GL_INCR)
        }

        GLES20.glUseProgram(shadowCastProgram)
        GLES20.glUniformMatrix4fv(uScVpHandle, 1, false, vpMatrix, 0)
        GLES20.glUniform3f(uScSunDirHandle, sunDirX, sunDirY, sunDirZ)
        GLES20.glUniform1f(uScAlphaHandle, alphaBase)

        // 1. Real silhouette-shaped shadow of the player tractor, hood, mirrors & trailer on sloped road plane
        val sinH = sin(state.truckHeadingRad)
        val cosH = cos(state.truckHeadingRad)
        val sinP = sin(state.pitchRad)
        val cosP = cos(state.pitchRad)
        GLES20.glUniform3f(uScPlanePointHandle, state.worldX, state.worldY + 0.06f, state.worldZ)
        GLES20.glUniform3f(uScPlaneNormalHandle, sinH * sinP, cosP, cosH * sinP)

        setModelTransform(
            modelMatrix,
            state.worldX, state.worldY + state.engineVibY, state.worldZ,
            state.truckHeadingRad,
            state.pitchRad + state.engineVibPitchRad,
            state.rollRad + state.engineVibRollRad
        )
        drawMeshShadow(tractorMesh, modelMatrix)
        System.arraycopy(modelMatrix, 0, cabParentMatrix, 0, 16)
        drawMeshShadow(exteriorMirrorsMesh, cabParentMatrix)

        if (isEuroCoe) {
            val euroGrilleZ = if (truckSpec.hoodStyle == HoodStyle.EURO_COE_DAFO) 2.30f else 2.14f
            Matrix.translateM(childMatrixScratch, 0, cabParentMatrix, 0, 0f, 2.02f, euroGrilleZ)
            Matrix.rotateM(childMatrixScratch, 0, -state.hoodOpenAngleDeg, 1f, 0f, 0f)
        } else {
            Matrix.translateM(childMatrixScratch, 0, cabParentMatrix, 0, 0f, 1.08f, 2.94f)
            Matrix.rotateM(childMatrixScratch, 0, state.hoodOpenAngleDeg, 1f, 0f, 0f)
        }
        drawMeshShadow(truckHoodMesh, childMatrixScratch)

        val shTrX = if (state.trailerAttached) state.worldX - sinH * HighPolyGeom.HITCH_OFFSET_M * cosP else state.trailerWorldX
        val shTrY = if (state.trailerAttached) state.worldY + HighPolyGeom.HITCH_OFFSET_M * sinP else state.trailerWorldY
        val shTrZ = if (state.trailerAttached) state.worldZ - cosH * HighPolyGeom.HITCH_OFFSET_M * cosP else state.trailerWorldZ
        val trSinH = sin(state.trailerHeadingRad)
        val trCosH = cos(state.trailerHeadingRad)
        val trSinP = sin(state.trailerPitchRad)
        val trCosP = cos(state.trailerPitchRad)
        GLES20.glUniform3f(uScPlanePointHandle, shTrX, shTrY + 0.06f, shTrZ)
        GLES20.glUniform3f(uScPlaneNormalHandle, trSinH * trSinP, trCosP, trCosH * trSinP)
        setModelTransform(
            modelMatrix, shTrX, shTrY, shTrZ,
            state.trailerHeadingRad, state.trailerPitchRad,
            if (state.trailerAttached) state.trailerRollRad else 0f
        )
        drawMeshShadow(trailerMesh, modelMatrix)

        // 2. Real silhouette shadows of nearby AI traffic & articulated semi-trailers (dynamically trimmed on RAM pressure)
        if (ramPressureLevel < 2) {
            val maxCarDist = if (ramPressureLevel == 1) 62f else 90f
            val traffic = roadWorld.traffic
            for (i in traffic.indices) {
                val car = traffic[i]
                val near = if (car.yardState != 0) {
                    val dx = car.yardX - state.worldX
                    val dz = car.yardZ - state.worldZ
                    dx * dx + dz * dz <= maxCarDist * maxCarDist
                } else abs(car.s - truckS) <= maxCarDist
                if (!near) continue
                val cx: Float
                val cy: Float
                val cz: Float
                val slope: Float
                if (car.yardState != 0) {
                    cx = car.yardX; cy = car.yardY; cz = car.yardZ; slope = 0f
                } else {
                    roadWorld.sampleInto(car.s, carSampleScratch)
                    val rx = -cos(carSampleScratch.headingRad)
                    val rz = sin(carSampleScratch.headingRad)
                    cx = carSampleScratch.x + rx * car.laneOffset
                    cy = carSampleScratch.y
                    cz = carSampleScratch.z + rz * car.laneOffset
                    slope = -carSampleScratch.slopeRad
                }
                val mesh = trafficMeshes[car.type]?.getOrNull(car.colorIndex) ?: continue
                val cSinH = sin(car.headingRad)
                val cCosH = cos(car.headingRad)
                val cSinP = sin(slope)
                val cCosP = cos(slope)
                GLES20.glUniform3f(uScPlanePointHandle, cx, cy + 0.055f, cz)
                GLES20.glUniform3f(uScPlaneNormalHandle, cSinH * cSinP, cCosP, cCosH * cSinP)
                setModelTransform(modelMatrix, cx, cy + 0.04f + car.suspensionY, cz, car.headingRad, car.pitchRad, car.rollRad)
                drawMeshShadow(mesh, modelMatrix)

                if (car.type == TrafficVehicleType.TRAILER_TRUCK) {
                    val trMesh = trafficTrailerMeshes.getOrNull(car.colorIndex)
                    if (trMesh != null) {
                        val hx = cx - cSinH * 0.35f
                        val hz = cz - cCosH * 0.35f
                        setModelTransform(
                            modelMatrix,
                            hx, cy + 0.04f + car.suspensionY * 0.35f + car.trailerBounceY, hz,
                            car.headingRad + car.trailerYawOffsetRad,
                            car.trailerPitchRad,
                            car.trailerRollOffsetRad
                        )
                        drawMeshShadow(trMesh, modelMatrix)
                    }
                }
            }

            // 3. Real silhouette shadows of nearby trees, cacti, rocks, houses & buildings
            val maxPropShadowDist = if (ramPressureLevel == 1) 52f else minOf(drawDist * 0.36f, 82f)
            val maxPropShadowDistSq = maxPropShadowDist * maxPropShadowDist
            val maxPropShadows = if (ramPressureLevel == 1) 10 else 22
            var propShadowCount = 0
            GLES20.glUniform3f(uScPlaneNormalHandle, 0f, 1f, 0f)
            for (i in cachedProps.indices) {
                if (propShadowCount >= maxPropShadows) break
                val prop = cachedProps[i]
                val dx = prop.x - state.worldX
                val dz = prop.z - state.worldZ
                if (dx * dx + dz * dz > maxPropShadowDistSq) continue
                when (prop.kind) {
                    PropKind.PINE_TREE, PropKind.OAK_TREE, PropKind.PALM_TREE,
                    PropKind.CACTUS_SAGUARO, PropKind.ROCK_MESA,
                    PropKind.MEXICAN_HOUSE, PropKind.RANCH_BARN, PropKind.CITY_STOREFRONT,
                    PropKind.CITY_BUILDING, PropKind.PUEBLO_CHURCH, PropKind.COMPANY_WAREHOUSE,
                    PropKind.GAS_STATION, PropKind.TOLL_BOOTH -> {
                        val mesh = propMeshes[prop.kind] ?: continue
                        GLES20.glUniform3f(uScPlanePointHandle, prop.x, prop.y + 0.06f, prop.z)
                        setModelTransform(modelMatrix, prop.x, prop.y, prop.z, prop.yawRad, scale = prop.scale)
                        drawMeshShadow(mesh, modelMatrix)
                        propShadowCount++
                    }
                    else -> continue
                }
            }
        }

        GLES20.glDisableVertexAttribArray(aScPosHandle)
        if (hasStencil) {
            GLES20.glDisable(GLES20.GL_STENCIL_TEST)
        }
        GLES20.glDepthFunc(GLES20.GL_LESS)
        GLES20.glDepthMask(true)
        GLES20.glDisable(GLES20.GL_BLEND)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glUseProgram(program)
    }

    private fun drawMeshShadow(mesh: MeshData, mat: FloatArray) {
        if (mesh.vertexCount <= 0) return
        ensureVbo(mesh)
        GLES20.glUniformMatrix4fv(uScModelHandle, 1, false, mat, 0)
        val stride = 9 * 4
        if (mesh.vboId != 0) {
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, mesh.vboId)
            GLES20.glEnableVertexAttribArray(aScPosHandle)
            GLES20.glVertexAttribPointer(aScPosHandle, 3, GLES20.GL_FLOAT, false, stride, 0)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, mesh.vertexCount)
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        } else {
            val buf = mesh.vertexBuffer ?: return
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
            buf.position(0)
            GLES20.glEnableVertexAttribArray(aScPosHandle)
            GLES20.glVertexAttribPointer(aScPosHandle, 3, GLES20.GL_FLOAT, false, stride, buf)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, mesh.vertexCount)
        }
    }

    private fun drawRoadImperfections(truckS: Float, drawDist: Float) {
        val startS = (truckS - drawDist * 0.65f).coerceAtLeast(0f)
        val endS = (truckS + drawDist).coerceAtMost(roadWorld.totalLength)
        val items = roadWorld.imperfectionsInRange(startS, endS)
        for (i in items.indices) {
            val imp = items[i]
            val kind = when (imp.kind) {
                RoadImperfectionKind.POTHOLE -> PropKind.ROAD_POTHOLE
                RoadImperfectionKind.SAND_SPILL -> PropKind.ROAD_SAND_SPILL
                RoadImperfectionKind.ASPHALT_PATCH -> PropKind.ROAD_PATCH
                RoadImperfectionKind.OIL_STREAK -> PropKind.ROAD_OIL_STREAK
            }
            val mesh = propMeshes[kind] ?: continue
            setModelTransform(modelMatrix, imp.x, imp.y, imp.z, imp.yawRad, scale = imp.radius)
            drawMesh(mesh)
        }
    }

    private fun drawAccidentScenesAndCheckpoints(state: TruckSimulationState, truckS: Float, drawDist: Float) {
        val startS = (truckS - drawDist * 0.6f).coerceAtLeast(0f)
        val endS = (truckS + drawDist).coerceAtMost(roadWorld.totalLength)
        val strobeA = ((animFrames / 7L) % 2L) == 0L
        val amberOn = ((animFrames / 10L) % 2L) == 0L

        val patrolMesh = propMeshes[PropKind.PATROL_CAR]
        val ambulanceMesh = propMeshes[PropKind.AMBULANCE]
        val towMesh = propMeshes[PropKind.TOW_TRUCK]
        val coneMesh = propMeshes[PropKind.TRAFFIC_CONE]
        val triMesh = propMeshes[PropKind.WARNING_TRIANGLE]

        // Roadside multi-vehicle accident scenes
        val scenes = roadWorld.accidentsInRange(startS, endS)
        for (i in scenes.indices) {
            val acc = scenes[i]
            roadWorld.sampleInto(acc.s, carSampleScratch)
            val sinH = sin(carSampleScratch.headingRad)
            val cosH = cos(carSampleScratch.headingRad)
            val rx = -cosH; val rz = sinH
            val side = if (acc.sideLat >= 0f) 1f else -1f

            // Crashed civilian sedan angled slightly off-shoulder
            val crashedMesh = trafficMeshes[TrafficVehicleType.SEDAN]?.getOrNull(acc.crashedCarColorIdx)
            if (crashedMesh != null) {
                val cx = carSampleScratch.x + rx * acc.sideLat
                val cz = carSampleScratch.z + rz * acc.sideLat
                setModelTransform(modelMatrix, cx, carSampleScratch.y + 0.04f, cz, carSampleScratch.headingRad + 0.42f * side, rollRad = 0.06f * side)
                drawMesh(crashedMesh)
            }
            // Federal patrol car parked behind scene with alternating red/blue strobes
            if (acc.hasPatrol && patrolMesh != null) {
                val px = carSampleScratch.x + rx * (acc.sideLat + 0.2f * side) - sinH * 9.5f
                val pz = carSampleScratch.z + rz * (acc.sideLat + 0.2f * side) - cosH * 9.5f
                setModelTransform(modelMatrix, px, carSampleScratch.y + 0.04f, pz, carSampleScratch.headingRad - 0.22f * side)
                drawMesh(patrolMesh)
                System.arraycopy(modelMatrix, 0, carParentMatrix, 0, 16)
                Matrix.translateM(modelMatrix, 0, carParentMatrix, 0, if (strobeA) -0.40f else 0.40f, 1.72f, -0.05f)
                Matrix.scaleM(modelMatrix, 0, 1.35f, 1.25f, 1.35f)
                drawMesh(if (strobeA) redStrobeMesh else blueStrobeMesh)
            }
            // Yellow flatbed tow truck (grúa) ahead of scene
            if (acc.hasTowTruck && towMesh != null) {
                val tx = carSampleScratch.x + rx * acc.sideLat + sinH * 8.5f
                val tz = carSampleScratch.z + rz * acc.sideLat + cosH * 8.5f
                setModelTransform(modelMatrix, tx, carSampleScratch.y + 0.04f, tz, carSampleScratch.headingRad + 0.08f * side)
                drawMesh(towMesh)
                if (amberOn) {
                    System.arraycopy(modelMatrix, 0, carParentMatrix, 0, 16)
                    Matrix.translateM(modelMatrix, 0, carParentMatrix, 0, 0f, 2.38f, 1.15f)
                    Matrix.scaleM(modelMatrix, 0, 1.6f, 1.1f, 1.3f)
                    drawMesh(blinkerLightMesh)
                }
            }
            // Ambulance on severe accidents
            if (acc.hasAmbulance && ambulanceMesh != null) {
                val ax = carSampleScratch.x + rx * (acc.sideLat + 2.4f * side) + sinH * 1.5f
                val az = carSampleScratch.z + rz * (acc.sideLat + 2.4f * side) + cosH * 1.5f
                setModelTransform(modelMatrix, ax, carSampleScratch.y + 0.04f, az, carSampleScratch.headingRad + 0.14f * side)
                drawMesh(ambulanceMesh)
                if (!strobeA) {
                    System.arraycopy(modelMatrix, 0, carParentMatrix, 0, 16)
                    Matrix.translateM(modelMatrix, 0, carParentMatrix, 0, 0f, 2.94f, 0.55f)
                    Matrix.scaleM(modelMatrix, 0, 1.7f, 1.2f, 1.4f)
                    drawMesh(redStrobeMesh)
                }
            }
            // Orange cones & red warning triangle trailing back
            if (coneMesh != null) {
                for (cIdx in 0 until 4) {
                    val distBack = 14f + cIdx * 5.2f
                    val coneLat = acc.sideLat - (1.8f - cIdx * 0.45f) * side
                    setModelTransform(
                        modelMatrix,
                        carSampleScratch.x + rx * coneLat - sinH * distBack,
                        carSampleScratch.y + 0.04f,
                        carSampleScratch.z + rz * coneLat - cosH * distBack,
                        0f
                    )
                    drawMesh(coneMesh)
                }
            }
            if (triMesh != null) {
                setModelTransform(
                    modelMatrix,
                    carSampleScratch.x + rx * (acc.sideLat - 1.5f * side) - sinH * 36f,
                    carSampleScratch.y + 0.04f,
                    carSampleScratch.z + rz * (acc.sideLat - 1.5f * side) - cosH * 36f,
                    carSampleScratch.headingRad
                )
                drawMesh(triMesh)
            }
        }

        // Federal police speed checkpoints
        if (patrolMesh != null) {
            val checkpoints = roadWorld.checkpointsInRange(startS, endS)
            for (i in checkpoints.indices) {
                val cp = checkpoints[i]
                roadWorld.sampleInto(cp.s, carSampleScratch)
                val sinH = sin(carSampleScratch.headingRad)
                val cosH = cos(carSampleScratch.headingRad)
                val rx = -cosH; val rz = sinH
                val side = if (cp.sideLat >= 0f) 1f else -1f
                setModelTransform(
                    modelMatrix,
                    carSampleScratch.x + rx * cp.sideLat,
                    carSampleScratch.y + 0.04f,
                    carSampleScratch.z + rz * cp.sideLat,
                    carSampleScratch.headingRad + 0.32f * side
                )
                drawMesh(patrolMesh)
                System.arraycopy(modelMatrix, 0, carParentMatrix, 0, 16)
                Matrix.translateM(modelMatrix, 0, carParentMatrix, 0, if (strobeA) -0.40f else 0.40f, 1.72f, -0.05f)
                Matrix.scaleM(modelMatrix, 0, 1.45f, 1.3f, 1.45f)
                drawMesh(if (strobeA) redStrobeMesh else blueStrobeMesh)
                if (coneMesh != null) {
                    for (k in 0 until 2) {
                        val db = 5.5f + k * 4.5f
                        setModelTransform(
                            modelMatrix,
                            carSampleScratch.x + rx * (cp.sideLat - 1.2f * side) - sinH * db,
                            carSampleScratch.y + 0.04f,
                            carSampleScratch.z + rz * (cp.sideLat - 1.2f * side) - cosH * db,
                            0f
                        )
                        drawMesh(coneMesh)
                    }
                }
            }
        }
    }

    private fun drawTollBarrierArms(state: TruckSimulationState, truckS: Float, drawDist: Float) {
        val plazas = roadWorld.tollPlazas
        if (plazas.isEmpty()) return
        val liftDeg = (state.tollBarrierLiftFrac.coerceIn(0f, 1f)) * 78f
        for (i in plazas.indices) {
            val plaza = plazas[i]
            if (abs(plaza.s - truckS) > drawDist) continue
            roadWorld.sampleInto(plaza.s, carSampleScratch)
            val sinH = sin(carSampleScratch.headingRad)
            val cosH = cos(carSampleScratch.headingRad)
            val rx = -cosH; val rz = sinH
            val nearThisPlaza = abs(plaza.s - truckS) < 34f
            val armLift = if (nearThisPlaza) liftDeg else 0f
            // Draw barrier arm for northbound & southbound lanes
            for (dir in listOf(-1f, 1f)) {
                val lat = dir * 3.8f
                val zOff = dir * 2.8f
                val bx = carSampleScratch.x + rx * lat + sinH * zOff
                val bz = carSampleScratch.z + rz * lat + cosH * zOff
                val by = carSampleScratch.y + 1.05f
                setModelTransform(childMatrixScratch, bx, by, bz, carSampleScratch.headingRad)
                Matrix.rotateM(childMatrixScratch, 0, armLift, 0f, 0f, 1f)
                System.arraycopy(childMatrixScratch, 0, modelMatrix, 0, 16)
                drawMesh(tollBarrierArmMesh)
            }
        }
    }

    private fun drawFunctionalRoadSigns(state: TruckSimulationState, truckS: Float, drawDist: Float) {
        val buf = dashQuadBuf ?: return
        val startS = (truckS - 60f).coerceAtLeast(0f)
        val endS = (truckS + drawDist * 0.72f).coerceAtMost(roadWorld.totalLength)
        val signs = roadWorld.roadSignsInRange(startS, endS)
        if (signs.isEmpty()) return

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        GLES20.glDisableVertexAttribArray(aPosHandle)
        GLES20.glDisableVertexAttribArray(aNormalHandle)
        GLES20.glDisableVertexAttribArray(aColorHandle)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glUseProgram(mirrorProgram)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glUniform1i(uMirrorTexHandle, 0)

        for (i in signs.indices) {
            val sign = signs[i]
            val texId = signTextureCache.getOrCreateTexture(sign)
            val boardW = if (sign.signType == 0 || sign.signType == 3) 4.4f else 2.2f
            val boardH = if (sign.signType == 0 || sign.signType == 3) 2.2f else 1.55f
            val boardY = sign.y + if (sign.signType == 0) 4.35f else 3.35f
            setModelTransform(childMatrixScratch, sign.x, boardY, sign.z, sign.yawRad)
            Matrix.scaleM(childMatrixScratch, 0, boardW, boardH, 1f)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, childMatrixScratch, 0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
            GLES20.glUniformMatrix4fv(uMirrorMvpHandle, 1, false, mvpMatrix, 0)

            buf.position(0)
            GLES20.glEnableVertexAttribArray(aMirrorPosHandle)
            GLES20.glVertexAttribPointer(aMirrorPosHandle, 3, GLES20.GL_FLOAT, false, 20, buf)
            buf.position(3)
            GLES20.glEnableVertexAttribArray(aMirrorUvHandle)
            GLES20.glVertexAttribPointer(aMirrorUvHandle, 2, GLES20.GL_FLOAT, false, 20, buf)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 6)
        }

        GLES20.glDisableVertexAttribArray(aMirrorPosHandle)
        GLES20.glDisableVertexAttribArray(aMirrorUvHandle)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glUseProgram(program)
    }

    private fun drawCabPedals(cabBase: FloatArray, state: TruckSimulationState) {
        // Negative rotation around +X pushes the bottom of each hanging pedal forward (+Z) toward the firewall
        Matrix.translateM(childMatrixScratch, 0, cabBase, 0, 0.62f, 1.66f, 0.84f)
        Matrix.rotateM(childMatrixScratch, 0, -state.clutchInput * 26f, 1f, 0f, 0f)
        System.arraycopy(childMatrixScratch, 0, modelMatrix, 0, 16)
        drawMesh(cabPedalMesh)

        Matrix.translateM(childMatrixScratch, 0, cabBase, 0, 0.48f, 1.66f, 0.84f)
        Matrix.rotateM(childMatrixScratch, 0, -state.brakeInput * 26f, 1f, 0f, 0f)
        System.arraycopy(childMatrixScratch, 0, modelMatrix, 0, 16)
        drawMesh(cabPedalMesh)

        Matrix.translateM(childMatrixScratch, 0, cabBase, 0, 0.34f, 1.66f, 0.84f)
        Matrix.rotateM(childMatrixScratch, 0, -state.throttleInput * 26f, 1f, 0f, 0f)
        System.arraycopy(childMatrixScratch, 0, modelMatrix, 0, 16)
        drawMesh(cabGasPedalMesh)
    }

    private fun drawCabDriverHands(cabBase: FloatArray, state: TruckSimulationState, wheelRotDeg: Float) {
        val nowNs = System.nanoTime()
        val dt = ((nowNs - lastHandAnimNs) / 1_000_000_000f).coerceIn(0.004f, 0.06f)
        lastHandAnimNs = nowNs
        val blendRate = 1f - kotlin.math.exp(-dt * 12f)

        val rotRad = Math.toRadians(wheelRotDeg.toDouble()).toFloat()
        val wheelX = 0.48f
        val wheelY = 2.09f
        val wheelZ = 0.64f
        val rimR = 0.228f

        // Left hand target: enlarged steering wheel rim (+58 deg forward tilt: cos=0.530, sin=0.848)
        val leftAngle = rotRad + 0.15f
        var tgtLhX = wheelX + cos(leftAngle) * rimR
        var tgtLhY = wheelY + sin(leftAngle) * rimR * 0.530f
        var tgtLhZ = wheelZ + sin(leftAngle) * rimR * 0.848f
        var tgtLhPitch = -28f
        var tgtLhYaw = -16f

        val doorBlend = (state.doorHandTimer / 0.36f).coerceIn(0f, 1f)
        val hornBlend = (state.hornHandTimer / 0.25f).coerceIn(0f, 1f)
        val stalkBlend = (state.leftStalkHandTimer / 0.26f).coerceIn(0f, 1f)
        when {
            doorBlend > 0.04f -> {
                tgtLhX = 0.96f; tgtLhY = 1.98f; tgtLhZ = 0.42f
                tgtLhPitch = -6f; tgtLhYaw = -36f
            }
            hornBlend > 0.04f -> {
                tgtLhX = 0.88f; tgtLhY = 2.66f; tgtLhZ = 0.56f
                tgtLhPitch = 28f; tgtLhYaw = -22f
            }
            stalkBlend > 0.04f -> {
                tgtLhX = 0.68f; tgtLhY = 1.99f; tgtLhZ = 0.69f
                tgtLhPitch = -10f; tgtLhYaw = -24f
            }
        }

        smoothLhX += (tgtLhX - smoothLhX) * blendRate
        smoothLhY += (tgtLhY - smoothLhY) * blendRate
        smoothLhZ += (tgtLhZ - smoothLhZ) * blendRate
        smoothLhPitch += (tgtLhPitch - smoothLhPitch) * blendRate
        smoothLhYaw += (tgtLhYaw - smoothLhYaw) * blendRate

        Matrix.translateM(childMatrixScratch, 0, cabBase, 0, smoothLhX, smoothLhY, smoothLhZ)
        Matrix.rotateM(childMatrixScratch, 0, smoothLhPitch, 1f, 0f, 0f)
        Matrix.rotateM(childMatrixScratch, 0, smoothLhYaw, 0f, 1f, 0f)
        System.arraycopy(childMatrixScratch, 0, modelMatrix, 0, 16)
        drawMesh(driverArmMesh)

        // Right hand target: enlarged steering wheel rim, H-pattern gear shifter, or right dash switches
        val rightAngle = rotRad + PI.toFloat() - 0.15f
        var tgtRhX = wheelX + cos(rightAngle) * rimR
        var tgtRhY = wheelY + sin(rightAngle) * rimR * 0.530f
        var tgtRhZ = wheelZ + sin(rightAngle) * rimR * 0.848f
        var tgtRhPitch = -28f
        var tgtRhYaw = 18f

        // 3-stage right-hand shift animation matched strictly to physics shifter gating (0.90->0.68 reach, 0.68->0.30 grip & slide lever, 0.30->0.00 return)
        val st = state.shiftHandActiveTimer
        val shiftBlend = when {
            st >= 0.68f -> ((0.90f - st) / 0.22f).coerceIn(0f, 1f)
            st >= 0.30f -> 1f
            st > 0f -> (st / 0.30f).coerceIn(0f, 1f)
            else -> 0f
        }
        val switchBlend = (state.rightSwitchHandTimer / 0.26f).coerceIn(0f, 1f)
        val radioBlend = (state.radioHandTimer / 0.26f).coerceIn(0f, 1f)
        when {
            shiftBlend > 0.04f -> {
                val shiftX = 0.04f + state.shifterRollDeg * 0.0045f
                val shiftY = 1.98f
                val shiftZ = 0.46f + state.shifterPitchDeg * 0.0045f
                tgtRhX += (shiftX - tgtRhX) * shiftBlend
                tgtRhY += (shiftY - tgtRhY) * shiftBlend
                tgtRhZ += (shiftZ - tgtRhZ) * shiftBlend
                tgtRhPitch = -18f - shiftBlend * 12f
                tgtRhYaw = 18f + shiftBlend * 24f
            }
            radioBlend > 0.04f -> {
                // Reach smoothly directly to the cab stereo / CB radio controls (-0.22, 2.18, 0.82)
                tgtRhX = -0.20f; tgtRhY = 2.17f; tgtRhZ = 0.79f
                tgtRhPitch = -2f; tgtRhYaw = 36f
            }
            switchBlend > 0.04f -> {
                tgtRhX = 0.14f; tgtRhY = 2.19f; tgtRhZ = 0.80f
                tgtRhPitch = -4f; tgtRhYaw = 30f
            }
        }

        smoothRhX += (tgtRhX - smoothRhX) * blendRate
        smoothRhY += (tgtRhY - smoothRhY) * blendRate
        smoothRhZ += (tgtRhZ - smoothRhZ) * blendRate
        smoothRhPitch += (tgtRhPitch - smoothRhPitch) * blendRate
        smoothRhYaw += (tgtRhYaw - smoothRhYaw) * blendRate

        Matrix.translateM(childMatrixScratch, 0, cabBase, 0, smoothRhX, smoothRhY, smoothRhZ)
        Matrix.rotateM(childMatrixScratch, 0, smoothRhPitch, 1f, 0f, 0f)
        Matrix.rotateM(childMatrixScratch, 0, smoothRhYaw, 0f, 1f, 0f)
        System.arraycopy(childMatrixScratch, 0, modelMatrix, 0, 16)
        drawMesh(driverRightArmMesh)
    }

    private fun drawExhaustSmoke() {
        val buf = smokeQuadBuf ?: return
        if (smokeProgram == 0) return

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        GLES20.glDisableVertexAttribArray(aPosHandle)
        GLES20.glDisableVertexAttribArray(aNormalHandle)
        GLES20.glDisableVertexAttribArray(aColorHandle)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glDepthMask(false)

        GLES20.glUseProgram(smokeProgram)
        buf.position(0)
        GLES20.glEnableVertexAttribArray(aSmokePosHandle)
        GLES20.glVertexAttribPointer(aSmokePosHandle, 3, GLES20.GL_FLOAT, false, 20, buf)
        buf.position(3)
        GLES20.glEnableVertexAttribArray(aSmokeUvHandle)
        GLES20.glVertexAttribPointer(aSmokeUvHandle, 2, GLES20.GL_FLOAT, false, 20, buf)

        renderSmokePool(smokeSystem.puffs)
        renderSmokePool(smokeSystem.trafficPuffs)

        GLES20.glDisableVertexAttribArray(aSmokePosHandle)
        GLES20.glDisableVertexAttribArray(aSmokeUvHandle)
        GLES20.glDepthMask(true)
        GLES20.glDisable(GLES20.GL_BLEND)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glUseProgram(program)
    }

    private fun renderSmokePool(puffs: Array<ExhaustSmokeSystem.Puff>) {
        for (i in puffs.indices) {
            val p = puffs[i]
            if (!p.alive) continue
            val t = (p.age / p.life).coerceIn(0f, 1f)
            val fade = (1f - t) * (1f - t) * p.alpha
            if (fade <= 0.01f) continue
            // Blend color smoothly from white/light gray (idle) -> thick dark black diesel soot (throttle/load)!
            val gray = 0.88f * (1f - p.blackness) + 0.07f * p.blackness
            val r = gray
            val g = gray * (1f - p.blackness * 0.04f)
            val b = (gray + 0.03f * (1f - p.blackness)).coerceAtMost(1f)
            val dx = camEyeX - p.x
            val dz = camEyeZ - p.z
            val billYaw = atan2(dx, dz)

            setModelTransform(childMatrixScratch, p.x, p.y, p.z, billYaw, scale = p.size)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, childMatrixScratch, 0)
            GLES20.glUniformMatrix4fv(uSmokeMvpHandle, 1, false, mvpMatrix, 0)
            GLES20.glUniform4f(uSmokeColorHandle, r, g, b, fade)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 6)
        }
    }

    private fun drawTrafficVehicles(state: TruckSimulationState, drawDist: Float, truckS: Float) {
        val traffic = roadWorld.traffic
        val isNightOrDusk = state.timeOfDay > 0.66f || state.timeOfDay < 0.24f || state.rainIntensity > 0.35f
        for (i in traffic.indices) {
            val car = traffic[i]
            val visible = if (car.yardState != 0) {
                val dx = car.yardX - state.worldX
                val dz = car.yardZ - state.worldZ
                dx * dx + dz * dz <= (drawDist + 60f) * (drawDist + 60f)
            } else {
                abs(car.s - truckS) <= drawDist
            }
            if (visible) {
                val cx: Float
                val baseY: Float
                val cz: Float
                if (car.yardState != 0) {
                    cx = car.yardX
                    baseY = car.yardY
                    cz = car.yardZ
                } else {
                    roadWorld.sampleInto(car.s, carSampleScratch)
                    val rx = -cos(carSampleScratch.headingRad)
                    val rz = sin(carSampleScratch.headingRad)
                    cx = carSampleScratch.x + rx * car.laneOffset
                    baseY = carSampleScratch.y
                    cz = carSampleScratch.z + rz * car.laneOffset
                }
                val cy = baseY + 0.04f + car.suspensionY
                val mesh = trafficMeshes[car.type]?.getOrNull(car.colorIndex) ?: continue
                setModelTransform(modelMatrix, cx, cy, cz, car.headingRad, car.pitchRad, car.rollRad)
                drawMesh(mesh)
                System.arraycopy(modelMatrix, 0, carParentMatrix, 0, 16)

                // Separate physically articulated, swaying & bouncing semi-trailer behind every AI TRAILER_TRUCK
                if (car.type == TrafficVehicleType.TRAILER_TRUCK) {
                    if (exhaustSmokeEnabled && !isPaused) {
                        val dxCam = cx - state.worldX
                        val dzCam = cz - state.worldZ
                        if (dxCam * dxCam + dzCam * dzCam < 95f * 95f) {
                            smokeSystem.emitTrafficSemi(
                                slotKey = i,
                                dt = lastSmokeDt,
                                truckX = cx,
                                truckY = cy,
                                truckZ = cz,
                                headingRad = car.headingRad,
                                speedMs = car.speedMs,
                                isClimbingOrFast = car.speedMs > 16f || abs(car.pitchRad) > 0.025f
                            )
                        }
                    }
                    val trMesh = trafficTrailerMeshes.getOrNull(car.colorIndex)
                    if (trMesh != null) {
                        val hitchX = cx - sin(car.headingRad) * 0.35f
                        val hitchZ = cz - cos(car.headingRad) * 0.35f
                        val hitchY = baseY + 0.04f + car.suspensionY * 0.35f + car.trailerBounceY
                        setModelTransform(
                            modelMatrix,
                            hitchX, hitchY, hitchZ,
                            car.headingRad + car.trailerYawOffsetRad,
                            car.trailerPitchRad,
                            car.trailerRollOffsetRad
                        )
                        drawMesh(trMesh)
                        // Trailer's own matrix becomes parent for rear taillights, brake lights, reverse lights & blinkers
                        System.arraycopy(modelMatrix, 0, carParentMatrix, 0, 16)
                    }
                }

                // Every AI vehicle displays its own headlights, taillights, brake lights, reverse lights & blinkers!
                val frontZ = when (car.type) {
                    TrafficVehicleType.SEDAN -> 2.12f
                    TrafficVehicleType.PICKUP -> 2.34f
                    TrafficVehicleType.COACH_BUS -> 5.24f
                    TrafficVehicleType.TRAILER_TRUCK -> 4.22f
                }
                val headY = if (car.type == TrafficVehicleType.SEDAN) 0.64f else 0.96f
                val headX = if (car.type == TrafficVehicleType.SEDAN) 0.62f else 0.80f
                val rearZ = when (car.type) {
                    TrafficVehicleType.SEDAN -> -2.10f
                    TrafficVehicleType.PICKUP -> -2.42f
                    TrafficVehicleType.COACH_BUS -> -5.28f
                    TrafficVehicleType.TRAILER_TRUCK -> -8.64f
                }
                val lightY = if (car.type == TrafficVehicleType.SEDAN) 0.70f else 1.12f

                if (isNightOrDusk) {
                    GLES20.glUniform1f(uEmissiveHandle, 1.0f)
                    setModelTransform(modelMatrix, cx, cy, cz, car.headingRad, car.pitchRad, car.rollRad)
                    System.arraycopy(modelMatrix, 0, tempMat, 0, 16)
                    for (side in headSides) {
                        Matrix.translateM(modelMatrix, 0, tempMat, 0, side * headX, headY, frontZ - 0.02f)
                        Matrix.scaleM(modelMatrix, 0, 0.88f, 0.72f, 0.85f)
                        drawMesh(whiteLightMesh)
                    }
                }
                if (isNightOrDusk || car.isBraking) {
                    GLES20.glUniform1f(uEmissiveHandle, if (car.isBraking) 1.0f else 0.36f)
                    val bScale = if (car.isBraking) 0.92f else 0.72f
                    for (side in tailSides) {
                        Matrix.translateM(modelMatrix, 0, carParentMatrix, 0, side * 0.72f, lightY, rearZ + 0.01f)
                        Matrix.scaleM(modelMatrix, 0, bScale, bScale * 0.82f, 0.85f)
                        drawMesh(brakeLightMesh)
                    }
                }
                GLES20.glUniform1f(uEmissiveHandle, 1.0f)
                if (car.isReversing) {
                    for (side in tailSides) {
                        Matrix.translateM(modelMatrix, 0, carParentMatrix, 0, side * 0.42f, lightY - 0.14f, rearZ + 0.01f)
                        Matrix.scaleM(modelMatrix, 0, 0.68f, 0.65f, 0.80f)
                        drawMesh(whiteLightMesh)
                    }
                }
                if (car.blinkerLeft && state.blinkerLit) {
                    Matrix.translateM(modelMatrix, 0, carParentMatrix, 0, 0.92f, lightY + 0.16f, rearZ + 0.01f)
                    Matrix.scaleM(modelMatrix, 0, 0.65f, 0.65f, 0.80f)
                    drawMesh(blinkerLightMesh)
                }
                if (car.blinkerRight && state.blinkerLit) {
                    Matrix.translateM(modelMatrix, 0, carParentMatrix, 0, -0.92f, lightY + 0.16f, rearZ + 0.01f)
                    Matrix.scaleM(modelMatrix, 0, 0.65f, 0.65f, 0.80f)
                    drawMesh(blinkerLightMesh)
                }
            }
        }
    }

    private fun setupCamera(state: TruckSimulationState) {
        val sinH = sin(state.truckHeadingRad)
        val cosH = cos(state.truckHeadingRad)
        val leftX = cosH
        val leftZ = -sinH

        // 1. Animated 3D Camarote Sleep Choreography
        if (state.sleepPhase != SleepPhase.NONE) {
            val p = state.sleepProgress
            val ease = p * p * (3f - 2f * p)
            var localX = 0.48f
            var localY = 2.54f
            var localZ = 0.18f
            var yawOffsetDeg = 0f
            var pitchDeg = -8f
            var rollDeg = 0f

            when (state.sleepPhase) {
                SleepPhase.STANDING_UP -> {
                    localX = 0.48f - ease * 0.42f
                    localY = 2.54f + ease * 0.22f
                    localZ = 0.18f - ease * 0.92f
                    yawOffsetDeg = ease * 165f
                    pitchDeg = -8f + ease * 4f
                }
                SleepPhase.LYING_DOWN -> {
                    localX = 0.06f - ease * 0.68f
                    localY = 2.76f - ease * 0.82f
                    localZ = -0.74f - ease * 0.60f
                    yawOffsetDeg = 165f - ease * 45f
                    pitchDeg = -4f - ease * 16f
                    rollDeg = -ease * 56f
                }
                SleepPhase.SLEEPING -> {
                    localX = -0.62f; localY = 1.94f; localZ = -1.34f
                    yawOffsetDeg = 120f; pitchDeg = -20f; rollDeg = -56f
                }
                SleepPhase.WAKING_UP -> {
                    localX = -0.62f + ease * 0.68f
                    localY = 1.94f + ease * 0.80f
                    localZ = -1.34f + ease * 0.60f
                    yawOffsetDeg = 120f + ease * 45f
                    pitchDeg = -20f + ease * 16f
                    rollDeg = -56f + ease * 56f
                }
                SleepPhase.SITTING_BACK -> {
                    localX = 0.06f + ease * 0.42f
                    localY = 2.74f - ease * 0.20f
                    localZ = -0.74f + ease * 0.92f
                    yawOffsetDeg = 165f * (1f - ease)
                    pitchDeg = -4f - ease * 4f
                }
                SleepPhase.NONE -> Unit
            }

            val eyeX = state.worldX + leftX * localX + sinH * localZ
            val eyeY = state.worldY + localY
            val eyeZ = state.worldZ + leftZ * localX + cosH * localZ
            val lookYaw = state.truckHeadingRad - Math.toRadians(yawOffsetDeg.toDouble()).toFloat()
            val lookPitch = Math.toRadians(pitchDeg.toDouble()).toFloat()
            val targetX = eyeX + sin(lookYaw) * cos(lookPitch) * 10f
            val targetY = eyeY + sin(lookPitch) * 10f
            val targetZ = eyeZ + cos(lookYaw) * cos(lookPitch) * 10f
            camEyeX = eyeX; camEyeY = eyeY; camEyeZ = eyeZ
            Matrix.setLookAtM(tempMat, 0, eyeX, eyeY, eyeZ, targetX, targetY, targetZ, 0f, 1f, 0f)
            if (abs(rollDeg) > 0.1f) {
                Matrix.setRotateM(rollMatScratch, 0, rollDeg, 0f, 0f, 1f)
                Matrix.multiplyMM(viewMatrix, 0, rollMatScratch, 0, tempMat, 0)
            } else {
                System.arraycopy(tempMat, 0, viewMatrix, 0, 16)
            }
            return
        }

        // 2. Animated Door Exit / Ground Walk-Around Inspection / Enter Truck
        if (state.walkPhase != WalkPhase.INSIDE_CAB) {
            val p = state.walkProgress
            val ease = p * p * (3f - 2f * p)
            var localLeft = state.walkerOffsetLeft
            var localY = 1.72f
            var localFwd = state.walkerOffsetForward
            var lookYawDeg = cabLookYawDeg
            var lookPitchDeg = cabLookPitchDeg

            when (state.walkPhase) {
                WalkPhase.OPENING_DOOR_EXIT -> {
                    localLeft = state.walkerOffsetLeft
                    localY = 2.54f
                    localFwd = state.walkerOffsetForward
                    lookYawDeg = -ease * 72f // Turn head left toward opening door
                    lookPitchDeg = -8f
                }
                WalkPhase.STEPPING_OUT -> {
                    val exitT = (p / 0.72f).coerceIn(0f, 1f)
                    val exitEase = exitT * exitT * (3f - 2f * exitT)
                    localLeft = state.walkerOffsetLeft
                    localY = 2.54f - exitEase * 0.82f
                    localFwd = state.walkerOffsetForward
                    // Look outward exiting, then turn smoothly toward the truck cab as the door shuts
                    lookYawDeg = if (p < 0.65f) {
                        -72f * (1f - (p / 0.65f) * 0.55f)
                    } else {
                        val turnT = ((p - 0.65f) / 0.35f).coerceIn(0f, 1f)
                        val turnEase = turnT * turnT * (3f - 2f * turnT)
                        -32.4f + turnEase * 116.4f
                    }
                    lookPitchDeg = -6f + exitEase * 2f
                }
                WalkPhase.WALKING_INSPECT -> {
                    localLeft = state.walkerOffsetLeft
                    localY = 1.72f
                    localFwd = state.walkerOffsetForward
                }
                WalkPhase.OPENING_DOOR_ENTER -> {
                    localLeft = state.walkerOffsetLeft
                    localY = 1.72f
                    localFwd = state.walkerOffsetForward
                    // Stand outside behind the swinging door facing RIGHT INTO the driver cab!
                    lookYawDeg = 76f + ease * 8f
                    lookPitchDeg = -2f + ease * 6f
                }
                WalkPhase.STEPPING_IN -> {
                    localLeft = state.walkerOffsetLeft
                    localY = 1.72f + ease * 0.82f
                    localFwd = state.walkerOffsetForward
                    // Keep looking INTO the cab toward the steering wheel & seat while climbing up
                    lookYawDeg = 84f * (1f - ease)
                    lookPitchDeg = 4f - ease * 12f
                }
                WalkPhase.CLOSING_DOOR_ENTER -> {
                    localLeft = state.walkerOffsetLeft
                    localY = 2.54f
                    localFwd = state.walkerOffsetForward
                    // Glance left briefly pulling door shut, then look straight ahead
                    val glance = kotlin.math.sin(ease * PI.toFloat())
                    lookYawDeg = -glance * 46f
                    lookPitchDeg = -8f
                }
                WalkPhase.INSIDE_CAB -> Unit
            }

            var eyeX = state.worldX + leftX * localLeft + sinH * localFwd
            var eyeY = state.worldY + localY
            var eyeZ = state.worldZ + leftZ * localLeft + cosH * localFwd
            // Keep walking and door-transition cameras mathematically clear of the open door & body
            when (state.walkPhase) {
                WalkPhase.WALKING_INSPECT -> {
                    val safe = pushCameraOutsideRig(eyeX, eyeY, eyeZ, state, margin = 0.45f)
                    eyeX = safe[0]; eyeY = safe[1]; eyeZ = safe[2]
                }
                WalkPhase.OPENING_DOOR_ENTER, WalkPhase.STEPPING_OUT, WalkPhase.STEPPING_IN -> {
                    if (state.doorOpenAngleDeg > 1.0f) {
                        val safeDoor = pushOutsideOpenDoor(eyeX, eyeY, eyeZ, state, margin = 0.30f)
                        eyeX = safeDoor[0]; eyeY = safeDoor[1]; eyeZ = safeDoor[2]
                    }
                }
                else -> Unit
            }
            val lookYaw = state.truckHeadingRad - Math.toRadians(lookYawDeg.toDouble()).toFloat()
            val lookPitch = Math.toRadians(lookPitchDeg.toDouble()).toFloat()
            val targetX = eyeX + sin(lookYaw) * cos(lookPitch) * 10f
            val targetY = eyeY + sin(lookPitch) * 10f
            val targetZ = eyeZ + cos(lookYaw) * cos(lookPitch) * 10f
            camEyeX = eyeX; camEyeY = eyeY; camEyeZ = eyeZ
            Matrix.setLookAtM(viewMatrix, 0, eyeX, eyeY, eyeZ, targetX, targetY, targetZ, 0f, 1f, 0f)
            return
        }

        // 3. Driving Cameras (including FREE_ORBIT with zoom & anti-clipping!)
        when (cameraMode) {
            CameraMode.CAB_DRIVER -> {
                val eyeX = state.worldX + leftX * 0.48f + sinH * 0.18f
                val eyeY = state.worldY + state.engineVibY * 0.90f + 2.54f
                val eyeZ = state.worldZ + leftZ * 0.48f + cosH * 0.18f
                val safeYaw = cabLookYawDeg.coerceIn(-115f, 115f)
                val safePitch = cabLookPitchDeg.coerceIn(-32f, 28f)
                val lookYaw = state.truckHeadingRad - Math.toRadians(safeYaw.toDouble()).toFloat()
                val lookPitch = Math.toRadians(safePitch.toDouble()).toFloat() - 0.185f + state.engineVibPitchRad * 0.65f
                val targetX = eyeX + sin(lookYaw) * cos(lookPitch) * 12f
                val targetY = eyeY + sin(lookPitch) * 12f
                val targetZ = eyeZ + cos(lookYaw) * cos(lookPitch) * 12f
                camEyeX = eyeX; camEyeY = eyeY; camEyeZ = eyeZ
                val totalRoll = state.rollRad + state.engineVibRollRad * 0.85f
                val rollSin = sin(-totalRoll)
                val rollCos = cos(totalRoll)
                Matrix.setLookAtM(viewMatrix, 0, eyeX, eyeY, eyeZ, targetX, targetY, targetZ, leftX * rollSin, rollCos, leftZ * rollSin)
            }
            CameraMode.CAB_SLEEPER -> {
                val eyeX = state.worldX - leftX * 0.12f - sinH * 1.15f
                val eyeY = state.worldY + state.engineVibY * 0.90f + 2.42f
                val eyeZ = state.worldZ - leftZ * 0.12f - cosH * 1.15f
                val lookYaw = state.truckHeadingRad - Math.toRadians(cabLookYawDeg.toDouble()).toFloat()
                val lookPitch = Math.toRadians(cabLookPitchDeg.coerceIn(-35f, 30f).toDouble()).toFloat() - 0.06f + state.engineVibPitchRad * 0.60f
                val targetX = eyeX + sin(lookYaw) * cos(lookPitch) * 10f
                val targetY = eyeY + sin(lookPitch) * 10f
                val targetZ = eyeZ + cos(lookYaw) * cos(lookPitch) * 10f
                camEyeX = eyeX; camEyeY = eyeY; camEyeZ = eyeZ
                val totalRoll = state.rollRad + state.engineVibRollRad * 0.80f
                val rollSin = sin(-totalRoll)
                val rollCos = cos(totalRoll)
                Matrix.setLookAtM(viewMatrix, 0, eyeX, eyeY, eyeZ, targetX, targetY, targetZ, leftX * rollSin, rollCos, leftZ * rollSin)
            }
            CameraMode.EXTERIOR_CHASE -> {
                val orbitYaw = state.truckHeadingRad - Math.toRadians(cabLookYawDeg.toDouble()).toFloat()
                val dist = (20.5f * freeCamZoom).coerceIn(11.5f, 44f)
                val rawX = state.worldX - sin(orbitYaw) * dist
                val rawY = state.worldY + (6.8f * freeCamZoom).coerceIn(3.6f, 15f) + (cabLookPitchDeg * 0.08f).coerceIn(-2.0f, 4.5f)
                val rawZ = state.worldZ - cos(orbitYaw) * dist
                val safe = pushCameraOutsideRig(rawX, rawY, rawZ, state, margin = 0.85f)
                val targetX = state.worldX + sinH * 4f
                val targetY = state.worldY + 2.1f
                val targetZ = state.worldZ + cosH * 4f
                camEyeX = safe[0]; camEyeY = safe[1]; camEyeZ = safe[2]
                Matrix.setLookAtM(viewMatrix, 0, camEyeX, camEyeY, camEyeZ, targetX, targetY, targetZ, 0f, 1f, 0f)
            }
            CameraMode.FREE_ORBIT -> {
                val orbitYaw = state.truckHeadingRad - Math.toRadians((cabLookYawDeg + 38f).toDouble()).toFloat()
                val pitchRad = Math.toRadians((cabLookPitchDeg + 14f).coerceIn(-6f, 65f).toDouble()).toFloat()
                val dist = (15.5f * freeCamZoom).coerceIn(8.2f, 46f)
                val pivotX = state.worldX - sinH * 2.2f
                val pivotY = state.worldY + 2.2f
                val pivotZ = state.worldZ - cosH * 2.2f
                val rawX = pivotX - sin(orbitYaw) * cos(pitchRad) * dist
                val rawY = (pivotY + sin(pitchRad) * dist).coerceAtLeast(state.worldY + 1.25f)
                val rawZ = pivotZ - cos(orbitYaw) * cos(pitchRad) * dist
                val safe = pushCameraOutsideRig(rawX, rawY, rawZ, state, margin = 0.85f)
                camEyeX = safe[0]; camEyeY = safe[1]; camEyeZ = safe[2]
                Matrix.setLookAtM(viewMatrix, 0, camEyeX, camEyeY, camEyeZ, pivotX, pivotY, pivotZ, 0f, 1f, 0f)
            }
            CameraMode.WHEEL_CAM -> {
                val rawX = state.worldX - leftX * 4.2f - sinH * 3.8f
                val rawY = state.worldY + 1.55f
                val rawZ = state.worldZ - leftZ * 4.2f - cosH * 3.8f
                val safe = pushCameraOutsideRig(rawX, rawY, rawZ, state, margin = 0.65f)
                val targetX = state.worldX + sinH * 5.5f
                val targetY = state.worldY + 1.45f
                val targetZ = state.worldZ + cosH * 5.5f
                camEyeX = safe[0]; camEyeY = safe[1]; camEyeZ = safe[2]
                Matrix.setLookAtM(viewMatrix, 0, camEyeX, camEyeY, camEyeZ, targetX, targetY, targetZ, 0f, 1f, 0f)
            }
        }
    }

    private val camSafeOut = FloatArray(3)

    private fun pushCameraOutsideRig(
        eyeX: Float,
        eyeY: Float,
        eyeZ: Float,
        state: TruckSimulationState,
        margin: Float
    ): FloatArray {
        var cx = eyeX
        var cy = eyeY.coerceAtLeast(state.worldY + 0.85f)
        var cz = eyeZ

        // Check against tractor bounding box (expanded accurately for T680-X #46 roof dome & tri-axle chassis!)
        val isT680 = truckSpec.hoodStyle == HoodStyle.AERO_T680_46
        val trHalfW = if (isT680) 1.44f else 1.38f
        val trMaxH = if (isT680) 4.24f else 3.92f
        val trMinZ = if (isT680) -5.52f else -3.85f
        val trMaxZ = if (isT680) 3.55f else 3.45f
        pushOutsideLocalBox(cx, cy, cz, state.worldX, state.worldY, state.worldZ, state.truckHeadingRad, trHalfW + margin, trMaxH + margin, trMinZ - margin, trMaxZ + margin)
        cx = camSafeOut[0]; cy = camSafeOut[1]; cz = camSafeOut[2]

        // Check against trailer bounding box only when attached (or at its parked coordinates!)
        val sinH = sin(state.truckHeadingRad)
        val cosH = cos(state.truckHeadingRad)
        val trBoxX: Float
        val trBoxY: Float
        val trBoxZ: Float
        if (state.trailerAttached) {
            trBoxX = state.worldX - sinH * HighPolyGeom.HITCH_OFFSET_M * cos(state.pitchRad)
            trBoxY = state.worldY + HighPolyGeom.HITCH_OFFSET_M * sin(state.pitchRad)
            trBoxZ = state.worldZ - cosH * HighPolyGeom.HITCH_OFFSET_M * cos(state.pitchRad)
        } else {
            trBoxX = state.trailerWorldX
            trBoxY = state.trailerWorldY
            trBoxZ = state.trailerWorldZ
        }
        pushOutsideLocalBox(cx, cy, cz, trBoxX, trBoxY, trBoxZ, state.trailerHeadingRad, 1.36f + margin, 4.05f + margin, -11.45f - margin, 0.35f + margin)
        cx = camSafeOut[0]; cy = camSafeOut[1]; cz = camSafeOut[2]

        // Also keep exterior cameras outside the swinging driver door panel whenever open
        if (state.doorOpenAngleDeg > 1.0f) {
            pushOutsideOpenDoor(cx, cy, cz, state, margin = margin.coerceAtLeast(0.32f))
        }
        camSafeOut[1] = camSafeOut[1].coerceAtLeast(state.worldY + 0.85f)
        return camSafeOut
    }

    /**
     * Closest-point-on-segment collision avoidance against the hinged driver door (1.12, 1.42..2.86, 1.08)
     * so no camera can ever pass through the door panel at any opening angle.
     */
    private fun pushOutsideOpenDoor(
        camX: Float,
        camY: Float,
        camZ: Float,
        state: TruckSimulationState,
        margin: Float
    ): FloatArray {
        val dx = camX - state.worldX
        val dy = camY - state.worldY
        val dz = camZ - state.worldZ
        val sinH = sin(state.truckHeadingRad)
        val cosH = cos(state.truckHeadingRad)
        var lx = dx * cosH - dz * sinH
        val ly = dy
        var lz = dx * sinH + dz * cosH

        if (ly >= 1.32f - margin && ly <= 2.88f + margin) {
            val hingeX = 1.12f
            val hingeZ = 1.08f
            val doorLen = 1.38f
            val doorRad = Math.toRadians(state.doorOpenAngleDeg.toDouble()).toFloat()
            val ux = sin(doorRad)
            val uz = -cos(doorRad)
            val rx = lx - hingeX
            val rz = lz - hingeZ
            val t = (rx * ux + rz * uz).coerceIn(0f, doorLen)
            val px = hingeX + t * ux
            val pz = hingeZ + t * uz
            val vx = lx - px
            val vz = lz - pz
            val dist = kotlin.math.hypot(vx, vz)
            val minDist = 0.10f + margin
            if (dist < minDist) {
                if (dist < 0.001f) {
                    // Push cleanly backward into the clear doorway corridor
                    lx = px - cos(doorRad) * minDist
                    lz = pz - sin(doorRad) * minDist
                } else {
                    val push = minDist / dist
                    lx = px + vx * push
                    lz = pz + vz * push
                }
                camSafeOut[0] = state.worldX + lx * cosH + lz * sinH
                camSafeOut[1] = state.worldY + ly
                camSafeOut[2] = state.worldZ - lx * sinH + lz * cosH
                return camSafeOut
            }
        }
        camSafeOut[0] = camX
        camSafeOut[1] = camY
        camSafeOut[2] = camZ
        return camSafeOut
    }

    private fun pushOutsideLocalBox(
        camX: Float,
        camY: Float,
        camZ: Float,
        boxX: Float,
        boxY: Float,
        boxZ: Float,
        headingRad: Float,
        halfW: Float,
        maxH: Float,
        minZ: Float,
        maxZ: Float
    ) {
        val dx = camX - boxX
        val dy = camY - boxY
        val dz = camZ - boxZ
        val sinH = sin(headingRad)
        val cosH = cos(headingRad)
        // Local coords: +X is left (cosH, -sinH), +Z is forward (sinH, cosH)
        var lx = dx * cosH - dz * sinH
        var ly = dy
        var lz = dx * sinH + dz * cosH

        if (lx > -halfW && lx < halfW && ly >= -0.4f && ly < maxH && lz > minZ && lz < maxZ) {
            val dLeft = halfW - lx
            val dRight = lx + halfW
            val dFront = maxZ - lz
            val dBack = lz - minZ
            val dTop = maxH - ly
            val minD = minOf(dLeft, dRight, dFront, dBack, dTop)
            when (minD) {
                dLeft -> lx = halfW
                dRight -> lx = -halfW
                dFront -> lz = maxZ
                dBack -> lz = minZ
                else -> ly = maxH
            }
            camSafeOut[0] = boxX + lx * cosH + lz * sinH
            camSafeOut[1] = boxY + ly
            camSafeOut[2] = boxZ - lx * sinH + lz * cosH
        } else {
            camSafeOut[0] = camX
            camSafeOut[1] = camY
            camSafeOut[2] = camZ
        }
    }

    /**
     * Projects the exact 3D cab windshield glass opening & both wiper pivots into normalized
     * screen coordinates (0..1) so rain droplets stay strictly on the windshield glass even when
     * the driver turns the camera inside the cab.
     */
    private fun updateWindshieldScreenProjection(cabMat: FloatArray) {
        Matrix.multiplyMM(wsMvpScratch, 0, vpMatrix, 0, cabMat, 0)
        // Corners in cab-local space (x=+left/driver, y=up, z=+forward):
        // TL, TR, BR, BL — snugly inside A-pillars (±1.005), below overhead shelf (2.66), above cowl/binnacle (2.25)
        wsLocalPts[0] = 0.99f;  wsLocalPts[1] = 2.66f;  wsLocalPts[2] = 1.07f;  wsLocalPts[3] = 1f
        wsLocalPts[4] = -0.99f; wsLocalPts[5] = 2.66f;  wsLocalPts[6] = 1.07f;  wsLocalPts[7] = 1f
        wsLocalPts[8] = -1.00f; wsLocalPts[9] = 2.24f;  wsLocalPts[10] = 1.14f; wsLocalPts[11] = 1f
        wsLocalPts[12] = 1.00f; wsLocalPts[13] = 2.24f; wsLocalPts[14] = 1.14f; wsLocalPts[15] = 1f

        val quadOut = if (wsSwapToggle) wsQuadOutA else wsQuadOutB
        val wiperOut = if (wsSwapToggle) wsWiperOutA else wsWiperOutB
        wsSwapToggle = !wsSwapToggle

        for (i in 0 until 4) {
            Matrix.multiplyMV(wsClipPt, 0, wsMvpScratch, 0, wsLocalPts, i * 4)
            val w = wsClipPt[3]
            if (w <= 0.15f) {
                windshieldScreenQuad = null
                wiperPivotsScreen = null
                return
            }
            val ndcX = wsClipPt[0] / w
            val ndcY = wsClipPt[1] / w
            quadOut[i * 2] = (ndcX + 1f) * 0.5f
            quadOut[i * 2 + 1] = (1f - ndcY) * 0.5f
        }

        // Left (driver side, +0.36) and Right (passenger side, -0.46) wiper pivots
        wsLocalPts[0] = 0.36f;  wsLocalPts[1] = 2.18f; wsLocalPts[2] = 1.20f; wsLocalPts[3] = 1f
        wsLocalPts[4] = -0.46f; wsLocalPts[5] = 2.18f; wsLocalPts[6] = 1.20f; wsLocalPts[7] = 1f
        for (i in 0 until 2) {
            Matrix.multiplyMV(wsClipPt, 0, wsMvpScratch, 0, wsLocalPts, i * 4)
            val w = wsClipPt[3].coerceAtLeast(0.15f)
            wiperOut[i * 2] = ((wsClipPt[0] / w) + 1f) * 0.5f
            wiperOut[i * 2 + 1] = (1f - (wsClipPt[1] / w)) * 0.5f
        }

        windshieldScreenQuad = quadOut
        wiperPivotsScreen = wiperOut
    }

    private fun drawTractorWheels(parentMat: FloatArray, state: TruckSimulationState) {
        val spinDeg = Math.toDegrees(state.wheelRotationRad.toDouble()).toFloat()
        val steerDeg = -state.steeringAngleNorm * 29.8f
        val isT680_46 = truckSpec.hoodStyle == HoodStyle.AERO_T680_46
        val activeSteer = if (isT680_46) darkSteerWheelMesh else steerWheelMesh
        val activeDrive = if (isT680_46) darkDriveWheelMesh else driveWheelMesh

        // Steerable front axle with independent left/right suspension travel (+X is left, -X is right)
        val frontZ = if (isEuroCoe) 1.55f else 2.25f
        for (side in floatArrayOf(-1.10f, 1.10f)) {
            val suspY = if (side > 0f) state.frontSuspLeftY else state.frontSuspRightY
            Matrix.translateM(childMatrixScratch, 0, parentMat, 0, side, 0.52f + suspY, frontZ)
            Matrix.rotateM(childMatrixScratch, 0, steerDeg, 0f, 1f, 0f)
            Matrix.rotateM(childMatrixScratch, 0, spinDeg, 1f, 0f, 0f)
            System.arraycopy(childMatrixScratch, 0, modelMatrix, 0, 16)
            drawMesh(activeSteer)
        }
        // Tandem or tri-axle rear drive axles with per-axle staggered suspension compliance
        val rearAxles = if (isT680_46) floatArrayOf(-2.42f, -3.52f, -4.62f) else floatArrayOf(-2.90f, -4.20f)
        for (i in rearAxles.indices) {
            val az = rearAxles[i]
            val axleBias = if (i == 0) 1.0f else 0.82f
            for (side in floatArrayOf(-1.08f, 1.08f)) {
                val suspY = (if (side > 0f) state.rearSuspLeftY else state.rearSuspRightY) * axleBias
                Matrix.translateM(childMatrixScratch, 0, parentMat, 0, side, 0.52f + suspY, az)
                Matrix.rotateM(childMatrixScratch, 0, spinDeg, 1f, 0f, 0f)
                System.arraycopy(childMatrixScratch, 0, modelMatrix, 0, 16)
                drawMesh(activeDrive)
            }
        }
    }

    private fun drawTrailerWheels(parentMat: FloatArray, state: TruckSimulationState) {
        val spinDeg = Math.toDegrees(state.wheelRotationRad.toDouble()).toFloat()
        val trAxles = floatArrayOf(-9.1f, -10.35f)
        for (i in trAxles.indices) {
            val az = trAxles[i]
            val axleBias = if (i == 0) 1.0f else 0.84f
            for (side in floatArrayOf(-1.08f, 1.08f)) {
                val suspY = (if (side > 0f) state.trailerSuspLeftY else state.trailerSuspRightY) * axleBias
                Matrix.translateM(childMatrixScratch, 0, parentMat, 0, side, 0.52f + suspY, az)
                Matrix.rotateM(childMatrixScratch, 0, spinDeg, 1f, 0f, 0f)
                System.arraycopy(childMatrixScratch, 0, modelMatrix, 0, 16)
                drawMesh(driveWheelMesh)
            }
        }
    }

    private fun ensureVbo(mesh: MeshData) {
        if (mesh.vboId != 0 || mesh.vertexCount <= 0) return
        val buf = mesh.vertexBuffer ?: return
        val ids = IntArray(1)
        GLES20.glGenBuffers(1, ids, 0)
        val vbo = ids[0]
        if (vbo != 0) {
            buf.position(0)
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vbo)
            GLES20.glBufferData(
                GLES20.GL_ARRAY_BUFFER,
                mesh.vertexCount * 9 * 4,
                buf,
                GLES20.GL_STATIC_DRAW
            )
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
            mesh.vboId = vbo
            mesh.vertexBuffer = null
        }
    }

    private fun deleteVbo(mesh: MeshData) {
        if (mesh.vboId != 0) {
            val ids = intArrayOf(mesh.vboId)
            GLES20.glDeleteBuffers(1, ids, 0)
            mesh.vboId = 0
        }
        mesh.vertexBuffer = null
    }

    /** Frees all allocated GPU buffers, FBOs, textures, bitmaps and streamed chunks on surface exit/recreate. */
    fun releaseGpuResources() {
        for ((_, mesh) in streamChunks) {
            deleteVbo(mesh)
        }
        streamChunks.clear()
        cachedProps = emptyList()
        lastStreamChunkIndex = Int.MIN_VALUE

        if (::groundPlaneMesh.isInitialized) deleteVbo(groundPlaneMesh)
        if (::skyDomeMesh.isInitialized) deleteVbo(skyDomeMesh)
        if (::cloudsMesh.isInitialized) deleteVbo(cloudsMesh)
        if (::stormCloudsMesh.isInitialized) deleteVbo(stormCloudsMesh)
        if (::tractorMesh.isInitialized) deleteVbo(tractorMesh)
        if (::dieselEngineBayMesh.isInitialized) deleteVbo(dieselEngineBayMesh)
        if (::truckHoodMesh.isInitialized) deleteVbo(truckHoodMesh)
        if (::tollBarrierArmMesh.isInitialized) deleteVbo(tollBarrierArmMesh)
        if (::trailerMesh.isInitialized) deleteVbo(trailerMesh)
        if (::landingGearMesh.isInitialized) deleteVbo(landingGearMesh)
        if (::exteriorMirrorsMesh.isInitialized) deleteVbo(exteriorMirrorsMesh)
        if (::steerWheelMesh.isInitialized) deleteVbo(steerWheelMesh)
        if (::driveWheelMesh.isInitialized) deleteVbo(driveWheelMesh)
        if (::darkSteerWheelMesh.isInitialized) deleteVbo(darkSteerWheelMesh)
        if (::darkDriveWheelMesh.isInitialized) deleteVbo(darkDriveWheelMesh)
        if (::cabInteriorMesh.isInitialized) deleteVbo(cabInteriorMesh)
        if (::cabDoorMesh.isInitialized) deleteVbo(cabDoorMesh)
        if (::steeringWheelMesh.isInitialized) deleteVbo(steeringWheelMesh)
        if (::speedNeedleMesh.isInitialized) deleteVbo(speedNeedleMesh)
        if (::rpmNeedleMesh.isInitialized) deleteVbo(rpmNeedleMesh)
        if (::gearShifterMesh.isInitialized) deleteVbo(gearShifterMesh)
        if (::wiperMesh.isInitialized) deleteVbo(wiperMesh)
        if (::brakeLightMesh.isInitialized) deleteVbo(brakeLightMesh)
        if (::blinkerLightMesh.isInitialized) deleteVbo(blinkerLightMesh)
        if (::whiteLightMesh.isInitialized) deleteVbo(whiteLightMesh)
        if (::redStrobeMesh.isInitialized) deleteVbo(redStrobeMesh)
        if (::blueStrobeMesh.isInitialized) deleteVbo(blueStrobeMesh)
        if (::waterQuadMesh.isInitialized) deleteVbo(waterQuadMesh)
        if (::fuelNozzleMesh.isInitialized) deleteVbo(fuelNozzleMesh)
        if (::driverArmMesh.isInitialized) deleteVbo(driverArmMesh)
        if (::driverRightArmMesh.isInitialized) deleteVbo(driverRightArmMesh)
        if (::driverBodyMesh.isInitialized) deleteVbo(driverBodyMesh)
        if (::driverHeadMesh.isInitialized) deleteVbo(driverHeadMesh)
        if (::cabPedalMesh.isInitialized) deleteVbo(cabPedalMesh)
        if (::cabGasPedalMesh.isInitialized) deleteVbo(cabGasPedalMesh)
        if (::forkliftMesh.isInitialized) deleteVbo(forkliftMesh)
        if (::cargoPalletMesh.isInitialized) deleteVbo(cargoPalletMesh)
        if (::dockDoorMesh.isInitialized) deleteVbo(dockDoorMesh)

        for ((_, m) in propMeshes) deleteVbo(m)
        propMeshes = emptyMap()
        for ((_, list) in trafficMeshes) list.forEach { deleteVbo(it) }
        trafficMeshes = emptyMap()
        trafficTrailerMeshes.forEach { deleteVbo(it) }
        trafficTrailerMeshes = emptyList()

        if (leftMirrorFbo != 0 || rightMirrorFbo != 0) {
            GLES20.glDeleteFramebuffers(2, intArrayOf(leftMirrorFbo, rightMirrorFbo), 0)
            GLES20.glDeleteTextures(2, intArrayOf(leftMirrorTex, rightMirrorTex), 0)
            GLES20.glDeleteRenderbuffers(2, intArrayOf(leftDepthRb, rightDepthRb), 0)
            leftMirrorFbo = 0; rightMirrorFbo = 0
            leftMirrorTex = 0; rightMirrorTex = 0
            leftDepthRb = 0; rightDepthRb = 0
            mirrorResAllocated = 0
        }
        if (dashTexId != 0) {
            GLES20.glDeleteTextures(1, intArrayOf(dashTexId), 0)
            dashTexId = 0
        }
        lastDashKey = Int.MIN_VALUE
        lastDashUpdateFrame = -10L
        dashBitmap?.recycle()
        dashBitmap = null
        dashCanvas = null
        signTextureCache.release()
    }

    private fun drawMesh(mesh: MeshData) {
        if (mesh.vertexCount <= 0) return
        ensureVbo(mesh)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(uMvpHandle, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(uModelHandle, 1, false, modelMatrix, 0)

        val stride = 9 * 4
        if (mesh.vboId != 0) {
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, mesh.vboId)
            GLES20.glEnableVertexAttribArray(aPosHandle)
            GLES20.glVertexAttribPointer(aPosHandle, 3, GLES20.GL_FLOAT, false, stride, 0)
            GLES20.glEnableVertexAttribArray(aNormalHandle)
            GLES20.glVertexAttribPointer(aNormalHandle, 3, GLES20.GL_FLOAT, false, stride, 12)
            GLES20.glEnableVertexAttribArray(aColorHandle)
            GLES20.glVertexAttribPointer(aColorHandle, 3, GLES20.GL_FLOAT, false, stride, 24)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, mesh.vertexCount)
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        } else {
            val buf = mesh.vertexBuffer ?: return
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
            buf.position(0)
            GLES20.glEnableVertexAttribArray(aPosHandle)
            GLES20.glVertexAttribPointer(aPosHandle, 3, GLES20.GL_FLOAT, false, stride, buf)
            buf.position(3)
            GLES20.glEnableVertexAttribArray(aNormalHandle)
            GLES20.glVertexAttribPointer(aNormalHandle, 3, GLES20.GL_FLOAT, false, stride, buf)
            buf.position(6)
            GLES20.glEnableVertexAttribArray(aColorHandle)
            GLES20.glVertexAttribPointer(aColorHandle, 3, GLES20.GL_FLOAT, false, stride, buf)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, mesh.vertexCount)
        }
    }

    private fun drawRain(state: TruckSimulationState, rain: Float, maxParticles: Int) {
        val buf = rainBuffer ?: return
        val count = (maxParticles * rain).toInt().coerceIn(10, 160)
        if (!isPaused) rainTime += 0.055f

        buf.clear()
        val sinH = sin(state.truckHeadingRad)
        val cosH = cos(state.truckHeadingRad)
        val fallOffset = rainTime * 19f
        val speedSkew = (state.speedKmh / 140f).coerceIn(0.08f, 0.72f)
        for (i in 0 until count) {
            val base = i * 3
            val rx = RAIN_PATTERN[base]
            val rz = RAIN_PATTERN[base + 1]
            val fall = ((RAIN_PATTERN[base + 2] - fallOffset) % 14f + 14f) % 14f
            val wx = state.worldX + cosH * rx + sinH * rz
            val wz = state.worldZ - sinH * rx + cosH * rz
            val wy = state.worldY + 0.4f + fall
            buf.put(wx); buf.put(wy); buf.put(wz)
            buf.put(wx - sinH * speedSkew); buf.put(wy - 1.35f); buf.put(wz - cosH * speedSkew)
        }
        buf.position(0)

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        GLES20.glDisableVertexAttribArray(aNormalHandle)
        GLES20.glDisableVertexAttribArray(aColorHandle)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        GLES20.glUseProgram(lineProgram)
        GLES20.glUniformMatrix4fv(uLineMvpHandle, 1, false, vpMatrix, 0)
        GLES20.glUniform4f(uLineColorHandle, 0.78f, 0.88f, 0.96f, (0.18f + rain * 0.16f).coerceIn(0.14f, 0.34f))
        GLES20.glEnableVertexAttribArray(aLinePosHandle)
        GLES20.glVertexAttribPointer(aLinePosHandle, 3, GLES20.GL_FLOAT, false, 0, buf)
        GLES20.glDrawArrays(GLES20.GL_LINES, 0, count * 2)
        GLES20.glDisableVertexAttribArray(aLinePosHandle)
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    private fun drawFuelHoseAndNozzle(state: TruckSimulationState) {
        val hBuf = hoseBuffer ?: return
        val sx = state.pumpAnchorX
        val sy = state.pumpAnchorY
        val sz = state.pumpAnchorZ

        val sinH = sin(state.truckHeadingRad)
        val cosH = cos(state.truckHeadingRad)
        val ex: Float
        val ey: Float
        val ez: Float
        val nozzleYaw: Float
        val nozzlePitch: Float

        if (state.fuelHoseState == FuelHoseState.REFUELING) {
            val tankSide = if (state.walkerOffsetLeft >= 0f) 1.24f else -1.24f
            ex = state.worldX + cosH * tankSide + sinH * 0.08f
            ey = state.worldY + 0.86f
            ez = state.worldZ - sinH * tankSide + cosH * 0.08f
            nozzleYaw = state.truckHeadingRad + (if (tankSide > 0f) -PI.toFloat() * 0.5f else PI.toFloat() * 0.5f)
            nozzlePitch = -0.35f
        } else {
            val lookYaw = state.truckHeadingRad - Math.toRadians(cabLookYawDeg.toDouble()).toFloat()
            val lookX = sin(lookYaw)
            val lookZ = cos(lookYaw)
            val rightX = -cos(lookYaw)
            val rightZ = sin(lookYaw)
            ex = camEyeX + lookX * 0.58f + rightX * 0.24f
            ey = camEyeY - 0.30f
            ez = camEyeZ + lookZ * 0.58f + rightZ * 0.24f
            nozzleYaw = lookYaw
            nozzlePitch = 0.20f
        }

        // Draw 3D nozzle mesh in world lit shader
        setModelTransform(modelMatrix, ex, ey, ez, nozzleYaw, nozzlePitch, 0f)
        drawMesh(fuelNozzleMesh)

        // Draw 16-segment sagging rubber catenary hose
        val segs = 16
        val dist = kotlin.math.sqrt((ex - sx) * (ex - sx) + (ez - sz) * (ez - sz))
        val sag = (0.35f + dist * 0.14f).coerceAtMost(1.85f)
        val groundFloor = state.worldY + 0.06f
        hBuf.clear()
        for (i in 0..segs) {
            val t = i.toFloat() / segs.toFloat()
            val px = sx + (ex - sx) * t
            val pz = sz + (ez - sz) * t
            val arc = 4f * t * (1f - t)
            val py = (sy + (ey - sy) * t - arc * sag).coerceAtLeast(groundFloor)
            hBuf.put(px); hBuf.put(py); hBuf.put(pz)
        }
        hBuf.position(0)

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        GLES20.glDisableVertexAttribArray(aNormalHandle)
        GLES20.glDisableVertexAttribArray(aColorHandle)
        GLES20.glUseProgram(lineProgram)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(uLineMvpHandle, 1, false, mvpMatrix, 0)
        GLES20.glUniform4f(uLineColorHandle, 0.09f, 0.10f, 0.12f, 1.0f)
        GLES20.glLineWidth(8f)
        GLES20.glEnableVertexAttribArray(aLinePosHandle)
        GLES20.glVertexAttribPointer(aLinePosHandle, 3, GLES20.GL_FLOAT, false, 0, hBuf)
        GLES20.glDrawArrays(GLES20.GL_LINE_STRIP, 0, segs + 1)
        GLES20.glLineWidth(1f)
        GLES20.glDisableVertexAttribArray(aLinePosHandle)
        GLES20.glUseProgram(program)
    }

    private fun updateSkyAtmosphere(tod: Float, rain: Float, cloudCoverage: Float = rain) {
        // Richer 6-stop Automatic Day / Golden Afternoon / Sunset / Starlit Night / Dawn cycle
        val r: Float
        val g: Float
        val b: Float
        val sun: Float
        when {
            tod < 0.14f -> { // Pre-dawn -> Warm peach dawn
                val t = tod / 0.14f
                r = 0.06f + t * 0.78f
                g = 0.09f + t * 0.40f
                b = 0.19f + t * 0.27f
                sun = 0.30f + t * 0.44f
            }
            tod < 0.28f -> { // Dawn -> Crisp Morning Blue
                val t = (tod - 0.14f) / 0.14f
                r = 0.84f - t * 0.46f
                g = 0.49f + t * 0.18f
                b = 0.46f + t * 0.48f
                sun = 0.74f + t * 0.30f
            }
            tod < 0.56f -> { // Vivid cobalt midday sky
                r = 0.38f; g = 0.67f; b = 0.94f; sun = 1.04f
            }
            tod < 0.70f -> { // Warm Golden Hour
                val t = (tod - 0.56f) / 0.14f
                r = 0.38f + t * 0.54f
                g = 0.67f - t * 0.23f
                b = 0.94f - t * 0.62f
                sun = 1.04f - t * 0.22f
            }
            tod < 0.80f -> { // Crimson Sunset -> Indigo Dusk
                val t = (tod - 0.70f) / 0.10f
                r = 0.92f - t * 0.86f
                g = 0.44f - t * 0.35f
                b = 0.32f - t * 0.13f
                sun = 0.82f - t * 0.52f
            }
            else -> { // Deep Starlit Night
                r = 0.06f; g = 0.09f; b = 0.19f; sun = 0.30f
            }
        }
        val overcast = maxOf(rain, cloudCoverage * 0.62f).coerceIn(0f, 1f)
        val stormDark = 1.0f - overcast * 0.74f
        val gray = 0.08f * overcast + 0.03f * rain
        skyR = r * stormDark + gray * 0.90f
        skyG = g * stormDark + gray * 0.98f
        skyB = b * stormDark + gray * 1.12f
        skySunBoost = sun * (1.0f - overcast * 0.68f)
        // Compute true orbiting light direction matching the visible sun/moon disc so shadows & specular align!
        val orbitRad = (tod - 0.14f) / 0.66f * PI.toFloat()
        val rawElev = sin(orbitRad)
        val rawHoriz = cos(orbitRad)
        val isNight = rawElev < 0.05f
        val lx = if (isNight) -rawHoriz * 0.68f else rawHoriz * 0.72f
        val ly = if (isNight) (-rawElev).coerceAtLeast(0.32f) else rawElev.coerceAtLeast(0.24f)
        val lz = 0.68f
        val invL = 1f / kotlin.math.sqrt(lx * lx + ly * ly + lz * lz).coerceAtLeast(0.01f)
        sunDirX = lx * invL
        sunDirY = ly * invL
        sunDirZ = lz * invL
    }

    private fun compileProgram(vsSrc: String, fsSrc: String): Int {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, vsSrc)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fsSrc)
        val prog = GLES20.glCreateProgram()
        GLES20.glAttachShader(prog, vs)
        GLES20.glAttachShader(prog, fs)
        GLES20.glLinkProgram(prog)
        return prog
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        return shader
    }

    companion object {
        internal const val VERTEX_SHADER = """
            uniform mat4 uMVP;
            uniform mat4 uModel;
            attribute vec3 aPos;
            attribute vec3 aNormal;
            attribute vec3 aColor;
            varying vec3 vNormal;
            varying vec3 vColor;
            varying vec3 vWorldPos;
            varying float vDist;
            void main() {
                vec4 worldPos = uModel * vec4(aPos, 1.0);
                vec4 clipPos = uMVP * vec4(aPos, 1.0);
                gl_Position = clipPos;
                vWorldPos = worldPos.xyz;
                vNormal = normalize(mat3(uModel) * aNormal);
                vColor = aColor;
                vDist = clipPos.w;
            }
        """

        internal const val FRAGMENT_SHADER = """
            precision mediump float;
            uniform vec3 uLightDir;
            uniform vec3 uSkyColor;
            uniform vec3 uFogColor;
            uniform float uFogDensity;
            uniform vec3 uSunTint;
            uniform vec3 uCamPos;
            uniform int uQualityTier;
            uniform float uRain;
            uniform float uHeadlightsOn;
            uniform float uLightLevel;
            uniform float uFogLights;
            uniform float uIsCabInterior;
            uniform float uCabDomeLight;
            uniform float uEmissive;
            uniform vec3 uTruckPos;
            uniform vec3 uTruckFwd;
            varying vec3 vNormal;
            varying vec3 vColor;
            varying vec3 vWorldPos;
            varying float vDist;

            float procNoise(vec2 p) {
                return sin(p.x * 1.7 + sin(p.y * 1.3)) * cos(p.y * 1.9 - sin(p.x * 1.1));
            }

            vec3 acesFilmic(vec3 x) {
                return clamp((x * (2.51 * x + 0.03)) / (x * (2.43 * x + 0.59) + 0.14), 0.0, 1.0);
            }

            void main() {
                // Smooth self-illuminated lamp intensity (medium rear taillights at night, bright brake/headlights)
                if (uEmissive > 0.02) {
                    float eScale = 0.22 + uEmissive * 0.96;
                    gl_FragColor = vec4(clamp(vColor * eScale, 0.0, 1.0), 1.0);
                    return;
                }
                if (uFogDensity < -0.5) {
                    // Dedicated volumetric-look cloud shader: pure sunlit white/warm-gray tops & soft slate bottoms (zero blue patches!)
                    vec3 cn = normalize(vNormal);
                    vec3 cl = normalize(uLightDir);
                    float sunWrap = clamp((dot(cn, cl) + 0.45) / 1.45, 0.0, 1.0);
                    float upShade = smoothstep(-0.65, 0.75, cn.y);
                    float baseLuma = dot(vColor, vec3(0.299, 0.587, 0.114));
                    float neutralTone = mix(0.72, 1.0, clamp((baseLuma - 0.30) / 0.70, 0.0, 1.0));
                    vec3 fairTop = mix(vec3(0.96, 0.96, 0.95), uSunTint * 1.06 + vec3(0.10, 0.09, 0.08), 0.32);
                    vec3 fairBot = vec3(0.72, 0.73, 0.75) * max(0.35, dot(uSunTint, vec3(0.333)) * 1.05);
                    vec3 stormTop = vec3(0.46, 0.48, 0.51) * max(0.45, dot(uSunTint, vec3(0.333)) * 1.25);
                    vec3 stormBot = vec3(0.24, 0.25, 0.28) * max(0.42, dot(uSunTint, vec3(0.333)) * 1.15);
                    float isStormCloud = clamp((0.68 - baseLuma) * 3.0, 0.0, 1.0);
                    float darkMix = clamp(max(uRain * 0.82, isStormCloud * 0.92), 0.0, 1.0);
                    vec3 cTop = mix(fairTop, stormTop, darkMix);
                    vec3 cBot = mix(fairBot, stormBot, darkMix);
                    vec3 cloudCol = mix(cBot, cTop, clamp(upShade * 0.68 + sunWrap * 0.32, 0.0, 1.0));
                    cloudCol *= (0.86 + 0.18 * neutralTone);
                    // Subtle warm silver lining facing sun without introducing any sky blue
                    vec3 cView = normalize(vWorldPos - uCamPos);
                    float silver = pow(max(dot(cView, cl), 0.0001), 6.0) * (1.0 - uRain * 0.75);
                    cloudCol += uSunTint * silver * 0.18;
                    gl_FragColor = vec4(acesFilmic(cloudCol * 1.04), 1.0);
                    return;
                }
                if (uFogDensity <= 0.0001) {
                    // Richer atmospheric sky-dome vertical gradient with warm golden horizon scatter & Mie sun glow
                    vec3 rayDir = normalize(vWorldPos - uCamPos);
                    float elev = clamp(rayDir.y, 0.0, 1.0);
                    float horizonGlow = exp(-elev * 3.8);
                    float midBand = exp(-elev * 1.35);
                    vec3 zenithCol = mix(uSkyColor * 0.72, vec3(0.07, 0.09, 0.13), uRain * 0.80);
                    vec3 midCol = mix(uSkyColor * 1.04, vec3(0.18, 0.21, 0.26), uRain * 0.76);
                    vec3 horizonCol = mix(uFogColor * 1.16, uSunTint * 0.62 + uFogColor * 0.30, (1.0 - uRain * 0.82) * 0.62);
                    vec3 gradSky = mix(zenithCol, midCol, midBand);
                    gradSky = mix(gradSky, horizonCol, horizonGlow);
                    vec3 domeTint = mix(gradSky, vColor * (0.68 + 0.28 * uSunTint), 0.26);
                    float sunDot = max(dot(rayDir, normalize(uLightDir)), 0.0001);
                    float mieGlow = pow(sunDot, 4.5) * 0.22 + pow(sunDot, 16.0) * 0.32 + pow(sunDot, 96.0) * 0.48;
                    domeTint += uSunTint * mieGlow * (1.0 - uRain * 0.88);
                    gl_FragColor = vec4(acesFilmic(domeTint * 1.12), 1.0);
                    return;
                }

                vec3 n = normalize(vNormal);
                vec3 l = normalize(uLightDir);
                vec3 viewDir = normalize(uCamPos - vWorldPos);
                float ndotl = dot(n, l);
                float wrapDiff = clamp((ndotl + 0.20) / 1.20, 0.0, 1.0);
                float diff = max(ndotl, 0.0);
                float hemi = 0.5 + 0.5 * n.y;
                float ao = clamp(0.76 + 0.24 * hemi, 0.72, 1.0);

                vec3 baseColor = vColor;
                float detailFade = clamp(1.0 - vDist / 240.0, 0.0, 1.0);
                float maxC = max(baseColor.r, max(baseColor.g, baseColor.b));
                float minC = min(baseColor.r, min(baseColor.g, baseColor.b));
                float sat = maxC - minC;
                float luma = dot(baseColor, vec3(0.299, 0.587, 0.114));

                // Material detection: keep painted white trailers glossy white while metallic silver/cool stainless triggers TRUE mirror chrome!
                float isAsphalt = (n.y > 0.80 && sat < 0.09 && luma < 0.42) ? 1.0 : 0.0;
                float isChrome = (uIsCabInterior < 0.5 && (
                    (sat < 0.08 && luma > 0.74 && luma < 0.945) ||
                    (baseColor.b > baseColor.r + 0.02 && baseColor.r > 0.80 && sat < 0.11)
                )) ? 1.0 : 0.0;
                float isGlass = (baseColor.b > baseColor.r + 0.04 && luma < 0.24 && sat > 0.04) ? 1.0 : 0.0;

                float puddleMask = 0.0;
                if (uIsCabInterior < 0.5 && detailFade > 0.02) {
                    float macroVar = procNoise(vWorldPos.xz * 0.12);
                    float fineGrain = procNoise(vWorldPos.xz * 2.25);
                    if (isAsphalt > 0.5) {
                        // Multi-octave asphalt aggregate + weathering patches + realistic rain puddles
                        float microGrit = procNoise(vWorldPos.xz * 7.2);
                        float ultraGrit = procNoise(vWorldPos.xz * 15.5);
                        float wearPatch = smoothstep(-0.35, 0.65, procNoise(vWorldPos.xz * 0.085 + vec2(3.1, -2.4)));
                        float tarCrack = smoothstep(0.91, 0.985, abs(procNoise(vWorldPos.xz * 0.58 + vec2(macroVar * 0.45, 0.25))));
                        float bumpX = procNoise(vWorldPos.xz * 6.4 + vec2(0.07, 0.0)) - procNoise(vWorldPos.xz * 6.4 - vec2(0.07, 0.0));
                        float bumpZ = procNoise(vWorldPos.xz * 6.4 + vec2(0.0, 0.07)) - procNoise(vWorldPos.xz * 6.4 - vec2(0.0, 0.07));
                        float rainSmooth = 1.0 - smoothstep(0.15, 0.65, uRain) * 0.58;
                        n = normalize(n + vec3(bumpX, 0.0, bumpZ) * (0.085 * detailFade * rainSmooth));
                        float rawPuddle = smoothstep(0.16, 0.64, procNoise(vWorldPos.xz * 0.20 + vec2(4.2, -1.7)) * 0.5 + 0.5);
                        puddleMask = rawPuddle * uRain * detailFade;
                        baseColor *= (0.94 + wearPatch * 0.14);
                        baseColor *= (1.0 + (fineGrain * 0.088 + microGrit * 0.064 + ultraGrit * 0.038 + macroVar * 0.056) * detailFade);
                        baseColor *= (1.0 - tarCrack * 0.26 * detailFade);
                        baseColor *= (1.0 - uRain * 0.32 - puddleMask * 0.18);
                    } else if (n.y > 0.65 && isChrome < 0.5) {
                        // Rich multi-scale soil, grass, concrete yard & gravel micro-texture + soft bump relief
                        float ridgeVar = procNoise(vWorldPos.xz * 0.042 + vec2(1.7, 3.1));
                        float clumpVar = procNoise(vWorldPos.xz * 0.42 + vec2(-2.3, 1.4));
                        float gravelGrit = procNoise(vWorldPos.xz * 4.8);
                        float gBumpX = procNoise(vWorldPos.xz * 3.1 + vec2(0.12, 0.0)) - procNoise(vWorldPos.xz * 3.1 - vec2(0.12, 0.0));
                        float gBumpZ = procNoise(vWorldPos.xz * 3.1 + vec2(0.0, 0.12)) - procNoise(vWorldPos.xz * 3.1 - vec2(0.0, 0.12));
                        float isYardConcrete = (sat < 0.08 && luma >= 0.42 && luma <= 0.74) ? 1.0 : 0.0;
                        float bumpScale = isYardConcrete > 0.5 ? 0.045 : 0.095;
                        n = normalize(n + vec3(gBumpX, 0.0, gBumpZ) * (bumpScale * detailFade));
                        if (isYardConcrete > 0.5) {
                            float jointX = smoothstep(0.955, 0.992, abs(sin(vWorldPos.x * 0.392)));
                            float jointZ = smoothstep(0.955, 0.992, abs(sin(vWorldPos.z * 0.392)));
                            float slabJoint = max(jointX, jointZ) * 0.12 * detailFade;
                            baseColor *= (1.0 + (macroVar * 0.07 + fineGrain * 0.06 + gravelGrit * 0.045) * detailFade);
                            baseColor *= (1.0 - slabJoint);
                            baseColor *= (1.0 - uRain * 0.20);
                        } else {
                            baseColor *= (1.0 + (macroVar * 0.115 + ridgeVar * 0.095 + clumpVar * 0.085 + gravelGrit * 0.055) * detailFade);
                            baseColor *= (1.0 - uRain * 0.16);
                        }
                    }
                }

                // Warm desert earth bounce underneath + cool sky hemisphere above
                vec3 groundBounce = mix(vec3(0.28, 0.19, 0.12), vec3(0.16, 0.18, 0.22), uRain) * (1.0 - hemi);
                vec3 lit;
                if (uIsCabInterior > 0.5) {
                    vec3 cabAmbient = uSkyColor * (0.44 + 0.30 * hemi) + uSunTint * (0.30 + 0.34 * wrapDiff);
                    vec3 domeFill = vec3(1.0, 0.82, 0.54) * (uCabDomeLight * 0.46);
                    lit = baseColor * (cabAmbient + domeFill + vec3(0.14, 0.14, 0.16));
                } else {
                    float rainDim = mix(1.0, 0.72, uRain);
                    lit = baseColor * ao * rainDim * (
                        uSkyColor * (0.50 + 0.42 * hemi) +
                        groundBounce * 0.92 +
                        uSunTint * (0.28 + 0.74 * wrapDiff)
                    );

                    vec3 halfDir = normalize(l + viewDir);
                    float ndoth = max(dot(n, halfDir), 0.0001);
                    float ndotv = max(dot(n, viewDir), 0.0);
                    float fresnel = pow(max(1.0 - ndotv, 0.0001), 3.2);

                    vec3 reflDir = reflect(-viewDir, n);
                    float reflSky = clamp(reflDir.y * 0.5 + 0.5, 0.0, 1.0);
                    float horizonBand = exp(-abs(reflDir.y) * 5.2);
                    vec3 envGround = vec3(0.26, 0.22, 0.18);
                    vec3 envSky = mix(uFogColor * 1.18, uSkyColor * 1.24 + uSunTint * 0.22, clamp(reflSky * 1.15, 0.0, 1.0));
                    vec3 envRefl = mix(envGround, envSky, smoothstep(-0.08, 0.28, reflDir.y));
                    envRefl += uSunTint * horizonBand * 0.24;

                    if (isChrome > 0.5) {
                        // True multi-band mirror chrome: dark earth below horizon, crisp glowing horizon band, sky & drifting clouds above!
                        float cloudStreak = smoothstep(0.18, 0.76, procNoise(reflDir.xz * 2.4 / max(0.22, abs(reflDir.y) + 0.22)) * 0.5 + 0.5);
                        vec3 chromeEarth = mix(vec3(0.08, 0.09, 0.10), vec3(0.24, 0.20, 0.16), smoothstep(-0.65, -0.02, reflDir.y));
                        vec3 chromeSky = mix(vec3(0.76, 0.86, 0.98), uSkyColor * 1.18 + vec3(0.08, 0.12, 0.20), clamp(reflDir.y * 1.35, 0.0, 1.0));
                        chromeSky = mix(chromeSky, vec3(0.98, 0.98, 1.0), cloudStreak * 0.36 * (1.0 - uRain * 0.65));
                        vec3 mirrorEnv = mix(chromeEarth, chromeSky, smoothstep(-0.025, 0.035, reflDir.y));
                        float crispHorizon = exp(-abs(reflDir.y) * 14.0);
                        mirrorEnv = mix(mirrorEnv, uFogColor * 1.25 + vec3(0.18, 0.16, 0.12), crispHorizon * 0.88);
                        float chromeSpec = pow(ndoth, 180.0) * 1.45 + pow(ndoth, 28.0) * 0.36;
                        lit = mix(lit * 0.42, mirrorEnv * (0.94 + 0.14 * baseColor), 0.78 + fresnel * 0.20);
                        lit += uSunTint * chromeSpec * (0.60 + 0.40 * diff);
                    } else if (isGlass > 0.5) {
                        // Glossy tinted cab windows reflecting the sky
                        float glassSpec = pow(ndoth, 110.0) * 0.95;
                        lit = mix(lit, envRefl * 0.96, 0.36 + fresnel * 0.48);
                        lit += uSunTint * glassSpec * (0.45 + 0.55 * diff);
                    } else {
                        // Double-lobe clearcoat automotive lacquer + wet rain puddle sheen on asphalt!
                        float wetAsphaltBoost = isAsphalt * (uRain * 0.34 + puddleMask * 0.46);
                        float paintShininess = (uQualityTier >= 2) ? (64.0 + uRain * 30.0 + puddleMask * 38.0) : (38.0 + uRain * 18.0 + puddleMask * 22.0);
                        float tierSpecBoost = (uQualityTier >= 1) ? 0.18 : 0.06;
                        float specBroad = pow(ndoth, 12.0) * (0.08 + fresnel * 0.14);
                        float specTight = pow(ndoth, paintShininess) * (0.24 + tierSpecBoost + wetAsphaltBoost);
                        float clearcoatFlake = (isAsphalt < 0.5 && detailFade > 0.05)
                            ? pow(ndoth, 128.0) * (0.18 + 0.12 * sat) * (1.0 - uRain * 0.4)
                            : 0.0;
                        float sheenStrength = isAsphalt > 0.5
                            ? (0.06 + uRain * 0.30 + puddleMask * 0.40)
                            : (sat > 0.10 ? ((uQualityTier >= 2) ? 0.29 : 0.20) : 0.12);

                        lit += uSunTint * (specBroad + specTight + clearcoatFlake) * (0.44 + 0.56 * diff);
                        lit = mix(lit, envRefl, clamp(fresnel * sheenStrength + puddleMask * 0.22, 0.0, 0.50));

                        // Crisp subtle Fresnel rim highlight on sculpted high-poly truck flanks & curves
                        float rim = pow(max(1.0 - ndotv, 0.0001), 3.6) * (1.0 - abs(n.y)) * (0.13 + 0.15 * sat);
                        lit += (uSkyColor * 0.60 + uSunTint * 0.40) * rim;
                    }

                    // Strictly forward-pointing headlight & foglight cones (only lights ground/obstacles directly ahead!)
                    vec3 toFrag = vWorldPos - uTruckPos;
                    float fwdProj = dot(toFrag, uTruckFwd);
                    float entryMask = smoothstep(2.8, 5.2, fwdProj);
                    vec3 hDir = normalize(vec3(toFrag.x, 0.0, toFrag.z) + vec3(0.0001));
                    float frontFaceMask = smoothstep(0.35, 0.78, dot(-hDir, n));
                    float surfMask = max(smoothstep(0.32, 0.78, n.y), frontFaceMask);
                    float beamEnv = entryMask * surfMask;
                    if (beamEnv > 0.005) {
                        vec3 rightVec = vec3(-uTruckFwd.z, 0.0, uTruckFwd.x);
                        float latDist = dot(toFrag, rightVec);
                        if (uLightLevel > 0.3) {
                            float isHigh = (uLightLevel > 1.0) ? 1.0 : 0.0;
                            float maxRange = mix(60.0, 92.0, isHigh);
                            float fwdFade = 1.0 - smoothstep(maxRange * 0.28, maxRange, fwdProj);
                            float coneSpread = mix(1.65, 2.15, isHigh) + fwdProj * mix(0.14, 0.17, isHigh);
                            float leftBeam = 1.0 - smoothstep(coneSpread * 0.22, coneSpread, abs(latDist + 0.96));
                            float rightBeam = 1.0 - smoothstep(coneSpread * 0.22, coneSpread, abs(latDist - 0.96));
                            float beam = max(leftBeam, rightBeam) * fwdFade * beamEnv;
                            lit += vec3(1.0, 0.94, 0.78) * beam * (0.52 * uLightLevel);
                        }
                        if (uFogLights > 0.5) {
                            float fwdF = 1.0 - smoothstep(8.0, 32.0, fwdProj);
                            float spreadF = 2.8 + fwdProj * 0.24;
                            float fogBeam = (1.0 - smoothstep(spreadF * 0.22, spreadF, abs(latDist))) * fwdF * beamEnv;
                            lit += vec3(1.0, 0.84, 0.38) * fogBeam * 0.36;
                        }
                    }
                }

                // Richer cinematic contrast, saturation lift & ACES filmic tone mapping
                float litLuma = dot(lit, vec3(0.299, 0.587, 0.114));
                lit = mix(vec3(litLuma), lit, 1.16);
                lit = pow(max(lit, vec3(0.0)), vec3(0.96));
                lit = acesFilmic(lit * 1.12);

                // Aerial perspective fog with golden volumetric sun-glow scattering on the horizon
                float fogArg = vDist * uFogDensity;
                float fogFactor = clamp(exp(-fogArg * fogArg), 0.0, 1.0);
                float sunScatter = pow(max(dot(normalize(-viewDir), l), 0.0001), 3.6) * (1.0 - uRain * 0.85);
                vec3 scatterFog = mix(uFogColor, uSunTint * 0.96 + uFogColor * 0.24, sunScatter * 0.34);
                vec3 finalColor = mix(scatterFog, lit, fogFactor);
                gl_FragColor = vec4(finalColor, 1.0);
            }
        """

        private const val SMOKE_VERTEX_SHADER = """
            uniform mat4 uMVP;
            attribute vec3 aPos;
            attribute vec2 aUV;
            varying vec2 vUV;
            void main() {
                vUV = aUV;
                gl_Position = uMVP * vec4(aPos, 1.0);
            }
        """

        private const val SMOKE_FRAGMENT_SHADER = """
            precision mediump float;
            uniform vec4 uColor;
            varying vec2 vUV;
            void main() {
                vec2 p = vUV - vec2(0.5, 0.5);
                float d = length(p) * 2.0;
                float mask = clamp(1.0 - d * d, 0.0, 1.0);
                mask = mask * mask;
                gl_FragColor = vec4(uColor.rgb, uColor.a * mask);
            }
        """

        private val RAIN_PATTERN = FloatArray(160 * 3).apply {
            val rng = Random(42)
            for (i in 0 until 160) {
                val b = i * 3
                this[b] = (rng.nextFloat() - 0.5f) * 26f
                this[b + 1] = 2f + rng.nextFloat() * 24f
                this[b + 2] = rng.nextFloat() * 14f
            }
        }

        private const val LINE_VERTEX_SHADER = """
            uniform mat4 uMVP;
            attribute vec3 aPos;
            void main() {
                gl_Position = uMVP * vec4(aPos, 1.0);
            }
        """

        private const val LINE_FRAGMENT_SHADER = """
            precision mediump float;
            uniform vec4 uColor;
            void main() {
                gl_FragColor = uColor;
            }
        """

        private const val MIRROR_VERTEX_SHADER = """
            uniform mat4 uMVP;
            attribute vec3 aPos;
            attribute vec2 aUV;
            varying vec2 vUV;
            void main() {
                gl_Position = uMVP * vec4(aPos, 1.0);
                vUV = aUV;
            }
        """

        private const val MIRROR_FRAGMENT_SHADER = """
            precision mediump float;
            uniform sampler2D uTex;
            varying vec2 vUV;
            void main() {
                vec3 c = texture2D(uTex, vUV).rgb;
                float edge = min(min(vUV.x, 1.0 - vUV.x), min(vUV.y, 1.0 - vUV.y));
                float frame = smoothstep(0.0, 0.06, edge);
                gl_FragColor = vec4(mix(vec3(0.18, 0.20, 0.24), c, frame), 1.0);
            }
        """

        private const val SHADOW_VERTEX_SHADER = """
            uniform mat4 uMVP;
            attribute vec3 aPos;
            attribute vec2 aUV;
            varying vec2 vUV;
            void main() {
                gl_Position = uMVP * vec4(aPos, 1.0);
                vUV = aUV;
            }
        """

        private const val WATER_VERTEX_SHADER = """
            uniform mat4 uMVP;
            uniform mat4 uModel;
            uniform float uTime;
            attribute vec3 aPos;
            varying vec3 vWorldPos;
            varying float vDist;
            void main() {
                vec4 worldPos = uModel * vec4(aPos, 1.0);
                float ripple = sin(worldPos.x * 0.16 + uTime * 1.6) * 0.09 + cos(worldPos.z * 0.13 - uTime * 1.2) * 0.08;
                worldPos.y += ripple;
                vec4 clipPos = uMVP * vec4(aPos.x, aPos.y + ripple, aPos.z, 1.0);
                vWorldPos = worldPos.xyz;
                vDist = clipPos.w;
                gl_Position = clipPos;
            }
        """

        private const val WATER_FRAGMENT_SHADER = """
            precision mediump float;
            uniform float uTime;
            uniform vec3 uSkyColor;
            uniform vec3 uSunTint;
            uniform vec3 uFogColor;
            uniform float uFogDensity;
            uniform vec3 uCamPos;
            varying vec3 vWorldPos;
            varying float vDist;
            void main() {
                vec2 p = vWorldPos.xz;
                float w1 = sin(p.x * 0.24 + uTime * 1.8 + sin(p.y * 0.14));
                float w2 = cos(p.y * 0.28 - uTime * 1.5 + cos(p.x * 0.16));
                vec3 n = normalize(vec3(w1 * 0.14, 1.0, w2 * 0.14));
                vec3 viewDir = normalize(uCamPos - vWorldPos);
                vec3 sunDir = normalize(vec3(0.45, 0.78, 0.42));
                float ndotv = max(dot(n, viewDir), 0.0);
                float fresnel = pow(max(1.0 - ndotv, 0.001), 2.8);
                vec3 deepCol = vec3(0.03, 0.20, 0.34);
                vec3 shallowCol = vec3(0.06, 0.46, 0.54);
                float depthMix = 0.5 + 0.5 * sin(p.x * 0.07 + p.y * 0.05);
                vec3 waterCol = mix(deepCol, shallowCol, depthMix);
                vec3 reflSky = uSkyColor * (0.85 + 0.30 * uSunTint);
                waterCol = mix(waterCol, reflSky, clamp(0.18 + fresnel * 0.65, 0.0, 0.85));
                vec3 halfDir = normalize(sunDir + viewDir);
                float glint = pow(max(dot(n, halfDir), 0.0001), 54.0);
                waterCol += uSunTint * glint * 0.78;
                float fogArg = vDist * uFogDensity;
                float fogFactor = clamp(exp(-fogArg * fogArg), 0.0, 1.0);
                vec3 finalCol = mix(uFogColor, waterCol, fogFactor);
                gl_FragColor = vec4(finalCol, 0.88);
            }
        """

        private const val SHADOW_FRAGMENT_SHADER = """
            precision mediump float;
            uniform float uAlpha;
            varying vec2 vUV;
            void main() {
                vec2 p = (vUV - vec2(0.5)) * 2.0;
                float r2 = dot(p, p);
                float soft = smoothstep(1.0, 0.08, r2);
                float alpha = soft * soft * uAlpha;
                gl_FragColor = vec4(0.04, 0.04, 0.06, alpha);
            }
        """

        private const val SHADOW_CAST_VERTEX_SHADER = """
            uniform mat4 uVP;
            uniform mat4 uModel;
            uniform vec3 uSunDir;
            uniform vec3 uPlanePoint;
            uniform vec3 uPlaneNormal;
            attribute vec3 aPos;
            varying float vFade;
            void main() {
                vec4 worldPos = uModel * vec4(aPos, 1.0);
                vec3 sunN = normalize(uSunDir);
                vec3 pN = normalize(uPlaneNormal);
                float denom = max(dot(sunN, pN), 0.26);
                float dist = dot(worldPos.xyz - uPlanePoint, pN);
                float t = clamp(dist / denom, 0.0, 26.0);
                vec3 sp = worldPos.xyz - sunN * t + pN * 0.015;
                vFade = clamp(1.0 - t / 28.0, 0.28, 1.0);
                gl_Position = uVP * vec4(sp, 1.0);
            }
        """

        private const val SHADOW_CAST_FRAGMENT_SHADER = """
            precision mediump float;
            uniform float uAlpha;
            varying float vFade;
            void main() {
                gl_FragColor = vec4(0.03, 0.04, 0.07, uAlpha * vFade);
            }
        """
    }
}
