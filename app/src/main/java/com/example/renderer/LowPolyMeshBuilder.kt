package com.example.renderer

import com.example.data.AmericanTruckSpec
import com.example.data.HoodStyle
import com.example.data.MexicoBiome
import com.example.data.TrailerType
import com.example.data.TruckPaintLivery
import com.example.simulation.PropKind
import com.example.simulation.RoadNode
import com.example.simulation.TrafficVehicleType
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

object LowPolyMeshBuilder {

    fun buildBiomeGroundPlane(biome: MexicoBiome): MeshData {
        val b = LowPolyBuilder()
        val (r, g, bl) = biomeGroundColor(biome)
        val size = 660f
        b.addQuad(
            -size, 0f, -size,
            -size, 0f, size,
            size, 0f, size,
            size, 0f, -size,
            r * 0.86f, g * 0.86f, bl * 0.86f
        )
        return b.build()
    }

    /**
     * Smooth high-segment atmospheric sky dome with continuous per-vertex horizon-to-zenith gradient.
     */
    fun buildSkyDomeMesh(): MeshData {
        val b = LowPolyBuilder()
        val radius = 500f
        val segs = 36
        val rings = 10
        val step = (2.0 * Math.PI / segs).toFloat()

        fun skyColorAt(elev: Float): Triple<Float, Float, Float> {
            val t = ((elev + 0.08f) / 1.08f).coerceIn(0f, 1f)
            return when {
                t < 0.16f -> {
                    val f = t / 0.16f
                    Triple(0.98f - f * 0.24f, 0.87f - f * 0.01f, 0.72f + f * 0.22f)
                }
                t < 0.42f -> {
                    val f = (t - 0.16f) / 0.26f
                    Triple(0.74f - f * 0.34f, 0.86f - f * 0.14f, 0.94f + f * 0.04f)
                }
                t < 0.74f -> {
                    val f = (t - 0.42f) / 0.32f
                    Triple(0.40f - f * 0.20f, 0.72f - f * 0.24f, 0.98f - f * 0.10f)
                }
                else -> {
                    val f = (t - 0.74f) / 0.26f
                    Triple(0.20f - f * 0.08f, 0.48f - f * 0.16f, 0.88f - f * 0.14f)
                }
            }
        }

        for (ri in 0 until rings) {
            val e0 = -0.08f + (ri.toFloat() / rings) * 1.08f
            val e1 = -0.08f + ((ri + 1f) / rings) * 1.08f
            val phi0 = e0 * (Math.PI.toFloat() * 0.5f)
            val phi1 = e1 * (Math.PI.toFloat() * 0.5f)
            val y0 = sin(phi0) * radius; val r0 = cos(phi0) * radius
            val y1 = sin(phi1) * radius; val r1 = cos(phi1) * radius
            val (cr0, cg0, cb0) = skyColorAt(e0)
            val (cr1, cg1, cb1) = skyColorAt(e1)

            for (i in 0 until segs) {
                val a0 = i * step
                val a1 = (i + 1) * step
                val c0 = cos(a0); val s0 = sin(a0)
                val c1 = cos(a1); val s1 = sin(a1)

                val x00 = c0 * r0; val z00 = s0 * r0
                val x10 = c1 * r0; val z10 = s1 * r0
                val x01 = c0 * r1; val z01 = s0 * r1
                val x11 = c1 * r1; val z11 = s1 * r1

                // Smooth upward normal so sky dome stays warmly illuminated without polygon edges
                b.addSmoothQuad(
                    x10, y0, z10, 0f, 1f, 0f, cr0, cg0, cb0,
                    x00, y0, z00, 0f, 1f, 0f, cr0, cg0, cb0,
                    x01, y1, z01, 0f, 1f, 0f, cr1, cg1, cb1,
                    x11, y1, z11, 0f, 1f, 0f, cr1, cg1, cb1
                )
            }
        }
        return b.build()
    }

    /**
     * Smooth puffy multi-lobe cumulus cloud ring + overhead storm clouds that roll in with rain.
     */
    fun buildCloudsMesh(): MeshData {
        val b = LowPolyBuilder()
        val cloudCount = 20
        val step = (2.0 * Math.PI / cloudCount).toFloat()
        for (i in 0 until cloudCount) {
            val a = i * step + 0.14f
            val dist = 215f + (i % 3) * 52f
            val cx = cos(a) * dist
            val cz = sin(a) * dist
            val cy = 54f + (i % 4) * 10f
            val s = 1.15f + (i % 3) * 0.34f

            b.addSmoothEllipsoid(cx, cy + 1.5f * s, cz, 22f * s, 8.2f * s, 13f * s, 12, 6, 1.0f, 0.99f, 0.97f, 0.86f, 0.86f, 0.88f)
            b.addSmoothEllipsoid(cx - 14f * s, cy - 0.5f * s, cz + 2f * s, 15f * s, 6.0f * s, 10f * s, 10, 5, 0.99f, 0.98f, 0.96f, 0.84f, 0.84f, 0.86f)
            b.addSmoothEllipsoid(cx + 15f * s, cy - 0.8f * s, cz - 1.5f * s, 16f * s, 6.2f * s, 10.5f * s, 10, 5, 0.99f, 0.98f, 0.96f, 0.85f, 0.85f, 0.87f)
            b.addSmoothEllipsoid(cx + 2f * s, cy + 5.2f * s, cz - 1f * s, 12.8f * s, 6.4f * s, 8.8f * s, 10, 5, 1.0f, 1.0f, 0.99f, 0.88f, 0.88f, 0.90f)
            b.addSmoothEllipsoid(cx - 6f * s, cy + 3.6f * s, cz + 4f * s, 10.5f * s, 5.2f * s, 7.6f * s, 8, 4, 0.99f, 0.99f, 0.98f, 0.87f, 0.87f, 0.89f)
        }
        return b.build()
    }

    /**
     * Heavy overcast storm cloud canopy that descends and darkens before/during rain.
     */
    fun buildStormCloudsMesh(): MeshData {
        val b = LowPolyBuilder()
        val count = 24
        val step = (2.0 * Math.PI / count).toFloat()
        for (i in 0 until count) {
            val a = i * step
            val dist = if (i % 3 == 0) 85f + (i % 4) * 28f else 195f + (i % 3) * 45f
            val cx = cos(a) * dist
            val cz = sin(a) * dist
            val cy = 48f + (i % 3) * 7f
            val s = 1.6f + (i % 3) * 0.45f
            b.addSmoothEllipsoid(cx, cy, cz, 34f * s, 7.5f * s, 26f * s, 8, 4, 0.56f, 0.60f, 0.66f, 0.34f, 0.38f, 0.44f)
            b.addSmoothEllipsoid(cx + 18f * s, cy - 1.5f, cz - 10f * s, 24f * s, 5.8f * s, 18f * s, 8, 4, 0.50f, 0.54f, 0.60f, 0.30f, 0.34f, 0.40f)
        }
        return b.build()
    }

    private fun biomeGroundColor(biome: MexicoBiome): Triple<Float, Float, Float> = when (biome) {
        MexicoBiome.DESIERTO_SONORA -> Triple(0.84f, 0.56f, 0.32f)
        MexicoBiome.SIERRA_MADRE -> Triple(0.26f, 0.48f, 0.25f)
        MexicoBiome.SELVA_NIEBLA -> Triple(0.17f, 0.50f, 0.26f)
        MexicoBiome.ALTIPLANO -> Triple(0.68f, 0.54f, 0.33f)
        MexicoBiome.CANON_NORTE -> Triple(0.66f, 0.36f, 0.24f)
    }

    fun buildRoadChunk(nodes: List<RoadNode>, biome: MexicoBiome): MeshData {
        val b = LowPolyBuilder()
        if (nodes.size < 2) return b.build()
        val (groundR, groundG, groundB) = biomeGroundColor(biome)

        for (i in 0 until nodes.size - 1) {
            val n0 = nodes[i]
            val n1 = nodes[i + 1]

            val lxDir0 = cos(n0.headingRad)
            val lzDir0 = -sin(n0.headingRad)
            val lxDir1 = cos(n1.headingRad)
            val lzDir1 = -sin(n1.headingRad)

            val roadW = 7.4f
            val shoulderW = 10.2f
            val midTerrW = 28.0f
            val outerTerrW = 105.0f

            val lx0 = n0.x + lxDir0 * roadW; val lz0 = n0.z + lzDir0 * roadW
            val rx0 = n0.x - lxDir0 * roadW; val rz0 = n0.z - lzDir0 * roadW
            val lx1 = n1.x + lxDir1 * roadW; val lz1 = n1.z + lzDir1 * roadW
            val rx1 = n1.x - lxDir1 * roadW; val rz1 = n1.z - lzDir1 * roadW

            // Continuous smooth asphalt surface (no alternating checkerboard stripes!)
            b.addSmoothQuad(
                rx0, n0.y + 0.04f, rz0, 0f, 1f, 0f, 0.165f, 0.175f, 0.195f,
                rx1, n1.y + 0.04f, rz1, 0f, 1f, 0f, 0.165f, 0.175f, 0.195f,
                lx1, n1.y + 0.04f, lz1, 0f, 1f, 0f, 0.165f, 0.175f, 0.195f,
                lx0, n0.y + 0.04f, lz0, 0f, 1f, 0f, 0.165f, 0.175f, 0.195f
            )

            val curbW = 7.65f
            val lsx0 = n0.x + lxDir0 * shoulderW; val lsz0 = n0.z + lzDir0 * shoulderW
            val rsx0 = n0.x - lxDir0 * shoulderW; val rsz0 = n0.z - lzDir0 * shoulderW
            val lsx1 = n1.x + lxDir1 * shoulderW; val lsz1 = n1.z + lzDir1 * shoulderW
            val rsx1 = n1.x - lxDir1 * shoulderW; val rsz1 = n1.z - lzDir1 * shoulderW

            val lcx0 = n0.x + lxDir0 * curbW; val lcz0 = n0.z + lzDir0 * curbW
            val rcx0 = n0.x - lxDir0 * curbW; val rcz0 = n0.z - lzDir0 * curbW
            val lcx1 = n1.x + lxDir1 * curbW; val lcz1 = n1.z + lzDir1 * curbW
            val rcx1 = n1.x - lxDir1 * curbW; val rcz1 = n1.z - lzDir1 * curbW

            // Crisp 12 cm drop-off STARTING EXACTLY at the edge of the asphalt (±7.40m -> ±7.65m), matching physics 1:1!
            b.addSmoothQuad(
                lx0, n0.y + 0.04f, lz0, lxDir0 * 0.45f, 0.89f, lzDir0 * 0.45f, 0.34f, 0.30f, 0.25f,
                lx1, n1.y + 0.04f, lz1, lxDir1 * 0.45f, 0.89f, lzDir1 * 0.45f, 0.34f, 0.30f, 0.25f,
                lcx1, n1.y - 0.08f, lcz1, lxDir1 * 0.36f, 0.93f, lzDir1 * 0.36f, 0.42f, 0.34f, 0.26f,
                lcx0, n0.y - 0.08f, lcz0, lxDir0 * 0.36f, 0.93f, lzDir0 * 0.36f, 0.42f, 0.34f, 0.26f
            )
            b.addSmoothQuad(
                rcx0, n0.y - 0.08f, rcz0, -lxDir0 * 0.36f, 0.93f, -lzDir0 * 0.36f, 0.42f, 0.34f, 0.26f,
                rcx1, n1.y - 0.08f, rcz1, -lxDir1 * 0.36f, 0.93f, -lzDir1 * 0.36f, 0.42f, 0.34f, 0.26f,
                rx1, n1.y + 0.04f, rz1, -lxDir1 * 0.45f, 0.89f, -lzDir1 * 0.45f, 0.34f, 0.30f, 0.25f,
                rx0, n0.y + 0.04f, rz0, -lxDir0 * 0.45f, 0.89f, -lzDir0 * 0.45f, 0.34f, 0.30f, 0.25f
            )
            // Graded gravel shoulder slope (-0.08m at 7.65m -> -0.44m at 10.20m)
            b.addSmoothQuad(
                lcx0, n0.y - 0.08f, lcz0, lxDir0 * 0.16f, 0.98f, lzDir0 * 0.16f, 0.44f, 0.36f, 0.28f,
                lcx1, n1.y - 0.08f, lcz1, lxDir1 * 0.16f, 0.98f, lzDir1 * 0.16f, 0.44f, 0.36f, 0.28f,
                lsx1, n1.y - 0.44f, lsz1, lxDir1 * 0.24f, 0.97f, lzDir1 * 0.24f, groundR * 0.88f, groundG * 0.86f, groundB * 0.82f,
                lsx0, n0.y - 0.44f, lsz0, lxDir0 * 0.24f, 0.97f, lzDir0 * 0.24f, groundR * 0.88f, groundG * 0.86f, groundB * 0.82f
            )
            b.addSmoothQuad(
                rsx0, n0.y - 0.44f, rsz0, -lxDir0 * 0.24f, 0.97f, -lzDir0 * 0.24f, groundR * 0.88f, groundG * 0.86f, groundB * 0.82f,
                rsx1, n1.y - 0.44f, rsz1, -lxDir1 * 0.24f, 0.97f, -lzDir1 * 0.24f, groundR * 0.88f, groundG * 0.86f, groundB * 0.82f,
                rcx1, n1.y - 0.08f, rcz1, -lxDir1 * 0.16f, 0.98f, -lzDir1 * 0.16f, 0.44f, 0.36f, 0.28f,
                rcx0, n0.y - 0.08f, rcz0, -lxDir0 * 0.16f, 0.98f, -lzDir0 * 0.16f, 0.44f, 0.36f, 0.28f
            )

            val eW = 6.85f
            val eIn = 6.55f
            b.addSmoothQuad(
                n0.x + lxDir0 * eIn, n0.y + 0.06f, n0.z + lzDir0 * eIn, 0f, 1f, 0f, 0.95f, 0.95f, 0.97f,
                n1.x + lxDir1 * eIn, n1.y + 0.06f, n1.z + lzDir1 * eIn, 0f, 1f, 0f, 0.95f, 0.95f, 0.97f,
                n1.x + lxDir1 * eW, n1.y + 0.06f, n1.z + lzDir1 * eW, 0f, 1f, 0f, 0.95f, 0.95f, 0.97f,
                n0.x + lxDir0 * eW, n0.y + 0.06f, n0.z + lzDir0 * eW, 0f, 1f, 0f, 0.95f, 0.95f, 0.97f
            )
            b.addSmoothQuad(
                n0.x - lxDir0 * eW, n0.y + 0.06f, n0.z - lzDir0 * eW, 0f, 1f, 0f, 0.95f, 0.95f, 0.97f,
                n1.x - lxDir1 * eW, n1.y + 0.06f, n1.z - lzDir1 * eW, 0f, 1f, 0f, 0.95f, 0.95f, 0.97f,
                n1.x - lxDir1 * eIn, n1.y + 0.06f, n1.z - lzDir1 * eIn, 0f, 1f, 0f, 0.95f, 0.95f, 0.97f,
                n0.x - lxDir0 * eIn, n0.y + 0.06f, n0.z - lzDir0 * eIn, 0f, 1f, 0f, 0.95f, 0.95f, 0.97f
            )

            // Authentic Mexican highway markings:
            // - Double solid yellow on sharp curves, bridges & toll plazas
            // - Solid + dashed yellow on moderate transition curves
            // - Dashed yellow passing line on clear straight highway stretches
            // - Crisp solid white edge lines + rumble marks + stop bar/zebra crosswalk at toll plazas
            val absCurv = kotlin.math.abs(n0.curvature)
            val isNoPassZone = n0.isBridge || n0.isTollPlaza || absCurv > 0.00105f
            val isMixedZone = !isNoPassZone && absCurv > 0.00050f
            val yR = 0.99f; val yG = 0.78f; val yB = 0.12f
            if (isNoPassZone) {
                for (offset in floatArrayOf(-0.22f, 0.22f)) {
                    val oIn = offset - 0.09f
                    val oOut = offset + 0.09f
                    b.addSmoothQuad(
                        n0.x + lxDir0 * oIn, n0.y + 0.07f, n0.z + lzDir0 * oIn, 0f, 1f, 0f, yR, yG, yB,
                        n1.x + lxDir1 * oIn, n1.y + 0.07f, n1.z + lzDir1 * oIn, 0f, 1f, 0f, yR, yG, yB,
                        n1.x + lxDir1 * oOut, n1.y + 0.07f, n1.z + lzDir1 * oOut, 0f, 1f, 0f, yR, yG, yB,
                        n0.x + lxDir0 * oOut, n0.y + 0.07f, n0.z + lzDir0 * oOut, 0f, 1f, 0f, yR, yG, yB
                    )
                }
            } else if (isMixedZone) {
                // Solid on inside curve + dashed on outside curve
                val solidSign = if (n0.curvature >= 0f) 1f else -1f
                val sIn = solidSign * 0.12f
                val sOut = solidSign * 0.30f
                b.addSmoothQuad(
                    n0.x + lxDir0 * minOf(sIn, sOut), n0.y + 0.07f, n0.z + lzDir0 * minOf(sIn, sOut), 0f, 1f, 0f, yR, yG, yB,
                    n1.x + lxDir1 * minOf(sIn, sOut), n1.y + 0.07f, n1.z + lzDir1 * minOf(sIn, sOut), 0f, 1f, 0f, yR, yG, yB,
                    n1.x + lxDir1 * maxOf(sIn, sOut), n1.y + 0.07f, n1.z + lzDir1 * maxOf(sIn, sOut), 0f, 1f, 0f, yR, yG, yB,
                    n0.x + lxDir0 * maxOf(sIn, sOut), n0.y + 0.07f, n0.z + lzDir0 * maxOf(sIn, sOut), 0f, 1f, 0f, yR, yG, yB
                )
                if (i % 2 == 0) {
                    val dIn = -solidSign * 0.12f
                    val dOut = -solidSign * 0.30f
                    b.addSmoothQuad(
                        n0.x + lxDir0 * minOf(dIn, dOut), n0.y + 0.07f, n0.z + lzDir0 * minOf(dIn, dOut), 0f, 1f, 0f, yR, yG, yB,
                        n1.x + lxDir1 * minOf(dIn, dOut), n1.y + 0.07f, n1.z + lzDir1 * minOf(dIn, dOut), 0f, 1f, 0f, yR, yG, yB,
                        n1.x + lxDir1 * maxOf(dIn, dOut), n1.y + 0.07f, n1.z + lzDir1 * maxOf(dIn, dOut), 0f, 1f, 0f, yR, yG, yB,
                        n0.x + lxDir0 * maxOf(dIn, dOut), n0.y + 0.07f, n0.z + lzDir0 * maxOf(dIn, dOut), 0f, 1f, 0f, yR, yG, yB
                    )
                }
            } else if (i % 2 == 0) {
                b.addSmoothQuad(
                    n0.x - lxDir0 * 0.15f, n0.y + 0.07f, n0.z - lzDir0 * 0.15f, 0f, 1f, 0f, yR, yG, yB,
                    n1.x - lxDir1 * 0.15f, n1.y + 0.07f, n1.z - lzDir1 * 0.15f, 0f, 1f, 0f, yR, yG, yB,
                    n1.x + lxDir1 * 0.15f, n1.y + 0.07f, n1.z + lzDir1 * 0.15f, 0f, 1f, 0f, yR, yG, yB,
                    n0.x + lxDir0 * 0.15f, n0.y + 0.07f, n0.z + lzDir0 * 0.15f, 0f, 1f, 0f, yR, yG, yB
                )
            }
            // Subtle dashed white lane-shoulder rumble markings on sharper curves & stop bar/zebra near toll plazas
            if (absCurv > 0.0012f && i % 2 == 0) {
                for (side in floatArrayOf(-1f, 1f)) {
                    val rIn = side * 7.05f
                    val rOut = side * 7.30f
                    b.addSmoothQuad(
                        n0.x + lxDir0 * minOf(rIn, rOut), n0.y + 0.062f, n0.z + lzDir0 * minOf(rIn, rOut), 0f, 1f, 0f, 0.85f, 0.85f, 0.88f,
                        n1.x + lxDir1 * minOf(rIn, rOut), n1.y + 0.062f, n1.z + lzDir1 * minOf(rIn, rOut), 0f, 1f, 0f, 0.85f, 0.85f, 0.88f,
                        n1.x + lxDir1 * maxOf(rIn, rOut), n1.y + 0.062f, n1.z + lzDir1 * maxOf(rIn, rOut), 0f, 1f, 0f, 0.85f, 0.85f, 0.88f,
                        n0.x + lxDir0 * maxOf(rIn, rOut), n0.y + 0.062f, n0.z + lzDir0 * maxOf(rIn, rOut), 0f, 1f, 0f, 0.85f, 0.85f, 0.88f
                    )
                }
            }
            if (n0.isTollPlaza && i % 4 == 0) {
                for (zl in -5..5) {
                    val a = zl * 1.1f - 0.34f
                    val c = zl * 1.1f + 0.34f
                    b.addSmoothQuad(
                        n0.x + lxDir0 * a, n0.y + 0.066f, n0.z + lzDir0 * a, 0f, 1f, 0f, 0.96f, 0.96f, 0.98f,
                        n0.x + lxDir0 * a + (n1.x - n0.x) * 0.24f, n0.y + 0.066f, n0.z + lzDir0 * a + (n1.z - n0.z) * 0.24f, 0f, 1f, 0f, 0.96f, 0.96f, 0.98f,
                        n0.x + lxDir0 * c + (n1.x - n0.x) * 0.24f, n0.y + 0.066f, n0.z + lzDir0 * c + (n1.z - n0.z) * 0.24f, 0f, 1f, 0f, 0.96f, 0.96f, 0.98f,
                        n0.x + lxDir0 * c, n0.y + 0.066f, n0.z + lzDir0 * c, 0f, 1f, 0f, 0.96f, 0.96f, 0.98f
                    )
                }
            }

            // Roadside Mexican highway delineator posts every 4th segment
            if (!n0.isBridge && i % 4 == 0) {
                for (side in listOf(-1f, 1f)) {
                    val px = n0.x + lxDir0 * (8.4f * side)
                    val pz = n0.z + lzDir0 * (8.4f * side)
                    b.addBox(px, n0.y + 0.45f, pz, 0.14f, 0.90f, 0.14f, 0.94f, 0.94f, 0.96f)
                    b.addBox(px, n0.y + 0.78f, pz, 0.16f, 0.18f, 0.16f, 0.98f, 0.50f, 0.08f)
                }
            }

            if (n0.isBridge) {
                b.addTaperedBox(
                    (lsx0 + lsx1) * 0.5f, (n0.y + n1.y) * 0.5f - 0.1f, (lsz0 + lsz1) * 0.5f,
                    0.50f, 15.8f, 0.28f, 15.8f, 1.05f,
                    r = 0.78f, g = 0.80f, b = 0.83f
                )
                b.addTaperedBox(
                    (rsx0 + rsx1) * 0.5f, (n0.y + n1.y) * 0.5f - 0.1f, (rsz0 + rsz1) * 0.5f,
                    0.50f, 15.8f, 0.28f, 15.8f, 1.05f,
                    r = 0.78f, g = 0.80f, b = 0.83f
                )
            } else {
                val undul0 = sin(n0.s * 0.024f) * 1.4f
                val undul1 = sin(n1.s * 0.024f) * 1.4f
                val midDrop0 = -1.48f
                val midDrop1 = -1.48f
                val outerDrop0 = -1.84f + undul0
                val outerDrop1 = -1.84f + undul1

                val lmx0 = n0.x + lxDir0 * midTerrW; val lmz0 = n0.z + lzDir0 * midTerrW
                val rmx0 = n0.x - lxDir0 * midTerrW; val rmz0 = n0.z - lzDir0 * midTerrW
                val lmx1 = n1.x + lxDir1 * midTerrW; val lmz1 = n1.z + lzDir1 * midTerrW
                val rmx1 = n1.x - lxDir1 * midTerrW; val rmz1 = n1.z - lzDir1 * midTerrW

                val lox0 = n0.x + lxDir0 * outerTerrW; val loz0 = n0.z + lzDir0 * outerTerrW
                val rox0 = n0.x - lxDir0 * outerTerrW; val roz0 = n0.z - lzDir0 * outerTerrW
                val lox1 = n1.x + lxDir1 * outerTerrW; val loz1 = n1.z + lzDir1 * outerTerrW
                val rox1 = n1.x - lxDir1 * outerTerrW; val roz1 = n1.z - lzDir1 * outerTerrW

                // Smooth organic slope vertex shading (no alternating faceted bands!)
                val w0 = 0.96f + 0.07f * sin(n0.s * 0.015f)
                val w1 = 0.96f + 0.07f * sin(n1.s * 0.015f)
                val o0 = 0.90f + 0.08f * cos(n0.s * 0.011f)
                val o1 = 0.90f + 0.08f * cos(n1.s * 0.011f)

                b.addSmoothQuad(
                    lsx0, n0.y - 0.44f, lsz0, lxDir0 * 0.24f, 0.97f, lzDir0 * 0.24f, groundR * 0.88f, groundG * 0.86f, groundB * 0.82f,
                    lsx1, n1.y - 0.44f, lsz1, lxDir1 * 0.24f, 0.97f, lzDir1 * 0.24f, groundR * 0.88f, groundG * 0.86f, groundB * 0.82f,
                    lmx1, n1.y + midDrop1, lmz1, lxDir1 * 0.10f, 0.995f, lzDir1 * 0.10f, groundR * w1, groundG * w1, groundB * w1,
                    lmx0, n0.y + midDrop0, lmz0, lxDir0 * 0.10f, 0.995f, lzDir0 * 0.10f, groundR * w0, groundG * w0, groundB * w0
                )
                b.addSmoothQuad(
                    rmx0, n0.y + midDrop0, rmz0, -lxDir0 * 0.10f, 0.995f, -lzDir0 * 0.10f, groundR * w0, groundG * w0, groundB * w0,
                    rmx1, n1.y + midDrop1, rmz1, -lxDir1 * 0.10f, 0.995f, -lzDir1 * 0.10f, groundR * w1, groundG * w1, groundB * w1,
                    rsx1, n1.y - 0.44f, rsz1, -lxDir1 * 0.24f, 0.97f, -lzDir1 * 0.24f, groundR * 0.88f, groundG * 0.86f, groundB * 0.82f,
                    rsx0, n0.y - 0.44f, rsz0, -lxDir0 * 0.24f, 0.97f, -lzDir0 * 0.24f, groundR * 0.88f, groundG * 0.86f, groundB * 0.82f
                )
                b.addSmoothQuad(
                    lmx0, n0.y + midDrop0, lmz0, lxDir0 * 0.08f, 0.996f, lzDir0 * 0.08f, groundR * w0, groundG * w0, groundB * w0,
                    lmx1, n1.y + midDrop1, lmz1, lxDir1 * 0.08f, 0.996f, lzDir1 * 0.08f, groundR * w1, groundG * w1, groundB * w1,
                    lox1, n1.y + outerDrop1, loz1, 0f, 1f, 0f, groundR * o1, groundG * o1, groundB * o1,
                    lox0, n0.y + outerDrop0, loz0, 0f, 1f, 0f, groundR * o0, groundG * o0, groundB * o0
                )
                b.addSmoothQuad(
                    rox0, n0.y + outerDrop0, roz0, 0f, 1f, 0f, groundR * o0, groundG * o0, groundB * o0,
                    rox1, n1.y + outerDrop1, roz1, 0f, 1f, 0f, groundR * o1, groundG * o1, groundB * o1,
                    rmx1, n1.y + midDrop1, rmz1, -lxDir1 * 0.08f, 0.996f, -lzDir1 * 0.08f, groundR * w1, groundG * w1, groundB * w1,
                    rmx0, n0.y + midDrop0, rmz0, -lxDir0 * 0.08f, 0.996f, -lzDir0 * 0.08f, groundR * w0, groundG * w0, groundB * w0
                )
            }
        }
        return b.build()
    }

