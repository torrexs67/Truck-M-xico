package com.example.renderer

import com.example.data.TruckPaintLivery
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Ultra high-polygon smooth-normal 3D builder for the Kenvort T680-X #46 tri-axle aerodynamic tractor.
 * Uses dense lofted curved grids with averaged per-vertex normals and extended rear tri-axle chassis
 * aligned to HighPolyGeom.HITCH_OFFSET_M (3.55 m) for generous realistic trailer turning clearance.
 */
object AeroT680MeshBuilder {

    fun buildTractor(
        livery: TruckPaintLivery,
        includeWheels: Boolean = true,
        includeHood: Boolean = true
    ): MeshData {
        val b = LowPolyBuilder()
        val pR = livery.rgbPrimary[0]; val pG = livery.rgbPrimary[1]; val pB = livery.rgbPrimary[2]
        val dkR = 0.08f; val dkG = 0.085f; val dkB = 0.10f
        val chR = 0.14f; val chG = 0.15f; val chB = 0.18f
        val wellR = 0.055f; val wellG = 0.06f; val wellB = 0.08f
        val glR = 0.07f; val glG = 0.11f; val glB = 0.17f
        val sR = 0.78f; val sG = 0.81f; val sB = 0.86f

        val rearAxlesZ = floatArrayOf(-2.42f, -3.52f, -4.62f)
        val fifthZ = -HighPolyGeom.HITCH_OFFSET_M // -3.55f -> ~0.95 m clean turning clearance behind sleeper wall
        val rearBumperZ = -5.28f

        // 1. Extended Tri-Axle Frame Rails, Crossmembers, Axles & Fifth-Wheel Hitch
        for (side in floatArrayOf(-1f, 1f)) {
            val fx = side * 0.48f
            b.addBox(fx, 0.86f, -1.22f, 0.16f, 0.28f, 8.40f, chR, chG, chB)
            b.addBox(fx, 1.00f, -1.22f, 0.22f, 0.045f, 8.40f, 0.22f, 0.24f, 0.28f)
            b.addBox(fx, 0.72f, -1.22f, 0.22f, 0.045f, 8.40f, 0.20f, 0.22f, 0.26f)
        }
        for (cz in floatArrayOf(-5.02f, -4.06f, -2.98f, -1.92f, -0.82f, 0.26f, 1.38f)) {
            b.addBox(0f, 0.84f, cz, 1.02f, 0.20f, 0.16f, 0.16f, 0.18f, 0.21f)
        }
        b.addBox(0f, 0.90f, -1.04f, 0.94f, 0.10f, 7.82f, 0.10f, 0.11f, 0.14f)
        b.addCylinderZ(0f, 0.60f, rearAxlesZ.last(), 0.65f, 0.07f, 16, 0.22f, 0.24f, 0.28f)

        for (az in rearAxlesZ) {
            b.addBox(0f, 0.52f, az, 1.98f, 0.13f, 0.15f, chR, chG, chB)
            b.addCylinderZ(0f, 0.54f, az - 0.22f, az + 0.22f, 0.23f, 20, 0.19f, 0.21f, 0.24f)
            for (sx in floatArrayOf(-0.62f, 0.62f)) {
                b.addCylinderY(sx, 0.56f, az, 0.14f, 0.14f, 0.28f, 16, 0.08f, 0.09f, 0.11f)
                b.addCylinderY(sx * 0.78f, 0.54f, az + 0.18f, 0.032f, 0.032f, 0.34f, 10, sR, sG, sB)
            }
            for (bx in floatArrayOf(-0.82f, 0.82f)) {
                b.addCylinderZ(bx, 0.64f, az + 0.12f, az + 0.26f, 0.08f, 14, 0.22f, 0.24f, 0.28f)
            }
        }

        // Visible curved matte-black under-chassis DPF diesel exhaust tailpipes (LOCKED to ExhaustSmokeSystem.PIPES_T680_46!)
        for (side in floatArrayOf(-1f, 1f)) {
            addCurvedExhaustTailpipe(b, side)
        }

        // Wide open catwalk deck behind sleeper & seated fifth-wheel plate
        b.addBox(0f, 1.02f, -2.68f, 1.62f, 0.07f, 0.96f, dkR, dkG, dkB)
        b.addBox(0f, 1.06f, -2.68f, 1.48f, 0.025f, 0.82f, 0.22f, 0.24f, 0.28f)
        b.addBox(0f, 1.04f, fifthZ, 1.24f, 0.06f, 1.08f, 0.20f, 0.22f, 0.26f)
        b.addTaperedBox(0f, 1.07f, fifthZ, 1.08f, 0.98f, 0.92f, 0.86f, 0.13f, r = 0.25f, g = 0.27f, b = 0.31f)
        b.addBox(0f, 1.09f, fifthZ - 0.40f, 0.28f, 0.07f, 0.26f, wellR, wellG, wellB)

        // Smooth contoured rear matte-black bumper, mudflaps, taillights & 3 ultra-smooth 28-segment rear fenders
        HighPolyGeom.addRoundedBarX(b, 0f, 0.80f, rearBumperZ, 2.28f, 0.13f, 0.09f, dkR, dkG, dkB, rings = 16)
        for (side in floatArrayOf(-1f, 1f)) {
            b.addBox(side * 1.00f, 0.50f, rearBumperZ - 0.04f, 0.56f, 0.52f, 0.055f, 0.06f, 0.07f, 0.09f)
            b.addBox(side * 0.82f, 0.82f, rearBumperZ - 0.09f, 0.28f, 0.12f, 0.04f, 0.98f, 0.15f, 0.13f)
            for (az in rearAxlesZ) {
                HighPolyGeom.addSmoothArchFender(
                    b, side * 1.07f, 0.52f, az, 0.58f, 0.588f,
                    pR * 0.98f, pG * 0.98f, pB * 0.98f,
                    wellR, wellG, wellB,
                    segs = 28
                )
            }
        }
        // Pogo stick T-bar hose hanger with 3 compact brass/steel gladhand clamp sockets (dynamic coiled hoses attach here)
        b.addCylinderY(0f, 1.04f, -2.85f, 0.028f, 0.026f, 0.90f, 14, dkR, dkG, dkB)
        b.addBox(0f, 1.92f, -2.85f, 0.62f, 0.045f, 0.055f, 0.28f, 0.30f, 0.34f)
        b.addCylinderZ(-0.24f, 1.92f, -2.90f, -2.80f, 0.036f, 14, 0.82f, 0.20f, 0.18f)
        b.addCylinderZ(0.24f, 1.92f, -2.90f, -2.80f, 0.036f, 14, 0.18f, 0.48f, 0.88f)
        b.addCylinderZ(0f, 1.92f, -2.90f, -2.80f, 0.034f, 14, 0.18f, 0.76f, 0.34f)
        // Radiator/engine-bay bulkhead shadow backing
        b.addBox(0f, 1.68f, -0.18f, 2.26f, 1.44f, 0.40f, chR, chG, chB)
        b.addBox(0f, 1.38f, 1.24f, 2.12f, 0.86f, 0.50f, wellR, wellG, wellB)

        // 2. Ultra-Smooth 24×10 Wrap-Around Aero Front Bumper
        addSmoothAeroBumper(b, pR, pG, pB, dkR, dkG, dkB, wellR, wellG, wellB)

        // 3. Smooth 16×10 Contoured Gunmetal Aero Side Skirts + Dual Rows of 24-Seg Amber LED Chicken Lights
        addSmoothAeroSideSkirts(b, pR, pG, pB, dkR, dkG, dkB, wellR, wellG, wellB)

        // 4. Ultra-Smooth 28-Seg Front Fenders + Swept-Back Projector Headlights
        val fCenterZ = 2.25f
        for (side in floatArrayOf(-1f, 1f)) {
            addSmoothFrontFenderArch(b, side, fCenterZ, pR, pG, pB, wellR, wellG, wellB)
            addSweptHeadlightPod(b, side, dkR, dkG, dkB, wellR, wellG, wellB)
        }

        // 5. Optional Ultra-Smooth 20×24 Lofted Sloped Hood (Garage preview; driving uses buildHoodOnly)
        if (includeHood) {
            addSmoothSlopedHood(b, worldSpace = true, pR = pR, pG = pG, pB = pB, dkR = dkR, dkG = dkG, dkB = dkB, wellR = wellR, wellG = wellG, wellB = wellB)
        }

        // 6. Cab Structure (aligned identically with interior/driver/pedals/steering wheel!)
        b.addBox(0f, 1.29f, 0.48f, 2.30f, 0.28f, 1.40f, pR * 0.94f, pG * 0.94f, pB * 0.94f)
        b.addBox(0f, 1.66f, 1.15f, 2.26f, 0.98f, 0.14f, pR, pG, pB)
        for (side in floatArrayOf(-1f, 1f)) {
            b.addTaperedBox(side * 1.08f, 2.12f, 1.12f, 0.13f, 0.13f, 0.12f, 0.12f, 0.82f, topDz = -0.09f, r = pR * 0.95f, g = pG * 0.95f, b = pB * 0.95f)
            b.addBox(side * 1.11f, 2.16f, -0.22f, 0.15f, 1.62f, 0.18f, pR * 0.96f, pG * 0.96f, pB * 0.96f)
        }
        // Smooth passenger door skin
        b.addBox(-1.16f, 1.79f, 0.46f, 0.08f, 0.78f, 1.36f, pR, pG, pB)
        b.addCylinderZ(-1.21f, 1.94f, -0.02f, 0.18f, 0.024f, 14, dkR, dkG, dkB)
        b.addBox(-1.16f, 2.50f, 1.06f, 0.07f, 0.74f, 0.09f, pR * 0.92f, pG * 0.92f, pB * 0.92f)
        b.addBox(-1.16f, 2.50f, -0.16f, 0.07f, 0.74f, 0.09f, pR * 0.92f, pG * 0.92f, pB * 0.92f)

        if (includeHood) {
            b.addTaperedBox(0f, 2.13f, 1.08f, 2.08f, 0.08f, 2.04f, 0.06f, 0.76f, topDz = -0.09f, r = glR, g = glG, b = glB)
            b.addBox(-1.17f, 2.50f, 0.46f, 0.04f, 0.66f, 1.18f, glR, glG, glB)
            b.addBox(1.16f, 1.79f, 0.46f, 0.08f, 0.78f, 1.36f, pR, pG, pB)
            b.addCylinderZ(1.21f, 1.94f, -0.02f, 0.18f, 0.024f, 14, dkR, dkG, dkB)
            b.addBox(1.17f, 2.50f, 0.46f, 0.04f, 0.66f, 1.18f, glR, glG, glB)
            b.addBox(1.16f, 2.50f, 1.06f, 0.07f, 0.74f, 0.09f, pR * 0.92f, pG * 0.92f, pB * 0.92f)
            b.addBox(1.16f, 2.50f, -0.16f, 0.07f, 0.74f, 0.09f, pR * 0.92f, pG * 0.92f, pB * 0.92f)
        }

        // Smooth curved sun visor + 5 round amber marker LEDs
        addSmoothSunVisor(b, dkR, dkG, dkB)

        // 7. Ultra-Smooth 22×24 Studio Sleeper & Sweeping Curved Roof Deflector Dome!
        addSmoothStudioSleeperAndRoof(b, pR, pG, pB, dkR, dkG, dkB, glR, glG, glB)

        // 8. Ultra-High-Poly 40-Segment Dark Alloy Wheels w/ Brake Rotors (showroom preview)
        if (includeWheels) {
            addHighPolyDarkWheel(b, -1.10f, 0.52f, 2.25f, 0.30f, 0.52f)
            addHighPolyDarkWheel(b, 1.10f, 0.52f, 2.25f, 0.30f, 0.52f)
            for (az in rearAxlesZ) {
                addHighPolyDarkWheel(b, -1.08f, 0.52f, az, 0.42f, 0.52f)
                addHighPolyDarkWheel(b, 1.08f, 0.52f, az, 0.42f, 0.52f)
            }
        }
        return b.build()
    }

