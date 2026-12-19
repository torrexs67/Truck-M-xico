package com.example.renderer

import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Lightweight pre-allocated particle ring buffer for dual exhaust stack diesel smoke.
 * Smoothly blends puff color from pale white/gray at idle to thick dark black soot under load.
 */
class ExhaustSmokeSystem(private val maxPuffs: Int = 56) {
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
    }

    val puffs: Array<Puff> = Array(maxPuffs) { Puff() }
    private var cursor = 0
    private var spawnAccum = 0f
    private var sideToggle = false
    private val rng = Random(42)

    fun reset() {
        for (p in puffs) p.alive = false
        spawnAccum = 0f
    }

    fun update(
        dt: Float,
        truckX: Float,
        truckY: Float,
        truckZ: Float,
        truckHeadingRad: Float,
        truckSpeedMs: Float,
        engineRunning: Boolean,
        smokeIntensity: Float,
        smokeBlackness: Float,
        enabled: Boolean
    ) {
        val clampedDt = dt.coerceIn(0.001f, 0.05f)
        // Update existing puffs
        for (p in puffs) {
            if (!p.alive) continue
            p.age += clampedDt
            if (p.age >= p.life) {
                p.alive = false
                continue
            }
            p.x += p.vx * clampedDt
            p.y += p.vy * clampedDt
            p.z += p.vz * clampedDt
            p.vx *= (1f - 1.2f * clampedDt)
            p.vz *= (1f - 1.2f * clampedDt)
            p.vy += 0.35f * clampedDt
            p.size += (0.55f + p.blackness * 0.65f) * clampedDt
        }

        if (!enabled || !engineRunning || smokeIntensity < 0.05f) return

        val spawnRate = 8f + smokeIntensity * 18f // puffs per second
        spawnAccum += clampedDt * spawnRate
        val sinH = sin(truckHeadingRad)
        val cosH = cos(truckHeadingRad)

        while (spawnAccum >= 1f) {
            spawnAccum -= 1f
            val p = puffs[cursor]
            cursor = (cursor + 1) % maxPuffs

            val stackSide = if (sideToggle) 1.22f else -1.22f
            sideToggle = !sideToggle
            // Stack exit tip relative to truck local origin: x=±1.22, y=3.92, z=-0.32
            val localZ = -0.32f
            val wx = truckX + cosH * stackSide + sinH * localZ
            val wz = truckZ - sinH * stackSide + cosH * localZ
            val wy = truckY + 3.92f

            p.alive = true
            p.age = 0f
            p.life = 1.15f + rng.nextFloat() * 0.75f + smokeBlackness * 0.45f
            p.x = wx + (rng.nextFloat() - 0.5f) * 0.08f
            p.y = wy
            p.z = wz + (rng.nextFloat() - 0.5f) * 0.08f
            // Drift slightly backward from stack slipstream + rise up
            p.vx = sinH * (truckSpeedMs * 0.12f) + (rng.nextFloat() - 0.5f) * 0.55f
            p.vz = cosH * (truckSpeedMs * 0.12f) + (rng.nextFloat() - 0.5f) * 0.55f
            p.vy = 2.0f + smokeIntensity * 2.2f + rng.nextFloat() * 0.6f
            p.size = 0.24f + smokeIntensity * 0.16f
            p.blackness = smokeBlackness.coerceIn(0f, 1f)
            p.alpha = (0.28f + smokeIntensity * 0.42f).coerceIn(0.18f, 0.72f)
        }
    }
}
