package com.example.simulation

import com.example.data.MexicoBiome
import com.example.data.MexicoRoute
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

data class RoadNode(
    val s: Float,
    val x: Float,
    val y: Float,
    val z: Float,
    val headingRad: Float,
    val slopeRad: Float,
    val curvature: Float,
    val isBridge: Boolean = false,
    val isTollPlaza: Boolean = false
)

data class RoadSample(
    val s: Float,
    val x: Float,
    val y: Float,
    val z: Float,
    val headingRad: Float,
    val slopeRad: Float,
    val curvature: Float,
    val aheadGradePercent: Int,
    val aheadCurveStrength: Float
)

class MutableRoadSample(
    var s: Float = 0f,
    var x: Float = 0f,
    var y: Float = 0f,
    var z: Float = 0f,
    var headingRad: Float = 0f,
    var slopeRad: Float = 0f,
    var curvature: Float = 0f,
    var aheadGradePercent: Int = 0,
    var aheadCurveStrength: Float = 0f
)

data class SceneryProp(
    val x: Float,
    val y: Float,
    val z: Float,
    val yawRad: Float,
    val scale: Float,
    val kind: PropKind
)

enum class PropKind {
    CACTUS_SAGUARO,
    CACTUS_NOPAL,
    PINE_TREE,
    PALM_TREE,
    ROCK_MESA,
    MOUNTAIN_PEAK,
    HIGHWAY_SIGN,
    TOLL_BOOTH,
    MEXICAN_HOUSE,
    RANCH_BARN,
    PUEBLO_CHURCH,
    GAS_STATION,
    COMPANY_WAREHOUSE
}

data class WaterBody(
    val x: Float,
    val y: Float,
    val z: Float,
    val yawRad: Float,
    val width: Float,
    val length: Float
)

enum class TrafficVehicleType {
    SEDAN,
    PICKUP,
    COACH_BUS,
    TRAILER_TRUCK
}

data class TrafficVehicle(
    var s: Float,
    var laneOffset: Float,
    var targetLaneOffset: Float,
    var speedMs: Float,
    val desiredSpeedMs: Float,
    val isOncoming: Boolean,
    val type: TrafficVehicleType,
    val colorIndex: Int,
    var isBraking: Boolean = false,
    var blinkerLeft: Boolean = false,
    var blinkerRight: Boolean = false,
    var overtakeTimer: Float = 0f,
    var hasCrashed: Boolean = false,
    var crashPulloverTimer: Float = 0f,
    var honkCooldown: Float = 0f,
    var yawJitterRad: Float = 0f,
    var headingRad: Float = 0f,
    var pitchRad: Float = 0f,
    var rollRad: Float = 0f,
    var wheelSpinRad: Float = 0f
)

/**
 * Memory-efficient 1:1 Scale Streaming Highway World (fits cleanly in < 1GB RAM devices!).
 * Coarse spline control points are stored every 160m (~2,600 nodes for 425 km = ~80 KB RAM),
 * and detailed 16m road segments, Mexican pueblos/ranchos & biome props are streamed on demand.
 */
