package com.example.renderer

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.opengl.GLES20
import android.opengl.GLUtils
import com.example.simulation.RoadSignData

/**
 * Lightweight LRU GL texture cache generating crisp highway signage bitmaps (SCT green destination,
 * speed limit, yellow warning, and blue diesel 24H) for roadside gantries and posts.
 */
class RoadSignTextureCache(private val maxEntries: Int = 20) {
    private val cache = LinkedHashMap<String, Int>(maxEntries + 2, 0.75f, true)
    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 10f
    }
    private val topPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    private val botPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    fun getOrCreateTexture(sign: RoadSignData): Int {
        val key = "${sign.signType}|${sign.topText}|${sign.bottomText}"
        cache[key]?.let { return it }

        if (cache.size >= maxEntries) {
            val oldest = cache.entries.iterator()
            if (oldest.hasNext()) {
                val entry = oldest.next()
                val arr = intArrayOf(entry.value)
                GLES20.glDeleteTextures(1, arr, 0)
                oldest.remove()
            }
        }

        val texId = createSignTexture(sign)
        cache[key] = texId
        return texId
    }

    private fun createSignTexture(sign: RoadSignData): Int {
        val w = 256
        val h = 128
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val rect = RectF(6f, 6f, w - 6f, h - 6f)

        when (sign.signType) {
            0 -> { // Green Mexico highway destination / distance sign
                bgPaint.color = Color.rgb(10, 98, 52)
                c.drawRoundRect(rect, 14f, 14f, bgPaint)
                borderPaint.color = Color.WHITE
                c.drawRoundRect(rect, 14f, 14f, borderPaint)
                topPaint.color = Color.WHITE
                topPaint.textSize = if (sign.topText.length > 12) 26f else 31f
                c.drawText(sign.topText, w * 0.5f, 54f, topPaint)
                botPaint.color = Color.rgb(255, 224, 96)
                botPaint.textSize = 36f
                c.drawText(sign.bottomText, w * 0.5f, 102f, botPaint)
            }
            1 -> { // White & red circular/rect speed limit sign
                bgPaint.color = Color.rgb(245, 245, 242)
                c.drawRoundRect(rect, 14f, 14f, bgPaint)
                borderPaint.color = Color.rgb(208, 34, 34)
                c.drawRoundRect(rect, 14f, 14f, borderPaint)
                topPaint.color = Color.rgb(18, 18, 22)
                topPaint.textSize = 54f
                c.drawText(sign.topText, w * 0.5f, 68f, topPaint)
                botPaint.color = Color.rgb(208, 34, 34)
                botPaint.textSize = 26f
                c.drawText(sign.bottomText, w * 0.5f, 104f, botPaint)
            }
            2 -> { // Amber highway caution sign
                bgPaint.color = Color.rgb(242, 182, 22)
                c.drawRoundRect(rect, 14f, 14f, bgPaint)
                borderPaint.color = Color.rgb(22, 22, 22)
                c.drawRoundRect(rect, 14f, 14f, borderPaint)
                topPaint.color = Color.rgb(18, 18, 20)
                topPaint.textSize = 38f
                c.drawText(sign.topText, w * 0.5f, 58f, topPaint)
                botPaint.color = Color.rgb(18, 18, 20)
                botPaint.textSize = 28f
                c.drawText(sign.bottomText, w * 0.5f, 98f, botPaint)
            }
            else -> { // Blue Diesel 24H truck stop sign
                bgPaint.color = Color.rgb(14, 72, 148)
                c.drawRoundRect(rect, 14f, 14f, bgPaint)
                borderPaint.color = Color.WHITE
                c.drawRoundRect(rect, 14f, 14f, borderPaint)
                topPaint.color = Color.WHITE
                topPaint.textSize = 32f
                c.drawText(sign.topText, w * 0.5f, 56f, topPaint)
                botPaint.color = Color.rgb(255, 212, 74)
                botPaint.textSize = 34f
                c.drawText(sign.bottomText, w * 0.5f, 102f, botPaint)
            }
        }

        val texIds = IntArray(1)
        GLES20.glGenTextures(1, texIds, 0)
        val texId = texIds[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
        bmp.recycle()
        return texId
    }

    fun release() {
        if (cache.isEmpty()) return
        val ids = cache.values.toIntArray()
        GLES20.glDeleteTextures(ids.size, ids, 0)
        cache.clear()
    }
}