    /** Tilt-hood mesh pivoted at (0, 1.08, 2.94) for live open/close hood inspection while driving. */
    fun buildHoodOnly(livery: TruckPaintLivery): MeshData {
        val b = LowPolyBuilder()
        val pR = livery.rgbPrimary[0]; val pG = livery.rgbPrimary[1]; val pB = livery.rgbPrimary[2]
        addSmoothSlopedHood(
            b,
            worldSpace = false,
            pR = pR, pG = pG, pB = pB,
            dkR = 0.08f, dkG = 0.085f, dkB = 0.10f,
            wellR = 0.055f, wellG = 0.06f, wellB = 0.08f
        )
        return b.build()
    }

    /** Smooth curved aero door & hood mirrors for live driving view. */
    fun buildMirrorsOnly(): MeshData {
        val b = LowPolyBuilder()
        addSmoothAeroMirrors(b, 0.26f, 0.275f, 0.295f, 0.08f, 0.09f, 0.10f)
        return b.build()
    }

    /** High-poly 40-segment matte-black multi-spoke alloy wheel mesh with inner brake rotor. */
    fun buildHighPolyDarkWheelMesh(width: Float, radius: Float): MeshData {
        val b = LowPolyBuilder()
        addHighPolyDarkWheel(b, 0f, 0f, 0f, width, radius)
        return b.build()
    }

