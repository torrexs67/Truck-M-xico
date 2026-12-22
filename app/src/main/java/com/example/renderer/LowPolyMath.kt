package com.example.renderer

import android.opengl.Matrix
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class MeshData(
    var vertexBuffer: FloatBuffer?,
    val vertexCount: Int,
    var vboId: Int = 0
)

class LowPolyBuilder {
    private var data = FloatArray(4096)
    private var count = 0

    fun addSmoothTriangle(
        x1: Float, y1: Float, z1: Float, nx1: Float, ny1: Float, nz1: Float, r1: Float, g1: Float, b1: Float,
        x2: Float, y2: Float, z2: Float, nx2: Float, ny2: Float, nz2: Float, r2: Float, g2: Float, b2: Float,
        x3: Float, y3: Float, z3: Float, nx3: Float, ny3: Float, nz3: Float, r3: Float, g3: Float, b3: Float
    ) {
        pushVertex(x1, y1, z1, nx1, ny1, nz1, r1, g1, b1)
        pushVertex(x2, y2, z2, nx2, ny2, nz2, r2, g2, b2)
        pushVertex(x3, y3, z3, nx3, ny3, nz3, r3, g3, b3)
    }

    fun addSmoothQuad(
        x1: Float, y1: Float, z1: Float, nx1: Float, ny1: Float, nz1: Float, r1: Float, g1: Float, b1: Float,
        x2: Float, y2: Float, z2: Float, nx2: Float, ny2: Float, nz2: Float, r2: Float, g2: Float, b2: Float,
        x3: Float, y3: Float, z3: Float, nx3: Float, ny3: Float, nz3: Float, r3: Float, g3: Float, b3: Float,
        x4: Float, y4: Float, z4: Float, nx4: Float, ny4: Float, nz4: Float, r4: Float, g4: Float, b4: Float
    ) {
        pushVertex(x1, y1, z1, nx1, ny1, nz1, r1, g1, b1)
        pushVertex(x2, y2, z2, nx2, ny2, nz2, r2, g2, b2)
        pushVertex(x3, y3, z3, nx3, ny3, nz3, r3, g3, b3)
        pushVertex(x1, y1, z1, nx1, ny1, nz1, r1, g1, b1)
        pushVertex(x3, y3, z3, nx3, ny3, nz3, r3, g3, b3)
        pushVertex(x4, y4, z4, nx4, ny4, nz4, r4, g4, b4)
    }

    fun addQuad(
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        x4: Float, y4: Float, z4: Float,
        r: Float, g: Float, b: Float
    ) {
        addTriangle(x1, y1, z1, x2, y2, z2, x3, y3, z3, r, g, b)
        addTriangle(x1, y1, z1, x3, y3, z3, x4, y4, z4, r, g, b)
    }

    fun addTriangle(
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        r: Float, g: Float, b: Float
    ) {
        val ux = x2 - x1
        val uy = y2 - y1
        val uz = z2 - z1
        val vx = x3 - x1
        val vy = y3 - y1
        val vz = z3 - z1

        var nx = uy * vz - uz * vy
        var ny = uz * vx - ux * vz
        var nz = ux * vy - uy * vx
        val len = sqrt(nx * nx + ny * ny + nz * nz)
        if (len > 1e-6f) {
            nx /= len
            ny /= len
            nz /= len
        } else {
            nx = 0f; ny = 1f; nz = 0f
        }

        pushVertex(x1, y1, z1, nx, ny, nz, r, g, b)
        pushVertex(x2, y2, z2, nx, ny, nz, r, g, b)
        pushVertex(x3, y3, z3, nx, ny, nz, r, g, b)
    }

    fun addBox(
        cx: Float, cy: Float, cz: Float,
        sx: Float, sy: Float, sz: Float,
        r: Float, g: Float, b: Float
    ) {
        addTaperedBox(
            cx = cx, yBottom = cy - sy * 0.5f, cz = cz,
            sxBottom = sx, szBottom = sz,
            sxTop = sx, szTop = sz,
            height = sy,
            topDx = 0f, topDz = 0f,
            r = r, g = g, b = b
        )
    }