class MexicoRoadWorld(
    val route: MexicoRoute,
    private val coarseNodes: Array<RoadNode>,
    private val coarseStep: Float,
    val propDensity: Int,
    val traffic: MutableList<TrafficVehicle>
) {
    val totalLength: Float = route.simulatedLengthMeters
    private var lastHintIdx = 0

    // Precomputed lightweight overview polyline for the functional GPS map (zero runtime allocations!)
    val mapPoints: List<Pair<Float, Float>> by lazy {
        val target = 90
        val step = (coarseNodes.size / target).coerceAtLeast(1)
        buildList(target + 2) {
            var i = 0
            while (i < coarseNodes.size) {
                add(coarseNodes[i].x to coarseNodes[i].z)
                i += step
            }
            val last = coarseNodes.last()
            add(last.x to last.z)
        }
    }

    val gasStationDistances: List<Float> by lazy {
        buildList {
            add(260f)
            var s = 1320f
            while (s < totalLength - 500f) {
                add(s)
                s += 6500f
            }
        }
    }

    val waterBodies: List<WaterBody> by lazy {
        buildList {
            // Scenic river/lagoon stretches visible early and along valleys/bridges
            val firstS = 410f.coerceAtMost(totalLength * 0.45f)
            var s = firstS
            var idx = 0
            while (s < totalLength - 260f) {
                val sample = sampleAtDistance(s)
                val side = if (idx % 2 == 0) -1f else 1f
                val lx = cos(sample.headingRad)
                val lz = -sin(sample.headingRad)
                add(
                    WaterBody(
                        x = sample.x + lx * (56f * side),
                        y = sample.y - 1.55f,
                        z = sample.z + lz * (56f * side),
                        yawRad = sample.headingRad,
                        width = if (idx % 3 == 0) 64f else 48f,
                        length = if (idx % 3 == 0) 240f else 190f
                    )
                )
                s += 2600f
                idx++
            }
        }
    }

    private fun isInsideWater(wx: Float, wz: Float): Boolean {
        for (i in waterBodies.indices) {
            val w = waterBodies[i]
            val dx = wx - w.x
            val dz = wz - w.z
            if (dx * dx + dz * dz < (w.length * 0.56f) * (w.length * 0.56f)) {
                val cosY = cos(-w.yawRad)
                val sinY = sin(-w.yawRad)
                val localX = dx * cosY - dz * sinY
                val localZ = dx * sinY + dz * cosY
                if (kotlin.math.abs(localX) < w.width * 0.56f && kotlin.math.abs(localZ) < w.length * 0.54f) {
                    return true
                }
            }
        }
        return false
    }

    val tollBoothDistances: List<Float> by lazy {
        if (route.tollBoothCount <= 0) emptyList()
        else {
            val interval = totalLength / (route.tollBoothCount + 1)
            (1..route.tollBoothCount).map { it * interval }
        }
    }

    fun isNearGasStation(s: Float): Boolean {
        return gasStationAnchorNear(s, maxDistMeters = 90f) != null
    }

    /**
     * Returns world (x, y, z) of the nearest diesel pump dispenser within maxDistMeters along the highway.
     * Matches the exact station generation coordinates in [generateWindowProps] (lat=14.6m on +left side).
     */
    fun gasStationAnchorNear(s: Float, maxDistMeters: Float = 90f): Triple<Float, Float, Float>? {
        var bestDist = maxDistMeters
        var bestS: Float? = null
        for (i in gasStationDistances.indices) {
            val gs = gasStationDistances[i]
            val d = kotlin.math.abs(gs - s)
            if (d <= bestDist) {
                bestDist = d
                bestS = gs
            }
        }
        val stationS = bestS ?: return null
        val sample = sampleAtDistance(stationS)
        val lx = cos(sample.headingRad)
        val lz = -sin(sample.headingRad)
        // Station sits at lat=14.6m on side=+1 (+left); diesel pump island sits at local X=-1.8m -> net 12.8m left
        val pumpX = sample.x + lx * 12.8f
        val pumpZ = sample.z + lz * 12.8f
        return Triple(pumpX, sample.y + 1.15f, pumpZ)
    }

    fun nextGasStationDistance(currentS: Float): Float {
        for (i in gasStationDistances.indices) {
            val gs = gasStationDistances[i]
            if (gs > currentS - 60f) return (gs - currentS).coerceAtLeast(0f)
        }
        return -1f
    }

    fun sampleInto(dist: Float, out: MutableRoadSample) {
        val clamped = dist.coerceIn(0f, totalLength - 0.1f)
        val idxF = clamped / coarseStep
        val idx = idxF.toInt().coerceIn(0, coarseNodes.size - 2)
        val t = idxF - idx
        val a = coarseNodes[idx]
        val b = coarseNodes[idx + 1]

        val heading = lerpAngle(a.headingRad, b.headingRad, t)
        val slope = a.slopeRad + (b.slopeRad - a.slopeRad) * t
        val t2 = t * t
        val t3 = t2 * t
        val h00 = 2f * t3 - 3f * t2 + 1f
        val h10 = t3 - 2f * t2 + t
        val h01 = -2f * t3 + 3f * t2
        val h11 = t3 - t2
        val m0 = kotlin.math.tan(a.slopeRad) * coarseStep
        val m1 = kotlin.math.tan(b.slopeRad) * coarseStep
        val smoothY = h00 * a.y + h10 * m0 + h01 * b.y + h11 * m1

        val lookIdx = (idx + 2).coerceAtMost(coarseNodes.lastIndex)
        val look = coarseNodes[lookIdx]

        out.s = clamped
        out.x = a.x + (b.x - a.x) * t
        out.y = smoothY
        out.z = a.z + (b.z - a.z) * t
        out.headingRad = heading
        out.slopeRad = slope
        out.curvature = a.curvature + (b.curvature - a.curvature) * t
        out.aheadGradePercent = (sin(look.slopeRad) * 100f).toInt()
        out.aheadCurveStrength = look.curvature
    }

    fun sampleAtDistance(dist: Float): RoadSample {
        val clamped = dist.coerceIn(0f, totalLength - 0.1f)
        val idxF = clamped / coarseStep
        val idx = idxF.toInt().coerceIn(0, coarseNodes.size - 2)
        val t = idxF - idx
        val a = coarseNodes[idx]
        val b = coarseNodes[idx + 1]

        val heading = lerpAngle(a.headingRad, b.headingRad, t)
        val slope = a.slopeRad + (b.slopeRad - a.slopeRad) * t
        // Cubic Hermite elevation interpolation using node slopes -> smooth C1 road curves (zero stair-steps!)
        val t2 = t * t
        val t3 = t2 * t
        val h00 = 2f * t3 - 3f * t2 + 1f
        val h10 = t3 - 2f * t2 + t
        val h01 = -2f * t3 + 3f * t2
        val h11 = t3 - t2
        val m0 = kotlin.math.tan(a.slopeRad) * coarseStep
        val m1 = kotlin.math.tan(b.slopeRad) * coarseStep
        val smoothY = h00 * a.y + h10 * m0 + h01 * b.y + h11 * m1

        val lookIdx = (idx + 2).coerceAtMost(coarseNodes.lastIndex)
        val look = coarseNodes[lookIdx]

        return RoadSample(
            s = clamped,
            x = a.x + (b.x - a.x) * t,
            y = smoothY,
            z = a.z + (b.z - a.z) * t,
            headingRad = heading,
            slopeRad = slope,
            curvature = a.curvature + (b.curvature - a.curvature) * t,
            aheadGradePercent = (sin(look.slopeRad) * 100f).toInt(),
            aheadCurveStrength = look.curvature
        )
    }

    /**
     * Finds the nearest point along the 1:1 highway spline for true free-roam physics.
     */
    fun findNearestOnSpline(worldX: Float, worldZ: Float): Pair<RoadSample, Float> {
        val searchStart = (lastHintIdx - 4).coerceAtLeast(0)
        val searchEnd = (lastHintIdx + 6).coerceAtMost(coarseNodes.size - 2)
        var bestIdx = lastHintIdx.coerceIn(0, coarseNodes.size - 2)
        var bestDistSq = Float.MAX_VALUE

        for (i in searchStart..searchEnd) {
            val n = coarseNodes[i]
            val dx = worldX - n.x
            val dz = worldZ - n.z
            val d2 = dx * dx + dz * dz
            if (d2 < bestDistSq) {
                bestDistSq = d2
                bestIdx = i
            }
        }

        if (bestDistSq > 450f * 450f) {
            for (i in 0 until coarseNodes.size - 1) {
                val n = coarseNodes[i]
                val dx = worldX - n.x
                val dz = worldZ - n.z
                val d2 = dx * dx + dz * dz
                if (d2 < bestDistSq) {
                    bestDistSq = d2
                    bestIdx = i
                }
            }
        }

        lastHintIdx = bestIdx
        val a = coarseNodes[bestIdx]
        val b = coarseNodes[bestIdx + 1]
        val abX = b.x - a.x
        val abZ = b.z - a.z
        val abLenSq = (abX * abX + abZ * abZ).coerceAtLeast(1f)
        val t = (((worldX - a.x) * abX + (worldZ - a.z) * abZ) / abLenSq).coerceIn(0f, 1f)
        val sExact = (a.s + (b.s - a.s) * t).coerceIn(0f, totalLength - 0.1f)
        val sample = sampleAtDistance(sExact)

        val rx = -cos(sample.headingRad)
        val rz = sin(sample.headingRad)
        val lateral = (worldX - sample.x) * rx + (worldZ - sample.z) * rz
        return sample to lateral
    }

    fun buildWindowNodes(startS: Float, endS: Float, stepMeters: Float = 16f): List<RoadNode> {
        val list = ArrayList<RoadNode>(((endS - startS) / stepMeters).toInt() + 2)
        val tollInterval = if (route.tollBoothCount > 0) totalLength / (route.tollBoothCount + 1) else totalLength * 2f

        var s = startS.coerceAtLeast(0f)
        val limit = endS.coerceAtMost(totalLength)
        while (s <= limit + 0.01f) {
            val sample = sampleAtDistance(s)
            val isBridge = route.biome == MexicoBiome.SIERRA_MADRE && ((s % 28000f) in 12000f..12700f)
            val modToll = s % tollInterval
            val isToll = s > 400f && s < totalLength - 400f && modToll < stepMeters
            list.add(
                RoadNode(
                    s = s,
                    x = sample.x,
                    y = sample.y,
                    z = sample.z,
                    headingRad = sample.headingRad,
                    slopeRad = sample.slopeRad,
                    curvature = sample.curvature,
                    isBridge = isBridge,
                    isTollPlaza = isToll
                )
            )
            s += stepMeters
        }
        return list
    }

    fun generateWindowProps(startS: Float, endS: Float): List<SceneryProp> {
        val props = ArrayList<SceneryProp>()
        val step = when (propDensity) {
            1 -> 52f
            2 -> 36f
            else -> 26f
        }
        val firstGrid = ((startS / step).toInt() * step).coerceAtLeast(step)
        val tollInterval = if (route.tollBoothCount > 0) totalLength / (route.tollBoothCount + 1) else totalLength * 2f

        // Spawn real-world-style Mexican company warehouses at origin (s=28m) and destination (s=total-42m)
        val originBayS = 28f
        if (originBayS in (startS - 45f)..(endS + 45f)) {
            val os = sampleAtDistance(originBayS)
            val orx = -cos(os.headingRad)
            val orz = sin(os.headingRad)
            props.add(
                SceneryProp(
                    os.x + orx * 19.5f,
                    os.y - 0.04f,
                    os.z + orz * 19.5f,
                    os.headingRad,
                    1.0f,
                    PropKind.COMPANY_WAREHOUSE
                )
            )
        }
        val destBayS = (totalLength - 42f).coerceAtLeast(120f)
        if (destBayS in (startS - 45f)..(endS + 45f)) {
            val ds = sampleAtDistance(destBayS)
            val drx = -cos(ds.headingRad)
            val drz = sin(ds.headingRad)
            props.add(
                SceneryProp(
                    ds.x + drx * 19.5f,
                    ds.y - 0.04f,
                    ds.z + drz * 19.5f,
                    ds.headingRad,
                    1.0f,
                    PropKind.COMPANY_WAREHOUSE
                )
            )
        }

        // Spawn official realistic gas stations at their exact anchor coordinates (1:1 with manual refueling pump!)
        for (i in gasStationDistances.indices) {
            val gs = gasStationDistances[i]
            if (gs >= startS && gs < endS) {
                val gsSample = sampleAtDistance(gs)
                val glx = cos(gsSample.headingRad)
                val glz = -sin(gsSample.headingRad)
                props.add(
                    SceneryProp(
                        gsSample.x + glx * 14.6f,
                        gsSample.y - 0.04f,
                        gsSample.z + glz * 14.6f,
                        gsSample.headingRad,
                        1.0f,
                        PropKind.GAS_STATION
                    )
                )
            }
        }

        var s = firstGrid
        while (s < endS && s < totalLength - 32f) {
            val sample = sampleAtDistance(s)
            val gridIdx = (s / step).toInt()
            val rng = Random((s.toInt() * 73856093) xor route.id.hashCode())
            val lx = cos(sample.headingRad)
            val lz = -sin(sample.headingRad)

            if (s > 500f && (s % tollInterval) < step) {
                props.add(SceneryProp(sample.x, sample.y, sample.z, sample.headingRad, 1.0f, PropKind.TOLL_BOOTH))
                s += step
                continue
            }

            // Green SCT highway sign periodically
            if (gridIdx % 9 == 0) {
                props.add(
                    SceneryProp(
                        sample.x - lx * 10.2f,
                        sample.y,
                        sample.z - lz * 10.2f,
                        sample.headingRad,
                        1.0f,
                        PropKind.HIGHWAY_SIGN
                    )
                )
            }

            // Mexican Pueblo Zone (near start 220..520m and every 6.5 km!)
            val puebloMod = s % 6500f
            val inPueblo = (s in 200f..520f) || (puebloMod in 1200f..1520f)
            val nearAnyGas = gasStationDistances.any { kotlin.math.abs(it - s) < 26f }
            if (inPueblo) {
                val side = if (gridIdx % 2 == 0) 1f else -1f
                if (!nearAnyGas && gridIdx % 4 == 0 && (gridIdx / 4) % 2 != 0) {
                    props.add(
                        SceneryProp(
                            sample.x + lx * 28f * side,
                            sample.y - 0.1f,
                            sample.z + lz * 28f * side,
                            sample.headingRad + (if (side > 0) 0f else PI.toFloat()),
                            1.0f,
                            PropKind.PUEBLO_CHURCH
                        )
                    )
                }
                // Keep houses out of the gas station pull-in forecourt!
                if (!nearAnyGas) {
                    val houseLat = 18f + rng.nextFloat() * 15f
                    props.add(
                        SceneryProp(
                            sample.x + lx * houseLat * side,
                            sample.y - 0.1f,
                            sample.z + lz * houseLat * side,
                            sample.headingRad + (if (side > 0) 1.57f else -1.57f),
                            0.90f + rng.nextFloat() * 0.25f,
                            PropKind.MEXICAN_HOUSE
                        )
                    )
                }
                val houseLat2 = 19f + rng.nextFloat() * 18f
                props.add(
                    SceneryProp(
                        sample.x - lx * houseLat2 * side,
                        sample.y - 0.1f,
                        sample.z - lz * houseLat2 * side,
                        sample.headingRad + (if (side > 0) -1.57f else 1.57f),
                        0.85f + rng.nextFloat() * 0.30f,
                        PropKind.MEXICAN_HOUSE
                    )
                )
            } else if (gridIdx % 7 == 0 && !nearAnyGas) {
                // Scattered rural ranchos & countryside houses
                val side = if (rng.nextBoolean()) 1f else -1f
                val lat = 22f + rng.nextFloat() * 24f
                val ruralKind = if (rng.nextFloat() < 0.55f) PropKind.RANCH_BARN else PropKind.MEXICAN_HOUSE
                props.add(
                    SceneryProp(
                        sample.x + lx * lat * side,
                        sample.y - 0.2f,
                        sample.z + lz * lat * side,
                        sample.headingRad + (rng.nextFloat() - 0.5f) * 0.6f,
                        0.9f + rng.nextFloat() * 0.25f,
                        ruralKind
                    )
                )
            }

            // Roadside cacti, trees, desert boulders (keep clear of company yards & water!)
            val nearCompany = kotlin.math.abs(s - originBayS) < 42f || kotlin.math.abs(s - destBayS) < 42f
            for (side in listOf(-1f, 1f)) {
                if (nearCompany && side < 0f) continue
                val lat = if (inPueblo) 36f + rng.nextFloat() * 24f else 13f + rng.nextFloat() * 38f
                val px = sample.x + lx * lat * side
                val pz = sample.z + lz * lat * side
                if (isInsideWater(px, pz)) continue
                val kind = pickPropForBiome(route.biome, rng)
                val scale = 0.85f + rng.nextFloat() * 0.68f
                props.add(SceneryProp(px, sample.y - 0.1f, pz, rng.nextFloat() * 6.28f, scale, kind))
            }

            // Distant low-poly Sierra mountains
            if (gridIdx % 3 == 0) {
                val side = if (rng.nextBoolean()) 1f else -1f
                val lat = 84f + rng.nextFloat() * 90f
                val mx = sample.x + lx * lat * side
                val mz = sample.z + lz * lat * side
                if (!isInsideWater(mx, mz)) {
                    props.add(
                        SceneryProp(
                            mx,
                            sample.y - 3.5f,
                            mz,
                            rng.nextFloat() * 6.28f,
                            1.0f + rng.nextFloat() * 1.4f,
                            PropKind.MOUNTAIN_PEAK
                        )
                    )
                }
            }

            s += step
        }
        return props
    }

    private fun pickPropForBiome(biome: MexicoBiome, rng: Random): PropKind {
        val r = rng.nextFloat()
        return when (biome) {
            MexicoBiome.DESIERTO_SONORA -> when {
                r < 0.45f -> PropKind.CACTUS_SAGUARO
                r < 0.75f -> PropKind.CACTUS_NOPAL
                else -> PropKind.ROCK_MESA
            }
            MexicoBiome.SIERRA_MADRE -> when {
                r < 0.74f -> PropKind.PINE_TREE
                else -> PropKind.ROCK_MESA
            }
            MexicoBiome.SELVA_NIEBLA -> when {
                r < 0.50f -> PropKind.PALM_TREE
                r < 0.85f -> PropKind.PINE_TREE
                else -> PropKind.ROCK_MESA
            }
            MexicoBiome.ALTIPLANO -> when {
                r < 0.34f -> PropKind.CACTUS_NOPAL
                r < 0.62f -> PropKind.CACTUS_SAGUARO
                r < 0.84f -> PropKind.PINE_TREE
                else -> PropKind.ROCK_MESA
            }
            MexicoBiome.CANON_NORTE -> when {
                r < 0.42f -> PropKind.ROCK_MESA
                r < 0.75f -> PropKind.CACTUS_SAGUARO
                else -> PropKind.PINE_TREE
            }
        }
    }

    private fun lerpAngle(a: Float, b: Float, t: Float): Float {
        var diff = (b - a) % (2f * PI.toFloat())
        if (diff > PI.toFloat()) diff -= 2f * PI.toFloat()
        if (diff < -PI.toFloat()) diff += 2f * PI.toFloat()
        return a + diff * t
    }
}