    private fun addHighPolyDarkWheel(b: LowPolyBuilder, cx: Float, cy: Float, cz: Float, width: Float, radius: Float) {
        b.addWheelX(cx, cy, cz, width, radius, sides = 40, darkAlloy = true)
        val hx = width * 0.5f
        // Inner machined brake rotor disc recessed along the X axle, visible cleanly through alloy spokes
        val rotorR = radius * 0.48f
        b.addCylinderX(cx + hx - 0.068f, cx + hx - 0.040f, cy, cz, rotorR, 24, 0.44f, 0.46f, 0.50f)
        b.addCylinderX(cx - hx + 0.040f, cx - hx + 0.068f, cy, cz, rotorR, 24, 0.44f, 0.46f, 0.50f)
        val spokeCount = 10
        for (i in 0 until spokeCount) {
            val ang = (i * (2.0 * PI / spokeCount)).toFloat()
            val vy = cy + sin(ang) * (radius * 0.43f)
            val vz = cz + cos(ang) * (radius * 0.43f)
            b.addBox(cx + hx + 0.008f, vy, vz, 0.016f, 0.056f, 0.056f, 0.04f, 0.045f, 0.055f)
            b.addBox(cx - hx - 0.008f, vy, vz, 0.016f, 0.056f, 0.056f, 0.04f, 0.045f, 0.055f)
            // Properly X-axis-aligned chrome lug nuts around the wheel hub
            val lugY = cy + sin(ang + 0.314f) * (radius * 0.27f)
            val lugZ = cz + cos(ang + 0.314f) * (radius * 0.27f)
            b.addCylinderX(cx + hx - 0.010f, cx + hx + 0.022f, lugY, lugZ, 0.016f, 10, 0.78f, 0.81f, 0.86f)
            b.addCylinderX(cx - hx - 0.022f, cx - hx + 0.010f, lugY, lugZ, 0.016f, 10, 0.78f, 0.81f, 0.86f)
        }
        // Machined dark center hub cap & axle flange aligned along X
        b.addCylinderX(cx + hx - 0.026f, cx + hx + 0.028f, cy, cz, radius * 0.17f, 20, 0.18f, 0.20f, 0.24f)
        b.addCylinderX(cx - hx - 0.028f, cx - hx + 0.026f, cy, cz, radius * 0.17f, 20, 0.18f, 0.20f, 0.24f)
        b.addCylinderX(cx + hx + 0.020f, cx + hx + 0.042f, cy, cz, radius * 0.095f, 16, 0.62f, 0.65f, 0.70f)
        b.addCylinderX(cx - hx - 0.042f, cx - hx - 0.020f, cy, cz, radius * 0.095f, 16, 0.62f, 0.65f, 0.70f)
    }

    /** Ultra-smooth 14×16 curved under-chassis DPF exhaust pipe exiting EXACTLY at ExhaustSmokeSystem.PIPES_T680_46 (±1.02, 0.44, -1.24). */
    private fun addCurvedExhaustTailpipe(b: LowPolyBuilder, side: Float) {
        val segs = 16
        val rings = 14
        val rPipe = 0.068f
        val pts = Array(rings) { i ->
            val t = i.toFloat() / (rings - 1f)
            val px = side * (0.58f + t * 0.44f)
            val py = 0.62f - t * 0.18f + sin(t * PI.toFloat()) * 0.03f
            val pz = -0.36f - t * 0.88f
            HighPolyGeom.V3(px, py, pz)
        }
        val grid = Array(rings) { rIdx ->
            val c = pts[rIdx]
            val pNext = pts[(rIdx + 1).coerceAtMost(rings - 1)]
            val pPrev = pts[(rIdx - 1).coerceAtLeast(0)]
            val tx = pNext.x - pPrev.x; val ty = pNext.y - pPrev.y; val tz = pNext.z - pPrev.z
            val tLen = sqrt(tx * tx + ty * ty + tz * tz).coerceAtLeast(1e-5f)
            val nx0 = tx / tLen; val ny0 = ty / tLen; val nz0 = tz / tLen
            val ux = -nz0; val uy = 0f; val uz = nx0
            val uLen = sqrt(ux * ux + uz * uz).coerceAtLeast(1e-5f)
            val uX = ux / uLen; val uZ = uz / uLen
            val vX = ny0 * uZ; val vY = nz0 * uX - nx0 * uZ; val vZ = -ny0 * uX
            Array(segs + 1) { j ->
                val a = (j.toFloat() / segs) * (2f * PI.toFloat())
                val ca = cos(a); val sa = sin(a)
                HighPolyGeom.V3(
                    c.x + (uX * ca + vX * sa) * rPipe,
                    c.y + (uy * ca + vY * sa) * rPipe,
                    c.z + (uZ * ca + vZ * sa) * rPipe
                )
            }
        }
        HighPolyGeom.emitLoftedGrid(b, grid, closedU = true, r = 0.14f, g = 0.15f, bl = 0.17f, flip = false)
        val tip = pts.last()
        b.addCylinderZ(tip.x, tip.y, tip.z - 0.02f, tip.z + 0.02f, rPipe * 0.84f, 16, 0.03f, 0.03f, 0.04f)
    }