    /**
     * Rebuilt bold, chunky semi-truck tractors matching the reference style:
     * thick painted/chrome bumpers, tall vertical-bar chrome grilles, flared fenders with dark wheel wells,
     * dark glossy tinted windows & overhanging sun visors, unbroken horizontal accent stripes,
     * oversized strapped polished fuel tanks + step boxes, tall twin exhaust stacks, and clean rear tandem chassis.
     */
    fun buildAmericanTractor(
        spec: AmericanTruckSpec,
        livery: TruckPaintLivery,
        includeWheels: Boolean = true,
        includeHood: Boolean = true
    ): MeshData {
        if (spec.hoodStyle == HoodStyle.AERO_T680_46) {
            return AeroT680MeshBuilder.buildTractor(livery, includeWheels = includeWheels, includeHood = includeHood)
        }
        val b = LowPolyBuilder()
        val pR = livery.rgbPrimary[0]; val pG = livery.rgbPrimary[1]; val pB = livery.rgbPrimary[2]
        val aR = livery.rgbAccent[0]; val aG = livery.rgbAccent[1]; val aB = livery.rgbAccent[2]
        // High-contrast trim palette
        val chR = 0.14f; val chG = 0.15f; val chB = 0.18f // Clean slate-charcoal rear frame
        val wellR = 0.06f; val wellG = 0.07f; val wellB = 0.09f // Deep inner wheel-well shadow
        val glR = 0.08f; val glG = 0.12f; val glB = 0.19f // Deep glossy tinted cab glass
        val cR = 0.92f; val cG = 0.95f; val cB = 0.99f // Bright mirror chrome
        val sR = 0.80f; val sG = 0.84f; val sB = 0.89f // Brushed polished aluminum
        val visR = 0.09f; val visG = 0.10f; val visB = 0.13f // Glossy black sun visor

        val isEuroCoe = spec.hoodStyle == HoodStyle.EURO_COE_SCANYO ||
            spec.hoodStyle == HoodStyle.EURO_COE_FH16 ||
            spec.hoodStyle == HoodStyle.EURO_COE_ACTROS ||
            spec.hoodStyle == HoodStyle.EURO_COE_MANO ||
            spec.hoodStyle == HoodStyle.EURO_COE_DAFO
        val isAeroUs = spec.hoodStyle == HoodStyle.AERO_SLOPED ||
            spec.hoodStyle == HoodStyle.AERO_VOLVOX_US ||
            spec.hoodStyle == HoodStyle.AERO_T680_46
        val isT680_46 = spec.hoodStyle == HoodStyle.AERO_T680_46
        val isLongNose = spec.hoodStyle == HoodStyle.LONG_NOSE_389
        val isClassic = spec.hoodStyle == HoodStyle.CLASSIC_SQUARE || isLongNose || spec.hoodStyle == HoodStyle.RETRO_LONESTAR
        val isMuscle = spec.hoodStyle == HoodStyle.CHISELED_MACKO || spec.hoodStyle == HoodStyle.MUSCLE_WESTERNO

        // 1. Clean Chunky Exposed Rear Twin Frame Rails, Crossmembers, Tandem/Tri Axles & Fifth-Wheel Deck
        val frameZ = when {
            isEuroCoe -> -1.58f
            isT680_46 -> -1.22f
            else -> -1.10f
        }
        val frameLen = when {
            isEuroCoe -> 7.20f
            isT680_46 -> 8.40f
            else -> 8.02f
        }
        val rearAxlesZ = if (isT680_46) floatArrayOf(-2.42f, -3.52f, -4.62f) else floatArrayOf(-2.90f, -4.20f)
        val crossZs = if (isT680_46) floatArrayOf(-5.02f, -4.06f, -2.98f, -1.92f, -0.82f, 0.26f, 1.38f) else floatArrayOf(-4.60f, -3.55f, -2.50f, -1.35f, 0.10f, 1.35f)
        val rearBumperZ = if (isT680_46) -5.28f else -4.78f
        val fifthZ = -HighPolyGeom.HITCH_OFFSET_M
        val dkR = 0.08f; val dkG = 0.085f; val dkB = 0.10f

        for (side in floatArrayOf(-1f, 1f)) {
            val fx = side * 0.48f
            b.addBox(fx, 0.86f, frameZ, 0.16f, 0.28f, frameLen, chR, chG, chB)
            b.addBox(fx, 1.00f, frameZ, 0.22f, 0.045f, frameLen, 0.22f, 0.24f, 0.28f)
            b.addBox(fx, 0.72f, frameZ, 0.22f, 0.045f, frameLen, 0.20f, 0.22f, 0.26f)
        }
        for (cz in crossZs) {
            b.addBox(0f, 0.84f, cz, 1.02f, 0.20f, 0.16f, 0.16f, 0.18f, 0.21f)
        }
        b.addBox(0f, 0.90f, frameZ + 0.18f, 0.94f, 0.10f, frameLen - 0.58f, 0.10f, 0.11f, 0.14f)
        b.addCylinderZ(0f, 0.60f, rearAxlesZ.last(), 0.65f, 0.07f, 14, 0.22f, 0.24f, 0.28f) // Driveshaft
        for (az in rearAxlesZ) {
            b.addBox(0f, 0.52f, az, 1.98f, 0.13f, 0.15f, chR, chG, chB)
            b.addCylinderZ(0f, 0.54f, az - 0.22f, az + 0.22f, 0.23f, 18, 0.19f, 0.21f, 0.24f)
            for (sx in floatArrayOf(-0.62f, 0.62f)) {
                b.addCylinderY(sx, 0.56f, az, 0.14f, 0.14f, 0.28f, 14, 0.08f, 0.09f, 0.11f)
                b.addCylinderY(sx * 0.78f, 0.54f, az + 0.18f, 0.032f, 0.032f, 0.34f, 10, sR, sG, sB)
            }
            for (bx in floatArrayOf(-0.82f, 0.82f)) {
                b.addCylinderZ(bx, 0.64f, az + 0.12f, az + 0.26f, 0.08f, 12, 0.22f, 0.24f, 0.28f)
            }
        }
        // Wide open diamond-plate catwalk behind sleeper + seated fifth-wheel plate
        b.addBox(0f, 1.02f, -2.55f, 1.60f, 0.07f, 0.96f, sR, sG, sB)
        b.addBox(0f, 1.04f, fifthZ, 1.24f, 0.06f, 1.08f, 0.20f, 0.22f, 0.26f)
        b.addTaperedBox(0f, 1.07f, fifthZ, 1.08f, 0.98f, 0.92f, 0.86f, 0.13f, r = 0.25f, g = 0.27f, b = 0.31f)
        b.addBox(0f, 1.09f, fifthZ - 0.40f, 0.28f, 0.07f, 0.26f, wellR, wellG, wellB)
        // Smooth rounded rear bumper bar, mudflaps, tail lamps & 18-seg curved chrome rear fenders
        HighPolyGeom.addRoundedBarX(b, 0f, 0.80f, rearBumperZ, 1.48f, 0.11f, 0.08f, 0.18f, 0.20f, 0.24f, rings = 14)
        for (side in floatArrayOf(-1f, 1f)) {
            HighPolyGeom.addRoundedBarX(b, side * 1.00f, 0.88f, rearBumperZ - 0.06f, 0.60f, 0.036f, 0.045f, cR, cG, cB, rings = 10)
            b.addBox(side * 1.00f, 0.56f, rearBumperZ - 0.06f, 0.56f, 0.58f, 0.055f, 0.08f, 0.09f, 0.11f)
            b.addBox(side * 0.82f, 0.82f, rearBumperZ - 0.09f, 0.28f, 0.13f, 0.04f, 0.98f, 0.15f, 0.13f)
            // Smooth 18-segment curved chrome fenders over BOTH rear drive axles!
            for (az in rearAxlesZ) {
                HighPolyGeom.addSmoothArchFender(
                    b, side * 1.07f, 0.52f, az, 0.56f, 0.58f,
                    sR * 1.04f, sG * 1.04f, sB * 1.04f,
                    wellR, wellG, wellB,
                    segs = 18
                )
            }
        }
        // Pogo stick T-bar hose hanger with 3 compact gladhand clamp sockets (dynamic coiled hoses attach here)
        b.addCylinderY(0f, 1.04f, -2.82f, 0.028f, 0.026f, 0.90f, 12, cR, cG, cB)
        b.addBox(0f, 1.92f, -2.82f, 0.62f, 0.045f, 0.055f, cR * 0.72f, cG * 0.72f, cB * 0.72f)
        b.addCylinderZ(-0.24f, 1.92f, -2.87f, -2.77f, 0.036f, 12, 0.82f, 0.20f, 0.18f)
        b.addCylinderZ(0.24f, 1.92f, -2.87f, -2.77f, 0.036f, 12, 0.18f, 0.48f, 0.88f)
        b.addCylinderZ(0f, 1.92f, -2.87f, -2.77f, 0.034f, 12, 0.18f, 0.76f, 0.34f)
        if (!isEuroCoe) {
            // Solid dark engine-bay/radiator bulkhead backing so zero gaps appear from side/wheel angles
            b.addBox(0f, 1.68f, -0.18f, 2.30f, 1.48f, 0.42f, chR, chG, chB)
            b.addBox(0f, 1.38f, 1.24f, 2.16f, 0.88f, 0.52f, wellR, wellG, wellB)
        }

        // 2. Signature Bold Front Bumpers + Oversized Exposed Polished Fuel Tanks & Step Decks
        when {
            spec.hoodStyle == HoodStyle.CLASSIC_SQUARE -> {
                // Yellow "ra 460" style: chunky wide body-colored dropped aero bumper + dark intake & fog recesses
                val bZ = 3.04f
                b.addTaperedBox(0f, 0.24f, bZ, 2.58f, 0.48f, 2.52f, 0.40f, 0.72f, topDz = -0.02f, r = pR * 0.97f, g = pG * 0.97f, b = pB * 0.97f)
                b.addBox(0f, 0.50f, bZ + 0.24f, 1.12f, 0.24f, 0.06f, wellR, wellG, wellB) // Center grille slot
                b.addBox(0f, 0.30f, bZ + 0.24f, 0.84f, 0.11f, 0.06f, 0.14f, 0.16f, 0.20f)
                for (side in floatArrayOf(-1f, 1f)) {
                    b.addBox(side * 0.92f, 0.50f, bZ + 0.24f, 0.42f, 0.16f, 0.06f, wellR, wellG, wellB)
                    b.addBox(side * 0.92f, 0.50f, bZ + 0.26f, 0.24f, 0.10f, 0.04f, 1.0f, 0.95f, 0.72f)
                    b.addBox(side * 1.18f, 0.40f, bZ + 0.22f, 0.12f, 0.12f, 0.06f, 1.0f, 0.64f, 0.08f) // Corner amber
                }
            }
            isLongNose || spec.hoodStyle == HoodStyle.RETRO_LONESTAR -> {
                // Teal "Altiplano 540" & Copper Orange style: massive flat chrome Texas slab bumper
                val bZ = if (isLongNose) 3.22f else 3.06f
                b.addTaperedBox(0f, 0.26f, bZ, 2.58f, 0.42f, 2.60f, 0.36f, 0.68f, r = cR, g = cG, b = cB)
                b.addBox(0f, 0.48f, bZ + 0.22f, 0.78f, 0.18f, 0.06f, wellR, wellG, wellB)
                for (side in floatArrayOf(-1f, 1f)) {
                    b.addBox(side * 0.68f, 0.42f, bZ + 0.22f, 0.16f, 0.16f, 0.08f, wellR, wellG, wellB) // Tow cutout
                    b.addBox(side * 1.04f, 0.48f, bZ + 0.22f, 0.28f, 0.13f, 0.05f, 1.0f, 0.74f, 0.14f) // Fog lamp
                }
            }
            isAeroUs -> {
                // White "cón 740" style: sculpted deep body-colored aero bumper with dark intakes & fog pods
                val bZ = 3.08f
                b.addTaperedBox(0f, 0.26f, bZ, 2.56f, 0.50f, 2.46f, 0.36f, 0.66f, topDz = -0.05f, r = pR * 0.96f, g = pG * 0.96f, b = pB * 0.96f)
                b.addBox(0f, 0.46f, bZ + 0.25f, 1.32f, 0.22f, 0.06f, wellR, wellG, wellB)
                b.addBox(0f, 0.54f, bZ + 0.26f, 1.24f, 0.05f, 0.04f, cR, cG, cB) // Thin chrome trim bar
                for (side in floatArrayOf(-1f, 1f)) {
                    b.addBox(side * 0.96f, 0.48f, bZ + 0.24f, 0.32f, 0.15f, 0.06f, wellR, wellG, wellB)
                    b.addBox(side * 0.96f, 0.48f, bZ + 0.26f, 0.22f, 0.10f, 0.04f, 0.98f, 0.98f, 0.90f)
                }
            }
            spec.hoodStyle == HoodStyle.CHISELED_MACKO -> {
                // Bright Red "Himno Rept" style: aggressive deep body-colored dropped bumper with dark recesses
                val bZ = 3.08f
                b.addTaperedBox(0f, 0.24f, bZ, 2.60f, 0.48f, 2.52f, 0.40f, 0.70f, topDz = -0.02f, r = pR * 0.96f, g = pG * 0.96f, b = pB * 0.96f)
                b.addBox(0f, 0.46f, bZ + 0.24f, 1.18f, 0.22f, 0.07f, wellR, wellG, wellB)
                for (side in floatArrayOf(-1f, 1f)) {
                    b.addBox(side * 0.94f, 0.46f, bZ + 0.24f, 0.38f, 0.18f, 0.06f, wellR, wellG, wellB)
                    b.addBox(side * 0.94f, 0.46f, bZ + 0.26f, 0.22f, 0.11f, 0.04f, 1.0f, 0.94f, 0.78f)
                }
            }
            spec.hoodStyle == HoodStyle.MUSCLE_WESTERNO -> {
                // Deep Royal Blue style: massive dark-gunmetal chrome heavy slab bumper
                val bZ = 3.12f
                b.addTaperedBox(0f, 0.24f, bZ, 2.60f, 0.46f, 2.58f, 0.38f, 0.70f, r = 0.22f, g = 0.25f, b = 0.30f)
                b.addBox(0f, 0.56f, bZ + 0.24f, 2.48f, 0.07f, 0.04f, cR, cG, cB)
                b.addBox(0f, 0.36f, bZ + 0.24f, 1.32f, 0.18f, 0.06f, wellR, wellG, wellB)
                for (side in floatArrayOf(-1f, 1f)) {
                    b.addBox(side * 0.98f, 0.42f, bZ + 0.24f, 0.28f, 0.12f, 0.04f, 1.0f, 0.96f, 0.80f)
                }
            }
            else -> {
                // Euro COE wrap-around bold sculpted bumper
                val bZ = if (spec.hoodStyle == HoodStyle.EURO_COE_DAFO) 2.28f else 2.12f
                b.addTaperedBox(0f, 0.28f, bZ, 2.54f, 0.50f, 2.48f, 0.40f, 0.76f, topDz = -0.03f, r = pR * 0.95f, g = pG * 0.95f, b = pB * 0.95f)
                b.addBox(0f, 0.62f, bZ + 0.24f, 1.66f, 0.28f, 0.08f, wellR, wellG, wellB)
                b.addBox(0f, 0.44f, bZ + 0.25f, 1.44f, 0.055f, 0.05f, cR, cG, cB)
                for (side in floatArrayOf(-1f, 1f)) {
                    b.addBox(side * 0.98f, 0.50f, bZ + 0.24f, 0.28f, 0.13f, 0.05f, 1.0f, 0.96f, 0.82f)
                }
            }
        }

        // Signature Oversized Polished Aluminum Fuel Tanks OR Full-Length Gunmetal Aero Side Skirts w/ LED Chicken Lights (#46)
        val tankFrontZ = if (isEuroCoe) 0.52f else 1.24f
        val tankBackZ = if (isEuroCoe) -1.04f else -1.10f
        if (isT680_46) {
            for (side in floatArrayOf(-1f, 1f)) {
                val sx = side * 1.21f
                // Deep gunmetal aero side skirt panel bridging front fender to lead rear axle
                b.addBox(sx * 0.97f, 0.78f, 0.25f, 0.14f, 0.62f, 2.74f, pR * 0.92f, pG * 0.92f, pB * 0.92f)
                b.addTaperedBox(sx * 0.99f, 0.46f, 0.28f, 0.16f, 2.66f, 0.12f, 2.54f, 0.18f, r = dkR, g = dkG, b = dkB)
                // Glossy raised center crease panel on skirt
                b.addBox(sx * 1.015f, 0.86f, 0.02f, 0.05f, 0.24f, 2.22f, pR * 1.05f, pG * 1.05f, pB * 1.05f)
                // Recessed matte-black step cutout under cab door
                b.addBox(sx * 1.01f, 0.68f, 0.90f, 0.14f, 0.36f, 0.92f, wellR, wellG, wellB)
                b.addBox(sx * 1.035f, 0.54f, 0.90f, 0.10f, 0.045f, 0.86f, 0.30f, 0.32f, 0.35f)
                b.addBox(sx * 1.035f, 0.80f, 0.90f, 0.10f, 0.045f, 0.86f, 0.30f, 0.32f, 0.35f)
                // Angled matte-black kick-up transition into rear tri-axle fender
                b.addTaperedBox(sx * 0.99f, 0.48f, -0.92f, 0.16f, 0.56f, 0.14f, 0.34f, 0.50f, topDz = -0.18f, r = dkR, g = dkG, b = dkB)
                // Upper skirt trim bar + glowing amber/orange-red LED chicken lights
                b.addBox(sx * 1.02f, 1.08f, 0.06f, 0.08f, 0.07f, 2.48f, dkR, dkG, dkB)
                for (i in 0..7) {
                    val lz = 1.18f - i * 0.31f
                    b.addBox(sx * 1.06f, 1.08f, lz, 0.028f, 0.040f, 0.072f, 1.0f, 0.46f, 0.08f)
                }
                // Lower full-length matte-black lightbar rail studded with amber/orange-red LED chicken lights
                b.addBox(sx * 1.03f, 0.40f, 0.06f, 0.09f, 0.08f, 2.66f, dkR, dkG, dkB)
                for (i in 0..10) {
                    val lz = 1.24f - i * 0.24f
                    b.addBox(sx * 1.072f, 0.40f, lz, 0.028f, 0.042f, 0.072f, 1.0f, 0.42f, 0.08f)
                }
            }
        } else {
            for (side in floatArrayOf(-1f, 1f)) {
                b.addCylinderZ(side * 1.00f, 0.78f, tankBackZ, tankFrontZ, 0.34f, 28, sR * 1.04f, sG * 1.04f, sB * 1.04f, domedCaps = true)
                b.addCylinderY(side * 1.00f, 1.12f, (tankFrontZ + tankBackZ) * 0.5f + 0.30f, 0.06f, 0.06f, 0.08f, 14, cR, cG, cB)
                for (strapZ in floatArrayOf(tankFrontZ - 0.36f, tankBackZ + 0.36f)) {
                    b.addCylinderZ(side * 1.00f, 0.78f, strapZ - 0.055f, strapZ + 0.055f, 0.352f, 28, wellR, wellG, wellB)
                }
                val stepMidZ = (tankFrontZ + tankBackZ) * 0.5f
                val stepLen = (tankFrontZ - tankBackZ) + 0.28f
                HighPolyGeom.addRoundedBarZ(b, side * 1.19f, 0.62f, stepMidZ, stepLen, 0.12f, 0.036f, cR, cG, cB, rings = 12)
                HighPolyGeom.addRoundedBarZ(b, side * 1.21f, 0.90f, stepMidZ + 0.20f, stepLen * 0.68f, 0.10f, 0.034f, sR, sG, sB, rings = 12)
                b.addBox(side * 1.12f, 0.74f, tankFrontZ + 0.14f, 0.34f, 0.44f, 0.36f, cR * 0.94f, cG * 0.94f, cB * 0.94f)
                b.addBox(side * 1.26f, 0.74f, tankFrontZ + 0.14f, 0.08f, 0.06f, 0.28f, wellR, wellG, wellB)
            }
        }

        // 3. Cab Architecture (Euro Flat-Front COE vs American Chunky Conventional)
        if (isEuroCoe) {
            val cabFrontZ = if (spec.hoodStyle == HoodStyle.EURO_COE_DAFO) 2.26f else 2.10f
            val cabBackZ = -0.45f
            val cabLen = cabFrontZ - cabBackZ
            val cabCenterZ = (cabFrontZ + cabBackZ) * 0.5f
            val cabHeight = when (spec.hoodStyle) {
                HoodStyle.EURO_COE_ACTROS, HoodStyle.EURO_COE_SCANYO -> 2.80f
                HoodStyle.EURO_COE_DAFO -> 2.74f
                else -> 2.66f
            }
            val topRoofY = 1.00f + cabHeight
            // Sculpted rounded lower cab deck & continuous solid side skirts
            b.addBox(0f, 1.24f, cabCenterZ, 2.48f, 0.48f, cabLen, pR * 0.95f, pG * 0.95f, pB * 0.95f)
            val noseStartZ = 1.18f
            val noseLen = (cabFrontZ - noseStartZ).coerceAtLeast(0.50f)
            val noseCenterZ = (cabFrontZ + noseStartZ) * 0.5f
            // Rounded front bulkhead nose block connecting windshield base flush to grille
            b.addTaperedBox(0f, 1.02f, noseCenterZ, 2.48f, noseLen, 2.42f, noseLen * 0.96f, 1.12f, r = pR, g = pG, b = pB)
            // Solid flush rear cab wall sealing back edge
            b.addBox(0f, 1.00f + cabHeight * 0.5f, cabBackZ + 0.08f, 2.48f, cabHeight, 0.18f, pR, pG, pB)
            for (side in floatArrayOf(-1f, 1f)) {
                // Solid B-pillars / rear sleeper side quarters connecting flush to rear wall
                b.addBox(side * 1.19f, 2.14f, -0.26f, 0.12f, 1.56f, 0.38f, pR * 0.95f, pG * 0.95f, pB * 0.95f)
                // Cleanly sloped front A-pillars anchored at cabFrontZ
                b.addTaperedBox(side * 1.16f, 2.12f, cabFrontZ - 0.06f, 0.16f, 0.18f, 0.14f, 0.15f, 1.06f, topDz = -0.14f, r = pR * 0.94f, g = pG * 0.94f, b = pB * 0.94f)
                // Side forward window cheek panels bridging A-pillar back to door opening (no floating gaps!)
                b.addBox(side * 1.20f, 2.16f, (cabFrontZ + noseStartZ) * 0.5f, 0.10f, 0.18f, noseLen * 0.96f, pR * 0.96f, pG * 0.96f, pB * 0.96f)
                b.addBox(side * 1.20f, 3.04f, (cabFrontZ + noseStartZ) * 0.5f, 0.10f, 0.18f, noseLen * 0.96f, pR * 0.98f, pG * 0.98f, pB * 0.98f)
                // Smooth wheel arch fenders over front steer axle
                HighPolyGeom.addSmoothArchFender(
                    b, side * 1.12f, 0.52f, 1.55f, 0.58f, 0.62f,
                    pR, pG, pB, wellR, wellG, wellB, segs = 24
                )
                b.addBox(side * 1.22f, 1.38f, 1.55f, 0.18f, 0.14f, 1.34f, pR, pG, pB)
                // Rear aerodynamic side deflectors placed strictly BEHIND exhaust stacks (zero clipping!)
                b.addBox(side * 1.21f, 2.30f, cabBackZ - 0.42f, 0.08f, 2.28f, 0.28f, pR * 0.94f, pG * 0.94f, pB * 0.94f)
                // Crisp horizontal signature stripe wrapping side
                b.addBox(side * 1.255f, 1.72f, cabCenterZ + 0.12f, 0.03f, 0.22f, cabLen * 0.92f, aR, aG, aB)
                b.addBox(side * 1.26f, 1.85f, cabCenterZ + 0.12f, 0.02f, 0.05f, cabLen * 0.92f, cR, cG, cB)
            }
            // Right passenger door & window frame flush with side walls (±1.20)
            val euroDoorLen = (noseStartZ + 0.22f).coerceAtLeast(1.10f)
            val euroDoorMidZ = (noseStartZ - 0.22f) * 0.5f
            b.addBox(-1.20f, 1.78f, euroDoorMidZ, 0.09f, 0.76f, euroDoorLen, pR, pG, pB)
            b.addBox(-1.255f, 1.94f, 0.08f, 0.03f, 0.07f, 0.22f, cR, cG, cB)
            b.addBox(-1.20f, 2.52f, noseStartZ - 0.04f, 0.08f, 0.78f, 0.09f, pR * 0.90f, pG * 0.90f, pB * 0.90f)
            b.addBox(-1.20f, 2.52f, -0.14f, 0.08f, 0.78f, 0.09f, pR * 0.90f, pG * 0.90f, pB * 0.90f)
            b.addBox(-1.20f, 2.94f, euroDoorMidZ, 0.08f, 0.10f, euroDoorLen, pR * 0.92f, pG * 0.92f, pB * 0.92f)
            // Driver-side upper header rail & rear jamb so hinged door closes seamlessly
            b.addBox(1.20f, 2.94f, euroDoorMidZ, 0.08f, 0.10f, euroDoorLen, pR * 0.92f, pG * 0.92f, pB * 0.92f)
            if (includeHood) {
                b.addBox(0f, 2.56f, cabFrontZ - 0.09f, 2.26f, 0.88f, 0.06f, glR, glG, glB)
                b.addBox(-1.22f, 2.54f, euroDoorMidZ, 0.04f, 0.70f, euroDoorLen * 0.92f, glR, glG, glB)
                b.addBox(1.22f, 2.54f, euroDoorMidZ, 0.04f, 0.70f, euroDoorLen * 0.92f, glR, glG, glB)
                // Also render closed left driver door in garage/showroom preview
                b.addBox(1.20f, 1.78f, euroDoorMidZ, 0.09f, 0.76f, euroDoorLen, pR, pG, pB)
                b.addBox(1.255f, 1.94f, 0.08f, 0.03f, 0.07f, 0.22f, cR, cG, cB)
                b.addBox(1.20f, 2.52f, noseStartZ - 0.04f, 0.08f, 0.78f, 0.09f, pR * 0.90f, pG * 0.90f, pB * 0.90f)
                b.addBox(1.20f, 2.52f, -0.14f, 0.08f, 0.78f, 0.09f, pR * 0.90f, pG * 0.90f, pB * 0.90f)
            }
            // Smooth lofted Euro roof fairing crown (no flat brick roof!)
            val roofBaseY = 3.06f
            val roofPeakY = topRoofY + 0.40f
            val euroRoof = Array(10) { ri ->
                val t = ri / 9f
                val rz = (cabBackZ + 0.04f) + (cabLen - 0.08f) * t
                val slopeF = sin(t * PI.toFloat()).pow(0.45f)
                val h = (roofPeakY - roofBaseY) * (0.65f + 0.35f * (1f - t * 0.55f))
                Array(17) { ui ->
                    val u = (ui / 16f) * 2f - 1f
                    val x = u * (1.23f - 0.05f * t * t)
                    val y = roofBaseY + (1f - u * u * u * u).coerceAtLeast(0f).pow(0.55f) * h * (0.55f + 0.45f * slopeF)
                    HighPolyGeom.V3(x, y, rz)
                }
            }
            HighPolyGeom.emitLoftedGrid(b, euroRoof, closedU = false, pR * 1.03f, pG * 1.03f, pB * 1.03f, flip = true)
            // Deep glossy overhanging sun visor
            b.addTaperedBox(0f, 3.06f, cabFrontZ + 0.04f, 2.38f, 0.32f, 2.28f, 0.22f, 0.22f, topDz = -0.05f, r = visR, g = visG, b = visB)
            for (lx in floatArrayOf(-0.88f, -0.44f, 0f, 0.44f, 0.88f)) {
                b.addCylinderZ(lx, topRoofY + 0.08f, cabFrontZ - 0.14f, cabFrontZ - 0.04f, 0.046f, 12, 1.0f, 0.66f, 0.08f)
            }
            // Front bumper fascia & round recessed headlights (flush with cabFrontZ, zero overlap with hinged grille)
            val gZ = cabFrontZ + 0.04f
            b.addTaperedBox(0f, 0.92f, gZ, 1.96f, 0.14f, 2.02f, 0.12f, 1.08f, r = wellR, g = wellG, b = wellB)
            for (sx in floatArrayOf(-1.00f, 1.00f)) {
                b.addBox(sx, 0.86f, gZ + 0.01f, 0.44f, 0.24f, 0.08f, wellR, wellG, wellB)
                b.addCylinderZ(sx, 0.86f, gZ + 0.03f, gZ + 0.06f, 0.085f, 16, 0.98f, 0.99f, 1.0f, domedCaps = true)
            }
            // Twin rear chrome stacks (24-seg smooth round pipes; LOCKED at z = -0.55f for ExhaustSmokeSystem!)
            for (sx in floatArrayOf(-1.22f, 1.22f)) {
                b.addCylinderY(sx, 0.96f, cabBackZ - 0.10f, 0.11f, 0.11f, 2.86f, 24, cR, cG, cB)
            }
        } else {
            // === AMERICAN CHUNKY CONVENTIONAL TRACTOR ("RUTA BRAVA" DESIGN) ===
            val hoodLen = when {
                isLongNose -> 2.04f
                isAeroUs -> 1.92f
                else -> 1.82f
            }
            val hoodFrontZ = when {
                isLongNose -> 3.16f
                isAeroUs -> 3.04f
                else -> 2.98f
            }
            val hoodMidZ = hoodFrontZ - hoodLen * 0.5f
            val hoodW = when {
                isAeroUs || isMuscle -> 1.86f
                else -> 1.54f
            }

            // Solid Hood & Upright Tall Vertical-Bar Chrome Radiator Grille (when includeHood = true in showroom)
            if (includeHood) {
                val hoodSlope = if (isAeroUs) -0.22f else -0.04f
                b.addTaperedBox(
                    0f, 1.12f, hoodMidZ,
                    hoodW, hoodLen,
                    hoodW * 0.90f, hoodLen * 0.97f,
                    0.96f + hoodSlope * 0.35f, topDz = hoodSlope * 0.5f,
                    r = pR, g = pG, b = pB
                )
                // Raised sculpted top crown
                b.addTaperedBox(
                    0f, 2.04f + hoodSlope * 0.35f, hoodMidZ - 0.02f,
                    hoodW * 0.86f, hoodLen * 0.94f,
                    hoodW * 0.58f, hoodLen * 0.88f,
                    0.13f, topDz = hoodSlope * 0.25f,
                    r = pR * 1.04f, g = pG * 1.04f, b = pB * 1.04f
                )
                // Center trim spear (matte black on #46, chrome on others)
                b.addBox(0f, 2.18f + hoodSlope * 0.35f, hoodMidZ, 0.08f, 0.035f, hoodLen * 0.92f, if (isT680_46) dkR else cR, if (isT680_46) dkG else cG, if (isT680_46) dkB else cB)

                if (isT680_46) {
                    // Sleek matte-black upper hood louver vent strip + bold "46" hood flank badge
                    for (side in floatArrayOf(-1f, 1f)) {
                        val sx = side * (hoodW * 0.475f)
                        b.addTaperedBox(sx, 1.88f, hoodMidZ - 0.12f, 0.045f, 1.38f, 0.045f, 1.32f, 0.065f, topDz = -0.10f, r = dkR, g = dkG, b = dkB)
                        b.addBox(sx, 1.94f, hoodMidZ - 0.10f, 0.035f, 0.035f, 1.28f, 0.22f, 0.24f, 0.27f)
                        // Small black "46" badge on lower forward hood flank
                        addNumber46Decal(b, side * (hoodW * 0.50f), 1.44f, hoodFrontZ - 0.36f, scale = 0.17f, side = side, r = dkR, g = dkG, bl = dkB)
                    }
                    // Matte-black aero mesh grille + subtle horizontal slats
                    val gH = 0.88f; val gW = 1.54f; val gZ = hoodFrontZ + 0.06f
                    b.addTaperedBox(0f, 1.04f, gZ, gW + 0.10f, 0.16f, gW * 0.94f + 0.08f, 0.14f, gH, topDz = hoodSlope * 0.25f, r = dkR, g = dkG, b = dkB)
                    b.addTaperedBox(0f, 1.10f, gZ + 0.03f, gW - 0.08f, 0.12f, gW * 0.90f - 0.06f, 0.10f, gH - 0.14f, topDz = hoodSlope * 0.25f, r = wellR, g = wellG, b = wellB)
                    for (sy in floatArrayOf(1.24f, 1.40f, 1.56f, 1.72f)) {
                        b.addBox(0f, sy, gZ + 0.08f, gW * 0.84f, 0.035f, 0.035f, 0.24f, 0.26f, 0.30f)
                    }
                    b.addBox(0f, 1.08f + gH * 0.90f, gZ + 0.085f, 0.24f, 0.10f, 0.05f, 0.82f, 0.14f, 0.14f)
                } else {
                    // Unbroken horizontal graphic racing stripe running down BOTH sides of the hood!
                    for (side in floatArrayOf(-1f, 1f)) {
                        val sx = side * (hoodW * 0.485f)
                        b.addBox(sx, 1.72f + hoodSlope * 0.2f, hoodMidZ, 0.05f, 0.22f, hoodLen * 0.94f, aR, aG, aB)
                        b.addBox(sx + side * 0.006f, 1.85f + hoodSlope * 0.2f, hoodMidZ, 0.04f, 0.05f, hoodLen * 0.94f, cR, cG, cB)
                        b.addBox(sx + side * 0.006f, 1.59f + hoodSlope * 0.2f, hoodMidZ, 0.04f, 0.04f, hoodLen * 0.94f, wellR, wellG, wellB)
                    }

                    // Iconic tall vertical-bar chrome radiator grille + thick beveled surround!
                    val gH = if (isAeroUs) 0.90f else 1.12f
                    val gW = if (isAeroUs) 1.50f else 1.38f
                    val gZ = hoodFrontZ + 0.06f
                    b.addTaperedBox(0f, 1.04f, gZ, gW + 0.10f, 0.16f, gW * 0.94f + 0.08f, 0.14f, gH, topDz = hoodSlope * 0.25f, r = cR, g = cG, b = cB)
                    b.addTaperedBox(0f, 1.10f, gZ + 0.03f, gW - 0.08f, 0.12f, gW * 0.90f - 0.06f, 0.10f, gH - 0.14f, topDz = hoodSlope * 0.25f, r = wellR, g = wellG, b = wellB)
                    val barCount = if (isClassic) 9 else 7
                    for (i in 0 until barCount) {
                        val fx = -1f + 2f * (i.toFloat() / (barCount - 1f))
                        b.addBox(fx * gW * 0.36f, 1.08f + gH * 0.48f, gZ + 0.085f, 0.048f, gH - 0.18f, 0.04f, cR, cG, cB)
                    }
                    b.addBox(0f, 1.08f + gH * 0.92f, gZ + 0.08f, 0.28f, 0.11f, 0.05f, aR, aG, aB) // Brand badge crest
                }
            }

            // Smooth 20-segment circular front wheel-arch fenders hugging the 0.52m steer tire tightly!
            val fCenterZ = 2.25f
            for (side in floatArrayOf(-1f, 1f)) {
                val fx = side * 0.99f
                b.addBox(side * 0.95f, 0.80f, fCenterZ, 0.48f, 0.52f, 1.06f, wellR, wellG, wellB)
                HighPolyGeom.addSmoothArchFender(
                    b, fx, 0.52f, fCenterZ, 0.62f, 0.66f,
                    pR * 0.97f, pG * 0.97f, pB * 0.97f,
                    wellR, wellG, wellB,
                    segs = 20,
                    startAng = -0.10f,
                    endAng = Math.PI.toFloat() + 0.10f
                )

                // Bold Headlight Pods (matching classic square/dual pods vs aero swept headlights in screenshot)
                if (isAeroUs) {
                    b.addBox(side * 0.99f, 1.16f, 2.94f, 0.44f, 0.22f, 0.18f, wellR, wellG, wellB)
                    b.addBox(side * 0.99f, 1.16f, 3.03f, 0.36f, 0.15f, 0.04f, 0.98f, 0.99f, 1.0f)
                    b.addBox(side * 1.19f, 1.16f, 2.97f, 0.08f, 0.15f, 0.08f, 1.0f, 0.62f, 0.08f) // Amber turn lamp
                } else {
                    // Dark/chrome rectangular dual-headlight bezel perched firmly on front fender
                    val podZ = fCenterZ + 0.68f
                    val bezelR = if (spec.hoodStyle == HoodStyle.CHISELED_MACKO || spec.hoodStyle == HoodStyle.CLASSIC_SQUARE) wellR else cR
                    val bezelG = if (spec.hoodStyle == HoodStyle.CHISELED_MACKO || spec.hoodStyle == HoodStyle.CLASSIC_SQUARE) wellG else cG
                    val bezelB = if (spec.hoodStyle == HoodStyle.CHISELED_MACKO || spec.hoodStyle == HoodStyle.CLASSIC_SQUARE) wellB else cB
                    b.addBox(side * 0.99f, 1.24f, podZ, 0.46f, 0.24f, 0.22f, bezelR, bezelG, bezelB)
                    b.addBox(side * 0.91f, 1.24f, podZ + 0.11f, 0.16f, 0.14f, 0.04f, 1.0f, 0.98f, 0.86f) // Low/Hi inner
                    b.addBox(side * 1.09f, 1.24f, podZ + 0.11f, 0.14f, 0.14f, 0.04f, 1.0f, 0.95f, 0.78f) // Outer
                    b.addBox(side * 1.21f, 1.24f, podZ + 0.04f, 0.07f, 0.14f, 0.10f, 1.0f, 0.62f, 0.08f) // Amber marker
                    // Stainless Vortox air cleaner cans flanking cowl on classic rigs
                    if (isClassic) {
                        b.addCylinderY(side * 0.94f, 1.38f, 1.14f, 0.20f, 0.20f, 0.78f, 12, cR, cG, cB)
                        b.addCylinderY(side * 0.94f, 2.16f, 1.14f, 0.21f, 0.19f, 0.08f, 12, sR, sG, sB)
                    }
                }
            }

            // Cab Structure (clean chunky proportions with continuous stripe & dark overhanging sun visor)
            b.addBox(0f, 1.29f, 0.48f, 2.32f, 0.28f, 1.40f, pR * 0.94f, pG * 0.94f, pB * 0.94f)
            b.addBox(0f, 1.66f, 1.15f, 2.28f, 0.98f, 0.14f, pR, pG, pB)
            b.addBox(0f, 1.72f, 1.22f, 2.30f, 0.22f, 0.04f, aR, aG, aB) // Cowl front accent tie
            for (side in floatArrayOf(-1f, 1f)) {
                b.addTaperedBox(side * 1.08f, 2.12f, 1.12f, 0.13f, 0.13f, 0.12f, 0.12f, 0.82f, topDz = -0.09f, r = pR * 0.95f, g = pG * 0.95f, b = pB * 0.95f)
                b.addBox(side * 1.11f, 2.16f, -0.22f, 0.15f, 1.62f, 0.18f, pR * 0.96f, pG * 0.96f, pB * 0.96f)
            }
            // Right passenger door panel (clean gunmetal on #46, horizontal stripe on classic rigs)
            b.addBox(-1.16f, 1.79f, 0.46f, 0.08f, 0.78f, 1.36f, pR, pG, pB)
            if (!isT680_46) {
                b.addBox(-1.205f, 1.72f, 0.46f, 0.03f, 0.22f, 1.36f, aR, aG, aB)
                b.addBox(-1.21f, 1.85f, 0.46f, 0.025f, 0.05f, 1.36f, cR, cG, cB)
            }
            b.addBox(-1.21f, 1.94f, 0.08f, 0.03f, 0.07f, 0.20f, if (isT680_46) dkR else cR, if (isT680_46) dkG else cG, if (isT680_46) dkB else cB)
            b.addBox(-1.16f, 2.50f, 1.06f, 0.07f, 0.74f, 0.09f, pR * 0.92f, pG * 0.92f, pB * 0.92f)
            b.addBox(-1.16f, 2.50f, -0.16f, 0.07f, 0.74f, 0.09f, pR * 0.92f, pG * 0.92f, pB * 0.92f)

            // When rendering showroom preview (includeHood = true), add glossy deep-tinted cab glass matching screenshot!
            if (includeHood) {
                // Dark glossy windshield + left & right side cab windows
                b.addTaperedBox(0f, 2.13f, 1.08f, 2.08f, 0.08f, 2.04f, 0.06f, 0.76f, topDz = -0.09f, r = glR, g = glG, b = glB)
                b.addBox(-1.17f, 2.50f, 0.46f, 0.04f, 0.66f, 1.18f, glR, glG, glB)
                b.addBox(1.16f, 1.79f, 0.46f, 0.08f, 0.78f, 1.36f, pR, pG, pB)
                if (!isT680_46) {
                    b.addBox(1.205f, 1.72f, 0.46f, 0.03f, 0.22f, 1.36f, aR, aG, aB)
                    b.addBox(1.21f, 1.85f, 0.46f, 0.025f, 0.05f, 1.36f, cR, cG, cB)
                }
                b.addBox(1.21f, 1.94f, 0.08f, 0.03f, 0.07f, 0.20f, if (isT680_46) dkR else cR, if (isT680_46) dkG else cG, if (isT680_46) dkB else cB)
                b.addBox(1.17f, 2.50f, 0.46f, 0.04f, 0.66f, 1.18f, glR, glG, glB)
                b.addBox(1.16f, 2.50f, 1.06f, 0.07f, 0.74f, 0.09f, pR * 0.92f, pG * 0.92f, pB * 0.92f)
                b.addBox(1.16f, 2.50f, -0.16f, 0.07f, 0.74f, 0.09f, pR * 0.92f, pG * 0.92f, pB * 0.92f)
            }

            // Sculpted roof cap, bold overhanging dark glossy sun visor, amber clearance lamps & twin air horns
            b.addTaperedBox(0f, 2.94f, 0.40f, 2.28f, 1.38f, 1.98f, 1.08f, 0.18f, topDz = -0.08f, r = pR * 1.04f, g = pG * 1.04f, b = pB * 1.04f)
            if (isClassic) {
                b.addTaperedBox(0f, 2.12f, 1.14f, 0.055f, 0.07f, 0.05f, 0.06f, 0.82f, topDz = -0.09f, r = cR, g = cG, b = cB)
            }
            // Bold deep sun visor (black on yellow/red/white/blue; gleaming chrome option on long-nose)
            val useChromeVisor = isLongNose
            val vR = if (useChromeVisor) cR else visR
            val vG = if (useChromeVisor) cG else visG
            val vB = if (useChromeVisor) cB else visB
            HighPolyGeom.addRoundedBarX(b, 0f, 2.86f, 1.16f, 2.28f, 0.11f, 0.13f, vR, vG, vB, rings = 14)
            for (lx in floatArrayOf(-0.74f, -0.37f, 0f, 0.37f, 0.74f)) {
                b.addCylinderZ(lx, 2.98f, 1.00f, 1.10f, 0.048f, 12, 1.0f, 0.66f, 0.08f)
            }
            for (side in floatArrayOf(-1f, 1f)) {
                b.addCylinderZ(side * 0.72f, 3.08f, 0.34f, 1.10f, 0.07f, 18, cR, cG, cB, domedCaps = true)
                b.addCylinderZ(side * 0.72f, 3.08f, 1.06f, 1.20f, 0.115f, 18, cR, cG, cB)
            }

            // Chunky Seamless Sleeper Cab (custom Kenvort T680-X #46 studio sleeper vs classic/aero rigs)
            if (isT680_46) {
                val sleeperLen = 2.08f
                val slMidZ = -0.22f - sleeperLen * 0.5f // -1.26f (back face at -2.30f)
                val backZ = -2.30f
                // Tall dark gunmetal studio sleeper box
                b.addTaperedBox(0f, 1.06f, slMidZ, 2.38f, sleeperLen, 2.30f, sleeperLen * 0.98f, 2.34f, r = pR, g = pG, b = pB)
                // Sculpted curved high-roof aero deflector sweeping smoothly up to the flat matte-black rear extender wall!
                b.addTaperedBox(0f, 3.00f, 0.16f, 2.28f, 1.56f, 2.24f, 1.24f, 0.34f, topDz = -0.22f, r = pR * 1.04f, g = pG * 1.04f, b = pB * 1.04f)
                b.addTaperedBox(0f, 3.30f, -0.78f, 2.28f, 2.94f, 2.22f, 2.48f, 0.30f, topDz = -0.24f, r = pR * 1.06f, g = pG * 1.06f, b = pB * 1.06f)
                b.addTaperedBox(0f, 3.56f, -1.20f, 2.24f, 2.18f, 2.18f, 1.66f, 0.24f, topDz = -0.26f, r = pR * 1.08f, g = pG * 1.08f, b = pB * 1.08f)
                b.addTaperedBox(0f, 3.76f, -1.56f, 2.18f, 1.48f, 2.14f, 1.06f, 0.20f, topDz = -0.21f, r = pR * 1.10f, g = pG * 1.10f, b = pB * 1.10f)
                // Signature amber roof strobe beacon perched on forward roof fairing brow
                b.addCylinderY(0f, 3.44f, 0.18f, 0.10f, 0.085f, 0.07f, 10, dkR, dkG, dkB)
                b.addCylinderY(0f, 3.50f, 0.18f, 0.082f, 0.068f, 0.14f, 10, 1.0f, 0.42f, 0.05f)
                // Flat vertical matte-black rear cab extender wall closing the back edge sharply (exact screenshot silhouette!)
                b.addBox(0f, 2.52f, backZ - 0.04f, 2.38f, 2.92f, 0.14f, dkR, dkG, dkB)
                for (side in floatArrayOf(-1f, 1f)) {
                    b.addBox(side * 1.19f, 2.52f, backZ - 0.02f, 0.12f, 2.92f, 0.24f, dkR, dkG, dkB)
                }
                b.addBox(0f, 2.74f, backZ - 0.12f, 0.50f, 0.13f, 0.06f, 1.0f, 0.96f, 0.84f) // Rear cab work light

                // Signature decals & details on BOTH sides of studio sleeper
                for (side in floatArrayOf(-1f, 1f)) {
                    val fx = side * 1.185f
                    // Upper black "46" unit number decal
                    addNumber46Decal(b, fx, 3.24f, -0.82f, scale = 0.26f, side = side, r = dkR, g = dkG, bl = dkB)
                    // Narrow dark tinted upper sleeper window beside "46"
                    b.addBox(fx, 3.24f, -1.52f, 0.05f, 0.26f, 0.86f, glR, glG, glB)
                    b.addBox(fx - side * 0.008f, 3.24f, -1.52f, 0.03f, 0.30f, 0.90f, dkR, dkG, dkB)
                    // 3-Flag North America Stripe (MX green-white-red | USA blue-red-white | CA red-white-red)
                    addNorthAmericaFlagsDecal(b, fx + side * 0.008f, 2.98f, -1.36f, side = side)
                    // Lower rectangular louvered sleeper bunk door with bright silver metallic frame
                    val doorZ = -1.34f
                    b.addBox(fx + side * 0.005f, 2.24f, doorZ, 0.045f, 0.72f, 0.58f, dkR, dkG, dkB)
                    // Silver metallic perimeter frame
                    b.addBox(fx + side * 0.015f, 2.59f, doorZ, 0.03f, 0.035f, 0.58f, 0.76f, 0.79f, 0.83f)
                    b.addBox(fx + side * 0.015f, 1.89f, doorZ, 0.03f, 0.035f, 0.58f, 0.76f, 0.79f, 0.83f)
                    b.addBox(fx + side * 0.015f, 2.24f, doorZ + 0.28f, 0.03f, 0.70f, 0.035f, 0.76f, 0.79f, 0.83f)
                    b.addBox(fx + side * 0.015f, 2.24f, doorZ - 0.28f, 0.03f, 0.70f, 0.035f, 0.76f, 0.79f, 0.83f)
                    // Dark horizontal louver slats inside silver frame
                    for (k in 0..5) {
                        val ly = 1.98f + k * 0.095f
                        b.addBox(fx + side * 0.018f, ly, doorZ, 0.025f, 0.032f, 0.48f, 0.54f, 0.57f, 0.61f)
                    }
                    // Lower small red/white compartment badge plate right below the louvered sleeper door
                    b.addBox(fx + side * 0.012f, 1.56f, doorZ, 0.035f, 0.30f, 0.44f, 0.78f, 0.80f, 0.84f)
                    b.addBox(fx + side * 0.022f, 1.62f, doorZ, 0.022f, 0.12f, 0.34f, 0.94f, 0.95f, 0.97f)
                    b.addBox(fx + side * 0.022f, 1.49f, doorZ, 0.022f, 0.10f, 0.34f, 0.82f, 0.14f, 0.14f)
                    // Subtle vertical seam between cab door & sleeper
                    b.addBox(side * 1.195f, 2.15f, -0.22f, 0.03f, 2.10f, 0.03f, dkR, dkG, dkB)
                }
            } else {
                val sleeperH = when {
                    isAeroUs || spec.hoodStyle == HoodStyle.MUSCLE_WESTERNO -> 2.42f
                    isLongNose -> 2.10f
                    spec.hoodStyle == HoodStyle.CLASSIC_SQUARE -> 2.02f
                    else -> 1.94f
                }
                val sleeperLen = when {
                    isAeroUs -> 2.04f
                    spec.hoodStyle == HoodStyle.MUSCLE_WESTERNO -> 1.98f
                    else -> 1.84f
                }
                val slMidZ = -0.22f - sleeperLen * 0.5f
                b.addTaperedBox(0f, 1.06f, slMidZ, 2.38f, sleeperLen, 2.28f, sleeperLen * 0.96f, sleeperH, r = pR, g = pG, b = pB)
                b.addTaperedBox(0f, 1.06f + sleeperH, slMidZ, 2.28f, sleeperLen * 0.96f, 1.94f, sleeperLen * 0.84f, 0.28f, r = pR * 1.05f, g = pG * 1.05f, b = pB * 1.05f)
                // Seamless aero roof fairing cap bridging day cab roof to tall sleeper on aero/high-roof rigs
                if (isAeroUs || spec.hoodStyle == HoodStyle.MUSCLE_WESTERNO) {
                    b.addTaperedBox(0f, 3.06f, 0.34f, 2.26f, 1.24f, 2.10f, 0.68f, 0.48f, topDz = -0.26f, r = pR * 1.05f, g = pG * 1.05f, b = pB * 1.05f)
                }
                // Unbroken horizontal signature stripe wrapping cleanly around sleeper!
                b.addBox(0f, 1.72f, slMidZ, 2.405f, 0.22f, sleeperLen - 0.02f, aR, aG, aB)
                b.addBox(0f, 1.85f, slMidZ, 2.41f, 0.05f, sleeperLen - 0.02f, cR, cG, cB)
                b.addBox(0f, 1.59f, slMidZ, 2.41f, 0.04f, sleeperLen - 0.02f, wellR, wellG, wellB)
                for (side in floatArrayOf(-1f, 1f)) {
                    // Dark glossy bunk windows (upper + lower on high-roof sleepers)
                    b.addBox(side * 1.19f, 2.24f, slMidZ, 0.06f, 0.50f, 0.78f, glR, glG, glB)
                    if (isAeroUs || spec.hoodStyle == HoodStyle.MUSCLE_WESTERNO) {
                        b.addBox(side * 1.14f, 3.12f, slMidZ, 0.06f, 0.32f, 0.72f, glR, glG, glB)
                    }
                    // Lower baggage hatch + chrome handle
                    b.addBox(side * 1.20f, 1.38f, slMidZ, 0.04f, 0.52f, 0.74f, pR * 0.90f, pG * 0.90f, pB * 0.90f)
                    b.addBox(side * 1.22f, 1.44f, slMidZ + 0.24f, 0.03f, 0.08f, 0.14f, cR, cG, cB)
                    // Side sleeper fairing extenders
                    b.addBox(side * 1.19f, 1.06f + sleeperH * 0.5f, slMidZ - sleeperLen * 0.52f, 0.09f, sleeperH * 0.94f, 0.36f, pR * 0.93f, pG * 0.93f, pB * 0.93f)
                }
                b.addBox(0f, 2.74f, slMidZ - sleeperLen * 0.52f, 0.50f, 0.13f, 0.08f, 1.0f, 0.96f, 0.84f) // Rear cab work light

                // Tall Twin 24-Seg Gleaming Chrome Vertical Exhaust Stacks (LOCKED at stZ = -0.22f!)
                val stackH = if (isLongNose) 3.16f else if (isAeroUs) 3.10f else 2.94f
                for (sx in floatArrayOf(-1.26f, 1.26f)) {
                    val stZ = -0.22f
                    b.addCylinderY(sx, 0.88f, stZ, 0.138f, 0.138f, stackH, 24, cR, cG, cB)
                    b.addCylinderY(sx, 1.16f, stZ, 0.165f, 0.165f, 1.56f, 24, sR * 1.04f, sG * 1.04f, sB * 1.04f)
                    b.addTaperedBox(sx, 0.88f + stackH, stZ - 0.06f, 0.24f, 0.24f, 0.19f, 0.24f, 0.32f, topDz = -0.15f, r = cR, g = cG, b = cB)
                }
            }
        }

        if (includeWheels) {
            val frontZ = if (isEuroCoe) 1.55f else 2.25f
            if (isT680_46) {
                addDarkAlloyWheelDetails(b, -1.10f, 0.52f, frontZ, 0.30f, 0.52f)
                addDarkAlloyWheelDetails(b, 1.10f, 0.52f, frontZ, 0.30f, 0.52f)
                for (az in floatArrayOf(-1.62f, -2.72f, -3.82f)) {
                    addDarkAlloyWheelDetails(b, -1.08f, 0.52f, az, 0.42f, 0.52f)
                    addDarkAlloyWheelDetails(b, 1.08f, 0.52f, az, 0.42f, 0.52f)
                }
            } else {
                b.addWheelX(-1.10f, 0.52f, frontZ, 0.30f, 0.52f, sides = 36)
                b.addWheelX(1.10f, 0.52f, frontZ, 0.30f, 0.52f, sides = 36)
                for (az in rearAxlesZ) {
                    b.addWheelX(-1.08f, 0.52f, az, 0.42f, 0.52f, sides = 36)
                    b.addWheelX(1.08f, 0.52f, az, 0.42f, 0.52f, sides = 36)
                }
            }
        }
        return b.build()
    }

