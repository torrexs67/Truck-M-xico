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
    OAK_TREE,
    BUSH_SHRUB,
    AGAVE_MAGUEY,
    GRASS_CLUMP,
    ROCK_MESA,
    MOUNTAIN_PEAK,
    HIGHWAY_SIGN,
    TOLL_BOOTH,
    MEXICAN_HOUSE,
    RANCH_BARN,
    RANCH_CORRAL,
    PUEBLO_CHURCH,
    CITY_BUILDING,
    CITY_STOREFRONT,
    STREET_LAMP,
    GAS_STATION,
    COMPANY_WAREHOUSE,
    PATROL_CAR,
    AMBULANCE,
    TOW_TRUCK,
    TRAFFIC_CONE,
    WARNING_TRIANGLE,
    ROAD_POTHOLE,
    ROAD_SAND_SPILL,
    ROAD_PATCH,
    ROAD_OIL_STREAK
}

enum class RoadImperfectionKind {
    POTHOLE,
    SAND_SPILL,
    ASPHALT_PATCH,
    OIL_STREAK
}

data class RoadImperfection(
    val s: Float,
    val laneOffset: Float,
    val kind: RoadImperfectionKind,
    val radius: Float,
    val x: Float,
    val y: Float,
    val z: Float,
    val yawRad: Float
)

data class AccidentScene(
    val s: Float,
    val sideLat: Float, // +right shoulder or -left shoulder
    val hasPatrol: Boolean,
    val hasAmbulance: Boolean,
    val hasTowTruck: Boolean,
    val crashedCarColorIdx: Int,
    val severity: Int
)

data class PoliceCheckpoint(
    val s: Float,
    val speedLimitKmh: Int,
    val sideLat: Float = 7.4f
)

data class TollPlaza(
    val s: Float,
    val name: String,
    val feeMxn: Int = 245
)