    /**
     * Sculpted frustum / beveled prism with smooth subtle normal blending along top/side edges.
     */
    fun addTaperedBox(
        cx: Float, yBottom: Float, cz: Float,
        sxBottom: Float, szBottom: Float,
        sxTop: Float, szTop: Float,
        height: Float,
        topDx: Float = 0f, topDz: Float = 0f,
        r: Float, g: Float, b: Float
    ) {
        val bHx = sxBottom * 0.5f
        val bHz = szBottom * 0.5f
        val tHx = sxTop * 0.5f
        val tHz = szTop * 0.5f

        val y0 = yBottom
        val y1 = yBottom + height

        val bx0 = cx - bHx; val bx1 = cx + bHx
        val bz0 = cz - bHz; val bz1 = cz + bHz

        val tx0 = cx + topDx - tHx; val tx1 = cx + topDx + tHx
        val tz0 = cz + topDz - tHz; val tz1 = cz + topDz + tHz

        val rTop = (r * 1.06f).coerceAtMost(1f)
        val gTop = (g * 1.06f).coerceAtMost(1f)
        val bTop = (b * 1.06f).coerceAtMost(1f)
        val rBot = r * 0.80f
        val gBot = g * 0.80f
        val bBot = b * 0.80f

        // Smooth vertical ambient-gradient sides with slight outward/upward beveled normals
        // Front (+Z)
        addSmoothQuad(
            bx0, y0, bz1, -0.22f, -0.05f, 0.97f, rBot, gBot, bBot,
            bx1, y0, bz1,  0.22f, -0.05f, 0.97f, rBot, gBot, bBot,
            tx1, y1, tz1,  0.22f,  0.22f, 0.95f, r, g, b,
            tx0, y1, tz1, -0.22f,  0.22f, 0.95f, r, g, b
        )
        // Back (-Z)
        addSmoothQuad(
            bx1, y0, bz0,  0.22f, -0.05f, -0.97f, rBot * 0.96f, gBot * 0.96f, bBot * 0.96f,
            bx0, y0, bz0, -0.22f, -0.05f, -0.97f, rBot * 0.96f, gBot * 0.96f, bBot * 0.96f,
            tx0, y1, tz0, -0.22f,  0.22f, -0.95f, r * 0.96f, g * 0.96f, b * 0.96f,
            tx1, y1, tz0,  0.22f,  0.22f, -0.95f, r * 0.96f, g * 0.96f, b * 0.96f
        )
        // Left (-X)
        addSmoothQuad(
            bx0, y0, bz0, -0.97f, -0.05f, -0.22f, rBot * 0.94f, gBot * 0.94f, bBot * 0.94f,
            bx0, y0, bz1, -0.97f, -0.05f,  0.22f, rBot * 0.94f, gBot * 0.94f, bBot * 0.94f,
            tx0, y1, tz1, -0.95f,  0.22f,  0.22f, r * 0.95f, g * 0.95f, b * 0.95f,
            tx0, y1, tz0, -0.95f,  0.22f, -0.22f, r * 0.95f, g * 0.95f, b * 0.95f
        )
        // Right (+X)
        addSmoothQuad(
            bx1, y0, bz1,  0.97f, -0.05f,  0.22f, rBot * 0.94f, gBot * 0.94f, bBot * 0.94f,
            bx1, y0, bz0,  0.97f, -0.05f, -0.22f, rBot * 0.94f, gBot * 0.94f, bBot * 0.94f,
            tx1, y1, tz0,  0.95f,  0.22f, -0.22f, r * 0.95f, g * 0.95f, b * 0.95f,
            tx1, y1, tz1,  0.95f,  0.22f,  0.22f, r * 0.95f, g * 0.95f, b * 0.95f
        )
        // Top (+Y)
        addSmoothQuad(
            tx0, y1, tz1, -0.14f, 0.98f,  0.14f, rTop, gTop, bTop,
            tx1, y1, tz1,  0.14f, 0.98f,  0.14f, rTop, gTop, bTop,
            tx1, y1, tz0,  0.14f, 0.98f, -0.14f, rTop, gTop, bTop,
            tx0, y1, tz0, -0.14f, 0.98f, -0.14f, rTop, gTop, bTop
        )
        // Bottom (-Y)
        addQuad(bx0, y0, bz0, bx1, y0, bz0, bx1, y0, bz1, bx0, y0, bz1, r * 0.65f, g * 0.65f, b * 0.65f)
    }