    /**
     * Detailed 3D heavy-duty diesel engine bay (block, valve cover, turbochargers, charge pipes, radiator & belts)
     * visible whenever the player opens the truck hood/service hatch!
     */
    fun buildDieselEngineBayMesh(spec: AmericanTruckSpec): MeshData {
        val b = LowPolyBuilder()
        val (vcR, vcG, vcB) = when (spec.soundProfile.engineChar) {
            0 -> Triple(0.84f, 0.14f, 0.12f) // Cummins Red
            1 -> Triple(0.96f, 0.72f, 0.08f) // CAT Yellow
            2 -> Triple(0.20f, 0.62f, 0.44f) // Detroit Alpine Green/Silver
            3 -> Triple(0.14f, 0.34f, 0.56f) // Volvo D13 Blue
            4 -> Triple(0.76f, 0.18f, 0.16f) // Scania V8 Crimson
            5 -> Triple(0.58f, 0.62f, 0.68f) // MB OM471 Alloy
            6 -> Triple(0.18f, 0.22f, 0.28f) // MAN D26 Slate
            else -> Triple(0.86f, 0.42f, 0.10f) // Mack MP8 Copper/Gold
        }
        val isV8 = spec.soundProfile.isV8
        // Dark oil pan & engine block sitting squarely between frame rails
        b.addBox(0f, 1.12f, 2.04f, 0.76f, 0.44f, 1.32f, 0.16f, 0.17f, 0.20f)
        if (isV8) {
            // V-angle twin banks & valve covers
            b.addBox(-0.28f, 1.50f, 2.04f, 0.30f, 0.32f, 1.18f, 0.26f, 0.28f, 0.32f)
            b.addBox(0.28f, 1.50f, 2.04f, 0.30f, 0.32f, 1.18f, 0.26f, 0.28f, 0.32f)
            b.addBox(-0.30f, 1.70f, 2.04f, 0.28f, 0.12f, 1.12f, vcR, vcG, vcB)
            b.addBox(0.30f, 1.70f, 2.04f, 0.28f, 0.12f, 1.12f, vcR, vcG, vcB)
        } else {
            // Tall inline-6 cylinder head & ribbed painted valve cover
            b.addBox(0f, 1.54f, 2.02f, 0.56f, 0.46f, 1.30f, 0.26f, 0.28f, 0.32f)
            b.addBox(0f, 1.82f, 2.02f, 0.50f, 0.16f, 1.24f, vcR, vcG, vcB)
            for (rz in floatArrayOf(1.6f, 1.8f, 2.0f, 2.2f, 2.4f)) {
                b.addBox(0f, 1.91f, rz, 0.48f, 0.03f, 0.08f, 0.84f, 0.86f, 0.90f)
            }
        }
        // Turbocharger snail housing + chrome intake & charge-air pipes
        b.addCylinderZ(-0.46f, 1.62f, 1.82f, 2.18f, 0.18f, 12, 0.72f, 0.76f, 0.82f)
        b.addCylinderZ(-0.46f, 1.62f, 2.18f, 2.38f, 0.14f, 10, 0.62f, 0.34f, 0.22f) // Hot exhaust side
        b.addBox(-0.46f, 1.76f, 2.42f, 0.12f, 0.12f, 0.44f, 0.18f, 0.54f, 0.92f) // Blue silicone boot + pipe
        b.addBox(0.42f, 1.62f, 2.26f, 0.12f, 0.12f, 0.62f, 0.82f, 0.86f, 0.90f) // Intake crossover
        // Exhaust manifold & heat shield on right bank
        b.addBox(0.38f, 1.48f, 2.00f, 0.16f, 0.18f, 1.12f, 0.42f, 0.28f, 0.22f)
        // Radiator core, shroud, yellow cooling fan, pulleys & coolant reservoir
        b.addBox(0f, 1.46f, 2.74f, 1.10f, 0.84f, 0.14f, 0.66f, 0.70f, 0.76f)
        b.addCylinderZ(0f, 1.46f, 2.60f, 2.68f, 0.34f, 14, 0.94f, 0.76f, 0.12f) // Yellow fan
        b.addCylinderZ(0f, 1.24f, 2.64f, 2.70f, 0.11f, 10, 0.12f, 0.13f, 0.15f) // Crank pulley
        b.addBox(0.56f, 1.76f, 1.56f, 0.28f, 0.22f, 0.24f, 0.96f, 0.92f, 0.62f) // Coolant surge tank
        b.addCylinderY(0.46f, 1.32f, 2.48f, 0.09f, 0.09f, 0.26f, 10, 0.96f, 0.96f, 0.98f) // Oil filter
        return b.build()
    }

    /**
     * Separate articulated fiberglass tilt-hood (or hinged Euro grille service cover) pivoting at origin (0,0,0).
     */
    fun buildTruckHoodMesh(spec: AmericanTruckSpec, livery: TruckPaintLivery): MeshData {
        if (spec.hoodStyle == HoodStyle.AERO_T680_46) {
            return AeroT680MeshBuilder.buildHoodOnly(livery)
        }
        val b = LowPolyBuilder()
        val pR = livery.rgbPrimary[0]; val pG = livery.rgbPrimary[1]; val pB = livery.rgbPrimary[2]
        val aR = livery.rgbAccent[0]; val aG = livery.rgbAccent[1]; val aB = livery.rgbAccent[2]
        val chrR = 0.88f; val chrG = 0.91f; val chrB = 0.95f
        val darkR = 0.10f; val darkG = 0.11f; val darkB = 0.14f
        val isEuro = spec.hoodStyle == HoodStyle.EURO_COE_SCANYO ||
            spec.hoodStyle == HoodStyle.EURO_COE_FH16 ||
            spec.hoodStyle == HoodStyle.EURO_COE_ACTROS ||
            spec.hoodStyle == HoodStyle.EURO_COE_MANO ||
            spec.hoodStyle == HoodStyle.EURO_COE_DAFO
        if (isEuro) {
            // Hinged top front grille panel lifts forward/upward from pivot (0, 2.02, 2.14)
            b.addTaperedBox(0f, -0.84f, 0.03f, 1.92f, 0.10f, 1.84f, 0.09f, 0.84f, r = pR * 0.96f, g = pG * 0.96f, b = pB * 0.96f)
            // Top rubber hinge weather seal + side seam bevels
            b.addBox(0f, -0.02f, 0.04f, 1.86f, 0.045f, 0.10f, darkR, darkG, darkB)
            b.addBox(-0.92f, -0.44f, 0.06f, 0.05f, 0.80f, 0.08f, aR, aG, aB)
            b.addBox(0.92f, -0.44f, 0.06f, 0.05f, 0.80f, 0.08f, aR, aG, aB)
            // Recessed black radiator intake mesh cavity
            b.addBox(0f, -0.44f, 0.09f, 1.62f, 0.68f, 0.04f, 0.08f, 0.09f, 0.12f)
            // Brand-distinctive slats & emblem bar
            val slatCount = when (spec.hoodStyle) {
                HoodStyle.EURO_COE_SCANYO -> 4
                HoodStyle.EURO_COE_DAFO -> 5
                else -> 3
            }
            for (i in 0 until slatCount) {
                val t = if (slatCount == 1) 0.5f else i.toFloat() / (slatCount - 1f)
                val sy = -0.70f + t * 0.52f
                val sw = if (spec.hoodStyle == HoodStyle.EURO_COE_SCANYO) 1.54f - i * 0.08f else 1.54f
                b.addBox(0f, sy, 0.12f, sw, 0.055f, 0.03f, chrR, chrG, chrB)
                b.addBox(0f, sy - 0.03f, 0.11f, sw * 0.98f, 0.02f, 0.02f, 0.22f, 0.25f, 0.30f)
            }
            if (spec.hoodStyle == HoodStyle.EURO_COE_FH16) {
                // Iconic diagonal slash badge bar
                for (k in 0..6) {
                    val f = -1f + k * 0.33f
                    b.addBox(f * 0.56f, -0.44f + f * 0.26f, 0.14f, 0.14f, 0.06f, 0.02f, chrR, chrG, chrB)
                }
            }
            if (spec.hoodStyle == HoodStyle.EURO_COE_ACTROS) {
                // Central star ring emblem
                b.addCylinderZ(0f, -0.44f, 0.12f, 0.15f, 0.14f, 12, chrR, chrG, chrB)
                b.addCylinderZ(0f, -0.44f, 0.14f, 0.16f, 0.10f, 12, 0.12f, 0.14f, 0.18f)
            } else {
                // Chrome badge bar centerpiece
                b.addBox(0f, -0.22f, 0.14f, 0.52f, 0.09f, 0.025f, chrR, chrG, chrB)
            }
            // Lift latches at lower edge
            b.addBox(-0.68f, -0.78f, 0.11f, 0.14f, 0.05f, 0.03f, darkR, darkG, darkB)
            b.addBox(0.68f, -0.78f, 0.11f, 0.14f, 0.05f, 0.03f, darkR, darkG, darkB)
        } else {
            // Full conventional tilt-hood cover lifting forward from grille hinge (0, 1.08, 2.94)
            val isAero = spec.hoodStyle == HoodStyle.AERO_SLOPED ||
                spec.hoodStyle == HoodStyle.AERO_VOLVOX_US ||
                spec.hoodStyle == HoodStyle.AERO_T680_46
            val isT680_46 = spec.hoodStyle == HoodStyle.AERO_T680_46
            val isLongNose = spec.hoodStyle == HoodStyle.LONG_NOSE_389
            val isClassic = spec.hoodStyle == HoodStyle.CLASSIC_SQUARE || isLongNose || spec.hoodStyle == HoodStyle.RETRO_LONESTAR
            val isMuscle = spec.hoodStyle == HoodStyle.CHISELED_MACKO || spec.hoodStyle == HoodStyle.MUSCLE_WESTERNO
            val hoodLen = when {
                isLongNose -> 2.04f
                isAero -> 1.92f
                else -> 1.82f
            }
            val hoodW = when {
                isAero || isMuscle -> 1.86f
                else -> 1.54f
            }
            val midZ = -hoodLen * 0.5f
            val frontSlopeY = if (isAero) -0.22f else -0.04f
            // Chunky sculpted hood shell + raised crown + center trim spear
            b.addTaperedBox(
                0f, 0.04f, midZ,
                hoodW, hoodLen,
                hoodW * 0.90f, hoodLen * 0.97f,
                0.96f + frontSlopeY * 0.35f, topDz = frontSlopeY * 0.5f,
                r = pR, g = pG, b = pB
            )
            b.addTaperedBox(
                0f, 0.96f + frontSlopeY * 0.35f, midZ - 0.02f,
                hoodW * 0.86f, hoodLen * 0.94f,
                hoodW * 0.58f, hoodLen * 0.88f,
                0.13f, topDz = frontSlopeY * 0.25f,
                r = pR * 1.04f, g = pG * 1.04f, b = pB * 1.04f
            )
            b.addBox(0f, 1.10f + frontSlopeY * 0.35f, midZ, 0.08f, 0.035f, hoodLen * 0.92f, if (isT680_46) darkR * 0.6f else chrR, if (isT680_46) darkG * 0.6f else chrG, if (isT680_46) darkB * 0.6f else chrB)
            if (isT680_46) {
                for (side in listOf(-1f, 1f)) {
                    val sx = side * (hoodW * 0.475f)
                    b.addTaperedBox(sx, 0.80f, midZ - 0.12f, 0.045f, 1.38f, 0.045f, 1.32f, 0.065f, topDz = -0.10f, r = 0.08f, g = 0.085f, b = 0.10f)
                    b.addBox(sx, 0.86f, midZ - 0.10f, 0.035f, 0.035f, 1.28f, 0.22f, 0.24f, 0.27f)
                    addNumber46Decal(b, side * (hoodW * 0.50f), 0.36f, -0.34f, scale = 0.17f, side = side, r = 0.08f, g = 0.085f, bl = 0.10f)
                    b.addBox(side * (hoodW * 0.50f), 0.30f, -hoodLen + 0.14f, 0.06f, 0.16f, 0.05f, darkR, darkG, darkB)
                }
                b.addBox(0f, 0.98f, -hoodLen + 0.02f, hoodW * 0.90f, 0.05f, 0.05f, darkR, darkG, darkB)
                val gH = 0.88f; val gW = 1.54f; val gZ = 0.08f
                b.addTaperedBox(0f, -0.04f, gZ, gW + 0.10f, 0.16f, gW * 0.94f + 0.08f, 0.14f, gH, topDz = frontSlopeY * 0.25f, r = 0.08f, g = 0.085f, b = 0.10f)
                b.addTaperedBox(0f, 0.02f, gZ + 0.03f, gW - 0.08f, 0.12f, gW * 0.90f - 0.06f, 0.10f, gH - 0.14f, topDz = frontSlopeY * 0.25f, r = darkR * 0.55f, g = darkG * 0.55f, b = darkB * 0.55f)
                for (sy in floatArrayOf(0.16f, 0.32f, 0.48f, 0.64f)) {
                    b.addBox(0f, sy, gZ + 0.08f, gW * 0.84f, 0.035f, 0.035f, 0.24f, 0.26f, 0.30f)
                }
                b.addBox(0f, gH * 0.90f, gZ + 0.085f, 0.24f, 0.10f, 0.05f, 0.82f, 0.14f, 0.14f)
            } else {
                // Unbroken horizontal signature stripe lining up exactly with cowl/door/sleeper (y = 1.72 world -> 0.64 local)
                for (side in listOf(-1f, 1f)) {
                    val sx = side * (hoodW * 0.485f)
                    b.addBox(sx, 0.64f + frontSlopeY * 0.2f, midZ, 0.05f, 0.22f, hoodLen * 0.94f, aR, aG, aB)
                    b.addBox(sx + side * 0.006f, 0.77f + frontSlopeY * 0.2f, midZ, 0.04f, 0.05f, hoodLen * 0.94f, chrR, chrG, chrB)
                    b.addBox(sx + side * 0.006f, 0.51f + frontSlopeY * 0.2f, midZ, 0.04f, 0.04f, hoodLen * 0.94f, darkR, darkG, darkB)
                    // Rubber hold-down latch near cowl
                    b.addBox(side * (hoodW * 0.50f), 0.30f, -hoodLen + 0.14f, 0.06f, 0.16f, 0.05f, darkR, darkG, darkB)
                }
                // Cowl gasket seal
                b.addBox(0f, 0.98f, -hoodLen + 0.02f, hoodW * 0.90f, 0.05f, 0.05f, darkR, darkG, darkB)
                // Tall bold vertical-bar chrome radiator grille matching showroom design
                val gH = if (isAero) 0.90f else 1.12f
                val gW = if (isAero) 1.50f else 1.38f
                val gZ = if (isLongNose) 0.22f else 0.08f
                b.addTaperedBox(0f, -0.04f, gZ, gW + 0.10f, 0.16f, gW * 0.94f + 0.08f, 0.14f, gH, topDz = frontSlopeY * 0.25f, r = chrR, g = chrG, b = chrB)
                b.addTaperedBox(0f, 0.02f, gZ + 0.03f, gW - 0.08f, 0.12f, gW * 0.90f - 0.06f, 0.10f, gH - 0.14f, topDz = frontSlopeY * 0.25f, r = darkR * 0.65f, g = darkG * 0.65f, b = darkB * 0.65f)
                val barCount = if (isClassic) 9 else 7
                for (i in 0 until barCount) {
                    val fx = -1f + 2f * (i.toFloat() / (barCount - 1f))
                    b.addBox(fx * gW * 0.36f, gH * 0.48f, gZ + 0.085f, 0.048f, gH - 0.18f, 0.04f, chrR, chrG, chrB)
                }
                b.addBox(0f, gH * 0.92f, gZ + 0.08f, 0.28f, 0.11f, 0.05f, aR, aG, aB)
            }
        }
        return b.build()
    }

    /**
     * Separate sculpted exterior-mounted mirror assembly — UNIQUE design per truck model across all 13 rigs!
     * Always drawn exclusively from this function (never duplicated inside tractorMesh) so zero overlap occurs.
     */
    fun buildExteriorMirrorsMesh(spec: AmericanTruckSpec): MeshData {
        if (spec.hoodStyle == HoodStyle.AERO_T680_46) {
            return AeroT680MeshBuilder.buildMirrorsOnly()
        }
        val b = LowPolyBuilder()
        val chrR = 0.90f; val chrG = 0.92f; val chrB = 0.96f
        val blkR = 0.12f; val blkG = 0.14f; val blkB = 0.17f
        val gunR = 0.20f; val gunG = 0.22f; val gunB = 0.26f
        val glassR = 0.22f; val glassG = 0.28f; val glassB = 0.36f

        when (spec.hoodStyle) {
            HoodStyle.CLASSIC_SQUARE -> {
                // Kenworth W900L: iconic tall tubular chrome West-Coast mirrors + round convex spot pods + twin fender mirrors
                for (side in listOf(-1f, 1f)) {
                    b.addCylinderZ(side * 1.18f, 2.68f, 0.98f, 1.04f, 0.022f, 12, chrR, chrG, chrB)
                    b.addBox(side * 1.32f, 2.68f, 1.00f, 0.36f, 0.032f, 0.032f, chrR, chrG, chrB)
                    b.addBox(side * 1.32f, 2.04f, 1.00f, 0.36f, 0.032f, 0.032f, chrR, chrG, chrB)
                    b.addCylinderY(side * 1.50f, 1.80f, 1.05f, 0.020f, 0.020f, 0.92f, 12, chrR, chrG, chrB)
                    b.addBox(side * 1.42f, 2.38f, 1.08f, 0.22f, 0.49f, 0.048f, chrR, chrG, chrB)
                    b.addBox(side * 1.42f, 2.38f, 1.05f, 0.20f, 0.46f, 0.018f, glassR, glassG, glassB)
                    b.addCylinderZ(side * 1.42f, 1.96f, 1.06f, 1.11f, 0.088f, 18, chrR, chrG, chrB)
                    b.addCylinderY(side * 1.06f, 1.44f, 2.18f, 0.018f, 0.018f, 0.46f, 10, chrR, chrG, chrB)
                    b.addCylinderZ(side * 1.06f, 1.92f, 2.15f, 2.21f, 0.115f, 18, chrR, chrG, chrB)
                }
            }
            HoodStyle.LONG_NOSE_389 -> {
                // Peterbilt 389: sleek tapered bright chrome West-Coast pods + bullet convex mirrors + long-nose hood pods
                for (side in listOf(-1f, 1f)) {
                    b.addBox(side * 1.33f, 2.66f, 1.02f, 0.38f, 0.030f, 0.034f, chrR, chrG, chrB)
                    b.addBox(side * 1.33f, 2.08f, 1.02f, 0.38f, 0.030f, 0.034f, chrR, chrG, chrB)
                    b.addCylinderY(side * 1.52f, 1.86f, 1.02f, 0.020f, 0.020f, 0.84f, 12, chrR, chrG, chrB)
                    b.addTaperedBox(side * 1.47f, 2.14f, 1.06f, 0.24f, 0.08f, 0.20f, 0.07f, 0.52f, r = chrR, g = chrG, b = chrB)
                    b.addBox(side * 1.47f, 2.40f, 1.02f, 0.19f, 0.46f, 0.02f, glassR, glassG, glassB)
                    b.addCylinderZ(side * 1.47f, 1.96f, 1.02f, 1.11f, 0.095f, 18, chrR, chrG, chrB, domedCaps = true)
                    b.addCylinderY(side * 1.08f, 1.46f, 2.38f, 0.018f, 0.018f, 0.42f, 10, chrR, chrG, chrB)
                    b.addCylinderZ(side * 1.08f, 1.90f, 2.35f, 2.42f, 0.105f, 18, chrR, chrG, chrB, domedCaps = true)
                }
            }
            HoodStyle.AERO_SLOPED -> {
                // Freightliner Cascadia: smooth sculpted swept aero door pods + slender black hood mirrors
                for (side in listOf(-1f, 1f)) {
                    b.addTaperedBox(side * 1.29f, 2.24f, 0.96f, 0.30f, 0.09f, 0.28f, 0.07f, 0.07f, r = blkR, g = blkG, b = blkB)
                    b.addTaperedBox(side * 1.45f, 2.04f, 0.98f, 0.16f, 0.14f, 0.13f, 0.12f, 0.54f, r = gunR, g = gunG, b = gunB)
                    b.addBox(side * 1.45f, 2.30f, 0.91f, 0.12f, 0.46f, 0.02f, glassR, glassG, glassB)
                    b.addTaperedBox(side * 1.03f, 1.44f, 2.68f, 0.045f, 0.055f, 0.04f, 0.045f, 0.42f, r = blkR, g = blkG, b = blkB)
                    b.addCylinderZ(side * 1.06f, 1.88f, 2.65f, 2.71f, 0.098f, 16, blkR, blkG, blkB, domedCaps = true)
                }
            }
            HoodStyle.RETRO_LONESTAR -> {
                // International LoneStar: Art-Deco sculpted wide chrome-backed teardrop pods + swept curved braces
                for (side in listOf(-1f, 1f)) {
                    b.addBox(side * 1.30f, 2.58f, 1.01f, 0.34f, 0.038f, 0.048f, chrR, chrG, chrB)
                    b.addBox(side * 1.30f, 2.04f, 1.01f, 0.34f, 0.038f, 0.048f, chrR, chrG, chrB)
                    b.addTaperedBox(side * 1.46f, 2.06f, 1.05f, 0.20f, 0.11f, 0.28f, 0.12f, 0.56f, r = chrR, g = chrG, b = chrB)
                    b.addBox(side * 1.46f, 2.34f, 0.99f, 0.21f, 0.48f, 0.02f, glassR, glassG, glassB)
                    b.addCylinderZ(side * 1.46f, 1.93f, 0.99f, 1.07f, 0.105f, 18, chrR, chrG, chrB, domedCaps = true)
                    b.addCylinderY(side * 1.06f, 1.42f, 2.26f, 0.019f, 0.019f, 0.44f, 10, chrR, chrG, chrB)
                    b.addCylinderZ(side * 1.06f, 1.88f, 2.22f, 2.30f, 0.11f, 18, chrR, chrG, chrB, domedCaps = true)
                }
            }
            HoodStyle.CHISELED_MACKO -> {
                // Mack Anthem: angular chiseled matte-black/chrome-cap door pods + bulldog-mount fender mirrors
                for (side in listOf(-1f, 1f)) {
                    b.addBox(side * 1.30f, 2.32f, 0.96f, 0.32f, 0.065f, 0.08f, blkR, blkG, blkB)
                    b.addBox(side * 1.46f, 2.28f, 0.99f, 0.20f, 0.50f, 0.13f, blkR, blkG, blkB)
                    b.addBox(side * 1.46f, 2.48f, 1.03f, 0.18f, 0.14f, 0.08f, chrR, chrG, chrB) // Chrome top cap
                    b.addBox(side * 1.46f, 2.28f, 0.92f, 0.16f, 0.42f, 0.02f, glassR, glassG, glassB)
                    b.addBox(side * 1.02f, 1.48f, 2.60f, 0.05f, 0.36f, 0.05f, blkR, blkG, blkB)
                    b.addBox(side * 1.06f, 1.68f, 2.62f, 0.19f, 0.14f, 0.10f, chrR, chrG, chrB)
                }
            }
            HoodStyle.AERO_VOLVOX_US -> {
                // Volvo VNL 860: sleek dual-arm aerodynamic painted pods + swept hood mirrors
                for (side in listOf(-1f, 1f)) {
                    b.addBox(side * 1.30f, 2.62f, 0.96f, 0.32f, 0.048f, 0.06f, blkR, blkG, blkB)
                    b.addBox(side * 1.30f, 2.06f, 0.96f, 0.32f, 0.048f, 0.06f, blkR, blkG, blkB)
                    b.addTaperedBox(side * 1.46f, 2.02f, 0.99f, 0.17f, 0.14f, 0.14f, 0.12f, 0.62f, r = blkR, g = blkG, b = blkB)
                    b.addBox(side * 1.46f, 2.34f, 0.92f, 0.13f, 0.54f, 0.02f, glassR, glassG, glassB)
                    b.addCylinderY(side * 1.04f, 1.44f, 2.64f, 0.020f, 0.018f, 0.44f, 10, blkR, blkG, blkB)
                    b.addTaperedBox(side * 1.08f, 1.68f, 2.64f, 0.18f, 0.11f, 0.14f, 0.09f, 0.14f, r = gunR, g = gunG, b = gunB)
                }
            }
            HoodStyle.MUSCLE_WESTERNO -> {
                // Western Star 57X: broad muscular chrome-trimmed West-Coast aero hybrids
                for (side in listOf(-1f, 1f)) {
                    b.addBox(side * 1.31f, 2.66f, 0.99f, 0.36f, 0.042f, 0.046f, chrR, chrG, chrB)
                    b.addBox(side * 1.31f, 2.06f, 0.99f, 0.36f, 0.042f, 0.046f, chrR, chrG, chrB)
                    b.addTaperedBox(side * 1.49f, 2.00f, 1.03f, 0.23f, 0.13f, 0.21f, 0.12f, 0.64f, r = chrR, g = chrG, b = chrB)
                    b.addBox(side * 1.49f, 2.32f, 0.96f, 0.18f, 0.54f, 0.02f, glassR, glassG, glassB)
                    b.addCylinderY(side * 1.05f, 1.44f, 2.48f, 0.022f, 0.022f, 0.44f, 10, chrR, chrG, chrB)
                    b.addBox(side * 1.08f, 1.88f, 2.48f, 0.22f, 0.18f, 0.08f, chrR, chrG, chrB)
                }
            }
            HoodStyle.EURO_COE_SCANYO -> {
                // Scania S770: deep curved dark-grey Euro aero main+spot pods + front curb mirror
                val armZ = 1.96f
                for (side in listOf(-1f, 1f)) {
                    b.addBox(side * 1.33f, 2.74f, armZ, 0.34f, 0.06f, 0.07f, blkR, blkG, blkB)
                    b.addBox(side * 1.31f, 2.12f, armZ, 0.30f, 0.055f, 0.065f, blkR, blkG, blkB)
                    b.addTaperedBox(side * 1.46f, 2.16f, armZ + 0.02f, 0.16f, 0.22f, 0.14f, 0.20f, 0.58f, r = gunR, g = gunG, b = gunB)
                    b.addBox(side * 1.46f, 2.44f, armZ - 0.09f, 0.12f, 0.50f, 0.02f, glassR, glassG, glassB)
                    b.addTaperedBox(side * 1.46f, 1.96f, armZ + 0.02f, 0.15f, 0.18f, 0.13f, 0.16f, 0.20f, r = gunR, g = gunG, b = gunB)
                }
                b.addBox(-0.62f, 3.04f, 2.28f, 0.05f, 0.05f, 0.30f, blkR, blkG, blkB)
                b.addCylinderZ(-0.62f, 2.94f, 2.38f, 2.44f, 0.12f, 16, gunR, gunG, gunB)
            }
            HoodStyle.EURO_COE_FH16 -> {
                // Volvo FH16: slim split-gap dual floating aero housings (distinct open gap between upper & lower pods!)
                val armZ = 1.96f
                for (side in listOf(-1f, 1f)) {
                    b.addBox(side * 1.34f, 2.76f, armZ, 0.36f, 0.045f, 0.055f, blkR, blkG, blkB)
                    b.addBox(side * 1.34f, 2.08f, armZ, 0.36f, 0.045f, 0.055f, blkR, blkG, blkB)
                    b.addCylinderY(side * 1.49f, 2.08f, armZ, 0.018f, 0.018f, 0.68f, 10, blkR, blkG, blkB)
                    b.addBox(side * 1.47f, 2.52f, armZ, 0.14f, 0.42f, 0.16f, blkR, blkG, blkB)
                    b.addBox(side * 1.47f, 2.52f, armZ - 0.085f, 0.11f, 0.36f, 0.02f, glassR, glassG, glassB)
                    b.addBox(side * 1.47f, 2.04f, armZ, 0.13f, 0.18f, 0.15f, gunR, gunG, gunB)
                }
                b.addBox(-0.60f, 3.04f, 2.28f, 0.045f, 0.045f, 0.28f, blkR, blkG, blkB)
                b.addBox(-0.60f, 2.94f, 2.40f, 0.26f, 0.13f, 0.09f, blkR, blkG, blkB)
            }
            HoodStyle.EURO_COE_ACTROS -> {
                // Mercedes-Benz Actros L: ultra-sleek digital MirrorCam blades mounted high on roof edges
                val armZ = 1.98f
                for (side in listOf(-1f, 1f)) {
                    b.addTaperedBox(side * 1.34f, 2.86f, armZ, 0.42f, 0.06f, 0.38f, 0.04f, 0.065f, r = blkR, g = blkG, b = blkB)
                    b.addTaperedBox(side * 1.54f, 2.74f, armZ, 0.08f, 0.15f, 0.06f, 0.12f, 0.19f, r = gunR, g = gunG, b = gunB)
                    b.addCylinderZ(side * 1.54f, 2.82f, armZ - 0.08f, armZ - 0.05f, 0.032f, 12, 0.06f, 0.07f, 0.09f) // Camera lens
                }
                b.addBox(-0.62f, 3.06f, 2.28f, 0.04f, 0.04f, 0.26f, blkR, blkG, blkB)
                b.addBox(-0.62f, 2.97f, 2.40f, 0.22f, 0.10f, 0.08f, gunR, gunG, gunB)
            }
            HoodStyle.EURO_COE_MANO -> {
                // MAN TGX: rounded swept-back Lion aero pods with subtle brushed silver trim band
                val armZ = 1.96f
                for (side in listOf(-1f, 1f)) {
                    b.addBox(side * 1.32f, 2.72f, armZ, 0.32f, 0.055f, 0.065f, blkR, blkG, blkB)
                    b.addBox(side * 1.32f, 2.14f, armZ, 0.32f, 0.050f, 0.060f, blkR, blkG, blkB)
                    b.addBox(side * 1.46f, 2.42f, armZ + 0.02f, 0.18f, 0.48f, 0.07f, blkR, blkG, blkB)
                    b.addBox(side * 1.545f, 2.42f, armZ + 0.02f, 0.022f, 0.042f, 0.08f, chrR, chrG, chrB) // Silver accent strip
                    b.addBox(side * 1.46f, 2.42f, armZ - 0.02f, 0.14f, 0.44f, 0.02f, glassR, glassG, glassB)
                    b.addBox(side * 1.46f, 2.02f, armZ + 0.02f, 0.16f, 0.16f, 0.06f, blkR, blkG, blkB)
                }
                b.addBox(-0.62f, 3.04f, 2.28f, 0.05f, 0.05f, 0.28f, blkR, blkG, blkB)
                b.addBox(-0.62f, 2.94f, 2.40f, 0.26f, 0.13f, 0.09f, blkR, blkG, blkB)
            }
            HoodStyle.EURO_COE_DAFO -> {
                // DAF XG+: sleek sculpted dual-pod forward-mounted digital-ready arms at cabFrontZ = 2.26f
                val armZ = 2.12f
                for (side in listOf(-1f, 1f)) {
                    b.addBox(side * 1.34f, 2.74f, armZ, 0.36f, 0.055f, 0.065f, gunR, gunG, gunB)
                    b.addBox(side * 1.34f, 2.18f, armZ, 0.34f, 0.045f, 0.055f, gunR, gunG, gunB)
                    b.addTaperedBox(side * 1.48f, 2.22f, armZ, 0.15f, 0.18f, 0.13f, 0.16f, 0.50f, r = gunR, g = gunG, b = gunB)
                    b.addBox(side * 1.48f, 2.47f, armZ - 0.085f, 0.11f, 0.44f, 0.02f, glassR, glassG, glassB)
                    b.addTaperedBox(side * 1.48f, 1.98f, armZ, 0.14f, 0.15f, 0.12f, 0.14f, 0.18f, r = blkR, g = blkG, b = blkB)
                }
                b.addBox(-0.62f, 3.04f, 2.44f, 0.05f, 0.05f, 0.30f, gunR, gunG, gunB)
                b.addBox(-0.62f, 2.94f, 2.56f, 0.28f, 0.14f, 0.10f, gunR, gunG, gunB)
            }
            HoodStyle.AERO_T680_46 -> {}
        }
        return b.build()
    }

    /**
     * Articulated trailer landing gear legs + cross-shaft + sand shoes + crank handle
     * translated vertically in GLRenderer from 0 (fully raised) to 1 (resting solidly on asphalt).
     */
    fun buildTrailerLandingGearMesh(): MeshData {
        val b = LowPolyBuilder()
        val steelR = 0.20f; val steelG = 0.22f; val steelB = 0.26f
        val darkR = 0.12f; val darkG = 0.13f; val darkB = 0.16f
        val innerR = 0.34f; val innerG = 0.36f; val innerB = 0.40f
        for (side in listOf(-1f, 1f)) {
            val lx = side * 0.78f
            // Heavy outer square sleeve housing
            b.addBox(lx, 0.70f, -2.10f, 0.165f, 0.56f, 0.165f, steelR, steelG, steelB)
            // Inner chrome-zinc telescopic drop leg reaching sand shoe
            b.addBox(lx, 0.28f, -2.10f, 0.125f, 0.36f, 0.125f, innerR, innerG, innerB)
            // Top mounting wing gusset plate + bolt flange
            b.addBox(lx, 0.94f, -2.10f, 0.26f, 0.12f, 0.28f, steelR * 0.85f, steelG * 0.85f, steelB * 0.85f)
            // Collar seal ring where inner leg slides out
            b.addBox(lx, 0.43f, -2.10f, 0.19f, 0.05f, 0.19f, darkR, darkG, darkB)
            // Pivoted heavy steel sand shoe pad with lip flanges & hinge pin
            b.addBox(lx, 0.055f, -2.10f, 0.32f, 0.07f, 0.32f, darkR, darkG, darkB)
            b.addBox(lx, 0.095f, -2.10f, 0.18f, 0.06f, 0.20f, steelR, steelG, steelB)
            b.addCylinderZ(lx - 0.12f, 0.11f, -2.15f, -2.05f, 0.025f, 6, 0.78f, 0.80f, 0.84f)
            // Forward & rear diagonal K-brace stabilizer struts
            b.addTaperedBox(lx, 0.72f, -1.76f, 0.055f, 0.62f, 0.05f, 0.56f, 0.055f, topDz = -0.10f, r = steelR, g = steelG, b = steelB)
            b.addTaperedBox(lx, 0.62f, -2.42f, 0.055f, 0.52f, 0.05f, 0.48f, 0.055f, topDz = 0.08f, r = steelR, g = steelG, b = steelB)
        }
        // Horizontal drive cross-shaft connecting both legs
        b.addCylinderZ(0f, 0.64f, -2.14f, -2.06f, 0.038f, 8, innerR, innerG, innerB)
        b.addBox(0f, 0.64f, -2.10f, 1.54f, 0.055f, 0.055f, steelR, steelG, steelB)
        // Cross X-bracing rods between legs for structural rigidity
        for (i in 0..5) {
            val t = i / 5f
            val rx = -0.68f + t * 1.36f
            b.addBox(rx, 0.48f + t * 0.34f, -2.10f, 0.26f, 0.038f, 0.038f, darkR, darkG, darkB)
            b.addBox(rx, 0.82f - t * 0.34f, -2.10f, 0.26f, 0.038f, 0.038f, darkR, darkG, darkB)
        }
        // Two-speed bevel gearbox housing on driver side (+X)
        b.addBox(0.92f, 0.84f, -2.10f, 0.14f, 0.26f, 0.22f, steelR * 0.90f, steelG * 0.90f, steelB * 0.90f)
        // Safety-yellow crank shaft arm + knurled black spinner grip
        b.addBox(1.10f, 0.88f, -2.10f, 0.28f, 0.055f, 0.055f, 0.96f, 0.72f, 0.08f)
        b.addBox(1.22f, 0.88f, -1.92f, 0.05f, 0.05f, 0.34f, 0.96f, 0.72f, 0.08f)
        b.addCylinderZ(1.22f, 0.88f, -1.82f, -1.68f, 0.036f, 8, darkR, darkG, darkB)
        return b.build()
    }

