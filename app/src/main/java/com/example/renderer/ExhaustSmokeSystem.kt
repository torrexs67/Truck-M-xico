package com.example.renderer

import com.example.data.HoodStyle
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Lightweight pre-allocated particle ring buffer for per-truck accurate diesel exhaust smoke
 * (both the player's tractor using each truck's exact pipe/stack coordinates AND nearby AI semi-trucks).
 * Smoothly blends puff color from pale white/gray at idle to thick dark black soot under load.
 */
class ExhaustSmokeSystem(
    private val maxPuffs: Int = 64,
    private val maxTrafficPuffs: Int = 56
) {
    data class PipeExit(
        val x: Float,
        val y: Float,
        val z: Float,
        val dirX: Float,
        val dirY: Float,
        val dirZ: Float,
        val speedMult: Float = 1.0f,
        val sizeMult: Float = 1.0f
    )

    class Puff {
        var alive = false
        var x = 0f
        var y = 0f
        var z = 0f
        var vx = 0f
        var vy = 0f
        var vz = 0f
        var age = 0f
        var life = 1f
        var size = 0.28f
        var blackness = 0.08f
        var alpha = 0.35f
        var buoyancy = 0.35f
    }

    val puffs: Array<Puff> = Array(maxPuffs) { Puff() }
    val trafficPuffs: Array<Puff> = Array(maxTrafficPuffs) { Puff() }
    private var cursor = 0
    private var trafficCursor = 0
    private var spawnAccum = 0f
    private var pipeToggle = 0
    private var trafficAccum = FloatArray(16)
    private var trafficSideToggle = BooleanArray(16)
    private val rng = Random(42)

    fun reset() {
        for (p in puffs) p.alive = false
        for (p in trafficPuffs) p.alive = false
        spawnAccum = 0f
        pipeToggle = 0
        for (i in trafficAccum.indices) trafficAccum[i] = 0f
    }

    fun update(
        dt: Float,
        truckX: Float,
        truckY: Float,
        truckZ: Float,
        truckHeadingRad: Float,
        truckPitchRad: Float,
        truckRollRad: Float,
        truckSpeedMs: Float,
        hoodStyle: HoodStyle,
        engineRunning: Boolean,
        smokeIntensity: Float,
        smokeBlackness: Float,
        enabled: Boolean
    ) {
        val clampedDt = dt.coerceIn(0.001f, 0.05f)
        stepPool(puffs, clampedDt)
        stepPool(trafficPuffs, clampedDt)

        if (!enabled || !engineRunning || smokeIntensity < 0.05f) return

        val pipes = exhaustPipesFor(hoodStyle)
        if (pipes.isEmpty()) return

        val spawnRate = 10f + smokeIntensity * 18f // puffs per second
        spawnAccum += clampedDt * spawnRate

        val sinH = sin(truckHeadingRad); val cosH = cos(truckHeadingRad)
        val sinP = sin(truckPitchRad); val cosP = cos(truckPitchRad)
        val sinR = sin(truckRollRad); val cosR = cos(truckRollRad)

        while (spawnAccum >= 1f) {
            spawnAccum -= 1f
            val pipe = pipes[pipeToggle % pipes.size]
            pipeToggle++

            // Exact local-to-world transform matching OpenGL yaw -> pitch -> roll
            val rx = pipe.x * cosR - pipe.y * sinR
            val ry = pipe.x * sinR + pipe.y * cosR
            val rz = pipe.z
            val py = ry * cosP - rz * sinP
            val pz = ry * sinP + rz * cosP
            val wx = truckX + cosH * rx + sinH * pz
            val wy = truckY + py
            val wz = truckZ - sinH * rx + cosH * pz

            // Rotate exhaust exit direction vector into world space
            val dx = cosH * pipe.dirX + sinH * pipe.dirZ
            val dy = pipe.dirY
            val dz = -sinH * pipe.dirX + cosH * pipe.dirZ

            val p = puffs[cursor]
            cursor = (cursor + 1) % maxPuffs

            val jetSpeed = (1.6f + smokeIntensity * 2.4f) * pipe.speedMult
            val isUnderChassis = pipe.y < 1.2f
            p.alive = true
            p.age = 0f
            p.life = (if (isUnderChassis) 0.95f else 1.20f) + rng.nextFloat() * 0.65f + smokeBlackness * 0.40f
            p.x = wx + (rng.nextFloat() - 0.5f) * 0.05f
            p.y = wy + (rng.nextFloat() - 0.5f) * 0.04f
            p.z = wz + (rng.nextFloat() - 0.5f) * 0.05f
            // Eject cleanly out of pipe opening + subtle slipstream drift
            p.vx = dx * jetSpeed + sinH * (truckSpeedMs * 0.14f) + (rng.nextFloat() - 0.5f) * 0.35f
            p.vy = dy * jetSpeed + rng.nextFloat() * 0.45f
            p.vz = dz * jetSpeed + cosH * (truckSpeedMs * 0.14f) + (rng.nextFloat() - 0.5f) * 0.35f
            p.buoyancy = if (isUnderChassis) 0.58f else 0.36f
            p.size = (0.20f + smokeIntensity * 0.15f) * pipe.sizeMult
            p.blackness = smokeBlackness.coerceIn(0f, 1f)
            p.alpha = (0.26f + smokeIntensity * 0.40f).coerceIn(0.16f, 0.68f)
        }
    }

    /** Emit light diesel puffs straight out of a nearby AI TRAILER_TRUCK's twin vertical stacks. */
    fun emitTrafficSemi(
        slotKey: Int,
        dt: Float,
        truckX: Float,
        truckY: Float,
        truckZ: Float,
        headingRad: Float,
        speedMs: Float,
        isClimbingOrFast: Boolean
    ) {
        val idx = (slotKey and 0x0F)
        val rate = if (isClimbingOrFast) 8.5f else 4.2f
        trafficAccum[idx] += dt.coerceIn(0.001f, 0.05f) * rate
        if (trafficAccum[idx] < 1f) return
        val sinH = sin(headingRad)
        val cosH = cos(headingRad)

        while (trafficAccum[idx] >= 1f) {
            trafficAccum[idx] -= 1f
            val side = if (trafficSideToggle[idx]) 1.18f else -1.18f
            trafficSideToggle[idx] = !trafficSideToggle[idx]
            // Exact twin stack exit tip from LowPolyMeshBuilder.buildTrafficVehicle(TRAILER_TRUCK):
            // cylinder at x=±1.18, y base=1.55, height=2.15 -> top y=3.70, z=1.68
            val localZ = 1.68f
            val wx = truckX + cosH * side + sinH * localZ
            val wz = truckZ - sinH * side + cosH * localZ
            val wy = truckY + 3.70f

            val p = trafficPuffs[trafficCursor]
            trafficCursor = (trafficCursor + 1) % maxTrafficPuffs
            p.alive = true
            p.age = 0f
            p.life = 0.85f + rng.nextFloat() * 0.45f
            p.x = wx + (rng.nextFloat() - 0.5f) * 0.04f
            p.y = wy
            p.z = wz + (rng.nextFloat() - 0.5f) * 0.04f
            p.vx = sinH * (speedMs * 0.14f) + (rng.nextFloat() - 0.5f) * 0.25f
            p.vy = 1.6f + rng.nextFloat() * 0.8f
            p.vz = cosH * (speedMs * 0.14f) + (rng.nextFloat() - 0.5f) * 0.25f
            p.buoyancy = 0.35f
            p.size = if (isClimbingOrFast) 0.22f else 0.17f
            p.blackness = if (isClimbingOrFast) 0.58f else 0.24f
            p.alpha = if (isClimbingOrFast) 0.34f else 0.22f
        }
    }

    private fun stepPool(pool: Array<Puff>, clampedDt: Float) {
        for (p in pool) {
            if (!p.alive) continue
            p.age += clampedDt
            if (p.age >= p.life) {
                p.alive = false
                continue
            }
            p.x += p.vx * clampedDt
            p.y += p.vy * clampedDt
            p.z += p.vz * clampedDt
            p.vx *= (1f - 1.35f * clampedDt)
            p.vz *= (1f - 1.35f * clampedDt)
            p.vy += p.buoyancy * clampedDt
            p.size += (0.52f + p.blackness * 0.60f) * clampedDt
        }
    }

    companion object {
        private val STACKS_389 = listOf(
            PipeExit(-1.26f, 4.36f, -0.43f, -0.06f, 1.0f, -0.18f),
            PipeExit(1.26f, 4.36f, -0.43f, 0.06f, 1.0f, -0.18f)
        )
        private val STACKS_AERO_US = listOf(
            PipeExit(-1.26f, 4.30f, -0.43f, -0.06f, 1.0f, -0.18f),
            PipeExit(1.26f, 4.30f, -0.43f, 0.06f, 1.0f, -0.18f)
        )
        private val STACKS_CLASSIC_US = listOf(
            PipeExit(-1.26f, 4.14f, -0.43f, -0.06f, 1.0f, -0.18f),
            PipeExit(1.26f, 4.14f, -0.43f, 0.06f, 1.0f, -0.18f)
        )
        private val STACKS_EURO_COE = listOf(
            PipeExit(-1.22f, 3.82f, -0.55f, -0.04f, 1.0f, -0.08f),
            PipeExit(1.22f, 3.82f, -0.55f, 0.04f, 1.0f, -0.08f)
        )
        // Kenvort T680-X #46 has under-chassis curved DPF tailpipes behind the aero skirts (no vertical stacks)
        private val PIPES_T680_46 = listOf(
            PipeExit(-1.02f, 0.44f, -1.24f, -0.60f, 0.24f, -0.76f, speedMult = 1.15f, sizeMult = 0.85f),
            PipeExit(1.02f, 0.44f, -1.24f, 0.60f, 0.24f, -0.76f, speedMult = 1.15f, sizeMult = 0.85f)
        )

        /** Exact physical exhaust tip coordinates matching each truck's 3D mesh in LowPolyMeshBuilder/AeroT680MeshBuilder. */
        fun exhaustPipesFor(hoodStyle: HoodStyle): List<PipeExit> = when (hoodStyle) {
            HoodStyle.LONG_NOSE_389 -> STACKS_389
            HoodStyle.AERO_SLOPED, HoodStyle.AERO_VOLVOX_US -> STACKS_AERO_US
            HoodStyle.AERO_T680_46 -> PIPES_T680_46
            HoodStyle.CLASSIC_SQUARE,
            HoodStyle.RETRO_LONESTAR,
            HoodStyle.CHISELED_MACKO,
            HoodStyle.MUSCLE_WESTERNO -> STACKS_CLASSIC_US
            HoodStyle.EURO_COE_SCANYO,
            HoodStyle.EURO_COE_FH16,
            HoodStyle.EURO_COE_ACTROS,
            HoodStyle.EURO_COE_MANO,
            HoodStyle.EURO_COE_DAFO -> STACKS_EURO_COE
        }
    }
}