    /** Ultra-smooth 24×10 wrap-around aerodynamic front bumper + lower chin spoiler lip. */
    private fun addSmoothAeroBumper(
        b: LowPolyBuilder,
        pR: Float, pG: Float, pB: Float,
        dkR: Float, dkG: Float, dkB: Float,
        wellR: Float, wellG: Float, wellB: Float
    ) {
        val uSteps = 24
        val vSteps = 10
        val grid = Array(vSteps + 1) { v ->
            val tv = v.toFloat() / vSteps
            val y = 0.28f + tv * 0.56f
            val yBulge = sin(tv * PI.toFloat()) * 0.105f
            Array(uSteps + 1) { u ->
                val tu = -1f + 2f * (u.toFloat() / uSteps)
                val x = tu * 1.28f
                val wrap = (tu * tu) * 0.38f + (abs(tu).pow(4f)) * 0.16f
                val z = 3.24f + yBulge - wrap
                HighPolyGeom.V3(x, y, z)
            }
        }
        HighPolyGeom.emitLoftedGrid(b, grid, closedU = false, r = pR * 0.96f, g = pG * 0.96f, bl = pB * 0.96f, flip = true)
        val lipGrid = Array(5) { v ->
            val y = 0.22f + v * 0.020f
            Array(uSteps + 1) { u ->
                val tu = -1f + 2f * (u.toFloat() / uSteps)
                val wrap = (tu * tu) * 0.36f + (abs(tu).pow(4f)) * 0.14f
                HighPolyGeom.V3(tu * 1.26f, y, 3.22f - wrap + v * 0.01f)
            }
        }
        HighPolyGeom.emitLoftedGrid(b, lipGrid, closedU = false, r = dkR, g = dkG, bl = dkB, flip = true)
        // Lower bumper backing shell & recessed cooling intake slats (flush with curved bumper front)
        b.addBox(0f, 0.56f, 3.06f, 2.28f, 0.52f, 0.34f, wellR, wellG, wellB)
        b.addBox(0f, 0.48f, 3.28f, 1.18f, 0.20f, 0.05f, wellR, wellG, wellB)
        b.addBox(0f, 0.54f, 3.30f, 1.12f, 0.028f, 0.036f, 0.24f, 0.26f, 0.30f)
        b.addBox(0f, 0.44f, 3.30f, 1.12f, 0.028f, 0.036f, 0.24f, 0.26f, 0.30f)
        for (side in floatArrayOf(-1f, 1f)) {
            b.addCylinderZ(side * 0.94f, 0.48f, 2.92f, 3.07f, 0.082f, 20, wellR, wellG, wellB)
            b.addCylinderZ(side * 0.94f, 0.48f, 3.04f, 3.09f, 0.058f, 20, 0.98f, 0.98f, 0.92f)
        }
    }

    /** Open 28-segment circular front wheel-arch fender hugging the 0.52m steer tire cleanly with ZERO clipping. */
    private fun addSmoothFrontFenderArch(
        b: LowPolyBuilder,
        side: Float,
        cz: Float,
        pR: Float, pG: Float, pB: Float,
        wellR: Float, wellG: Float, wellB: Float
    ) {
        val segs = 28
        val innerX = side * 0.78f
        val midInX = side * 1.00f
        val midX = side * 1.20f
        val outerX = side * 1.275f
        val rLiner = 0.595f
        val rOuter = 0.655f
        val cy = 0.52f
        val grid = Array(6) { row ->
            Array(segs + 1) { i ->
                val a = -0.06f + (i.toFloat() / segs) * (PI.toFloat() + 0.12f)
                val dz = cos(a)
                val dy = sin(a).coerceAtLeast(-0.04f)
                when (row) {
                    0 -> HighPolyGeom.V3(innerX, cy + dy * rOuter, cz + dz * rOuter)
                    1 -> HighPolyGeom.V3(midInX, cy + dy * (rOuter + 0.022f), cz + dz * (rOuter + 0.022f))
                    2 -> HighPolyGeom.V3(midX, cy + dy * (rOuter + 0.028f), cz + dz * (rOuter + 0.028f))
                    3 -> HighPolyGeom.V3(outerX, cy + dy * (rOuter - 0.018f), cz + dz * (rOuter - 0.018f))
                    4 -> HighPolyGeom.V3(outerX - side * 0.012f, cy + dy * (rOuter - 0.048f), cz + dz * (rOuter - 0.048f))
                    else -> HighPolyGeom.V3(outerX - side * 0.032f, cy + dy * rLiner, cz + dz * rLiner)
                }
            }
        }
        HighPolyGeom.emitLoftedGrid(b, grid, closedU = false, r = pR * 0.97f, g = pG * 0.97f, bl = pB * 0.97f, flip = side < 0f)
        // Curved inner dark wheel-well liner strictly ABOVE the tire (radius 0.595m vs 0.52m tire -> 7.5 cm clean air gap!)
        val linerGrid = Array(2) { row ->
            val lx = if (row == 0) side * 0.78f else outerX - side * 0.032f
            Array(segs + 1) { i ->
                val a = -0.04f + (i.toFloat() / segs) * (PI.toFloat() + 0.08f)
                HighPolyGeom.V3(lx, cy + sin(a).coerceAtLeast(-0.02f) * rLiner, cz + cos(a) * rLiner)
            }
        }
        HighPolyGeom.emitLoftedGrid(b, linerGrid, closedU = false, r = wellR, g = wellG, bl = wellB, flip = side > 0f)
        // Inner engine-bay splash wall strictly INSIDE the tire inner face (±0.95m -> clear by 17 cm!)
        b.addBox(side * 0.74f, 0.80f, cz, 0.06f, 0.62f, 1.16f, wellR, wellG, wellB)
        // Smooth front shoulder fill connecting fender front cleanly down into wrap-around bumper
        b.addTaperedBox(side * 1.03f, 0.82f, 2.74f, 0.44f, 0.34f, 0.40f, 0.30f, 0.28f, r = pR * 0.96f, g = pG * 0.96f, b = pB * 0.96f)
    }