    /**
     * Separate red-and-white striped CAPUFE toll plaza barrier arm (pivots around Z at local origin).
     */
    fun buildTollBarrierArmMesh(): MeshData {
        val b = LowPolyBuilder()
        val segCount = 6
        val segLen = 0.70f
        for (i in 0 until segCount) {
            val isRed = i % 2 == 0
            val x = 0.35f + i * segLen
            b.addBox(x, 0f, 0f, segLen, 0.11f, 0.09f, if (isRed) 0.96f else 0.98f, if (isRed) 0.14f else 0.98f, if (isRed) 0.12f else 0.98f)
        }
        b.addBox(0f, 0f, 0f, 0.22f, 0.22f, 0.18f, 0.96f, 0.72f, 0.10f) // Pivot box
        return b.build()
    }

    /**
     * Centered commercial semi-truck wheel mesh (origin at axle center) with visible alloy spokes
     * & lug bolts so spinning forward/reverse and front steering read unmistakably in 3D.
     */
    fun buildTruckWheelMesh(width: Float, radius: Float, darkAlloy: Boolean = false): MeshData {
        if (darkAlloy) {
            return AeroT680MeshBuilder.buildHighPolyDarkWheelMesh(width, radius)
        }
        val b = LowPolyBuilder()
        b.addWheelX(0f, 0f, 0f, width, radius, sides = 36)
        val hx = width * 0.5f
        val ventCount = 10
        for (i in 0 until ventCount) {
            val ang = (i * (2.0 * Math.PI / ventCount)).toFloat()
            val cy = sin(ang) * (radius * 0.44f)
            val cz = cos(ang) * (radius * 0.44f)
            b.addBox(hx + 0.010f, cy, cz, 0.018f, 0.058f, 0.058f, 0.10f, 0.12f, 0.15f)
            b.addBox(-hx - 0.010f, cy, cz, 0.018f, 0.058f, 0.058f, 0.10f, 0.12f, 0.15f)
            val lugY = sin(ang + 0.314f) * (radius * 0.27f)
            val lugZ = cos(ang + 0.314f) * (radius * 0.27f)
            b.addCylinderX(hx - 0.010f, hx + 0.022f, lugY, lugZ, 0.017f, 10, 0.96f, 0.98f, 1.0f)
            b.addCylinderX(-hx - 0.022f, -hx + 0.010f, lugY, lugZ, 0.017f, 10, 0.96f, 0.98f, 1.0f)
        }
        b.addCylinderX(hx - 0.022f, hx + 0.032f, 0f, 0f, 0.082f, 18, 0.84f, 0.87f, 0.92f)
        b.addCylinderX(-hx - 0.032f, -hx + 0.022f, 0f, 0f, 0.082f, 18, 0.84f, 0.87f, 0.92f)
        return b.build()
    }

    /** Matte-black multi-spoke alloy wheel rim matching the Kenvort T680-X #46 reference truck. */
    private fun addDarkAlloyWheelDetails(b: LowPolyBuilder, cx: Float, cy: Float, cz: Float, width: Float, radius: Float) {
        b.addWheelX(cx, cy, cz, width, radius, sides = 22, darkAlloy = true)
        val hx = width * 0.5f
        val spokeCount = 10
        for (i in 0 until spokeCount) {
            val ang = (i * (2.0 * Math.PI / spokeCount)).toFloat()
            val vy = cy + sin(ang) * (radius * 0.44f)
            val vz = cz + cos(ang) * (radius * 0.44f)
            b.addBox(cx + hx + 0.010f, vy, vz, 0.016f, 0.056f, 0.056f, 0.04f, 0.05f, 0.06f)
            b.addBox(cx - hx - 0.010f, vy, vz, 0.016f, 0.056f, 0.056f, 0.04f, 0.05f, 0.06f)
            val lugY = cy + sin(ang + 0.31f) * (radius * 0.28f)
            val lugZ = cz + cos(ang + 0.31f) * (radius * 0.28f)
            b.addBox(cx + hx + 0.018f, lugY, lugZ, 0.020f, 0.028f, 0.028f, 0.62f, 0.65f, 0.70f)
            b.addBox(cx - hx - 0.018f, lugY, lugZ, 0.020f, 0.028f, 0.028f, 0.62f, 0.65f, 0.70f)
        }
    }

    /** Multi-segment curved full-coverage rear fender wrapping smoothly over one rear axle tire. */
    private fun addCurvedRearFender(
        b: LowPolyBuilder,
        cx: Float, cy: Float, cz: Float,
        fenderWidth: Float, arcR: Float,
        r: Float, g: Float, bl: Float,
        wellR: Float, wellG: Float, wellB: Float
    ) {
        b.addBox(cx, cy + 0.36f, cz, fenderWidth - 0.06f, 0.42f, 0.96f, wellR, wellG, wellB)
        b.addTaperedBox(cx, cy + arcR - 0.05f, cz, fenderWidth, 0.62f, fenderWidth - 0.04f, 0.48f, 0.14f, r = r, g = g, b = bl)
        b.addTaperedBox(cx, cy + arcR - 0.20f, cz + 0.40f, fenderWidth, 0.34f, fenderWidth - 0.02f, 0.30f, 0.24f, topDz = -0.14f, r = r * 0.95f, g = g * 0.95f, b = bl * 0.95f)
        b.addTaperedBox(cx, cy + arcR - 0.20f, cz - 0.40f, fenderWidth, 0.34f, fenderWidth - 0.02f, 0.30f, 0.24f, topDz = 0.14f, r = r * 0.95f, g = g * 0.95f, b = bl * 0.95f)
        b.addBox(cx, cy + 0.12f, cz + 0.55f, fenderWidth, 0.56f, 0.08f, r * 0.88f, g * 0.88f, bl * 0.88f)
        b.addBox(cx, cy + 0.12f, cz - 0.55f, fenderWidth, 0.56f, 0.08f, r * 0.88f, g * 0.88f, bl * 0.88f)
    }

    /** Crisp 3D bar-stroke "46" unit decal oriented properly forward-to-back on both +X and -X sides. */
    private fun addNumber46Decal(
        b: LowPolyBuilder, x: Float, y: Float, z: Float,
        scale: Float, side: Float, r: Float, g: Float, bl: Float
    ) {
        val dir = if (side > 0f) -1f else 1f // Advance left-to-right when viewed from outside
        val t = scale * 0.16f
        val d = 0.03f
        // Digit '4' on the left
        val z4 = z - dir * scale * 0.40f
        b.addBox(x, y + scale * 0.22f, z4 - dir * scale * 0.22f, d, scale * 0.56f, t, r, g, bl)
        b.addBox(x, y - scale * 0.02f, z4, d, t, scale * 0.56f, r, g, bl)
        b.addBox(x, y, z4 + dir * scale * 0.20f, d, scale * 0.98f, t, r, g, bl)
        // Digit '6' on the right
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
        // Mexico (left): green | white | red + eagle crest dot
        val zm = z - dir * 0.33f
        b.addBox(x, y, zm - dir * (fw * 0.33f), d, fh, fw * 0.34f, 0.00f, 0.46f, 0.25f)
        b.addBox(x, y, zm, d, fh, fw * 0.34f, 0.96f, 0.96f, 0.96f)
        b.addBox(x + side * 0.006f, y, zm, 0.02f, 0.055f, 0.045f, 0.52f, 0.34f, 0.14f)
        b.addBox(x, y, zm + dir * (fw * 0.33f), d, fh, fw * 0.34f, 0.82f, 0.12f, 0.15f)
        // USA (center): red/white stripes + blue canton top-left
        val zu = z
        for (i in 0..4) {
            val sy = y + fh * 0.40f - i * (fh * 0.20f)
            val isRed = i % 2 == 0
            b.addBox(x, sy, zu, d, fh * 0.21f, fw, if (isRed) 0.78f else 0.96f, if (isRed) 0.12f else 0.96f, if (isRed) 0.16f else 0.96f)
        }
        b.addBox(x + side * 0.006f, y + fh * 0.22f, zu - dir * (fw * 0.26f), 0.022f, fh * 0.54f, fw * 0.46f, 0.10f, 0.20f, 0.54f)
        // Canada (right): red | white | red + maple leaf dot
        val zc = z + dir * 0.33f
        b.addBox(x, y, zc - dir * (fw * 0.36f), d, fh, fw * 0.28f, 0.85f, 0.10f, 0.12f)
        b.addBox(x, y, zc, d, fh, fw * 0.46f, 0.96f, 0.96f, 0.96f)
        b.addBox(x + side * 0.006f, y, zc, 0.02f, 0.075f, 0.065f, 0.85f, 0.10f, 0.12f)
        b.addBox(x, y, zc + dir * (fw * 0.36f), d, fh, fw * 0.28f, 0.85f, 0.10f, 0.12f)
    }

    /**
     * 5 distinct low-poly semi-trailers: Dry Van, Reefer, Tanker, Flatbed, and Heavy Lowboy Excavator!
     */
    fun buildTrailer(
        type: TrailerType,
        livery: TruckPaintLivery,
        includeWheels: Boolean = true
    ): MeshData {
        val b = LowPolyBuilder()
        val aR = livery.rgbAccent[0]; val aG = livery.rgbAccent[1]; val aB = livery.rgbAccent[2]
        val chR = 0.14f; val chG = 0.15f; val chB = 0.18f
        val stR = 0.24f; val stG = 0.27f; val stB = 0.32f
        val aluR = 0.86f; val aluG = 0.89f; val aluB = 0.93f
        val chrR = 0.90f; val chrG = 0.92f; val chrB = 0.96f
        val deckY = if (type == TrailerType.LOWBOY) 0.78f else 1.18f

        // Twin longitudinal I-beam main frame rails + flange lips + dense crossmembers
        for (side in listOf(-1f, 1f)) {
            val rx = side * 0.68f
            val rH = if (type == TrailerType.LOWBOY) 0.18f else 0.24f
            b.addBox(rx, deckY - 0.04f, -5.65f, 0.11f, rH, 11.15f, chR, chG, chB)
            b.addBox(rx, deckY - 0.04f - rH * 0.48f, -5.65f, 0.20f, 0.035f, 11.15f, stR, stG, stB)
            b.addBox(rx, deckY - 0.04f + rH * 0.48f, -5.65f, 0.20f, 0.035f, 11.15f, stR, stG, stB)
        }
        val crossZs = floatArrayOf(-0.85f, -1.75f, -2.65f, -3.55f, -4.45f, -5.35f, -6.25f, -7.15f, -8.05f, -8.95f, -9.85f, -10.75f)
        for (cz in crossZs) {
            b.addBox(0f, deckY - 0.06f, cz, 2.34f, 0.08f, 0.11f, stR, stG, stB)
        }
        // Sliding tandem subframe rails + locking pin holes + trailing arms
        for (side in listOf(-1f, 1f)) {
            b.addBox(side * 0.56f, 0.86f, -9.72f, 0.12f, 0.20f, 2.95f, chR, chG, chB)
            b.addBox(side * 0.92f, 0.92f, -9.72f, 0.08f, 0.10f, 2.85f, stR, stG, stB)
        }
        // Tandem air-ride suspension bogie: high-poly axles, drums, brake chambers, air springs & shocks
        for (az in floatArrayOf(-9.1f, -10.35f)) {
            b.addBox(0f, 0.52f, az, 1.96f, 0.11f, 0.11f, chR, chG, chB)
            for (side in listOf(-1f, 1f)) {
                b.addCylinderZ(side * 0.88f, 0.52f, az - 0.07f, az + 0.07f, 0.11f, 18, stR, stG, stB) // Hub bracket
                b.addCylinderZ(side * 0.72f, 0.58f, az + 0.06f, az + 0.24f, 0.09f, 18, 0.18f, 0.20f, 0.24f, domedCaps = true) // Brake chamber
                b.addBox(side * 0.62f, 0.52f, az + 0.22f, 0.10f, 0.08f, 0.48f, chR, chG, chB) // Trailing arm
                b.addCylinderY(side * 0.62f, 0.58f, az, 0.15f, 0.15f, 0.28f, 28, 0.07f, 0.08f, 0.10f) // Air bellows
                b.addCylinderY(side * 0.48f, 0.58f, az + 0.20f, 0.032f, 0.032f, 0.36f, 16, chrR, chrG, chrB) // Shock absorber
                if (type != TrailerType.LOWBOY) {
                    HighPolyGeom.addSmoothArchFender(
                        b, side * 1.08f, 0.52f, az, 0.48f, 0.59f,
                        stR * 0.92f, stG * 0.92f, stB * 0.92f, 0.09f, 0.10f, 0.12f, segs = 20,
                        startAng = 0.25f, endAng = Math.PI.toFloat() - 0.25f
                    )
                }
            }
        }
        // Underbody air reservoir tanks, steel battery/tool cabinet & spare tire carrier
        b.addCylinderZ(-0.46f, 0.82f, -8.35f, -7.45f, 0.13f, 28, 0.68f, 0.72f, 0.76f, domedCaps = true)
        b.addCylinderZ(0.46f, 0.82f, -8.35f, -7.45f, 0.12f, 28, 0.68f, 0.72f, 0.76f, domedCaps = true)
        b.addBox(0.86f, 0.84f, -4.35f, 0.58f, 0.44f, 0.92f, aluR * 0.92f, aluG * 0.92f, aluB * 0.92f)
        b.addBox(1.16f, 0.84f, -4.35f, 0.03f, 0.12f, 0.20f, chrR, chrG, chrB) // Toolbox latch
        b.addCylinderY(-0.56f, deckY - 0.36f, -5.55f, 0.46f, 0.46f, 0.25f, 32, 0.09f, 0.10f, 0.12f)
        b.addBox(-0.56f, deckY - 0.22f, -5.55f, 0.98f, 0.05f, 0.14f, stR, stG, stB) // Carrier strap
        // Fixed landing gear mounting wing brackets (articulated legs render in buildTrailerLandingGearMesh)
        b.addBox(-0.78f, deckY - 0.15f, -2.10f, 0.28f, 0.22f, 0.30f, stR, stG, stB)
        b.addBox(0.78f, deckY - 0.15f, -2.10f, 0.28f, 0.22f, 0.30f, stR, stG, stB)
        // Front fifth-wheel upper coupler apron, kingpin & color-coded gladhand sockets
        b.addBox(0f, deckY - 0.12f, -0.02f, 1.56f, 0.07f, 1.04f, chR, chG, chB)
        b.addCylinderY(0f, deckY - 0.26f, 0.0f, 0.055f, 0.055f, 0.16f, 18, chrR, chrG, chrB)
        b.addCylinderZ(-0.24f, deckY + 0.20f, 0.07f, 0.16f, 0.052f, 14, 0.94f, 0.15f, 0.14f) // Emergency Red
        b.addCylinderZ(0.24f, deckY + 0.20f, 0.07f, 0.16f, 0.052f, 14, 0.14f, 0.48f, 0.95f) // Service Blue
        b.addCylinderZ(0f, deckY + 0.20f, 0.07f, 0.16f, 0.048f, 14, 0.16f, 0.84f, 0.34f) // 7-way Green
        // DOT Mansfeld rear underride guard with twin vertical struts & alternating reflective chevrons
        b.addBox(-0.62f, 0.94f, -11.24f, 0.12f, 0.46f, 0.12f, stR, stG, stB)
        b.addBox(0.62f, 0.94f, -11.24f, 0.12f, 0.46f, 0.12f, stR, stG, stB)
        HighPolyGeom.addRoundedBarX(b, 0f, 0.72f, -11.30f, 2.38f, 0.075f, 0.088f, aluR * 0.92f, aluG * 0.92f, aluB * 0.92f, rings = 16)
        for (i in 0 until 8) {
            val sx = -0.98f + i * 0.28f
            val isRed = i % 2 == 0
            b.addBox(sx, 0.72f, -11.38f, 0.24f, 0.10f, 0.02f, if (isRed) 0.95f else 0.98f, if (isRed) 0.14f else 0.98f, if (isRed) 0.14f else 0.98f)
        }
        // Heavy molded rubber dock bumpers + license plate bracket + mudflaps
        b.addBox(-1.04f, 1.18f, -11.34f, 0.26f, 0.24f, 0.12f, 0.08f, 0.09f, 0.11f)
        b.addBox(1.04f, 1.18f, -11.34f, 0.26f, 0.24f, 0.12f, 0.08f, 0.09f, 0.11f)
        b.addBox(0f, 0.98f, -11.31f, 0.38f, 0.19f, 0.03f, 0.92f, 0.94f, 0.96f)
        for (side in listOf(-1f, 1f)) {
            b.addBox(side * 1.04f, 0.84f, -11.00f, 0.58f, 0.06f, 0.07f, chrR, chrG, chrB)
            b.addBox(side * 1.04f, 0.55f, -11.00f, 0.54f, 0.54f, 0.05f, 0.09f, 0.10f, 0.12f)
            b.addBox(side * 1.04f, 0.36f, -11.03f, 0.48f, 0.06f, 0.02f, 0.88f, 0.90f, 0.94f) // Mudflap stripe
        }
        // Side DOT red/white conspicuity tape strips
        if (type != TrailerType.LOWBOY) {
            for (i in 0 until 14) {
                val sz = -0.65f - i * 0.77f
                val isRed = i % 2 == 0
                val tr = if (isRed) 0.95f else 0.98f
                val tg = if (isRed) 0.14f else 0.98f
                val tb = if (isRed) 0.14f else 0.98f
                b.addBox(-1.255f, deckY + 0.11f, sz, 0.025f, 0.075f, 0.38f, tr, tg, tb)
                b.addBox(1.255f, deckY + 0.11f, sz, 0.025f, 0.075f, 0.38f, tr, tg, tb)
            }
        }

        when (type) {
            TrailerType.DRY_VAN -> {
                // High-poly sculpted aerodynamic Dry Van with smooth lofted rounded-corner body & curved nose fairing
                val dvZSteps = 18
                val dvUSteps = 28
                val dvGrid = Array(dvZSteps + 1) { zi ->
                    val t = zi.toFloat() / dvZSteps
                    val z = -11.28f + 11.34f * t
                    // Gently taper front nose corners inward for smooth non-boxy aero look
                    val noseCurve = if (t > 0.92f) 1f - ((t - 0.92f) / 0.08f).pow(2f) * 0.06f else 1f
                    val hw = 1.255f * noseCurve
                    val botY = 1.28f
                    val midY = 2.58f
                    val halfH = 1.32f
                    Array(dvUSteps + 1) { ui ->
                        val a = (ui.toFloat() / dvUSteps) * (2f * PI.toFloat())
                        val ca = cos(a); val sa = sin(a)
                        val x = (if (ca >= 0f) 1f else -1f) * abs(ca).pow(0.18f) * hw
                        val dome = if (sa > 0f) 0.16f * (1f - (x / hw) * (x / hw)) * sa else 0f
                        val y = midY + (if (sa >= 0f) 1f else -1f) * abs(sa).pow(0.18f) * halfH + dome
                        HighPolyGeom.V3(x, y.coerceAtLeast(botY), z)
                    }
                }
                HighPolyGeom.emitLoftedGrid(b, dvGrid, closedU = true, 0.95f, 0.96f, 0.98f, flip = false)
                // Smooth rounded domed front bulkhead cap & recessed rear double-door frame
                val noseCap = Array(7) { rIdx ->
                    val tr = rIdx / 6f
                    val z = 0.06f + sin(tr * PI.toFloat() * 0.5f) * 0.18f
                    val sc = cos(tr * PI.toFloat() * 0.5f).coerceAtLeast(0.02f)
                    Array(dvUSteps + 1) { ui ->
                        val a = (ui.toFloat() / dvUSteps) * (2f * PI.toFloat())
                        val ca = cos(a); val sa = sin(a)
                        val x = (if (ca >= 0f) 1f else -1f) * abs(ca).pow(0.20f) * 1.18f * sc
                        val y = 2.58f + (if (sa >= 0f) 1f else -1f) * abs(sa).pow(0.20f) * 1.30f * sc
                        HighPolyGeom.V3(x, y, z)
                    }
                }
                HighPolyGeom.emitLoftedGrid(b, noseCap, closedU = true, aluR, aluG, aluB, flip = false)
                for (side in listOf(-1f, 1f)) {
                    HighPolyGeom.addRoundedBarZ(b, side * 1.255f, 1.33f, -5.6f, 11.30f, 0.042f, 0.088f, aluR * 0.90f, aluG * 0.90f, aluB * 0.90f, rings = 28)
                    HighPolyGeom.addRoundedBarZ(b, side * 1.225f, 3.84f, -5.6f, 11.24f, 0.056f, 0.072f, aluR * 0.88f, aluG * 0.88f, aluB * 0.88f, rings = 28)
                }
                for (i in 0 until 26) {
                    val rz = -0.35f - i * 0.43f
                    b.addBox(0f, 2.56f, rz, 2.52f, 2.34f, 0.032f, 0.86f, 0.88f, 0.91f)
                    if (i == 0 || i == 13 || i == 25) {
                        for (side in listOf(-1f, 1f)) {
                            b.addCylinderZ(side * 1.268f, 1.36f, rz - 0.06f, rz + 0.06f, 0.044f, 16, 1.0f, 0.64f, 0.08f)
                            b.addCylinderZ(side * 1.246f, 3.81f, rz - 0.05f, rz + 0.05f, 0.040f, 16, 1.0f, 0.62f, 0.08f)
                        }
                    }
                }
                HighPolyGeom.addRoundedVerticalCorner(b, -1.11f, -0.02f, 1.28f, 3.86f, 0.16f, Math.PI.toFloat() * 0.5f, Math.PI.toFloat(), chrR, chrG, chrB, segs = 28)
                HighPolyGeom.addRoundedVerticalCorner(b, 1.11f, -0.02f, 1.28f, 3.86f, 0.16f, 0f, Math.PI.toFloat() * 0.5f, chrR, chrG, chrB, segs = 28)
                // Aerodynamic curved side skirts
                for (side in listOf(-1f, 1f)) {
                    b.addTaperedBox(side * 1.19f, 0.78f, -5.55f, 0.07f, 5.45f, 0.07f, 5.95f, 0.50f, r = 0.20f, g = 0.22f, b = 0.27f)
                    HighPolyGeom.addRoundedBarZ(b, side * 1.20f, 0.58f, -5.55f, 5.45f, 0.045f, 0.06f, 0.10f, 0.11f, 0.14f, rings = 22)
                }
                b.addBox(0f, 2.22f, -5.6f, 2.535f, 0.34f, 11.12f, aR, aG, aB)
                b.addBox(0f, 2.42f, -5.6f, 2.54f, 0.06f, 11.12f, 0.96f, 0.97f, 0.99f)
                b.addBox(0.82f, 1.72f, 0.18f, 0.22f, 0.26f, 0.05f, stR, stG, stB)
                b.addBox(0f, 2.54f, -11.29f, 2.34f, 2.42f, 0.06f, 0.84f, 0.86f, 0.89f)
                b.addBox(0f, 2.54f, -11.32f, 0.05f, 2.40f, 0.04f, chR, chG, chB)
                for (lx in floatArrayOf(-0.68f, -0.22f, 0.22f, 0.68f)) {
                    b.addCylinderY(lx, 1.40f, -11.35f, 0.024f, 0.024f, 2.26f, 18, chrR, chrG, chrB)
                    b.addBox(lx, 1.98f, -11.38f, 0.12f, 0.065f, 0.045f, 0.66f, 0.70f, 0.76f)
                }
                for (hy in floatArrayOf(1.62f, 2.24f, 2.86f, 3.48f)) {
                    b.addBox(-1.16f, hy, -11.33f, 0.13f, 0.085f, 0.045f, chrR, chrG, chrB)
                    b.addBox(1.16f, hy, -11.33f, 0.13f, 0.085f, 0.045f, chrR, chrG, chrB)
                }
                for (side in listOf(-1f, 1f)) {
                    b.addCylinderZ(side * 0.92f, 1.32f, -11.33f, -11.29f, 0.095f, 24, chR, chG, chB)
                    b.addCylinderZ(side * 0.92f, 1.32f, -11.355f, -11.32f, 0.072f, 24, 0.74f, 0.10f, 0.10f)
                }
                for (ix in floatArrayOf(-0.18f, 0f, 0.18f)) {
                    b.addCylinderZ(ix, 3.78f, -11.315f, -11.285f, 0.036f, 18, 0.76f, 0.12f, 0.10f)
                }
            }
            TrailerType.REEFER -> {
                // High-poly sculpted insulated fiberglass Reefer with rounded superellipse shell & curved Thermo-King shroud
                val rfZSteps = 18
                val rfUSteps = 28
                val rfGrid = Array(rfZSteps + 1) { zi ->
                    val t = zi.toFloat() / rfZSteps
                    val z = -11.28f + 10.90f * t
                    val hw = 1.255f
                    val midY = 2.60f
                    val halfH = 1.34f
                    Array(rfUSteps + 1) { ui ->
                        val a = (ui.toFloat() / rfUSteps) * (2f * PI.toFloat())
                        val ca = cos(a); val sa = sin(a)
                        val x = (if (ca >= 0f) 1f else -1f) * abs(ca).pow(0.22f) * hw
                        val dome = if (sa > 0f) 0.18f * (1f - (x / hw) * (x / hw)) * sa else 0f
                        val y = midY + (if (sa >= 0f) 1f else -1f) * abs(sa).pow(0.22f) * halfH + dome
                        HighPolyGeom.V3(x, y.coerceAtLeast(1.28f), z)
                    }
                }
                HighPolyGeom.emitLoftedGrid(b, rfGrid, closedU = true, 0.97f, 0.98f, 1.0f, flip = false)
                for (side in listOf(-1f, 1f)) {
                    HighPolyGeom.addRoundedBarZ(b, side * 1.255f, 1.33f, -5.84f, 10.88f, 0.042f, 0.088f, chrR, chrG, chrB, rings = 28)
                    HighPolyGeom.addRoundedBarZ(b, side * 1.225f, 3.86f, -5.84f, 10.82f, 0.056f, 0.072f, chrR, chrG, chrB, rings = 28)
                    b.addTaperedBox(side * 1.19f, 0.78f, -5.80f, 0.07f, 5.20f, 0.07f, 5.65f, 0.48f, r = 0.92f, g = 0.94f, b = 0.98f)
                }
                HighPolyGeom.addRoundedVerticalCorner(b, -1.11f, -0.44f, 1.28f, 3.90f, 0.16f, Math.PI.toFloat() * 0.5f, Math.PI.toFloat(), chrR, chrG, chrB, segs = 28)
                HighPolyGeom.addRoundedVerticalCorner(b, 1.11f, -0.44f, 1.28f, 3.90f, 0.16f, 0f, Math.PI.toFloat() * 0.5f, chrR, chrG, chrB, segs = 28)
                // Smooth rounded aerodynamic Thermo-King cooling pod
                val tkGrid = Array(10) { ri ->
                    val t = ri / 9f
                    val z = -0.38f + sin(t * PI.toFloat() * 0.5f) * 0.62f
                    val sc = cos(t * PI.toFloat() * 0.5f).coerceAtLeast(0.18f)
                    Array(20) { ui ->
                        val a = (ui.toFloat() / 20f) * (2f * PI.toFloat())
                        val ca = cos(a); val sa = sin(a)
                        val x = (if (ca >= 0f) 1f else -1f) * abs(ca).pow(0.32f) * 0.88f * (0.72f + 0.28f * sc)
                        val y = 2.94f + (if (sa >= 0f) 1f else -1f) * abs(sa).pow(0.32f) * 0.82f * (0.72f + 0.28f * sc)
                        HighPolyGeom.V3(x, y, z)
                    }
                }
                HighPolyGeom.emitLoftedGrid(b, tkGrid, closedU = true, 0.91f, 0.93f, 0.97f, flip = false)
                b.addBox(0f, 3.06f, 0.20f, 1.28f, 0.56f, 0.06f, 0.14f, 0.17f, 0.22f)
                for (vy in floatArrayOf(2.86f, 3.00f, 3.14f, 3.28f)) {
                    HighPolyGeom.addRoundedBarX(b, 0f, vy, 0.24f, 1.20f, 0.022f, 0.020f, 0.62f, 0.66f, 0.72f, rings = 14)
                }
                b.addCylinderZ(0f, 2.48f, 0.19f, 0.26f, 0.23f, 32, 0.12f, 0.14f, 0.18f)
                b.addCylinderY(0.78f, 3.38f, -0.02f, 0.032f, 0.032f, 0.74f, 22, 0.66f, 0.70f, 0.75f)
                b.addCylinderZ(-0.68f, 2.48f, 0.19f, 0.23f, 0.07f, 18, 0.10f, 0.96f, 0.42f)
                b.addCylinderZ(0f, 0.88f, -3.05f, -1.80f, 0.27f, 32, aluR, aluG, aluB, domedCaps = true)
                b.addCylinderY(0.24f, 1.12f, -2.42f, 0.045f, 0.045f, 0.08f, 18, chrR, chrG, chrB)
                b.addBox(0f, 2.42f, -5.84f, 2.535f, 0.30f, 10.72f, 0.10f, 0.64f, 0.94f)
                b.addBox(0f, 2.16f, -5.84f, 2.53f, 0.08f, 10.72f, 0.06f, 0.38f, 0.72f)
                b.addBox(0f, 2.54f, -11.30f, 2.34f, 2.42f, 0.06f, 0.92f, 0.94f, 0.97f)
                for (lx in floatArrayOf(-0.68f, -0.22f, 0.22f, 0.68f)) {
                    b.addCylinderY(lx, 1.40f, -11.35f, 0.024f, 0.024f, 2.28f, 18, chrR, chrG, chrB)
                    b.addBox(lx, 2.00f, -11.38f, 0.12f, 0.06f, 0.04f, 0.72f, 0.76f, 0.80f)
                }
                for (side in listOf(-1f, 1f)) {
                    b.addCylinderZ(side * 0.92f, 1.32f, -11.33f, -11.29f, 0.095f, 24, chR, chG, chB)
                    b.addCylinderZ(side * 0.92f, 1.32f, -11.355f, -11.32f, 0.072f, 24, 0.74f, 0.10f, 0.10f)
                }
                for (ix in floatArrayOf(-0.18f, 0f, 0.18f)) {
                    b.addCylinderZ(ix, 3.80f, -11.315f, -11.285f, 0.036f, 18, 0.76f, 0.12f, 0.10f)
                }
            }
            TrailerType.TANKER -> {
                // Ultra-smooth 64-segment mirror stainless tanker with ellipsoidal domed bulkheads & rounded bolster rings
                b.addCylinderZ(0f, 2.42f, -10.95f, -0.35f, 1.135f, 64, 0.89f, 0.92f, 0.96f, domedCaps = true)
                for (bz in listOf(-1.60f, -3.60f, -5.60f, -7.60f, -9.60f)) {
                    b.addCylinderZ(0f, 2.42f, bz - 0.11f, bz + 0.11f, 1.182f, 64, 0.82f, 0.86f, 0.92f)
                }
                HighPolyGeom.addRoundedBarZ(b, 0f, 1.56f, -5.60f, 10.6f, 1.12f, 0.13f, aR, aG, aB, rings = 24)
                HighPolyGeom.addRoundedBarZ(b, -1.14f, 1.40f, -5.60f, 10.6f, 0.036f, 0.036f, chrR, chrG, chrB, rings = 28)
                HighPolyGeom.addRoundedBarZ(b, 1.14f, 1.40f, -5.60f, 10.6f, 0.036f, 0.036f, chrR, chrG, chrB, rings = 28)
                HighPolyGeom.addRoundedBarZ(b, 0.84f, 1.12f, -5.50f, 1.24f, 0.29f, 0.27f, aluR, aluG, aluB, rings = 20)
                b.addCylinderZ(1.12f, 1.08f, -5.95f, -5.75f, 0.09f, 28, chrR, chrG, chrB)
                b.addCylinderZ(1.12f, 1.08f, -5.35f, -5.15f, 0.09f, 28, chrR, chrG, chrB)
                b.addCylinderZ(-1.08f, 1.18f, -8.4f, -2.5f, 0.10f, 28, aluR * 0.9f, aluG * 0.9f, aluB * 0.9f, domedCaps = true)
                b.addBox(0f, 3.59f, -5.60f, 0.76f, 0.07f, 9.6f, 0.36f, 0.40f, 0.44f)
                for (side in listOf(-1f, 1f)) {
                    HighPolyGeom.addRoundedBarZ(b, side * 0.38f, 3.74f, -5.60f, 9.5f, 0.022f, 0.022f, chrR, chrG, chrB, rings = 24)
                    for (pz in floatArrayOf(-1.2f, -3.4f, -5.6f, -7.8f, -10.0f)) {
                        b.addCylinderY(side * 0.38f, 3.57f, pz, 0.018f, 0.018f, 0.18f, 18, chrR, chrG, chrB)
                    }
                }
                for (hatchZ in listOf(-2.0f, -4.4f, -6.8f, -9.2f)) {
                    b.addCylinderY(0f, 3.56f, hatchZ, 0.28f, 0.26f, 0.18f, 36, 0.84f, 0.88f, 0.94f)
                    b.addCylinderY(0f, 3.72f, hatchZ, 0.10f, 0.10f, 0.06f, 24, 0.96f, 0.68f, 0.10f)
                }
                HighPolyGeom.addRoundedBarX(b, 0f, 3.58f, -10.95f, 1.32f, 0.065f, 0.08f, chrR, chrG, chrB, rings = 16)
                b.addCylinderY(-0.24f, 1.05f, -11.24f, 0.026f, 0.026f, 2.50f, 20, chrR, chrG, chrB)
                b.addCylinderY(0.24f, 1.05f, -11.24f, 0.026f, 0.026f, 2.50f, 20, chrR, chrG, chrB)
                for (ry in floatArrayOf(1.25f, 1.65f, 2.05f, 2.45f, 2.85f, 3.25f)) {
                    HighPolyGeom.addRoundedBarX(b, 0f, ry, -11.24f, 0.48f, 0.021f, 0.021f, chrR, chrG, chrB, rings = 14)
                }
                b.addBox(0f, 1.48f, -11.22f, 0.38f, 0.38f, 0.04f, 0.96f, 0.34f, 0.08f)
                b.addBox(-1.20f, 2.06f, -5.60f, 0.04f, 0.38f, 0.38f, 0.96f, 0.34f, 0.08f)
                b.addBox(1.20f, 2.06f, -5.60f, 0.04f, 0.38f, 0.38f, 0.96f, 0.34f, 0.08f)
                for (side in listOf(-1f, 1f)) {
                    b.addCylinderZ(side * 0.92f, 1.24f, -11.26f, -11.22f, 0.095f, 24, chR, chG, chB)
                    b.addCylinderZ(side * 0.92f, 1.24f, -11.28f, -11.25f, 0.072f, 24, 0.74f, 0.10f, 0.10f)
                }
            }
            TrailerType.FLATBED -> {
                // High-poly sculpted Flatbed with rounded perimeter rails, 48-seg steel pipes, arched headache rack & curved machinery
                HighPolyGeom.addRoundedBarZ(b, 0f, 1.32f, -5.60f, 11.44f, 1.26f, 0.105f, aluR * 0.92f, aluG * 0.92f, aluB * 0.92f, rings = 20)
                for (side in listOf(-1f, 1f)) {
                    HighPolyGeom.addRoundedBarZ(b, side * 1.265f, 1.32f, -5.60f, 11.44f, 0.040f, 0.102f, aluR, aluG, aluB, rings = 28)
                }
                for (px in floatArrayOf(-1.0f, -0.5f, 0f, 0.5f, 1.0f)) {
                    b.addBox(px, 1.43f, -5.60f, 0.42f, 0.04f, 11.24f, 0.46f, 0.33f, 0.20f)
                }
                for (pz in floatArrayOf(-1.0f, -2.5f, -4.0f, -5.5f, -7.0f, -8.5f, -10.0f)) {
                    HighPolyGeom.addRoundedBarZ(b, -1.265f, 1.32f, pz, 0.16f, 0.035f, 0.082f, stR, stG, stB, rings = 10)
                    HighPolyGeom.addRoundedBarZ(b, 1.265f, 1.32f, pz, 0.16f, 0.035f, 0.082f, stR, stG, stB, rings = 10)
                }
                b.addTaperedBox(0f, 1.42f, -0.26f, 2.44f, 0.16f, 2.28f, 0.14f, 1.54f, r = aluR * 0.85f, g = aluG * 0.85f, b = aluB * 0.85f)
                b.addCylinderY(-1.08f, 1.40f, -0.26f, 0.07f, 0.07f, 1.66f, 24, chrR, chrG, chrB)
                b.addCylinderY(1.08f, 1.40f, -0.26f, 0.07f, 0.07f, 1.66f, 24, chrR, chrG, chrB)
                HighPolyGeom.addRoundedBarX(b, 0f, 3.00f, -0.26f, 2.26f, 0.068f, 0.068f, chrR, chrG, chrB, rings = 24)
                b.addCylinderZ(-0.62f, 3.00f, -0.32f, -0.20f, 0.052f, 18, 1.0f, 0.68f, 0.08f)
                b.addCylinderZ(0.62f, 3.00f, -0.32f, -0.20f, 0.052f, 18, 1.0f, 0.68f, 0.08f)
                for (dz in floatArrayOf(-2.2f, -4.2f, -6.2f)) {
                    HighPolyGeom.addRoundedBarX(b, 0f, 1.48f, dz, 2.34f, 0.05f, 0.082f, 0.56f, 0.40f, 0.24f, rings = 12)
                }
                b.addCylinderZ(-0.62f, 1.92f, -6.75f, -1.65f, 0.38f, 48, 0.52f, 0.56f, 0.62f, domedCaps = false)
                b.addCylinderZ(0.62f, 1.92f, -6.75f, -1.65f, 0.38f, 48, 0.52f, 0.56f, 0.62f, domedCaps = false)
                b.addCylinderZ(0f, 2.56f, -6.65f, -1.75f, 0.36f, 48, 0.48f, 0.52f, 0.58f, domedCaps = false)
                for (sz in listOf(-2.4f, -4.2f, -6.0f)) {
                    b.addBox(0f, 2.18f, sz, 2.48f, 1.42f, 0.09f, 0.96f, 0.46f, 0.06f)
                    b.addCylinderZ(-1.28f, 1.24f, sz - 0.09f, sz + 0.09f, 0.06f, 14, chR, chG, chB)
                    b.addCylinderZ(1.28f, 1.24f, sz - 0.09f, sz + 0.09f, 0.06f, 14, chR, chG, chB)
                }
                HighPolyGeom.addRoundedBarZ(b, 0f, 1.88f, -9.15f, 2.60f, 0.98f, 0.44f, 0.96f, 0.70f, 0.08f, rings = 18)
                b.addTaperedBox(0f, 2.32f, -8.95f, 1.36f, 1.40f, 1.18f, 1.10f, 0.80f, r = 0.18f, g = 0.22f, b = 0.28f)
                HighPolyGeom.addRoundedBarX(b, 0f, 3.12f, -8.95f, 1.24f, 0.045f, 0.56f, 0.96f, 0.70f, 0.08f, rings = 16)
                for (side in listOf(-1f, 1f)) {
                    b.addCylinderZ(side * 0.92f, 1.22f, -11.31f, -11.27f, 0.095f, 24, chR, chG, chB)
                    b.addCylinderZ(side * 0.92f, 1.22f, -11.33f, -11.30f, 0.072f, 24, 0.74f, 0.10f, 0.10f)
                }
            }
            TrailerType.LOWBOY -> {
                // High-poly hydraulic Lowboy with smooth rounded gooseneck, 36-seg cylinders & sculpted excavator body
                HighPolyGeom.addRoundedBarX(b, 0f, 1.42f, -1.00f, 2.44f, 0.13f, 1.12f, stR, stG, stB, rings = 18)
                b.addTaperedBox(0f, 0.94f, -2.05f, 2.42f, 0.88f, 2.20f, 0.50f, 0.44f, r = stR, g = stG, b = stB)
                HighPolyGeom.addRoundedBarZ(b, 0f, 0.94f, -6.20f, 8.20f, 1.33f, 0.115f, chR, chG, chB, rings = 18)
                HighPolyGeom.addRoundedBarX(b, 0f, 1.12f, -10.42f, 2.54f, 0.19f, 0.92f, chR, chG, chB, rings = 18)
                for (side in listOf(-1f, 1f)) {
                    b.addCylinderZ(side * 0.64f, 1.22f, -2.05f, -1.15f, 0.068f, 36, chrR, chrG, chrB)
                    HighPolyGeom.addRoundedBarZ(b, side * 1.34f, 0.96f, -6.20f, 8.10f, 0.042f, 0.095f, 0.96f, 0.72f, 0.08f, rings = 20)
                    HighPolyGeom.addRoundedBarZ(b, side * 0.88f, 1.26f, -5.80f, 3.85f, 0.29f, 0.23f, 0.13f, 0.14f, 0.16f, rings = 18)
                    b.addCylinderZ(side * 0.88f, 1.26f, -7.75f, -7.45f, 0.23f, 36, stR, stG, stB)
                    b.addCylinderZ(side * 0.88f, 1.26f, -4.15f, -3.85f, 0.23f, 36, stR, stG, stB)
                }
                b.addCylinderY(0f, 1.44f, -5.80f, 0.88f, 0.88f, 0.18f, 40, stR, stG, stB)
                HighPolyGeom.addRoundedBarZ(b, 0f, 2.06f, -6.20f, 2.95f, 1.06f, 0.54f, 0.96f, 0.72f, 0.08f, rings = 20)
                HighPolyGeom.addRoundedBarX(b, 0f, 1.88f, -7.58f, 2.12f, 0.28f, 0.36f, 0.16f, 0.18f, 0.22f, rings = 20)
                b.addTaperedBox(0.46f, 2.58f, -5.60f, 1.06f, 1.38f, 0.94f, 1.12f, 1.08f, r = 0.15f, g = 0.20f, b = 0.26f)
                HighPolyGeom.addRoundedBarX(b, 0.46f, 3.68f, -5.60f, 1.02f, 0.055f, 0.58f, 0.96f, 0.72f, 0.08f, rings = 16)
                b.addTaperedBox(-0.32f, 2.26f, -4.30f, 0.36f, 2.85f, 0.30f, 2.25f, 1.38f, topDz = 0.95f, r = 0.96f, g = 0.72f, b = 0.08f)
                b.addCylinderY(-0.32f, 2.18f, -3.95f, 0.055f, 0.055f, 1.05f, 24, chrR, chrG, chrB)
                b.addTaperedBox(-0.32f, 2.02f, -2.50f, 0.32f, 0.95f, 0.28f, 0.65f, 1.48f, topDz = -0.35f, r = 0.96f, g = 0.72f, b = 0.08f)
                b.addTaperedBox(-0.32f, 1.18f, -2.75f, 0.92f, 0.90f, 0.84f, 0.70f, 0.74f, r = 0.20f, g = 0.22f, b = 0.25f)
                b.addBox(0f, 1.24f, -11.33f, 1.72f, 0.25f, 0.05f, 0.98f, 0.82f, 0.08f)
                b.addBox(-1.28f, 1.38f, -10.82f, 0.28f, 0.24f, 0.04f, 0.96f, 0.16f, 0.12f)
                b.addBox(1.28f, 1.38f, -10.82f, 0.28f, 0.24f, 0.04f, 0.96f, 0.16f, 0.12f)
                for (side in listOf(-1f, 1f)) {
                    b.addCylinderZ(side * 0.92f, 1.06f, -11.31f, -11.27f, 0.095f, 24, chR, chG, chB)
                    b.addCylinderZ(side * 0.92f, 1.06f, -11.33f, -11.30f, 0.072f, 18, 0.74f, 0.10f, 0.10f)
                }
            }
            TrailerType.FLATBED_MACHINERY -> {
                // High-poly machinery hauler with 32-seg loader tires, smooth cylinders & curved beacons
                b.addBox(0f, 1.30f, -5.60f, 2.58f, 0.22f, 11.42f, 0.25f, 0.22f, 0.20f)
                for (px in floatArrayOf(-1.0f, -0.5f, 0f, 0.5f, 1.0f)) {
                    b.addBox(px, 1.42f, -5.60f, 0.38f, 0.03f, 11.20f, 0.46f, 0.34f, 0.20f)
                }
                b.addBox(0f, 2.12f, -0.25f, 2.48f, 1.40f, 0.14f, chR, chG, chB)
                for (side in listOf(-1f, 1f)) {
                    b.addBox(side * 0.78f, 2.02f, -11.24f, 0.62f, 1.38f, 0.12f, stR, stG, stB)
                    b.addCylinderY(side * 0.78f, 1.65f, -11.12f, 0.038f, 0.038f, 0.72f, 20, chrR, chrG, chrB)
                }
                b.addBox(0f, 2.02f, -4.30f, 1.94f, 0.74f, 3.32f, 0.96f, 0.70f, 0.08f)
                b.addTaperedBox(0f, 2.38f, -4.50f, 1.30f, 1.36f, 1.14f, 1.12f, 0.98f, r = 0.16f, g = 0.21f, b = 0.26f)
                b.addBox(0f, 3.38f, -4.50f, 1.22f, 0.10f, 1.20f, 0.96f, 0.70f, 0.08f)
                b.addCylinderY(0f, 3.43f, -4.50f, 0.08f, 0.065f, 0.14f, 20, 1.0f, 0.62f, 0.06f)
                b.addBox(-0.62f, 1.96f, -2.05f, 0.16f, 0.26f, 1.65f, 0.96f, 0.70f, 0.08f)
                b.addBox(0.62f, 1.96f, -2.05f, 0.16f, 0.26f, 1.65f, 0.96f, 0.70f, 0.08f)
                b.addBox(0f, 1.72f, -1.25f, 2.20f, 0.66f, 0.58f, 0.18f, 0.20f, 0.24f)
                for (wx in floatArrayOf(-0.98f, 0.98f)) {
                    for (wz in floatArrayOf(-3.2f, -5.3f)) {
                        b.addWheelX(wx, 1.88f, wz, 0.42f, 0.48f, sides = 32)
                    }
                }
                b.addBox(0f, 1.92f, -8.80f, 1.74f, 0.64f, 2.42f, 0.94f, 0.58f, 0.08f)
                b.addBox(0f, 2.66f, -9.00f, 1.18f, 0.88f, 1.12f, 0.16f, 0.20f, 0.25f)
                b.addBox(0f, 3.12f, -9.00f, 1.24f, 0.08f, 1.18f, 0.94f, 0.58f, 0.08f)
                b.addBox(0f, 1.72f, -7.35f, 2.16f, 0.60f, 0.22f, stR, stG, stB)
                b.addBox(-0.88f, 1.66f, -8.80f, 0.42f, 0.42f, 2.22f, 0.12f, 0.13f, 0.15f)
                b.addBox(0.88f, 1.66f, -8.80f, 0.42f, 0.42f, 2.22f, 0.12f, 0.13f, 0.15f)
                for (sz in listOf(-2.5f, -5.8f, -7.9f, -9.8f)) {
                    b.addBox(0f, 1.56f, sz, 2.56f, 0.22f, 0.07f, 0.96f, 0.48f, 0.06f)
                }
                b.addBox(0f, 1.24f, -11.33f, 1.74f, 0.25f, 0.05f, 0.98f, 0.82f, 0.08f)
                for (side in listOf(-1f, 1f)) {
                    b.addCylinderZ(side * 0.92f, 1.22f, -11.31f, -11.27f, 0.095f, 18, chR, chG, chB)
                    b.addCylinderZ(side * 0.92f, 1.22f, -11.33f, -11.30f, 0.072f, 18, 0.74f, 0.10f, 0.10f)
                }
            }
            TrailerType.GRAIN_HOPPER -> {
                // High-poly ribbed Tolva Granera with smooth lofted arched tarp roof, 20-seg ridge & chrome ladder
                b.addBox(0f, 2.48f, -5.60f, 2.46f, 2.18f, 11.12f, aluR, aluG, aluB)
                val tarpGrid = Array(14) { i ->
                    val z = -11.12f + (i / 13f) * 11.04f
                    Array(17) { j ->
                        val u = (j / 16f) * 2f - 1f
                        HighPolyGeom.V3(u * 1.23f, 3.56f + (1f - u * u) * 0.30f, z)
                    }
                }
                HighPolyGeom.emitLoftedGrid(b, tarpGrid, closedU = false, 0.18f, 0.28f, 0.44f, flip = true)
                b.addCylinderZ(0f, 3.87f, -11.05f, -0.15f, 0.085f, 20, 0.16f, 0.24f, 0.38f, domedCaps = true)
                for (i in 0 until 14) {
                    val rz = -0.58f - i * 0.78f
                    b.addBox(0f, 2.48f, rz, 2.53f, 2.14f, 0.075f, 0.76f, 0.80f, 0.85f)
                }
                for (hz in floatArrayOf(-3.60f, -7.20f)) {
                    b.addTaperedBox(0f, 0.72f, hz, 1.15f, 1.25f, 2.28f, 2.66f, 0.72f, r = 0.78f, g = 0.81f, b = 0.86f)
                    b.addBox(0f, 0.68f, hz, 1.12f, 0.10f, 1.12f, chR, chG, chB)
                    b.addCylinderY(1.18f, 0.78f, hz, 0.12f, 0.12f, 0.06f, 18, 0.96f, 0.68f, 0.08f)
                }
                b.addBox(0f, 2.18f, -5.60f, 2.55f, 0.28f, 11.0f, aR, aG, aB)
                b.addCylinderY(-0.24f, 1.20f, -11.22f, 0.026f, 0.026f, 2.34f, 16, chrR, chrG, chrB)
                b.addCylinderY(0.24f, 1.20f, -11.22f, 0.026f, 0.026f, 2.34f, 16, chrR, chrG, chrB)
                for (ry in floatArrayOf(1.50f, 1.92f, 2.34f, 2.76f, 3.18f)) {
                    HighPolyGeom.addRoundedBarX(b, 0f, ry, -11.22f, 0.48f, 0.019f, 0.019f, chrR, chrG, chrB, rings = 10)
                }
                for (side in listOf(-1f, 1f)) {
                    b.addCylinderZ(side * 0.92f, 1.28f, -11.27f, -11.23f, 0.095f, 18, chR, chG, chB)
                    b.addCylinderZ(side * 0.92f, 1.28f, -11.29f, -11.26f, 0.072f, 18, 0.74f, 0.10f, 0.10f)
                }
            }
            TrailerType.CAR_HAULER -> {
                // High-poly double-deck Madrina carrying 4 sculpted rounded modern cars with 18-seg wheels
                b.addBox(0f, 1.22f, -5.60f, 2.50f, 0.16f, 11.32f, chR, chG, chB)
                b.addBox(0f, 2.86f, -5.60f, 2.46f, 0.14f, 10.62f, stR, stG, stB)
                for (side in listOf(-1f, 1f)) {
                    val px = side * 1.19f
                    for (pz in floatArrayOf(-0.6f, -3.5f, -6.5f, -9.8f)) {
                        b.addBox(px, 2.04f, pz, 0.11f, 1.66f, 0.13f, stR, stG, stB)
                        b.addCylinderY(px - side * 0.09f, 1.32f, pz + 0.14f, 0.036f, 0.036f, 1.44f, 18, chrR, chrG, chrB)
                    }
                    b.addBox(px, 2.94f, -5.60f, 0.08f, 0.24f, 10.62f, 0.94f, 0.62f, 0.08f)
                    b.addBox(px, 1.32f, -5.60f, 0.08f, 0.22f, 11.22f, 0.94f, 0.62f, 0.08f)
                }
                val carSpecs = listOf(
                    Triple(-3.0f, 1.56f, floatArrayOf(0.94f, 0.95f, 0.97f)),
                    Triple(-7.8f, 1.56f, floatArrayOf(0.84f, 0.16f, 0.16f)),
                    Triple(-3.0f, 3.22f, floatArrayOf(0.14f, 0.46f, 0.90f)),
                    Triple(-7.8f, 3.22f, floatArrayOf(0.96f, 0.72f, 0.12f))
                )
                for ((cz, baseY, col) in carSpecs) {
                    HighPolyGeom.addRoundedBarZ(b, 0f, baseY + 0.24f, cz, 3.88f, 0.86f, 0.26f, col[0], col[1], col[2], rings = 14)
                    b.addTaperedBox(0f, baseY + 0.44f, cz - 0.12f, 1.58f, 2.24f, 1.38f, 1.58f, 0.46f, r = 0.13f, g = 0.20f, b = 0.30f)
                    HighPolyGeom.addRoundedBarZ(b, 0f, baseY + 0.90f, cz - 0.12f, 1.56f, 0.66f, 0.07f, col[0], col[1], col[2], rings = 10)
                    b.addCylinderZ(-0.62f, baseY + 0.28f, cz + 1.88f, cz + 1.94f, 0.085f, 14, 0.96f, 0.96f, 0.90f)
                    b.addCylinderZ(0.62f, baseY + 0.28f, cz + 1.88f, cz + 1.94f, 0.085f, 14, 0.96f, 0.96f, 0.90f)
                    b.addCylinderZ(-0.62f, baseY + 0.30f, cz - 1.94f, cz - 1.88f, 0.085f, 14, 0.86f, 0.12f, 0.12f)
                    b.addCylinderZ(0.62f, baseY + 0.30f, cz - 1.94f, cz - 1.88f, 0.085f, 14, 0.86f, 0.12f, 0.12f)
                    for (wx in floatArrayOf(-0.84f, 0.84f)) {
                        b.addWheelX(wx, baseY, cz + 1.18f, 0.22f, 0.30f, sides = 18)
                        b.addWheelX(wx, baseY, cz - 1.18f, 0.22f, 0.30f, sides = 18)
                    }
                }
                for (side in listOf(-1f, 1f)) {
                    b.addCylinderZ(side * 0.92f, 1.22f, -11.31f, -11.27f, 0.095f, 18, chR, chG, chB)
                    b.addCylinderZ(side * 0.92f, 1.22f, -11.33f, -11.30f, 0.072f, 18, 0.74f, 0.10f, 0.10f)
                }
            }
        }

        if (includeWheels) {
            b.addWheelX(-1.08f, 0.52f, -9.1f, 0.42f, 0.52f)
            b.addWheelX(1.08f, 0.52f, -9.1f, 0.42f, 0.52f)
            b.addWheelX(-1.08f, 0.52f, -10.35f, 0.42f, 0.52f)
            b.addWheelX(1.08f, 0.52f, -10.35f, 0.42f, 0.52f)
        }
        return b.build()
    }