data class RoadSignData(
    val s: Float,
    val x: Float,
    val y: Float,
    val z: Float,
    val yawRad: Float,
    val topText: String,
    val bottomText: String,
    val signType: Int // 0 = green highway dest, 1 = speed limit, 2 = warning/curve/accident, 3 = gas station blue
)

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
    var wheelSpinRad: Float = 0f,
    var gasStopState: Int = 0, // 0=highway, 1=entering, 2=fueling, 3=merging out
    var gasStopStationS: Float = -1f,
    var gasStopTimer: Float = 0f,
    var gasStopCooldown: Float = 0f,
    var gasLaneOffset: Float = 14.8f,
    var suspensionY: Float = 0f,
    var suspensionVelY: Float = 0f,
    var trailerYawOffsetRad: Float = 0f,
    var trailerRollOffsetRad: Float = 0f,
    var trailerHeadingRad: Float = 0f,
    var trailerInitialized: Boolean = false,
    var trailerRollVelRad: Float = 0f,
    var trailerPitchRad: Float = 0f,
    var trailerBounceY: Float = 0f,
    var trailerBounceVelY: Float = 0f,
    var slowedByEmergency: Boolean = false,
    var yardState: Int = 0, // 0=highway, 1=entering gate, 2=pull-up turn, 3=stop/shift R, 4=reverse dock, 5=loading, 6=pulling out, 7=merging onto road
    var yardIsOrigin: Boolean = true,
    var yardTimer: Float = 0f,
    var yardCooldown: Float = 0f,
    var yardX: Float = 0f,
    var yardY: Float = 0f,
    var yardZ: Float = 0f,
    var isReversing: Boolean = false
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

    companion object {
        const val ORIGIN_BAY_S = 440f
        const val DEST_BAY_OFFSET = 440f
        fun originBayS(totalLen: Float): Float = ORIGIN_BAY_S.coerceAtMost(totalLen * 0.22f)
        fun destBayS(totalLen: Float): Float = (totalLen - DEST_BAY_OFFSET).coerceAtLeast(totalLen * 0.78f)
    }

    val originBaySVal: Float get() = originBayS(totalLength)
    val destBaySVal: Float get() = destBayS(totalLength)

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
        val minClearS = originBaySVal + 360f
        val maxClearS = destBaySVal - 360f
        if (maxClearS <= minClearS) {
            emptyList()
        } else if (route.realGasStations.isNotEmpty()) {
            val scale = totalLength / route.realWorldKm.coerceAtLeast(1).toFloat() / 1000f
            buildList {
                for (st in route.realGasStations) {
                    val sMeters = st.kmFromStart * 1000f * scale
                    if (sMeters in minClearS..maxClearS) {
                        add(sMeters)
                    }
                }
            }.distinctBy { (it / 260f).toInt() }.sorted()
        } else {
            buildList {
                var s = maxOf(minClearS, 1400f)
                while (s <= maxClearS) {
                    add(s)
                    s += 11000f
                }
                if (isEmpty() && maxClearS - minClearS > 240f) {
                    add((minClearS + maxClearS) * 0.5f)
                }
            }
        }
    }

    val settlementDistances: List<Triple<Float, String, com.example.data.SettlementType>> by lazy {
        val oS = originBaySVal
        val dS = destBaySVal
        if (route.settlements.isNotEmpty()) {
            val scale = totalLength / route.realWorldKm.coerceAtLeast(1).toFloat() / 1000f
            buildList {
                add(Triple(oS, route.originCity, com.example.data.SettlementType.CIUDAD))
                for (st in route.settlements) {
                    val ms = (st.kmFromStart * 1000f * scale).coerceIn(180f, totalLength - 180f)
                    if (kotlin.math.abs(ms - oS) > 220f && kotlin.math.abs(ms - dS) > 220f) {
                        add(Triple(ms, st.name, st.type))
                    }
                }
                add(Triple(dS, route.destinationCity, com.example.data.SettlementType.CIUDAD))
            }.sortedBy { it.first }
        } else {
            buildList {
                add(Triple(oS, route.originCity, com.example.data.SettlementType.CIUDAD))
                var s = oS + 5200f
                var idx = 0
                while (s < dS - 1200f) {
                    val t = when (idx % 3) {
                        0 -> com.example.data.SettlementType.RANCHO
                        1 -> com.example.data.SettlementType.PUEBLO
                        else -> com.example.data.SettlementType.CIUDAD
                    }
                    add(Triple(s, if (t == com.example.data.SettlementType.RANCHO) "Rancho Federal" else "Pueblo", t))
                    s += 6200f
                    idx++
                }
                add(Triple(dS, route.destinationCity, com.example.data.SettlementType.CIUDAD))
            }
        }
    }

    fun isInsideGasStationPad(s: Float, lat: Float): Boolean {
        if (lat < 8.0f || lat > 58.0f) return false
        for (i in gasStationDistances.indices) {
            if (kotlin.math.abs(gasStationDistances[i] - s) <= 62f) return true
        }
        return false
    }

    fun isInsideCompanyYardPad(s: Float, lat: Float): Boolean {
        if (lat < 8.0f || lat > 92.0f) return false
        return kotlin.math.abs(s - originBaySVal) <= 68f || kotlin.math.abs(s - destBaySVal) <= 68f
    }

    fun nearestGasStationName(s: Float): String? {
        if (route.realGasStations.isEmpty()) return null
        var bestIdx = -1
        var bestDist = 140f
        for (i in gasStationDistances.indices) {
            val d = kotlin.math.abs(gasStationDistances[i] - s)
            if (d < bestDist) {
                bestDist = d
                bestIdx = i
            }
        }
        return if (bestIdx >= 0 && bestIdx < route.realGasStations.size) route.realGasStations[bestIdx].name else null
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

    val tollPlazas: List<TollPlaza> by lazy {
        if (route.realTollBooths.isNotEmpty()) {
            val scale = totalLength / route.realWorldKm.coerceAtLeast(1).toFloat() / 1000f
            route.realTollBooths.map { tb ->
                TollPlaza(
                    s = (tb.kmFromStart * 1000f * scale).coerceIn(480f, totalLength - 520f),
                    name = tb.name,
                    feeMxn = tb.feeMxn
                )
            }.sortedBy { it.s }
        } else if (route.tollBoothCount <= 0) {
            emptyList()
        } else {
            val interval = totalLength / (route.tollBoothCount + 1)
            (1..route.tollBoothCount).map { idx ->
                TollPlaza(
                    s = (idx * interval).coerceIn(480f, totalLength - 520f),
                    name = "Caseta ${route.highwayCode} #$idx",
                    feeMxn = 195 + (idx % 3) * 35
                )
            }
        }
    }

    val tollBoothDistances: List<Float> by lazy {
        tollPlazas.map { it.s }
    }

    val roadImperfections: List<RoadImperfection> by lazy {
        val list = ArrayList<RoadImperfection>()
        val rng = Random(route.id.hashCode() xor 0x3A17B5)
        var s = 680f
        var idx = 0
        while (s < totalLength - 380f) {
            if (!isInsideGasStationPad(s, 14f) && !isInsideCompanyYardPad(s, 22f) &&
                tollBoothDistances.none { kotlin.math.abs(it - s) < 120f }
            ) {
                val lane = if (idx % 2 == 0) 2.2f + rng.nextFloat() * 2.4f else -(2.2f + rng.nextFloat() * 2.4f)
                val roll = rng.nextFloat()
                val kind = when {
                    roll < 0.24f -> RoadImperfectionKind.POTHOLE
                    roll < 0.56f -> RoadImperfectionKind.SAND_SPILL
                    roll < 0.84f -> RoadImperfectionKind.ASPHALT_PATCH
                    else -> RoadImperfectionKind.OIL_STREAK
                }
                val sample = sampleAtDistance(s)
                val rx = -cos(sample.headingRad)
                val rz = sin(sample.headingRad)
                list.add(
                    RoadImperfection(
                        s = s,
                        laneOffset = lane,
                        kind = kind,
                        radius = when (kind) {
                            RoadImperfectionKind.POTHOLE -> 1.05f + rng.nextFloat() * 0.35f
                            RoadImperfectionKind.SAND_SPILL -> 2.0f + rng.nextFloat() * 0.8f
                            RoadImperfectionKind.ASPHALT_PATCH -> 1.8f + rng.nextFloat() * 0.7f
                            RoadImperfectionKind.OIL_STREAK -> 1.5f + rng.nextFloat() * 0.5f
                        },
                        x = sample.x + rx * lane,
                        y = sample.y + 0.032f,
                        z = sample.z + rz * lane,
                        yawRad = sample.headingRad + (rng.nextFloat() - 0.5f) * 0.35f
                    )
                )
            }
            // Much rarer, realistic Mexican highway spacing (every ~460m..920m)
            s += 460f + rng.nextFloat() * 460f
            idx++
        }
        list
    }

    val accidentScenes: List<AccidentScene> by lazy {
        val list = ArrayList<AccidentScene>()
        val rng = Random(route.id.hashCode() xor 0x6F0D1E)
        var s = 2850f.coerceAtMost(totalLength * 0.48f)
        var idx = 0
        while (s < totalLength - 820f) {
            if (!isNearGasStation(s) && tollBoothDistances.none { kotlin.math.abs(it - s) < 350f }) {
                val side = if (idx % 2 == 0) 6.6f else -6.6f
                list.add(
                    AccidentScene(
                        s = s,
                        sideLat = side,
                        hasPatrol = true,
                        hasAmbulance = idx % 2 == 0,
                        hasTowTruck = true,
                        crashedCarColorIdx = idx % 5,
                        severity = if (idx % 2 == 0) 2 else 1
                    )
                )
            }
            // Much rarer realistic highway accident occurrence (every ~7.8 - 13.5 km)
            s += 7800f + rng.nextFloat() * 5700f
            idx++
        }
        list
    }

    val policeCheckpoints: List<PoliceCheckpoint> by lazy {
        val list = ArrayList<PoliceCheckpoint>()
        var s = 1480f.coerceAtMost(totalLength * 0.28f)
        var idx = 0
        while (s < totalLength - 580f) {
            val tooCloseToAccident = accidentScenes.any { kotlin.math.abs(it.s - s) < 420f }
            val tooCloseToToll = tollBoothDistances.any { kotlin.math.abs(it - s) < 320f }
            if (!tooCloseToAccident && !tooCloseToToll && !isNearGasStation(s)) {
                list.add(
                    PoliceCheckpoint(
                        s = s,
                        speedLimitKmh = if (idx % 2 == 0) 80 else 90,
                        sideLat = if (idx % 3 == 0) -7.4f else 7.4f
                    )
                )
            }
            s += 4200f
            idx++
        }
        list
    }

    val roadSigns: List<RoadSignData> by lazy {
        val list = ArrayList<RoadSignData>()
        val scaleKm = route.realWorldKm.coerceAtLeast(1).toFloat() / totalLength.coerceAtLeast(1f)
        // Speed limit signs every ~650m
        var s = 140f
        var idx = 0
        while (s < totalLength - 180f) {
            val sample = sampleAtDistance(s)
            val rx = -cos(sample.headingRad)
            val rz = sin(sample.headingRad)
            val remKm = ((totalLength - s) * scaleKm).toInt().coerceAtLeast(1)
            val nextSettlement = settlementDistances.firstOrNull { it.first > s + 120f }
            when {
                idx % 4 == 0 && nextSettlement != null -> {
                    val distKm = ((nextSettlement.first - s) * scaleKm).toInt().coerceAtLeast(1)
                    list.add(
                        RoadSignData(
                            s = s,
                            x = sample.x + rx * 9.8f,
                            y = sample.y,
                            z = sample.z + rz * 9.8f,
                            yawRad = sample.headingRad,
                            topText = nextSettlement.second.take(15).uppercase(),
                            bottomText = "$distKm KM",
                            signType = 0
                        )
                    )
                }
                idx % 4 == 1 -> {
                    val speedLim = if (kotlin.math.abs(sample.aheadCurveStrength) > 0.0018f) "60" else "80"
                    list.add(
                        RoadSignData(
                            s = s,
                            x = sample.x + rx * 9.4f,
                            y = sample.y,
                            z = sample.z + rz * 9.4f,
                            yawRad = sample.headingRad,
                            topText = speedLim,
                            bottomText = "KM/H",
                            signType = 1
                        )
                    )
                }
                idx % 4 == 2 -> {
                    list.add(
                        RoadSignData(
                            s = s,
                            x = sample.x + rx * 9.8f,
                            y = sample.y,
                            z = sample.z + rz * 9.8f,
                            yawRad = sample.headingRad,
                            topText = route.destinationCity.take(15).uppercase(),
                            bottomText = "$remKm KM",
                            signType = 0
                        )
                    )
                }
                else -> {
                    val isCurve = kotlin.math.abs(sample.aheadCurveStrength) > 0.0012f
                    list.add(
                        RoadSignData(
                            s = s,
                            x = sample.x + rx * 9.4f,
                            y = sample.y,
                            z = sample.z + rz * 9.4f,
                            yawRad = sample.headingRad,
                            topText = if (isCurve) "CURVA" else "BACHES",
                            bottomText = if (isCurve) "PRECAUCION" else "MODERE VEL",
                            signType = 2
                        )
                    )
                }
            }
            s += 240f
            idx++
        }
        // Gas station blue advance signs 180m before each real station
        for (gs in gasStationDistances) {
            val signS = (gs - 170f).coerceAtLeast(80f)
            val sample = sampleAtDistance(signS)
            val rx = -cos(sample.headingRad)
            val rz = sin(sample.headingRad)
            list.add(
                RoadSignData(
                    s = signS,
                    x = sample.x + rx * 9.6f,
                    y = sample.y,
                    z = sample.z + rz * 9.6f,
                    yawRad = sample.headingRad,
                    topText = "DIESEL 24H",
                    bottomText = "170 M",
                    signType = 3
                )
            )
        }
        list.sortedBy { it.s }
    }

    fun imperfectionsInRange(startS: Float, endS: Float): List<RoadImperfection> =
        roadImperfections.filter { it.s in startS..endS }

    fun accidentsInRange(startS: Float, endS: Float): List<AccidentScene> =
        accidentScenes.filter { it.s in startS..endS }

    fun checkpointsInRange(startS: Float, endS: Float): List<PoliceCheckpoint> =
        policeCheckpoints.filter { it.s in startS..endS }

    fun roadSignsInRange(startS: Float, endS: Float): List<RoadSignData> =
        roadSigns.filter { it.s in startS..endS }

    fun isNearGasStation(s: Float): Boolean {
        return gasStationAnchorNear(s, maxDistMeters = 95f) != null
    }

    /**
     * Returns world (x, y, z) of the nearest 1:1 diesel pump dispenser within maxDistMeters along the highway.
     * Matches the exact right-side station generation coordinates in [generateWindowProps] (lat=25.0m on +right side).
     */
    fun gasStationAnchorNear(s: Float, maxDistMeters: Float = 95f): Triple<Float, Float, Float>? {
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
        val rx = -cos(sample.headingRad)
        val rz = sin(sample.headingRad)
        // Station sits at lat=31.0m on +right side; heavy diesel pump island 2 sits at local X=-2.2m -> net 33.2m right
        val pumpX = sample.x + rx * 33.2f
        val pumpZ = sample.z + rz * 33.2f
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
    fun findNearestOnSpline(worldX: Float, worldZ: Float, hintS: Float = -1f): Pair<RoadSample, Float> {
        val lastSeg = coarseNodes.size - 2
        val centerIdx = if (hintS >= 0f) {
            (hintS / coarseStep).toInt().coerceIn(0, lastSeg)
        } else {
            lastHintIdx.coerceIn(0, lastSeg)
        }
        val searchStart = (centerIdx - 4).coerceAtLeast(0)
        val searchEnd = (centerIdx + 5).coerceAtMost(lastSeg)
        var bestIdx = centerIdx
        var bestT = 0f
        var bestDistSq = Float.MAX_VALUE

        for (i in searchStart..searchEnd) {
            val a = coarseNodes[i]
            val b = coarseNodes[i + 1]
            val abX = b.x - a.x
            val abZ = b.z - a.z
            val abLenSq = (abX * abX + abZ * abZ).coerceAtLeast(1e-4f)
            val t = (((worldX - a.x) * abX + (worldZ - a.z) * abZ) / abLenSq).coerceIn(0f, 1f)
            val px = a.x + abX * t
            val pz = a.z + abZ * t
            val dx = worldX - px
            val dz = worldZ - pz
            val d2 = dx * dx + dz * dz
            if (d2 < bestDistSq) {
                bestDistSq = d2
                bestIdx = i
                bestT = t
            }
        }

        if (bestDistSq > 450f * 450f) {
            for (i in 0..lastSeg) {
                val a = coarseNodes[i]
                val b = coarseNodes[i + 1]
                val abX = b.x - a.x
                val abZ = b.z - a.z
                val abLenSq = (abX * abX + abZ * abZ).coerceAtLeast(1e-4f)
                val t = (((worldX - a.x) * abX + (worldZ - a.z) * abZ) / abLenSq).coerceIn(0f, 1f)
                val px = a.x + abX * t
                val pz = a.z + abZ * t
                val dx = worldX - px
                val dz = worldZ - pz
                val d2 = dx * dx + dz * dz
                if (d2 < bestDistSq) {
                    bestDistSq = d2
                    bestIdx = i
                    bestT = t
                }
            }
        }

        if (hintS < 0f) {
            lastHintIdx = bestIdx
        }
        val a = coarseNodes[bestIdx]
        val b = coarseNodes[bestIdx + 1]
        val sExact = (a.s + (b.s - a.s) * bestT).coerceIn(0f, totalLength - 0.1f)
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
            1 -> 44f
            2 -> 28f
            else -> 20f
        }
        val firstGrid = ((startS / step).toInt() * step).coerceAtLeast(step)
        val tollInterval = if (route.tollBoothCount > 0) totalLength / (route.tollBoothCount + 1) else totalLength * 2f

        // Larger 1:1 full-scale Mexican company freight hubs with continuous highway continuing 440m past both gates!
        val originBayS = originBaySVal
        if (originBayS in (startS - 95f)..(endS + 95f)) {
            val os = sampleAtDistance(originBayS)
            val orx = -cos(os.headingRad)
            val orz = sin(os.headingRad)
            props.add(
                SceneryProp(
                    os.x + orx * 48.0f,
                    os.y - 0.04f,
                    os.z + orz * 48.0f,
                    os.headingRad,
                    1.0f,
                    PropKind.COMPANY_WAREHOUSE
                )
            )
        }
        val destBayS = destBaySVal
        if (destBayS in (startS - 95f)..(endS + 95f)) {
            val ds = sampleAtDistance(destBayS)
            val drx = -cos(ds.headingRad)
            val drz = sin(ds.headingRad)
            props.add(
                SceneryProp(
                    ds.x + drx * 48.0f,
                    ds.y - 0.04f,
                    ds.z + drz * 48.0f,
                    ds.headingRad,
                    1.0f,
                    PropKind.COMPANY_WAREHOUSE
                )
            )
        }

        // Larger 1:1 Pull-through diesel truck-stop gas stations on RIGHT side (lat=31.0m) at real-world km positions
        for (i in gasStationDistances.indices) {
            val gs = gasStationDistances[i]
            if (gs in (startS - 78f)..(endS + 78f)) {
                val gsSample = sampleAtDistance(gs)
                val grx = -cos(gsSample.headingRad)
                val grz = sin(gsSample.headingRad)
                props.add(
                    SceneryProp(
                        gsSample.x + grx * 31.0f,
                        gsSample.y - 0.04f,
                        gsSample.z + grz * 31.0f,
                        gsSample.headingRad,
                        1.0f,
                        PropKind.GAS_STATION
                    )
                )
            }
        }

        // CAPUFE Toll Plazas at exact real-world km marks
        for (tp in tollPlazas) {
            if (tp.s in (startS - 35f)..(endS + 35f)) {
                val ts = sampleAtDistance(tp.s)
                props.add(SceneryProp(ts.x, ts.y, ts.z, ts.headingRad, 1.0f, PropKind.TOLL_BOOTH))
            }
        }

        var s = firstGrid
        while (s < endS && s < totalLength - 32f) {
            val sample = sampleAtDistance(s)
            val gridIdx = (s / step).toInt()
            val rng = Random((s.toInt() * 73856093) xor route.id.hashCode())
            val lx = cos(sample.headingRad)
            val lz = -sin(sample.headingRad)

            if (tollBoothDistances.any { kotlin.math.abs(it - s) < 42f }) {
                s += step
                continue
            }

            // Green SCT highway signs periodically
            if (gridIdx % 8 == 0) {
                props.add(
                    SceneryProp(
                        sample.x - lx * 10.6f,
                        sample.y,
                        sample.z - lz * 10.6f,
                        sample.headingRad,
                        1.0f,
                        PropKind.HIGHWAY_SIGN
                    )
                )
            }

            val nearAnyGasRight = gasStationDistances.any { kotlin.math.abs(it - s) < 74f }
            val nearCompanyRight = kotlin.math.abs(s - originBayS) < 82f || kotlin.math.abs(s - destBayS) < 82f
            val blockRight = nearAnyGasRight || nearCompanyRight

            // Check real-world settlement zone (Rancho / Pueblo / Ciudad)
            var activeSettlement: com.example.data.SettlementType? = null
            for (i in settlementDistances.indices) {
                val (stS, _, stType) = settlementDistances[i]
                val halfSpan = when (stType) {
                    com.example.data.SettlementType.RANCHO -> 180f
                    com.example.data.SettlementType.PUEBLO -> 340f
                    com.example.data.SettlementType.CIUDAD -> 560f
                }
                if (kotlin.math.abs(s - stS) <= halfSpan) {
                    activeSettlement = stType
                    break
                }
            }

            when (activeSettlement) {
                com.example.data.SettlementType.CIUDAD -> {
                    // Dense real-style Mexican city blocks: multi-story buildings, storefronts, houses, street lamps
                    for (side in listOf(-1f, 1f)) {
                        if (side < 0f && blockRight) continue
                        val lampLat = 10.8f
                        props.add(
                            SceneryProp(
                                sample.x + lx * lampLat * side,
                                sample.y,
                                sample.z + lz * lampLat * side,
                                sample.headingRad + (if (side > 0) 0f else PI.toFloat()),
                                1.0f,
                                PropKind.STREET_LAMP
                            )
                        )
                        val bLat = 20f + rng.nextFloat() * 14f
                        val bx = sample.x + lx * bLat * side
                        val bz = sample.z + lz * bLat * side
                        if (!isInsideWater(bx, bz)) {
                            val bRoll = rng.nextFloat()
                            val bKind = when {
                                bRoll < 0.44f -> PropKind.CITY_BUILDING
                                bRoll < 0.78f -> PropKind.CITY_STOREFRONT
                                else -> PropKind.MEXICAN_HOUSE
                            }
                            props.add(
                                SceneryProp(
                                    bx,
                                    sample.y - 0.08f,
                                    bz,
                                    sample.headingRad + (if (side > 0) 1.57f else -1.57f),
                                    0.95f + rng.nextFloat() * 0.35f,
                                    bKind
                                )
                            )
                        }
                        // Second row of city skyline buildings for real urban depth
                        val b2Lat = 44f + rng.nextFloat() * 24f
                        val b2x = sample.x + lx * b2Lat * side
                        val b2z = sample.z + lz * b2Lat * side
                        if (!isInsideWater(b2x, b2z) && gridIdx % 2 == 0) {
                            props.add(
                                SceneryProp(
                                    b2x,
                                    sample.y - 0.1f,
                                    b2z,
                                    sample.headingRad + (if (side > 0) 1.57f else -1.57f),
                                    1.05f + rng.nextFloat() * 0.45f,
                                    PropKind.CITY_BUILDING
                                )
                            )
                        }
                    }
                }
                com.example.data.SettlementType.PUEBLO -> {
                    val side = if (gridIdx % 2 == 0) 1f else -1f
                    if (!(side < 0f && blockRight)) {
                        if (gridIdx % 5 == 0) {
                            props.add(
                                SceneryProp(
                                    sample.x + lx * 32f * side,
                                    sample.y - 0.1f,
                                    sample.z + lz * 32f * side,
                                    sample.headingRad + (if (side > 0) 0f else PI.toFloat()),
                                    1.0f,
                                    PropKind.PUEBLO_CHURCH
                                )
                            )
                        } else {
                            val hLat = 19f + rng.nextFloat() * 14f
                            val hx = sample.x + lx * hLat * side
                            val hz = sample.z + lz * hLat * side
                            if (!isInsideWater(hx, hz)) {
                                val pKind = if (rng.nextFloat() < 0.32f) PropKind.CITY_STOREFRONT else PropKind.MEXICAN_HOUSE
                                props.add(
                                    SceneryProp(
                                        hx,
                                        sample.y - 0.1f,
                                        hz,
                                        sample.headingRad + (if (side > 0) 1.57f else -1.57f),
                                        0.92f + rng.nextFloat() * 0.25f,
                                        pKind
                                    )
                                )
                            }
                        }
                    }
                    val opp = -side
                    if (!(opp < 0f && blockRight)) {
                        val hLat2 = 20f + rng.nextFloat() * 16f
                        val hx2 = sample.x + lx * hLat2 * opp
                        val hz2 = sample.z + lz * hLat2 * opp
                        if (!isInsideWater(hx2, hz2)) {
                            props.add(
                                SceneryProp(
                                    hx2,
                                    sample.y - 0.1f,
                                    hz2,
                                    sample.headingRad + (if (opp > 0) 1.57f else -1.57f),
                                    0.88f + rng.nextFloat() * 0.28f,
                                    PropKind.MEXICAN_HOUSE
                                )
                            )
                        }
                    }
                    if (gridIdx % 2 == 0) {
                        val lSide = if (blockRight) 1f else side
                        props.add(
                            SceneryProp(
                                sample.x + lx * 10.8f * lSide,
                                sample.y,
                                sample.z + lz * 10.8f * lSide,
                                sample.headingRad,
                                1.0f,
                                PropKind.STREET_LAMP
                            )
                        )
                    }
                }
                com.example.data.SettlementType.RANCHO -> {
                    val side = if (gridIdx % 2 == 0) 1f else -1f
                    if (!(side < 0f && blockRight)) {
                        val lat = 22f + rng.nextFloat() * 20f
                        val rxp = sample.x + lx * lat * side
                        val rzp = sample.z + lz * lat * side
                        if (!isInsideWater(rxp, rzp)) {
                            val rRoll = rng.nextFloat()
                            val rKind = when {
                                rRoll < 0.40f -> PropKind.RANCH_BARN
                                rRoll < 0.72f -> PropKind.RANCH_CORRAL
                                else -> PropKind.MEXICAN_HOUSE
                            }
                            props.add(
                                SceneryProp(
                                    rxp,
                                    sample.y - 0.12f,
                                    rzp,
                                    sample.headingRad + (rng.nextFloat() - 0.5f) * 0.5f,
                                    0.95f + rng.nextFloat() * 0.25f,
                                    rKind
                                )
                            )
                        }
                    }
                }
                null -> {
                    if (gridIdx % 6 == 0 && !blockRight) {
                        val side = if (rng.nextBoolean()) 1f else -1f
                        val lat = 24f + rng.nextFloat() * 26f
                        val ruralKind = when {
                            rng.nextFloat() < 0.45f -> PropKind.RANCH_BARN
                            rng.nextFloat() < 0.78f -> PropKind.RANCH_CORRAL
                            else -> PropKind.MEXICAN_HOUSE
                        }
                        props.add(
                            SceneryProp(
                                sample.x + lx * lat * side,
                                sample.y - 0.16f,
                                sample.z + lz * lat * side,
                                sample.headingRad + (rng.nextFloat() - 0.5f) * 0.6f,
                                0.9f + rng.nextFloat() * 0.25f,
                                ruralKind
                            )
                        )
                    }
                }
            }

            // Lush, varied roadside vegetation (3 rich layers per side: dense verge flora + mid canopy + deep forest horizon)
            for (side in listOf(-1f, 1f)) {
                if (side < 0f && blockRight) continue
                val inUrban = activeSettlement == com.example.data.SettlementType.CIUDAD
                // Inner roadside verge layer (bushes, grass clumps, agaves, nopales) — 2 staggered clusters
                val innerLat = if (inUrban) 11.8f + rng.nextFloat() * 2.5f else 11.0f + rng.nextFloat() * 5.8f
                val ix = sample.x + lx * innerLat * side
                val iz = sample.z + lz * innerLat * side
                if (!isInsideWater(ix, iz)) {
                    val vKind = pickRoadsideFlora(route.biome, rng)
                    props.add(SceneryProp(ix, sample.y - 0.08f, iz, rng.nextFloat() * 6.28f, 0.90f + rng.nextFloat() * 0.60f, vKind))
                }
                if (!inUrban) {
                    val innerLat2 = 14.5f + rng.nextFloat() * 7.0f
                    val ix2 = sample.x + lx * innerLat2 * side
                    val iz2 = sample.z + lz * innerLat2 * side
                    if (!isInsideWater(ix2, iz2)) {
                        val vKind2 = pickRoadsideFlora(route.biome, rng)
                        props.add(SceneryProp(ix2, sample.y - 0.08f, iz2, rng.nextFloat() * 6.28f, 0.85f + rng.nextFloat() * 0.55f, vKind2))
                    }
                }
                // Mid-distance canopy tree / cactus layer
                val treeLat = if (inUrban) 32f + rng.nextFloat() * 22f else 17f + rng.nextFloat() * 34f
                val tx = sample.x + lx * treeLat * side
                val tz = sample.z + lz * treeLat * side
                if (!isInsideWater(tx, tz)) {
                    val kind = pickPropForBiome(route.biome, rng)
                    val scale = 0.92f + rng.nextFloat() * 0.78f
                    props.add(SceneryProp(tx, sample.y - 0.1f, tz, rng.nextFloat() * 6.28f, scale, kind))
                }
                // Extra dense deep treeline for lush open-world horizon
                if (!inUrban) {
                    val deepLat = 44f + rng.nextFloat() * 38f
                    val dx = sample.x + lx * deepLat * side
                    val dz = sample.z + lz * deepLat * side
                    if (!isInsideWater(dx, dz)) {
                        val kind = pickPropForBiome(route.biome, rng)
                        props.add(SceneryProp(dx, sample.y - 0.18f, dz, rng.nextFloat() * 6.28f, 1.05f + rng.nextFloat() * 0.85f, kind))
                    }
                }
            }

            // Distant Sierra mountains
            if (gridIdx % 3 == 0) {
                val side = if (rng.nextBoolean()) 1f else -1f
                val lat = 92f + rng.nextFloat() * 94f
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

    private fun pickRoadsideFlora(biome: MexicoBiome, rng: Random): PropKind {
        val r = rng.nextFloat()
        return when (biome) {
            MexicoBiome.DESIERTO_SONORA -> when {
                r < 0.35f -> PropKind.CACTUS_NOPAL
                r < 0.65f -> PropKind.AGAVE_MAGUEY
                r < 0.85f -> PropKind.BUSH_SHRUB
                else -> PropKind.GRASS_CLUMP
            }
            MexicoBiome.SIERRA_MADRE -> when {
                r < 0.45f -> PropKind.BUSH_SHRUB
                r < 0.82f -> PropKind.GRASS_CLUMP
                else -> PropKind.OAK_TREE
            }
            MexicoBiome.SELVA_NIEBLA -> when {
                r < 0.50f -> PropKind.BUSH_SHRUB
                r < 0.80f -> PropKind.GRASS_CLUMP
                else -> PropKind.PALM_TREE
            }
            MexicoBiome.ALTIPLANO -> when {
                r < 0.28f -> PropKind.AGAVE_MAGUEY
                r < 0.56f -> PropKind.BUSH_SHRUB
                r < 0.82f -> PropKind.GRASS_CLUMP
                else -> PropKind.CACTUS_NOPAL
            }
            MexicoBiome.CANON_NORTE -> when {
                r < 0.32f -> PropKind.AGAVE_MAGUEY
                r < 0.62f -> PropKind.BUSH_SHRUB
                r < 0.84f -> PropKind.GRASS_CLUMP
                else -> PropKind.CACTUS_NOPAL
            }
        }
    }

    private fun pickPropForBiome(biome: MexicoBiome, rng: Random): PropKind {
        val r = rng.nextFloat()
        return when (biome) {
            MexicoBiome.DESIERTO_SONORA -> when {
                r < 0.34f -> PropKind.CACTUS_SAGUARO
                r < 0.58f -> PropKind.CACTUS_NOPAL
                r < 0.78f -> PropKind.AGAVE_MAGUEY
                r < 0.90f -> PropKind.BUSH_SHRUB
                else -> PropKind.ROCK_MESA
            }
            MexicoBiome.SIERRA_MADRE -> when {
                r < 0.52f -> PropKind.PINE_TREE
                r < 0.82f -> PropKind.OAK_TREE
                r < 0.92f -> PropKind.BUSH_SHRUB
                else -> PropKind.ROCK_MESA
            }
            MexicoBiome.SELVA_NIEBLA -> when {
                r < 0.40f -> PropKind.PALM_TREE
                r < 0.72f -> PropKind.OAK_TREE
                r < 0.90f -> PropKind.PINE_TREE
                else -> PropKind.BUSH_SHRUB
            }
            MexicoBiome.ALTIPLANO -> when {
                r < 0.30f -> PropKind.OAK_TREE
                r < 0.48f -> PropKind.PINE_TREE
                r < 0.66f -> PropKind.AGAVE_MAGUEY
                r < 0.82f -> PropKind.CACTUS_NOPAL
                r < 0.92f -> PropKind.BUSH_SHRUB
                else -> PropKind.ROCK_MESA
            }
            MexicoBiome.CANON_NORTE -> when {
                r < 0.28f -> PropKind.ROCK_MESA
                r < 0.52f -> PropKind.CACTUS_SAGUARO
                r < 0.74f -> PropKind.OAK_TREE
                r < 0.88f -> PropKind.AGAVE_MAGUEY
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
            val (curv, slope) = when (route.id) {
                "mx_40d" -> {
                    // Espinazo del Diablo (Mazatlán - Durango): dramatic winding canyon curves & sustained climbs/descents
                    val c = 0.0046f * sin(km * 1.18f) + 0.0028f * cos(km * 0.60f) + 0.0014f * sin(km * 2.2f)
                    val g = 0.076f * sin(km * 0.72f) - 0.030f * cos(km * 1.38f)
                    c to g
                }
                "mx_15d_gdl_tepic" -> {
                    // Plan de Barrancas (Guadalajara - Tepic): deep sweeping ravine descents & climbs around canyon bends
                    val c = 0.0042f * sin(km * 0.94f) + 0.0026f * cos(km * 0.45f) + 0.0010f * sin(km * 1.75f)
                    val g = -0.064f * sin(km * 0.50f) + 0.038f * cos(km * 0.98f)
                    c to g
                }
                "mx_150d" -> {
                    // Cumbres de Maltrata (Puebla - Orizaba - Veracruz): long switchback descent to Gulf coast
                    val c = 0.0038f * sin(km * 0.90f) + 0.0024f * cos(km * 0.46f) + 0.0012f * sin(km * 1.85f)
                    val g = -0.060f * (0.45f + 0.55f * sin(km * 0.36f)) + 0.028f * cos(km * 0.95f)
                    c to g
                }
                "mx_cdmx_puebla" -> {
                    // Autopista 150D México - Puebla (Río Frío / Llano Grande): steep Sierra Nevada climb then fast descent
                    val c = 0.0034f * sin(km * 0.84f) + 0.0022f * cos(km * 0.42f) + 0.0011f * sin(km * 1.62f)
                    val g = 0.068f * sin(km * 0.44f) + 0.024f * cos(km * 1.12f)
                    c to g
                }
                "mx_110_salamanca", "mx_sal_110_piedad" -> {
                    // Real Bajío Carr. 110 (Salamanca - Abasolo - Pénjamo - La Piedad): river bends & rolling agricultural hills
                    val c = 0.0026f * sin(km * 0.68f) + 0.0015f * cos(km * 0.31f) + 0.0008f * sin(km * 1.48f)
                    val g = 0.038f * sin(km * 0.62f) + 0.018f * cos(km * 1.28f)
                    c to g
                }
                "mx_110_irapuato", "mx_sal_irapuato" -> {
                    // Carr. 45 / 110 Salamanca - Irapuato: gentle Bajío valley S-curves & overpass rises
                    val c = 0.0021f * sin(km * 0.58f) + 0.0012f * cos(km * 0.28f)
                    val g = 0.026f * sin(km * 0.64f) + 0.014f * cos(km * 1.40f)
                    c to g
                }
                "mx_45d_bajio", "mx_sal_leon" -> {
                    // Carr. 45D Corredor del Bajío (Salamanca - Silao - León): sweeping tollway arcs & Cerro del Cubilete rollers
                    val c = 0.0024f * sin(km * 0.54f) + 0.0014f * cos(km * 0.26f) + 0.0007f * cos(km * 1.18f)
                    val g = 0.044f * sin(km * 0.52f) + 0.020f * cos(km * 1.15f)
                    c to g
                }
                "mx_sal_qro" -> {
                    // Carr. 45D Salamanca - Celaya - Querétaro: wide high-speed arcs climbing gently toward Querétaro
                    val c = 0.0022f * sin(km * 0.48f) + 0.0013f * cos(km * 0.24f) + 0.0006f * sin(km * 1.05f)
                    val g = 0.036f * sin(km * 0.46f) + 0.016f * cos(km * 0.98f)
                    c to g
                }
                "mx_57d", "mx_qro_cdmx" -> {
                    // Carr. 57D Querétaro - Palmillas - Tepeji - CDMX: sweeping highway curves & long Tepeji/La Pila climbs
                    val c = 0.0024f * sin(km * 0.52f) + 0.0015f * cos(km * 0.25f) + 0.0008f * sin(km * 1.18f)
                    val g = 0.052f * sin(km * 0.48f) + 0.022f * cos(km * 1.02f)
                    c to g
                }
                "mx_57_matehuala" -> {
                    // Carr. 57 San Luis Potosí - Matehuala: long desert straights broken by sweeping mountain pass curves
                    val c = 0.0018f * sin(km * 0.44f) + 0.0011f * cos(km * 0.20f) + 0.0006f * sin(km * 0.96f)
                    val g = 0.040f * sin(km * 0.42f) - 0.018f * cos(km * 0.88f)
                    c to g
                }
                "mx_leon_gdl" -> {
                    // León - Lagos de Moreno - Tepatitlán - Guadalajara: Los Altos de Jalisco winding hills & ravines
                    val c = 0.0031f * sin(km * 0.72f) + 0.0018f * cos(km * 0.36f) + 0.0009f * sin(km * 1.54f)
                    val g = 0.050f * sin(km * 0.56f) - 0.022f * cos(km * 1.18f)
                    c to g
                }
                "mx_piedad_gdl" -> {
                    // La Piedad - La Barca - Guadalajara: rolling lakeside curves & river valley undulations
                    val c = 0.0029f * sin(km * 0.66f) + 0.0016f * cos(km * 0.33f) + 0.0008f * cos(km * 1.38f)
                    val g = 0.042f * sin(km * 0.54f) + 0.018f * cos(km * 1.12f)
                    c to g
                }
                "mx_15" -> {
                    // Carr. 15 Sonora (Nogales - Hermosillo): desert curves through Imuris canyon & wide Sonora swells
                    val c = 0.0017f * sin(km * 0.42f) + 0.0010f * cos(km * 0.19f) + 0.0008f * sin(km * 1.10f)
                    val g = 0.032f * sin(km * 0.46f) + 0.016f * cos(km * 0.94f)
                    c to g
                }
                "mx_85d", "mx_slp_mty" -> {
                    // Cañón de La Huasteca / Saltillo - Monterrey: dramatic canyon walls, sweeping curves & steady grades
                    val c = 0.0032f * sin(km * 0.74f) + 0.0018f * cos(km * 0.36f) + 0.0009f * sin(km * 1.60f)
                    val g = -0.052f * sin(km * 0.52f) + 0.028f * cos(km * 0.92f)
                    c to g
                }
                else -> when (route.biome) {
                    MexicoBiome.ALTIPLANO -> {
                        val c = 0.0014f * sin(km * 0.48f) + 0.0009f * cos(km * 0.21f)
                        val g = 0.038f * sin(km * 0.55f) + 0.014f * cos(km * 1.1f)
                        c to g
                    }
                    MexicoBiome.SIERRA_MADRE -> {
                        val c = 0.0036f * sin(km * 0.98f) + 0.0022f * cos(km * 0.52f)
                        val g = 0.068f * sin(km * 0.65f) - 0.026f * cos(km * 1.35f)
                        c to g
                    }
                    MexicoBiome.SELVA_NIEBLA -> {
                        val c = 0.0028f * sin(km * 0.80f) + 0.0018f * cos(km * 0.42f)
                        val g = -0.055f * (0.5f + 0.5f * sin(km * 0.35f)) + 0.022f * cos(km * 0.9f)
                        c to g
                    }
                    MexicoBiome.DESIERTO_SONORA -> {
                        val c = 0.0008f * sin(km * 0.26f)
                        val g = 0.022f * sin(km * 0.38f)
                        c to g
                    }
                    MexicoBiome.CANON_NORTE -> {
                        val c = 0.0020f * sin(km * 0.62f) + 0.0012f * cos(km * 0.31f)
                        val g = -0.034f * sin(km * 0.48f) + 0.018f * cos(km * 0.85f)
                        c to g
                    }
                }
            }

            // Smooth cubic edge flatten across first/last 14 nodes so factory yards and endpoints are dead-flat with zero slope steps
            val edgeT = when {
                i < 14 -> i / 14f
                i > count - 14 -> (count - i) / 14f
                else -> 1f
            }
            val edgeFlatten = edgeT * edgeT * (3f - 2f * edgeT)
            val effCurv = curv * edgeFlatten
            val effSlope = (slope * edgeFlatten).coerceIn(-0.082f, 0.082f)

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

        // Two-pass vertical smoothing over node heights & slopes to guarantee silky C2 hill transitions (no bumps/jumps!)
        if (nodes.size > 6) {
            val smoothedY = FloatArray(nodes.size) { nodes[it].y }
            repeat(2) {
                val src = smoothedY.copyOf()
                for (i in 1 until nodes.size - 1) {
                    smoothedY[i] = src[i - 1] * 0.25f + src[i] * 0.50f + src[i + 1] * 0.25f
                }
            }
            for (i in nodes.indices) {
                val prevY = if (i > 0) smoothedY[i - 1] else smoothedY[i]
                val nextY = if (i < nodes.lastIndex) smoothedY[i + 1] else smoothedY[i]
                val span = (if (i > 0 && i < nodes.lastIndex) 2f else 1f) * coarseStep
                val dy = (nextY - prevY) / span
                val n = nodes[i]
                nodes[i] = n.copy(y = smoothedY[i], slopeRad = atan2(dy, 1f))
            }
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
            val sOffset = (45f + i * 52f).coerceIn(35f, (route.simulatedLengthMeters - 45f).coerceAtLeast(80f))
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