    /** Sleek swept-back cat-eye projector headlight pods hugging the curved front fender shoulders. */
    private fun addSweptHeadlightPod(
        b: LowPolyBuilder,
        side: Float,
        dkR: Float, dkG: Float, dkB: Float,
        wellR: Float, wellG: Float, wellB: Float
    ) {
        val x = side * 0.99f
        b.addCylinderZ(x, 1.15f, 2.84f, 3.04f, 0.145f, 20, wellR, wellG, wellB)
        b.addCylinderZ(x - side * 0.06f, 1.15f, 3.00f, 3.07f, 0.088f, 18, 0.98f, 0.99f, 1.0f)
        b.addCylinderZ(x + side * 0.09f, 1.15f, 2.97f, 3.04f, 0.070f, 18, 0.94f, 0.96f, 1.0f)
        b.addCylinderZ(side * 1.18f, 1.16f, 2.88f, 2.99f, 0.065f, 16, 1.0f, 0.58f, 0.08f)
        HighPolyGeom.addRoundedBarX(b, side * 1.06f, 1.24f, 2.90f, 0.34f, 0.022f, 0.11f, dkR, dkG, dkB, rings = 12)
    }

    /**
     * Ultra-smooth 20×24 lofted aerodynamic sloped hood.
     * When worldSpace = false, pivots at the real hood hinge (0, 1.08, 2.94).
     */
    private fun addSmoothSlopedHood(
        b: LowPolyBuilder,
        worldSpace: Boolean,
        pR: Float, pG: Float, pB: Float,
        dkR: Float, dkG: Float, dkB: Float,
        wellR: Float, wellG: Float, wellB: Float
    ) {
        val oy = if (worldSpace) 0f else -1.08f
        val oz = if (worldSpace) 0f else -2.94f

        val zStations = 20
        val uSteps = 24
        val zFront = 3.04f
        val zBack = 1.12f

        val grid = Array(zStations + 1) { s ->
            val t = s.toFloat() / zStations
            val z = zFront + (zBack - zFront) * t
            val halfW = 0.78f + 0.16f * (t.pow(0.75f))
            val baseY = 1.02f + 0.08f * t
            val topY = 1.88f + 0.30f * sin(t * (PI.toFloat() * 0.5f)) + 0.04f * t
            val h = topY - baseY
            Array(uSteps + 1) { u ->
                val a = (u.toFloat() / uSteps) * PI.toFloat()
                val ca = cos(a); val sa = sin(a)
                val x = (if (ca >= 0f) -1f else 1f) * abs(ca).pow(0.56f) * halfW
                val y = baseY + (sa.pow(0.60f)) * h
                val bulge = if (sa > 0.78f) ((sa - 0.78f) / 0.22f) * 0.034f * (0.3f + 0.7f * t) else 0f
                val nz = if (s == 0) z + 0.03f * sa else z
                HighPolyGeom.V3(x, y + bulge + oy, nz + oz)
            }
        }
        HighPolyGeom.emitLoftedGrid(b, grid, closedU = false, r = pR * 1.02f, g = pG * 1.02f, bl = pB * 1.02f, flip = true)

        // Solid dark front apron/radiator bulkhead sealing hood nose cleanly to bumper (zero see-through gap!)
        b.addBox(0f, 1.38f + oy, zFront - 0.04f + oz, 1.50f, 0.88f, 0.16f, wellR, wellG, wellB)
        b.addBox(0f, 0.94f + oy, zFront - 0.06f + oz, 1.72f, 0.24f, 0.22f, pR * 0.95f, pG * 0.95f, pB * 0.95f)

        // Hood-hugging contoured matte-black center aero crease (follows exact sloped topY(t) — nothing floats or sticks out!)
        val spearSteps = 12
        val spearGrid = Array(spearSteps + 1) { s ->
            val t = 0.06f + (s.toFloat() / spearSteps) * 0.88f
            val z = zFront + (zBack - zFront) * t
            val topY = 1.88f + 0.30f * sin(t * (PI.toFloat() * 0.5f)) + 0.04f * t + 0.036f
            arrayOf(
                HighPolyGeom.V3(-0.022f, topY - 0.008f + oy, z + oz),
                HighPolyGeom.V3(0f, topY + 0.014f + oy, z + oz),
                HighPolyGeom.V3(0.022f, topY - 0.008f + oy, z + oz)
            )
        }
        HighPolyGeom.emitLoftedGrid(b, spearGrid, closedU = false, r = dkR, g = dkG, bl = dkB, flip = false)
        for (side in floatArrayOf(-1f, 1f)) {
            b.addTaperedBox(side * 0.87f, 1.84f + oy, 1.98f + oz, 0.042f, 1.38f, 0.038f, 1.32f, 0.06f, topDz = -0.09f, r = dkR, g = dkG, b = dkB)
            b.addBox(side * 0.88f, 1.90f + oy, 1.98f + oz, 0.028f, 0.026f, 1.24f, 0.24f, 0.26f, 0.29f)
            addNumber46Decal(b, side * 0.90f, 1.44f + oy, 2.66f + oz, scale = 0.165f, side = side, r = dkR, g = dkG, bl = dkB)
            if (!worldSpace) {
                b.addBox(side * 0.93f, 0.30f, -1.78f, 0.055f, 0.16f, 0.05f, dkR, dkG, dkB)
            }
        }
        // Sleek contoured hood-flush grille surround frame (zero protruding knobs/bars!)
        val gZ = zFront + 0.02f + oz
        b.addBox(0f, 1.44f + oy, gZ, 1.38f, 0.80f, 0.06f, wellR, wellG, wellB)
        b.addBox(0f, 1.83f + oy, gZ + 0.026f, 1.42f, 0.055f, 0.042f, 0.66f, 0.69f, 0.74f)
        b.addBox(0f, 1.05f + oy, gZ + 0.026f, 1.36f, 0.055f, 0.042f, 0.66f, 0.69f, 0.74f)
        for (side in floatArrayOf(-1f, 1f)) {
            b.addTaperedBox(side * 0.69f, 1.04f + oy, gZ + 0.022f, 0.068f, 0.055f, 0.068f, 0.055f, 0.80f, topDx = side * 0.04f, r = 0.64f, g = 0.67f, b = 0.72f)
        }
        // Clean flush horizontal sculpted grille slats + sleek recessed emblem badge
        for (sy in floatArrayOf(1.18f, 1.31f, 1.44f, 1.57f, 1.70f)) {
            b.addBox(0f, sy + oy, gZ + 0.036f, 1.30f, 0.028f, 0.030f, 0.34f, 0.36f, 0.40f)
        }
        b.addCylinderZ(0f, 1.83f + oy, gZ + 0.028f, gZ + 0.054f, 0.044f, 18, 0.84f, 0.14f, 0.14f)
        b.addBox(0f, 1.83f + oy, gZ + 0.056f, 0.058f, 0.014f, 0.012f, 0.96f, 0.97f, 0.99f)
    }