    /**
     * Brand-authentic 3D Cab Interior matching each real truck:
     * - Classic American rigs (W900L, 389, Lonestar, Anthem, 57X): walnut/chrome dash + round analog tachometers & auxiliary dials
     * - Modern Aero / Euro COE rigs (Cascadia, VNL, Scania, FH16, Actros, MAN, DAF): sleek panoramic cockpit dash + brand accents
     */
    fun buildCabInteriorAndSleeper(
        spec: AmericanTruckSpec,
        livery: TruckPaintLivery,
        includeExteriorHood: Boolean = false
    ): MeshData {
        val b = LowPolyBuilder()
        val pR = livery.rgbPrimary[0]; val pG = livery.rgbPrimary[1]; val pB = livery.rgbPrimary[2]
        val aR = livery.rgbAccent[0]; val aG = livery.rgbAccent[1]; val aB = livery.rgbAccent[2]

        val isClassicDash = spec.hoodStyle == HoodStyle.CLASSIC_SQUARE ||
            spec.hoodStyle == HoodStyle.LONG_NOSE_389 ||
            spec.hoodStyle == HoodStyle.RETRO_LONESTAR ||
            spec.hoodStyle == HoodStyle.CHISELED_MACKO ||
            spec.hoodStyle == HoodStyle.MUSCLE_WESTERNO

        // Unique per-model cab interior palettes so EVERY truck has an unmistakable original cabin
        val (dashR, dashG, dashB) = when (spec.hoodStyle) {
            HoodStyle.CLASSIC_SQUARE -> Triple(0.32f, 0.17f, 0.09f) // W900L rich mahogany walnut
            HoodStyle.LONG_NOSE_389 -> Triple(0.24f, 0.12f, 0.07f) // 389 dark cherry woodgrain
            HoodStyle.RETRO_LONESTAR -> Triple(0.36f, 0.22f, 0.11f) // Lonestar saddle tan & oak
            HoodStyle.CHISELED_MACKO -> Triple(0.16f, 0.17f, 0.19f) // Anthem industrial gunmetal
            HoodStyle.MUSCLE_WESTERNO -> Triple(0.26f, 0.14f, 0.08f) // 57X heritage espresso walnut
            HoodStyle.AERO_SLOPED -> Triple(0.12f, 0.13f, 0.16f) // Cascadia graphite cockpit
            HoodStyle.AERO_T680_46 -> Triple(0.14f, 0.15f, 0.17f) // T680-X #46 dark gunmetal cockpit
            HoodStyle.AERO_VOLVOX_US -> Triple(0.18f, 0.19f, 0.21f) // VNL Scandinavian warm slate
            HoodStyle.EURO_COE_SCANYO -> Triple(0.09f, 0.10f, 0.13f) // Scania V8 obsidian carbon
            HoodStyle.EURO_COE_FH16 -> Triple(0.14f, 0.17f, 0.21f) // FH16 Nordic cool charcoal-blue
            HoodStyle.EURO_COE_ACTROS -> Triple(0.11f, 0.12f, 0.15f) // Actros sleek metallic black
            HoodStyle.EURO_COE_MANO -> Triple(0.15f, 0.15f, 0.16f) // TGX matte stone gray
            HoodStyle.EURO_COE_DAFO -> Triple(0.20f, 0.16f, 0.13f) // XG+ warm cognac taupe
        }
        val (trimR, trimG, trimB) = when (spec.hoodStyle) {
            HoodStyle.CLASSIC_SQUARE -> Triple(0.92f, 0.94f, 0.96f) // Bright Kenworth chrome
            HoodStyle.LONG_NOSE_389 -> Triple(0.95f, 0.80f, 0.36f) // Peterbilt brushed brass-gold
            HoodStyle.RETRO_LONESTAR -> Triple(0.90f, 0.62f, 0.24f) // Copper-bronze Western trim
            HoodStyle.CHISELED_MACKO -> Triple(0.88f, 0.72f, 0.18f) // Mack Bulldog gold-accent
            HoodStyle.MUSCLE_WESTERNO -> Triple(0.78f, 0.82f, 0.88f) // Brushed billet steel
            HoodStyle.AERO_SLOPED -> Triple(0.24f, 0.68f, 0.92f) // Freightliner ice blue
            HoodStyle.AERO_T680_46 -> Triple(0.95f, 0.46f, 0.10f) // T680-X #46 amber marker accent
            HoodStyle.AERO_VOLVOX_US -> Triple(0.68f, 0.74f, 0.82f) // Silver-titanium Volvo US
            HoodStyle.EURO_COE_SCANYO -> Triple(0.94f, 0.18f, 0.16f) // Scania V8 crimson line
            HoodStyle.EURO_COE_FH16 -> Triple(0.22f, 0.64f, 0.96f) // FH16 ocean blue trim
            HoodStyle.EURO_COE_ACTROS -> Triple(0.32f, 0.78f, 0.94f) // Actros ambient cyan strip
            HoodStyle.EURO_COE_MANO -> Triple(0.92f, 0.48f, 0.14f) // MAN Lion amber-orange
            HoodStyle.EURO_COE_DAFO -> Triple(0.96f, 0.74f, 0.22f) // DAF XG champagne gold
        }
        val (seatMainR, seatMainG, seatMainB) = when (spec.hoodStyle) {
            HoodStyle.CLASSIC_SQUARE -> Triple(0.32f, 0.19f, 0.12f)
            HoodStyle.LONG_NOSE_389 -> Triple(0.16f, 0.12f, 0.11f)
            HoodStyle.RETRO_LONESTAR -> Triple(0.42f, 0.26f, 0.14f)
            HoodStyle.CHISELED_MACKO -> Triple(0.17f, 0.18f, 0.20f)
            HoodStyle.MUSCLE_WESTERNO -> Triple(0.24f, 0.15f, 0.12f)
            HoodStyle.AERO_SLOPED -> Triple(0.14f, 0.16f, 0.20f)
            HoodStyle.AERO_T680_46 -> Triple(0.13f, 0.14f, 0.16f)
            HoodStyle.AERO_VOLVOX_US -> Triple(0.22f, 0.24f, 0.26f)
            HoodStyle.EURO_COE_SCANYO -> Triple(0.12f, 0.12f, 0.14f)
            HoodStyle.EURO_COE_FH16 -> Triple(0.14f, 0.18f, 0.24f)
            HoodStyle.EURO_COE_ACTROS -> Triple(0.16f, 0.17f, 0.19f)
            HoodStyle.EURO_COE_MANO -> Triple(0.19f, 0.19f, 0.21f)
            HoodStyle.EURO_COE_DAFO -> Triple(0.30f, 0.21f, 0.15f)
        }
        val (seatInsR, seatInsG, seatInsB) = when (spec.hoodStyle) {
            HoodStyle.CLASSIC_SQUARE -> Triple(0.56f, 0.36f, 0.22f)
            HoodStyle.LONG_NOSE_389 -> Triple(0.58f, 0.16f, 0.14f)
            HoodStyle.RETRO_LONESTAR -> Triple(0.68f, 0.46f, 0.24f)
            HoodStyle.CHISELED_MACKO -> Triple(0.44f, 0.36f, 0.16f)
            HoodStyle.MUSCLE_WESTERNO -> Triple(0.42f, 0.26f, 0.20f)
            HoodStyle.AERO_SLOPED -> Triple(0.22f, 0.34f, 0.46f)
            HoodStyle.AERO_T680_46 -> Triple(0.32f, 0.34f, 0.38f)
            HoodStyle.AERO_VOLVOX_US -> Triple(0.40f, 0.42f, 0.46f)
            HoodStyle.EURO_COE_SCANYO -> Triple(0.62f, 0.14f, 0.14f)
            HoodStyle.EURO_COE_FH16 -> Triple(0.24f, 0.44f, 0.64f)
            HoodStyle.EURO_COE_ACTROS -> Triple(0.24f, 0.36f, 0.44f)
            HoodStyle.EURO_COE_MANO -> Triple(0.56f, 0.30f, 0.12f)
            HoodStyle.EURO_COE_DAFO -> Triple(0.58f, 0.42f, 0.26f)
        }
        val (headR, headG, headB) = if (isClassicDash) Triple(0.30f, 0.26f, 0.22f) else Triple(0.20f, 0.22f, 0.26f)

        // Cabin floor & acoustic mat (tucked snugly inside exterior cab/sleeper shell to prevent z-fighting)
        b.addBox(0f, 1.42f, -0.35f, 2.14f, 0.10f, 2.96f, 0.12f, 0.13f, 0.16f)
        // Sculpted headliner & overhead CB radio console shelf
        b.addTaperedBox(0f, 2.84f, -0.35f, 2.10f, 2.92f, 1.88f, 2.74f, 0.09f, r = headR, g = headG, b = headB)
        b.addTaperedBox(0f, 2.75f, 0.88f, 1.78f, 0.42f, 1.92f, 0.46f, 0.16f, r = dashR * 0.65f, g = dashG * 0.65f, b = dashB * 0.65f)
        b.addBox(0.32f, 2.80f, 0.90f, 0.44f, 0.11f, 0.20f, 0.10f, 0.11f, 0.13f)
        b.addBox(0.32f, 2.80f, 0.79f, 0.24f, 0.04f, 0.02f, trimR * 0.85f, trimG * 0.85f, trimB * 0.85f)
        b.addBox(0.48f, 2.86f, 1.04f, 0.38f, 0.03f, 0.18f, 0.14f, 0.15f, 0.18f)
        b.addBox(-0.48f, 2.86f, 1.04f, 0.38f, 0.03f, 0.18f, 0.14f, 0.15f, 0.18f)

        // Right passenger door + interior grab handle & brand trim
        b.addBox(-1.10f, 1.78f, 0.44f, 0.08f, 0.72f, 1.48f, seatMainR, seatMainG, seatMainB)
        b.addBox(-1.02f, 1.92f, 0.44f, 0.12f, 0.10f, 0.75f, seatInsR * 0.7f, seatInsG * 0.7f, seatInsB * 0.7f)
        b.addBox(-1.04f, 2.18f, 0.44f, 0.03f, 0.025f, 1.28f, trimR, trimG, trimB)
        b.addBox(-1.09f, 2.48f, 0.44f, 0.06f, 0.08f, 1.42f, pR * 0.82f, pG * 0.82f, pB * 0.82f)

        // Slim A-pillars & grab bar + sealed cowl wall
        b.addTaperedBox(-1.06f, 2.08f, 1.15f, 0.09f, 0.09f, 0.09f, 0.08f, 0.86f, topDz = -0.09f, r = pR * 0.78f, g = pG * 0.78f, b = pB * 0.78f)
        b.addTaperedBox(1.06f, 2.08f, 1.15f, 0.09f, 0.09f, 0.09f, 0.08f, 0.86f, topDz = -0.09f, r = pR * 0.78f, g = pG * 0.78f, b = pB * 0.78f)
        b.addCylinderY(0.99f, 2.12f, 1.04f, 0.016f, 0.016f, 0.42f, 6, trimR, trimG, trimB)
        b.addTaperedBox(0f, 2.08f, 1.16f, 0.05f, 0.07f, 0.05f, 0.06f, 0.86f, topDz = -0.09f, r = 0.18f, g = 0.19f, b = 0.22f)
        b.addBox(0f, 1.56f, 1.24f, 2.18f, 0.56f, 0.10f, 0.10f, 0.11f, 0.14f)

        // Main dashboard deck & instrument binnacle (unique shape accent per truck class!)
        b.addTaperedBox(0f, 1.56f, 1.10f, 2.14f, 0.48f, 2.10f, 0.42f, 0.72f, topDz = 0.04f, r = dashR, g = dashG, b = dashB)
        b.addTaperedBox(0.48f, 2.31f, 0.96f, 0.86f, 0.24f, 0.80f, 0.20f, 0.055f, r = dashR * 0.55f, g = dashG * 0.55f, b = dashB * 0.55f)
        b.addTaperedBox(0.48f, 2.08f, 0.90f, 0.82f, 0.06f, 0.78f, 0.05f, 0.24f, topDz = 0.01f, r = dashR * 0.62f, g = dashG * 0.62f, b = dashB * 0.62f)
        b.addBox(0.48f, 2.09f, 0.873f, 0.76f, 0.012f, 0.012f, trimR, trimG, trimB)
        b.addBox(0.48f, 2.31f, 0.873f, 0.76f, 0.012f, 0.012f, trimR, trimG, trimB)
        // Dark OLED center multi-gauge cluster recess (live 512x256 texture renders over z=0.862)
        b.addBox(0.48f, 2.20f, 0.878f, 0.50f, 0.205f, 0.014f, 0.02f, 0.03f, 0.05f)

        // Authentic flanking analog round 3D Tachometer + Auxiliary Gauges (classic US gets full bank of chrome dials!)
        addInteriorGaugeDial(b, 0.80f, 2.20f, 0.868f, 0.062f, isTach = true) // Tachometer left of center screen
        addInteriorGaugeDial(b, 0.16f, 2.20f, 0.868f, 0.062f, isTach = false) // Boost/Air/Temp gauge right
        if (isClassicDash) {
            val auxCount = if (spec.hoodStyle == HoodStyle.CLASSIC_SQUARE || spec.hoodStyle == HoodStyle.LONG_NOSE_389) 5 else 4
            for (i in 0 until auxCount) {
                addInteriorGaugeDial(b, -0.06f - i * 0.11f, 2.20f, 0.868f, 0.042f, isTach = false)
            }
            for (i in 0 until 6) {
                b.addCylinderY(-0.48f + i * 0.07f, 2.04f, 0.86f, 0.008f, 0.008f, 0.045f, 6, trimR, trimG, trimB)
            }
        } else {
            // Sleek Euro / Aero multimedia infotainment screen on center console angled toward driver
            val scrW = if (spec.hoodStyle == HoodStyle.EURO_COE_ACTROS || spec.hoodStyle == HoodStyle.EURO_COE_DAFO) 0.38f else 0.30f
            b.addBox(-0.30f, 2.18f, 0.875f, scrW, 0.175f, 0.016f, 0.04f, 0.08f, 0.14f)
            b.addBox(-0.30f, 2.18f, 0.865f, scrW - 0.04f, 0.135f, 0.006f, trimR * 0.25f, trimG * 0.45f, trimB * 0.72f)
            // Ambient LED dash light bar across passenger fascia
            b.addBox(-0.62f, 2.12f, 0.89f, 0.56f, 0.014f, 0.014f, trimR, trimG, trimB)
        }

        // Turn signal & wiper steering column stalks (aligned with steeper enlarged semi column!)
        b.addBox(0.68f, 1.98f, 0.67f, 0.18f, 0.022f, 0.022f, 0.14f, 0.15f, 0.18f)
        b.addBox(0.28f, 1.98f, 0.67f, 0.18f, 0.022f, 0.022f, 0.14f, 0.15f, 0.18f)
        // Overhead air horn pull lanyard on left A-pillar/roof
        b.addCylinderY(0.92f, 2.48f, 0.72f, 0.009f, 0.009f, 0.34f, 6, trimR * 0.9f, trimG * 0.75f, trimB * 0.35f)

        // Center angled switch & air brake valve panel (yellow tractor + red trailer valves)
        b.addBox(-0.10f, 2.02f, 0.90f, 0.34f, 0.18f, 0.08f, 0.09f, 0.10f, 0.13f)
        b.addBox(-0.02f, 2.04f, 0.855f, 0.052f, 0.052f, 0.05f, 0.96f, 0.80f, 0.10f)
        b.addBox(-0.15f, 2.04f, 0.855f, 0.052f, 0.052f, 0.05f, 0.92f, 0.18f, 0.18f)
        // Prominent ergonomic 3D Cab Stereo / CB Radio mounted cleanly within driver's right-hand reach!
        b.addBox(-0.22f, 2.18f, 0.858f, 0.24f, 0.095f, 0.055f, 0.08f, 0.09f, 0.11f)
        b.addBox(-0.22f, 2.18f, 0.828f, 0.14f, 0.048f, 0.012f, 0.08f, 0.56f, 0.82f) // Glowing frequency LCD
        b.addCylinderZ(-0.13f, 2.18f, 0.822f, 0.840f, 0.016f, 10, 0.82f, 0.85f, 0.90f) // Rotary volume knob
        b.addCylinderZ(-0.31f, 2.18f, 0.822f, 0.840f, 0.014f, 10, 0.82f, 0.85f, 0.90f) // Tune knob
        b.addBox(-0.26f, 2.14f, 0.826f, 0.022f, 0.016f, 0.012f, 0.96f, 0.68f, 0.16f) // Preset/Power button
        b.addBox(-0.22f, 2.14f, 0.826f, 0.022f, 0.016f, 0.012f, 0.24f, 0.86f, 0.42f) // Play/Pause button
        b.addBox(-0.18f, 2.14f, 0.826f, 0.022f, 0.016f, 0.012f, 0.78f, 0.82f, 0.88f) // Skip button
        // Accent trim strip across passenger dash
        b.addBox(-0.56f, 2.25f, 0.915f, 0.88f, 0.036f, 0.025f, dashR * 1.25f, dashG * 1.25f, dashB * 1.25f)
        b.addBox(-0.56f, 2.275f, 0.912f, 0.88f, 0.010f, 0.026f, trimR, trimG, trimB)
        // Overhead cab dome light lens
        b.addBox(0f, 2.885f, 0.48f, 0.28f, 0.025f, 0.14f, 0.96f, 0.86f, 0.64f)
        b.addCylinderY(0.18f, 2.38f, 0.86f, 0.016f, 0.012f, 0.38f, 6, 0.10f, 0.11f, 0.13f)

        // Steep Classic Semi-Truck Steering Column sloping down from hub (0.48, 2.00, 0.58) into lower floor/firewall
        b.addTaperedBox(0.48f, 1.72f, 0.78f, 0.115f, 0.28f, 0.088f, 0.20f, 0.30f, topDz = -0.20f, r = 0.14f, g = 0.15f, b = 0.18f)
        // Footwell rubber pedal mat backdrop so animated 3D pedals read sharply
        b.addBox(0.48f, 1.44f, 0.86f, 0.56f, 0.025f, 0.38f, 0.07f, 0.08f, 0.09f)

        // Compact Center Transmission Tunnel, Dual Cupholders & Shifter Boot at z = 0.45
        b.addTaperedBox(0.04f, 1.46f, 0.45f, 0.30f, 0.56f, 0.26f, 0.48f, 0.08f, r = dashR * 0.72f, g = dashG * 0.72f, b = dashB * 0.72f)
        b.addCylinderY(-0.04f, 1.54f, 0.64f, 0.042f, 0.042f, 0.03f, 10, 0.08f, 0.09f, 0.11f)
        b.addCylinderY(0.12f, 1.54f, 0.64f, 0.042f, 0.042f, 0.03f, 10, 0.08f, 0.09f, 0.11f)
        b.addTaperedBox(0.04f, 1.53f, 0.42f, 0.16f, 0.16f, 0.09f, 0.09f, 0.07f, r = 0.08f, g = 0.09f, b = 0.10f)

        // Two-Tone Stitched Air-Ride Leather Seats customized per truck brand!
        for (sx in listOf(0.52f, -0.52f)) {
            b.addTaperedBox(sx, 1.65f, 0.28f, 0.52f, 0.52f, 0.48f, 0.48f, 0.14f, r = seatMainR, g = seatMainG, b = seatMainB)
            b.addBox(sx, 1.725f, 0.28f, 0.30f, 0.025f, 0.40f, seatInsR, seatInsG, seatInsB)
            b.addTaperedBox(sx, 1.78f, 0.06f, 0.48f, 0.14f, 0.44f, 0.11f, 0.56f, topDz = -0.05f, r = seatMainR, g = seatMainG, b = seatMainB)
            b.addBox(sx, 2.04f, 0.125f, 0.28f, 0.40f, 0.03f, seatInsR, seatInsG, seatInsB)
            b.addBox(sx - 0.23f, 2.00f, 0.11f, 0.06f, 0.46f, 0.10f, seatMainR * 0.8f, seatMainG * 0.8f, seatMainB * 0.8f)
            b.addBox(sx + 0.23f, 2.00f, 0.11f, 0.06f, 0.46f, 0.10f, seatMainR * 0.8f, seatMainG * 0.8f, seatMainB * 0.8f)
            val innerSide = if (sx > 0f) -0.27f else 0.27f
            b.addBox(sx + innerSide, 1.94f, 0.26f, 0.07f, 0.06f, 0.34f, seatMainR * 0.8f, seatMainG * 0.8f, seatMainB * 0.8f)
            b.addTaperedBox(sx, 2.34f, 0.01f, 0.28f, 0.11f, 0.24f, 0.09f, 0.18f, r = seatInsR * 0.85f, g = seatInsG * 0.85f, b = seatInsB * 0.85f)
        }

        // Floor & headliner stay strictly inside Euro COE cabBackZ (-0.45) when driving European cabovers!
        val isEuroCab = spec.hoodStyle == HoodStyle.EURO_COE_SCANYO ||
            spec.hoodStyle == HoodStyle.EURO_COE_FH16 ||
            spec.hoodStyle == HoodStyle.EURO_COE_ACTROS ||
            spec.hoodStyle == HoodStyle.EURO_COE_MANO ||
            spec.hoodStyle == HoodStyle.EURO_COE_DAFO
        if (isEuroCab) {
            // Compact cab-over sleeper back wall tucked cleanly inside exterior shell (z = -0.36..1.18)
            b.addBox(0f, 1.42f, 0.42f, 2.16f, 0.10f, 1.56f, 0.12f, 0.13f, 0.16f)
            b.addTaperedBox(0f, 2.84f, 0.42f, 2.12f, 1.54f, 1.92f, 1.40f, 0.09f, r = headR, g = headG, b = headB)
            b.addBox(-1.08f, 2.18f, 0.42f, 0.06f, 1.44f, 1.54f, seatMainR * 0.9f, seatMainG * 0.9f, seatMainB * 0.9f)
            b.addBox(1.08f, 2.18f, 0.42f, 0.06f, 1.44f, 1.54f, seatMainR * 0.9f, seatMainG * 0.9f, seatMainB * 0.9f)
            b.addBox(0f, 2.18f, -0.36f, 2.14f, 1.44f, 0.08f, dashR * 0.85f, dashG * 0.85f, dashB * 0.85f)
            b.addBox(0f, 2.38f, -0.32f, 0.96f, 0.40f, 0.03f, 0.16f, 0.24f, 0.34f)
            b.addBox(0f, 1.62f, -0.14f, 2.08f, 0.22f, 0.42f, dashR, dashG, dashB)
            b.addTaperedBox(0f, 1.72f, -0.14f, 2.02f, 0.40f, 1.96f, 0.36f, 0.14f, r = seatInsR, g = seatInsG, b = seatInsB)
            // Seamless front painted brow connecting windshield cleanly to Euro flat front edge
            b.addBox(0f, 2.75f, 0.88f, 1.88f, 0.16f, 0.42f, dashR * 0.65f, dashG * 0.65f, dashB * 0.65f)
            b.addBox(0f, 2.86f, 1.04f, 1.24f, 0.04f, 0.18f, 0.14f, 0.15f, 0.18f)
        } else {
            // Standard US Conventional interior cabin + full walk-in sleeper berth
            b.addBox(0f, 1.42f, -0.35f, 2.14f, 0.10f, 2.96f, 0.12f, 0.13f, 0.16f)
            b.addTaperedBox(0f, 2.84f, -0.35f, 2.10f, 2.92f, 1.88f, 2.74f, 0.09f, r = headR, g = headG, b = headB)
            b.addTaperedBox(0f, 2.75f, 0.88f, 1.78f, 0.42f, 1.92f, 0.46f, 0.16f, r = dashR * 0.65f, g = dashG * 0.65f, b = dashB * 0.65f)
            b.addBox(0.32f, 2.80f, 0.90f, 0.44f, 0.11f, 0.20f, 0.10f, 0.11f, 0.13f)
            b.addBox(0.32f, 2.80f, 0.79f, 0.24f, 0.04f, 0.02f, trimR * 0.85f, trimG * 0.85f, trimB * 0.85f)
            b.addBox(0.48f, 2.86f, 1.04f, 0.38f, 0.03f, 0.18f, 0.14f, 0.15f, 0.18f)
            b.addBox(-0.48f, 2.86f, 1.04f, 0.38f, 0.03f, 0.18f, 0.14f, 0.15f, 0.18f)
            // Sleeper Berth / Camarote with brand-matched bedding & curtains
            b.addBox(-1.05f, 2.18f, -1.04f, 0.06f, 1.44f, 1.62f, seatMainR * 0.9f, seatMainG * 0.9f, seatMainB * 0.9f)
            b.addBox(1.05f, 2.18f, -1.04f, 0.06f, 1.44f, 1.62f, seatMainR * 0.9f, seatMainG * 0.9f, seatMainB * 0.9f)
            b.addBox(0f, 2.18f, -1.84f, 2.08f, 1.44f, 0.06f, dashR * 0.85f, dashG * 0.85f, dashB * 0.85f)
            b.addBox(0f, 2.38f, -1.80f, 0.90f, 0.44f, 0.03f, 0.16f, 0.24f, 0.34f)
            b.addBox(0f, 1.62f, -1.35f, 2.10f, 0.24f, 1.05f, dashR, dashG, dashB)
            b.addTaperedBox(0f, 1.72f, -1.35f, 2.04f, 0.98f, 1.98f, 0.94f, 0.16f, r = 0.84f, g = 0.80f, b = 0.72f)
            b.addTaperedBox(0.18f, 1.79f, -1.35f, 1.38f, 0.96f, 1.32f, 0.92f, 0.12f, r = seatInsR, g = seatInsG, b = seatInsB)
            b.addTaperedBox(-0.78f, 1.86f, -1.35f, 0.38f, 0.64f, 0.30f, 0.54f, 0.12f, r = 0.95f, g = 0.95f, b = 0.96f)
            b.addTaperedBox(0f, 2.57f, -1.68f, 1.98f, 0.40f, 2.08f, 0.46f, 0.34f, r = dashR, g = dashG, b = dashB)
            b.addBox(0f, 2.86f, -1.25f, 0.26f, 0.06f, 0.26f, 1.0f, 0.78f, 0.32f)
            b.addTaperedBox(-0.98f, 1.54f, -0.25f, 0.26f, 0.14f, 0.20f, 0.12f, 1.36f, r = seatInsR * 0.85f, g = seatInsG * 0.85f, b = seatInsB * 0.85f)
            b.addTaperedBox(0.98f, 1.54f, -0.25f, 0.26f, 0.14f, 0.20f, 0.12f, 1.36f, r = seatInsR * 0.85f, g = seatInsG * 0.85f, b = seatInsB * 0.85f)
        }
        // Visible exterior hood & mirror housing brackets for US conventionals
        if (!isEuroCab && includeExteriorHood) {
            b.addTaperedBox(0f, 1.78f, 1.85f, 1.44f, 1.46f, 1.16f, 1.38f, 0.16f, topDz = -0.03f, r = pR, g = pG, b = pB)
            b.addBox(0f, 1.94f, 1.85f, 0.14f, 0.03f, 1.25f, aR, aG, aB)
            b.addCylinderY(-0.74f, 1.72f, 1.94f, 0.02f, 0.02f, 0.24f, 6, 0.80f, 0.83f, 0.88f)
            b.addBox(-0.74f, 1.98f, 1.97f, 0.22f, 0.22f, 0.04f, 0.80f, 0.83f, 0.88f)
        }
        // Overhead center rearview mirror inside windshield header
        b.addBox(-0.20f, 2.74f, 1.06f, 0.36f, 0.17f, 0.04f, 0.16f, 0.18f, 0.22f)
        return b.build()
    }

