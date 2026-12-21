package com.example.renderer

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Shared high-polygon smooth-normal curved geometry helpers used across all tractors and trailers.
 * Emits averaged per-vertex normals so curved panels catch sunlight cleanly with zero boxy facets.
 */
object HighPolyGeom {
    data class V3(val x: Float, val y: Float, val z: Float)

    /** Global tractor-to-trailer fifth-wheel offset behind tractor origin (gives ~0.95–1.10m real turning gap). */
    const val HITCH_OFFSET_M = 3.55f

    /** True circular/curved lofted surface grid with averaged smooth vertex normals. */
    fun emitLoftedGrid(
        b: LowPolyBuilder,
        grid: Array<Array<V3>>,
        closedU: Boolean,
        r: Float, g: Float, bl: Float,
        flip: Boolean
    ) {
        val rows = grid.size
        val cols = grid[0].size
        val norms = Array(rows) { Array(cols) { FloatArray(3) } }
        val sign = if (flip) -1f else 1f

        for (i in 0 until rows - 1) {
            for (j in 0 until cols - 1) {
                val p00 = grid[i][j]
                val p10 = grid[i + 1][j]
                val p11 = grid[i + 1][j + 1]
                val p01 = grid[i][j + 1]
                val ux = p10.x - p00.x; val uy = p10.y - p00.y; val uz = p10.z - p00.z
                val vx = p01.x - p00.x; val vy = p01.y - p00.y; val vz = p01.z - p00.z
                val nx = (uy * vz - uz * vy) * sign
                val ny = (uz * vx - ux * vz) * sign
                val nz = (ux * vy - uy * vx) * sign
                acc(norms[i][j], nx, ny, nz)
                acc(norms[i + 1][j], nx, ny, nz)
                acc(norms[i + 1][j + 1], nx, ny, nz)
                acc(norms[i][j + 1], nx, ny, nz)

                val u2x = p11.x - p10.x; val u2y = p11.y - p10.y; val u2z = p11.z - p10.z
                val v2x = p01.x - p10.x; val v2y = p01.y - p10.y; val v2z = p01.z - p10.z
                val n2x = (u2y * v2z - u2z * v2y) * sign
                val n2y = (u2z * v2x - u2x * v2z) * sign
                val n2z = (u2x * v2y - u2y * v2x) * sign
                acc(norms[i + 1][j], n2x, n2y, n2z)
                acc(norms[i + 1][j + 1], n2x, n2y, n2z)
                acc(norms[i][j + 1], n2x, n2y, n2z)
            }
        }
        if (closedU) {
            for (i in 0 until rows) {
                val n0 = norms[i][0]; val nL = norms[i][cols - 1]
                val sx = n0[0] + nL[0]; val sy = n0[1] + nL[1]; val sz = n0[2] + nL[2]
                n0[0] = sx; n0[1] = sy; n0[2] = sz
                nL[0] = sx; nL[1] = sy; nL[2] = sz
            }
        }
        for (i in 0 until rows) {
            for (j in 0 until cols) {
                val n = norms[i][j]
                val len = sqrt(n[0] * n[0] + n[1] * n[1] + n[2] * n[2])
                if (len > 1e-6f) {
                    n[0] /= len; n[1] /= len; n[2] /= len
                } else {
                    n[0] = 0f; n[1] = 1f; n[2] = 0f
                }
            }
        }
        for (i in 0 until rows - 1) {
            for (j in 0 until cols - 1) {
                val p00 = grid[i][j]; val n00 = norms[i][j]
                val p10 = grid[i + 1][j]; val n10 = norms[i + 1][j]
                val p11 = grid[i + 1][j + 1]; val n11 = norms[i + 1][j + 1]
                val p01 = grid[i][j + 1]; val n01 = norms[i][j + 1]
                if (flip) {
                    b.addSmoothQuad(
                        p00.x, p00.y, p00.z, n00[0], n00[1], n00[2], r, g, bl,
                        p01.x, p01.y, p01.z, n01[0], n01[1], n01[2], r, g, bl,
                        p11.x, p11.y, p11.z, n11[0], n11[1], n11[2], r, g, bl,
                        p10.x, p10.y, p10.z, n10[0], n10[1], n10[2], r, g, bl
                    )
                } else {
                    b.addSmoothQuad(
                        p00.x, p00.y, p00.z, n00[0], n00[1], n00[2], r, g, bl,
                        p10.x, p10.y, p10.z, n10[0], n10[1], n10[2], r, g, bl,
                        p11.x, p11.y, p11.z, n11[0], n11[1], n11[2], r, g, bl,
                        p01.x, p01.y, p01.z, n01[0], n01[1], n01[2], r, g, bl
                    )
                }
            }
        }
    }