    /**
     * Smooth UV ellipsoid / sphere with analytic vertex normals & vertical sunlight shading.
     */
    fun addSmoothEllipsoid(
        cx: Float, cy: Float, cz: Float,
        rx: Float, ry: Float, rz: Float,
        slices: Int = 14, stacks: Int = 8,
        rTop: Float, gTop: Float, bTop: Float,
        rBot: Float = rTop * 0.72f, gBot: Float = gTop * 0.72f, bBot: Float = bTop * 0.72f
    ) {
        val phiStep = (Math.PI / stacks).toFloat()
        val thetaStep = (2.0 * Math.PI / slices).toFloat()

        for (st in 0 until stacks) {
            val phi0 = st * phiStep
            val phi1 = (st + 1) * phiStep
            val sp0 = sin(phi0); val cp0 = cos(phi0)
            val sp1 = sin(phi1); val cp1 = cos(phi1)

            val blend0 = (cp0 * 0.5f + 0.5f)
            val blend1 = (cp1 * 0.5f + 0.5f)
            val r0 = rBot + (rTop - rBot) * blend0
            val g0 = gBot + (gTop - gBot) * blend0
            val bl0 = bBot + (bTop - bBot) * blend0
            val r1 = rBot + (rTop - rBot) * blend1
            val g1 = gBot + (gTop - gBot) * blend1
            val bl1 = bBot + (bTop - bBot) * blend1

            for (sl in 0 until slices) {
                val th0 = sl * thetaStep
                val th1 = (sl + 1) * thetaStep
                val ct0 = cos(th0); val st0 = sin(th0)
                val ct1 = cos(th1); val st1 = sin(th1)

                val nx00 = sp0 * ct0; val ny00 = cp0; val nz00 = sp0 * st0
                val nx10 = sp0 * ct1; val ny10 = cp0; val nz10 = sp0 * st1
                val nx11 = sp1 * ct1; val ny11 = cp1; val nz11 = sp1 * st1
                val nx01 = sp1 * ct0; val ny01 = cp1; val nz01 = sp1 * st0

                val x00 = cx + nx00 * rx; val y00 = cy + ny00 * ry; val z00 = cz + nz00 * rz
                val x10 = cx + nx10 * rx; val y10 = cy + ny10 * ry; val z10 = cz + nz10 * rz
                val x11 = cx + nx11 * rx; val y11 = cy + ny11 * ry; val z11 = cz + nz11 * rz
                val x01 = cx + nx01 * rx; val y01 = cy + ny01 * ry; val z01 = cz + nz01 * rz

                addSmoothQuad(
                    x00, y00, z00, nx00, ny00, nz00, r0, g0, bl0,
                    x01, y01, z01, nx01, ny01, nz01, r1, g1, bl1,
                    x11, y11, z11, nx11, ny11, nz11, r1, g1, bl1,
                    x10, y10, z10, nx10, ny10, nz10, r0, g0, bl0
                )
            }
        }
    }

    fun addCylinderY(
        cx: Float, yBottom: Float, cz: Float,
        radiusBottom: Float, radiusTop: Float, height: Float,
        sides: Int, r: Float, g: Float, b: Float
    ) {
        val smoothSides = sides.coerceAtLeast(12)
        val step = (2.0 * Math.PI / smoothSides).toFloat()
        val yTop = yBottom + height
        val slopeY = (radiusBottom - radiusTop) / height.coerceAtLeast(0.01f)
        val invLen = 1f / sqrt(1f + slopeY * slopeY)
        val ny = slopeY * invLen

        for (i in 0 until smoothSides) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)

            val bx0 = cx + c0 * radiusBottom; val bz0 = cz + s0 * radiusBottom
            val bx1 = cx + c1 * radiusBottom; val bz1 = cz + s1 * radiusBottom
            val tx0 = cx + c0 * radiusTop; val tz0 = cz + s0 * radiusTop
            val tx1 = cx + c1 * radiusTop; val tz1 = cz + s1 * radiusTop