    private fun addInteriorGaugeDial(
        b: LowPolyBuilder,
        cx: Float,
        cy: Float,
        z: Float,
        radius: Float,
        isTach: Boolean
    ) {
        // Chrome bezel ring & dark matte dial background
        b.addCylinderZ(cx, cy, z - 0.005f, z + 0.015f, radius, 14, 0.84f, 0.87f, 0.92f)
        b.addCylinderZ(cx, cy, z - 0.009f, z - 0.003f, radius * 0.88f, 14, 0.04f, 0.09f, 0.15f)
        // 11 3D illuminated tick markers from -135 deg (0) clockwise to +135 deg (max)
        for (i in 0..10) {
            val frac = i / 10f
            val deg = -135f + frac * 270f
            val rad = Math.toRadians(deg.toDouble()).toFloat()
            val dirX = -sin(rad)
            val dirY = cos(rad)
            val tx = cx + dirX * (radius * 0.72f)
            val ty = cy + dirY * (radius * 0.72f)
            val tickR: Float
            val tickG: Float
            val tickB: Float
            when {
                frac >= 0.80f -> { tickR = 0.98f; tickG = 0.18f; tickB = 0.16f } // Redline
                isTach && frac in 0.44f..0.68f -> { tickR = 0.16f; tickG = 0.92f; tickB = 0.44f } // Eco green
                else -> { tickR = 0.94f; tickG = 0.96f; tickB = 1.0f }
            }
            b.addBox(tx, ty, z - 0.011f, 0.009f, 0.009f, 0.004f, tickR, tickG, tickB)
        }
    }

    /**
     * Separate glowing 3D pointer needle rotated around Z pivot (0,0,0) inside speedometer & tachometer.
     */
    fun buildGaugeNeedleMesh(r: Float, g: Float, bl: Float): MeshData {
        val b = LowPolyBuilder()
        // Needle points straight UP (+Y) at 0 degrees; +Z rotation swings clockwise from driver FOV!
        b.addBox(0f, 0.024f, 0f, 0.0065f, 0.052f, 0.004f, r, g, bl)
        b.addCylinderZ(0f, 0f, -0.003f, 0.003f, 0.010f, 8, 0.86f, 0.88f, 0.92f)
        return b.build()
    }

    /**
     * Separate articulated driver's side door (hinged at origin (0,0,0) = (1.10, 1.42, 1.10) in cab space).
     */
    fun buildCabDoorMesh(livery: TruckPaintLivery): MeshData {
        val b = LowPolyBuilder()
        val pR = livery.rgbPrimary[0]; val pG = livery.rgbPrimary[1]; val pB = livery.rgbPrimary[2]
        val aR = livery.rgbAccent[0]; val aG = livery.rgbAccent[1]; val aB = livery.rgbAccent[2]
        b.addBox(0f, 0.38f, -0.69f, 0.09f, 0.76f, 1.36f, 0.20f, 0.22f, 0.25f)
        b.addBox(0.048f, 0.38f, -0.69f, 0.032f, 0.76f, 1.36f, pR, pG, pB)
        // Continuous horizontal signature stripe lining up cleanly with hood & sleeper (y=1.72 world -> 0.30 local)
        b.addBox(0.068f, 0.30f, -0.69f, 0.024f, 0.22f, 1.36f, aR, aG, aB)
        b.addBox(0.072f, 0.43f, -0.69f, 0.020f, 0.05f, 1.36f, 0.92f, 0.95f, 0.99f)
        b.addBox(0.072f, 0.17f, -0.69f, 0.020f, 0.04f, 1.36f, 0.06f, 0.07f, 0.09f)
        b.addBox(-0.06f, 0.48f, -0.68f, 0.10f, 0.09f, 0.68f, 0.30f, 0.26f, 0.22f)
        b.addBox(-0.04f, 0.66f, -0.92f, 0.04f, 0.06f, 0.14f, 0.88f, 0.90f, 0.94f)
        b.addBox(0.078f, 0.52f, -1.06f, 0.03f, 0.07f, 0.18f, 0.92f, 0.95f, 0.99f)
        b.addBox(0.01f, 1.06f, -0.05f, 0.07f, 0.66f, 0.08f, pR * 0.88f, pG * 0.88f, pB * 0.88f)
        b.addBox(0.01f, 1.06f, -1.32f, 0.07f, 0.66f, 0.08f, pR * 0.88f, pG * 0.88f, pB * 0.88f)
        b.addBox(0.01f, 1.38f, -0.68f, 0.07f, 0.07f, 1.36f, pR * 0.90f, pG * 0.90f, pB * 0.90f)
        return b.build()
    }

    fun buildShowroomTurntableMesh(): MeshData {
        val b = LowPolyBuilder()
        b.addCylinderY(0f, -0.26f, -1.8f, 9.6f, 9.4f, 0.24f, 48, 0.13f, 0.15f, 0.19f)
        b.addCylinderY(0f, -0.02f, -1.8f, 9.2f, 9.1f, 0.03f, 48, 0.24f, 0.27f, 0.32f)
        b.addCylinderY(0f, 0.005f, -1.8f, 9.35f, 9.35f, 0.02f, 48, 0.95f, 0.62f, 0.08f)
        return b.build()
    }

    fun buildGearShifterMesh(): MeshData {
        val b = LowPolyBuilder()
        b.addCylinderY(0f, 0f, 0f, 0.018f, 0.015f, 0.40f, 8, 0.86f, 0.89f, 0.93f)
        b.addTaperedBox(0f, 0.39f, 0f, 0.050f, 0.050f, 0.072f, 0.072f, 0.082f, r = 0.13f, g = 0.14f, b = 0.16f)
        b.addBox(-0.024f, 0.435f, 0f, 0.022f, 0.044f, 0.044f, 0.88f, 0.20f, 0.16f)
        b.addBox(0f, 0.475f, 0f, 0.046f, 0.012f, 0.046f, 0.95f, 0.68f, 0.12f)
        return b.build()
    }

    fun buildLightQuadMesh(r: Float, g: Float, bl: Float): MeshData {
        val b = LowPolyBuilder()
        // Smooth circular domed lamp lens recessed inside housings (zero floating square boxes!)
        b.addCylinderZ(0f, 0f, -0.014f, 0.016f, 0.088f, 20, r, g, bl, domedCaps = true)
        return b.build()
    }

    /**
     * Full 3D toroidal steering wheel customized per truck model (rim material, spoke layout, brand horn badge).
     */
    fun buildSteeringWheelMesh(spec: AmericanTruckSpec? = null): MeshData {
        val b = LowPolyBuilder()
        val style = spec?.hoodStyle ?: HoodStyle.CLASSIC_SQUARE
        // Authentic enlarged 20-inch semi-truck steering wheel rim
        val majorR = 0.228f
        val minorR = 0.024f
        val ringSides = 36
        val tubeSides = 12
        val rStep = (2.0 * Math.PI / ringSides).toFloat()
        val tStep = (2.0 * Math.PI / tubeSides).toFloat()

        val (baseRimR, baseRimG, baseRimB) = when (style) {
            HoodStyle.CLASSIC_SQUARE, HoodStyle.LONG_NOSE_389 -> Triple(0.36f, 0.19f, 0.09f) // Classic polished wood rim
            HoodStyle.RETRO_LONESTAR -> Triple(0.46f, 0.28f, 0.14f) // Saddle leather wood
            HoodStyle.MUSCLE_WESTERNO -> Triple(0.28f, 0.16f, 0.10f)
            HoodStyle.EURO_COE_DAFO -> Triple(0.24f, 0.18f, 0.13f)
            else -> Triple(0.13f, 0.14f, 0.17f) // Modern leather sport rim
        }
        val (markR, markG, markB) = when (style) {
            HoodStyle.EURO_COE_SCANYO -> Triple(0.95f, 0.18f, 0.16f)
            HoodStyle.EURO_COE_FH16, HoodStyle.AERO_SLOPED -> Triple(0.20f, 0.68f, 0.96f)
            HoodStyle.EURO_COE_MANO -> Triple(0.94f, 0.50f, 0.14f)
            HoodStyle.CHISELED_MACKO, HoodStyle.LONG_NOSE_389 -> Triple(0.95f, 0.78f, 0.20f)
            else -> Triple(0.95f, 0.62f, 0.10f)
        }
        val (spokeR, spokeG, spokeB) = when (style) {
            HoodStyle.CLASSIC_SQUARE, HoodStyle.LONG_NOSE_389, HoodStyle.RETRO_LONESTAR -> Triple(0.90f, 0.92f, 0.96f)
            HoodStyle.EURO_COE_SCANYO, HoodStyle.CHISELED_MACKO, HoodStyle.AERO_T680_46 -> Triple(0.26f, 0.28f, 0.32f)
            else -> Triple(0.74f, 0.78f, 0.84f)
        }

        for (i in 0 until ringSides) {
            val a0 = i * rStep
            val a1 = (i + 1) * rStep
            val ca0 = cos(a0); val sa0 = sin(a0)
            val ca1 = cos(a1); val sa1 = sin(a1)
            val isTopMarker = (a0 > 1.38f && a0 < 1.76f)
            val rimR = if (isTopMarker) markR else baseRimR
            val rimG = if (isTopMarker) markG else baseRimG
            val rimB = if (isTopMarker) markB else baseRimB

            for (j in 0 until tubeSides) {
                val t0 = j * tStep
                val t1 = (j + 1) * tStep
                val ct0 = cos(t0); val st0 = sin(t0)
                val ct1 = cos(t1); val st1 = sin(t1)

                val r00 = majorR + ct0 * minorR; val z00 = st0 * minorR
                val r01 = majorR + ct1 * minorR; val z01 = st1 * minorR

                val x00 = ca0 * r00; val y00 = sa0 * r00
                val x10 = ca1 * r00; val y10 = sa1 * r00
                val x11 = ca1 * r01; val y11 = sa1 * r01
                val x01 = ca0 * r01; val y01 = sa0 * r01

                b.addSmoothQuad(
                    x00, y00, z00, ca0 * ct0, sa0 * ct0, st0, rimR, rimG, rimB,
                    x10, y10, z00, ca1 * ct0, sa1 * ct0, st0, rimR, rimG, rimB,
                    x11, y11, z01, ca1 * ct1, sa1 * ct1, st1, rimR, rimG, rimB,
                    x01, y01, z01, ca0 * ct1, sa0 * ct1, st1, rimR, rimG, rimB
                )
            }
        }

        val isFourSpoke = style == HoodStyle.CLASSIC_SQUARE || style == HoodStyle.LONG_NOSE_389 ||
            style == HoodStyle.RETRO_LONESTAR || style == HoodStyle.MUSCLE_WESTERNO
        b.addTaperedBox(-majorR * 0.45f, -0.036f, 0.012f, majorR * 0.85f, 0.020f, majorR * 0.85f, 0.020f, 0.028f, topDx = 0.03f, r = spokeR, g = spokeG, b = spokeB)
        b.addTaperedBox(majorR * 0.45f, -0.036f, 0.012f, majorR * 0.85f, 0.020f, majorR * 0.85f, 0.020f, 0.028f, topDx = -0.03f, r = spokeR, g = spokeG, b = spokeB)
        if (isFourSpoke) {
            b.addBox(-0.068f, -majorR * 0.44f, 0.012f, 0.026f, majorR * 0.80f, 0.018f, spokeR, spokeG, spokeB)
            b.addBox(0.068f, -majorR * 0.44f, 0.012f, 0.026f, majorR * 0.80f, 0.018f, spokeR, spokeG, spokeB)
        } else {
            b.addBox(0f, -majorR * 0.46f, 0.012f, 0.044f, majorR * 0.84f, 0.018f, spokeR, spokeG, spokeB)
        }
        b.addCylinderZ(0f, 0f, -0.018f, 0.034f, 0.056f, 12, 0.14f, 0.15f, 0.18f, domedCaps = true)
        b.addCylinderZ(0f, 0f, -0.028f, -0.016f, 0.024f, 10, markR, markG, markB, domedCaps = false)
        return b.build()
    }

    fun buildWiperMesh(): MeshData {
        val b = LowPolyBuilder()
        b.addBox(0f, 0.26f, 0f, 0.025f, 0.52f, 0.02f, 0.10f, 0.10f, 0.12f)
        return b.build()
    }