    /** Ultra-smooth 16×10 contoured aero side skirts with rounded rails & 24-segment amber LED chicken lights. */
    private fun addSmoothAeroSideSkirts(
        b: LowPolyBuilder,
        pR: Float, pG: Float, pB: Float,
        dkR: Float, dkG: Float, dkB: Float,
        wellR: Float, wellG: Float, wellB: Float
    ) {
        val zSteps = 16
        for (side in floatArrayOf(-1f, 1f)) {
            val sx = side * 1.20f
            val grid = Array(10) { row ->
                val tr = row.toFloat() / 9f
                val y = 0.42f + tr * 0.70f
                val baseBulge = sin(tr * PI.toFloat()) * 0.06f
                Array(zSteps + 1) { s ->
                    val t = s.toFloat() / zSteps
                    val z = 1.52f - t * 2.96f // Clean clearance behind front tire (1.73m) & sweeps into tri-axle fender!
                    val flare = sin(t * PI.toFloat()) * 0.04f
                    HighPolyGeom.V3(side * (1.14f + baseBulge + flare), y, z)
                }
            }
            HighPolyGeom.emitLoftedGrid(b, grid, closedU = false, r = pR * 0.94f, g = pG * 0.94f, bl = pB * 0.94f, flip = side > 0f)

            b.addBox(side * 1.22f, 0.68f, 0.90f, 0.14f, 0.34f, 0.92f, wellR, wellG, wellB)
            b.addBox(side * 1.25f, 0.54f, 0.90f, 0.10f, 0.040f, 0.84f, 0.30f, 0.32f, 0.36f)
            b.addBox(side * 1.25f, 0.80f, 0.90f, 0.10f, 0.040f, 0.84f, 0.30f, 0.32f, 0.36f)

            b.addTaperedBox(sx, 0.46f, -1.46f, 0.14f, 0.56f, 0.11f, 0.32f, 0.52f, topDz = -0.18f, r = dkR, g = dkG, b = dkB)

            HighPolyGeom.addRoundedBarZ(b, side * 1.23f, 1.08f, -0.02f, 3.02f, 0.036f, 0.036f, dkR, dkG, dkB, rings = 14)
            for (i in 0..9) {
                val lz = 1.24f - i * 0.28f
                b.addCylinderY(side * 1.275f, 1.058f, lz, 0.026f, 0.026f, 0.042f, 24, 1.0f, 0.48f, 0.08f)
            }
            HighPolyGeom.addRoundedBarZ(b, side * 1.24f, 0.40f, -0.02f, 3.12f, 0.042f, 0.040f, dkR, dkG, dkB, rings = 14)
            for (i in 0..12) {
                val lz = 1.28f - i * 0.22f
                b.addCylinderY(side * 1.288f, 0.378f, lz, 0.026f, 0.026f, 0.042f, 24, 1.0f, 0.42f, 0.08f)
            }
        }
    }

