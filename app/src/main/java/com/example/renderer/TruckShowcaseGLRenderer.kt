package com.example.renderer

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.data.AmericanTruckSpec
import com.example.data.TrailerType
import com.example.data.TruckPaintLivery
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.cos
import kotlin.math.sin

/**
 * Interactive 3D showroom renderer used in the Garage selection screen.
 * Renders the selected American tractor + trailer + paint livery on an illuminated turntable.
 */
class TruckShowcaseGLRenderer(
    initialTruck: AmericanTruckSpec,
    initialLivery: TruckPaintLivery,
    initialTrailer: TrailerType
) : GLSurfaceView.Renderer {

    @Volatile
    var orbitYawDeg: Float = 38f

    @Volatile
    var orbitPitchDeg: Float = 14f

    @Volatile
    var camZoom: Float = 1.0f

    @Volatile
    var autoSpin: Boolean = true

    @Volatile
    private var pendingTruck: AmericanTruckSpec = initialTruck

    @Volatile
    private var pendingLivery: TruckPaintLivery = initialLivery

    @Volatile
    private var pendingTrailer: TrailerType = initialTrailer

    @Volatile
    private var needsRebuild: Boolean = false

    private var program = 0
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
    private var uTruckPosHandle = 0
    private var uTruckFwdHandle = 0
    private var aPosHandle = 0
    private var aNormalHandle = 0
    private var aColorHandle = 0

    private var turntableMesh: MeshData? = null
    private var tractorMesh: MeshData? = null
    private var cabInteriorMesh: MeshData? = null
    private var steeringWheelMesh: MeshData? = null
    private var gearShifterMesh: MeshData? = null
    private var trailerMesh: MeshData? = null
    private var landingGearMesh: MeshData? = null
    private var cabDoorMesh: MeshData? = null
    private var exteriorMirrorsMesh: MeshData? = null
    private var driverBodyMesh: MeshData? = null
    private var driverHeadMesh: MeshData? = null
    private var cabPedalMesh: MeshData? = null
    private var cabGasPedalMesh: MeshData? = null

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    private var lastFrameNs = System.nanoTime()

    fun updateSelection(spec: AmericanTruckSpec, livery: TruckPaintLivery, trailer: TrailerType) {
        if (spec != pendingTruck || livery != pendingLivery || trailer != pendingTrailer) {
            pendingTruck = spec
            pendingLivery = livery
            pendingTrailer = trailer
            needsRebuild = true
        }
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)

        program = compileProgram(TruckGLRenderer.VERTEX_SHADER, TruckGLRenderer.FRAGMENT_SHADER)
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
        uTruckPosHandle = GLES20.glGetUniformLocation(program, "uTruckPos")
        uTruckFwdHandle = GLES20.glGetUniformLocation(program, "uTruckFwd")
        aPosHandle = GLES20.glGetAttribLocation(program, "aPos")
        aNormalHandle = GLES20.glGetAttribLocation(program, "aNormal")
        aColorHandle = GLES20.glGetAttribLocation(program, "aColor")

        turntableMesh = LowPolyMeshBuilder.buildShowroomTurntableMesh()
        rebuildTruckMeshes()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        val w = width.coerceAtLeast(1)
        val h = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, w, h)
        val aspect = w.toFloat() / h.toFloat()
        Matrix.perspectiveM(projMatrix, 0, 44f, aspect, 0.3f, 160f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastFrameNs) / 1_000_000_000f).coerceIn(0.004f, 0.05f)
        lastFrameNs = now

        if (needsRebuild) {
            rebuildTruckMeshes()
        }
        if (autoSpin) {
            orbitYawDeg = (orbitYawDeg + 15f * dt) % 360f
        }

        GLES20.glClearColor(0.06f, 0.08f, 0.12f, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        val yawRad = Math.toRadians(orbitYawDeg.toDouble()).toFloat()
        val pitchRad = Math.toRadians(orbitPitchDeg.coerceIn(4f, 52f).toDouble()).toFloat()
        val dist = (18.4f * camZoom).coerceIn(5.8f, 36f)

        val targetX = 0f
        val targetY = 1.9f
        val targetZ = -2.3f
        val eyeX = targetX + sin(yawRad) * cos(pitchRad) * dist
        val eyeY = (targetY + sin(pitchRad) * dist).coerceAtLeast(0.8f)
        val eyeZ = targetZ + cos(yawRad) * cos(pitchRad) * dist

        Matrix.setLookAtM(viewMatrix, 0, eyeX, eyeY, eyeZ, targetX, targetY, targetZ, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        GLES20.glUseProgram(program)
        GLES20.glUniform3f(uLightDirHandle, 0.48f, 0.78f, 0.42f)
        GLES20.glUniform3f(uSkyColorHandle, 0.48f, 0.64f, 0.88f)
        GLES20.glUniform3f(uFogColorHandle, 0.08f, 0.11f, 0.16f)
        GLES20.glUniform1f(uFogDensityHandle, 0.006f)
        GLES20.glUniform3f(uSunTintHandle, 1.05f, 0.98f, 0.90f)
        GLES20.glUniform3f(uCamPosHandle, eyeX, eyeY, eyeZ)
        GLES20.glUniform1i(uQualityTierHandle, 2)
        GLES20.glUniform1f(uRainHandle, 0.0f)
        GLES20.glUniform1f(uHeadlightsOnHandle, 0.0f)
        GLES20.glUniform3f(uTruckPosHandle, 0f, 0f, 3.2f)
        GLES20.glUniform3f(uTruckFwdHandle, 0f, 0f, 1f)

        // Turntable centered at (0, 0, -1.8)
        Matrix.setIdentityM(modelMatrix, 0)
        turntableMesh?.let { drawMesh(it) }

        // Shift tractor + trailer forward +3.3m so the full 17m rig balances cleanly over the turntable center
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, 0f, 0f, 3.3f)
        tractorMesh?.let { drawMesh(it) }
        cabInteriorMesh?.let { drawMesh(it) }

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, 0.48f, 2.00f, 3.3f + 0.58f)
        Matrix.rotateM(modelMatrix, 0, 58f, 1f, 0f, 0f)
        steeringWheelMesh?.let { drawMesh(it) }

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, 0f, 0f, 3.3f)
        driverBodyMesh?.let { drawMesh(it) }
        driverHeadMesh?.let { drawMesh(it) }

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, 0.62f, 1.66f, 3.3f + 0.84f)
        cabPedalMesh?.let { drawMesh(it) }
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, 0.48f, 1.66f, 3.3f + 0.84f)
        cabPedalMesh?.let { drawMesh(it) }
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, 0.34f, 1.66f, 3.3f + 0.84f)
        cabGasPedalMesh?.let { drawMesh(it) }

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, 0.04f, 1.56f, 3.3f + 0.45f)
        gearShifterMesh?.let { drawMesh(it) }

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, 1.12f, 1.42f, 3.3f + 1.08f)
        cabDoorMesh?.let { drawMesh(it) }

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, 0f, 0f, 3.3f)
        exteriorMirrorsMesh?.let { drawMesh(it) }

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, 0f, 0f, 3.3f - HighPolyGeom.HITCH_OFFSET_M)
        trailerMesh?.let { drawMesh(it) }

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, 0f, 0.44f, 3.3f - HighPolyGeom.HITCH_OFFSET_M)
        landingGearMesh?.let { drawMesh(it) }
        GLES20.glEnable(GLES20.GL_CULL_FACE)

        GLES20.glDisableVertexAttribArray(aPosHandle)
        GLES20.glDisableVertexAttribArray(aNormalHandle)
        GLES20.glDisableVertexAttribArray(aColorHandle)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    }

    private fun rebuildTruckMeshes() {
        needsRebuild = false
        tractorMesh?.let { deleteVbo(it) }
        cabInteriorMesh?.let { deleteVbo(it) }
        steeringWheelMesh?.let { deleteVbo(it) }
        gearShifterMesh?.let { deleteVbo(it) }
        trailerMesh?.let { deleteVbo(it) }
        landingGearMesh?.let { deleteVbo(it) }
        cabDoorMesh?.let { deleteVbo(it) }
        exteriorMirrorsMesh?.let { deleteVbo(it) }
        driverBodyMesh?.let { deleteVbo(it) }
        driverHeadMesh?.let { deleteVbo(it) }
        cabPedalMesh?.let { deleteVbo(it) }
        cabGasPedalMesh?.let { deleteVbo(it) }

        val spec = pendingTruck
        val livery = pendingLivery
        val trailer = pendingTrailer
        tractorMesh = LowPolyMeshBuilder.buildAmericanTractor(spec, livery)
        cabInteriorMesh = LowPolyMeshBuilder.buildCabInteriorAndSleeper(spec, livery, includeExteriorHood = false)
        steeringWheelMesh = LowPolyMeshBuilder.buildSteeringWheelMesh(spec)
        gearShifterMesh = LowPolyMeshBuilder.buildGearShifterMesh()
        trailerMesh = LowPolyMeshBuilder.buildTrailer(trailer, livery)
        landingGearMesh = LowPolyMeshBuilder.buildTrailerLandingGearMesh()
        cabDoorMesh = LowPolyMeshBuilder.buildCabDoorMesh(livery)
        exteriorMirrorsMesh = LowPolyMeshBuilder.buildExteriorMirrorsMesh(spec)
        driverBodyMesh = LowPolyMeshBuilder.buildDriverBodyMesh()
        driverHeadMesh = LowPolyMeshBuilder.buildDriverHeadMesh()
        cabPedalMesh = LowPolyMeshBuilder.buildCabPedalMesh(isWideGas = false)
        cabGasPedalMesh = LowPolyMeshBuilder.buildCabPedalMesh(isWideGas = true)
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
            GLES20.glDeleteBuffers(1, intArrayOf(mesh.vboId), 0)
            mesh.vboId = 0
        }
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
        }
    }

    private fun compileProgram(vsSrc: String, fsSrc: String): Int {
        val vs = GLES20.glCreateShader(GLES20.GL_VERTEX_SHADER).also {
            GLES20.glShaderSource(it, vsSrc)
            GLES20.glCompileShader(it)
        }
        val fs = GLES20.glCreateShader(GLES20.GL_FRAGMENT_SHADER).also {
            GLES20.glShaderSource(it, fsSrc)
            GLES20.glCompileShader(it)
        }
        return GLES20.glCreateProgram().also {
            GLES20.glAttachShader(it, vs)
            GLES20.glAttachShader(it, fs)
            GLES20.glLinkProgram(it)
        }
    }
}