    fun buildPropMeshes(): Map<PropKind, MeshData> {
        val map = HashMap<PropKind, MeshData>()

        run {
            // Detailed ribbed desert Saguaro with flared base, organic crown buds & 3 curved arms
            val b = LowPolyBuilder()
            b.addCylinderY(0f, 0f, 0f, 0.36f, 0.28f, 0.65f, 14, 0.19f, 0.44f, 0.18f)
            b.addCylinderY(0f, 0.60f, 0f, 0.29f, 0.22f, 3.85f, 16, 0.20f, 0.56f, 0.21f)
            b.addSmoothEllipsoid(0f, 4.45f, 0f, 0.22f, 0.30f, 0.22f, 12, 6, 0.28f, 0.62f, 0.25f, 0.18f, 0.45f, 0.18f)
            b.addSmoothEllipsoid(-0.52f, 2.22f, 0.04f, 0.44f, 0.21f, 0.21f, 12, 6, 0.22f, 0.56f, 0.22f, 0.16f, 0.42f, 0.16f)
            b.addCylinderY(-0.80f, 2.22f, 0.04f, 0.20f, 0.14f, 1.55f, 12, 0.21f, 0.55f, 0.21f)
            b.addSmoothEllipsoid(-0.80f, 3.77f, 0.04f, 0.14f, 0.22f, 0.14f, 10, 5, 0.27f, 0.62f, 0.24f, 0.17f, 0.44f, 0.17f)
            b.addSmoothEllipsoid(0.50f, 1.76f, -0.04f, 0.42f, 0.20f, 0.20f, 12, 6, 0.22f, 0.56f, 0.22f, 0.16f, 0.42f, 0.16f)
            b.addCylinderY(0.78f, 1.76f, -0.04f, 0.19f, 0.13f, 1.38f, 12, 0.21f, 0.55f, 0.21f)
            b.addSmoothEllipsoid(0.78f, 3.14f, -0.04f, 0.13f, 0.20f, 0.13f, 10, 5, 0.27f, 0.62f, 0.24f, 0.17f, 0.44f, 0.17f)
            // Small sunlit back arm for fuller 360-degree silhouette
            b.addSmoothEllipsoid(0.06f, 2.86f, -0.44f, 0.17f, 0.18f, 0.34f, 10, 5, 0.23f, 0.57f, 0.22f, 0.16f, 0.43f, 0.16f)
            b.addCylinderY(0.06f, 2.86f, -0.66f, 0.15f, 0.11f, 0.92f, 10, 0.22f, 0.55f, 0.22f)
            b.addSmoothEllipsoid(0.06f, 3.78f, -0.66f, 0.11f, 0.15f, 0.11f, 8, 4, 0.28f, 0.62f, 0.25f, 0.17f, 0.44f, 0.17f)
            map[PropKind.CACTUS_SAGUARO] = b.build()
        }

        run {
            // Layered Prickly Pear (Nopal) cluster with warm desert tuna buds
            val b = LowPolyBuilder()
            b.addSmoothEllipsoid(0f, 0.48f, 0f, 0.36f, 0.50f, 0.14f, 12, 7, 0.28f, 0.62f, 0.26f, 0.16f, 0.42f, 0.16f)
            b.addSmoothEllipsoid(-0.34f, 0.96f, 0.06f, 0.26f, 0.39f, 0.12f, 10, 6, 0.30f, 0.65f, 0.28f, 0.18f, 0.46f, 0.18f)
            b.addSmoothEllipsoid(0.32f, 1.02f, -0.05f, 0.24f, 0.37f, 0.12f, 10, 6, 0.26f, 0.59f, 0.25f, 0.16f, 0.42f, 0.16f)
            b.addSmoothEllipsoid(0.04f, 1.24f, 0.10f, 0.20f, 0.30f, 0.10f, 8, 5, 0.31f, 0.66f, 0.29f, 0.18f, 0.45f, 0.17f)
            b.addSmoothEllipsoid(-0.56f, 0.72f, -0.10f, 0.20f, 0.28f, 0.10f, 8, 5, 0.27f, 0.60f, 0.26f, 0.17f, 0.43f, 0.17f)
            // Subtle magenta-crimson prickly pear fruits
            b.addSmoothEllipsoid(-0.42f, 1.34f, 0.06f, 0.07f, 0.09f, 0.07f, 6, 4, 0.76f, 0.22f, 0.30f, 0.52f, 0.14f, 0.20f)
            b.addSmoothEllipsoid(0.36f, 1.38f, -0.04f, 0.07f, 0.09f, 0.07f, 6, 4, 0.80f, 0.24f, 0.32f, 0.56f, 0.15f, 0.21f)
            map[PropKind.CACTUS_NOPAL] = b.build()
        }

        run {
            // Lush 5-tier Sierra Madre Pine / Oyamel with flared root base & sunlit needle tips
            val b = LowPolyBuilder()
            b.addCylinderY(0f, 0f, 0f, 0.42f, 0.26f, 0.55f, 12, 0.34f, 0.22f, 0.12f)
            b.addCylinderY(0f, 0.45f, 0f, 0.26f, 0.14f, 2.2f, 12, 0.38f, 0.24f, 0.13f)
            b.addCylinderY(0f, 1.25f, 0f, 2.15f, 0.36f, 2.1f, 16, 0.09f, 0.31f, 0.14f)
            b.addCylinderY(0f, 2.25f, 0f, 1.82f, 0.28f, 2.0f, 16, 0.11f, 0.37f, 0.16f)
            b.addCylinderY(0f, 3.25f, 0f, 1.46f, 0.22f, 1.9f, 16, 0.13f, 0.43f, 0.18f)
            b.addCylinderY(0f, 4.20f, 0f, 1.08f, 0.14f, 1.8f, 16, 0.16f, 0.49f, 0.20f)
            b.addCylinderY(0f, 5.10f, 0f, 0.68f, 0.06f, 1.55f, 14, 0.20f, 0.56f, 0.22f)
            b.addSmoothEllipsoid(0f, 6.45f, 0f, 0.20f, 0.48f, 0.20f, 10, 5, 0.22f, 0.58f, 0.24f, 0.13f, 0.40f, 0.17f)
            // Soft outer bough clusters around lower tiers to break cone uniformity
            for (i in 0 until 6) {
                val ang = i * (2f * Math.PI.toFloat() / 6f)
                b.addSmoothEllipsoid(cos(ang) * 1.42f, 1.65f, sin(ang) * 1.42f, 0.72f, 0.36f, 0.68f, 8, 4, 0.13f, 0.40f, 0.17f, 0.08f, 0.26f, 0.11f)
            }
            map[PropKind.PINE_TREE] = b.build()
        }

        run {
            // Segmented curved tropical Palm Tree with coconut cluster & 10 arched 3-segment fronds
            val b = LowPolyBuilder()
            b.addCylinderY(0f, 0f, 0f, 0.34f, 0.25f, 0.9f, 12, 0.42f, 0.30f, 0.18f)
            b.addCylinderY(0.06f, 0.85f, 0.04f, 0.25f, 0.21f, 1.55f, 12, 0.46f, 0.33f, 0.20f)
            b.addCylinderY(0.14f, 2.35f, 0.08f, 0.21f, 0.17f, 1.60f, 12, 0.48f, 0.35f, 0.22f)
            b.addCylinderY(0.18f, 3.90f, 0.08f, 0.17f, 0.14f, 1.65f, 12, 0.44f, 0.32f, 0.19f)
            // Coconut cluster beneath crown
            b.addSmoothEllipsoid(0.32f, 5.20f, 0.18f, 0.16f, 0.14f, 0.16f, 8, 4, 0.36f, 0.24f, 0.12f, 0.24f, 0.15f, 0.08f)
            b.addSmoothEllipsoid(0.04f, 5.18f, 0.22f, 0.15f, 0.14f, 0.15f, 8, 4, 0.38f, 0.26f, 0.13f, 0.26f, 0.16f, 0.08f)
            b.addSmoothEllipsoid(0.18f, 5.16f, -0.08f, 0.15f, 0.14f, 0.15f, 8, 4, 0.35f, 0.23f, 0.12f, 0.23f, 0.14f, 0.07f)
            for (i in 0 until 10) {
                val ang = i * (2f * Math.PI.toFloat() / 10f)
                val high = (i % 2 == 0)
                val yLift = if (high) 0.32f else -0.05f
                val cx = 0.18f
                val cz = 0.08f
                b.addSmoothEllipsoid(cx + cos(ang) * 0.92f, 5.56f + yLift, cz + sin(ang) * 0.92f, 1.05f, 0.15f, 0.32f, 8, 4, 0.20f, 0.64f, 0.24f, 0.10f, 0.38f, 0.13f)
                b.addSmoothEllipsoid(cx + cos(ang) * 1.92f, 5.20f + yLift * 0.7f, cz + sin(ang) * 1.92f, 0.82f, 0.13f, 0.28f, 8, 4, 0.18f, 0.60f, 0.22f, 0.09f, 0.36f, 0.12f)
                b.addSmoothEllipsoid(cx + cos(ang) * 2.68f, 4.62f + yLift * 0.4f, cz + sin(ang) * 2.68f, 0.56f, 0.10f, 0.22f, 6, 3, 0.16f, 0.55f, 0.20f, 0.08f, 0.33f, 0.11f)
            }
            map[PropKind.PALM_TREE] = b.build()
        }

        // Broad leafy Mexican Oak / Mesquite tree with root buttresses, branching boughs & 8-lobe sunlit canopy
        run {
            val b = LowPolyBuilder()
            b.addCylinderY(0f, 0f, 0f, 0.50f, 0.32f, 0.65f, 12, 0.31f, 0.20f, 0.11f)
            b.addCylinderY(0f, 0.55f, 0f, 0.33f, 0.22f, 2.55f, 12, 0.35f, 0.23f, 0.13f)
            // Visible main limbs reaching into crown
            b.addSmoothEllipsoid(-0.82f, 2.85f, 0.42f, 0.72f, 0.16f, 0.16f, 8, 4, 0.34f, 0.22f, 0.12f, 0.24f, 0.15f, 0.08f)
            b.addSmoothEllipsoid(0.76f, 2.95f, -0.38f, 0.68f, 0.15f, 0.15f, 8, 4, 0.34f, 0.22f, 0.12f, 0.24f, 0.15f, 0.08f)
            // Rich layered canopy clusters (deep shadow undersides, bright olive-emerald sunlit crowns)
            b.addSmoothEllipsoid(0f, 4.10f, 0f, 2.65f, 1.55f, 2.55f, 14, 7, 0.17f, 0.49f, 0.16f, 0.08f, 0.26f, 0.10f)
            b.addSmoothEllipsoid(-1.55f, 3.55f, 0.90f, 1.72f, 1.18f, 1.60f, 12, 6, 0.19f, 0.52f, 0.18f, 0.09f, 0.28f, 0.11f)
            b.addSmoothEllipsoid(1.48f, 3.70f, -0.82f, 1.66f, 1.24f, 1.55f, 12, 6, 0.15f, 0.45f, 0.15f, 0.08f, 0.25f, 0.10f)
            b.addSmoothEllipsoid(-1.12f, 3.82f, -1.18f, 1.48f, 1.10f, 1.42f, 10, 5, 0.18f, 0.50f, 0.17f, 0.09f, 0.27f, 0.10f)
            b.addSmoothEllipsoid(1.25f, 3.48f, 1.05f, 1.50f, 1.05f, 1.38f, 10, 5, 0.20f, 0.53f, 0.18f, 0.10f, 0.29f, 0.11f)
            b.addSmoothEllipsoid(0.32f, 5.18f, 0.24f, 1.62f, 1.08f, 1.52f, 12, 6, 0.23f, 0.59f, 0.20f, 0.11f, 0.34f, 0.12f)
            b.addSmoothEllipsoid(-0.55f, 4.92f, -0.45f, 1.28f, 0.92f, 1.22f, 10, 5, 0.22f, 0.57f, 0.19f, 0.10f, 0.32f, 0.12f)
            map[PropKind.OAK_TREE] = b.build()
        }

        // Dense organic huizache / chaparral shrub cluster with warm sunlit tips & wildflower flecks
        run {
            val b = LowPolyBuilder()
            b.addSmoothEllipsoid(0f, 0.62f, 0f, 1.22f, 0.76f, 1.12f, 12, 6, 0.19f, 0.48f, 0.16f, 0.09f, 0.25f, 0.09f)
            b.addSmoothEllipsoid(-0.88f, 0.46f, 0.44f, 0.84f, 0.56f, 0.78f, 10, 5, 0.22f, 0.52f, 0.18f, 0.10f, 0.28f, 0.10f)
            b.addSmoothEllipsoid(0.82f, 0.52f, -0.38f, 0.80f, 0.58f, 0.74f, 10, 5, 0.17f, 0.45f, 0.15f, 0.09f, 0.24f, 0.09f)
            b.addSmoothEllipsoid(0.28f, 0.96f, 0.32f, 0.62f, 0.44f, 0.58f, 8, 4, 0.25f, 0.56f, 0.20f, 0.12f, 0.32f, 0.11f)
            b.addSmoothEllipsoid(-0.42f, 0.88f, -0.34f, 0.56f, 0.40f, 0.54f, 8, 4, 0.23f, 0.54f, 0.19f, 0.11f, 0.30f, 0.11f)
            // Subtle warm yellow huizache blossoms
            b.addSmoothEllipsoid(0.26f, 1.32f, 0.28f, 0.14f, 0.10f, 0.14f, 6, 3, 0.88f, 0.74f, 0.18f, 0.62f, 0.48f, 0.10f)
            b.addSmoothEllipsoid(-0.62f, 0.94f, 0.42f, 0.12f, 0.09f, 0.12f, 6, 3, 0.90f, 0.76f, 0.20f, 0.64f, 0.50f, 0.12f)
            map[PropKind.BUSH_SHRUB] = b.build()
        }

        // Iconic dense blue-green Mexican Agave / Maguey rosette (Tequila/Bajío signature plant)
        run {
            val b = LowPolyBuilder()
            b.addSmoothEllipsoid(0f, 0.28f, 0f, 0.44f, 0.36f, 0.44f, 10, 5, 0.18f, 0.44f, 0.42f, 0.10f, 0.26f, 0.26f)
            for (i in 0 until 12) {
                val ang = i * (2f * Math.PI.toFloat() / 12f)
                val px = cos(ang) * 0.84f
                val pz = sin(ang) * 0.84f
                b.addSmoothEllipsoid(px, 0.46f, pz, 0.72f, 0.15f, 0.20f, 8, 4, 0.23f, 0.55f, 0.50f, 0.12f, 0.33f, 0.31f)
            }
            for (i in 0 until 7) {
                val ang = i * (2f * Math.PI.toFloat() / 7f) + 0.26f
                val px = cos(ang) * 0.52f
                val pz = sin(ang) * 0.52f
                b.addSmoothEllipsoid(px, 0.78f, pz, 0.50f, 0.22f, 0.16f, 8, 4, 0.26f, 0.60f, 0.54f, 0.14f, 0.36f, 0.34f)
            }
            b.addSmoothEllipsoid(0f, 0.92f, 0f, 0.14f, 0.42f, 0.14f, 6, 4, 0.28f, 0.64f, 0.56f, 0.16f, 0.40f, 0.36f)
            map[PropKind.AGAVE_MAGUEY] = b.build()
        }

        // Lush full roadside grass tuft cluster (9 varied green-to-gold organic blades + base cushion)
        run {
            val b = LowPolyBuilder()
            b.addSmoothEllipsoid(0f, 0.08f, 0f, 0.52f, 0.12f, 0.48f, 8, 4, 0.24f, 0.40f, 0.14f, 0.16f, 0.26f, 0.09f)
            for (i in 0 until 9) {
                val ang = i * (2f * Math.PI.toFloat() / 9f) + (i % 2) * 0.15f
                val rad = 0.14f + (i % 3) * 0.12f
                val bx = cos(ang) * rad
                val bz = sin(ang) * rad
                val h = 0.54f + (i % 4) * 0.14f
                val gr = 0.32f + (i % 3) * 0.10f
                val gg = 0.48f + (i % 3) * 0.06f
                val gb = 0.16f + (i % 2) * 0.05f
                b.addTaperedBox(bx, 0f, bz, 0.18f, 0.06f, 0.18f, 0.05f, h, r = gr, g = gg, b = gb)
            }
            map[PropKind.GRASS_CLUMP] = b.build()
        }

        // Layered weathered terracotta rock & sandstone outcrop with mossy shoulder boulders
        run {
            val b = LowPolyBuilder()
            b.addMountainPeak(0f, 0f, 0f, 5.2f, 4.4f, 18, 0.56f, 0.30f, 0.19f, 0.84f, 0.49f, 0.28f)
            b.addSmoothEllipsoid(2.7f, 1.15f, 1.4f, 2.4f, 1.4f, 2.0f, 12, 6, 0.74f, 0.42f, 0.25f, 0.46f, 0.25f, 0.16f)
            b.addSmoothEllipsoid(-2.4f, 0.82f, -1.2f, 1.9f, 1.05f, 1.7f, 12, 6, 0.68f, 0.40f, 0.24f, 0.42f, 0.24f, 0.15f)
            b.addSmoothEllipsoid(0.6f, 0.58f, -2.5f, 1.55f, 0.78f, 1.4f, 10, 5, 0.62f, 0.38f, 0.24f, 0.38f, 0.22f, 0.14f)
            // Subtle mossy grass cap on lower rock ledge
            b.addSmoothEllipsoid(-2.4f, 1.58f, -1.1f, 1.05f, 0.22f, 0.92f, 8, 4, 0.30f, 0.48f, 0.18f, 0.20f, 0.32f, 0.12f)
            map[PropKind.ROCK_MESA] = b.build()
        }

        // Dramatic high-detail multi-ring Sierra Madre peaks & canyon massifs
        run {
            val b = LowPolyBuilder()
            b.addMountainPeak(0f, 0f, 0f, 26f, 32f, 22, 0.46f, 0.28f, 0.19f, 0.84f, 0.56f, 0.39f)
            b.addMountainPeak(16f, 0f, 11f, 21f, 25f, 20, 0.44f, 0.27f, 0.19f, 0.76f, 0.49f, 0.35f)
            b.addMountainPeak(-15f, 0f, -9f, 19f, 21f, 18, 0.50f, 0.31f, 0.21f, 0.86f, 0.58f, 0.40f)
            b.addMountainPeak(5f, 0f, -16f, 16f, 16f, 16, 0.42f, 0.29f, 0.20f, 0.68f, 0.46f, 0.32f)
            map[PropKind.MOUNTAIN_PEAK] = b.build()
        }

        run {
            val b = LowPolyBuilder()
            b.addCylinderY(0f, 0f, 0f, 0.10f, 0.10f, 3.6f, 5, 0.70f, 0.72f, 0.76f)
            b.addBox(0f, 3.4f, 0f, 2.8f, 1.15f, 0.12f, 0.06f, 0.48f, 0.28f)
            b.addBox(0f, 3.4f, -0.07f, 2.4f, 0.22f, 0.02f, 0.94f, 0.94f, 0.96f)
            map[PropKind.HIGHWAY_SIGN] = b.build()
        }

        run {
            // Detailed Mexican CAPUFE Highway Toll Plaza (multi-lane canopy, booths, IAVE/EFECTIVO headers)
            val b = LowPolyBuilder()
            for (bx in floatArrayOf(-7.8f, 0f, 7.8f)) {
                b.addBox(bx, 0.16f, 0f, 1.8f, 0.32f, 8.2f, 0.96f, 0.76f, 0.10f) // Yellow island nose
                b.addTaperedBox(bx, 0.32f, 0f, 1.5f, 4.0f, 1.35f, 3.6f, 5.2f, r = 0.90f, g = 0.92f, b = 0.95f)
                b.addBox(bx, 2.15f, -1.85f, 1.25f, 1.45f, 0.10f, 0.16f, 0.30f, 0.44f) // Booth glass front
                b.addBox(bx, 2.15f, 1.85f, 1.25f, 1.45f, 0.10f, 0.16f, 0.30f, 0.44f) // Booth glass rear
            }
            b.addTaperedBox(0f, 5.45f, 0f, 19.6f, 6.2f, 18.8f, 5.6f, 1.35f, r = 0.06f, g = 0.46f, b = 0.28f)
            b.addBox(0f, 6.18f, 0f, 19.8f, 0.32f, 6.2f, 0.96f, 0.65f, 0.10f)
            // Illuminated lane signs (IAVE blue left, EFECTIVO green/amber right)
            b.addBox(-3.9f, 5.25f, 3.12f, 2.4f, 0.68f, 0.12f, 0.08f, 0.44f, 0.92f)
            b.addBox(3.9f, 5.25f, 3.12f, 2.4f, 0.68f, 0.12f, 0.96f, 0.72f, 0.12f)
            b.addBox(-3.9f, 5.25f, -3.12f, 2.4f, 0.68f, 0.12f, 0.08f, 0.44f, 0.92f)
            b.addBox(3.9f, 5.25f, -3.12f, 2.4f, 0.68f, 0.12f, 0.96f, 0.72f, 0.12f)
            map[PropKind.TOLL_BOOTH] = b.build()
        }

        run {
            val b = LowPolyBuilder()
            b.addBox(0f, 1.8f, 0f, 6.2f, 3.6f, 5.2f, 0.92f, 0.68f, 0.40f)
            b.addBox(0f, 0.38f, 0f, 6.32f, 0.76f, 5.32f, 0.72f, 0.28f, 0.19f)
            b.addTaperedBox(0f, 3.6f, 0f, 6.7f, 5.7f, 6.2f, 5.2f, 0.38f, r = 0.68f, g = 0.27f, b = 0.17f)
            b.addBox(0f, 1.15f, 2.63f, 1.15f, 2.15f, 0.08f, 0.34f, 0.20f, 0.11f)
            b.addBox(-1.85f, 1.95f, 2.63f, 1.05f, 0.95f, 0.08f, 0.18f, 0.28f, 0.38f)
            b.addBox(1.85f, 1.95f, 2.63f, 1.05f, 0.95f, 0.08f, 0.18f, 0.28f, 0.38f)
            b.addCylinderY(1.6f, 3.98f, -1.0f, 0.55f, 0.55f, 1.05f, 6, 0.15f, 0.16f, 0.18f)
            map[PropKind.MEXICAN_HOUSE] = b.build()
        }

        run {
            val b = LowPolyBuilder()
            b.addBox(0f, 2.1f, 0f, 9.0f, 4.2f, 6.4f, 0.80f, 0.58f, 0.38f)
            b.addTaperedBox(0f, 4.2f, 0f, 9.6f, 6.9f, 1.2f, 6.6f, 2.1f, r = 0.66f, g = 0.25f, b = 0.16f)
            b.addBox(0f, 1.55f, 3.24f, 2.8f, 3.1f, 0.10f, 0.36f, 0.22f, 0.12f)
            b.addBox(-5.8f, 0.75f, 5.2f, 4.2f, 0.18f, 0.14f, 0.45f, 0.30f, 0.18f)
            b.addBox(5.8f, 0.75f, 5.2f, 4.2f, 0.18f, 0.14f, 0.45f, 0.30f, 0.18f)
            b.addCylinderY(-5.8f, 0f, 2.0f, 1.15f, 1.10f, 4.8f, 6, 0.64f, 0.66f, 0.70f)
            map[PropKind.RANCH_BARN] = b.build()
        }

        run {
            val b = LowPolyBuilder()
            b.addBox(0f, 3.2f, 0f, 7.2f, 6.4f, 11.0f, 0.95f, 0.89f, 0.78f)
            b.addBox(0f, 1.65f, 5.54f, 2.2f, 3.3f, 0.12f, 0.34f, 0.19f, 0.10f)
            for (tx in listOf(-2.5f, 2.5f)) {
                b.addBox(tx, 5.2f, 4.6f, 2.0f, 10.4f, 2.0f, 0.92f, 0.84f, 0.70f)
                b.addSmoothEllipsoid(tx, 10.8f, 4.6f, 1.05f, 1.35f, 1.05f, 14, 6, 0.88f, 0.54f, 0.16f, 0.66f, 0.36f, 0.10f)
            }
            b.addSmoothEllipsoid(0f, 6.8f, -2.5f, 2.3f, 2.1f, 2.3f, 18, 8, 0.92f, 0.60f, 0.16f, 0.72f, 0.42f, 0.10f)
            map[PropKind.PUEBLO_CHURCH] = b.build()
        }

        // Ranch livestock corral with wooden fences, water trough, hay bales & shade roof
        run {
            val b = LowPolyBuilder()
            // Wooden perimeter fence
            for (fx in floatArrayOf(-5.5f, 0f, 5.5f)) {
                b.addBox(fx, 0.75f, -4.5f, 0.22f, 1.5f, 0.22f, 0.46f, 0.31f, 0.18f)
                b.addBox(fx, 0.75f, 4.5f, 0.22f, 1.5f, 0.22f, 0.46f, 0.31f, 0.18f)
            }
            for (ry in floatArrayOf(0.55f, 1.10f)) {
                b.addBox(0f, ry, -4.5f, 11.2f, 0.12f, 0.10f, 0.52f, 0.35f, 0.20f)
                b.addBox(0f, ry, 4.5f, 11.2f, 0.12f, 0.10f, 0.52f, 0.35f, 0.20f)
                b.addBox(-5.5f, ry, 0f, 0.10f, 0.12f, 9.2f, 0.52f, 0.35f, 0.20f)
                b.addBox(5.5f, ry, 0f, 0.10f, 0.12f, 9.2f, 0.52f, 0.35f, 0.20f)
            }
            // Shade canopy + hay bales + water trough
            b.addBox(-2.2f, 2.8f, -1.8f, 5.2f, 0.16f, 4.2f, 0.62f, 0.64f, 0.68f)
            b.addCylinderY(-4.4f, 0f, -3.5f, 0.12f, 0.12f, 2.8f, 6, 0.36f, 0.38f, 0.42f)
            b.addCylinderY(0f, 0f, -3.5f, 0.12f, 0.12f, 2.8f, 6, 0.36f, 0.38f, 0.42f)
            b.addBox(2.8f, 0.42f, 1.8f, 2.2f, 0.78f, 1.1f, 0.84f, 0.70f, 0.30f) // Hay bale
            b.addBox(2.8f, 0.42f, 3.0f, 2.2f, 0.78f, 1.1f, 0.80f, 0.66f, 0.28f) // Hay bale 2
            b.addBox(-2.6f, 0.45f, 2.2f, 2.6f, 0.62f, 0.95f, 0.52f, 0.56f, 0.62f) // Water trough
            b.addBox(-2.6f, 0.74f, 2.2f, 2.4f, 0.08f, 0.80f, 0.14f, 0.54f, 0.72f) // Water
            map[PropKind.RANCH_CORRAL] = b.build()
        }

        // Multi-story Mexican urban building (apartments / offices / balconies / rooftop tinaco)
        run {
            val b = LowPolyBuilder()
            b.addBox(0f, 5.2f, 0f, 10.6f, 10.4f, 9.2f, 0.86f, 0.80f, 0.70f)
            b.addBox(0f, 1.4f, 0f, 10.9f, 2.8f, 9.5f, 0.74f, 0.34f, 0.24f) // Ground commercial facade
            b.addBox(0f, 2.88f, 4.95f, 10.6f, 0.20f, 1.15f, 0.12f, 0.46f, 0.74f) // Awning
            for (floorY in floatArrayOf(4.6f, 7.6f)) {
                for (wx in floatArrayOf(-3.2f, 0f, 3.2f)) {
                    b.addBox(wx, floorY, 4.66f, 1.9f, 1.45f, 0.10f, 0.16f, 0.26f, 0.36f)
                    b.addBox(wx, floorY - 0.82f, 4.86f, 2.2f, 0.22f, 0.56f, 0.76f, 0.74f, 0.70f) // Balcony
                }
            }
            b.addBox(0f, 10.65f, 0f, 11.0f, 0.52f, 9.6f, 0.58f, 0.56f, 0.54f) // Parapet
            b.addCylinderY(-2.8f, 10.9f, -1.5f, 0.75f, 0.75f, 1.45f, 10, 0.14f, 0.16f, 0.18f) // Tinaco
            b.addBox(2.2f, 11.4f, 0.8f, 2.2f, 1.1f, 2.0f, 0.72f, 0.74f, 0.78f) // AC unit
            map[PropKind.CITY_BUILDING] = b.build()
        }

        // Mexican street-level storefront (tiendita / farmacia / refaccionaria / taller)
        run {
            val b = LowPolyBuilder()
            b.addBox(0f, 2.2f, 0f, 8.8f, 4.4f, 6.8f, 0.92f, 0.88f, 0.78f)
            b.addBox(0f, 3.75f, 3.46f, 8.9f, 0.92f, 0.18f, 0.88f, 0.24f, 0.18f) // Sign band
            b.addBox(0f, 2.75f, 3.92f, 8.6f, 0.18f, 1.15f, 0.08f, 0.56f, 0.30f) // Striped awning
            b.addBox(-2.1f, 1.55f, 3.46f, 2.6f, 1.85f, 0.10f, 0.18f, 0.30f, 0.42f) // Shop window
            b.addBox(2.0f, 1.35f, 3.46f, 1.9f, 2.35f, 0.10f, 0.24f, 0.34f, 0.46f) // Roll-up/door
            b.addBox(0f, 4.55f, 0f, 9.2f, 0.35f, 7.2f, 0.62f, 0.60f, 0.58f)
            b.addCylinderY(2.2f, 4.72f, -1.6f, 0.62f, 0.62f, 1.15f, 8, 0.15f, 0.16f, 0.18f)
            map[PropKind.CITY_STOREFRONT] = b.build()
        }

        // Highway / city avenue street lamp pole
        run {
            val b = LowPolyBuilder()
            b.addCylinderY(0f, 0f, 0f, 0.16f, 0.11f, 8.4f, 8, 0.46f, 0.49f, 0.54f)
            b.addBox(0.95f, 8.32f, 0f, 2.1f, 0.12f, 0.12f, 0.46f, 0.49f, 0.54f)
            b.addBox(1.88f, 8.20f, 0f, 0.62f, 0.18f, 0.34f, 0.98f, 0.90f, 0.62f)
            map[PropKind.STREET_LAMP] = b.build()
        }

        run {
            // ENLARGED TRUE 1:1 Mexican Pull-Through Diesel Truck Stop ("Gasolinera Parador Amplia")
            // Placed at RIGHT side lat=31.0m; local +X = +22.5m meets highway right edge +8.5m!
            val b = LowPolyBuilder()
            // 1. Massive pull-through concrete apron (46.0m wide x 88.0m long) + yellow/black highway curbs
            b.addBox(-0.5f, 0.04f, 0f, 46.0f, 0.10f, 88.0f, 0.55f, 0.56f, 0.59f)
            for (i in 0 until 10) {
                val cz = -40.5f + i * 2.2f
                val isY = i % 2 == 0
                b.addBox(22.1f, 0.14f, cz, 0.38f, 0.22f, 2.1f, if (isY) 0.96f else 0.14f, if (isY) 0.78f else 0.15f, if (isY) 0.10f else 0.17f)
                b.addBox(22.1f, 0.14f, -cz, 0.38f, 0.22f, 2.1f, if (isY) 0.96f else 0.14f, if (isY) 0.78f else 0.15f, if (isY) 0.10f else 0.17f)
            }
            // Pull-through yellow guide lane stripes (3 generous wide lanes for semis & doubles!)
            for (lx in floatArrayOf(17.5f, 6.2f, -5.8f, -13.5f)) {
                b.addBox(lx, 0.11f, 0f, 0.22f, 0.03f, 64.0f, 0.96f, 0.78f, 0.12f)
            }
            // Semi-truck parking stalls at north & south ends of forecourt
            for (pz in floatArrayOf(-36.5f, -30.5f, 30.5f, 36.5f)) {
                b.addBox(-7.5f, 0.11f, pz, 14.5f, 0.03f, 0.20f, 0.95f, 0.95f, 0.97f)
            }
            // 2. Massive HIGH-CLEARANCE overhead canopy (6.8m clear height so tall reefers & excavators clear easily!)
            b.addBox(3.8f, 6.85f, 0f, 29.5f, 0.30f, 40.0f, 0.15f, 0.17f, 0.21f)
            b.addTaperedBox(3.8f, 7.15f, 0f, 30.0f, 40.5f, 29.2f, 39.8f, 1.25f, r = 0.95f, g = 0.96f, b = 0.98f)
            b.addBox(3.8f, 7.52f, 0f, 30.2f, 0.45f, 40.8f, 0.05f, 0.56f, 0.29f)
            b.addBox(3.8f, 8.05f, 0f, 30.2f, 0.28f, 40.8f, 0.88f, 0.16f, 0.16f)
            // Bright LED ceiling fixtures under canopy
            for (lz in floatArrayOf(-14.0f, -4.6f, 4.6f, 14.0f)) {
                for (lx in floatArrayOf(13.0f, 3.6f, -6.5f)) {
                    b.addBox(lx, 6.68f, lz, 1.5f, 0.05f, 2.6f, 0.98f, 0.98f, 0.94f)
                }
            }
            // 3. Two Long Pull-Through Pump Islands (local x = +9.5 cars/pickups, local x = -2.2 heavy diesel @ world lat=33.2m!)
            for (ix in floatArrayOf(9.5f, -2.2f)) {
                b.addBox(ix, 0.20f, 0f, 1.65f, 0.24f, 28.0f, 0.72f, 0.74f, 0.78f)
                for (cz in floatArrayOf(-12.2f, 0f, 12.2f)) {
                    b.addBox(ix, 3.50f, cz, 0.58f, 6.85f, 0.58f, 0.90f, 0.91f, 0.93f)
                    b.addBox(ix, 0.80f, cz, 0.66f, 1.40f, 0.66f, 0.05f, 0.54f, 0.28f)
                    b.addCylinderY(ix, 0.10f, cz + 0.98f, 0.13f, 0.13f, 1.15f, 8, 0.96f, 0.76f, 0.08f)
                    b.addCylinderY(ix, 0.10f, cz - 0.98f, 0.13f, 0.13f, 1.15f, 8, 0.96f, 0.76f, 0.08f)
                }
                for (pz in floatArrayOf(-8.0f, -4.0f, 4.0f, 8.0f)) {
                    b.addBox(ix, 1.24f, pz, 0.96f, 1.98f, 0.72f, 0.94f, 0.95f, 0.96f)
                    b.addBox(ix, 2.12f, pz, 1.02f, 0.30f, 0.78f, 0.06f, 0.54f, 0.28f)
                    b.addBox(ix - 0.50f, 1.64f, pz, 0.04f, 0.42f, 0.50f, 0.08f, 0.12f, 0.16f)
                    b.addBox(ix + 0.50f, 1.64f, pz, 0.04f, 0.42f, 0.50f, 0.08f, 0.12f, 0.16f)
                    b.addBox(ix - 0.52f, 1.68f, pz, 0.02f, 0.12f, 0.32f, 0.18f, 0.98f, 0.48f)
                    b.addBox(ix + 0.52f, 1.68f, pz, 0.02f, 0.12f, 0.32f, 0.18f, 0.98f, 0.48f)
                    b.addBox(ix, 1.18f, pz + 0.38f, 0.24f, 0.56f, 0.09f, 0.10f, 0.11f, 0.13f)
                    b.addBox(ix, 1.18f, pz - 0.38f, 0.24f, 0.56f, 0.09f, 0.88f, 0.20f, 0.18f)
                }
                b.addBox(ix, 0.68f, -1.8f, 0.55f, 0.82f, 0.50f, 0.18f, 0.20f, 0.24f)
            }
            // 4. Air / Water Service Tower & tall illuminated Price Totem Pylon on highway edge
            b.addBox(18.5f, 0.92f, 22.0f, 0.58f, 1.72f, 0.46f, 0.08f, 0.48f, 0.84f)
            b.addBox(20.6f, 0.55f, -34.0f, 2.2f, 1.0f, 0.92f, 0.34f, 0.36f, 0.40f)
            b.addBox(20.6f, 5.55f, -34.0f, 2.4f, 9.8f, 0.72f, 0.95f, 0.96f, 0.98f)
            b.addBox(20.6f, 9.65f, -34.0f, 2.52f, 1.35f, 0.76f, 0.05f, 0.56f, 0.29f)
            b.addBox(20.6f, 7.65f, -34.0f, 2.46f, 1.12f, 0.74f, 0.10f, 0.12f, 0.15f)
            b.addBox(20.6f, 6.00f, -34.0f, 2.46f, 1.12f, 0.74f, 0.88f, 0.16f, 0.16f)
            b.addBox(20.6f, 4.35f, -34.0f, 2.46f, 1.12f, 0.74f, 0.06f, 0.58f, 0.30f)
            // 5. Large Full-Scale Truck Stop Convenience Store / Restaurant / Restrooms behind wide diesel lanes
            b.addBox(-19.0f, 2.45f, 0f, 8.6f, 4.8f, 28.0f, 0.92f, 0.90f, 0.85f)
            b.addBox(-19.0f, 4.92f, 0f, 9.0f, 0.48f, 28.5f, 0.86f, 0.18f, 0.16f)
            b.addBox(-19.0f, 5.34f, 0f, 9.0f, 0.32f, 28.5f, 0.96f, 0.72f, 0.12f)
            b.addBox(-14.65f, 2.05f, 0f, 0.12f, 2.65f, 18.0f, 0.18f, 0.30f, 0.42f)
            b.addBox(-14.60f, 1.50f, 0f, 0.16f, 2.55f, 2.8f, 0.84f, 0.88f, 0.92f)
            b.addBox(-13.85f, 3.65f, 0f, 1.65f, 0.18f, 28.0f, 0.08f, 0.52f, 0.28f)
            b.addBox(-19.0f, 5.82f, -6.5f, 1.8f, 0.78f, 2.2f, 0.72f, 0.75f, 0.78f)
            b.addBox(-19.0f, 5.82f, 6.5f, 1.6f, 0.72f, 1.9f, 0.72f, 0.75f, 0.78f)
            map[PropKind.GAS_STATION] = b.build()
        }

        run {
            // ENLARGED TRUE 1:1 Mexican Industrial Freight Hub ("CEDIS / Refinería / Parque Industrial Amplio")
            // Placed at RIGHT side lat=48.0m; local +X = +39.5m meets highway right edge at laneOffset +8.5m!
            val b = LowPolyBuilder()
            // 1. Huge reinforced concrete truck maneuvering yard (76m wide x 108m long!)
            b.addBox(1.5f, 0.05f, 0f, 76.0f, 0.10f, 108.0f, 0.53f, 0.54f, 0.57f)
            // Painted yellow full-size 53' trailer backing / docking bay stripes in front of 8 docks
            for (bz in floatArrayOf(-38.5f, -27.5f, -16.5f, -5.5f, 5.5f, 16.5f, 27.5f, 38.5f)) {
                b.addBox(4.5f, 0.12f, bz - 2.3f, 24.0f, 0.02f, 0.22f, 0.96f, 0.78f, 0.10f)
                b.addBox(4.5f, 0.12f, bz + 2.3f, 24.0f, 0.02f, 0.22f, 0.96f, 0.78f, 0.10f)
            }
            // 2. Massive 1:1 corrugated steel logistics warehouse (22m deep x 11.8m tall x 92m long!)
            b.addBox(-21.5f, 5.90f, 0f, 22.0f, 11.8f, 92.0f, 0.80f, 0.82f, 0.86f)
            b.addBox(-21.5f, 1.30f, 0f, 22.4f, 2.6f, 92.4f, 0.46f, 0.48f, 0.52f)
            b.addTaperedBox(-21.5f, 11.8f, 0f, 23.0f, 93.0f, 20.6f, 91.0f, 1.45f, r = 0.54f, g = 0.58f, b = 0.64f)
            b.addBox(-10.45f, 9.85f, 0f, 0.35f, 2.1f, 92.0f, 0.10f, 0.36f, 0.68f)
            b.addBox(-10.36f, 8.60f, 0f, 0.36f, 0.42f, 92.0f, 0.96f, 0.66f, 0.10f)
            // 3. Eight full-scale semi-trailer loading docks facing +X
            for (dz in floatArrayOf(-38.5f, -27.5f, -16.5f, -5.5f, 5.5f, 16.5f, 27.5f, 38.5f)) {
                b.addBox(-10.42f, 3.15f, dz, 0.24f, 4.20f, 3.4f, 0.22f, 0.25f, 0.30f)
                b.addBox(-10.26f, 3.15f, dz, 0.24f, 4.45f, 3.85f, 0.10f, 0.12f, 0.15f)
                b.addBox(-9.65f, 5.55f, dz, 1.85f, 0.26f, 4.6f, 0.18f, 0.28f, 0.44f)
                b.addBox(-10.05f, 1.15f, dz - 1.85f, 0.36f, 0.55f, 0.34f, 0.08f, 0.09f, 0.11f)
                b.addBox(-10.05f, 1.15f, dz + 1.85f, 0.36f, 0.55f, 0.34f, 0.08f, 0.09f, 0.11f)
                b.addBox(-10.24f, 4.95f, dz - 2.25f, 0.16f, 0.30f, 0.16f, 0.18f, 0.95f, 0.42f)
            }
            // 4. Three giant cylindrical storage silos on north end
            for (sx in floatArrayOf(-26.0f, -17.0f, -8.0f)) {
                b.addCylinderY(sx, 0.05f, -49.5f, 4.0f, 4.0f, 16.2f, 16, 0.86f, 0.88f, 0.92f)
                b.addBox(sx, 12.6f, -49.5f, 8.2f, 0.65f, 8.2f, 0.10f, 0.38f, 0.70f)
                b.addSmoothEllipsoid(sx, 16.3f, -49.5f, 4.0f, 1.6f, 4.0f, 14, 5, 0.80f, 0.83f, 0.88f, 0.62f, 0.66f, 0.72f)
            }
            // 5. Perimeter masonry walls with HUGE 28m open truck gate + Caseta guardhouse
            b.addBox(38.0f, 1.45f, -34.0f, 0.65f, 2.90f, 40.0f, 0.76f, 0.74f, 0.70f)
            b.addBox(38.0f, 1.45f, 34.0f, 0.65f, 2.90f, 40.0f, 0.76f, 0.74f, 0.70f)
            b.addBox(1.5f, 1.45f, -53.5f, 76.0f, 2.90f, 0.65f, 0.76f, 0.74f, 0.70f)
            b.addBox(1.5f, 1.45f, 53.5f, 76.0f, 2.90f, 0.65f, 0.76f, 0.74f, 0.70f)
            b.addBox(35.2f, 1.85f, -15.5f, 3.8f, 3.6f, 4.4f, 0.90f, 0.90f, 0.92f)
            b.addBox(35.2f, 3.78f, -15.5f, 4.6f, 0.34f, 5.0f, 0.10f, 0.38f, 0.68f)
            b.addBox(37.15f, 2.05f, -15.5f, 0.12f, 1.35f, 2.6f, 0.18f, 0.32f, 0.46f)
            // 6. Stacked cargo pallets + forklift tucked neatly near far corner
            b.addBox(4.0f, 0.85f, 44.5f, 2.2f, 1.65f, 2.2f, 0.72f, 0.56f, 0.34f)
            b.addBox(6.8f, 0.85f, 44.5f, 2.2f, 1.65f, 2.2f, 0.68f, 0.52f, 0.32f)
            b.addBox(12.2f, 0.90f, 44.0f, 1.45f, 1.10f, 2.45f, 0.96f, 0.70f, 0.10f)
            b.addBox(12.2f, 1.98f, 43.7f, 1.28f, 1.20f, 1.40f, 0.16f, 0.18f, 0.22f)
            // 7. Four tall 13m industrial yard floodlight towers flanking (never blocking!) the 28m open gate
            for (pz in floatArrayOf(-44.0f, -15.5f, 15.5f, 44.0f)) {
                b.addCylinderY(35.4f, 0.05f, pz, 0.22f, 0.15f, 13.0f, 6, 0.52f, 0.55f, 0.60f)
                b.addBox(34.4f, 13.05f, pz, 1.65f, 0.45f, 0.95f, 0.98f, 0.96f, 0.82f)
            }
            map[PropKind.COMPANY_WAREHOUSE] = b.build()
        }

        // Federal highway patrol sedan (white/dark-navy Mexican federal livery + pushbar + lightbar + antennas)
        run {
            val b = LowPolyBuilder()
            b.addTaperedBox(0f, 0.34f, 0f, 1.84f, 4.45f, 1.72f, 4.18f, 0.64f, r = 0.94f, g = 0.95f, b = 0.97f)
            b.addBox(0f, 0.62f, 0f, 1.86f, 0.24f, 2.35f, 0.08f, 0.14f, 0.30f) // Dark navy federal door stripe
            b.addTaperedBox(0f, 0.96f, -0.18f, 1.58f, 2.15f, 1.32f, 1.48f, 0.54f, topDz = -0.10f, r = 0.08f, g = 0.14f, b = 0.30f)
            b.addTaperedBox(0f, 0.98f, 0.80f, 1.44f, 0.10f, 1.28f, 0.08f, 0.46f, topDz = -0.16f, r = 0.14f, g = 0.20f, b = 0.28f)
            b.addBox(0f, 0.50f, 2.28f, 1.15f, 0.42f, 0.18f, 0.12f, 0.13f, 0.15f) // Steel pushbar
            b.addBox(0f, 1.56f, -0.05f, 1.16f, 0.14f, 0.28f, 0.18f, 0.20f, 0.24f) // Lightbar base
            b.addBox(-0.34f, 1.59f, -0.05f, 0.42f, 0.13f, 0.24f, 0.96f, 0.12f, 0.12f) // Red strobe lens
            b.addBox(0.34f, 1.59f, -0.05f, 0.42f, 0.13f, 0.24f, 0.10f, 0.42f, 1.0f) // Blue strobe lens
            b.addCylinderY(0.45f, 1.02f, -1.65f, 0.014f, 0.008f, 0.95f, 5, 0.12f, 0.13f, 0.15f) // Radio whip
            b.addBox(-0.62f, 0.64f, 2.22f, 0.34f, 0.14f, 0.06f, 1.0f, 0.96f, 0.80f)
            b.addBox(0.62f, 0.64f, 2.22f, 0.34f, 0.14f, 0.06f, 1.0f, 0.96f, 0.80f)
            b.addBox(-0.62f, 0.68f, -2.20f, 0.36f, 0.14f, 0.06f, 0.95f, 0.12f, 0.12f)
            b.addBox(0.62f, 0.68f, -2.20f, 0.36f, 0.14f, 0.06f, 0.95f, 0.12f, 0.12f)
            b.addWheelX(-0.88f, 0.36f, 1.32f, 0.24f, 0.36f)
            b.addWheelX(0.88f, 0.36f, 1.32f, 0.24f, 0.36f)
            b.addWheelX(-0.88f, 0.36f, -1.32f, 0.24f, 0.36f)
            b.addWheelX(0.88f, 0.36f, -1.32f, 0.24f, 0.36f)
            map[PropKind.PATROL_CAR] = b.build()
        }

        // Emergency medical ambulance (white/red box + cross emblem + lightbar)
        run {
            val b = LowPolyBuilder()
            b.addTaperedBox(0f, 0.44f, 1.85f, 2.04f, 1.72f, 1.92f, 1.56f, 0.82f, r = 0.96f, g = 0.96f, b = 0.98f)
            b.addTaperedBox(0f, 1.26f, 1.15f, 1.96f, 1.18f, 1.84f, 0.98f, 0.84f, r = 0.96f, g = 0.96f, b = 0.98f)
            b.addBox(0f, 1.62f, 1.72f, 1.68f, 0.62f, 0.08f, 0.14f, 0.22f, 0.30f) // Windshield
            b.addBox(0f, 1.65f, -1.05f, 2.28f, 2.15f, 3.65f, 0.96f, 0.96f, 0.98f) // Patient box
            b.addBox(0f, 1.32f, -1.05f, 2.31f, 0.32f, 3.62f, 0.88f, 0.12f, 0.14f) // Red reflective stripe
            b.addBox(0f, 1.95f, -1.05f, 2.32f, 0.16f, 0.68f, 0.90f, 0.12f, 0.14f) // Red cross H
            b.addBox(0f, 1.95f, -1.05f, 2.32f, 0.68f, 0.16f, 0.90f, 0.12f, 0.14f) // Red cross V
            b.addBox(-0.38f, 2.78f, 0.55f, 0.44f, 0.16f, 0.28f, 0.98f, 0.12f, 0.12f)
            b.addBox(0.38f, 2.78f, 0.55f, 0.44f, 0.16f, 0.28f, 0.98f, 0.12f, 0.12f)
            b.addBox(0f, 0.72f, 2.72f, 1.96f, 0.24f, 0.12f, 0.80f, 0.82f, 0.86f)
            b.addBox(-0.76f, 0.86f, 2.72f, 0.34f, 0.18f, 0.06f, 1.0f, 0.96f, 0.82f)
            b.addBox(0.76f, 0.86f, 2.72f, 0.34f, 0.18f, 0.06f, 1.0f, 0.96f, 0.82f)
            b.addWheelX(-0.98f, 0.44f, 1.75f, 0.30f, 0.44f)
            b.addWheelX(0.98f, 0.44f, 1.75f, 0.30f, 0.44f)
            b.addWheelX(-0.98f, 0.44f, -1.55f, 0.34f, 0.44f)
            b.addWheelX(0.98f, 0.44f, -1.55f, 0.34f, 0.44f)
            map[PropKind.AMBULANCE] = b.build()
        }

        // Yellow heavy flatbed tow truck (grúa) with winch & amber strobe bar
        run {
            val b = LowPolyBuilder()
            b.addTaperedBox(0f, 0.48f, 2.15f, 2.02f, 1.65f, 1.88f, 1.48f, 0.80f, r = 0.95f, g = 0.70f, b = 0.08f)
            b.addTaperedBox(0f, 1.28f, 1.25f, 2.00f, 1.35f, 1.88f, 1.15f, 0.88f, r = 0.95f, g = 0.70f, b = 0.08f)
            b.addBox(0f, 1.66f, 1.90f, 1.70f, 0.60f, 0.08f, 0.15f, 0.22f, 0.30f)
            b.addBox(0f, 2.24f, 1.15f, 1.18f, 0.14f, 0.26f, 1.0f, 0.68f, 0.06f) // Amber lightbar
            b.addBox(0f, 0.98f, -1.55f, 2.28f, 0.22f, 4.95f, 0.20f, 0.22f, 0.26f) // Steel flatbed deck
            b.addBox(0f, 1.72f, 0.82f, 2.22f, 1.28f, 0.14f, 0.24f, 0.26f, 0.30f) // Headache rack
            b.addCylinderZ(0f, 1.22f, 0.40f, 0.76f, 0.16f, 10, 0.45f, 0.48f, 0.52f) // Winch drum
            b.addBox(-1.12f, 1.02f, -1.55f, 0.10f, 0.24f, 4.95f, 0.95f, 0.70f, 0.08f) // Yellow rail L
            b.addBox(1.12f, 1.02f, -1.55f, 0.10f, 0.24f, 4.95f, 0.95f, 0.70f, 0.08f) // Yellow rail R
            b.addWheelX(-0.98f, 0.44f, 1.85f, 0.30f, 0.44f)
            b.addWheelX(0.98f, 0.44f, 1.85f, 0.30f, 0.44f)
            b.addWheelX(-0.98f, 0.44f, -2.05f, 0.34f, 0.44f)
            b.addWheelX(0.98f, 0.44f, -2.05f, 0.34f, 0.44f)
            map[PropKind.TOW_TRUCK] = b.build()
        }

        // Orange traffic cone with white reflective collar
        run {
            val b = LowPolyBuilder()
            b.addBox(0f, 0.04f, 0f, 0.42f, 0.08f, 0.42f, 0.12f, 0.13f, 0.15f)
            b.addCylinderY(0f, 0.08f, 0f, 0.17f, 0.05f, 0.68f, 8, 0.98f, 0.36f, 0.05f)
            b.addCylinderY(0f, 0.38f, 0f, 0.115f, 0.095f, 0.14f, 8, 0.96f, 0.96f, 0.98f)
            map[PropKind.TRAFFIC_CONE] = b.build()
        }

        // Red highway warning triangle
        run {
            val b = LowPolyBuilder()
            b.addBox(0f, 0.04f, 0f, 0.56f, 0.06f, 0.24f, 0.16f, 0.17f, 0.19f)
            b.addTaperedBox(0f, 0.08f, 0f, 0.52f, 0.06f, 0.08f, 0.05f, 0.46f, r = 0.96f, g = 0.14f, b = 0.10f)
            b.addTaperedBox(0f, 0.16f, 0f, 0.30f, 0.08f, 0.05f, 0.06f, 0.26f, r = 0.98f, g = 0.72f, b = 0.14f)
            map[PropKind.WARNING_TRIANGLE] = b.build()
        }

        // Flush road imperfections: pothole, spilled sand, asphalt repair patch, dark oil streak
        run {
            val b = LowPolyBuilder()
            b.addCylinderY(0f, 0.005f, 0f, 1.0f, 0.94f, 0.03f, 12, 0.26f, 0.24f, 0.22f) // Cracked rim
            b.addCylinderY(0f, 0.015f, 0f, 0.76f, 0.72f, 0.028f, 12, 0.08f, 0.08f, 0.09f) // Dark hole pit
            map[PropKind.ROAD_POTHOLE] = b.build()
        }
        run {
            val b = LowPolyBuilder()
            b.addCylinderY(0f, 0.005f, 0f, 1.05f, 0.85f, 0.026f, 12, 0.76f, 0.65f, 0.44f)
            b.addCylinderY(0.32f, 0.010f, 0.20f, 0.55f, 0.40f, 0.022f, 10, 0.82f, 0.72f, 0.50f)
            map[PropKind.ROAD_SAND_SPILL] = b.build()
        }
        run {
            val b = LowPolyBuilder()
            b.addBox(0f, 0.012f, 0f, 1.45f, 0.022f, 2.20f, 0.14f, 0.15f, 0.17f)
            b.addBox(0f, 0.018f, 0f, 1.28f, 0.014f, 1.98f, 0.10f, 0.11f, 0.13f)
            map[PropKind.ROAD_PATCH] = b.build()
        }
        run {
            val b = LowPolyBuilder()
            b.addBox(0f, 0.010f, 0f, 0.52f, 0.018f, 2.45f, 0.06f, 0.06f, 0.07f)
            b.addBox(0.22f, 0.012f, 0.35f, 0.34f, 0.014f, 1.60f, 0.09f, 0.10f, 0.12f)
            map[PropKind.ROAD_OIL_STREAK] = b.build()
        }

        return map
    }

    /**
     * Subdivided flat water plane mesh in local XZ (-0.5..+0.5) scaled per river/lagoon by WaterBody.
     */
    fun buildWaterQuadMesh(): MeshData {
        val b = LowPolyBuilder()
        val nx = 10
        val nz = 18
        for (ix in 0 until nx) {
            val x0 = -0.5f + ix.toFloat() / nx
            val x1 = -0.5f + (ix + 1f) / nx
            for (iz in 0 until nz) {
                val z0 = -0.5f + iz.toFloat() / nz
                val z1 = -0.5f + (iz + 1f) / nz
                b.addSmoothQuad(
                    x0, 0f, z0, 0f, 1f, 0f, 0.08f, 0.42f, 0.58f,
                    x0, 0f, z1, 0f, 1f, 0f, 0.08f, 0.42f, 0.58f,
                    x1, 0f, z1, 0f, 1f, 0f, 0.08f, 0.42f, 0.58f,
                    x1, 0f, z0, 0f, 1f, 0f, 0.08f, 0.42f, 0.58f
                )
            }
        }
        return b.build()
    }

    /**
     * Compact metallic & black rubber Diesel fuel nozzle held by the player while manually refueling.
     */
    fun buildFuelNozzleMesh(): MeshData {
        val b = LowPolyBuilder()
        b.addBox(0f, 0f, 0f, 0.07f, 0.18f, 0.22f, 0.10f, 0.12f, 0.15f) // Grip & trigger guard
        b.addBox(0f, 0.04f, 0.06f, 0.055f, 0.09f, 0.18f, 0.12f, 0.58f, 0.30f) // Green diesel boot
        b.addCylinderZ(0f, 0.06f, 0.15f, 0.42f, 0.022f, 8, 0.80f, 0.83f, 0.88f) // Chrome spout
        b.addBox(0f, -0.10f, -0.04f, 0.045f, 0.08f, 0.06f, 0.18f, 0.20f, 0.23f) // Hose swivel collar
        return b.build()
    }

    /**
     * Pivoting 3D hanging cab pedal (origin at top hinge bar; swings forward around +X when depressed).
     */
    fun buildCabPedalMesh(isWideGas: Boolean = false): MeshData {
        val b = LowPolyBuilder()
        // Steel hanging arm dropping down from firewall bracket
        b.addBox(0f, -0.11f, 0.0f, 0.018f, 0.22f, 0.020f, 0.56f, 0.60f, 0.66f)
        val padW = if (isWideGas) 0.068f else 0.082f
        val padH = if (isWideGas) 0.155f else 0.105f
        val padY = if (isWideGas) -0.22f else -0.21f
        // Brushed aluminum backing plate
        b.addBox(0f, padY, -0.016f, padW + 0.012f, padH + 0.010f, 0.014f, 0.78f, 0.82f, 0.88f)
        // Ribbed non-slip rubber tread face facing driver (-Z)
        b.addBox(0f, padY, -0.026f, padW, padH, 0.012f, 0.09f, 0.10f, 0.12f)
        val ribCount = if (isWideGas) 5 else 3
        for (i in 0 until ribCount) {
            val ry = padY - padH * 0.34f + (i.toFloat() / (ribCount - 1f)) * padH * 0.68f
            b.addBox(0f, ry, -0.034f, padW * 0.86f, 0.010f, 0.008f, 0.28f, 0.31f, 0.36f)
        }
        return b.build()
    }

    /**
     * Seated 3D trucker torso, jacket, belt, jeans legs & leather boots (positioned at cab driver seat x=0.48).
     */
    fun buildDriverBodyMesh(): MeshData {
        val b = LowPolyBuilder()
        // Jacket colors: classic Mexican trucker indigo denim/slate jacket over warm heather shirt
        val jR = 0.17f; val jG = 0.27f; val jB = 0.42f
        val jeanR = 0.16f; val jeanG = 0.24f; val jeanB = 0.38f
        val bootR = 0.28f; val bootG = 0.16f; val bootB = 0.09f
        val shirtR = 0.78f; val shirtG = 0.22f; val shirtB = 0.18f // Red flannel shirt peeking at chest

        // Pelvis & seat cushion base (shifted slightly aft for generous steering wheel clearance)
        b.addTaperedBox(0.50f, 1.72f, 0.13f, 0.36f, 0.28f, 0.34f, 0.24f, 0.16f, r = jeanR, g = jeanG, b = jeanB)
        // Leather belt + brass buckle
        b.addBox(0.50f, 1.87f, 0.14f, 0.35f, 0.045f, 0.25f, 0.18f, 0.11f, 0.07f)
        b.addBox(0.50f, 1.87f, 0.27f, 0.07f, 0.052f, 0.025f, 0.90f, 0.72f, 0.24f)
        // Torso & shoulders (red flannel chest + open denim jacket panels)
        b.addTaperedBox(0.50f, 1.89f, 0.12f, 0.34f, 0.22f, 0.44f, 0.23f, 0.46f, topDz = -0.02f, r = jR, g = jG, b = jB)
        b.addBox(0.50f, 2.13f, 0.235f, 0.13f, 0.40f, 0.035f, shirtR, shirtG, shirtB)
        // Shoulders rounding nicely into shortened sleeves (dynamic arms/hands reach cleanly to the rim)
        for (side in floatArrayOf(-1f, 1f)) {
            b.addSmoothEllipsoid(0.50f + side * 0.23f, 2.26f, 0.13f, 0.095f, 0.095f, 0.10f, 8, 5, jR, jG, jB)
            b.addCylinderZ(0.50f + side * 0.24f, 2.15f, 0.14f, 0.24f, 0.064f, 8, jR * 0.96f, jG * 0.96f, jB * 0.96f)
        }
        // Shirt collar
        b.addTaperedBox(0.50f, 2.34f, 0.11f, 0.18f, 0.16f, 0.15f, 0.13f, 0.055f, r = jR * 1.12f, g = jG * 1.12f, b = jB * 1.12f)
        // Seated jeans thighs lowered slightly beneath the enlarged steering wheel rim
        for (side in floatArrayOf(-1f, 1f)) {
            val lx = 0.50f + side * 0.12f
            b.addCylinderZ(lx, 1.72f, 0.16f, 0.56f, 0.082f, 9, jeanR, jeanG, jeanB, domedCaps = true)
            // Lower legs (calves) sloping down toward the pedals
            b.addTaperedBox(lx, 1.48f, 0.60f, 0.13f, 0.14f, 0.14f, 0.14f, 0.28f, topDz = -0.05f, r = jeanR * 0.92f, g = jeanG * 0.92f, b = jeanB * 0.92f)
            // Rugged leather work boots hovering right behind brake/throttle pedals
            b.addTaperedBox(lx, 1.45f, 0.66f, 0.10f, 0.20f, 0.09f, 0.14f, 0.085f, r = bootR, g = bootG, b = bootB)
        }
        return b.build()
    }