object MexicoRoadGenerator {
    fun generate(route: MexicoRoute, trafficCount: Int, propDensity: Int): MexicoRoadWorld {
        val coarseStep = 20f
        val count = (route.simulatedLengthMeters / coarseStep).toInt().coerceAtLeast(200)
        val nodes = ArrayList<RoadNode>(count + 1)

        var x = 0f
        var y = 0f
        var z = 0f
        var heading = 0f

        for (i in 0..count) {
            val s = i * coarseStep
            val km = s / 1000f
            val (curv, slope) = when (route.biome) {
                MexicoBiome.ALTIPLANO -> {
                    val c = 0.0012f * sin(km * 0.45f) + 0.0008f * cos(km * 0.19f)
                    val g = 0.038f * sin(km * 0.55f) + 0.014f * cos(km * 1.1f)
                    c to g
                }
                MexicoBiome.SIERRA_MADRE -> {
                    val c = 0.0032f * sin(km * 0.95f) + 0.0020f * cos(km * 0.52f)
                    val g = 0.075f * sin(km * 0.65f) - 0.025f * cos(km * 1.35f)
                    c to g
                }
                MexicoBiome.SELVA_NIEBLA -> {
                    val c = 0.0026f * sin(km * 0.80f) + 0.0016f * cos(km * 0.42f)
                    val g = -0.055f * (0.5f + 0.5f * sin(km * 0.35f)) + 0.022f * cos(km * 0.9f)
                    c to g
                }
                MexicoBiome.DESIERTO_SONORA -> {
                    val c = 0.0006f * sin(km * 0.25f)
                    val g = 0.020f * sin(km * 0.35f)
                    c to g
                }
                MexicoBiome.CANON_NORTE -> {
                    val c = 0.0018f * sin(km * 0.60f) + 0.0010f * cos(km * 0.31f)
                    val g = -0.032f * sin(km * 0.48f) + 0.018f * cos(km * 0.85f)
                    c to g
                }
            }

            val edgeFlatten = if (i < 4 || i > count - 4) 0.1f else 1f
            val effCurv = curv * edgeFlatten
            val effSlope = slope * edgeFlatten

            nodes.add(
                RoadNode(
                    s = s,
                    x = x,
                    y = y,
                    z = z,
                    headingRad = heading,
                    slopeRad = atan2(effSlope, 1f),
                    curvature = effCurv
                )
            )

            // Midpoint Runge-Kutta step so road chord matches interpolated heading accurately
            val midHeading = heading + effCurv * coarseStep * 0.5f
            x += sin(midHeading) * coarseStep
            z += cos(midHeading) * coarseStep
            y += effSlope * coarseStep
            heading += effCurv * coarseStep
        }

        val traffic = ArrayList<TrafficVehicle>()
        val rng = Random(route.id.hashCode())
        val types = TrafficVehicleType.entries
        for (i in 0 until trafficCount) {
            val oncoming = i % 2 == 1
            val vType = types[i % types.size]
            val baseSpeed = when (vType) {
                TrafficVehicleType.SEDAN -> 24f + rng.nextFloat() * 7f
                TrafficVehicleType.PICKUP -> 22f + rng.nextFloat() * 6f
                TrafficVehicleType.COACH_BUS -> 21f + rng.nextFloat() * 5f
                TrafficVehicleType.TRAILER_TRUCK -> 17f + rng.nextFloat() * 4f
            }
            val signedDesired = if (oncoming) -baseSpeed else baseSpeed
            val sOffset = 55f + i * 64f
            traffic.add(
                TrafficVehicle(
                    s = sOffset,
                    laneOffset = if (oncoming) -3.4f else 3.4f,
                    targetLaneOffset = if (oncoming) -3.4f else 3.4f,
                    speedMs = signedDesired,
                    desiredSpeedMs = signedDesired,
                    isOncoming = oncoming,
                    type = vType,
                    colorIndex = i % 5
                )
            )
        }

        return MexicoRoadWorld(
            route = route,
            coarseNodes = nodes.toTypedArray(),
            coarseStep = coarseStep,
            propDensity = propDensity,
            traffic = traffic
        )
    }
}