    /** Ultra-smooth 22×24 studio sleeper & sweeping curved roof deflector dome. */
    private fun addSmoothStudioSleeperAndRoof(
        b: LowPolyBuilder,
        pR: Float, pG: Float, pB: Float,
        dkR: Float, dkG: Float, dkB: Float,
        glR: Float, glG: Float, glB: Float
    ) {
        val backZ = -2.30f

        val slZSteps = 14
        val slUSteps = 24
        val slGrid = Array(slZSteps + 1) { s ->
            val t = s.toFloat() / slZSteps
            val z = -0.22f + (backZ + 0.22f) * t
            val halfW = 1.195f - 0.015f * t
            val baseY = 1.06f
            val topY = 3.12f + 0.34f * t
            val h = topY - baseY
            Array(slUSteps + 1) { u ->
                val a = (u.toFloat() / slUSteps) * PI.toFloat()
                val ca = cos(a); val sa = sin(a)
                val x = (if (ca >= 0f) -1f else 1f) * abs(ca).pow(0.24f) * halfW
                val y = baseY + (sa.pow(0.28f)) * h
                HighPolyGeom.V3(x, y, z)
            }
        }
        HighPolyGeom.emitLoftedGrid(b, slGrid, closedU = false, r = pR, g = pG, bl = pB, flip = true)

        val rfZSteps = 22
        val rfUSteps = 24
        val rfFrontZ = 0.96f
        val rfGrid = Array(rfZSteps + 1) { s ->
            val t = s.toFloat() / rfZSteps
            val z = rfFrontZ + (backZ - rfFrontZ) * t
            val curve = sin(t * (PI.toFloat() * 0.5f)).pow(0.78f)
            val deckY = 2.86f + 0.14f * t
            val crownY = 2.94f + 1.06f * curve
            val h = (crownY - deckY).coerceAtLeast(0.08f)
            val halfW = 1.09f + 0.10f * curve
            Array(rfUSteps + 1) { u ->
                val a = (u.toFloat() / rfUSteps) * PI.toFloat()
                val ca = cos(a); val sa = sin(a)
                val x = (if (ca >= 0f) -1f else 1f) * abs(ca).pow(0.40f) * halfW
                val y = deckY + (sa.pow(0.48f)) * h
                HighPolyGeom.V3(x, y, z)
            }
        }
        HighPolyGeom.emitLoftedGrid(b, rfGrid, closedU = false, r = pR * 1.05f, g = pG * 1.05f, bl = pB * 1.05f, flip = true)

        b.addBox(0f, 2.52f, backZ - 0.04f, 2.38f, 2.94f, 0.14f, dkR, dkG, dkB)
        for (side in floatArrayOf(-1f, 1f)) {
            b.addTaperedBox(side * 1.17f, 1.05f, backZ - 0.01f, 0.10f, 0.24f, 0.09f, 0.22f, 2.95f, r = dkR, g = dkG, b = dkB)
        }
        b.addBox(0f, 2.74f, backZ - 0.12f, 0.50f, 0.13f, 0.06f, 1.0f, 0.96f, 0.84f)

        addSmoothStrobeBeacon(b, 0f, 3.55f, 0.14f, dkR, dkG, dkB)

        for (side in floatArrayOf(-1f, 1f)) {
            val fx = side * 1.195f
            addNumber46Decal(b, fx, 3.24f, -0.82f, scale = 0.26f, side = side, r = dkR, g = dkG, bl = dkB)
            b.addBox(fx - side * 0.008f, 3.24f, -1.52f, 0.045f, 0.26f, 0.86f, glR, glG, glB)
            HighPolyGeom.addRoundedBarZ(b, fx, 3.38f, -1.52f, 0.90f, 0.024f, 0.022f, dkR, dkG, dkB, rings = 12)
            HighPolyGeom.addRoundedBarZ(b, fx, 3.10f, -1.52f, 0.90f, 0.024f, 0.022f, dkR, dkG, dkB, rings = 12)
            addNorthAmericaFlagsDecal(b, fx + side * 0.008f, 2.98f, -1.36f, side = side)
            val doorZ = -1.34f
            b.addBox(fx + side * 0.005f, 2.24f, doorZ, 0.045f, 0.72f, 0.58f, dkR, dkG, dkB)
            HighPolyGeom.addRoundedBarZ(b, fx + side * 0.018f, 2.59f, doorZ, 0.58f, 0.018f, 0.020f, 0.76f, 0.79f, 0.83f, rings = 12)
            HighPolyGeom.addRoundedBarZ(b, fx + side * 0.018f, 1.89f, doorZ, 0.58f, 0.018f, 0.020f, 0.76f, 0.79f, 0.83f, rings = 12)
            b.addCylinderY(fx + side * 0.018f, 1.89f, doorZ + 0.28f, 0.020f, 0.020f, 0.70f, 12, 0.76f, 0.79f, 0.83f)
            b.addCylinderY(fx + side * 0.018f, 1.89f, doorZ - 0.28f, 0.020f, 0.020f, 0.70f, 12, 0.76f, 0.79f, 0.83f)
            for (k in 0..5) {
                val ly = 1.98f + k * 0.095f
                b.addBox(fx + side * 0.018f, ly, doorZ, 0.024f, 0.032f, 0.48f, 0.54f, 0.57f, 0.61f)
            }
            b.addBox(fx + side * 0.012f, 1.56f, doorZ, 0.034f, 0.30f, 0.44f, 0.78f, 0.80f, 0.84f)
            b.addBox(fx + side * 0.022f, 1.62f, doorZ, 0.022f, 0.12f, 0.34f, 0.94f, 0.95f, 0.97f)
            b.addBox(fx + side * 0.022f, 1.49f, doorZ, 0.022f, 0.10f, 0.34f, 0.82f, 0.14f, 0.14f)
        }
    }

    /** Smooth curved sun visor + 5 round amber roof marker LEDs. */
    private fun addSmoothSunVisor(b: LowPolyBuilder, dkR: Float, dkG: Float, dkB: Float) {
        val uSteps = 18
        val grid = Array(4) { row ->
            Array(uSteps + 1) { u ->
                val tu = -1f + 2f * (u.toFloat() / uSteps)
                val x = tu * 1.13f
                val arch = (1f - tu * tu) * 0.058f
                val tr = row.toFloat() / 3f
                val z = 1.24f - (tu * tu) * 0.14f + (0.04f - tr * 0.18f)
                val y = 2.74f + tr * 0.21f + arch * (1f - tr * 0.3f)
                HighPolyGeom.V3(x, y, z)
            }
        }
        HighPolyGeom.emitLoftedGrid(b, grid, closedU = false, r = dkR, g = dkG, bl = dkB, flip = true)
        for (lx in floatArrayOf(-0.74f, -0.37f, 0f, 0.37f, 0.74f)) {
            val zOff = 1.06f - (lx * lx) * 0.06f
            b.addCylinderZ(lx, 2.98f, zOff, zOff + 0.08f, 0.045f, 16, 1.0f, 0.62f, 0.06f)
        }
    }

