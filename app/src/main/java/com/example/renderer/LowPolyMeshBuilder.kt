package com.example.renderer

import com.example.data.AmericanTruckSpec
import com.example.data.HoodStyle
import com.example.data.MexicoBiome
import com.example.data.TrailerType
import com.example.data.TruckPaintLivery
import com.example.simulation.PropKind
import com.example.simulation.RoadNode
import com.example.simulation.TrafficVehicleType
import kotlin.math.cos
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
     * Smooth puffy multi-lobe cumulus cloud ring (rounded organic ellipsoids, zero blocky boxes).
     */
    fun buildCloudsMesh(): MeshData {
        val b = LowPolyBuilder()
        val cloudCount = 14
        val step = (2.0 * Math.PI / cloudCount).toFloat()
        for (i in 0 until cloudCount) {
            val a = i * step + 0.14f
            val dist = 265f + (i % 3) * 46f
            val cx = cos(a) * dist
            val cz = sin(a) * dist
            val cy = 58f + (i % 4) * 10f
            val s = 1.0f + (i % 3) * 0.28f

            b.addSmoothEllipsoid(cx, cy + 1.5f * s, cz, 19f * s, 7.6f * s, 11f * s, 12, 6, 1.0f, 0.99f, 0.97f, 0.80f, 0.84f, 0.92f)
            b.addSmoothEllipsoid(cx - 12f * s, cy - 0.5f * s, cz + 2f * s, 13f * s, 5.4f * s, 8.5f * s, 10, 5, 0.99f, 0.98f, 0.96f, 0.78f, 0.82f, 0.90f)
            b.addSmoothEllipsoid(cx + 13f * s, cy - 0.8f * s, cz - 1.5f * s, 14f * s, 5.8f * s, 9f * s, 10, 5, 0.99f, 0.98f, 0.96f, 0.79f, 0.83f, 0.91f)
            b.addSmoothEllipsoid(cx + 2f * s, cy + 4.4f * s, cz - 1f * s, 10.5f * s, 5.6f * s, 7.2f * s, 10, 5, 1.0f, 1.0f, 0.98f, 0.84f, 0.87f, 0.93f)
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

            val lsx0 = n0.x + lxDir0 * shoulderW; val lsz0 = n0.z + lzDir0 * shoulderW
            val rsx0 = n0.x - lxDir0 * shoulderW; val rsz0 = n0.z - lzDir0 * shoulderW
            val lsx1 = n1.x + lxDir1 * shoulderW; val lsz1 = n1.z + lzDir1 * shoulderW
            val rsx1 = n1.x - lxDir1 * shoulderW; val rsz1 = n1.z - lzDir1 * shoulderW

            b.addSmoothQuad(
                lx0, n0.y + 0.02f, lz0, 0f, 1f, 0f, 0.44f, 0.38f, 0.32f,
                lx1, n1.y + 0.02f, lz1, 0f, 1f, 0f, 0.44f, 0.38f, 0.32f,
                lsx1, n1.y - 0.05f, lsz1, 0.14f, 0.99f, 0f, groundR * 0.92f, groundG * 0.90f, groundB * 0.88f,
                lsx0, n0.y - 0.05f, lsz0, 0.14f, 0.99f, 0f, groundR * 0.92f, groundG * 0.90f, groundB * 0.88f
            )
            b.addSmoothQuad(
                rsx0, n0.y - 0.05f, rsz0, -0.14f, 0.99f, 0f, groundR * 0.92f, groundG * 0.90f, groundB * 0.88f,
                rsx1, n1.y - 0.05f, rsz1, -0.14f, 0.99f, 0f, groundR * 0.92f, groundG * 0.90f, groundB * 0.88f,
                rx1, n1.y + 0.02f, rz1, 0f, 1f, 0f, 0.44f, 0.38f, 0.32f,
                rx0, n0.y + 0.02f, rz0, 0f, 1f, 0f, 0.44f, 0.38f, 0.32f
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

            if (i % 2 == 0) {
                b.addSmoothQuad(
                    n0.x - lxDir0 * 0.16f, n0.y + 0.07f, n0.z - lzDir0 * 0.16f, 0f, 1f, 0f, 0.99f, 0.78f, 0.12f,
                    n1.x - lxDir1 * 0.16f, n1.y + 0.07f, n1.z - lzDir1 * 0.16f, 0f, 1f, 0f, 0.99f, 0.78f, 0.12f,
                    n1.x + lxDir1 * 0.16f, n1.y + 0.07f, n1.z + lzDir1 * 0.16f, 0f, 1f, 0f, 0.99f, 0.78f, 0.12f,
                    n0.x + lxDir0 * 0.16f, n0.y + 0.07f, n0.z + lzDir0 * 0.16f, 0f, 1f, 0f, 0.99f, 0.78f, 0.12f
                )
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
                val midDrop0 = -1.15f
                val midDrop1 = -1.15f
                val outerDrop0 = -1.8f + undul0
                val outerDrop1 = -1.8f + undul1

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
                    lsx0, n0.y - 0.05f, lsz0, lxDir0 * 0.14f, 0.99f, lzDir0 * 0.14f, groundR * 0.92f, groundG * 0.90f, groundB * 0.88f,
                    lsx1, n1.y - 0.05f, lsz1, lxDir1 * 0.14f, 0.99f, lzDir1 * 0.14f, groundR * 0.92f, groundG * 0.90f, groundB * 0.88f,
                    lmx1, n1.y + midDrop1, lmz1, lxDir1 * 0.08f, 0.996f, lzDir1 * 0.08f, groundR * w1, groundG * w1, groundB * w1,
                    lmx0, n0.y + midDrop0, lmz0, lxDir0 * 0.08f, 0.996f, lzDir0 * 0.08f, groundR * w0, groundG * w0, groundB * w0
                )
                b.addSmoothQuad(
                    rmx0, n0.y + midDrop0, rmz0, -lxDir0 * 0.08f, 0.996f, -lzDir0 * 0.08f, groundR * w0, groundG * w0, groundB * w0,
                    rmx1, n1.y + midDrop1, rmz1, -lxDir1 * 0.08f, 0.996f, -lzDir1 * 0.08f, groundR * w1, groundG * w1, groundB * w1,
                    rsx1, n1.y - 0.05f, rsz1, -lxDir1 * 0.14f, 0.99f, -lzDir1 * 0.14f, groundR * 0.92f, groundG * 0.90f, groundB * 0.88f,
                    rsx0, n0.y - 0.05f, rsz0, -lxDir0 * 0.14f, 0.99f, -lzDir0 * 0.14f, groundR * 0.92f, groundG * 0.90f, groundB * 0.88f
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
     * Builds 5 genuinely distinct American tractors with unique hoods, headlights, sleepers, exhausts & aero trim.
     */
    fun buildAmericanTractor(
        spec: AmericanTruckSpec,
        livery: TruckPaintLivery,
        includeWheels: Boolean = true
    ): MeshData {
        val b = LowPolyBuilder()
        val pR = livery.rgbPrimary[0]; val pG = livery.rgbPrimary[1]; val pB = livery.rgbPrimary[2]
        val aR = livery.rgbAccent[0]; val aG = livery.rgbAccent[1]; val aB = livery.rgbAccent[2]

        val isEuroCoe = spec.hoodStyle == HoodStyle.EURO_COE_SCANYO ||
            spec.hoodStyle == HoodStyle.EURO_COE_FH16 ||
            spec.hoodStyle == HoodStyle.EURO_COE_ACTROS ||
            spec.hoodStyle == HoodStyle.EURO_COE_MANO ||
            spec.hoodStyle == HoodStyle.EURO_COE_DAFO

        // Frame rails + crossmember + fifth wheel + mudflaps
        val frameZ = if (isEuroCoe) -0.95f else -0.4f
        val frameLen = if (isEuroCoe) 5.85f else 6.8f
        b.addBox(-0.48f, 0.85f, frameZ, 0.18f, 0.26f, frameLen, 0.14f, 0.15f, 0.17f)
        b.addBox(0.48f, 0.85f, frameZ, 0.18f, 0.26f, frameLen, 0.14f, 0.15f, 0.17f)
        b.addBox(0f, 0.84f, -3.55f, 1.15f, 0.22f, 0.20f, 0.16f, 0.17f, 0.19f)
        b.addTaperedBox(0f, 0.98f, -2.5f, 1.05f, 1.05f, 0.88f, 0.88f, 0.14f, r = 0.22f, g = 0.23f, b = 0.26f)
        b.addBox(-0.98f, 0.62f, -3.72f, 0.56f, 0.60f, 0.05f, 0.11f, 0.12f, 0.14f)
        b.addBox(0.98f, 0.62f, -3.72f, 0.56f, 0.60f, 0.05f, 0.11f, 0.12f, 0.14f)

        // Distinct Bumper + Fuel Tanks / Side Skirts per truck model
        when (spec.hoodStyle) {
            HoodStyle.AERO_SLOPED, HoodStyle.AERO_VOLVOX_US -> {
                b.addTaperedBox(0f, 0.44f, 3.08f, 2.34f, 0.34f, 2.24f, 0.24f, 0.44f, topDz = -0.04f, r = pR * 0.92f, g = pG * 0.92f, b = pB * 0.92f)
                b.addBox(-1.06f, 0.72f, -0.45f, 0.12f, 0.56f, 2.45f, pR * 0.90f, pG * 0.90f, pB * 0.90f)
                b.addBox(1.06f, 0.72f, -0.45f, 0.12f, 0.56f, 2.45f, pR * 0.90f, pG * 0.90f, pB * 0.90f)
            }
            HoodStyle.CHISELED_MACKO, HoodStyle.MUSCLE_WESTERNO -> {
                b.addBox(0f, 0.50f, 3.08f, 2.38f, 0.42f, 0.32f, 0.18f, 0.19f, 0.22f)
                b.addBox(0f, 0.98f, 3.16f, 1.56f, 0.56f, 0.10f, 0.22f, 0.24f, 0.28f) // Bullbar guard
                b.addCylinderZ(-1.04f, 0.78f, -0.90f, 0.90f, 0.30f, 10, 0.80f, 0.84f, 0.88f, domedCaps = true)
                b.addCylinderZ(1.04f, 0.78f, -0.90f, 0.90f, 0.30f, 10, 0.80f, 0.84f, 0.88f, domedCaps = true)
            }
            HoodStyle.LONG_NOSE_389 -> {
                b.addTaperedBox(0f, 0.42f, 3.22f, 2.46f, 0.36f, 2.52f, 0.28f, 0.48f, topDz = -0.02f, r = 0.88f, g = 0.90f, b = 0.94f)
                b.addCylinderZ(-1.06f, 0.80f, -0.95f, 0.95f, 0.32f, 10, 0.84f, 0.87f, 0.92f, domedCaps = true)
                b.addCylinderZ(1.06f, 0.80f, -0.95f, 0.95f, 0.32f, 10, 0.84f, 0.87f, 0.92f, domedCaps = true)
            }
            HoodStyle.EURO_COE_SCANYO,
            HoodStyle.EURO_COE_FH16,
            HoodStyle.EURO_COE_ACTROS,
            HoodStyle.EURO_COE_MANO,
            HoodStyle.EURO_COE_DAFO -> {
                // Low European aero bumper + integrated steps + full-length painted side skirts concealing tanks
                val bumperZ = if (spec.hoodStyle == HoodStyle.EURO_COE_DAFO) 2.28f else 2.12f
                b.addTaperedBox(0f, 0.34f, bumperZ, 2.44f, 0.46f, 2.40f, 0.38f, 0.68f, topDz = -0.03f, r = pR * 0.90f, g = pG * 0.90f, b = pB * 0.90f)
                b.addBox(0f, 0.64f, bumperZ + 0.22f, 1.56f, 0.26f, 0.08f, 0.14f, 0.16f, 0.19f) // Lower intake
                b.addBox(-1.12f, 0.64f, -0.82f, 0.14f, 0.56f, 2.55f, pR * 0.92f, pG * 0.92f, pB * 0.92f)
                b.addBox(1.12f, 0.64f, -0.82f, 0.14f, 0.56f, 2.55f, pR * 0.92f, pG * 0.92f, pB * 0.92f)
                // Side skirt aero trim stripe
                b.addBox(-1.20f, 0.58f, -0.82f, 0.03f, 0.09f, 2.45f, aR, aG, aB)
                b.addBox(1.20f, 0.58f, -0.82f, 0.03f, 0.09f, 2.45f, aR, aG, aB)
                // Exposed diesel tank filler recesses inside skirt
                b.addCylinderZ(-1.02f, 0.72f, -0.80f, 0.25f, 0.27f, 10, 0.76f, 0.80f, 0.85f)
                b.addCylinderZ(1.02f, 0.72f, -0.80f, 0.25f, 0.27f, 10, 0.76f, 0.80f, 0.85f)
            }
            else -> {
                b.addTaperedBox(0f, 0.48f, 3.06f, 2.38f, 0.32f, 2.48f, 0.26f, 0.40f, topDz = -0.02f, r = 0.86f, g = 0.88f, b = 0.92f)
                b.addCylinderZ(-1.05f, 0.80f, -0.82f, 0.95f, 0.31f, 10, 0.82f, 0.85f, 0.90f, domedCaps = true)
                b.addCylinderZ(1.05f, 0.80f, -0.82f, 0.95f, 0.31f, 10, 0.82f, 0.85f, 0.90f, domedCaps = true)
            }
        }

        if (isEuroCoe) {
            // Flat-Front European Cabover ("Chato") Architecture
            val cabFrontZ = if (spec.hoodStyle == HoodStyle.EURO_COE_DAFO) 2.26f else 2.10f
            val cabBackZ = -0.35f
            val cabLen = cabFrontZ - cabBackZ
            val cabCenterZ = (cabFrontZ + cabBackZ) * 0.5f
            val cabHeight = when (spec.hoodStyle) {
                HoodStyle.EURO_COE_ACTROS, HoodStyle.EURO_COE_SCANYO -> 2.74f
                HoodStyle.EURO_COE_DAFO -> 2.68f
                else -> 2.60f
            }

            // Main upright boxy European cab body + high aero roof spoiler
            b.addTaperedBox(0f, 1.00f, cabCenterZ, 2.46f, cabLen, 2.36f, cabLen * 0.94f, cabHeight, topDz = -0.08f, r = pR, g = pG, b = pB)
            // Sculpted roof fairing / wind deflector
            b.addTaperedBox(0f, 1.00f + cabHeight, cabCenterZ - 0.14f, 2.36f, cabLen * 0.88f, 2.02f, cabLen * 0.58f, 0.38f, topDz = -0.22f, r = pR * 1.04f, g = pG * 1.04f, b = pB * 1.04f)
            // Side aero cab extenders behind cab
            b.addBox(-1.19f, 2.22f, cabBackZ - 0.24f, 0.08f, 2.30f, 0.52f, pR * 0.92f, pG * 0.92f, pB * 0.92f)
            b.addBox(1.19f, 2.22f, cabBackZ - 0.24f, 0.08f, 2.30f, 0.52f, pR * 0.92f, pG * 0.92f, pB * 0.92f)
            // Side livery stripe & upper sleeper side windows
            b.addBox(0f, 1.82f, cabCenterZ, 2.48f, 0.18f, cabLen * 0.95f, aR, aG, aB)
            b.addBox(-1.22f, 2.52f, cabCenterZ + 0.35f, 0.05f, 0.72f, 1.18f, 0.14f, 0.21f, 0.30f)
            b.addBox(1.22f, 2.52f, cabCenterZ + 0.35f, 0.05f, 0.72f, 1.18f, 0.14f, 0.21f, 0.30f)

            // Large panoramic upright European windshield + sun visor + roof beacons
            b.addTaperedBox(0f, 2.08f, cabFrontZ + 0.02f, 2.22f, 0.10f, 2.12f, 0.08f, 1.04f, topDz = -0.10f, r = 0.12f, g = 0.20f, b = 0.30f)
            b.addTaperedBox(0f, 3.16f, cabFrontZ + 0.04f, 2.32f, 0.26f, 2.22f, 0.20f, 0.18f, topDz = -0.04f, r = 0.12f, g = 0.14f, b = 0.18f)
            for (lx in listOf(-0.88f, -0.44f, 0f, 0.44f, 0.88f)) {
                b.addBox(lx, 1.06f + cabHeight, cabFrontZ - 0.10f, 0.14f, 0.08f, 0.10f, 1.0f, 0.68f, 0.12f)
            }

            // Signature Front Grilles & LED Headlights per European Brand
            val gZ = cabFrontZ + 0.05f
            when (spec.hoodStyle) {
                HoodStyle.EURO_COE_SCANYO -> {
                    // Scanyo S770: Bold stepped dark V8 grille with crisp red/silver slats
                    b.addTaperedBox(0f, 0.94f, gZ, 1.72f, 0.12f, 1.92f, 0.10f, 1.08f, r = 0.14f, g = 0.16f, b = 0.20f)
                    for (sy in floatArrayOf(1.12f, 1.38f, 1.64f, 1.88f)) {
                        b.addBox(0f, sy, gZ + 0.06f, 1.56f, 0.07f, 0.04f, 0.80f, 0.84f, 0.89f)
                    }
                    b.addBox(0f, 1.96f, gZ + 0.07f, 0.64f, 0.06f, 0.04f, 0.96f, 0.22f, 0.16f) // V8 accent bar
                    // Lower LED bumper headlights
                    b.addBox(-0.98f, 0.82f, gZ, 0.40f, 0.18f, 0.08f, 0.95f, 0.98f, 1.0f)
                    b.addBox(0.98f, 0.82f, gZ, 0.40f, 0.18f, 0.08f, 0.95f, 0.98f, 1.0f)
                    // Signature roof spotlight bar
                    b.addBox(0f, 3.68f, cabFrontZ - 0.12f, 1.68f, 0.08f, 0.08f, 0.84f, 0.87f, 0.91f)
                    for (sx in floatArrayOf(-0.62f, -0.22f, 0.22f, 0.62f)) {
                        b.addCylinderZ(sx, 3.74f, cabFrontZ - 0.18f, cabFrontZ - 0.02f, 0.11f, 8, 0.98f, 0.94f, 0.72f)
                    }
                }
                HoodStyle.EURO_COE_FH16 -> {
                    // Volvox FH16: Honeycomb black upper/lower grille + iconic diagonal chrome iron bar + V-LEDs
                    b.addTaperedBox(0f, 0.92f, gZ, 1.64f, 0.10f, 1.78f, 0.10f, 1.04f, r = 0.12f, g = 0.14f, b = 0.17f)
                    b.addTaperedBox(0f, 1.00f, gZ + 0.06f, 1.56f, 0.06f, 1.68f, 0.04f, 0.88f, r = 0.24f, g = 0.27f, b = 0.32f)
                    b.addBox(0f, 1.48f, gZ + 0.08f, 1.64f, 0.10f, 0.05f, 0.88f, 0.91f, 0.95f) // Chrome iron bar
                    b.addBox(-0.98f, 0.98f, gZ, 0.36f, 0.30f, 0.08f, 0.92f, 0.98f, 1.0f)
                    b.addBox(0.98f, 0.98f, gZ, 0.36f, 0.30f, 0.08f, 0.92f, 0.98f, 1.0f)
                }
                HoodStyle.EURO_COE_ACTROS -> {
                    // Mercedez Actros: Wide sculpted horizontal silver bars across tall GigaSpace nose
                    b.addTaperedBox(0f, 0.92f, gZ, 1.84f, 0.12f, 1.96f, 0.10f, 1.06f, r = 0.15f, g = 0.16f, b = 0.19f)
                    for (sy in floatArrayOf(1.16f, 1.46f, 1.76f)) {
                        b.addBox(0f, sy, gZ + 0.07f, 1.68f, 0.11f, 0.05f, 0.82f, 0.86f, 0.92f)
                    }
                    b.addCylinderZ(0f, 1.46f, gZ + 0.04f, gZ + 0.11f, 0.20f, 12, 0.90f, 0.93f, 0.97f) // Center star badge
                    b.addBox(-0.96f, 0.84f, gZ, 0.42f, 0.18f, 0.08f, 0.96f, 0.98f, 1.0f)
                    b.addBox(0.96f, 0.84f, gZ, 0.42f, 0.18f, 0.08f, 0.96f, 0.98f, 1.0f)
                }
                HoodStyle.EURO_COE_MANO -> {
                    // Mano TGX: Gloss black upper brow + clean wide lower air dam + sharp LED blades
                    b.addTaperedBox(0f, 1.56f, gZ, 1.96f, 0.10f, 1.96f, 0.10f, 0.44f, r = 0.10f, g = 0.11f, b = 0.14f)
                    b.addBox(0f, 1.94f, gZ + 0.06f, 1.88f, 0.08f, 0.05f, 0.86f, 0.89f, 0.93f) // Top chrome brow
                    b.addBox(0f, 0.92f, gZ, 1.68f, 0.56f, 0.09f, 0.15f, 0.17f, 0.20f)
                    b.addBox(-0.98f, 0.86f, gZ, 0.38f, 0.18f, 0.08f, 0.98f, 0.96f, 0.88f)
                    b.addBox(0.98f, 0.86f, gZ, 0.38f, 0.18f, 0.08f, 0.98f, 0.96f, 0.88f)
                }
                else -> {
                    // Dafo XG+: Elongated sleek silver louver cascade + signature panoramic lower corner lights
                    b.addTaperedBox(0f, 0.90f, gZ, 1.82f, 0.12f, 1.92f, 0.10f, 1.10f, r = 0.16f, g = 0.18f, b = 0.22f)
                    for (sy in floatArrayOf(1.08f, 1.32f, 1.56f, 1.80f)) {
                        b.addBox(0f, sy, gZ + 0.06f, 1.64f, 0.09f, 0.05f, 0.84f, 0.87f, 0.92f)
                    }
                    b.addBox(-0.98f, 0.86f, gZ, 0.36f, 0.24f, 0.08f, 0.96f, 0.99f, 1.0f)
                    b.addBox(0.98f, 0.86f, gZ, 0.36f, 0.24f, 0.08f, 0.96f, 0.99f, 1.0f)
                }
            }

            // Sleek European Mirror Arms (Actros uses slim digital MirrorCam pods!)
            for (side in listOf(-1f, 1f)) {
                b.addBox(side * 1.30f, 2.76f, cabFrontZ - 0.12f, 0.26f, 0.05f, 0.06f, 0.14f, 0.16f, 0.19f)
                if (spec.hoodStyle == HoodStyle.EURO_COE_ACTROS) {
                    b.addBox(side * 1.44f, 2.74f, cabFrontZ - 0.12f, 0.08f, 0.14f, 0.12f, 0.12f, 0.14f, 0.17f)
                } else {
                    b.addTaperedBox(side * 1.40f, 2.28f, cabFrontZ - 0.12f, 0.14f, 0.18f, 0.12f, 0.16f, 0.56f, r = 0.14f, g = 0.16f, b = 0.19f)
                }
            }
        } else {
            // American Conventional Hooded Tractor Architecture
            when (spec.hoodStyle) {
                HoodStyle.CLASSIC_SQUARE -> {
                    val hoodLen = 1.74f
                    val hoodZ = 1.96f
                    b.addTaperedBox(0f, 1.12f, hoodZ, 1.48f, hoodLen, 1.24f, hoodLen * 0.96f, 0.90f, topDz = -0.04f, r = pR, g = pG, b = pB)
                    b.addTaperedBox(0f, 2.02f, hoodZ - 0.04f, 1.24f, hoodLen * 0.96f, 0.82f, hoodLen * 0.90f, 0.11f, topDz = -0.03f, r = pR * 1.03f, g = pG * 1.03f, b = pB * 1.03f)
                    b.addBox(0f, 1.52f, hoodZ, 1.42f, 0.12f, hoodLen * 0.92f, aR, aG, aB)
                    for (side in listOf(-1f, 1f)) {
                        val fx = side * 0.96f
                        b.addTaperedBox(fx, 1.22f, 2.25f, 0.54f, 0.88f, 0.50f, 0.62f, 0.24f, r = pR * 0.94f, g = pG * 0.94f, b = pB * 0.94f)
                        b.addTaperedBox(fx, 0.88f, 2.74f, 0.54f, 0.34f, 0.52f, 0.38f, 0.36f, topDz = -0.10f, r = pR * 0.90f, g = pG * 0.90f, b = pB * 0.90f)
                        b.addTaperedBox(fx, 0.88f, 1.72f, 0.54f, 0.34f, 0.52f, 0.38f, 0.36f, topDz = 0.10f, r = pR * 0.90f, g = pG * 0.90f, b = pB * 0.90f)
                        b.addTaperedBox(fx, 1.08f, 2.86f, 0.36f, 0.22f, 0.32f, 0.18f, 0.20f, r = 0.82f, g = 0.85f, b = 0.88f)
                        b.addBox(fx, 1.18f, 2.96f, 0.28f, 0.13f, 0.04f, 1.0f, 0.94f, 0.65f)
                    }
                    val grilleZ = hoodZ + hoodLen * 0.5f + 0.04f
                    b.addTaperedBox(0f, 1.10f, grilleZ, 1.28f, 0.14f, 1.14f, 0.12f, 1.02f, r = 0.86f, g = 0.88f, b = 0.92f)
                    b.addTaperedBox(0f, 1.18f, grilleZ + 0.03f, 1.04f, 0.10f, 0.94f, 0.08f, 0.84f, r = 0.22f, g = 0.24f, b = 0.28f)
                    b.addCylinderY(-0.88f, 1.38f, 1.12f, 0.19f, 0.19f, 0.72f, 8, 0.84f, 0.87f, 0.92f)
                    b.addCylinderY(0.88f, 1.38f, 1.12f, 0.19f, 0.19f, 0.72f, 8, 0.84f, 0.87f, 0.92f)
                }
                HoodStyle.LONG_NOSE_389 -> {
                    val hoodLen = 2.04f
                    val hoodZ = 2.12f
                    b.addTaperedBox(0f, 1.14f, hoodZ, 1.44f, hoodLen, 1.20f, hoodLen * 0.97f, 0.94f, topDz = -0.03f, r = pR, g = pG, b = pB)
                    b.addBox(0f, 2.08f, hoodZ, 0.20f, 0.06f, hoodLen * 0.94f, 0.88f, 0.90f, 0.94f)
                    b.addBox(0f, 1.56f, hoodZ, 1.40f, 0.14f, hoodLen * 0.92f, aR, aG, aB)
                    for (side in listOf(-1f, 1f)) {
                        val fx = side * 0.96f
                        b.addTaperedBox(fx, 1.18f, 2.38f, 0.54f, 0.92f, 0.50f, 0.66f, 0.26f, r = pR * 0.94f, g = pG * 0.94f, b = pB * 0.94f)
                        b.addTaperedBox(fx, 0.86f, 2.86f, 0.54f, 0.34f, 0.52f, 0.38f, 0.36f, topDz = -0.10f, r = pR * 0.90f, g = pG * 0.90f, b = pB * 0.90f)
                        b.addTaperedBox(fx, 0.86f, 1.86f, 0.54f, 0.34f, 0.52f, 0.38f, 0.36f, topDz = 0.10f, r = pR * 0.90f, g = pG * 0.90f, b = pB * 0.90f)
                        b.addBox(side * 0.82f, 1.38f, 2.94f, 0.26f, 0.06f, 0.08f, 0.84f, 0.86f, 0.90f)
                        b.addCylinderZ(side * 0.94f, 1.40f, 2.82f, 3.06f, 0.12f, 8, 0.86f, 0.88f, 0.92f, domedCaps = true)
                        b.addBox(side * 0.94f, 1.40f, 3.08f, 0.16f, 0.14f, 0.04f, 1.0f, 0.96f, 0.72f)
                    }
                    val grilleZ = hoodZ + hoodLen * 0.5f + 0.04f
                    b.addTaperedBox(0f, 1.12f, grilleZ, 1.30f, 0.14f, 1.18f, 0.12f, 1.06f, r = 0.88f, g = 0.90f, b = 0.94f)
                    b.addBox(0f, 1.65f, grilleZ + 0.04f, 0.96f, 0.86f, 0.05f, 0.24f, 0.26f, 0.30f)
                    b.addCylinderY(-0.88f, 1.38f, 1.10f, 0.21f, 0.21f, 0.76f, 8, 0.86f, 0.89f, 0.93f)
                    b.addCylinderY(0.88f, 1.38f, 1.10f, 0.21f, 0.21f, 0.76f, 8, 0.86f, 0.89f, 0.93f)
                }
                HoodStyle.AERO_SLOPED -> {
                    b.addTaperedBox(0f, 1.06f, 2.02f, 2.12f, 1.92f, 1.80f, 1.54f, 0.86f, topDz = -0.24f, r = pR, g = pG, b = pB)
                    b.addTaperedBox(0f, 1.10f, 2.96f, 1.44f, 0.12f, 1.28f, 0.10f, 0.52f, topDz = -0.08f, r = 0.82f, g = 0.85f, b = 0.89f)
                    b.addTaperedBox(0f, 1.16f, 2.99f, 1.22f, 0.08f, 1.08f, 0.06f, 0.40f, topDz = -0.06f, r = 0.16f, g = 0.18f, b = 0.22f)
                    b.addBox(-0.86f, 1.14f, 2.94f, 0.38f, 0.14f, 0.12f, 0.92f, 0.98f, 1.0f)
                    b.addBox(0.86f, 1.14f, 2.94f, 0.38f, 0.14f, 0.12f, 0.92f, 0.98f, 1.0f)
                }
                HoodStyle.AERO_VOLVOX_US -> {
                    // Volvox VNL 860: Smooth swept US aero hood + diagonal chrome slash emblem
                    b.addTaperedBox(0f, 1.04f, 2.06f, 2.16f, 1.98f, 1.76f, 1.56f, 0.90f, topDz = -0.28f, r = pR, g = pG, b = pB)
                    b.addTaperedBox(0f, 1.08f, 2.98f, 1.40f, 0.14f, 1.22f, 0.10f, 0.58f, topDz = -0.10f, r = 0.84f, g = 0.87f, b = 0.91f)
                    b.addBox(0f, 1.38f, 3.04f, 1.26f, 0.09f, 0.05f, 0.92f, 0.95f, 0.98f)
                    b.addBox(-0.88f, 1.16f, 2.95f, 0.36f, 0.20f, 0.12f, 0.94f, 0.98f, 1.0f)
                    b.addBox(0.88f, 1.16f, 2.95f, 0.36f, 0.20f, 0.12f, 0.94f, 0.98f, 1.0f)
                }
                HoodStyle.MUSCLE_WESTERNO -> {
                    // Westerno Star 57X: Muscular hood, aggressive chrome grille & twin round fogs
                    b.addTaperedBox(0f, 1.08f, 2.04f, 2.08f, 1.94f, 1.72f, 1.72f, 0.92f, topDz = -0.10f, r = pR, g = pG, b = pB)
                    b.addBox(0f, 1.08f, 2.38f, 2.16f, 0.22f, 1.18f, 0.14f, 0.16f, 0.19f)
                    b.addTaperedBox(0f, 1.08f, 2.99f, 1.56f, 0.14f, 1.42f, 0.12f, 0.84f, topDz = -0.04f, r = 0.88f, g = 0.91f, b = 0.95f)
                    for (sy in floatArrayOf(1.24f, 1.46f, 1.68f)) {
                        b.addBox(0f, sy, 3.04f, 1.32f, 0.07f, 0.05f, 0.20f, 0.22f, 0.26f)
                    }
                    b.addBox(-0.94f, 1.20f, 2.96f, 0.34f, 0.18f, 0.10f, 1.0f, 0.96f, 0.78f)
                    b.addBox(0.94f, 1.20f, 2.96f, 0.34f, 0.18f, 0.10f, 1.0f, 0.96f, 0.78f)
                }
                HoodStyle.RETRO_LONESTAR -> {
                    b.addTaperedBox(0f, 1.10f, 1.98f, 1.52f, 1.86f, 1.18f, 1.56f, 0.88f, topDz = -0.16f, r = pR, g = pG, b = pB)
                    b.addTaperedBox(0f, 1.02f, 2.88f, 1.34f, 0.24f, 0.92f, 0.16f, 0.94f, topDz = -0.18f, r = 0.89f, g = 0.91f, b = 0.95f)
                    b.addTaperedBox(0f, 1.12f, 2.94f, 1.04f, 0.12f, 0.74f, 0.08f, 0.78f, topDz = -0.16f, r = 0.20f, g = 0.22f, b = 0.26f)
                    for (side in listOf(-1f, 1f)) {
                        b.addTaperedBox(side * 0.98f, 1.08f, 2.18f, 0.56f, 1.36f, 0.44f, 0.92f, 0.34f, topDz = -0.06f, r = pR * 0.92f, g = pG * 0.92f, b = pB * 0.92f)
                        b.addBox(side * 0.96f, 1.16f, 2.90f, 0.28f, 0.20f, 0.08f, 1.0f, 0.95f, 0.72f)
                    }
                }
                HoodStyle.CHISELED_MACKO -> {
                    b.addTaperedBox(0f, 1.10f, 1.98f, 1.98f, 1.80f, 1.66f, 1.68f, 0.86f, topDz = -0.08f, r = pR, g = pG, b = pB)
                    b.addBox(0f, 1.04f, 2.34f, 2.14f, 0.26f, 1.14f, 0.15f, 0.17f, 0.19f)
                    b.addTaperedBox(0f, 1.14f, 2.92f, 1.48f, 0.14f, 1.36f, 0.12f, 0.76f, topDz = -0.04f, r = 0.84f, g = 0.87f, b = 0.91f)
                    b.addBox(0f, 1.50f, 2.96f, 1.24f, 0.50f, 0.08f, 0.18f, 0.20f, 0.24f)
                    b.addBox(-0.92f, 1.18f, 2.92f, 0.36f, 0.18f, 0.10f, 0.98f, 0.98f, 1.0f)
                    b.addBox(0.92f, 1.18f, 2.92f, 0.36f, 0.18f, 0.10f, 0.98f, 0.98f, 1.0f)
                }
                else -> Unit
            }

            // Day Cab + Sloped Windshield + Visor
            b.addTaperedBox(0f, 1.18f, 0.48f, 2.28f, 1.38f, 2.16f, 1.22f, 1.72f, topDz = -0.08f, r = pR, g = pG, b = pB)
            b.addTaperedBox(0f, 2.90f, 0.40f, 2.16f, 1.22f, 1.88f, 0.96f, 0.16f, topDz = -0.08f, r = pR * 1.05f, g = pG * 1.05f, b = pB * 1.05f)
            b.addTaperedBox(0f, 2.10f, 1.14f, 2.02f, 0.10f, 1.94f, 0.08f, 0.66f, topDz = -0.09f, r = 0.14f, g = 0.23f, b = 0.33f)
            b.addTaperedBox(0f, 2.76f, 1.14f, 2.16f, 0.24f, 2.10f, 0.18f, 0.16f, topDz = -0.04f, r = 0.84f, g = 0.87f, b = 0.91f)
            for (lx in listOf(-0.72f, -0.36f, 0f, 0.36f, 0.72f)) {
                b.addBox(lx, 2.96f, 1.02f, 0.10f, 0.07f, 0.10f, 1.0f, 0.66f, 0.08f)
            }
            if (spec.hoodStyle == HoodStyle.CHISELED_MACKO || spec.hoodStyle == HoodStyle.MUSCLE_WESTERNO) {
                b.addBox(0f, 3.12f, 0.96f, 1.56f, 0.12f, 0.14f, 0.18f, 0.20f, 0.22f)
                b.addBox(0f, 3.12f, 1.04f, 1.44f, 0.08f, 0.04f, 0.98f, 0.98f, 1.0f)
            }

            // Camarote / Sleeper Silhouette
            val sleeperH = when (spec.hoodStyle) {
                HoodStyle.AERO_SLOPED, HoodStyle.AERO_VOLVOX_US -> 2.18f
                HoodStyle.LONG_NOSE_389 -> 1.92f
                HoodStyle.CHISELED_MACKO -> 1.72f
                else -> 1.84f
            }
            val sleeperLen = if (spec.hoodStyle == HoodStyle.CHISELED_MACKO) 1.56f else 1.82f
            b.addTaperedBox(0f, 1.08f, -1.04f, 2.34f, sleeperLen, 2.22f, sleeperLen * 0.95f, sleeperH, r = pR, g = pG, b = pB)
            b.addTaperedBox(0f, 1.08f + sleeperH, -1.04f, 2.22f, sleeperLen * 0.95f, 1.84f, sleeperLen * 0.80f, 0.24f, r = pR * 1.06f, g = pG * 1.06f, b = pB * 1.06f)
            if (spec.hoodStyle == HoodStyle.AERO_SLOPED || spec.hoodStyle == HoodStyle.LONG_NOSE_389 || spec.hoodStyle == HoodStyle.AERO_VOLVOX_US) {
                b.addBox(-1.17f, 2.20f, -1.96f, 0.08f, 2.15f, 0.42f, pR * 0.92f, pG * 0.92f, pB * 0.92f)
                b.addBox(1.17f, 2.20f, -1.96f, 0.08f, 2.15f, 0.42f, pR * 0.92f, pG * 0.92f, pB * 0.92f)
            }
            b.addBox(0f, 1.72f, -1.04f, 2.35f, 0.20f, sleeperLen - 0.04f, aR, aG, aB)
            b.addBox(-1.17f, 2.18f, -1.08f, 0.05f, 0.40f, 0.64f, 0.15f, 0.22f, 0.30f)
            b.addBox(1.17f, 2.18f, -1.08f, 0.05f, 0.40f, 0.64f, 0.15f, 0.22f, 0.30f)

            // West-Coast Chrome Mirrors, Dual Air Horns, Coiled Rear Air Lines & Heroic Big-Rigs Dual Chrome Stacks
            for (side in listOf(-1f, 1f)) {
                b.addBox(side * 1.24f, 2.48f, 0.90f, 0.28f, 0.045f, 0.045f, 0.90f, 0.92f, 0.96f)
                b.addBox(side * 1.24f, 1.98f, 0.90f, 0.28f, 0.045f, 0.045f, 0.90f, 0.92f, 0.96f)
                b.addTaperedBox(side * 1.39f, 1.94f, 0.92f, 0.14f, 0.20f, 0.12f, 0.18f, 0.56f, r = 0.88f, g = 0.91f, b = 0.95f)
                b.addCylinderY(side * 1.39f, 1.74f, 0.92f, 0.08f, 0.08f, 0.16f, 8, 0.86f, 0.89f, 0.94f) // Convex spot mirror
                // Roof-mounted chrome twin air horns
                b.addCylinderZ(side * 0.72f, 3.04f, 0.35f, 1.06f, 0.065f, 8, 0.92f, 0.94f, 0.97f, domedCaps = true)
                b.addCylinderZ(side * 0.72f, 3.04f, 1.02f, 1.16f, 0.105f, 10, 0.94f, 0.96f, 0.99f)
                // Side rocker diamond-plate chrome trim + boarding steps under cab doors
                b.addBox(side * 1.16f, 1.02f, 0.48f, 0.14f, 0.08f, 1.18f, 0.86f, 0.89f, 0.93f)
                b.addBox(side * 1.14f, 0.72f, 0.48f, 0.12f, 0.06f, 0.92f, 0.80f, 0.84f, 0.89f)
                // Ribbed stainless straps around diesel fuel tanks
                b.addCylinderZ(side * 1.05f, 0.80f, -0.58f, -0.50f, 0.328f, 10, 0.16f, 0.17f, 0.20f)
                b.addCylinderZ(side * 1.05f, 0.80f, -1.10f, -1.02f, 0.328f, 10, 0.16f, 0.17f, 0.20f)
                // Quarter fenders over drive axles
                b.addTaperedBox(side * 1.08f, 1.06f, -1.42f, 0.48f, 0.52f, 0.44f, 0.34f, 0.14f, r = 0.86f, g = 0.89f, b = 0.94f)
            }
            // Bold Big Rigs front chrome bumper grille guard / tow hooks + rear deck plate & coiled air hoses
            b.addBox(-0.62f, 0.44f, 3.22f, 0.14f, 0.12f, 0.18f, 0.92f, 0.94f, 0.97f)
            b.addBox(0.62f, 0.44f, 3.22f, 0.14f, 0.12f, 0.18f, 0.92f, 0.94f, 0.97f)
            b.addBox(0f, 1.02f, -1.78f, 1.48f, 0.08f, 0.72f, 0.78f, 0.81f, 0.86f) // Diamond-plate catwalk
            b.addBox(-0.26f, 1.66f, -2.02f, 0.06f, 0.92f, 0.06f, 0.88f, 0.18f, 0.16f) // Red emergency air line
            b.addBox(0.26f, 1.66f, -2.02f, 0.06f, 0.92f, 0.06f, 0.16f, 0.44f, 0.92f) // Blue service air line
            b.addBox(0f, 2.70f, -1.96f, 0.44f, 0.12f, 0.08f, 0.98f, 0.96f, 0.84f) // Rear cab work light
            if (spec.hoodStyle != HoodStyle.AERO_SLOPED && spec.hoodStyle != HoodStyle.AERO_VOLVOX_US) {
                val stackH = if (spec.hoodStyle == HoodStyle.LONG_NOSE_389) 2.95f else 2.68f
                for (sx in listOf(-1.22f, 1.22f)) {
                    b.addCylinderY(sx, 0.92f, -0.20f, 0.125f, 0.125f, stackH, 10, 0.92f, 0.94f, 0.97f) // Chunky chrome stack
                    b.addCylinderY(sx, 1.18f, -0.20f, 0.15f, 0.15f, 1.42f, 10, 0.78f, 0.82f, 0.87f) // Perforated heat shield
                    b.addTaperedBox(sx, 0.92f + stackH, -0.28f, 0.22f, 0.22f, 0.18f, 0.22f, 0.30f, topDz = -0.14f, r = 0.94f, g = 0.96f, b = 0.99f) // Curved miter cut tip
                }
            } else {
                // Hidden rear sleeper fairing chrome trim + dual lower exhaust tips for aero rigs
                for (sx in listOf(-1.02f, 1.02f)) {
                    b.addCylinderY(sx, 1.02f, -1.94f, 0.095f, 0.095f, 2.05f, 8, 0.86f, 0.89f, 0.94f)
                }
            }
            // Prominent chrome grille bars across front nose for aggressive Big Rigs presence
            if (spec.hoodStyle == HoodStyle.CLASSIC_SQUARE || spec.hoodStyle == HoodStyle.LONG_NOSE_389) {
                val gz = if (spec.hoodStyle == HoodStyle.LONG_NOSE_389) 3.22f else 2.92f
                for (gx in floatArrayOf(-0.36f, -0.18f, 0f, 0.18f, 0.36f)) {
                    b.addBox(gx, 1.62f, gz + 0.02f, 0.045f, 0.86f, 0.04f, 0.94f, 0.96f, 0.99f)
                }
                // Heavy chrome tubular bumper bullbar
                b.addBox(0f, 0.92f, gz + 0.26f, 1.62f, 0.08f, 0.08f, 0.92f, 0.94f, 0.98f)
                b.addBox(-0.68f, 0.68f, gz + 0.26f, 0.08f, 0.54f, 0.08f, 0.92f, 0.94f, 0.98f)
                b.addBox(0.68f, 0.68f, gz + 0.26f, 0.08f, 0.54f, 0.08f, 0.92f, 0.94f, 0.98f)
            }
        }

        if (includeWheels) {
            val frontZ = if (isEuroCoe) 1.55f else 2.25f
            b.addWheelX(-1.10f, 0.52f, frontZ, 0.30f, 0.52f)
            b.addWheelX(1.10f, 0.52f, frontZ, 0.30f, 0.52f)
            b.addWheelX(-1.08f, 0.52f, -1.85f, 0.42f, 0.52f)
            b.addWheelX(1.08f, 0.52f, -1.85f, 0.42f, 0.52f)
            b.addWheelX(-1.08f, 0.52f, -3.15f, 0.42f, 0.52f)
            b.addWheelX(1.08f, 0.52f, -3.15f, 0.42f, 0.52f)
        }
        return b.build()
    }

    /**
     * Centered commercial semi-truck wheel mesh (origin at axle center) with visible alloy spokes
     * & lug bolts so spinning forward/reverse and front steering read unmistakably in 3D.
     */
    fun buildTruckWheelMesh(width: Float, radius: Float): MeshData {
        val b = LowPolyBuilder()
        b.addWheelX(0f, 0f, 0f, width, radius, sides = 20)
        val hx = width * 0.5f
        val spokeCount = 5
        for (i in 0 until spokeCount) {
            val ang = (i * (2.0 * Math.PI / spokeCount)).toFloat()
            val cy = sin(ang) * (radius * 0.42f)
            val cz = cos(ang) * (radius * 0.42f)
            // Outer & inner high-contrast vent holes / lug markers so rotation pops visually
            b.addBox(hx + 0.008f, cy, cz, 0.018f, 0.075f, 0.075f, 0.14f, 0.16f, 0.19f)
            b.addBox(-hx - 0.008f, cy, cz, 0.018f, 0.075f, 0.075f, 0.14f, 0.16f, 0.19f)
            val lugY = sin(ang + 0.31f) * (radius * 0.28f)
            val lugZ = cos(ang + 0.31f) * (radius * 0.28f)
            b.addBox(hx + 0.016f, lugY, lugZ, 0.022f, 0.042f, 0.042f, 0.94f, 0.96f, 1.0f)
            b.addBox(-hx - 0.016f, lugY, lugZ, 0.022f, 0.042f, 0.042f, 0.94f, 0.96f, 1.0f)
        }
        // Subtle tire sidewall tread marks around circumference
        for (i in 0 until 8) {
            val ang = (i * (2.0 * Math.PI / 8.0)).toFloat()
            val ty = sin(ang) * (radius * 0.78f)
            val tz = cos(ang) * (radius * 0.78f)
            b.addBox(hx + 0.004f, ty, tz, 0.010f, 0.035f, 0.085f, 0.24f, 0.26f, 0.30f)
            b.addBox(-hx - 0.004f, ty, tz, 0.010f, 0.035f, 0.085f, 0.24f, 0.26f, 0.30f)
        }
        return b.build()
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

        // Heavy I-beam chassis, crossmembers, air-ride suspension bags, spare tire, landing gear with crank, DOT underride bar & mudflaps
        val deckY = if (type == TrailerType.LOWBOY) 0.78f else 1.18f
        b.addBox(0f, deckY, -5.6f, 2.18f, 0.20f, 11.2f, 0.17f, 0.19f, 0.22f)
        for (cz in floatArrayOf(-1.4f, -3.6f, -5.8f, -7.8f)) {
            b.addBox(0f, deckY - 0.08f, cz, 2.34f, 0.10f, 0.14f, 0.20f, 0.22f, 0.26f)
        }
        // Tandem air-ride suspension bogie frame, air springs (bellows), shock absorbers & axles
        b.addBox(0f, 0.86f, -9.72f, 1.98f, 0.18f, 2.45f, 0.14f, 0.15f, 0.18f)
        for (az in floatArrayOf(-9.1f, -10.35f)) {
            b.addCylinderZ(-0.92f, 0.56f, az - 0.06f, az + 0.06f, 0.08f, 8, 0.18f, 0.20f, 0.22f)
            b.addBox(0f, 0.52f, az, 1.92f, 0.10f, 0.10f, 0.13f, 0.14f, 0.16f) // Axle beam
            b.addCylinderY(-0.62f, 0.60f, az, 0.14f, 0.14f, 0.26f, 10, 0.08f, 0.09f, 0.10f) // Air bag L
            b.addCylinderY(0.62f, 0.60f, az, 0.14f, 0.14f, 0.26f, 10, 0.08f, 0.09f, 0.10f) // Air bag R
            b.addCylinderY(-0.50f, 0.58f, az + 0.18f, 0.032f, 0.032f, 0.34f, 6, 0.72f, 0.74f, 0.78f) // Shock L
            b.addCylinderY(0.50f, 0.58f, az + 0.18f, 0.032f, 0.032f, 0.34f, 6, 0.72f, 0.74f, 0.78f) // Shock R
        }
        // Underbody aluminum air reservoir tanks + tool box
        b.addCylinderZ(-0.48f, 0.86f, -8.3f, -7.5f, 0.13f, 10, 0.64f, 0.68f, 0.72f)
        b.addBox(0.84f, 0.86f, -4.4f, 0.62f, 0.44f, 0.88f, 0.76f, 0.79f, 0.84f) // Stainless side toolbox
        // Spare tire rack under mid-trailer
        b.addCylinderY(-0.55f, deckY - 0.34f, -5.4f, 0.44f, 0.44f, 0.24f, 14, 0.10f, 0.11f, 0.13f)
        // Landing gear legs + diagonal brace + hand crank on right side
        b.addBox(-0.78f, 0.72f, -2.1f, 0.16f, 0.88f, 0.16f, 0.20f, 0.22f, 0.25f)
        b.addBox(0.78f, 0.72f, -2.1f, 0.16f, 0.88f, 0.16f, 0.20f, 0.22f, 0.25f)
        b.addBox(-0.78f, 0.32f, -2.1f, 0.28f, 0.08f, 0.28f, 0.16f, 0.18f, 0.20f)
        b.addBox(0.78f, 0.32f, -2.1f, 0.28f, 0.08f, 0.28f, 0.16f, 0.18f, 0.20f)
        b.addBox(0f, 0.62f, -2.1f, 1.56f, 0.08f, 0.08f, 0.24f, 0.26f, 0.30f) // Cross-shaft
        b.addBox(-1.02f, 0.90f, -2.1f, 0.32f, 0.05f, 0.05f, 0.72f, 0.75f, 0.80f) // Hand crank arm
        b.addBox(-1.18f, 0.90f, -1.96f, 0.05f, 0.05f, 0.28f, 0.14f, 0.15f, 0.17f) // Crank grip
        // DOT underride bumper with red/white reflective tape & heavy rubber dock bumpers
        b.addBox(0f, 0.74f, -11.30f, 2.34f, 0.18f, 0.14f, 0.82f, 0.84f, 0.88f)
        for (i in 0 until 8) {
            val sx = -0.98f + i * 0.28f
            val isRed = i % 2 == 0
            b.addBox(sx, 0.74f, -11.38f, 0.24f, 0.10f, 0.02f, if (isRed) 0.95f else 0.98f, if (isRed) 0.14f else 0.98f, if (isRed) 0.14f else 0.98f)
        }
        b.addBox(-1.02f, 1.18f, -11.34f, 0.24f, 0.24f, 0.12f, 0.09f, 0.10f, 0.12f) // Rubber bumper L
        b.addBox(1.02f, 1.18f, -11.34f, 0.24f, 0.24f, 0.12f, 0.09f, 0.10f, 0.12f) // Rubber bumper R
        // Side DOT red/white reflective tape strips along both rails
        if (type != TrailerType.LOWBOY) {
            for (i in 0 until 14) {
                val sz = -0.7f - i * 0.76f
                val isRed = i % 2 == 0
                val tr = if (isRed) 0.94f else 0.98f
                val tg = if (isRed) 0.14f else 0.98f
                val tb = if (isRed) 0.14f else 0.98f
                b.addBox(-1.25f, deckY + 0.12f, sz, 0.03f, 0.07f, 0.36f, tr, tg, tb)
                b.addBox(1.25f, deckY + 0.12f, sz, 0.03f, 0.07f, 0.36f, tr, tg, tb)
            }
        }
        // Mudflaps + chrome hanger bars + rear license plate bezel
        b.addBox(-1.04f, 0.84f, -11.02f, 0.58f, 0.06f, 0.07f, 0.82f, 0.85f, 0.90f)
        b.addBox(1.04f, 0.84f, -11.02f, 0.58f, 0.06f, 0.07f, 0.82f, 0.85f, 0.90f)
        b.addBox(-1.04f, 0.56f, -11.02f, 0.54f, 0.52f, 0.05f, 0.10f, 0.11f, 0.13f)
        b.addBox(1.04f, 0.56f, -11.02f, 0.54f, 0.52f, 0.05f, 0.10f, 0.11f, 0.13f)
        b.addBox(0f, 0.98f, -11.31f, 0.36f, 0.18f, 0.03f, 0.90f, 0.92f, 0.94f)

        when (type) {
            TrailerType.DRY_VAN -> {
                b.addTaperedBox(0f, 1.28f, -5.6f, 2.48f, 11.35f, 2.42f, 11.25f, 2.52f, r = 0.90f, g = 0.91f, b = 0.94f)
                b.addTaperedBox(0f, 3.80f, -5.6f, 2.42f, 11.25f, 2.14f, 11.05f, 0.18f, r = 0.84f, g = 0.86f, b = 0.90f)
                // Dense corrugated aluminum side ribs & upper marker lamps
                for (i in 0 until 15) {
                    val rz = -0.55f - i * 0.72f
                    b.addBox(0f, 2.54f, rz, 2.505f, 2.38f, 0.045f, 0.82f, 0.84f, 0.88f)
                    if (i % 3 == 0) {
                        b.addBox(-1.26f, 1.38f, rz, 0.04f, 0.08f, 0.14f, 1.0f, 0.66f, 0.08f)
                        b.addBox(1.26f, 1.38f, rz, 0.04f, 0.08f, 0.14f, 1.0f, 0.66f, 0.08f)
                        b.addBox(-1.24f, 3.74f, rz, 0.04f, 0.07f, 0.12f, 1.0f, 0.64f, 0.08f)
                        b.addBox(1.24f, 3.74f, rz, 0.04f, 0.07f, 0.12f, 1.0f, 0.64f, 0.08f)
                    }
                }
                // Aluminum front corner caps & air-line gladhands
                b.addBox(-1.21f, 2.52f, 0.04f, 0.10f, 2.46f, 0.10f, 0.82f, 0.85f, 0.90f)
                b.addBox(1.21f, 2.52f, 0.04f, 0.10f, 2.46f, 0.10f, 0.82f, 0.85f, 0.90f)
                b.addBox(-0.18f, 1.72f, 0.10f, 0.08f, 0.10f, 0.08f, 0.92f, 0.18f, 0.14f)
                b.addBox(0.18f, 1.72f, 0.10f, 0.08f, 0.10f, 0.08f, 0.16f, 0.44f, 0.92f)
                // Aerodynamic side skirts with bottom rubber trim
                b.addTaperedBox(-1.18f, 0.72f, -5.6f, 0.08f, 5.4f, 0.08f, 5.9f, 0.56f, r = 0.20f, g = 0.22f, b = 0.26f)
                b.addTaperedBox(1.18f, 0.72f, -5.6f, 0.08f, 5.4f, 0.08f, 5.9f, 0.56f, r = 0.20f, g = 0.22f, b = 0.26f)
                b.addBox(0f, 2.12f, -5.6f, 2.52f, 0.30f, 11.2f, aR, aG, aB)
                b.addBox(0f, 2.52f, -11.28f, 2.24f, 2.32f, 0.05f, 0.82f, 0.84f, 0.87f)
                // Four stainless vertical rear door lock rods + cam latches + hinges
                for (lx in floatArrayOf(-0.68f, -0.22f, 0.22f, 0.68f)) {
                    b.addCylinderY(lx, 1.38f, -11.32f, 0.022f, 0.022f, 2.24f, 6, 0.78f, 0.82f, 0.87f)
                    b.addBox(lx, 1.98f, -11.35f, 0.11f, 0.06f, 0.04f, 0.68f, 0.72f, 0.78f)
                }
                for (hy in floatArrayOf(1.62f, 2.26f, 2.90f, 3.48f)) {
                    b.addBox(-1.14f, hy, -11.30f, 0.12f, 0.08f, 0.04f, 0.70f, 0.74f, 0.78f)
                    b.addBox(1.14f, hy, -11.30f, 0.12f, 0.08f, 0.04f, 0.70f, 0.74f, 0.78f)
                }
                b.addBox(-0.92f, 1.32f, -11.32f, 0.34f, 0.16f, 0.06f, 0.96f, 0.14f, 0.14f)
                b.addBox(0.92f, 1.32f, -11.32f, 0.34f, 0.16f, 0.06f, 0.96f, 0.14f, 0.14f)
                b.addBox(0f, 3.74f, -11.26f, 0.56f, 0.08f, 0.06f, 0.96f, 0.16f, 0.14f)
            }
            TrailerType.REEFER -> {
                // Smooth white insulated box + front refrigeration condenser unit + stainless rear doors + ice-blue graphics
                b.addTaperedBox(0f, 1.28f, -5.82f, 2.50f, 10.90f, 2.44f, 10.80f, 2.58f, r = 0.96f, g = 0.97f, b = 0.99f)
                b.addTaperedBox(0f, 3.86f, -5.82f, 2.44f, 10.80f, 2.20f, 10.65f, 0.16f, r = 0.92f, g = 0.94f, b = 0.98f)
                // Front Thermo-King Refrigeration Unit with louvered grille & exhaust pipe
                b.addTaperedBox(0f, 2.25f, -0.10f, 1.62f, 0.55f, 1.50f, 0.48f, 1.48f, r = 0.86f, g = 0.89f, b = 0.93f)
                b.addBox(0f, 3.12f, 0.18f, 1.20f, 0.52f, 0.06f, 0.16f, 0.19f, 0.24f)
                for (vy in floatArrayOf(2.96f, 3.12f, 3.28f)) {
                    b.addBox(0f, vy, 0.21f, 1.14f, 0.04f, 0.02f, 0.58f, 0.62f, 0.68f)
                }
                b.addCylinderY(0.76f, 3.40f, -0.02f, 0.03f, 0.03f, 0.68f, 6, 0.62f, 0.66f, 0.70f) // Reefer exhaust
                b.addCylinderZ(0f, 0.90f, -2.9f, -1.8f, 0.26f, 10, 0.76f, 0.80f, 0.85f) // Reefer diesel belly tank
                b.addBox(-0.62f, 2.55f, 0.18f, 0.12f, 0.12f, 0.04f, 0.12f, 0.95f, 0.42f) // Green status light
                b.addBox(0f, 2.35f, -5.82f, 2.52f, 0.28f, 10.7f, 0.14f, 0.66f, 0.92f) // Ice-blue stripe
                b.addBox(0f, 2.52f, -11.28f, 2.26f, 2.34f, 0.05f, 0.90f, 0.92f, 0.95f)
                for (lx in floatArrayOf(-0.68f, -0.22f, 0.22f, 0.68f)) {
                    b.addCylinderY(lx, 1.38f, -11.32f, 0.022f, 0.022f, 2.24f, 6, 0.82f, 0.86f, 0.90f)
                }
                b.addBox(-0.92f, 1.32f, -11.32f, 0.34f, 0.16f, 0.06f, 0.96f, 0.14f, 0.14f)
                b.addBox(0.92f, 1.32f, -11.32f, 0.34f, 0.16f, 0.06f, 0.96f, 0.14f, 0.14f)
            }
            TrailerType.TANKER -> {
                // Polished mirror-aluminum cylindrical tank + circumferential stiffener rings + valve cabinet + ladder
                b.addCylinderZ(0f, 2.40f, -10.95f, -0.35f, 1.12f, 24, 0.90f, 0.92f, 0.96f, domedCaps = true)
                for (bz in listOf(-1.6f, -4.3f, -7.0f, -9.7f)) {
                    b.addCylinderZ(0f, 2.40f, bz - 0.12f, bz + 0.12f, 1.16f, 24, 0.74f, 0.78f, 0.84f)
                }
                b.addBox(0f, 1.65f, -5.6f, 2.24f, 0.18f, 10.6f, aR, aG, aB)
                b.addBox(0f, 3.56f, -5.6f, 0.72f, 0.08f, 9.4f, 0.42f, 0.45f, 0.48f) // Top catwalk
                b.addBox(-0.36f, 3.68f, -5.6f, 0.03f, 0.22f, 9.3f, 0.80f, 0.83f, 0.88f) // Safety rail L
                b.addBox(0.36f, 3.68f, -5.6f, 0.03f, 0.22f, 9.3f, 0.80f, 0.83f, 0.88f) // Safety rail R
                b.addBox(0.82f, 1.12f, -5.5f, 0.56f, 0.50f, 1.15f, 0.78f, 0.81f, 0.86f) // Side discharge valve box
                b.addCylinderZ(-1.08f, 1.16f, -8.2f, -2.6f, 0.09f, 8, 0.72f, 0.75f, 0.80f) // Hose tube
                for (hatchZ in listOf(-2.4f, -5.6f, -8.8f)) {
                    b.addCylinderY(0f, 3.52f, hatchZ, 0.28f, 0.26f, 0.16f, 16, 0.76f, 0.79f, 0.84f)
                }
                // Rear ladder rungs + hazard placards
                b.addBox(-0.22f, 2.25f, -11.24f, 0.05f, 2.40f, 0.05f, 0.72f, 0.75f, 0.80f)
                b.addBox(0.22f, 2.25f, -11.24f, 0.05f, 2.40f, 0.05f, 0.72f, 0.75f, 0.80f)
                for (ry in floatArrayOf(1.35f, 1.75f, 2.15f, 2.55f, 2.95f, 3.30f)) {
                    b.addBox(0f, ry, -11.24f, 0.44f, 0.04f, 0.04f, 0.78f, 0.81f, 0.86f)
                }
                b.addBox(0f, 1.45f, -11.22f, 0.36f, 0.36f, 0.04f, 0.96f, 0.35f, 0.10f)
                b.addBox(-1.18f, 2.02f, -5.6f, 0.04f, 0.36f, 0.36f, 0.96f, 0.35f, 0.10f)
                b.addBox(1.18f, 2.02f, -5.6f, 0.04f, 0.36f, 0.36f, 0.96f, 0.35f, 0.10f)
                b.addBox(-0.92f, 1.24f, -11.24f, 0.34f, 0.16f, 0.06f, 0.96f, 0.14f, 0.14f)
                b.addBox(0.92f, 1.24f, -11.24f, 0.34f, 0.16f, 0.06f, 0.96f, 0.14f, 0.14f)
            }
            TrailerType.FLATBED -> {
                b.addBox(0f, 1.32f, -5.6f, 2.48f, 0.20f, 11.4f, 0.40f, 0.29f, 0.18f) // Hardwood deck
                for (px in floatArrayOf(-1.0f, -0.5f, 0f, 0.5f, 1.0f)) {
                    b.addBox(px, 1.43f, -5.6f, 0.36f, 0.03f, 11.2f, 0.46f, 0.34f, 0.22f)
                }
                b.addBox(0f, 2.18f, -0.30f, 2.38f, 1.55f, 0.14f, 0.24f, 0.26f, 0.30f) // Headache rack
                b.addBox(-0.95f, 2.18f, -0.30f, 0.10f, 1.65f, 0.18f, 0.72f, 0.75f, 0.80f)
                b.addBox(0.95f, 2.18f, -0.30f, 0.10f, 1.65f, 0.18f, 0.72f, 0.75f, 0.80f)
                // Steel pipes + chained tie-down winches
                b.addCylinderZ(-0.64f, 1.86f, -6.6f, -1.7f, 0.44f, 12, 0.50f, 0.54f, 0.60f)
                b.addCylinderZ(0.64f, 1.86f, -6.6f, -1.7f, 0.44f, 12, 0.50f, 0.54f, 0.60f)
                for (sz in listOf(-2.4f, -4.1f, -5.8f)) {
                    b.addBox(0f, 1.92f, sz, 2.40f, 0.96f, 0.10f, 0.96f, 0.48f, 0.08f) // Ratchet straps
                    b.addBox(-1.26f, 1.32f, sz, 0.08f, 0.12f, 0.18f, 0.22f, 0.24f, 0.28f) // Winch spool L
                    b.addBox(1.26f, 1.32f, sz, 0.08f, 0.12f, 0.18f, 0.22f, 0.24f, 0.28f) // Winch spool R
                }
                b.addTaperedBox(0f, 1.44f, -9.1f, 1.96f, 2.6f, 1.84f, 2.3f, 0.85f, r = 0.94f, g = 0.68f, b = 0.10f)
                b.addTaperedBox(0f, 2.29f, -8.9f, 1.36f, 1.4f, 1.18f, 1.1f, 0.80f, r = 0.20f, g = 0.24f, b = 0.30f)
                b.addTaperedBox(0.55f, 2.10f, -7.8f, 0.26f, 1.6f, 0.22f, 1.2f, 0.95f, topDz = 0.35f, r = 0.94f, g = 0.68f, b = 0.10f)
                b.addBox(-0.92f, 1.22f, -11.30f, 0.34f, 0.16f, 0.06f, 0.96f, 0.14f, 0.14f)
                b.addBox(0.92f, 1.22f, -11.30f, 0.34f, 0.16f, 0.06f, 0.96f, 0.14f, 0.14f)
            }
            TrailerType.LOWBOY -> {
                // Gooseneck step-down heavy-haul bed + hydraulic rams + Caterpillar yellow excavator + oversize banner
                b.addBox(0f, 1.38f, -1.0f, 2.40f, 0.22f, 2.2f, 0.24f, 0.26f, 0.30f)
                b.addBox(0f, 0.94f, -6.2f, 2.64f, 0.20f, 8.2f, 0.22f, 0.24f, 0.28f)
                b.addBox(0f, 1.12f, -10.4f, 2.52f, 0.34f, 1.8f, 0.22f, 0.24f, 0.28f)
                b.addCylinderZ(-0.62f, 1.22f, -2.0f, -1.2f, 0.06f, 8, 0.78f, 0.80f, 0.86f) // Hydraulic neck ram
                b.addCylinderZ(0.62f, 1.22f, -2.0f, -1.2f, 0.06f, 8, 0.78f, 0.80f, 0.86f)
                b.addBox(-0.88f, 1.26f, -5.8f, 0.56f, 0.48f, 3.8f, 0.15f, 0.16f, 0.18f)
                b.addBox(0.88f, 1.26f, -5.8f, 0.56f, 0.48f, 3.8f, 0.15f, 0.16f, 0.18f)
                b.addTaperedBox(0f, 1.50f, -6.2f, 2.12f, 2.9f, 2.02f, 2.6f, 1.05f, r = 0.96f, g = 0.72f, b = 0.08f)
                b.addTaperedBox(0.45f, 2.55f, -5.6f, 1.05f, 1.35f, 0.92f, 1.10f, 1.05f, r = 0.16f, g = 0.20f, b = 0.26f)
                b.addTaperedBox(-0.32f, 2.25f, -4.3f, 0.36f, 2.8f, 0.30f, 2.2f, 1.35f, topDz = 0.95f, r = 0.96f, g = 0.72f, b = 0.08f)
                b.addCylinderY(-0.32f, 2.20f, -4.0f, 0.045f, 0.045f, 0.95f, 6, 0.82f, 0.85f, 0.90f) // Boom piston
                b.addTaperedBox(-0.32f, 2.00f, -2.5f, 0.32f, 0.95f, 0.28f, 0.65f, 1.45f, topDz = -0.35f, r = 0.96f, g = 0.72f, b = 0.08f)
                b.addTaperedBox(-0.32f, 1.18f, -2.8f, 0.88f, 0.88f, 0.82f, 0.68f, 0.74f, r = 0.20f, g = 0.22f, b = 0.25f)
                b.addBox(0f, 1.24f, -11.32f, 1.65f, 0.24f, 0.05f, 0.98f, 0.82f, 0.08f) // Oversize warning plate
                b.addBox(-1.26f, 1.35f, -10.8f, 0.24f, 0.22f, 0.04f, 0.96f, 0.18f, 0.12f)
                b.addBox(1.26f, 1.35f, -10.8f, 0.24f, 0.22f, 0.04f, 0.96f, 0.18f, 0.12f)
                b.addBox(-0.92f, 1.06f, -11.30f, 0.34f, 0.16f, 0.06f, 0.96f, 0.14f, 0.14f)
                b.addBox(0.92f, 1.06f, -11.30f, 0.34f, 0.16f, 0.06f, 0.96f, 0.14f, 0.14f)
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
     * Detailed 3D Cab Interior with unobstructed circular Speedometer & Tachometer gauge faces + Camarote sleeper.
     */
    fun buildCabInteriorAndSleeper(livery: TruckPaintLivery): MeshData {
        val b = LowPolyBuilder()
        val pR = livery.rgbPrimary[0]; val pG = livery.rgbPrimary[1]; val pB = livery.rgbPrimary[2]
        val aR = livery.rgbAccent[0]; val aG = livery.rgbAccent[1]; val aB = livery.rgbAccent[2]

        // Cabin floor & acoustic mat
        b.addBox(0f, 1.42f, -0.35f, 2.24f, 0.10f, 3.30f, 0.13f, 0.14f, 0.17f)
        // Sculpted headliner & overhead CB radio console shelf
        b.addTaperedBox(0f, 2.92f, -0.35f, 2.24f, 3.30f, 1.98f, 3.10f, 0.12f, r = 0.24f, g = 0.25f, b = 0.28f)
        b.addTaperedBox(0f, 2.75f, 0.88f, 1.78f, 0.42f, 1.92f, 0.46f, 0.16f, r = 0.15f, g = 0.17f, b = 0.20f)
        b.addBox(0.32f, 2.80f, 0.90f, 0.44f, 0.11f, 0.20f, 0.10f, 0.11f, 0.13f)
        b.addBox(0.32f, 2.80f, 0.79f, 0.24f, 0.04f, 0.02f, 0.12f, 0.88f, 0.45f)
        b.addBox(0.48f, 2.86f, 1.04f, 0.38f, 0.03f, 0.18f, 0.14f, 0.15f, 0.18f)
        b.addBox(-0.48f, 2.86f, 1.04f, 0.38f, 0.03f, 0.18f, 0.14f, 0.15f, 0.18f)

        // Right passenger door
        b.addBox(-1.10f, 1.78f, 0.44f, 0.08f, 0.72f, 1.48f, 0.20f, 0.22f, 0.25f)
        b.addBox(-1.02f, 1.92f, 0.44f, 0.12f, 0.10f, 0.75f, 0.30f, 0.26f, 0.22f)
        b.addBox(-1.09f, 2.48f, 0.44f, 0.06f, 0.08f, 1.42f, pR * 0.82f, pG * 0.82f, pB * 0.82f)

        // Slim A-pillars & grab bar
        b.addTaperedBox(-1.06f, 2.08f, 1.15f, 0.09f, 0.09f, 0.09f, 0.08f, 0.86f, topDz = -0.09f, r = pR * 0.78f, g = pG * 0.78f, b = pB * 0.78f)
        b.addTaperedBox(1.06f, 2.08f, 1.15f, 0.09f, 0.09f, 0.09f, 0.08f, 0.86f, topDz = -0.09f, r = pR * 0.78f, g = pG * 0.78f, b = pB * 0.78f)
        b.addCylinderY(0.99f, 2.12f, 1.04f, 0.016f, 0.016f, 0.42f, 6, 0.82f, 0.85f, 0.89f)
        b.addTaperedBox(0f, 2.08f, 1.16f, 0.05f, 0.07f, 0.05f, 0.06f, 0.86f, topDz = -0.09f, r = 0.18f, g = 0.19f, b = 0.22f)

        // Modern Curved Digital Cockpit Dashboard Binnacle (unobstructed directly above wheel at y=2.21, z=0.88)
        b.addTaperedBox(0f, 1.56f, 1.10f, 2.12f, 0.46f, 2.08f, 0.40f, 0.72f, topDz = 0.04f, r = 0.11f, g = 0.12f, b = 0.15f)
        b.addTaperedBox(0.48f, 2.31f, 0.96f, 0.76f, 0.24f, 0.70f, 0.20f, 0.055f, r = 0.08f, g = 0.09f, b = 0.12f) // Sleek low-glare hood pad
        // Matte graphite bezel with thin satin-aluminum accent trim
        b.addTaperedBox(0.48f, 2.08f, 0.90f, 0.68f, 0.06f, 0.64f, 0.05f, 0.24f, topDz = 0.01f, r = 0.09f, g = 0.10f, b = 0.13f)
        b.addBox(0.48f, 2.09f, 0.873f, 0.56f, 0.010f, 0.012f, 0.62f, 0.68f, 0.76f)
        b.addBox(0.48f, 2.31f, 0.873f, 0.56f, 0.010f, 0.012f, 0.62f, 0.68f, 0.76f)
        // Dark OLED backing recess (live digital KM/H screen texture renders right over z=0.865)
        b.addBox(0.48f, 2.20f, 0.878f, 0.54f, 0.205f, 0.014f, 0.02f, 0.03f, 0.05f)

        // Center angled switch & air brake valve panel (modern gloss-black + glowing rocker switches)
        b.addBox(-0.10f, 2.12f, 0.91f, 0.36f, 0.24f, 0.08f, 0.09f, 0.10f, 0.13f)
        b.addBox(-0.02f, 2.14f, 0.86f, 0.052f, 0.052f, 0.05f, 0.96f, 0.80f, 0.10f) // Yellow tractor brake
        b.addBox(-0.15f, 2.14f, 0.86f, 0.052f, 0.052f, 0.05f, 0.92f, 0.18f, 0.18f) // Red trailer brake
        for (i in 0 until 4) {
            val sx = -0.22f + i * 0.07f
            b.addBox(sx, 2.04f, 0.865f, 0.032f, 0.036f, 0.02f, 0.16f, 0.72f, 0.96f)
        }
        // Walnut wood & brushed-aluminum horizontal dashboard accent strip
        b.addBox(-0.36f, 2.25f, 0.915f, 1.06f, 0.038f, 0.025f, 0.36f, 0.20f, 0.11f)
        b.addBox(-0.36f, 2.275f, 0.912f, 1.06f, 0.010f, 0.026f, 0.70f, 0.74f, 0.80f)
        // Overhead cab dome light lens (warms interior when toggled ON!)
        b.addBox(0f, 2.885f, 0.48f, 0.28f, 0.025f, 0.14f, 0.96f, 0.86f, 0.64f)
        // Coiled CB radio mic cord descending softly near passenger dash
        b.addCylinderY(0.18f, 2.38f, 0.86f, 0.016f, 0.012f, 0.38f, 6, 0.10f, 0.11f, 0.13f)

        // Aligned Steering Column connecting dash to wheel hub (0.48, 2.11, 0.62)
        b.addTaperedBox(0.48f, 1.98f, 0.80f, 0.10f, 0.32f, 0.08f, 0.26f, 0.16f, topDz = -0.14f, r = 0.14f, g = 0.15f, b = 0.18f)

        // Compact Center Transmission Tunnel, Dual Cupholders & Shifter Boot at z = 0.45
        b.addTaperedBox(0.04f, 1.46f, 0.45f, 0.30f, 0.56f, 0.26f, 0.48f, 0.08f, r = 0.12f, g = 0.13f, b = 0.16f)
        b.addCylinderY(-0.04f, 1.54f, 0.64f, 0.042f, 0.042f, 0.03f, 10, 0.08f, 0.09f, 0.11f) // Cupholder L
        b.addCylinderY(0.12f, 1.54f, 0.64f, 0.042f, 0.042f, 0.03f, 10, 0.08f, 0.09f, 0.11f) // Cupholder R
        b.addTaperedBox(0.04f, 1.53f, 0.42f, 0.16f, 0.16f, 0.09f, 0.09f, 0.07f, r = 0.08f, g = 0.09f, b = 0.10f)

        // Two-Tone Stitched Air-Ride Leather Seats with Side Bolsters & Fold-down Armrests
        for (sx in listOf(0.52f, -0.52f)) {
            b.addTaperedBox(sx, 1.65f, 0.28f, 0.52f, 0.52f, 0.48f, 0.48f, 0.14f, r = 0.20f, g = 0.17f, b = 0.16f)
            b.addBox(sx, 1.725f, 0.28f, 0.30f, 0.025f, 0.40f, 0.34f, 0.24f, 0.18f) // Saddle leather seat insert
            b.addTaperedBox(sx, 1.78f, 0.06f, 0.48f, 0.14f, 0.44f, 0.11f, 0.56f, topDz = -0.05f, r = 0.20f, g = 0.17f, b = 0.16f)
            b.addBox(sx, 2.04f, 0.125f, 0.28f, 0.40f, 0.03f, 0.34f, 0.24f, 0.18f) // Backrest quilted panel
            // Side bolsters + inner/outer armrests
            b.addBox(sx - 0.23f, 2.00f, 0.11f, 0.06f, 0.46f, 0.10f, 0.16f, 0.14f, 0.14f)
            b.addBox(sx + 0.23f, 2.00f, 0.11f, 0.06f, 0.46f, 0.10f, 0.16f, 0.14f, 0.14f)
            val innerSide = if (sx > 0f) -0.27f else 0.27f
            b.addBox(sx + innerSide, 1.94f, 0.26f, 0.07f, 0.06f, 0.34f, 0.16f, 0.14f, 0.14f)
            b.addTaperedBox(sx, 2.34f, 0.01f, 0.28f, 0.11f, 0.24f, 0.09f, 0.18f, r = 0.26f, g = 0.22f, b = 0.20f)
        }

        // Visible sculpted exterior hood & mirror housing brackets
        b.addTaperedBox(0f, 1.78f, 1.85f, 1.44f, 1.46f, 1.16f, 1.38f, 0.16f, topDz = -0.03f, r = pR, g = pG, b = pB)
        b.addBox(0f, 1.94f, 1.85f, 0.14f, 0.03f, 1.25f, aR, aG, aB)
        b.addCylinderY(-0.74f, 1.72f, 1.94f, 0.02f, 0.02f, 0.24f, 6, 0.80f, 0.83f, 0.88f)
        b.addBox(-0.74f, 1.98f, 1.97f, 0.22f, 0.22f, 0.04f, 0.80f, 0.83f, 0.88f)
        b.addBox(-0.20f, 2.74f, 1.06f, 0.36f, 0.17f, 0.04f, 0.16f, 0.18f, 0.22f)
        b.addBox(1.06f, 2.38f, 1.05f, 0.04f, 0.04f, 0.14f, 0.78f, 0.80f, 0.84f)
        b.addBox(-1.06f, 2.38f, 1.05f, 0.04f, 0.04f, 0.14f, 0.78f, 0.80f, 0.84f)

        // Sleeper Berth / Camarote
        b.addBox(-1.12f, 2.18f, -1.10f, 0.08f, 1.48f, 1.76f, 0.24f, 0.22f, 0.20f)
        b.addBox(1.12f, 2.18f, -1.10f, 0.08f, 1.48f, 1.76f, 0.24f, 0.22f, 0.20f)
        b.addBox(0f, 2.18f, -1.96f, 2.24f, 1.48f, 0.08f, 0.22f, 0.20f, 0.18f)
        b.addBox(0f, 2.38f, -1.91f, 0.90f, 0.44f, 0.03f, 0.16f, 0.24f, 0.34f)
        b.addBox(0f, 1.62f, -1.35f, 2.10f, 0.24f, 1.05f, 0.34f, 0.20f, 0.12f)
        b.addTaperedBox(0f, 1.72f, -1.35f, 2.04f, 0.98f, 1.98f, 0.94f, 0.16f, r = 0.84f, g = 0.80f, b = 0.72f)
        b.addTaperedBox(0.18f, 1.79f, -1.35f, 1.38f, 0.96f, 1.32f, 0.92f, 0.12f, r = 0.68f, g = 0.22f, b = 0.16f)
        b.addTaperedBox(-0.78f, 1.86f, -1.35f, 0.38f, 0.64f, 0.30f, 0.54f, 0.12f, r = 0.95f, g = 0.95f, b = 0.96f)
        b.addTaperedBox(0f, 2.57f, -1.68f, 1.98f, 0.40f, 2.08f, 0.46f, 0.34f, r = 0.34f, g = 0.20f, b = 0.11f)
        b.addBox(0f, 2.86f, -1.25f, 0.26f, 0.06f, 0.26f, 1.0f, 0.78f, 0.32f)
        b.addTaperedBox(-0.98f, 1.54f, -0.25f, 0.26f, 0.14f, 0.20f, 0.12f, 1.36f, r = 0.52f, g = 0.16f, b = 0.14f)
        b.addTaperedBox(0.98f, 1.54f, -0.25f, 0.26f, 0.14f, 0.20f, 0.12f, 1.36f, r = 0.52f, g = 0.16f, b = 0.14f)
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
        b.addBox(0f, 0.38f, -0.69f, 0.09f, 0.74f, 1.34f, 0.21f, 0.23f, 0.26f)
        b.addBox(0.045f, 0.38f, -0.69f, 0.03f, 0.74f, 1.34f, pR, pG, pB)
        b.addBox(-0.06f, 0.48f, -0.68f, 0.10f, 0.09f, 0.68f, 0.30f, 0.26f, 0.22f)
        b.addBox(-0.04f, 0.66f, -0.92f, 0.04f, 0.06f, 0.14f, 0.84f, 0.86f, 0.90f)
        b.addBox(0.07f, 0.52f, -1.06f, 0.03f, 0.07f, 0.18f, 0.84f, 0.86f, 0.90f)
        b.addBox(0.01f, 1.06f, -0.05f, 0.07f, 0.66f, 0.08f, pR * 0.85f, pG * 0.85f, pB * 0.85f)
        b.addBox(0.01f, 1.06f, -1.32f, 0.07f, 0.66f, 0.08f, pR * 0.85f, pG * 0.85f, pB * 0.85f)
        b.addBox(0.01f, 1.38f, -0.68f, 0.07f, 0.07f, 1.34f, pR * 0.88f, pG * 0.88f, pB * 0.88f)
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
        b.addBox(0f, 0f, 0f, 0.28f, 0.15f, 0.05f, r, g, bl)
        return b.build()
    }

    /**
     * Full 3D toroidal steering wheel with V-dropped lower spokes so 3D dash gauges above remain 100% clear!
     */
    fun buildSteeringWheelMesh(): MeshData {
        val b = LowPolyBuilder()
        val majorR = 0.185f
        val minorR = 0.020f
        val ringSides = 32
        val tubeSides = 12
        val rStep = (2.0 * Math.PI / ringSides).toFloat()
        val tStep = (2.0 * Math.PI / tubeSides).toFloat()

        for (i in 0 until ringSides) {
            val a0 = i * rStep
            val a1 = (i + 1) * rStep
            val ca0 = cos(a0); val sa0 = sin(a0)
            val ca1 = cos(a1); val sa1 = sin(a1)
            val isTopMarker = (a0 > 1.38f && a0 < 1.76f)
            val rimR = if (isTopMarker) 0.95f else 0.13f
            val rimG = if (isTopMarker) 0.62f else 0.14f
            val rimB = if (isTopMarker) 0.10f else 0.17f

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

        // Open-top Y/V brushed aluminum spokes + center horn cap
        b.addTaperedBox(-majorR * 0.45f, -0.042f, 0.012f, majorR * 0.85f, 0.018f, majorR * 0.85f, 0.018f, 0.028f, topDx = 0.03f, r = 0.78f, g = 0.81f, b = 0.86f)
        b.addTaperedBox(majorR * 0.45f, -0.042f, 0.012f, majorR * 0.85f, 0.018f, majorR * 0.85f, 0.018f, 0.028f, topDx = -0.03f, r = 0.78f, g = 0.81f, b = 0.86f)
        b.addBox(0f, -majorR * 0.46f, 0.012f, 0.038f, majorR * 0.84f, 0.018f, 0.78f, 0.81f, 0.86f)
        b.addCylinderZ(0f, 0f, -0.018f, 0.034f, 0.054f, 12, 0.14f, 0.15f, 0.18f, domedCaps = true)
        b.addCylinderZ(0f, 0f, -0.028f, -0.016f, 0.022f, 10, 0.96f, 0.64f, 0.10f, domedCaps = false)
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
            val b = LowPolyBuilder()
            b.addCylinderY(0f, 0f, 0f, 0.30f, 0.22f, 4.3f, 12, 0.22f, 0.54f, 0.22f)
            b.addSmoothEllipsoid(0f, 4.3f, 0f, 0.22f, 0.28f, 0.22f, 10, 5, 0.25f, 0.58f, 0.25f, 0.18f, 0.45f, 0.18f)
            b.addSmoothEllipsoid(-0.54f, 2.25f, 0f, 0.42f, 0.20f, 0.20f, 10, 5, 0.23f, 0.56f, 0.23f, 0.18f, 0.44f, 0.18f)
            b.addCylinderY(-0.80f, 2.25f, 0f, 0.19f, 0.14f, 1.45f, 10, 0.22f, 0.54f, 0.22f)
            b.addSmoothEllipsoid(-0.80f, 3.70f, 0f, 0.14f, 0.20f, 0.14f, 8, 4, 0.25f, 0.58f, 0.25f, 0.18f, 0.45f, 0.18f)
            b.addSmoothEllipsoid(0.50f, 1.78f, 0f, 0.40f, 0.19f, 0.19f, 10, 5, 0.23f, 0.56f, 0.23f, 0.18f, 0.44f, 0.18f)
            b.addCylinderY(0.76f, 1.78f, 0f, 0.18f, 0.13f, 1.25f, 10, 0.22f, 0.54f, 0.22f)
            b.addSmoothEllipsoid(0.76f, 3.03f, 0f, 0.13f, 0.18f, 0.13f, 8, 4, 0.25f, 0.58f, 0.25f, 0.18f, 0.45f, 0.18f)
            map[PropKind.CACTUS_SAGUARO] = b.build()
        }

        run {
            val b = LowPolyBuilder()
            b.addSmoothEllipsoid(0f, 0.55f, 0f, 0.34f, 0.52f, 0.13f, 10, 6, 0.28f, 0.62f, 0.28f, 0.18f, 0.44f, 0.18f)
            b.addSmoothEllipsoid(-0.34f, 1.02f, 0.05f, 0.24f, 0.38f, 0.11f, 8, 5, 0.30f, 0.64f, 0.30f, 0.18f, 0.46f, 0.18f)
            b.addSmoothEllipsoid(0.32f, 1.08f, -0.04f, 0.22f, 0.36f, 0.11f, 8, 5, 0.26f, 0.58f, 0.26f, 0.17f, 0.42f, 0.17f)
            map[PropKind.CACTUS_NOPAL] = b.build()
        }

        run {
            val b = LowPolyBuilder()
            b.addCylinderY(0f, 0f, 0f, 0.26f, 0.16f, 1.9f, 12, 0.38f, 0.24f, 0.13f)
            b.addCylinderY(0f, 1.4f, 0f, 1.90f, 0.24f, 2.5f, 14, 0.11f, 0.36f, 0.16f)
            b.addCylinderY(0f, 2.7f, 0f, 1.50f, 0.18f, 2.3f, 14, 0.14f, 0.44f, 0.19f)
            b.addCylinderY(0f, 3.9f, 0f, 1.06f, 0.10f, 2.1f, 14, 0.17f, 0.50f, 0.22f)
            b.addSmoothEllipsoid(0f, 6.0f, 0f, 0.22f, 0.55f, 0.22f, 8, 4, 0.20f, 0.56f, 0.24f, 0.14f, 0.42f, 0.18f)
            map[PropKind.PINE_TREE] = b.build()
        }

        run {
            val b = LowPolyBuilder()
            b.addCylinderY(0f, 0f, 0f, 0.26f, 0.15f, 5.4f, 12, 0.46f, 0.34f, 0.21f)
            for (i in 0 until 8) {
                val ang = i * (2f * Math.PI.toFloat() / 8f)
                val fx = cos(ang) * 1.10f
                val fz = sin(ang) * 1.10f
                val f2x = cos(ang) * 2.05f
                val f2z = sin(ang) * 2.05f
                b.addSmoothEllipsoid(fx, 5.25f, fz, 1.15f, 0.16f, 0.34f, 8, 4, 0.18f, 0.62f, 0.23f, 0.10f, 0.40f, 0.14f)
                b.addSmoothEllipsoid(f2x, 4.78f, f2z, 0.68f, 0.12f, 0.26f, 8, 4, 0.16f, 0.58f, 0.21f, 0.09f, 0.38f, 0.13f)
            }
            map[PropKind.PALM_TREE] = b.build()
        }

        // Broad leafy Mexican Oak / Mesquite tree for Bajío, Altiplano & Sierra valleys
        run {
            val b = LowPolyBuilder()
            b.addCylinderY(0f, 0f, 0f, 0.34f, 0.22f, 2.8f, 10, 0.36f, 0.24f, 0.14f)
            b.addSmoothEllipsoid(0f, 3.85f, 0f, 2.55f, 1.65f, 2.45f, 12, 6, 0.16f, 0.46f, 0.17f, 0.10f, 0.30f, 0.12f)
            b.addSmoothEllipsoid(-1.45f, 3.45f, 0.85f, 1.65f, 1.18f, 1.55f, 10, 5, 0.18f, 0.50f, 0.19f, 0.11f, 0.32f, 0.13f)
            b.addSmoothEllipsoid(1.38f, 3.62f, -0.78f, 1.58f, 1.24f, 1.48f, 10, 5, 0.15f, 0.44f, 0.16f, 0.09f, 0.28f, 0.11f)
            b.addSmoothEllipsoid(0.32f, 4.95f, 0.25f, 1.52f, 1.05f, 1.42f, 10, 5, 0.20f, 0.54f, 0.20f, 0.12f, 0.34f, 0.13f)
            map[PropKind.OAK_TREE] = b.build()
        }

        // Dense roadside huizache / chaparral shrub cluster
        run {
            val b = LowPolyBuilder()
            b.addSmoothEllipsoid(0f, 0.58f, 0f, 1.15f, 0.72f, 1.05f, 10, 5, 0.18f, 0.45f, 0.16f, 0.11f, 0.28f, 0.10f)
            b.addSmoothEllipsoid(-0.82f, 0.44f, 0.42f, 0.78f, 0.52f, 0.72f, 8, 4, 0.20f, 0.48f, 0.18f, 0.12f, 0.30f, 0.11f)
            b.addSmoothEllipsoid(0.76f, 0.48f, -0.36f, 0.74f, 0.55f, 0.68f, 8, 4, 0.16f, 0.42f, 0.15f, 0.10f, 0.26f, 0.09f)
            map[PropKind.BUSH_SHRUB] = b.build()
        }

        // Iconic blue-green Mexican Agave / Maguey rosette
        run {
            val b = LowPolyBuilder()
            b.addSmoothEllipsoid(0f, 0.25f, 0f, 0.38f, 0.32f, 0.38f, 8, 4, 0.20f, 0.48f, 0.44f, 0.12f, 0.32f, 0.30f)
            for (i in 0 until 8) {
                val ang = i * (2f * Math.PI.toFloat() / 8f)
                val px = cos(ang) * 0.76f
                val pz = sin(ang) * 0.76f
                b.addSmoothEllipsoid(px, 0.48f, pz, 0.62f, 0.16f, 0.22f, 6, 3, 0.24f, 0.54f, 0.50f, 0.14f, 0.36f, 0.34f)
            }
            for (i in 0 until 5) {
                val ang = i * (2f * Math.PI.toFloat() / 5f) + 0.3f
                val px = cos(ang) * 0.44f
                val pz = sin(ang) * 0.44f
                b.addSmoothEllipsoid(px, 0.78f, pz, 0.42f, 0.22f, 0.18f, 6, 3, 0.26f, 0.58f, 0.52f, 0.15f, 0.38f, 0.35f)
            }
            map[PropKind.AGAVE_MAGUEY] = b.build()
        }

        // Roadside grass tuft clump
        run {
            val b = LowPolyBuilder()
            b.addTaperedBox(-0.28f, 0f, 0.12f, 0.32f, 0.22f, 0.08f, 0.06f, 0.62f, r = 0.46f, g = 0.54f, b = 0.22f)
            b.addTaperedBox(0.24f, 0f, -0.14f, 0.30f, 0.22f, 0.07f, 0.06f, 0.56f, r = 0.56f, g = 0.58f, b = 0.24f)
            b.addTaperedBox(0f, 0f, 0f, 0.36f, 0.26f, 0.08f, 0.07f, 0.72f, r = 0.40f, g = 0.50f, b = 0.18f)
            map[PropKind.GRASS_CLUMP] = b.build()
        }

        // Smooth weathered terracotta desert mesa / sandstone outcrop
        run {
            val b = LowPolyBuilder()
            b.addMountainPeak(0f, 0f, 0f, 4.8f, 4.2f, 16, 0.66f, 0.34f, 0.21f, 0.86f, 0.50f, 0.28f)
            b.addSmoothEllipsoid(2.6f, 1.1f, 1.4f, 2.2f, 1.3f, 1.9f, 10, 5, 0.78f, 0.44f, 0.26f, 0.54f, 0.28f, 0.18f)
            map[PropKind.ROCK_MESA] = b.build()
        }

        // Smooth multi-ring Sierra Madre peaks & canyon massifs
        run {
            val b = LowPolyBuilder()
            b.addMountainPeak(0f, 0f, 0f, 24f, 28f, 20, 0.54f, 0.32f, 0.22f, 0.82f, 0.54f, 0.38f)
            b.addMountainPeak(15f, 0f, 10f, 19f, 22f, 18, 0.50f, 0.30f, 0.22f, 0.76f, 0.49f, 0.35f)
            b.addMountainPeak(-14f, 0f, -8f, 17f, 18f, 16, 0.58f, 0.34f, 0.24f, 0.84f, 0.56f, 0.39f)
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
            val b = LowPolyBuilder()
            b.addTaperedBox(-7.4f, 0f, 0f, 1.3f, 3.8f, 1.1f, 3.4f, 5.6f, r = 0.85f, g = 0.85f, b = 0.88f)
            b.addTaperedBox(0f, 0f, 0f, 1.3f, 3.6f, 1.1f, 3.2f, 4.4f, r = 0.85f, g = 0.85f, b = 0.88f)
            b.addTaperedBox(7.4f, 0f, 0f, 1.3f, 3.8f, 1.1f, 3.4f, 5.6f, r = 0.85f, g = 0.85f, b = 0.88f)
            b.addTaperedBox(0f, 4.9f, 0f, 17.6f, 4.7f, 16.8f, 4.2f, 1.15f, r = 0.08f, g = 0.48f, b = 0.30f)
            b.addBox(0f, 5.5f, 0f, 17.5f, 0.26f, 4.7f, 0.96f, 0.65f, 0.10f)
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
            // TRUE 1:1 FULL-SIZE Mexican Pull-Through Diesel Truck Stop ("Gasolinera Parador 1:1")
            // Placed at RIGHT side lat=25.0m; local +X faces highway (local +16.5m meets laneOffset +8.5m!)
            val b = LowPolyBuilder()
            // 1. Massive pull-through concrete apron (34.5m wide x 68m long) + yellow/black highway entry curbs
            b.addBox(-0.8f, 0.04f, 0f, 34.5f, 0.10f, 68.0f, 0.55f, 0.56f, 0.59f)
            for (i in 0 until 8) {
                val cz = -30.5f + i * 2.2f
                val isY = i % 2 == 0
                b.addBox(16.2f, 0.14f, cz, 0.36f, 0.22f, 2.1f, if (isY) 0.96f else 0.14f, if (isY) 0.78f else 0.15f, if (isY) 0.10f else 0.17f)
                b.addBox(16.2f, 0.14f, -cz, 0.36f, 0.22f, 2.1f, if (isY) 0.96f else 0.14f, if (isY) 0.78f else 0.15f, if (isY) 0.10f else 0.17f)
            }
            // Pull-through yellow guide lane stripes (3 wide lanes: +10.2 cars, +2.4 semis, -6.0 heavy diesel!)
            for (lx in floatArrayOf(13.2f, 4.8f, -3.6f, -9.8f)) {
                b.addBox(lx, 0.11f, 0f, 0.20f, 0.03f, 48.0f, 0.96f, 0.78f, 0.12f)
            }
            // Semi-truck parking stalls at north & south ends of forecourt
            for (pz in floatArrayOf(-28.0f, -23.0f, 23.0f, 28.0f)) {
                b.addBox(-6.0f, 0.11f, pz, 11.5f, 0.03f, 0.18f, 0.95f, 0.95f, 0.97f)
            }
            // 2. Massive HIGH-CLEARANCE overhead canopy (6.4m clear height so 4.1m trailers pass with 2.3m room!)
            b.addBox(2.1f, 6.45f, 0f, 23.4f, 0.28f, 33.0f, 0.15f, 0.17f, 0.21f)
            b.addTaperedBox(2.1f, 6.73f, 0f, 23.8f, 33.4f, 23.2f, 32.8f, 1.15f, r = 0.95f, g = 0.96f, b = 0.98f)
            b.addBox(2.1f, 7.05f, 0f, 24.0f, 0.42f, 33.6f, 0.05f, 0.56f, 0.29f)
            b.addBox(2.1f, 7.56f, 0f, 24.0f, 0.26f, 33.6f, 0.88f, 0.16f, 0.16f)
            // Bright LED ceiling fixtures under canopy
            for (lz in floatArrayOf(-11.0f, -3.5f, 3.5f, 11.0f)) {
                for (lx in floatArrayOf(10.0f, 2.4f, -6.0f)) {
                    b.addBox(lx, 6.30f, lz, 1.4f, 0.05f, 2.2f, 0.98f, 0.98f, 0.94f)
                }
            }
            // 3. Two Long Pull-Through Pump Islands (local x = +6.5 cars/pickups, local x = -1.8 heavy diesel!)
            for (ix in floatArrayOf(6.5f, -1.8f)) {
                b.addBox(ix, 0.20f, 0f, 1.65f, 0.24f, 24.0f, 0.72f, 0.74f, 0.78f)
                for (cz in floatArrayOf(-10.2f, 0f, 10.2f)) {
                    b.addBox(ix, 3.30f, cz, 0.54f, 6.45f, 0.54f, 0.90f, 0.91f, 0.93f)
                    b.addBox(ix, 0.78f, cz, 0.62f, 1.35f, 0.62f, 0.05f, 0.54f, 0.28f)
                    b.addCylinderY(ix, 0.10f, cz + 0.92f, 0.13f, 0.13f, 1.15f, 8, 0.96f, 0.76f, 0.08f)
                    b.addCylinderY(ix, 0.10f, cz - 0.92f, 0.13f, 0.13f, 1.15f, 8, 0.96f, 0.76f, 0.08f)
                }
                for (pz in floatArrayOf(-6.8f, -3.4f, 3.4f, 6.8f)) {
                    b.addBox(ix, 1.24f, pz, 0.96f, 1.98f, 0.72f, 0.94f, 0.95f, 0.96f)
                    b.addBox(ix, 2.12f, pz, 1.02f, 0.30f, 0.78f, 0.06f, 0.54f, 0.28f)
                    b.addBox(ix - 0.50f, 1.64f, pz, 0.04f, 0.42f, 0.50f, 0.08f, 0.12f, 0.16f)
                    b.addBox(ix + 0.50f, 1.64f, pz, 0.04f, 0.42f, 0.50f, 0.08f, 0.12f, 0.16f)
                    b.addBox(ix - 0.52f, 1.68f, pz, 0.02f, 0.12f, 0.32f, 0.18f, 0.98f, 0.48f)
                    b.addBox(ix + 0.52f, 1.68f, pz, 0.02f, 0.12f, 0.32f, 0.18f, 0.98f, 0.48f)
                    b.addBox(ix, 1.18f, pz + 0.38f, 0.24f, 0.56f, 0.09f, 0.10f, 0.11f, 0.13f) // Diesel black bay
                    b.addBox(ix, 1.18f, pz - 0.38f, 0.24f, 0.56f, 0.09f, 0.88f, 0.20f, 0.18f) // Gasoline red bay
                }
                b.addBox(ix, 0.68f, -1.6f, 0.55f, 0.82f, 0.50f, 0.18f, 0.20f, 0.24f) // Trash bin
            }
            // 4. Air / Water Service Tower & tall illuminated Price Totem Pylon on highway edge
            b.addBox(12.8f, 0.92f, 18.5f, 0.58f, 1.72f, 0.46f, 0.08f, 0.48f, 0.84f)
            b.addBox(15.0f, 0.55f, -26.0f, 2.2f, 1.0f, 0.92f, 0.34f, 0.36f, 0.40f)
            b.addBox(15.0f, 5.55f, -26.0f, 2.4f, 9.8f, 0.72f, 0.95f, 0.96f, 0.98f)
            b.addBox(15.0f, 9.65f, -26.0f, 2.52f, 1.35f, 0.76f, 0.05f, 0.56f, 0.29f)
            b.addBox(15.0f, 7.65f, -26.0f, 2.46f, 1.12f, 0.74f, 0.10f, 0.12f, 0.15f)
            b.addBox(15.0f, 6.00f, -26.0f, 2.46f, 1.12f, 0.74f, 0.88f, 0.16f, 0.16f)
            b.addBox(15.0f, 4.35f, -26.0f, 2.46f, 1.12f, 0.74f, 0.06f, 0.58f, 0.30f)
            // 5. Large Full-Scale Truck Stop Convenience Store / Restaurant / Restrooms behind diesel lanes
            b.addBox(-15.5f, 2.45f, 0f, 8.2f, 4.8f, 24.0f, 0.92f, 0.90f, 0.85f)
            b.addBox(-15.5f, 4.92f, 0f, 8.6f, 0.48f, 24.5f, 0.86f, 0.18f, 0.16f)
            b.addBox(-15.5f, 5.34f, 0f, 8.6f, 0.32f, 24.5f, 0.96f, 0.72f, 0.12f)
            b.addBox(-11.35f, 2.05f, 0f, 0.12f, 2.65f, 16.0f, 0.18f, 0.30f, 0.42f) // Storefront glass
            b.addBox(-11.30f, 1.50f, 0f, 0.16f, 2.55f, 2.6f, 0.84f, 0.88f, 0.92f) // Entry frame
            b.addBox(-10.55f, 3.65f, 0f, 1.65f, 0.18f, 24.0f, 0.08f, 0.52f, 0.28f) // Awning
            b.addBox(-15.5f, 5.82f, -5.5f, 1.8f, 0.78f, 2.2f, 0.72f, 0.75f, 0.78f) // Rooftop AC
            b.addBox(-15.5f, 5.82f, 5.5f, 1.6f, 0.72f, 1.9f, 0.72f, 0.75f, 0.78f)
            map[PropKind.GAS_STATION] = b.build()
        }

        run {
            // TRUE 1:1 FULL-SIZE Mexican Industrial Freight Hub ("CEDIS / Refinería / Parque Industrial 1:1")
            // Placed at RIGHT side lat=40.0m; local +X = +31.5m meets highway right edge at laneOffset +8.5m!
            val b = LowPolyBuilder()
            // 1. Huge reinforced concrete truck maneuvering yard (59.5m deep x 84m long!)
            b.addBox(1.8f, 0.05f, 0f, 59.5f, 0.10f, 84.0f, 0.53f, 0.54f, 0.57f)
            // Painted yellow full-size 53' trailer backing / docking bay stripes directly in front of the 6 docks
            for (bz in floatArrayOf(-27.5f, -16.5f, -5.5f, 5.5f, 16.5f, 27.5f)) {
                b.addBox(6.5f, 0.12f, bz - 2.3f, 19.5f, 0.02f, 0.22f, 0.96f, 0.78f, 0.10f)
                b.addBox(6.5f, 0.12f, bz + 2.3f, 19.5f, 0.02f, 0.22f, 0.96f, 0.78f, 0.10f)
            }
            // 2. Massive 1:1 corrugated steel logistics warehouse (22m deep x 11.5m tall x 72m long!)
            b.addBox(-14.5f, 5.75f, 0f, 22.0f, 11.5f, 72.0f, 0.80f, 0.82f, 0.86f)
            b.addBox(-14.5f, 1.30f, 0f, 22.4f, 2.6f, 72.4f, 0.46f, 0.48f, 0.52f) // Concrete wainscot skirt
            b.addTaperedBox(-14.5f, 11.5f, 0f, 23.0f, 73.0f, 20.6f, 71.0f, 1.35f, r = 0.54f, g = 0.58f, b = 0.64f)
            b.addBox(-3.45f, 9.65f, 0f, 0.35f, 2.1f, 72.0f, 0.10f, 0.36f, 0.68f) // Blue corporate band
            b.addBox(-3.36f, 8.40f, 0f, 0.36f, 0.42f, 72.0f, 0.96f, 0.66f, 0.10f) // Amber industrial stripe
            // 3. Six full-scale semi-trailer loading docks (4.2m tall x 3.4m wide) facing +X (yard/highway)
            for (dz in floatArrayOf(-27.5f, -16.5f, -5.5f, 5.5f, 16.5f, 27.5f)) {
                b.addBox(-3.42f, 3.15f, dz, 0.24f, 4.20f, 3.4f, 0.22f, 0.25f, 0.30f) // Roll-up door
                b.addBox(-3.26f, 3.15f, dz, 0.24f, 4.45f, 3.85f, 0.10f, 0.12f, 0.15f) // Dock weather seal
                b.addBox(-2.65f, 5.55f, dz, 1.85f, 0.26f, 4.6f, 0.18f, 0.28f, 0.44f) // Rain canopy
                b.addBox(-3.05f, 1.15f, dz - 1.85f, 0.36f, 0.55f, 0.34f, 0.08f, 0.09f, 0.11f) // Rubber bumper L
                b.addBox(-3.05f, 1.15f, dz + 1.85f, 0.36f, 0.55f, 0.34f, 0.08f, 0.09f, 0.11f) // Rubber bumper R
                b.addBox(-3.24f, 4.95f, dz - 2.25f, 0.16f, 0.30f, 0.16f, 0.18f, 0.95f, 0.42f) // Status LED
            }
            // 4. Three giant cylindrical storage silos / refinery tanks on north end
            for (sx in floatArrayOf(-20.0f, -11.0f, -2.0f)) {
                b.addCylinderY(sx, 0.05f, -38.5f, 3.8f, 3.8f, 15.8f, 18, 0.86f, 0.88f, 0.92f)
                b.addBox(sx, 12.2f, -38.5f, 7.8f, 0.65f, 7.8f, 0.10f, 0.38f, 0.70f)
                b.addSmoothEllipsoid(sx, 15.9f, -38.5f, 3.8f, 1.5f, 3.8f, 16, 6, 0.80f, 0.83f, 0.88f, 0.62f, 0.66f, 0.72f)
            }
            // 5. Perimeter masonry walls with wide 22m open truck gate + Caseta guardhouse + barrier arm
            b.addBox(30.4f, 1.45f, -26.5f, 0.65f, 2.90f, 29.0f, 0.76f, 0.74f, 0.70f)
            b.addBox(30.4f, 1.45f, 26.5f, 0.65f, 2.90f, 29.0f, 0.76f, 0.74f, 0.70f)
            b.addBox(0f, 1.45f, -41.5f, 61.0f, 2.90f, 0.65f, 0.76f, 0.74f, 0.70f)
            b.addBox(0f, 1.45f, 41.5f, 61.0f, 2.90f, 0.65f, 0.76f, 0.74f, 0.70f)
            b.addBox(27.8f, 1.85f, -12.5f, 3.6f, 3.6f, 4.2f, 0.90f, 0.90f, 0.92f) // Guardhouse caseta
            b.addBox(27.8f, 3.78f, -12.5f, 4.4f, 0.34f, 4.8f, 0.10f, 0.38f, 0.68f) // Caseta overhang
            b.addBox(29.65f, 2.05f, -12.5f, 0.12f, 1.35f, 2.6f, 0.18f, 0.32f, 0.46f) // Guard window
            b.addBox(28.5f, 1.15f, -5.8f, 0.18f, 0.16f, 6.2f, 0.95f, 0.22f, 0.18f) // Gate barrier arm
            // 6. Stacked cargo pallets + two yellow industrial forklifts inside yard
            b.addBox(1.8f, 0.85f, 34.0f, 2.1f, 1.65f, 2.1f, 0.72f, 0.56f, 0.34f)
            b.addBox(4.4f, 0.85f, 34.0f, 2.1f, 1.65f, 2.1f, 0.68f, 0.52f, 0.32f)
            b.addBox(9.2f, 0.90f, 33.5f, 1.45f, 1.10f, 2.45f, 0.96f, 0.70f, 0.10f)
            b.addBox(9.2f, 1.98f, 33.2f, 1.28f, 1.20f, 1.40f, 0.16f, 0.18f, 0.22f)
            b.addBox(9.2f, 1.60f, 31.8f, 1.10f, 2.45f, 0.18f, 0.14f, 0.16f, 0.18f)
            // 7. Four tall 13m industrial yard floodlight towers
            for (pz in floatArrayOf(-34.0f, 0f, 34.0f)) {
                b.addCylinderY(28.0f, 0.05f, pz, 0.22f, 0.15f, 13.0f, 6, 0.52f, 0.55f, 0.60f)
                b.addBox(27.0f, 13.05f, pz, 1.65f, 0.45f, 0.95f, 0.98f, 0.96f, 0.82f)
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
     * Articulated 3D driver forearm + cuff + gloved hand oriented along local -Z->+Z reaching to grip point (0,0,0).
     */
    fun buildDriverArmMesh(): MeshData {
        val b = LowPolyBuilder()
        // Shirt/jacket sleeve forearm reaching back toward shoulder (-Z)
        b.addCylinderZ(0f, 0f, -0.44f, -0.11f, 0.052f, 10, 0.16f, 0.24f, 0.36f)
        // Exposed wrist skin tone
        b.addCylinderZ(0f, 0f, -0.11f, -0.055f, 0.036f, 8, 0.78f, 0.58f, 0.44f)
        // Palm & fingers wrapped around wheel rim / shift knob at origin
        b.addBox(0f, 0.0f, -0.015f, 0.088f, 0.052f, 0.088f, 0.76f, 0.55f, 0.42f)
        b.addBox(0f, 0.018f, 0.036f, 0.082f, 0.038f, 0.042f, 0.72f, 0.52f, 0.39f)
        return b.build()
    }

    /**
     * Separate articulated semi-trailer for AI TRAILER_TRUCK traffic so it sways realistically around curves & lane changes.
     */
    fun buildTrafficTrailerMesh(colorRgb: FloatArray): MeshData {
        val b = LowPolyBuilder()
        val r = colorRgb[0]; val g = colorRgb[1]; val bl = colorRgb[2]
        // Hitch plate at z = 0 extending back to z = -8.6m
        b.addBox(0f, 1.05f, -4.3f, 2.22f, 0.18f, 8.4f, 0.16f, 0.18f, 0.21f)
        b.addTaperedBox(0f, 1.15f, -4.3f, 2.44f, 8.5f, 2.38f, 8.4f, 2.52f, r = 0.92f, g = 0.93f, b = 0.95f)
        b.addBox(0f, 2.08f, -4.3f, 2.46f, 0.28f, 8.3f, r, g, bl)
        for (rz in floatArrayOf(-1.2f, -3.2f, -5.2f, -7.2f)) {
            b.addBox(0f, 2.40f, rz, 2.46f, 2.40f, 0.06f, 0.83f, 0.85f, 0.88f)
        }
        // Reflective DOT stripe & rear doors + lock bars + bumper + lights
        b.addBox(0f, 1.24f, -4.3f, 2.46f, 0.08f, 8.3f, 0.92f, 0.16f, 0.16f)
        b.addBox(0f, 2.40f, -8.56f, 2.20f, 2.28f, 0.05f, 0.82f, 0.84f, 0.87f)
        b.addBox(-0.45f, 2.40f, -8.60f, 0.05f, 2.15f, 0.04f, 0.72f, 0.75f, 0.80f)
        b.addBox(0.45f, 2.40f, -8.60f, 0.05f, 2.15f, 0.04f, 0.72f, 0.75f, 0.80f)
        b.addBox(0f, 0.76f, -8.56f, 2.28f, 0.16f, 0.12f, 0.78f, 0.80f, 0.84f)
        b.addBox(-0.88f, 1.20f, -8.60f, 0.34f, 0.16f, 0.06f, 0.96f, 0.14f, 0.14f)
        b.addBox(0.88f, 1.20f, -8.60f, 0.34f, 0.16f, 0.06f, 0.96f, 0.14f, 0.14f)
        b.addWheelX(-1.04f, 0.48f, -6.5f, 0.36f, 0.48f)
        b.addWheelX(1.04f, 0.48f, -6.5f, 0.36f, 0.48f)
        b.addWheelX(-1.04f, 0.48f, -7.65f, 0.36f, 0.48f)
        b.addWheelX(1.04f, 0.48f, -7.65f, 0.36f, 0.48f)
        return b.build()
    }

    fun buildTrafficVehicle(type: TrafficVehicleType, colorRgb: FloatArray): MeshData {
        val b = LowPolyBuilder()
        val r = colorRgb[0]; val g = colorRgb[1]; val bl = colorRgb[2]
        when (type) {
            TrafficVehicleType.SEDAN -> {
                b.addTaperedBox(0f, 0.32f, 0f, 1.78f, 4.20f, 1.66f, 3.92f, 0.64f, r = r, g = g, b = bl)
                b.addBox(0f, 0.56f, 0f, 1.80f, 0.06f, 3.85f, 0.14f, 0.15f, 0.18f) // Lower side molding trim
                b.addTaperedBox(0f, 0.96f, -0.22f, 1.54f, 2.15f, 1.28f, 1.45f, 0.52f, topDz = -0.12f, r = r * 0.96f, g = g * 0.96f, b = bl * 0.96f)
                b.addTaperedBox(0f, 0.98f, 0.76f, 1.40f, 0.10f, 1.26f, 0.08f, 0.44f, topDz = -0.18f, r = 0.14f, g = 0.20f, b = 0.28f) // Windshield
                b.addTaperedBox(0f, 0.98f, -1.16f, 1.38f, 0.10f, 1.24f, 0.08f, 0.42f, topDz = 0.16f, r = 0.14f, g = 0.20f, b = 0.28f) // Rear glass
                b.addBox(0f, 1.08f, -0.20f, 1.50f, 0.36f, 1.42f, 0.12f, 0.18f, 0.26f) // Side windows
                b.addBox(0f, 1.08f, -0.16f, 1.52f, 0.38f, 0.10f, r * 0.9f, g * 0.9f, bl * 0.9f) // B-pillar
                b.addBox(-0.94f, 0.92f, 0.48f, 0.18f, 0.11f, 0.14f, r, g, bl) // Mirror L
                b.addBox(0.94f, 0.92f, 0.48f, 0.18f, 0.11f, 0.14f, r, g, bl) // Mirror R
                b.addBox(0f, 0.40f, 2.10f, 1.72f, 0.20f, 0.10f, 0.16f, 0.18f, 0.20f) // Front bumper
                b.addBox(0f, 0.56f, 2.09f, 0.92f, 0.18f, 0.05f, 0.78f, 0.81f, 0.86f) // Chrome grille
                b.addBox(0f, 0.42f, -2.08f, 1.70f, 0.18f, 0.10f, 0.16f, 0.18f, 0.20f) // Rear bumper
                b.addBox(-0.62f, 0.64f, 2.08f, 0.34f, 0.14f, 0.06f, 1.0f, 0.96f, 0.78f)
                b.addBox(0.62f, 0.64f, 2.08f, 0.34f, 0.14f, 0.06f, 1.0f, 0.96f, 0.78f)
                b.addBox(-0.62f, 0.68f, -2.06f, 0.34f, 0.14f, 0.06f, 0.95f, 0.14f, 0.14f)
                b.addBox(0.62f, 0.68f, -2.06f, 0.34f, 0.14f, 0.06f, 0.95f, 0.14f, 0.14f)
                b.addWheelX(-0.85f, 0.35f, 1.25f, 0.22f, 0.35f)
                b.addWheelX(0.85f, 0.35f, 1.25f, 0.22f, 0.35f)
                b.addWheelX(-0.85f, 0.35f, -1.25f, 0.22f, 0.35f)
                b.addWheelX(0.85f, 0.35f, -1.25f, 0.22f, 0.35f)
            }
            TrafficVehicleType.PICKUP -> {
                b.addTaperedBox(0f, 0.44f, 1.45f, 1.92f, 1.65f, 1.76f, 1.50f, 0.68f, r = r, g = g, b = bl)
                b.addTaperedBox(0f, 1.12f, 0.45f, 1.84f, 1.55f, 1.66f, 1.25f, 0.70f, topDz = -0.10f, r = r, g = g, b = bl)
                b.addTaperedBox(0f, 1.14f, 1.18f, 1.64f, 0.10f, 1.52f, 0.08f, 0.54f, topDz = -0.16f, r = 0.14f, g = 0.20f, b = 0.28f)
                b.addBox(0f, 1.32f, 0.42f, 1.78f, 0.44f, 0.98f, 0.14f, 0.20f, 0.28f) // Cab windows
                b.addBox(-1.02f, 1.18f, 0.85f, 0.20f, 0.16f, 0.14f, 0.18f, 0.20f, 0.22f) // Tow mirror L
                b.addBox(1.02f, 1.18f, 0.85f, 0.20f, 0.16f, 0.14f, 0.18f, 0.20f, 0.22f) // Tow mirror R
                b.addBox(0f, 0.68f, -1.25f, 1.88f, 0.42f, 2.25f, r * 0.92f, g * 0.92f, bl * 0.92f)
                b.addBox(0f, 0.92f, -1.25f, 1.56f, 0.10f, 2.02f, 0.14f, 0.15f, 0.17f) // Bed liner
                b.addBox(0f, 1.10f, -0.82f, 0.95f, 0.46f, 0.82f, 0.68f, 0.52f, 0.32f) // Cargo crate in bed
                b.addBox(-0.86f, 1.06f, -1.25f, 0.16f, 0.36f, 2.22f, r, g, bl)
                b.addBox(0.86f, 1.06f, -1.25f, 0.16f, 0.36f, 2.22f, r, g, bl)
                b.addBox(0f, 1.06f, -2.30f, 1.86f, 0.36f, 0.14f, r * 0.94f, g * 0.94f, bl * 0.94f)
                b.addBox(0f, 0.46f, 2.30f, 1.90f, 0.24f, 0.14f, 0.82f, 0.85f, 0.90f) // Chrome bumper
                b.addBox(0f, 0.78f, 2.28f, 1.24f, 0.42f, 0.08f, 0.84f, 0.86f, 0.90f) // Chrome grille
                b.addBox(0f, 0.46f, -2.36f, 1.88f, 0.20f, 0.12f, 0.78f, 0.80f, 0.85f) // Rear bumper
                b.addBox(-0.74f, 0.82f, -2.38f, 0.26f, 0.18f, 0.05f, 0.95f, 0.14f, 0.14f)
                b.addBox(0.74f, 0.82f, -2.38f, 0.26f, 0.18f, 0.05f, 0.95f, 0.14f, 0.14f)
                b.addWheelX(-0.92f, 0.42f, 1.45f, 0.26f, 0.42f)
                b.addWheelX(0.92f, 0.42f, 1.45f, 0.26f, 0.42f)
                b.addWheelX(-0.92f, 0.42f, -1.45f, 0.26f, 0.42f)
                b.addWheelX(0.92f, 0.42f, -1.45f, 0.26f, 0.42f)
            }
            TrafficVehicleType.COACH_BUS -> {
                b.addTaperedBox(0f, 0.56f, 0f, 2.48f, 10.6f, 2.38f, 10.1f, 2.65f, topDz = -0.22f, r = r, g = g, b = bl)
                b.addBox(0f, 1.45f, -0.2f, 2.50f, 0.30f, 9.8f, 0.95f, 0.96f, 0.98f) // Coach livery band
                b.addBox(0f, 2.28f, -0.2f, 2.44f, 0.95f, 8.8f, 0.12f, 0.18f, 0.26f) // Panoramic tint windows
                b.addBox(0f, 1.12f, -0.4f, 2.50f, 0.52f, 5.2f, r * 0.82f, g * 0.82f, bl * 0.82f) // Luggage bay doors
                b.addTaperedBox(0f, 1.72f, 5.18f, 2.22f, 0.10f, 2.14f, 0.08f, 1.25f, topDz = -0.20f, r = 0.14f, g = 0.22f, b = 0.32f)
                b.addBox(0f, 3.02f, 5.10f, 1.45f, 0.22f, 0.08f, 0.98f, 0.72f, 0.12f) // Destination LED sign
                b.addBox(-1.32f, 2.15f, 4.95f, 0.18f, 0.36f, 0.16f, 0.16f, 0.18f, 0.22f) // Mirror L
                b.addBox(1.32f, 2.15f, 4.95f, 0.18f, 0.36f, 0.16f, 0.16f, 0.18f, 0.22f) // Mirror R
                b.addBox(0f, 3.30f, 1.2f, 1.35f, 0.22f, 1.8f, 0.88f, 0.90f, 0.92f)
                b.addBox(0f, 3.30f, -2.0f, 1.35f, 0.22f, 1.8f, 0.88f, 0.90f, 0.92f)
                b.addBox(-0.92f, 1.05f, -5.22f, 0.36f, 0.18f, 0.06f, 0.96f, 0.14f, 0.14f)
                b.addBox(0.92f, 1.05f, -5.22f, 0.36f, 0.18f, 0.06f, 0.96f, 0.14f, 0.14f)
                b.addWheelX(-1.12f, 0.50f, 3.2f, 0.34f, 0.50f)
                b.addWheelX(1.12f, 0.50f, 3.2f, 0.34f, 0.50f)
                b.addWheelX(-1.12f, 0.50f, -2.4f, 0.36f, 0.50f)
                b.addWheelX(1.12f, 0.50f, -2.4f, 0.36f, 0.50f)
                b.addWheelX(-1.12f, 0.50f, -3.7f, 0.36f, 0.50f)
                b.addWheelX(1.12f, 0.50f, -3.7f, 0.36f, 0.50f)
            }
            TrafficVehicleType.TRAILER_TRUCK -> {
                // Detailed tractor unit ONLY — its articulated semi-trailer renders separately so it sways & bends realistically!
                b.addBox(0f, 0.78f, 1.6f, 0.96f, 0.26f, 5.1f, 0.16f, 0.18f, 0.21f) // Frame rails
                b.addBox(0f, 0.62f, 4.18f, 2.38f, 0.42f, 0.18f, 0.86f, 0.88f, 0.92f) // Chrome Texas bumper
                b.addTaperedBox(0f, 1.02f, 3.35f, 1.72f, 1.55f, 1.46f, 1.32f, 0.86f, topDz = -0.06f, r = r, g = g, b = bl)
                b.addBox(0f, 1.42f, 4.14f, 1.16f, 0.74f, 0.10f, 0.86f, 0.89f, 0.93f) // Chrome grille
                b.addTaperedBox(0f, 1.05f, 1.75f, 2.26f, 1.95f, 2.10f, 1.70f, 2.02f, topDz = -0.08f, r = r, g = g, b = bl) // Cab + sleeper
                b.addBox(0f, 2.32f, 2.68f, 1.94f, 0.64f, 0.08f, 0.14f, 0.22f, 0.30f) // Windshield
                b.addCylinderY(-1.18f, 1.55f, 1.68f, 0.06f, 0.06f, 2.15f, 8, 0.86f, 0.89f, 0.93f) // Stack L
                b.addCylinderY(1.18f, 1.55f, 1.68f, 0.06f, 0.06f, 2.15f, 8, 0.86f, 0.89f, 0.93f) // Stack R
                b.addCylinderZ(-1.02f, 0.72f, 1.5f, 2.8f, 0.24f, 10, 0.82f, 0.85f, 0.90f) // Fuel tank L
                b.addCylinderZ(1.02f, 0.72f, 1.5f, 2.8f, 0.24f, 10, 0.82f, 0.85f, 0.90f) // Fuel tank R
                b.addBox(-1.26f, 2.22f, 2.45f, 0.16f, 0.42f, 0.14f, 0.82f, 0.85f, 0.90f) // Mirror L
                b.addBox(1.26f, 2.22f, 2.45f, 0.16f, 0.42f, 0.14f, 0.82f, 0.85f, 0.90f) // Mirror R
                b.addCylinderY(0f, 0.96f, 0.2f, 0.46f, 0.44f, 0.12f, 12, 0.14f, 0.15f, 0.17f) // Fifth wheel hitch
                b.addWheelX(-1.04f, 0.48f, 3.25f, 0.30f, 0.48f)
                b.addWheelX(1.04f, 0.48f, 3.25f, 0.30f, 0.48f)
                b.addWheelX(-1.04f, 0.48f, 0.85f, 0.36f, 0.48f)
                b.addWheelX(1.04f, 0.48f, 0.85f, 0.36f, 0.48f)
                b.addWheelX(-1.04f, 0.48f, -0.25f, 0.36f, 0.48f)
                b.addWheelX(1.04f, 0.48f, -0.25f, 0.36f, 0.48f)
            }
        }
        return b.build()
    }
}
