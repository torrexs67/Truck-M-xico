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

            b.addSmoothEllipsoid(cx, cy + 1.5f * s, cz, 22f * s, 8.2f * s, 13f * s, 10, 5, 1.0f, 0.99f, 0.97f, 0.78f, 0.82f, 0.90f)
            b.addSmoothEllipsoid(cx - 14f * s, cy - 0.5f * s, cz + 2f * s, 15f * s, 6.0f * s, 10f * s, 8, 4, 0.99f, 0.98f, 0.96f, 0.76f, 0.80f, 0.88f)
            b.addSmoothEllipsoid(cx + 15f * s, cy - 0.8f * s, cz - 1.5f * s, 16f * s, 6.2f * s, 10.5f * s, 8, 4, 0.99f, 0.98f, 0.96f, 0.77f, 0.81f, 0.89f)
            b.addSmoothEllipsoid(cx + 2f * s, cy + 4.8f * s, cz - 1f * s, 12.5f * s, 6.0f * s, 8.5f * s, 8, 4, 1.0f, 1.0f, 0.98f, 0.82f, 0.85f, 0.92f)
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
        includeWheels: Boolean = true,
        includeHood: Boolean = true
    ): MeshData {
        val b = LowPolyBuilder()
        val pR = livery.rgbPrimary[0]; val pG = livery.rgbPrimary[1]; val pB = livery.rgbPrimary[2]
        val aR = livery.rgbAccent[0]; val aG = livery.rgbAccent[1]; val aB = livery.rgbAccent[2]

        val isEuroCoe = spec.hoodStyle == HoodStyle.EURO_COE_SCANYO ||
            spec.hoodStyle == HoodStyle.EURO_COE_FH16 ||
            spec.hoodStyle == HoodStyle.EURO_COE_ACTROS ||
            spec.hoodStyle == HoodStyle.EURO_COE_MANO ||
            spec.hoodStyle == HoodStyle.EURO_COE_DAFO

        // Frame rails + solid belly pan / bulkhead collar (seals all gaps under cab & hood!)
        val frameZ = if (isEuroCoe) -0.95f else -0.4f
        val frameLen = if (isEuroCoe) 5.85f else 6.8f
        b.addBox(-0.48f, 0.85f, frameZ, 0.18f, 0.26f, frameLen, 0.14f, 0.15f, 0.17f)
        b.addBox(0.48f, 0.85f, frameZ, 0.18f, 0.26f, frameLen, 0.14f, 0.15f, 0.17f)
        b.addBox(0f, 0.90f, frameZ + 0.15f, 0.96f, 0.16f, frameLen - 0.35f, 0.12f, 0.13f, 0.15f) // Sealed inner cross-deck
        b.addBox(0f, 0.84f, -3.55f, 1.15f, 0.22f, 0.20f, 0.16f, 0.17f, 0.19f)
        b.addTaperedBox(0f, 0.98f, -2.5f, 1.05f, 1.05f, 0.88f, 0.88f, 0.14f, r = 0.22f, g = 0.23f, b = 0.26f)
        b.addBox(-0.98f, 0.62f, -3.72f, 0.56f, 0.60f, 0.05f, 0.11f, 0.12f, 0.14f)
        b.addBox(0.98f, 0.62f, -3.72f, 0.56f, 0.60f, 0.05f, 0.11f, 0.12f, 0.14f)
        if (!isEuroCoe) {
            // Cab-to-sleeper weatherboot collar + firewall bulkhead sealing body gaps cleanly
            b.addBox(0f, 1.98f, -0.22f, 2.26f, 1.66f, 0.36f, 0.12f, 0.13f, 0.16f)
            b.addBox(0f, 1.56f, 1.12f, 2.18f, 0.92f, 0.18f, 0.14f, 0.15f, 0.18f)
        }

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

            // Lower cab sill & floor pan (below interior floor y=1.42) + front nose bulkhead under windshield
            b.addBox(0f, 1.21f, cabCenterZ, 2.44f, 0.42f, cabLen, pR * 0.94f, pG * 0.94f, pB * 0.94f)
            val noseStartZ = 1.18f
            val noseLen = (cabFrontZ - noseStartZ).coerceAtLeast(0.50f)
            val noseCenterZ = (cabFrontZ + noseStartZ) * 0.5f
            b.addBox(0f, 1.54f, noseCenterZ, 2.44f, 1.08f, noseLen, pR, pG, pB)
            // Rear back wall & B-pillar side cheeks behind doors (open cab greenhouse ahead of z=-0.20)
            b.addBox(0f, 1.00f + cabHeight * 0.5f, cabBackZ + 0.08f, 2.44f, cabHeight, 0.16f, pR, pG, pB)
            for (side in listOf(-1f, 1f)) {
                b.addBox(side * 1.17f, 2.10f, -0.22f, 0.10f, 1.48f, 0.28f, pR * 0.95f, pG * 0.95f, pB * 0.95f)
                // Slim upright A-pillars framing the wide-open panoramic Euro windshield
                b.addTaperedBox(side * 1.14f, 2.08f, cabFrontZ - 0.04f, 0.16f, 0.16f, 0.14f, 0.14f, 1.08f, topDz = -0.10f, r = pR * 0.94f, g = pG * 0.94f, b = pB * 0.94f)
            }
            // Right (passenger, -X) door panel + open window frame so interior shows from right side too
            val euroDoorLen = (noseStartZ - (-0.22f)).coerceAtLeast(1.10f)
            val euroDoorMidZ = (noseStartZ + (-0.22f)) * 0.5f
            b.addBox(-1.18f, 1.78f, euroDoorMidZ, 0.08f, 0.72f, euroDoorLen, pR, pG, pB)
            b.addBox(-1.22f, 1.94f, 0.08f, 0.03f, 0.07f, 0.18f, 0.84f, 0.86f, 0.90f)
            b.addBox(-1.18f, 2.52f, noseStartZ - 0.04f, 0.07f, 0.76f, 0.09f, pR * 0.90f, pG * 0.90f, pB * 0.90f)
            b.addBox(-1.18f, 2.52f, -0.14f, 0.07f, 0.76f, 0.09f, pR * 0.90f, pG * 0.90f, pB * 0.90f)
            // Roof cap & upper GigaSpace brow cleanly above interior headliner
            b.addBox(0f, 3.16f, cabCenterZ, 2.40f, 0.18f, cabLen * 0.96f, pR * 1.02f, pG * 1.02f, pB * 1.02f)
            val topRoofY = 1.00f + cabHeight
            if (topRoofY > 3.28f) {
                b.addBox(0f, (3.24f + topRoofY) * 0.5f, cabCenterZ - 0.08f, 2.34f, topRoofY - 3.24f, cabLen * 0.90f, pR * 1.03f, pG * 1.03f, pB * 1.03f)
            }
            // Sculpted roof fairing / wind deflector
            b.addTaperedBox(0f, topRoofY, cabCenterZ - 0.14f, 2.36f, cabLen * 0.88f, 2.02f, cabLen * 0.58f, 0.38f, topDz = -0.22f, r = pR * 1.04f, g = pG * 1.04f, b = pB * 1.04f)
            // Side aero cab extenders behind cab
            b.addBox(-1.19f, 2.22f, cabBackZ - 0.24f, 0.08f, 2.30f, 0.52f, pR * 0.92f, pG * 0.92f, pB * 0.92f)
            b.addBox(1.19f, 2.22f, cabBackZ - 0.24f, 0.08f, 2.30f, 0.52f, pR * 0.92f, pG * 0.92f, pB * 0.92f)
            // Exterior accent stripe along front nose (stays clear of open doorway!)
            b.addBox(0f, 1.82f, noseCenterZ, 2.48f, 0.18f, noseLen * 0.96f, aR, aG, aB)
            // Panoramic upright sun visor & amber marker lights (windshield left open to show 3D interior!)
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

            // Exterior mirrors are built in buildExteriorMirrorsMesh() so both exterior & interior cab views share exact outside mounting!
        } else {
            // American Conventional Hooded Tractor Architecture
            when (spec.hoodStyle) {
                HoodStyle.CLASSIC_SQUARE -> {
                    val hoodLen = 1.74f
                    val hoodZ = 1.96f
                    if (includeHood) {
                        b.addTaperedBox(0f, 1.12f, hoodZ, 1.48f, hoodLen, 1.24f, hoodLen * 0.96f, 0.90f, topDz = -0.04f, r = pR, g = pG, b = pB)
                        b.addTaperedBox(0f, 2.02f, hoodZ - 0.04f, 1.24f, hoodLen * 0.96f, 0.82f, hoodLen * 0.90f, 0.11f, topDz = -0.03f, r = pR * 1.03f, g = pG * 1.03f, b = pB * 1.03f)
                        b.addBox(0f, 1.52f, hoodZ, 1.42f, 0.12f, hoodLen * 0.92f, aR, aG, aB)
                    }
                    for (side in listOf(-1f, 1f)) {
                        val fx = side * 0.96f
                        b.addTaperedBox(fx, 1.22f, 2.25f, 0.54f, 0.88f, 0.50f, 0.62f, 0.24f, r = pR * 0.94f, g = pG * 0.94f, b = pB * 0.94f)
                        b.addTaperedBox(fx, 0.88f, 2.74f, 0.54f, 0.34f, 0.52f, 0.38f, 0.36f, topDz = -0.10f, r = pR * 0.90f, g = pG * 0.90f, b = pB * 0.90f)
                        b.addTaperedBox(fx, 0.88f, 1.72f, 0.54f, 0.34f, 0.52f, 0.38f, 0.36f, topDz = 0.10f, r = pR * 0.90f, g = pG * 0.90f, b = pB * 0.90f)
                        b.addTaperedBox(fx, 1.08f, 2.86f, 0.36f, 0.22f, 0.32f, 0.18f, 0.20f, r = 0.82f, g = 0.85f, b = 0.88f)
                        b.addBox(fx, 1.18f, 2.96f, 0.28f, 0.13f, 0.04f, 1.0f, 0.94f, 0.65f)
                    }
                    if (includeHood) {
                        val grilleZ = hoodZ + hoodLen * 0.5f + 0.04f
                        b.addTaperedBox(0f, 1.10f, grilleZ, 1.28f, 0.14f, 1.14f, 0.12f, 1.02f, r = 0.86f, g = 0.88f, b = 0.92f)
                        b.addTaperedBox(0f, 1.18f, grilleZ + 0.03f, 1.04f, 0.10f, 0.94f, 0.08f, 0.84f, r = 0.22f, g = 0.24f, b = 0.28f)
                    }
                    b.addCylinderY(-0.88f, 1.38f, 1.12f, 0.19f, 0.19f, 0.72f, 8, 0.84f, 0.87f, 0.92f)
                    b.addCylinderY(0.88f, 1.38f, 1.12f, 0.19f, 0.19f, 0.72f, 8, 0.84f, 0.87f, 0.92f)
                }
                HoodStyle.LONG_NOSE_389 -> {
                    val hoodLen = 2.04f
                    val hoodZ = 2.12f
                    if (includeHood) {
                        b.addTaperedBox(0f, 1.14f, hoodZ, 1.44f, hoodLen, 1.20f, hoodLen * 0.97f, 0.94f, topDz = -0.03f, r = pR, g = pG, b = pB)
                        b.addBox(0f, 2.08f, hoodZ, 0.20f, 0.06f, hoodLen * 0.94f, 0.88f, 0.90f, 0.94f)
                        b.addBox(0f, 1.56f, hoodZ, 1.40f, 0.14f, hoodLen * 0.92f, aR, aG, aB)
                    }
                    for (side in listOf(-1f, 1f)) {
                        val fx = side * 0.96f
                        b.addTaperedBox(fx, 1.18f, 2.38f, 0.54f, 0.92f, 0.50f, 0.66f, 0.26f, r = pR * 0.94f, g = pG * 0.94f, b = pB * 0.94f)
                        b.addTaperedBox(fx, 0.86f, 2.86f, 0.54f, 0.34f, 0.52f, 0.38f, 0.36f, topDz = -0.10f, r = pR * 0.90f, g = pG * 0.90f, b = pB * 0.90f)
                        b.addTaperedBox(fx, 0.86f, 1.86f, 0.54f, 0.34f, 0.52f, 0.38f, 0.36f, topDz = 0.10f, r = pR * 0.90f, g = pG * 0.90f, b = pB * 0.90f)
                        b.addBox(side * 0.82f, 1.38f, 2.94f, 0.26f, 0.06f, 0.08f, 0.84f, 0.86f, 0.90f)
                        b.addCylinderZ(side * 0.94f, 1.40f, 2.82f, 3.06f, 0.12f, 8, 0.86f, 0.88f, 0.92f, domedCaps = true)
                        b.addBox(side * 0.94f, 1.40f, 3.08f, 0.16f, 0.14f, 0.04f, 1.0f, 0.96f, 0.72f)
                    }
                    if (includeHood) {
                        val grilleZ = hoodZ + hoodLen * 0.5f + 0.04f
                        b.addTaperedBox(0f, 1.12f, grilleZ, 1.30f, 0.14f, 1.18f, 0.12f, 1.06f, r = 0.88f, g = 0.90f, b = 0.94f)
                        b.addBox(0f, 1.65f, grilleZ + 0.04f, 0.96f, 0.86f, 0.05f, 0.24f, 0.26f, 0.30f)
                    }
                    b.addCylinderY(-0.88f, 1.38f, 1.10f, 0.21f, 0.21f, 0.76f, 8, 0.86f, 0.89f, 0.93f)
                    b.addCylinderY(0.88f, 1.38f, 1.10f, 0.21f, 0.21f, 0.76f, 8, 0.86f, 0.89f, 0.93f)
                }
                HoodStyle.AERO_SLOPED -> {
                    if (includeHood) {
                        b.addTaperedBox(0f, 1.06f, 2.02f, 2.12f, 1.92f, 1.80f, 1.54f, 0.86f, topDz = -0.24f, r = pR, g = pG, b = pB)
                        b.addTaperedBox(0f, 1.10f, 2.96f, 1.44f, 0.12f, 1.28f, 0.10f, 0.52f, topDz = -0.08f, r = 0.82f, g = 0.85f, b = 0.89f)
                        b.addTaperedBox(0f, 1.16f, 2.99f, 1.22f, 0.08f, 1.08f, 0.06f, 0.40f, topDz = -0.06f, r = 0.16f, g = 0.18f, b = 0.22f)
                    }
                    b.addBox(-0.86f, 1.14f, 2.94f, 0.38f, 0.14f, 0.12f, 0.92f, 0.98f, 1.0f)
                    b.addBox(0.86f, 1.14f, 2.94f, 0.38f, 0.14f, 0.12f, 0.92f, 0.98f, 1.0f)
                }
                HoodStyle.AERO_VOLVOX_US -> {
                    // Volvox VNL 860: Smooth swept US aero hood + diagonal chrome slash emblem
                    if (includeHood) {
                        b.addTaperedBox(0f, 1.04f, 2.06f, 2.16f, 1.98f, 1.76f, 1.56f, 0.90f, topDz = -0.28f, r = pR, g = pG, b = pB)
                        b.addTaperedBox(0f, 1.08f, 2.98f, 1.40f, 0.14f, 1.22f, 0.10f, 0.58f, topDz = -0.10f, r = 0.84f, g = 0.87f, b = 0.91f)
                        b.addBox(0f, 1.38f, 3.04f, 1.26f, 0.09f, 0.05f, 0.92f, 0.95f, 0.98f)
                    }
                    b.addBox(-0.88f, 1.16f, 2.95f, 0.36f, 0.20f, 0.12f, 0.94f, 0.98f, 1.0f)
                    b.addBox(0.88f, 1.16f, 2.95f, 0.36f, 0.20f, 0.12f, 0.94f, 0.98f, 1.0f)
                }
                HoodStyle.MUSCLE_WESTERNO -> {
                    // Westerno Star 57X: Muscular hood, aggressive chrome grille & twin round fogs
                    if (includeHood) {
                        b.addTaperedBox(0f, 1.08f, 2.04f, 2.08f, 1.94f, 1.72f, 1.72f, 0.92f, topDz = -0.10f, r = pR, g = pG, b = pB)
                        b.addBox(0f, 1.08f, 2.38f, 2.16f, 0.22f, 1.18f, 0.14f, 0.16f, 0.19f)
                        b.addTaperedBox(0f, 1.08f, 2.99f, 1.56f, 0.14f, 1.42f, 0.12f, 0.84f, topDz = -0.04f, r = 0.88f, g = 0.91f, b = 0.95f)
                        for (sy in floatArrayOf(1.24f, 1.46f, 1.68f)) {
                            b.addBox(0f, sy, 3.04f, 1.32f, 0.07f, 0.05f, 0.20f, 0.22f, 0.26f)
                        }
                    }
                    b.addBox(-0.94f, 1.20f, 2.96f, 0.34f, 0.18f, 0.10f, 1.0f, 0.96f, 0.78f)
                    b.addBox(0.94f, 1.20f, 2.96f, 0.34f, 0.18f, 0.10f, 1.0f, 0.96f, 0.78f)
                }
                HoodStyle.RETRO_LONESTAR -> {
                    if (includeHood) {
                        b.addTaperedBox(0f, 1.10f, 1.98f, 1.52f, 1.86f, 1.18f, 1.56f, 0.88f, topDz = -0.16f, r = pR, g = pG, b = pB)
                        b.addTaperedBox(0f, 1.02f, 2.88f, 1.34f, 0.24f, 0.92f, 0.16f, 0.94f, topDz = -0.18f, r = 0.89f, g = 0.91f, b = 0.95f)
                        b.addTaperedBox(0f, 1.12f, 2.94f, 1.04f, 0.12f, 0.74f, 0.08f, 0.78f, topDz = -0.16f, r = 0.20f, g = 0.22f, b = 0.26f)
                    }
                    for (side in listOf(-1f, 1f)) {
                        b.addTaperedBox(side * 0.98f, 1.08f, 2.18f, 0.56f, 1.36f, 0.44f, 0.92f, 0.34f, topDz = -0.06f, r = pR * 0.92f, g = pG * 0.92f, b = pB * 0.92f)
                        b.addBox(side * 0.96f, 1.16f, 2.90f, 0.28f, 0.20f, 0.08f, 1.0f, 0.95f, 0.72f)
                    }
                }
                HoodStyle.CHISELED_MACKO -> {
                    if (includeHood) {
                        b.addTaperedBox(0f, 1.10f, 1.98f, 1.98f, 1.80f, 1.66f, 1.68f, 0.86f, topDz = -0.08f, r = pR, g = pG, b = pB)
                        b.addBox(0f, 1.04f, 2.34f, 2.14f, 0.26f, 1.14f, 0.15f, 0.17f, 0.19f)
                        b.addTaperedBox(0f, 1.14f, 2.92f, 1.48f, 0.14f, 1.36f, 0.12f, 0.76f, topDz = -0.04f, r = 0.84f, g = 0.87f, b = 0.91f)
                        b.addBox(0f, 1.50f, 2.96f, 1.24f, 0.50f, 0.08f, 0.18f, 0.20f, 0.24f)
                    }
                    b.addBox(-0.92f, 1.18f, 2.92f, 0.36f, 0.18f, 0.10f, 0.98f, 0.98f, 1.0f)
                    b.addBox(0.92f, 1.18f, 2.92f, 0.36f, 0.18f, 0.10f, 0.98f, 0.98f, 1.0f)
                }
                else -> Unit
            }

            // Hollow Day Cab shell so the full 3D interior (seats, dash, steering wheel, shifter) is visible from outside!
            // Lower cab sill & floor pan (below interior floor y=1.42) + front firewall cowl under windshield
            b.addBox(0f, 1.29f, 0.48f, 2.28f, 0.24f, 1.38f, pR * 0.92f, pG * 0.92f, pB * 0.92f)
            b.addBox(0f, 1.65f, 1.14f, 2.24f, 0.94f, 0.12f, pR, pG, pB)
            // Slim A-pillars & B-pillars framing the wide-open windshield & driver doorway
            for (side in listOf(-1f, 1f)) {
                b.addTaperedBox(side * 1.07f, 2.12f, 1.12f, 0.12f, 0.12f, 0.11f, 0.11f, 0.80f, topDz = -0.09f, r = pR * 0.94f, g = pG * 0.94f, b = pB * 0.94f)
                b.addBox(side * 1.09f, 2.16f, -0.22f, 0.14f, 1.56f, 0.16f, pR * 0.95f, pG * 0.95f, pB * 0.95f)
            }
            // Right (passenger, -X) exterior door skin + open window frame so interior shows from both sides
            b.addBox(-1.14f, 1.79f, 0.46f, 0.06f, 0.74f, 1.34f, pR, pG, pB)
            b.addBox(-1.18f, 1.94f, 0.08f, 0.03f, 0.07f, 0.18f, 0.84f, 0.86f, 0.90f)
            b.addBox(-1.14f, 2.50f, 1.06f, 0.06f, 0.72f, 0.08f, pR * 0.90f, pG * 0.90f, pB * 0.90f)
            b.addBox(-1.14f, 2.50f, -0.16f, 0.06f, 0.72f, 0.08f, pR * 0.90f, pG * 0.90f, pB * 0.90f)
            // Roof cap cleanly above interior headliner + chrome center mullion (classic trucks) + visor
            b.addTaperedBox(0f, 2.94f, 0.40f, 2.22f, 1.32f, 1.92f, 1.02f, 0.16f, topDz = -0.08f, r = pR * 1.04f, g = pG * 1.04f, b = pB * 1.04f)
            if (spec.hoodStyle == HoodStyle.CLASSIC_SQUARE || spec.hoodStyle == HoodStyle.LONG_NOSE_389) {
                b.addTaperedBox(0f, 2.12f, 1.13f, 0.05f, 0.07f, 0.05f, 0.06f, 0.80f, topDz = -0.09f, r = 0.86f, g = 0.89f, b = 0.93f)
            }
            b.addTaperedBox(0f, 2.78f, 1.14f, 2.18f, 0.24f, 2.10f, 0.18f, 0.15f, topDz = -0.04f, r = 0.84f, g = 0.87f, b = 0.91f)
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

            // Dual Roof Air Horns, Side Steps & Chrome Fuel Tank Straps (exterior mirrors live in buildExteriorMirrorsMesh!)
            for (side in listOf(-1f, 1f)) {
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
        val b = LowPolyBuilder()
        val pR = livery.rgbPrimary[0]; val pG = livery.rgbPrimary[1]; val pB = livery.rgbPrimary[2]
        val aR = livery.rgbAccent[0]; val aG = livery.rgbAccent[1]; val aB = livery.rgbAccent[2]
        val isEuro = spec.hoodStyle == HoodStyle.EURO_COE_SCANYO ||
            spec.hoodStyle == HoodStyle.EURO_COE_FH16 ||
            spec.hoodStyle == HoodStyle.EURO_COE_ACTROS ||
            spec.hoodStyle == HoodStyle.EURO_COE_MANO ||
            spec.hoodStyle == HoodStyle.EURO_COE_DAFO
        if (isEuro) {
            // Hinged top front grille panel lifts forward/upward from pivot (0, 2.02, 2.14)
            b.addBox(0f, -0.42f, 0.04f, 1.76f, 0.84f, 0.08f, pR * 0.95f, pG * 0.95f, pB * 0.95f)
            b.addBox(0f, -0.42f, 0.09f, 1.54f, 0.66f, 0.04f, 0.14f, 0.16f, 0.20f)
            for (sy in floatArrayOf(-0.60f, -0.42f, -0.24f)) {
                b.addBox(0f, sy, 0.12f, 1.48f, 0.07f, 0.03f, 0.86f, 0.89f, 0.94f)
            }
        } else {
            // Full conventional tilt-hood cover lifting forward from grille hinge (0, 1.08, 2.94)
            val hoodLen = when (spec.hoodStyle) {
                HoodStyle.LONG_NOSE_389 -> 1.98f
                HoodStyle.AERO_SLOPED, HoodStyle.AERO_VOLVOX_US -> 1.88f
                else -> 1.74f
            }
            val hoodW = when (spec.hoodStyle) {
                HoodStyle.AERO_SLOPED, HoodStyle.AERO_VOLVOX_US, HoodStyle.MUSCLE_WESTERNO -> 1.86f
                else -> 1.44f
            }
            val midZ = -hoodLen * 0.5f
            b.addTaperedBox(0f, 0.92f, midZ, hoodW, hoodLen, hoodW * 0.90f, hoodLen * 0.95f, 0.14f, r = pR, g = pG, b = pB)
            b.addBox(0f, 1.00f, midZ, 0.18f, 0.05f, hoodLen * 0.92f, aR, aG, aB) // Center hood stripe
            b.addBox(-hoodW * 0.49f, 0.54f, midZ, 0.06f, 0.78f, hoodLen * 0.92f, pR * 0.94f, pG * 0.94f, pB * 0.94f)
            b.addBox(hoodW * 0.49f, 0.54f, midZ, 0.06f, 0.78f, hoodLen * 0.92f, pR * 0.94f, pG * 0.94f, pB * 0.94f)
            // Chrome grille hood bezel cap
            b.addBox(0f, 0.56f, -0.02f, hoodW * 0.88f, 0.84f, 0.08f, 0.88f, 0.90f, 0.94f)
        }
        return b.build()
    }

    /**
     * Separate exterior-mounted mirror assembly (West-Coast chrome mirrors + fender hood mirrors on US trucks;
     * wrap-around aero mirrors / MirrorCam pods on Euro COE trucks) mounted strictly OUTSIDE both cab sides.
     */
    fun buildExteriorMirrorsMesh(spec: AmericanTruckSpec): MeshData {
        val b = LowPolyBuilder()
        val isEuro = spec.hoodStyle == HoodStyle.EURO_COE_SCANYO ||
            spec.hoodStyle == HoodStyle.EURO_COE_FH16 ||
            spec.hoodStyle == HoodStyle.EURO_COE_ACTROS ||
            spec.hoodStyle == HoodStyle.EURO_COE_MANO ||
            spec.hoodStyle == HoodStyle.EURO_COE_DAFO

        if (isEuro) {
            val cabFrontZ = if (spec.hoodStyle == HoodStyle.EURO_COE_DAFO) 2.26f else 2.10f
            val armZ = cabFrontZ - 0.14f
            for (side in listOf(-1f, 1f)) {
                // Upper & lower aero mounting arms reaching outside the A-pillar (x=1.18 -> 1.48)
                b.addBox(side * 1.33f, 2.74f, armZ, 0.34f, 0.055f, 0.065f, 0.14f, 0.16f, 0.19f)
                b.addBox(side * 1.31f, 2.16f, armZ, 0.28f, 0.050f, 0.060f, 0.14f, 0.16f, 0.19f)
                if (spec.hoodStyle == HoodStyle.EURO_COE_ACTROS) {
                    // Sleek digital MirrorCam pod outside upper roof edge
                    b.addBox(side * 1.52f, 2.72f, armZ, 0.10f, 0.18f, 0.14f, 0.12f, 0.14f, 0.17f)
                } else {
                    // Tall main housing + lower wide-angle spot housing
                    b.addTaperedBox(side * 1.45f, 2.18f, armZ, 0.14f, 0.22f, 0.12f, 0.20f, 0.54f, r = 0.14f, g = 0.16f, b = 0.19f)
                    b.addBox(side * 1.45f, 2.02f, armZ, 0.13f, 0.18f, 0.16f, 0.15f, 0.17f, 0.20f)
                }
            }
            // Front blind-spot curb mirror above passenger windshield
            b.addBox(-0.62f, 3.04f, cabFrontZ + 0.18f, 0.05f, 0.05f, 0.30f, 0.14f, 0.16f, 0.19f)
            b.addBox(-0.62f, 2.94f, cabFrontZ + 0.30f, 0.28f, 0.14f, 0.10f, 0.16f, 0.18f, 0.22f)
        } else {
            // Classic West-Coast chrome brackets extending cleanly OUTSIDE cab doors (x=1.12 -> 1.46)
            for (side in listOf(-1f, 1f)) {
                // Upper & lower horizontal chrome struts + vertical outer tube
                b.addBox(side * 1.29f, 2.66f, 1.00f, 0.36f, 0.036f, 0.036f, 0.90f, 0.93f, 0.97f)
                b.addBox(side * 1.29f, 2.06f, 1.00f, 0.36f, 0.036f, 0.036f, 0.90f, 0.93f, 0.97f)
                b.addBox(side * 1.28f, 2.62f, 1.08f, 0.34f, 0.028f, 0.028f, 0.85f, 0.88f, 0.93f) // Diagonal brace
                b.addCylinderY(side * 1.47f, 1.84f, 1.00f, 0.022f, 0.022f, 0.88f, 8, 0.92f, 0.95f, 0.98f)
                // Main flat West-Coast mirror back housing (glass sits on -Z face!)
                b.addBox(side * 1.42f, 2.38f, 1.04f, 0.24f, 0.50f, 0.07f, 0.86f, 0.89f, 0.94f)
                // Lower convex wide-angle spot mirror housing
                b.addBox(side * 1.42f, 1.96f, 1.04f, 0.20f, 0.19f, 0.07f, 0.86f, 0.89f, 0.94f)
                // Dual front fender hood mirrors for authentic American Big-Rigs visibility!
                b.addCylinderY(side * 1.06f, 1.42f, 2.12f, 0.018f, 0.018f, 0.44f, 6, 0.86f, 0.89f, 0.94f)
                b.addBox(side * 1.06f, 1.90f, 2.14f, 0.22f, 0.22f, 0.06f, 0.84f, 0.87f, 0.92f)
            }
        }
        return b.build()
    }

    /**
     * Articulated trailer landing gear legs + cross-shaft + sand shoes + crank handle
     * translated vertically in GLRenderer from 0 (fully raised) to 1 (resting solidly on asphalt).
     */
    fun buildTrailerLandingGearMesh(): MeshData {
        val b = LowPolyBuilder()
        // Outer sleeve + inner telescopic foot reaching down to y = 0.02f when deployed
        b.addBox(-0.78f, 0.52f, -2.10f, 0.15f, 0.84f, 0.15f, 0.22f, 0.24f, 0.28f)
        b.addBox(0.78f, 0.52f, -2.10f, 0.15f, 0.84f, 0.15f, 0.22f, 0.24f, 0.28f)
        b.addBox(-0.78f, 0.06f, -2.10f, 0.30f, 0.09f, 0.30f, 0.16f, 0.18f, 0.20f) // Sand shoe L
        b.addBox(0.78f, 0.06f, -2.10f, 0.30f, 0.09f, 0.30f, 0.16f, 0.18f, 0.20f) // Sand shoe R
        b.addBox(0f, 0.62f, -2.10f, 1.56f, 0.08f, 0.08f, 0.26f, 0.28f, 0.32f) // Cross-shaft
        // Diagonal stabilizer struts
        b.addBox(-0.78f, 0.72f, -1.78f, 0.06f, 0.06f, 0.62f, 0.20f, 0.22f, 0.26f)
        b.addBox(0.78f, 0.72f, -1.78f, 0.06f, 0.06f, 0.62f, 0.20f, 0.22f, 0.26f)
        // Bright yellow/chrome hand crank on driver side (+X) so player spots it immediately
        b.addBox(1.00f, 0.88f, -2.10f, 0.36f, 0.06f, 0.06f, 0.96f, 0.72f, 0.10f)
        b.addBox(1.16f, 0.88f, -1.94f, 0.055f, 0.055f, 0.30f, 0.15f, 0.16f, 0.18f)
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
        // Fixed landing gear mounting brackets (articulated legs render in buildTrailerLandingGearMesh!)
        b.addBox(-0.78f, deckY - 0.14f, -2.10f, 0.24f, 0.22f, 0.26f, 0.18f, 0.20f, 0.24f)
        b.addBox(0.78f, deckY - 0.14f, -2.10f, 0.24f, 0.22f, 0.26f, 0.18f, 0.20f, 0.24f)
        // Front fifth-wheel kingpin plate & gladhand air/electrical receptacles
        b.addBox(0f, deckY - 0.12f, -0.02f, 1.48f, 0.06f, 0.96f, 0.16f, 0.17f, 0.20f)
        b.addCylinderY(0f, deckY - 0.26f, 0.0f, 0.055f, 0.055f, 0.16f, 8, 0.78f, 0.80f, 0.84f) // Kingpin
        b.addBox(-0.24f, deckY + 0.18f, 0.10f, 0.09f, 0.10f, 0.09f, 0.94f, 0.16f, 0.14f) // Red gladhand
        b.addBox(0.24f, deckY + 0.18f, 0.10f, 0.09f, 0.10f, 0.09f, 0.14f, 0.48f, 0.94f) // Blue gladhand
        b.addBox(0f, deckY + 0.18f, 0.10f, 0.08f, 0.09f, 0.09f, 0.18f, 0.82f, 0.34f) // Green electric socket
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
            TrailerType.FLATBED_MACHINERY -> {
                // Heavy steel-framed machinery flatbed carrying yellow wheel loader + compact skid steer!
                b.addBox(0f, 1.30f, -5.6f, 2.58f, 0.22f, 11.4f, 0.26f, 0.23f, 0.20f)
                for (px in floatArrayOf(-1.0f, -0.5f, 0f, 0.5f, 1.0f)) {
                    b.addBox(px, 1.42f, -5.6f, 0.36f, 0.03f, 11.2f, 0.44f, 0.32f, 0.20f)
                }
                b.addBox(0f, 2.10f, -0.25f, 2.46f, 1.38f, 0.14f, 0.22f, 0.24f, 0.28f) // Steel bulkhead
                // Rear fold-up steel loading ramps
                b.addBox(-0.78f, 1.98f, -11.22f, 0.62f, 1.32f, 0.12f, 0.28f, 0.30f, 0.34f)
                b.addBox(0.78f, 1.98f, -11.22f, 0.62f, 1.32f, 0.12f, 0.28f, 0.30f, 0.34f)
                // Heavy Yellow Wheel Loader (Cargador Frontal) strapped center-forward
                b.addBox(0f, 2.02f, -4.3f, 1.92f, 0.72f, 3.30f, 0.96f, 0.70f, 0.08f)
                b.addTaperedBox(0f, 2.38f, -4.5f, 1.28f, 1.36f, 1.12f, 1.12f, 0.98f, r = 0.18f, g = 0.22f, b = 0.26f) // Cab glass
                b.addBox(0f, 3.38f, -4.5f, 1.18f, 0.09f, 1.18f, 0.96f, 0.70f, 0.08f) // Cab roof
                // Front loader arms & big curved steel bucket
                b.addBox(-0.62f, 1.96f, -2.05f, 0.16f, 0.26f, 1.65f, 0.96f, 0.70f, 0.08f)
                b.addBox(0.62f, 1.96f, -2.05f, 0.16f, 0.26f, 1.65f, 0.96f, 0.70f, 0.08f)
                b.addBox(0f, 1.72f, -1.25f, 2.18f, 0.64f, 0.56f, 0.20f, 0.22f, 0.25f) // Loader bucket
                for (wx in floatArrayOf(-0.98f, 0.98f)) {
                    for (wz in floatArrayOf(-3.2f, -5.3f)) {
                        b.addWheelX(wx, 1.88f, wz, 0.42f, 0.48f, sides = 14)
                    }
                }
                // Rear Bulldozer / Backhoe Tractor
                b.addBox(0f, 1.92f, -8.8f, 1.72f, 0.62f, 2.40f, 0.92f, 0.56f, 0.08f)
                b.addBox(0f, 2.66f, -9.0f, 1.16f, 0.86f, 1.10f, 0.18f, 0.22f, 0.26f)
                b.addBox(0f, 1.72f, -7.35f, 2.14f, 0.58f, 0.22f, 0.26f, 0.28f, 0.32f) // Dozer blade
                b.addBox(-0.88f, 1.66f, -8.8f, 0.40f, 0.42f, 2.20f, 0.13f, 0.14f, 0.16f) // Tracks L
                b.addBox(0.88f, 1.66f, -8.8f, 0.40f, 0.42f, 2.20f, 0.13f, 0.14f, 0.16f) // Tracks R
                // Chains & amber oversize warning banner
                for (sz in listOf(-2.5f, -5.8f, -7.9f, -9.8f)) {
                    b.addBox(0f, 1.56f, sz, 2.54f, 0.22f, 0.07f, 0.96f, 0.48f, 0.06f)
                }
                b.addBox(0f, 1.24f, -11.32f, 1.72f, 0.24f, 0.05f, 0.98f, 0.82f, 0.08f)
                b.addBox(-0.92f, 1.22f, -11.30f, 0.34f, 0.16f, 0.06f, 0.96f, 0.14f, 0.14f)
                b.addBox(0.92f, 1.22f, -11.30f, 0.34f, 0.16f, 0.06f, 0.96f, 0.14f, 0.14f)
            }
            TrailerType.GRAIN_HOPPER -> {
                // Classic Mexican highway Tolva Granera (ribbed aluminum sides, twin bottom chutes, rolled tarp!)
                b.addBox(0f, 2.48f, -5.6f, 2.46f, 2.18f, 11.1f, 0.86f, 0.88f, 0.92f)
                b.addTaperedBox(0f, 3.57f, -5.6f, 2.46f, 11.1f, 2.12f, 10.9f, 0.22f, r = 0.22f, g = 0.30f, b = 0.42f) // Rolled blue/slate tarp
                // Vertical structural aluminum ribs along both sides
                for (i in 0 until 10) {
                    val rz = -0.85f - i * 1.05f
                    b.addBox(0f, 2.48f, rz, 2.52f, 2.12f, 0.09f, 0.74f, 0.77f, 0.82f)
                }
                // Twin bottom V-shaped grain hopper discharge chutes
                for (hz in floatArrayOf(-3.6f, -7.2f)) {
                    b.addTaperedBox(0f, 0.72f, hz, 1.15f, 1.25f, 2.26f, 2.65f, 0.72f, r = 0.72f, g = 0.75f, b = 0.80f)
                    b.addBox(0f, 0.68f, hz, 1.08f, 0.10f, 1.08f, 0.18f, 0.20f, 0.24f)
                }
                // Accent stripe + rear service ladder
                b.addBox(0f, 2.18f, -5.6f, 2.54f, 0.26f, 11.0f, aR, aG, aB)
                b.addBox(-0.24f, 2.38f, -11.22f, 0.05f, 2.32f, 0.05f, 0.76f, 0.79f, 0.84f)
                b.addBox(0.24f, 2.38f, -11.22f, 0.05f, 2.32f, 0.05f, 0.76f, 0.79f, 0.84f)
                for (ry in floatArrayOf(1.50f, 1.92f, 2.34f, 2.76f, 3.18f)) {
                    b.addBox(0f, ry, -11.22f, 0.48f, 0.04f, 0.04f, 0.82f, 0.85f, 0.90f)
                }
                b.addBox(-0.92f, 1.28f, -11.26f, 0.34f, 0.16f, 0.06f, 0.96f, 0.14f, 0.14f)
                b.addBox(0.92f, 1.28f, -11.26f, 0.34f, 0.16f, 0.06f, 0.96f, 0.14f, 0.14f)
            }
            TrailerType.CAR_HAULER -> {
                // Madrina Portavehículos — open double-deck tubular steel carrier loaded with 4 new vehicles!
                b.addBox(0f, 1.22f, -5.6f, 2.48f, 0.16f, 11.3f, 0.18f, 0.20f, 0.24f) // Lower deck
                b.addBox(0f, 2.86f, -5.6f, 2.44f, 0.14f, 10.6f, 0.22f, 0.25f, 0.30f) // Upper deck
                for (px in floatArrayOf(-1.18f, 1.18f)) {
                    for (pz in floatArrayOf(-0.6f, -3.6f, -6.8f, -10.2f)) {
                        b.addBox(px, 2.04f, pz, 0.10f, 1.66f, 0.12f, 0.28f, 0.32f, 0.38f)
                    }
                    b.addBox(px, 2.86f, -5.6f, 0.08f, 0.28f, 10.6f, 0.92f, 0.62f, 0.10f) // Safety rails
                    b.addBox(px, 1.22f, -5.6f, 0.08f, 0.24f, 11.2f, 0.92f, 0.62f, 0.10f)
                }
                // 2 lower deck cars (white SUV & crimson sedan)
                val carSpecs = listOf(
                    Triple(-3.1f, 1.56f, floatArrayOf(0.92f, 0.94f, 0.96f)),
                    Triple(-7.8f, 1.56f, floatArrayOf(0.84f, 0.18f, 0.18f)),
                    Triple(-3.0f, 3.22f, floatArrayOf(0.18f, 0.48f, 0.88f)),
                    Triple(-7.8f, 3.22f, floatArrayOf(0.94f, 0.72f, 0.14f))
                )
                for ((cz, baseY, col) in carSpecs) {
                    b.addBox(0f, baseY + 0.18f, cz, 1.76f, 0.46f, 3.85f, col[0], col[1], col[2])
                    b.addTaperedBox(0f, baseY + 0.42f, cz - 0.15f, 1.64f, 2.25f, 1.44f, 1.72f, 0.48f, r = 0.15f, g = 0.22f, b = 0.32f)
                    b.addBox(0f, baseY + 0.91f, cz - 0.15f, 1.42f, 0.06f, 1.64f, col[0], col[1], col[2])
                    for (wx in floatArrayOf(-0.84f, 0.84f)) {
                        b.addWheelX(wx, baseY, cz + 1.18f, 0.22f, 0.30f, sides = 10)
                        b.addWheelX(wx, baseY, cz - 1.18f, 0.22f, 0.30f, sides = 10)
                    }
                }
                b.addBox(-0.92f, 1.22f, -11.30f, 0.34f, 0.16f, 0.06f, 0.96f, 0.14f, 0.14f)
                b.addBox(0.92f, 1.22f, -11.30f, 0.34f, 0.16f, 0.06f, 0.96f, 0.14f, 0.14f)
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

        // Turn signal & wiper steering column stalks (hands visibly animate toward these!)
        b.addBox(0.66f, 2.11f, 0.69f, 0.16f, 0.022f, 0.022f, 0.14f, 0.15f, 0.18f)
        b.addBox(0.30f, 2.11f, 0.69f, 0.16f, 0.022f, 0.022f, 0.14f, 0.15f, 0.18f)
        // Overhead air horn pull lanyard on left A-pillar/roof
        b.addCylinderY(0.92f, 2.48f, 0.72f, 0.009f, 0.009f, 0.34f, 6, trimR * 0.9f, trimG * 0.75f, trimB * 0.35f)

        // Center angled switch & air brake valve panel (yellow tractor + red trailer valves)
        b.addBox(-0.10f, 2.02f, 0.90f, 0.34f, 0.18f, 0.08f, 0.09f, 0.10f, 0.13f)
        b.addBox(-0.02f, 2.04f, 0.855f, 0.052f, 0.052f, 0.05f, 0.96f, 0.80f, 0.10f)
        b.addBox(-0.15f, 2.04f, 0.855f, 0.052f, 0.052f, 0.05f, 0.92f, 0.18f, 0.18f)
        // Accent trim strip across passenger dash
        b.addBox(-0.56f, 2.25f, 0.915f, 0.88f, 0.036f, 0.025f, dashR * 1.25f, dashG * 1.25f, dashB * 1.25f)
        b.addBox(-0.56f, 2.275f, 0.912f, 0.88f, 0.010f, 0.026f, trimR, trimG, trimB)
        // Overhead cab dome light lens
        b.addBox(0f, 2.885f, 0.48f, 0.28f, 0.025f, 0.14f, 0.96f, 0.86f, 0.64f)
        b.addCylinderY(0.18f, 2.38f, 0.86f, 0.016f, 0.012f, 0.38f, 6, 0.10f, 0.11f, 0.13f)

        // Aligned Steering Column connecting dash to wheel hub (0.48, 2.11, 0.62)
        b.addTaperedBox(0.48f, 1.98f, 0.80f, 0.10f, 0.32f, 0.08f, 0.26f, 0.16f, topDz = -0.14f, r = 0.14f, g = 0.15f, b = 0.18f)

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

        // Visible sculpted exterior hood & mirror housing brackets (for Euro COE keep short cabover nose)
        val isEuroCab = spec.hoodStyle == HoodStyle.EURO_COE_SCANYO ||
            spec.hoodStyle == HoodStyle.EURO_COE_FH16 ||
            spec.hoodStyle == HoodStyle.EURO_COE_ACTROS ||
            spec.hoodStyle == HoodStyle.EURO_COE_MANO ||
            spec.hoodStyle == HoodStyle.EURO_COE_DAFO
        if (!isEuroCab && includeExteriorHood) {
            b.addTaperedBox(0f, 1.78f, 1.85f, 1.44f, 1.46f, 1.16f, 1.38f, 0.16f, topDz = -0.03f, r = pR, g = pG, b = pB)
            b.addBox(0f, 1.94f, 1.85f, 0.14f, 0.03f, 1.25f, aR, aG, aB)
            b.addCylinderY(-0.74f, 1.72f, 1.94f, 0.02f, 0.02f, 0.24f, 6, 0.80f, 0.83f, 0.88f)
            b.addBox(-0.74f, 1.98f, 1.97f, 0.22f, 0.22f, 0.04f, 0.80f, 0.83f, 0.88f)
        }
        // Overhead center rearview mirror inside windshield header (exterior side mirrors render via buildExteriorMirrorsMesh!)
        b.addBox(-0.20f, 2.74f, 1.06f, 0.36f, 0.17f, 0.04f, 0.16f, 0.18f, 0.22f)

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
        // Proud 3D beveled lens box visible clearly from front, side, and oblique angles without Z-clipping!
        b.addBox(0f, 0f, 0f, 0.30f, 0.17f, 0.14f, r, g, bl)
        b.addBox(0f, 0f, 0.04f, 0.24f, 0.12f, 0.10f, minOf(1f, r * 1.15f), minOf(1f, g * 1.15f), minOf(1f, bl * 1.15f))
        return b.build()
    }

    /**
     * Full 3D toroidal steering wheel customized per truck model (rim material, spoke layout, brand horn badge).
     */
    fun buildSteeringWheelMesh(spec: AmericanTruckSpec? = null): MeshData {
        val b = LowPolyBuilder()
        val style = spec?.hoodStyle ?: HoodStyle.CLASSIC_SQUARE
        val majorR = 0.185f
        val minorR = 0.021f
        val ringSides = 32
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
            HoodStyle.EURO_COE_SCANYO, HoodStyle.CHISELED_MACKO -> Triple(0.26f, 0.28f, 0.32f)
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