    /** Ultra-smooth 20×10 rounded amber roof strobe beacon dome. */
    private fun addSmoothStrobeBeacon(b: LowPolyBuilder, cx: Float, cy: Float, cz: Float, dkR: Float, dkG: Float, dkB: Float) {
        b.addCylinderY(cx, cy, cz, 0.105f, 0.092f, 0.065f, 20, dkR, dkG, dkB)
        val rings = 10
        val segs = 20
        val grid = Array(rings + 1) { r ->
            val tv = r.toFloat() / rings
            val phi = tv * (PI.toFloat() * 0.5f)
            val rad = cos(phi) * 0.088f
            val y = cy + 0.065f + sin(phi) * 0.125f
            Array(segs + 1) { s ->
                val a = (s.toFloat() / segs) * (2f * PI.toFloat())
                HighPolyGeom.V3(cx + cos(a) * rad, y, cz + sin(a) * rad)
            }
        }
        HighPolyGeom.emitLoftedGrid(b, grid, closedU = true, r = 1.0f, g = 0.44f, bl = 0.05f, flip = false)
    }

    /** Sleek low-profile flat-backed aero door mirrors (strictly forward of live glass so zero gray oval blocks the cab view!). */
    private fun addSmoothAeroMirrors(b: LowPolyBuilder, pR: Float, pG: Float, pB: Float, dkR: Float, dkG: Float, dkB: Float) {
        for (side in floatArrayOf(-1f, 1f)) {
            // Slender horizontal bracket arm connecting strictly into the FORWARD backing shell (z = 1.06)
            b.addBox(side * 1.29f, 2.28f, 1.06f, 0.30f, 0.048f, 0.044f, dkR, dkG, dkB)
            // Thin sculpted dark-gunmetal backing frame strictly forward of live mirror quad (z = 0.985)
            b.addBox(side * 1.42f, 2.38f, 1.06f, 0.22f, 0.48f, 0.055f, pR * 0.90f, pG * 0.90f, pB * 0.90f)
            b.addBox(side * 1.42f, 1.96f, 1.06f, 0.18f, 0.18f, 0.050f, dkR, dkG, dkB)
            // Slim fender-mounted convex aero mirror pod (flat-backed, zero protruding gray sphere!)
            b.addBox(side * 1.04f, 1.60f, 2.64f, 0.036f, 0.30f, 0.040f, dkR, dkG, dkB)
            b.addBox(side * 1.06f, 1.76f, 2.66f, 0.15f, 0.11f, 0.055f, dkR, dkG, dkB)
        }
    }

    /** Crisp 3D bar-stroke "46" unit decal oriented properly forward-to-back on both sides. */
    private fun addNumber46Decal(
        b: LowPolyBuilder, x: Float, y: Float, z: Float,
        scale: Float, side: Float, r: Float, g: Float, bl: Float
    ) {
        val dir = if (side > 0f) -1f else 1f
        val t = scale * 0.16f
        val d = 0.03f
        val z4 = z - dir * scale * 0.40f
        b.addBox(x, y + scale * 0.22f, z4 - dir * scale * 0.22f, d, scale * 0.56f, t, r, g, bl)
        b.addBox(x, y - scale * 0.02f, z4, d, t, scale * 0.56f, r, g, bl)
        b.addBox(x, y, z4 + dir * scale * 0.20f, d, scale * 0.98f, t, r, g, bl)
        val z6 = z + dir * scale * 0.40f
        b.addBox(x, y + scale * 0.42f, z6, d, t, scale * 0.54f, r, g, bl)
        b.addBox(x, y, z6 - dir * scale * 0.22f, d, scale * 0.96f, t, r, g, bl)
        b.addBox(x, y + scale * 0.02f, z6, d, t, scale * 0.52f, r, g, bl)
        b.addBox(x, y - scale * 0.42f, z6, d, t, scale * 0.54f, r, g, bl)
        b.addBox(x, y - scale * 0.20f, z6 + dir * scale * 0.22f, d, scale * 0.48f, t, r, g, bl)
    }

    /** Crisp North America 3-flag decal strip: Mexico | USA | Canada reading cleanly left-to-right on both sides. */
    private fun addNorthAmericaFlagsDecal(b: LowPolyBuilder, x: Float, y: Float, z: Float, side: Float) {
        val dir = if (side > 0f) -1f else 1f
        val d = 0.030f
        val fw = 0.30f; val fh = 0.19f
        val zm = z - dir * 0.33f
        b.addBox(x, y, zm - dir * (fw * 0.33f), d, fh, fw * 0.34f, 0.00f, 0.46f, 0.25f)
        b.addBox(x, y, zm, d, fh, fw * 0.34f, 0.96f, 0.96f, 0.96f)
        b.addBox(x + side * 0.006f, y, zm, 0.02f, 0.055f, 0.045f, 0.52f, 0.34f, 0.14f)
        b.addBox(x, y, zm + dir * (fw * 0.33f), d, fh, fw * 0.34f, 0.82f, 0.12f, 0.15f)
        val zu = z
        for (i in 0..4) {
            val sy = y + fh * 0.40f - i * (fh * 0.20f)
            val isRed = i % 2 == 0
            b.addBox(x, sy, zu, d, fh * 0.21f, fw, if (isRed) 0.78f else 0.96f, if (isRed) 0.12f else 0.96f, if (isRed) 0.16f else 0.96f)
        }
        b.addBox(x + side * 0.006f, y + fh * 0.22f, zu - dir * (fw * 0.26f), 0.022f, fh * 0.54f, fw * 0.46f, 0.10f, 0.20f, 0.54f)
        val zc = z + dir * 0.33f
        b.addBox(x, y, zc - dir * (fw * 0.36f), d, fh, fw * 0.28f, 0.85f, 0.10f, 0.12f)
        b.addBox(x, y, zc, d, fh, fw * 0.46f, 0.96f, 0.96f, 0.96f)
        b.addBox(x + side * 0.006f, y, zc, 0.02f, 0.075f, 0.065f, 0.85f, 0.10f, 0.12f)
        b.addBox(x, y, zc + dir * (fw * 0.36f), d, fh, fw * 0.28f, 0.85f, 0.10f, 0.12f)
    }
}