    /** Multi-segment smooth curved half-round wheel-arch fender hugging a tire with rounded edge lips. */
    fun addSmoothArchFender(
        b: LowPolyBuilder,
        cx: Float, cy: Float, cz: Float,
        fenderWidth: Float, arcR: Float,
        r: Float, g: Float, bl: Float,
        wellR: Float, wellG: Float, wellB: Float,
        segs: Int = 22,
        startAng: Float = -0.14f,
        endAng: Float = PI.toFloat() + 0.14f
    ) {
        val hw = fenderWidth * 0.5f
        val rLip = arcR - 0.036f
        val span = endAng - startAng
        val grid = Array(6) { row ->
            Array(segs + 1) { i ->
                val a = startAng + (i.toFloat() / segs) * span
                val dz = cos(a); val dy = sin(a)
                when (row) {
                    0 -> V3(cx - hw, cy + dy * rLip, cz + dz * rLip)
                    1 -> V3(cx - hw * 0.90f, cy + dy * (arcR - 0.008f), cz + dz * (arcR - 0.008f))
                    2 -> V3(cx - hw * 0.45f, cy + dy * (arcR + 0.008f), cz + dz * (arcR + 0.008f))
                    3 -> V3(cx + hw * 0.45f, cy + dy * (arcR + 0.008f), cz + dz * (arcR + 0.008f))
                    4 -> V3(cx + hw * 0.90f, cy + dy * (arcR - 0.008f), cz + dz * (arcR - 0.008f))
                    else -> V3(cx + hw, cy + dy * rLip, cz + dz * rLip)
                }
            }
        }
        emitLoftedGrid(b, grid, closedU = false, r = r, g = g, bl = bl, flip = false)
        val inGrid = Array(2) { row ->
            Array(segs + 1) { i ->
                val a = startAng + (i.toFloat() / segs) * span
                val dz = cos(a); val dy = sin(a)
                val rx = if (row == 0) cx - hw + 0.015f else cx + hw - 0.015f
                V3(rx, cy + dy * (arcR - 0.044f), cz + dz * (arcR - 0.044f))
            }
        }
        emitLoftedGrid(b, inGrid, closedU = false, r = wellR, g = wellG, bl = wellB, flip = true)
    }

    /** Smooth curved vertical bar/rounded capsule aligned along X axis (bumpers, rails, grilles). */
    fun addRoundedBarX(
        b: LowPolyBuilder, cx: Float, cy: Float, cz: Float,
        lenX: Float, ry: Float, rz: Float,
        r: Float, g: Float, bl: Float,
        rings: Int = 12
    ) {
        val hx = lenX * 0.5f
        val grid = Array(3) { row ->
            val x = when (row) { 0 -> cx - hx; 1 -> cx; else -> cx + hx }
            Array(rings + 1) { i ->
                val a = (i.toFloat() / rings) * (2f * PI.toFloat())
                V3(x, cy + sin(a) * ry, cz + cos(a) * rz)
            }
        }
        emitLoftedGrid(b, grid, closedU = true, r = r, g = g, bl = bl, flip = false)
    }

    /** Smooth curved vertical bar/rounded capsule aligned along Z axis (trim rails, grab handles, moldings). */
    fun addRoundedBarZ(
        b: LowPolyBuilder, cx: Float, cy: Float, cz: Float,
        lenZ: Float, rx: Float, ry: Float,
        r: Float, g: Float, bl: Float,
        rings: Int = 12
    ) {
        val hz = lenZ * 0.5f
        val grid = Array(3) { row ->
            val z = when (row) { 0 -> cz - hz; 1 -> cz; else -> cz + hz }
            Array(rings + 1) { i ->
                val a = (i.toFloat() / rings) * (2f * PI.toFloat())
                V3(cx + cos(a) * rx, cy + sin(a) * ry, z)
            }
        }
        emitLoftedGrid(b, grid, closedU = true, r = r, g = g, bl = bl, flip = true)
    }

    /** Smooth sculpted ellipsoid/capsule housing (mirrors, beacons, rounded nose fairings). */
    fun addSmoothCapsule(
        b: LowPolyBuilder, cx: Float, cy: Float, cz: Float,
        rx: Float, ry: Float, rz: Float,
        r: Float, g: Float, bl: Float,
        rings: Int = 10, segs: Int = 16
    ) {
        val grid = Array(rings + 1) { v ->
            val phi = -PI.toFloat() * 0.5f + (v.toFloat() / rings) * PI.toFloat()
            val cp = cos(phi); val sp = sin(phi)
            Array(segs + 1) { u ->
                val th = (u.toFloat() / segs) * (2f * PI.toFloat())
                V3(cx + cos(th) * cp * rx, cy + sp * ry, cz + sin(th) * cp * rz)
            }
        }
        emitLoftedGrid(b, grid, closedU = true, r = r, g = g, bl = bl, flip = false)
    }

    /** Smooth quarter-rounded corner fairing along Y (for rounding Dry Van/Reefer trailer noses & edges). */
    fun addRoundedVerticalCorner(
        b: LowPolyBuilder,
        cx: Float, cz: Float,
        yBottom: Float, yTop: Float,
        radius: Float,
        startAng: Float,
        endAng: Float,
        r: Float, g: Float, bl: Float,
        segs: Int = 8
    ) {
        val grid = Array(2) { row ->
            val y = if (row == 0) yBottom else yTop
            Array(segs + 1) { i ->
                val a = startAng + (i.toFloat() / segs) * (endAng - startAng)
                V3(cx + cos(a) * radius, y, cz + sin(a) * radius)
            }
        }
        emitLoftedGrid(b, grid, closedU = false, r = r, g = g, bl = bl, flip = false)
    }

    private fun acc(dst: FloatArray, x: Float, y: Float, z: Float) {
        dst[0] += x; dst[1] += y; dst[2] += z
    }
}