            addSmoothQuad(
                bx0, yBottom, bz0, c0 * invLen, ny, s0 * invLen, r * 0.92f, g * 0.92f, b * 0.92f,
                bx1, yBottom, bz1, c1 * invLen, ny, s1 * invLen, r * 0.92f, g * 0.92f, b * 0.92f,
                tx1, yTop, tz1, c1 * invLen, ny, s1 * invLen, r * 1.04f, g * 1.04f, b * 1.04f,
                tx0, yTop, tz0, c0 * invLen, ny, s0 * invLen, r * 1.04f, g * 1.04f, b * 1.04f
            )
            if (radiusTop > 0.005f) {
                addSmoothTriangle(
                    cx, yTop, cz, 0f, 1f, 0f, (r * 1.06f).coerceAtMost(1f), (g * 1.06f).coerceAtMost(1f), (b * 1.06f).coerceAtMost(1f),
                    tx0, yTop, tz0, c0 * 0.25f, 0.96f, s0 * 0.25f, r * 1.02f, g * 1.02f, b * 1.02f,
                    tx1, yTop, tz1, c1 * 0.25f, 0.96f, s1 * 0.25f, r * 1.02f, g * 1.02f, b * 1.02f
                )
            }
        }
    }

    /**
     * Smooth horizontal cylinder aligned along Z axis with true radial normals & rounded domed end-caps.
     */
    fun addCylinderZ(
        cx: Float, cy: Float, zStart: Float, zEnd: Float,
        radius: Float, sides: Int,
        r: Float, g: Float, b: Float,
        domedCaps: Boolean = false
    ) {
        val smoothSides = sides.coerceAtLeast(16)
        val step = (2.0 * Math.PI / smoothSides).toFloat()
        val zMin = kotlin.math.min(zStart, zEnd)
        val zMax = kotlin.math.max(zStart, zEnd)

        for (i in 0 until smoothSides) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val nx0 = cos(a0); val ny0 = sin(a0)
            val nx1 = cos(a1); val ny1 = sin(a1)
            val x0 = cx + nx0 * radius; val y0 = cy + ny0 * radius
            val x1 = cx + nx1 * radius; val y1 = cy + ny1 * radius

            addSmoothQuad(
                x0, y0, zMax, nx0, ny0, 0f, r, g, b,
                x1, y1, zMax, nx1, ny1, 0f, r, g, b,
                x1, y1, zMin, nx1, ny1, 0f, r, g, b,
                x0, y0, zMin, nx0, ny0, 0f, r, g, b
            )

            if (domedCaps) {
                val capLen = radius * 0.28f
                val rMid = radius * 0.66f
                val zMidF = zMax + capLen * 0.68f
                val zMidB = zMin - capLen * 0.68f
                val mx0 = cx + nx0 * rMid; val my0 = cy + ny0 * rMid
                val mx1 = cx + nx1 * rMid; val my1 = cy + ny1 * rMid

                // Front dome ring + tip
                addSmoothQuad(
                    x0, y0, zMax, nx0 * 0.85f, ny0 * 0.85f, 0.52f, r * 0.96f, g * 0.96f, b * 0.96f,
                    mx0, my0, zMidF, nx0 * 0.50f, ny0 * 0.50f, 0.86f, r * 0.95f, g * 0.95f, b * 0.95f,
                    mx1, my1, zMidF, nx1 * 0.50f, ny1 * 0.50f, 0.86f, r * 0.95f, g * 0.95f, b * 0.95f,
                    x1, y1, zMax, nx1 * 0.85f, ny1 * 0.85f, 0.52f, r * 0.96f, g * 0.96f, b * 0.96f
                )
                addSmoothTriangle(
                    cx, cy, zMax + capLen, 0f, 0f, 1f, r * 0.94f, g * 0.94f, b * 0.94f,
                    mx0, my0, zMidF, nx0 * 0.50f, ny0 * 0.50f, 0.86f, r * 0.95f, g * 0.95f, b * 0.95f,
                    mx1, my1, zMidF, nx1 * 0.50f, ny1 * 0.50f, 0.86f, r * 0.95f, g * 0.95f, b * 0.95f
                )
                // Back dome ring + tip
                addSmoothQuad(
                    x1, y1, zMin, nx1 * 0.85f, ny1 * 0.85f, -0.52f, r * 0.92f, g * 0.92f, b * 0.92f,
                    mx1, my1, zMidB, nx1 * 0.50f, ny1 * 0.50f, -0.86f, r * 0.90f, g * 0.90f, b * 0.90f,
                    mx0, my0, zMidB, nx0 * 0.50f, ny0 * 0.50f, -0.86f, r * 0.90f, g * 0.90f, b * 0.90f,
                    x0, y0, zMin, nx0 * 0.85f, ny0 * 0.85f, -0.52f, r * 0.92f, g * 0.92f, b * 0.92f
                )
                addSmoothTriangle(
                    cx, cy, zMin - capLen, 0f, 0f, -1f, r * 0.88f, g * 0.88f, b * 0.88f,
                    mx1, my1, zMidB, nx1 * 0.50f, ny1 * 0.50f, -0.86f, r * 0.90f, g * 0.90f, b * 0.90f,
                    mx0, my0, zMidB, nx0 * 0.50f, ny0 * 0.50f, -0.86f, r * 0.90f, g * 0.90f, b * 0.90f
                )
            } else {
                addSmoothTriangle(
                    cx, cy, zMax, 0f, 0f, 1f, r * 0.92f, g * 0.92f, b * 0.92f,
                    x0, y0, zMax, 0f, 0f, 1f, r * 0.92f, g * 0.92f, b * 0.92f,
                    x1, y1, zMax, 0f, 0f, 1f, r * 0.92f, g * 0.92f, b * 0.92f
                )
                addSmoothTriangle(
                    cx, cy, zMin, 0f, 0f, -1f, r * 0.88f, g * 0.88f, b * 0.88f,
                    x1, y1, zMin, 0f, 0f, -1f, r * 0.88f, g * 0.88f, b * 0.88f,
                    x0, y0, zMin, 0f, 0f, -1f, r * 0.88f, g * 0.88f, b * 0.88f
                )
            }
        }
    }

    /**
     * Smooth horizontal cylinder aligned along X axis (axle axis) with true radial normals.
     */
    fun addCylinderX(
        xStart: Float, xEnd: Float, cy: Float, cz: Float,
        radius: Float, sides: Int,
        r: Float, g: Float, b: Float
    ) {
        val smoothSides = sides.coerceAtLeast(10)
        val step = (2.0 * Math.PI / smoothSides).toFloat()
        val xMin = kotlin.math.min(xStart, xEnd)
        val xMax = kotlin.math.max(xStart, xEnd)

        for (i in 0 until smoothSides) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val ny0 = sin(a0); val nz0 = cos(a0)
            val ny1 = sin(a1); val nz1 = cos(a1)
            val y0 = cy + ny0 * radius; val z0 = cz + nz0 * radius
            val y1 = cy + ny1 * radius; val z1 = cz + nz1 * radius

            addSmoothQuad(
                xMax, y0, z0, 0f, ny0, nz0, r, g, b,
                xMin, y0, z0, 0f, ny0, nz0, r, g, b,
                xMin, y1, z1, 0f, ny1, nz1, r, g, b,
                xMax, y1, z1, 0f, ny1, nz1, r, g, b
            )
            addSmoothTriangle(
                xMax, cy, cz, 1f, 0f, 0f, r * 1.04f, g * 1.04f, b * 1.04f,
                xMax, y0, z0, 1f, 0f, 0f, r * 0.96f, g * 0.96f, b * 0.96f,
                xMax, y1, z1, 1f, 0f, 0f, r * 0.96f, g * 0.96f, b * 0.96f
            )
            addSmoothTriangle(
                xMin, cy, cz, -1f, 0f, 0f, r * 1.04f, g * 1.04f, b * 1.04f,
                xMin, y1, z1, -1f, 0f, 0f, r * 0.96f, g * 0.96f, b * 0.96f,
                xMin, y0, z0, -1f, 0f, 0f, r * 0.96f, g * 0.96f, b * 0.96f
            )
        }
    }

    /**
     * Smooth multi-ring Sierra mountain peak / sandstone canyon butte with blended normals & strata.
     */
    fun addMountainPeak(
        cx: Float, yBase: Float, cz: Float,
        baseRadius: Float, height: Float,
        sides: Int,
        rBase: Float, gBase: Float, bBase: Float,
        rTop: Float, gTop: Float, bTop: Float
    ) {
        val segs = sides.coerceAtLeast(16)
        val step = (2.0 * Math.PI / segs).toFloat()
        val rings = 4
        val ringRad = floatArrayOf(1.0f, 0.72f, 0.44f, 0.16f)
        val ringY = floatArrayOf(0f, 0.28f, 0.62f, 0.92f)

        for (ri in 0 until rings - 1) {
            val f0 = ri.toFloat() / (rings - 1f)
            val f1 = (ri + 1f) / (rings - 1f)
            val y0 = yBase + height * ringY[ri]
            val y1 = yBase + height * ringY[ri + 1]
            val r0 = rBase + (rTop - rBase) * f0
            val g0 = gBase + (gTop - gBase) * f0
            val bl0 = bBase + (bTop - bBase) * f0
            val r1 = rBase + (rTop - rBase) * f1
            val g1 = gBase + (gTop - gBase) * f1
            val bl1 = bBase + (bTop - bBase) * f1

            for (i in 0 until segs) {
                val a0 = i * step
                val a1 = (i + 1) * step
                val w0 = 0.88f + 0.22f * sin(a0 * 3f + 0.4f)
                val w1 = 0.88f + 0.22f * sin(a1 * 3f + 0.4f)
                val c0 = cos(a0); val s0 = sin(a0)
                val c1 = cos(a1); val s1 = sin(a1)

                val x00 = cx + c0 * baseRadius * ringRad[ri] * w0
                val z00 = cz + s0 * baseRadius * ringRad[ri] * w0
                val x10 = cx + c1 * baseRadius * ringRad[ri] * w1
                val z10 = cz + s1 * baseRadius * ringRad[ri] * w1
                val x11 = cx + c1 * baseRadius * ringRad[ri + 1] * w1
                val z11 = cz + s1 * baseRadius * ringRad[ri + 1] * w1
                val x01 = cx + c0 * baseRadius * ringRad[ri + 1] * w0
                val z01 = cz + s0 * baseRadius * ringRad[ri + 1] * w0

                addSmoothQuad(
                    x00, y0, z00, c0 * 0.82f, 0.56f, s0 * 0.82f, r0, g0, bl0,
                    x10, y0, z10, c1 * 0.82f, 0.56f, s1 * 0.82f, r0, g0, bl0,
                    x11, y1, z11, c1 * 0.74f, 0.67f, s1 * 0.74f, r1, g1, bl1,
                    x01, y1, z01, c0 * 0.74f, 0.67f, s0 * 0.74f, r1, g1, bl1
                )
            }
        }
        // Smooth summit cap
        val topY = yBase + height
        val capY = yBase + height * ringY.last()
        for (i in 0 until segs) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val w0 = 0.88f + 0.22f * sin(a0 * 3f + 0.4f)
            val w1 = 0.88f + 0.22f * sin(a1 * 3f + 0.4f)
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            val x0 = cx + c0 * baseRadius * ringRad.last() * w0
            val z0 = cz + s0 * baseRadius * ringRad.last() * w0
            val x1 = cx + c1 * baseRadius * ringRad.last() * w1
            val z1 = cz + s1 * baseRadius * ringRad.last() * w1
            addSmoothTriangle(
                x0, capY, z0, c0 * 0.55f, 0.83f, s0 * 0.55f, rTop * 0.96f, gTop * 0.96f, bTop * 0.96f,
                x1, capY, z1, c1 * 0.55f, 0.83f, s1 * 0.55f, rTop * 0.96f, gTop * 0.96f, bTop * 0.96f,
                cx, topY, cz, 0f, 1f, 0f, (rTop * 1.04f).coerceAtMost(1f), (gTop * 1.04f).coerceAtMost(1f), (bTop * 1.04f).coerceAtMost(1f)
            )
        }
    }

    /**
     * Smooth 20-segment commercial tire with curved tread shoulder, rubber sidewall, recessed alloy rim & chrome hub.
     */
    fun addWheelX(
        cx: Float, cy: Float, cz: Float,
        width: Float, radius: Float, sides: Int = 20,
        darkAlloy: Boolean = false
    ) {
        val smoothSides = sides.coerceAtLeast(18)
        val hx = width * 0.5f
        val hxIn = hx * 0.85f
        val rBevel = radius * 0.92f
        val rimR = radius * 0.61f
        val hubR = radius * 0.24f
        val step = (2.0 * Math.PI / smoothSides).toFloat()

        // Rim finish palette: bright Alcoa aluminum vs satin matte-black multi-spoke alloy
        val rRimR = if (darkAlloy) 0.13f else 0.92f
        val rRimG = if (darkAlloy) 0.14f else 0.95f
        val rRimB = if (darkAlloy) 0.16f else 0.99f
        val rLipR = if (darkAlloy) 0.26f else 0.88f
        val rLipG = if (darkAlloy) 0.28f else 0.91f
        val rLipB = if (darkAlloy) 0.31f else 0.96f
        val rHubR = if (darkAlloy) 0.08f else 0.94f
        val rHubG = if (darkAlloy) 0.09f else 0.96f
        val rHubB = if (darkAlloy) 0.11f else 1.0f
        val rHubBR = if (darkAlloy) 0.12f else 0.78f
        val rHubBG = if (darkAlloy) 0.13f else 0.82f
        val rHubBB = if (darkAlloy) 0.15f else 0.88f

        for (i in 0 until smoothSides) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val s0 = sin(a0); val c0 = cos(a0)
            val s1 = sin(a1); val c1 = cos(a1)

            val y0 = cy + s0 * radius; val z0 = cz + c0 * radius
            val y1 = cy + s1 * radius; val z1 = cz + c1 * radius
            val yb0 = cy + s0 * rBevel; val zb0 = cz + c0 * rBevel
            val yb1 = cy + s1 * rBevel; val zb1 = cz + c1 * rBevel
            val ry0 = cy + s0 * rimR; val rz0 = cz + c0 * rimR
            val ry1 = cy + s1 * rimR; val rz1 = cz + c1 * rimR
            val hy0 = cy + s0 * hubR; val hz0 = cz + c0 * hubR
            val hy1 = cy + s1 * hubR; val hz1 = cz + c1 * hubR

            // Crisp dark rubber tread center
            addSmoothQuad(
                cx - hxIn, y0, z0, 0f, s0, c0, 0.09f, 0.10f, 0.12f,
                cx + hxIn, y0, z0, 0f, s0, c0, 0.09f, 0.10f, 0.12f,
                cx + hxIn, y1, z1, 0f, s1, c1, 0.09f, 0.10f, 0.12f,
                cx - hxIn, y1, z1, 0f, s1, c1, 0.09f, 0.10f, 0.12f
            )
            // Rounded shoulder bevels
            addSmoothQuad(
                cx + hxIn, y0, z0, 0.15f, s0 * 0.98f, c0 * 0.98f, 0.10f, 0.11f, 0.13f,
                cx + hx, yb0, zb0, 0.72f, s0 * 0.69f, c0 * 0.69f, 0.12f, 0.13f, 0.15f,
                cx + hx, yb1, zb1, 0.72f, s1 * 0.69f, c1 * 0.69f, 0.12f, 0.13f, 0.15f,
                cx + hxIn, y1, z1, 0.15f, s1 * 0.98f, c1 * 0.98f, 0.10f, 0.11f, 0.13f
            )
            addSmoothQuad(
                cx - hx, yb0, zb0, -0.72f, s0 * 0.69f, c0 * 0.69f, 0.12f, 0.13f, 0.15f,
                cx - hxIn, y0, z0, -0.15f, s0 * 0.98f, c0 * 0.98f, 0.10f, 0.11f, 0.13f,
                cx - hxIn, y1, z1, -0.15f, s1 * 0.98f, c1 * 0.98f, 0.10f, 0.11f, 0.13f,
                cx - hx, yb1, zb1, -0.72f, s1 * 0.69f, c1 * 0.69f, 0.12f, 0.13f, 0.15f
            )
            // Sidewalls + gleaming deep-dish aluminum or matte-black alloy rim + hub
            addSmoothQuad(
                cx + hx, ry0, rz0, 1f, 0f, 0f, 0.14f, 0.15f, 0.17f,
                cx + hx, ry1, rz1, 1f, 0f, 0f, 0.14f, 0.15f, 0.17f,
                cx + hx, yb1, zb1, 0.92f, s1 * 0.38f, c1 * 0.38f, 0.12f, 0.13f, 0.15f,
                cx + hx, yb0, zb0, 0.92f, s0 * 0.38f, c0 * 0.38f, 0.12f, 0.13f, 0.15f
            )
            addSmoothQuad(
                cx + hx - 0.032f, hy0, hz0, 0.95f, s0 * 0.28f, c0 * 0.28f, rRimR, rRimG, rRimB,
                cx + hx - 0.032f, hy1, hz1, 0.95f, s1 * 0.28f, c1 * 0.28f, rRimR, rRimG, rRimB,
                cx + hx + 0.010f, ry1, rz1, 0.88f, -s1 * 0.46f, -c1 * 0.46f, rLipR, rLipG, rLipB,
                cx + hx + 0.010f, ry0, rz0, 0.88f, -s0 * 0.46f, -c0 * 0.46f, rLipR, rLipG, rLipB
            )
            addSmoothTriangle(
                cx + hx + 0.026f, cy, cz, 1f, 0f, 0f, rHubR, rHubG, rHubB,
                cx + hx - 0.032f, hy1, hz1, 0.82f, s1 * 0.56f, c1 * 0.56f, rHubBR, rHubBG, rHubBB,
                cx + hx - 0.032f, hy0, hz0, 0.82f, s0 * 0.56f, c0 * 0.56f, rHubBR, rHubBG, rHubBB
            )

            addSmoothQuad(
                cx - hx, yb0, zb0, -0.92f, s0 * 0.38f, c0 * 0.38f, 0.12f, 0.13f, 0.15f,
                cx - hx, yb1, zb1, -0.92f, s1 * 0.38f, c1 * 0.38f, 0.12f, 0.13f, 0.15f,
                cx - hx, ry1, rz1, -1f, 0f, 0f, 0.14f, 0.15f, 0.17f,
                cx - hx, ry0, rz0, -1f, 0f, 0f, 0.14f, 0.15f, 0.17f
            )
            addSmoothQuad(
                cx - hx - 0.010f, ry0, rz0, -0.88f, -s0 * 0.46f, -c0 * 0.46f, rLipR, rLipG, rLipB,
                cx - hx - 0.010f, ry1, rz1, -0.88f, -s1 * 0.46f, -c1 * 0.46f, rLipR, rLipG, rLipB,
                cx - hx + 0.032f, hy1, hz1, -0.95f, s1 * 0.28f, c1 * 0.28f, rRimR, rRimG, rRimB,
                cx - hx + 0.032f, hy0, hz0, -0.95f, s0 * 0.28f, c0 * 0.28f, rRimR, rRimG, rRimB
            )
            addSmoothTriangle(
                cx - hx - 0.026f, cy, cz, -1f, 0f, 0f, rHubR, rHubG, rHubB,
                cx - hx + 0.032f, hy0, hz0, -0.82f, s0 * 0.56f, c0 * 0.56f, rHubBR, rHubBG, rHubBB,
                cx - hx + 0.032f, hy1, hz1, -0.82f, s1 * 0.56f, c1 * 0.56f, rHubBR, rHubBG, rHubBB
            )
        }
    }

    private fun pushVertex(
        x: Float, y: Float, z: Float,
        nx: Float, ny: Float, nz: Float,
        r: Float, g: Float, b: Float
    ) {
        val needed = count + 9
        if (needed > data.size) {
            var newSize = data.size * 2
            if (newSize < needed) newSize = needed
            data = data.copyOf(newSize)
        }
        val d = data
        var i = count
        d[i++] = x; d[i++] = y; d[i++] = z
        d[i++] = nx; d[i++] = ny; d[i++] = nz
        d[i++] = r.coerceIn(0f, 1f); d[i++] = g.coerceIn(0f, 1f); d[i++] = b.coerceIn(0f, 1f)
        count = i
    }

    fun build(): MeshData {
        val buf = ByteBuffer.allocateDirect(count * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .put(data, 0, count)
        buf.position(0)
        return MeshData(buf, count / 9)
    }
}

fun setModelTransform(
    outMatrix: FloatArray,
    x: Float, y: Float, z: Float,
    yawRad: Float,
    pitchRad: Float = 0f,
    rollRad: Float = 0f,
    scale: Float = 1f
) {
    Matrix.setIdentityM(outMatrix, 0)
    Matrix.translateM(outMatrix, 0, x, y, z)
    Matrix.rotateM(outMatrix, 0, Math.toDegrees(yawRad.toDouble()).toFloat(), 0f, 1f, 0f)
    if (pitchRad != 0f) Matrix.rotateM(outMatrix, 0, Math.toDegrees(pitchRad.toDouble()).toFloat(), 1f, 0f, 0f)
    if (rollRad != 0f) Matrix.rotateM(outMatrix, 0, Math.toDegrees(rollRad.toDouble()).toFloat(), 0f, 0f, 1f)
    if (scale != 1f) Matrix.scaleM(outMatrix, 0, scale, scale, scale)
}