    /**
     * Detailed 3D trucker head, aviator sunglasses, beard & curved mesh-back trucker cap (exterior/showroom/open-door only).
     */
    fun buildDriverHeadMesh(): MeshData {
        val b = LowPolyBuilder()
        val skinR = 0.78f; val skinG = 0.56f; val skinB = 0.42f
        val hairR = 0.12f; val hairG = 0.10f; val hairB = 0.09f
        val capR = 0.86f; val capG = 0.18f; val capB = 0.14f // Classic red highway trucker cap
        // Neck
        b.addCylinderY(0.50f, 2.36f, 0.12f, 0.062f, 0.060f, 0.11f, 8, skinR * 0.94f, skinG * 0.94f, skinB * 0.94f)
        // Smooth head ellipsoid
        b.addSmoothEllipsoid(0.50f, 2.53f, 0.13f, 0.105f, 0.125f, 0.115f, 12, 7, skinR, skinG, skinB)
        // Beard/jaw stubble + ears + nose
        b.addTaperedBox(0.50f, 2.42f, 0.17f, 0.145f, 0.10f, 0.16f, 0.11f, 0.085f, r = hairR, g = hairG, b = hairB)
        b.addBox(0.50f, 2.52f, 0.245f, 0.032f, 0.048f, 0.040f, skinR * 0.95f, skinG * 0.95f, skinB * 0.95f)
        for (side in floatArrayOf(-1f, 1f)) {
            b.addBox(0.50f + side * 0.11f, 2.52f, 0.13f, 0.024f, 0.052f, 0.038f, skinR * 0.92f, skinG * 0.92f, skinB * 0.92f)
        }
        // Dark aviator sunglasses
        b.addBox(0.50f, 2.56f, 0.232f, 0.165f, 0.016f, 0.020f, 0.88f, 0.90f, 0.94f)
        for (side in floatArrayOf(-1f, 1f)) {
            b.addBox(0.50f + side * 0.045f, 2.548f, 0.236f, 0.068f, 0.044f, 0.018f, 0.06f, 0.08f, 0.12f)
        }
        // Classic curved red & white trucker cap
        b.addSmoothEllipsoid(0.50f, 2.595f, 0.12f, 0.116f, 0.088f, 0.122f, 12, 6, capR, capG, capB)
        b.addBox(0.50f, 2.618f, 0.21f, 0.115f, 0.062f, 0.042f, 0.95f, 0.96f, 0.98f) // White front patch
        b.addTaperedBox(0.50f, 2.585f, 0.27f, 0.175f, 0.14f, 0.155f, 0.12f, 0.018f, r = capR * 0.90f, g = capG * 0.90f, b = capB * 0.90f) // Brim
        return b.build()
    }

    /**
     * Detailed articulated 3D driver forearm, denim cuff, wristwatch (left), sculpted palm, opposable thumb,
     * and 4 individually curled fingers gripping the wheel rim/shifter cleanly at origin (0,0,0).
     */
    fun buildDriverArmMesh(isLeft: Boolean = true): MeshData {
        val b = LowPolyBuilder()
        val thumbSide = if (isLeft) -1f else 1f
        val skinR = 0.80f; val skinG = 0.58f; val skinB = 0.44f
        val skinDarkR = 0.72f; val skinDarkG = 0.50f; val skinDarkB = 0.38f
        val jR = 0.17f; val jG = 0.27f; val jB = 0.42f

        // Tapered denim jacket sleeve forearm reaching back toward shoulder (-Z)
        b.addCylinderZ(0f, -0.008f, -0.44f, -0.14f, 0.056f, 12, jR, jG, jB, domedCaps = true)
        // Rolled jacket cuff + red flannel trim peek + brass cuff button
        b.addCylinderZ(0f, -0.006f, -0.155f, -0.120f, 0.060f, 12, jR * 1.16f, jG * 1.16f, jB * 1.16f)
        b.addCylinderZ(0f, -0.005f, -0.125f, -0.112f, 0.049f, 10, 0.80f, 0.22f, 0.18f)
        b.addBox(thumbSide * -0.058f, 0.0f, -0.138f, 0.014f, 0.018f, 0.018f, 0.92f, 0.76f, 0.26f)
        // Sculpted forearm wrist skin + wristwatch on left hand
        b.addCylinderZ(0f, -0.002f, -0.115f, -0.048f, 0.036f, 10, skinR, skinG, skinB)
        if (isLeft) {
            b.addCylinderZ(0f, -0.002f, -0.095f, -0.072f, 0.040f, 10, 0.16f, 0.17f, 0.20f)
            b.addBox(0f, 0.036f, -0.083f, 0.032f, 0.012f, 0.028f, 0.88f, 0.90f, 0.94f) // Watch dial bezel
        }
        // Sculpted anatomical palm pad + knuckle ridge
        b.addTaperedBox(0f, -0.014f, -0.015f, 0.078f, 0.074f, 0.088f, 0.068f, 0.038f, r = skinR, g = skinG, b = skinB)
        b.addBox(0f, 0.012f, 0.016f, 0.084f, 0.022f, 0.022f, skinDarkR, skinDarkG, skinDarkB) // Knuckle ridge
        // 4 individually sculpted curled fingers wrapping smoothly over the wheel rim (+Z -> -Y)
        val fingerX = floatArrayOf(-0.030f, -0.010f, 0.010f, 0.030f)
        val fingerLen = floatArrayOf(0.042f, 0.048f, 0.045f, 0.037f)
        for (fi in 0 until 4) {
            val fx = fingerX[fi]
            val fl = fingerLen[fi]
            // Proximal segment reaching slightly forward & over rim
            b.addBox(fx, 0.008f, 0.036f, 0.015f, 0.018f, fl * 0.65f, skinR, skinG, skinB)
            // Distal curled fingertip wrapping down front of rim
            b.addBox(fx, -0.016f, 0.048f, 0.014f, fl * 0.72f, 0.016f, skinDarkR, skinDarkG, skinDarkB)
        }
        // Opposable thumb wrapping snugly underneath the inner rim
        b.addTaperedBox(thumbSide * 0.048f, -0.008f, -0.012f, 0.024f, 0.038f, 0.019f, 0.024f, 0.032f, topDx = -thumbSide * 0.012f, topDz = 0.022f, r = skinDarkR, g = skinDarkG, b = skinDarkB)
        return b.build()
    }

    /**
     * Separate articulated semi-trailer for AI TRAILER_TRUCK traffic so it sways realistically around curves & lane changes.
     */
    fun buildTrafficTrailerMesh(colorRgb: FloatArray): MeshData {
        val b = LowPolyBuilder()
        val r = colorRgb[0]; val g = colorRgb[1]; val bl = colorRgb[2]
        val chrR = 0.88f; val chrG = 0.91f; val chrB = 0.95f
        // Hitch frame & crossmembers (kingpin at z = 0 extending back to z = -8.6m)
        b.addBox(0f, 1.05f, -4.3f, 2.22f, 0.18f, 8.4f, 0.16f, 0.18f, 0.21f)
        b.addTaperedBox(0f, 1.15f, -4.3f, 2.46f, 8.52f, 2.40f, 8.42f, 2.54f, r = 0.94f, g = 0.95f, b = 0.96f)
        // Rounded aerodynamic front & rear corner posts + chrome cap rail
        HighPolyGeom.addRoundedVerticalCorner(b, -1.10f, -0.05f, 1.15f, 3.69f, 0.13f, Math.PI.toFloat() * 0.5f, Math.PI.toFloat(), chrR, chrG, chrB, segs = 10)
        HighPolyGeom.addRoundedVerticalCorner(b, 1.10f, -0.05f, 1.15f, 3.69f, 0.13f, 0f, Math.PI.toFloat() * 0.5f, chrR, chrG, chrB, segs = 10)
        HighPolyGeom.addRoundedBarX(b, 0f, 3.68f, -0.06f, 2.24f, 0.08f, 0.07f, chrR, chrG, chrB, rings = 10)
        HighPolyGeom.addRoundedBarX(b, 0f, 3.68f, -8.52f, 2.24f, 0.08f, 0.07f, chrR, chrG, chrB, rings = 10)
        // Top & bottom aluminum rub rails + amber side marker LEDs + aero side skirts
        for (side in floatArrayOf(-1f, 1f)) {
            HighPolyGeom.addRoundedBarZ(b, side * 1.23f, 1.20f, -4.3f, 8.46f, 0.035f, 0.065f, 0.84f, 0.87f, 0.91f, rings = 10)
            HighPolyGeom.addRoundedBarZ(b, side * 1.21f, 3.66f, -4.3f, 8.42f, 0.04f, 0.055f, 0.84f, 0.87f, 0.91f, rings = 10)
            b.addBox(side * 1.16f, 0.80f, -3.55f, 0.06f, 0.44f, 4.10f, 0.90f, 0.91f, 0.93f) // Aero skirt
            b.addBox(side * 1.18f, 0.58f, -3.55f, 0.04f, 0.06f, 4.10f, 0.14f, 0.15f, 0.18f) // Skirt rubber lip
            for (mz in floatArrayOf(-1.2f, -4.2f, -7.8f)) {
                b.addBox(side * 1.25f, 1.22f, mz, 0.04f, 0.08f, 0.14f, 1.0f, 0.62f, 0.08f)
            }
            // Black rubber mudflap behind rear tandem
            b.addBox(side * 1.04f, 0.52f, -8.32f, 0.46f, 0.58f, 0.04f, 0.10f, 0.11f, 0.13f)
        }
        // Colored livery stripe + reflective DOT red/white tape + vertical structural ribs
        b.addBox(0f, 2.12f, -4.3f, 2.48f, 0.34f, 8.34f, r, g, bl)
        b.addBox(0f, 2.48f, -4.3f, 2.48f, 0.09f, 8.34f, r * 0.62f, g * 0.62f, bl * 0.62f)
        for (i in 0 until 14) {
            val rz = -0.65f - i * 0.58f
            b.addBox(0f, 2.42f, rz, 2.47f, 2.42f, 0.04f, 0.85f, 0.87f, 0.90f)
        }
        b.addBox(0f, 1.24f, -4.3f, 2.48f, 0.08f, 8.34f, 0.94f, 0.16f, 0.16f)
        // Rear doors, locking rods, hinges, ICC bumper, triple marker lights & brake lamps
        b.addBox(0f, 2.42f, -8.57f, 2.24f, 2.30f, 0.05f, 0.84f, 0.86f, 0.89f)
        b.addBox(0f, 2.42f, -8.59f, 0.05f, 2.30f, 0.05f, 0.22f, 0.24f, 0.28f) // Center door seam
        for (rx in floatArrayOf(-0.56f, -0.30f, 0.30f, 0.56f)) {
            b.addCylinderY(rx, 1.28f, -8.62f, 0.025f, 0.025f, 2.18f, 8, 0.78f, 0.81f, 0.86f)
        }
        for (mx in floatArrayOf(-0.22f, 0f, 0.22f)) {
            b.addBox(mx, 3.62f, -8.60f, 0.12f, 0.08f, 0.05f, 0.96f, 0.12f, 0.12f)
        }
        HighPolyGeom.addRoundedBarX(b, 0f, 0.74f, -8.58f, 2.30f, 0.09f, 0.07f, 0.84f, 0.87f, 0.91f, rings = 10)
        b.addBox(-0.88f, 1.20f, -8.61f, 0.36f, 0.16f, 0.06f, 0.98f, 0.14f, 0.14f)
        b.addBox(0.88f, 1.20f, -8.61f, 0.36f, 0.16f, 0.06f, 0.98f, 0.14f, 0.14f)
        b.addWheelX(-1.04f, 0.48f, -6.5f, 0.36f, 0.48f, sides = 24)
        b.addWheelX(1.04f, 0.48f, -6.5f, 0.36f, 0.48f, sides = 24)
        b.addWheelX(-1.04f, 0.48f, -7.65f, 0.36f, 0.48f, sides = 24)
        b.addWheelX(1.04f, 0.48f, -7.65f, 0.36f, 0.48f, sides = 24)
        // Deployed trailer landing gear tucked cleanly in road mode
        for (sx in floatArrayOf(-0.86f, 0.86f)) {
            b.addBox(sx, 0.78f, -1.85f, 0.14f, 0.56f, 0.14f, 0.14f, 0.15f, 0.17f)
            b.addBox(sx, 0.50f, -1.85f, 0.24f, 0.06f, 0.24f, 0.10f, 0.11f, 0.13f)
        }
        return b.build()
    }

    fun buildTrafficVehicle(type: TrafficVehicleType, colorRgb: FloatArray): MeshData {
        val b = LowPolyBuilder()
        val r = colorRgb[0]; val g = colorRgb[1]; val bl = colorRgb[2]
        val chrR = 0.86f; val chrG = 0.89f; val chrB = 0.94f
        when (type) {
            TrafficVehicleType.SEDAN -> {
                // Sculpted rounded modern sedan body + rocker skirts + arch fenders
                b.addTaperedBox(0f, 0.30f, 0f, 1.82f, 4.28f, 1.70f, 4.00f, 0.64f, r = r, g = g, b = bl)
                HighPolyGeom.addRoundedBarX(b, 0f, 0.88f, 1.88f, 1.56f, 0.09f, 0.26f, r, g, bl, rings = 10)
                HighPolyGeom.addRoundedBarX(b, 0f, 0.90f, -1.88f, 1.56f, 0.09f, 0.22f, r, g, bl, rings = 10)
                b.addBox(0f, 0.56f, 0f, 1.84f, 0.06f, 3.88f, 0.14f, 0.15f, 0.18f) // Lower trim
                for (side in floatArrayOf(-1f, 1f)) {
                    HighPolyGeom.addSmoothArchFender(b, side * 0.84f, 0.35f, 1.25f, 0.24f, 0.40f, r * 0.95f, g * 0.95f, bl * 0.95f, 0.07f, 0.08f, 0.10f, segs = 12)
                    HighPolyGeom.addSmoothArchFender(b, side * 0.84f, 0.35f, -1.25f, 0.24f, 0.40f, r * 0.95f, g * 0.95f, bl * 0.95f, 0.07f, 0.08f, 0.10f, segs = 12)
                    // Door handles & chrome beltline
                    b.addBox(side * 0.88f, 0.84f, 0.08f, 0.04f, 0.045f, 0.18f, chrR, chrG, chrB)
                    b.addBox(side * 0.88f, 0.84f, -0.68f, 0.04f, 0.045f, 0.18f, chrR, chrG, chrB)
                    b.addBox(side * 0.94f, 0.94f, 0.46f, 0.18f, 0.10f, 0.14f, r, g, bl) // Mirror housing
                    b.addBox(side * 0.83f, 0.92f, 0.48f, 0.10f, 0.045f, 0.05f, 0.16f, 0.18f, 0.20f) // Mirror stalk
                    // Dual chrome exhaust tips
                    b.addCylinderZ(side * 0.54f, 0.28f, -2.02f, -2.18f, 0.045f, 10, chrR, chrG, chrB)
                }
                // Rounded greenhouse roof & pillars
                b.addTaperedBox(0f, 0.94f, -0.22f, 1.56f, 2.22f, 1.30f, 1.48f, 0.52f, topDz = -0.10f, r = r * 0.96f, g = g * 0.96f, b = bl * 0.96f)
                HighPolyGeom.addRoundedBarZ(b, 0f, 1.43f, -0.32f, 1.42f, 0.08f, 0.58f, r * 0.96f, g * 0.96f, bl * 0.96f, rings = 8)
                b.addTaperedBox(0f, 0.97f, 0.78f, 1.42f, 0.10f, 1.28f, 0.08f, 0.45f, topDz = -0.18f, r = 0.12f, g = 0.18f, b = 0.26f) // Windshield
                b.addTaperedBox(0f, 0.97f, -1.18f, 1.40f, 0.10f, 1.26f, 0.08f, 0.43f, topDz = 0.16f, r = 0.12f, g = 0.18f, b = 0.26f) // Rear glass
                b.addBox(0f, 1.09f, -0.20f, 1.52f, 0.36f, 1.46f, 0.10f, 0.16f, 0.24f) // Side windows
                b.addBox(0f, 1.09f, -0.16f, 1.54f, 0.38f, 0.10f, r * 0.9f, g * 0.9f, bl * 0.9f) // B-pillar
                // Front & rear sculpted bumpers, slatted grille, headlights + amber corners, taillights
                HighPolyGeom.addRoundedBarX(b, 0f, 0.38f, 2.12f, 1.76f, 0.12f, 0.11f, 0.15f, 0.17f, 0.20f, rings = 10)
                b.addBox(0f, 0.56f, 2.11f, 0.96f, 0.20f, 0.06f, 0.12f, 0.13f, 0.15f)
                for (gy in floatArrayOf(0.50f, 0.56f, 0.62f)) {
                    b.addBox(0f, gy, 2.135f, 0.92f, 0.025f, 0.03f, chrR, chrG, chrB)
                }
                HighPolyGeom.addRoundedBarX(b, 0f, 0.40f, -2.10f, 1.74f, 0.11f, 0.10f, 0.15f, 0.17f, 0.20f, rings = 10)
                b.addBox(0f, 0.97f, -2.02f, 1.38f, 0.06f, 0.14f, r * 0.88f, g * 0.88f, bl * 0.88f) // Trunk spoiler lip
                b.addBox(-0.60f, 0.64f, 2.11f, 0.32f, 0.13f, 0.06f, 1.0f, 0.97f, 0.84f)
                b.addBox(0.60f, 0.64f, 2.11f, 0.32f, 0.13f, 0.06f, 1.0f, 0.97f, 0.84f)
                b.addBox(-0.79f, 0.64f, 2.09f, 0.10f, 0.11f, 0.06f, 0.98f, 0.58f, 0.08f)
                b.addBox(0.79f, 0.64f, 2.09f, 0.10f, 0.11f, 0.06f, 0.98f, 0.58f, 0.08f)
                b.addBox(-0.62f, 0.68f, -2.09f, 0.38f, 0.13f, 0.06f, 0.96f, 0.12f, 0.12f)
                b.addBox(0.62f, 0.68f, -2.09f, 0.38f, 0.13f, 0.06f, 0.96f, 0.12f, 0.12f)
                b.addWheelX(-0.86f, 0.35f, 1.25f, 0.22f, 0.35f, sides = 20)
                b.addWheelX(0.86f, 0.35f, 1.25f, 0.22f, 0.35f, sides = 20)
                b.addWheelX(-0.86f, 0.35f, -1.25f, 0.22f, 0.35f, sides = 20)
                b.addWheelX(0.86f, 0.35f, -1.25f, 0.22f, 0.35f, sides = 20)
            }
            TrafficVehicleType.PICKUP -> {
                // Full-size rounded pickup with arch fenders, chrome step rails, roll bar & detailed fascia
                b.addTaperedBox(0f, 0.44f, 1.45f, 1.94f, 1.68f, 1.78f, 1.54f, 0.68f, r = r, g = g, b = bl)
                HighPolyGeom.addRoundedBarX(b, 0f, 1.09f, 2.15f, 1.66f, 0.10f, 0.18f, r, g, bl, rings = 10)
                b.addTaperedBox(0f, 1.12f, 0.45f, 1.86f, 1.60f, 1.68f, 1.28f, 0.70f, topDz = -0.08f, r = r, g = g, b = bl)
                HighPolyGeom.addRoundedBarX(b, 0f, 1.80f, 0.35f, 1.54f, 0.06f, 0.56f, r * 0.96f, g * 0.96f, bl * 0.96f, rings = 8)
                b.addTaperedBox(0f, 1.14f, 1.20f, 1.66f, 0.10f, 1.54f, 0.08f, 0.54f, topDz = -0.16f, r = 0.12f, g = 0.18f, b = 0.26f)
                b.addBox(0f, 1.32f, 0.42f, 1.80f, 0.44f, 1.02f, 0.12f, 0.18f, 0.26f) // Cab windows
                for (side in floatArrayOf(-1f, 1f)) {
                    HighPolyGeom.addSmoothArchFender(b, side * 0.92f, 0.42f, 1.45f, 0.28f, 0.47f, r * 0.95f, g * 0.95f, bl * 0.95f, 0.07f, 0.08f, 0.10f, segs = 12)
                    HighPolyGeom.addSmoothArchFender(b, side * 0.92f, 0.42f, -1.45f, 0.28f, 0.47f, r * 0.95f, g * 0.95f, bl * 0.95f, 0.07f, 0.08f, 0.10f, segs = 12)
                    // Chrome running board step rail
                    HighPolyGeom.addRoundedBarZ(b, side * 0.98f, 0.42f, 0.42f, 1.62f, 0.04f, 0.09f, chrR, chrG, chrB, rings = 8)
                    b.addBox(side * 1.06f, 1.18f, 0.85f, 0.20f, 0.18f, 0.14f, 0.16f, 0.18f, 0.20f) // Tow mirror
                    b.addBox(side * 0.92f, 1.18f, 0.85f, 0.12f, 0.05f, 0.06f, 0.14f, 0.16f, 0.18f) // Stalk
                    // Chrome bed rail tube
                    HighPolyGeom.addRoundedBarZ(b, side * 0.88f, 1.29f, -1.25f, 2.08f, 0.03f, 0.03f, chrR, chrG, chrB, rings = 8)
                }
                b.addBox(0f, 0.68f, -1.25f, 1.90f, 0.42f, 2.28f, r * 0.92f, g * 0.92f, bl * 0.92f)
                b.addBox(0f, 0.92f, -1.25f, 1.56f, 0.10f, 2.04f, 0.14f, 0.15f, 0.17f) // Bed liner
                b.addBox(0f, 1.12f, -0.82f, 0.98f, 0.48f, 0.84f, 0.72f, 0.54f, 0.32f) // Cargo crate in bed
                b.addBox(-0.88f, 1.06f, -1.25f, 0.16f, 0.38f, 2.24f, r, g, bl)
                b.addBox(0.88f, 1.06f, -1.25f, 0.16f, 0.38f, 2.24f, r, g, bl)
                b.addBox(0f, 1.06f, -2.32f, 1.88f, 0.38f, 0.14f, r * 0.94f, g * 0.94f, bl * 0.94f)
                // Chrome front/rear bumpers, multi-bar grille, headlights & fog lamps
                HighPolyGeom.addRoundedBarX(b, 0f, 0.46f, 2.33f, 1.94f, 0.14f, 0.13f, chrR, chrG, chrB, rings = 10)
                b.addBox(0f, 0.80f, 2.30f, 1.24f, 0.42f, 0.08f, 0.14f, 0.16f, 0.18f)
                for (gy in floatArrayOf(0.66f, 0.76f, 0.86f, 0.96f)) {
                    b.addBox(0f, gy, 2.335f, 1.20f, 0.04f, 0.04f, chrR, chrG, chrB)
                }
                b.addBox(-0.74f, 0.84f, 2.30f, 0.30f, 0.20f, 0.06f, 1.0f, 0.97f, 0.82f)
                b.addBox(0.74f, 0.84f, 2.30f, 0.30f, 0.20f, 0.06f, 1.0f, 0.97f, 0.82f)
                b.addBox(-0.68f, 0.46f, 2.39f, 0.14f, 0.09f, 0.04f, 1.0f, 0.92f, 0.56f)
                b.addBox(0.68f, 0.46f, 2.39f, 0.14f, 0.09f, 0.04f, 1.0f, 0.92f, 0.56f)
                HighPolyGeom.addRoundedBarX(b, 0f, 0.46f, -2.38f, 1.90f, 0.12f, 0.12f, chrR, chrG, chrB, rings = 10)
                b.addBox(-0.76f, 0.84f, -2.40f, 0.26f, 0.20f, 0.05f, 0.98f, 0.14f, 0.14f)
                b.addBox(0.76f, 0.84f, -2.40f, 0.26f, 0.20f, 0.05f, 0.98f, 0.14f, 0.14f)
                b.addWheelX(-0.92f, 0.42f, 1.45f, 0.26f, 0.42f, sides = 20)
                b.addWheelX(0.92f, 0.42f, 1.45f, 0.26f, 0.42f, sides = 20)
                b.addWheelX(-0.92f, 0.42f, -1.45f, 0.26f, 0.42f, sides = 20)
                b.addWheelX(0.92f, 0.42f, -1.45f, 0.26f, 0.42f, sides = 20)
            }
            TrafficVehicleType.COACH_BUS -> {
                // Smooth rounded tour coach with roof fairings, segmented panoramic windows, AC pods & LED sign
                b.addTaperedBox(0f, 0.56f, 0f, 2.50f, 10.65f, 2.40f, 10.15f, 2.66f, topDz = -0.22f, r = r, g = g, b = bl)
                HighPolyGeom.addRoundedBarX(b, 0f, 3.16f, 4.96f, 2.34f, 0.16f, 0.26f, r, g, bl, rings = 12)
                HighPolyGeom.addRoundedBarZ(b, -1.16f, 3.14f, -0.2f, 9.9f, 0.11f, 0.14f, r, g, bl, rings = 10)
                HighPolyGeom.addRoundedBarZ(b, 1.16f, 3.14f, -0.2f, 9.9f, 0.11f, 0.14f, r, g, bl, rings = 10)
                b.addBox(0f, 1.45f, -0.2f, 2.52f, 0.30f, 9.85f, 0.96f, 0.97f, 0.98f) // Livery band
                b.addBox(0f, 1.62f, -0.2f, 2.53f, 0.08f, 9.85f, 0.98f, 0.62f, 0.10f) // Accent pinstripe
                b.addBox(0f, 2.28f, -0.2f, 2.46f, 0.96f, 8.9f, 0.10f, 0.16f, 0.24f) // Panoramic tint windows
                for (pz in floatArrayOf(-3.2f, -1.4f, 0.4f, 2.2f, 3.9f)) {
                    b.addBox(0f, 2.28f, pz, 2.49f, 0.98f, 0.12f, 0.14f, 0.16f, 0.18f) // Window pillars
                }
                b.addBox(0f, 1.12f, -0.4f, 2.52f, 0.54f, 5.2f, r * 0.84f, g * 0.84f, bl * 0.84f) // Luggage doors
                b.addTaperedBox(0f, 1.72f, 5.20f, 2.24f, 0.10f, 2.16f, 0.08f, 1.26f, topDz = -0.20f, r = 0.12f, g = 0.20f, b = 0.30f)
                b.addBox(0f, 3.04f, 5.12f, 1.50f, 0.22f, 0.08f, 1.0f, 0.74f, 0.14f) // Destination LED sign
                // Front chrome bumper, twin headlights & fog lights
                HighPolyGeom.addRoundedBarX(b, 0f, 0.68f, 5.28f, 2.44f, 0.18f, 0.14f, chrR, chrG, chrB, rings = 12)
                b.addBox(-0.88f, 0.96f, 5.28f, 0.36f, 0.18f, 0.06f, 1.0f, 0.97f, 0.84f)
                b.addBox(0.88f, 0.96f, 5.28f, 0.36f, 0.18f, 0.06f, 1.0f, 0.97f, 0.84f)
                b.addBox(-0.88f, 0.66f, 5.36f, 0.16f, 0.10f, 0.04f, 1.0f, 0.90f, 0.48f)
                b.addBox(0.88f, 0.66f, 5.36f, 0.16f, 0.10f, 0.04f, 1.0f, 0.90f, 0.48f)
                for (side in floatArrayOf(-1f, 1f)) {
                    b.addBox(side * 1.38f, 2.15f, 4.98f, 0.18f, 0.38f, 0.16f, 0.16f, 0.18f, 0.22f)
                    b.addBox(side * 1.24f, 2.26f, 4.98f, 0.24f, 0.05f, 0.06f, 0.14f, 0.16f, 0.20f)
                }
                b.addTaperedBox(0f, 3.28f, 1.2f, 1.40f, 1.88f, 1.18f, 1.62f, 0.26f, r = 0.90f, g = 0.92f, b = 0.94f)
                b.addTaperedBox(0f, 3.28f, -2.0f, 1.40f, 1.88f, 1.18f, 1.62f, 0.26f, r = 0.90f, g = 0.92f, b = 0.94f)
                b.addBox(-0.92f, 1.05f, -5.24f, 0.38f, 0.20f, 0.06f, 0.98f, 0.14f, 0.14f)
                b.addBox(0.92f, 1.05f, -5.24f, 0.38f, 0.20f, 0.06f, 0.98f, 0.14f, 0.14f)
                b.addBox(0f, 2.98f, -5.22f, 0.84f, 0.10f, 0.05f, 0.96f, 0.12f, 0.12f) // High brake lamp
                b.addWheelX(-1.12f, 0.50f, 3.2f, 0.34f, 0.50f, sides = 22)
                b.addWheelX(1.12f, 0.50f, 3.2f, 0.34f, 0.50f, sides = 22)
                b.addWheelX(-1.12f, 0.50f, -2.4f, 0.36f, 0.50f, sides = 22)
                b.addWheelX(1.12f, 0.50f, -2.4f, 0.36f, 0.50f, sides = 22)
                b.addWheelX(-1.12f, 0.50f, -3.7f, 0.36f, 0.50f, sides = 22)
                b.addWheelX(1.12f, 0.50f, -3.7f, 0.36f, 0.50f, sides = 22)
            }
            TrafficVehicleType.TRAILER_TRUCK -> {
                // High-poly highway tractor aligned with trailer kingpin at z = -0.35f (exhaust stacks LOCKED to ExhaustSmokeSystem!)
                b.addBox(0f, 0.78f, 1.42f, 0.96f, 0.26f, 5.55f, 0.16f, 0.18f, 0.21f)
                HighPolyGeom.addRoundedBarX(b, 0f, 0.62f, 4.20f, 2.40f, 0.22f, 0.14f, chrR, chrG, chrB, rings = 14)
                b.addBox(-0.74f, 0.60f, 4.28f, 0.18f, 0.10f, 0.05f, 1.0f, 0.90f, 0.44f) // Fog L
                b.addBox(0.74f, 0.60f, 4.28f, 0.18f, 0.10f, 0.05f, 1.0f, 0.90f, 0.44f)  // Fog R
                b.addTaperedBox(0f, 1.02f, 3.35f, 1.74f, 1.56f, 1.48f, 1.34f, 0.88f, topDz = -0.06f, r = r, g = g, b = bl)
                HighPolyGeom.addRoundedBarZ(b, 0f, 1.88f, 3.32f, 1.36f, 0.12f, 0.56f, r * 0.96f, g * 0.96f, bl * 0.96f, rings = 10)
                // Detailed chrome radiator grille with vertical bars + twin quad headlight bezels
                b.addBox(0f, 1.42f, 4.15f, 1.18f, 0.78f, 0.10f, chrR, chrG, chrB)
                for (gx in -3..3) {
                    b.addBox(gx * 0.14f, 1.42f, 4.19f, 0.045f, 0.70f, 0.04f, 0.18f, 0.20f, 0.24f)
                }
                for (side in floatArrayOf(-1f, 1f)) {
                    b.addBox(side * 0.94f, 1.04f, 4.02f, 0.34f, 0.18f, 0.10f, chrR, chrG, chrB)
                    b.addBox(side * 0.94f, 1.04f, 4.06f, 0.28f, 0.12f, 0.04f, 1.0f, 0.97f, 0.84f)
                }
                // Cab, sleeper, rounded aerodynamic roof fairing & stainless visor with amber marker LEDs
                b.addTaperedBox(0f, 1.05f, 1.75f, 2.28f, 1.96f, 2.12f, 1.72f, 2.04f, topDz = -0.08f, r = r, g = g, b = bl)
                b.addTaperedBox(0f, 2.98f, 1.56f, 2.08f, 1.52f, 1.88f, 0.94f, 0.72f, topDz = -0.18f, r = r * 0.95f, g = g * 0.95f, b = bl * 0.95f)
                b.addBox(0f, 2.74f, 2.66f, 2.02f, 0.18f, 0.26f, chrR, chrG, chrB) // Stainless visor
                for (mx in floatArrayOf(-0.68f, -0.22f, 0f, 0.22f, 0.68f)) {
                    b.addBox(mx, 2.86f, 2.68f, 0.10f, 0.07f, 0.06f, 1.0f, 0.60f, 0.08f) // Roof clearance LEDs
                }
                b.addBox(0f, 2.30f, 2.69f, 1.96f, 0.66f, 0.08f, 0.12f, 0.20f, 0.28f) // Windshield
                b.addBox(0f, 2.30f, 2.72f, 0.07f, 0.66f, 0.06f, r * 0.85f, g * 0.85f, bl * 0.85f) // Center split divider
                // Twin chrome exhaust stacks (EXACT coordinates locked to ExhaustSmokeSystem!)
                b.addCylinderY(-1.18f, 1.55f, 1.68f, 0.06f, 0.06f, 2.15f, 20, chrR, chrG, chrB) // Stack L
                b.addCylinderY(1.18f, 1.55f, 1.68f, 0.06f, 0.06f, 2.15f, 20, chrR, chrG, chrB)  // Stack R
                // Fuel tanks + chrome cab step bars + twin chrome mirrors on brackets
                b.addCylinderZ(-1.02f, 0.72f, 1.5f, 2.8f, 0.24f, 22, chrR, chrG, chrB, domedCaps = true)
                b.addCylinderZ(1.02f, 0.72f, 1.5f, 2.8f, 0.24f, 22, chrR, chrG, chrB, domedCaps = true)
                for (side in floatArrayOf(-1f, 1f)) {
                    HighPolyGeom.addSmoothCapsule(b, side * 1.32f, 2.22f, 2.45f, 0.09f, 0.24f, 0.08f, chrR, chrG, chrB, rings = 8, segs = 12)
                    b.addBox(side * 1.18f, 2.36f, 2.45f, 0.24f, 0.04f, 0.05f, chrR, chrG, chrB)
                    b.addBox(side * 1.18f, 2.08f, 2.45f, 0.24f, 0.04f, 0.05f, chrR, chrG, chrB)
                    b.addBox(side * 1.10f, 0.56f, 2.15f, 0.14f, 0.06f, 0.90f, chrR, chrG, chrB) // Step bar
                    HighPolyGeom.addSmoothArchFender(b, side * 1.00f, 0.48f, 3.25f, 0.44f, 0.56f, r * 0.95f, g * 0.95f, bl * 0.95f, 0.07f, 0.08f, 0.10f, segs = 16)
                    HighPolyGeom.addSmoothArchFender(b, side * 1.04f, 0.48f, 0.25f, 0.48f, 0.55f, chrR, chrG, chrB, 0.07f, 0.08f, 0.10f, segs = 16)
                    HighPolyGeom.addSmoothArchFender(b, side * 1.04f, 0.48f, -0.85f, 0.48f, 0.55f, chrR, chrG, chrB, 0.07f, 0.08f, 0.10f, segs = 16)
                    // Rear mudflaps behind drive tandem
                    b.addBox(side * 1.04f, 0.48f, -1.46f, 0.44f, 0.52f, 0.04f, 0.10f, 0.11f, 0.13f)
                    // Dual roof air horns
                    b.addCylinderZ(side * 0.44f, 3.04f, 1.85f, 2.48f, 0.055f, 12, chrR, chrG, chrB)
                }
                // Fifth-wheel hitch plate aligned right at z = -0.35f matching TruckGLRenderer trailer hitch offset!
                b.addCylinderY(0f, 0.96f, -0.35f, 0.46f, 0.44f, 0.12f, 22, 0.14f, 0.15f, 0.17f)
                b.addWheelX(-1.04f, 0.48f, 3.25f, 0.30f, 0.48f, sides = 24)
                b.addWheelX(1.04f, 0.48f, 3.25f, 0.30f, 0.48f, sides = 24)
                b.addWheelX(-1.04f, 0.48f, 0.25f, 0.36f, 0.48f, sides = 24)
                b.addWheelX(1.04f, 0.48f, 0.25f, 0.36f, 0.48f, sides = 24)
                b.addWheelX(-1.04f, 0.48f, -0.85f, 0.36f, 0.48f, sides = 24)
                b.addWheelX(1.04f, 0.48f, -0.85f, 0.36f, 0.48f, sides = 24)
            }
        }
        return b.build()
    }

    /**
     * Animated yellow industrial warehouse forklift (origin at ground center facing +Z with forks projecting forward).
     */
    fun buildForkliftMesh(): MeshData {
        val b = LowPolyBuilder()
        val yR = 0.96f; val yG = 0.72f; val yB = 0.10f
        val dR = 0.14f; val dG = 0.15f; val dB = 0.18f
        b.addTaperedBox(0f, 0.38f, -0.18f, 1.22f, 2.08f, 1.16f, 1.92f, 0.86f, r = yR, g = yG, b = yB)
        b.addBox(0f, 0.72f, -1.16f, 1.18f, 0.72f, 0.36f, dR, dG, dB)
        for (px in floatArrayOf(-0.50f, 0.50f)) {
            b.addBox(px, 1.56f, -0.78f, 0.07f, 1.22f, 0.07f, dR, dG, dB)
            b.addBox(px, 1.56f, 0.42f, 0.07f, 1.22f, 0.07f, dR, dG, dB)
        }
        b.addBox(0f, 2.18f, -0.18f, 1.10f, 0.08f, 1.32f, dR, dG, dB)
        b.addCylinderY(0f, 2.22f, -0.58f, 0.08f, 0.08f, 0.16f, 8, 1.0f, 0.56f, 0.08f)
        b.addBox(0f, 1.30f, -0.22f, 0.44f, 0.14f, 0.44f, 0.10f, 0.11f, 0.13f)
        b.addBox(0f, 1.58f, -0.24f, 0.40f, 0.48f, 0.24f, 0.18f, 0.48f, 0.78f)
        b.addSmoothEllipsoid(0f, 1.94f, -0.20f, 0.13f, 0.14f, 0.13f, 8, 5, 0.96f, 0.80f, 0.12f)
        b.addBox(-0.34f, 1.38f, 0.88f, 0.12f, 2.38f, 0.14f, dR, dG, dB)
        b.addBox(0.34f, 1.38f, 0.88f, 0.12f, 2.38f, 0.14f, dR, dG, dB)
        b.addBox(0f, 0.62f, 0.94f, 0.92f, 0.56f, 0.08f, 0.24f, 0.26f, 0.30f)
        b.addBox(-0.28f, 0.18f, 1.50f, 0.12f, 0.055f, 1.15f, 0.42f, 0.45f, 0.50f)
        b.addBox(0.28f, 0.18f, 1.50f, 0.12f, 0.055f, 1.15f, 0.42f, 0.45f, 0.50f)
        b.addWheelX(-0.62f, 0.34f, 0.56f, 0.22f, 0.34f)
        b.addWheelX(0.62f, 0.34f, 0.56f, 0.22f, 0.34f)
        b.addWheelX(-0.56f, 0.26f, -0.78f, 0.18f, 0.26f)
        b.addWheelX(0.56f, 0.26f, -0.78f, 0.18f, 0.26f)
        return b.build()
    }

    /**
     * Wooden shipping pallet with stacked corrugated cargo cartons & stretch strapping.
     */
    fun buildCargoPalletMesh(): MeshData {
        val b = LowPolyBuilder()
        b.addBox(0f, 0.07f, 0f, 1.18f, 0.14f, 1.18f, 0.68f, 0.50f, 0.30f)
        b.addBox(-0.24f, 0.46f, -0.22f, 0.56f, 0.64f, 0.58f, 0.78f, 0.62f, 0.40f)
        b.addBox(0.28f, 0.42f, -0.20f, 0.48f, 0.56f, 0.56f, 0.72f, 0.56f, 0.36f)
        b.addBox(-0.20f, 0.44f, 0.28f, 0.58f, 0.60f, 0.48f, 0.82f, 0.66f, 0.44f)
        b.addBox(0.26f, 0.48f, 0.26f, 0.46f, 0.68f, 0.50f, 0.75f, 0.59f, 0.38f)
        b.addBox(0f, 0.96f, 0f, 0.96f, 0.46f, 0.92f, 0.84f, 0.69f, 0.46f)
        b.addBox(0f, 0.96f, 0f, 0.98f, 0.06f, 0.94f, 0.14f, 0.46f, 0.84f)
        return b.build()
    }

    /**
     * Animated corrugated sectional roll-up dock door for loading/unloading bay #5.
     */
    fun buildDockRollUpDoorMesh(): MeshData {
        val b = LowPolyBuilder()
        b.addBox(0f, 2.0f, 0f, 0.18f, 4.0f, 3.35f, 0.84f, 0.86f, 0.90f)
        for (i in 0..5) {
            val sy = 0.42f + i * 0.64f
            b.addBox(0.08f, sy, 0f, 0.08f, 0.08f, 3.30f, 0.52f, 0.56f, 0.62f)
        }
        return b.build()
    }
}
