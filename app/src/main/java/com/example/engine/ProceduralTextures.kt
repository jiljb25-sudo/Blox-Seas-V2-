package com.example.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.opengl.GLES20
import android.opengl.GLUtils
import kotlin.random.Random

class TextureAtlas {
    var terrainTexId: Int = 0
        private set
    var woodTexId: Int = 0
        private set
    var wallTexId: Int = 0
        private set
    var roofTexId: Int = 0
        private set
    var rockTexId: Int = 0
        private set
    var foliageTexId: Int = 0
        private set

    fun initTextures() {
        terrainTexId = createRepeatingNoiseTexture(
            size = 128,
            baseR = 232, baseG = 236, baseB = 228,
            variance = 24,
            streaks = false,
            seed = 101
        )
        woodTexId = createWoodPlankTexture(128, seed = 202)
        wallTexId = createRepeatingNoiseTexture(
            size = 128,
            baseR = 240, baseG = 236, baseB = 228,
            variance = 14,
            streaks = false,
            seed = 303
        )
        roofTexId = createRoofTileTexture(128)
        rockTexId = createRepeatingNoiseTexture(
            size = 128,
            baseR = 210, baseG = 212, baseB = 216,
            variance = 36,
            streaks = true,
            seed = 404
        )
        foliageTexId = createRepeatingNoiseTexture(
            size = 128,
            baseR = 224, baseG = 242, baseB = 218,
            variance = 32,
            streaks = true,
            seed = 505
        )
    }

    private fun createRepeatingNoiseTexture(
        size: Int,
        baseR: Int,
        baseG: Int,
        baseB: Int,
        variance: Int,
        streaks: Boolean,
        seed: Int
    ): Int {
        val rng = Random(seed)
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(size * size)
        for (y in 0 until size) {
            val rowMod = if (streaks) rng.nextInt(-variance / 2, variance / 2 + 1) else 0
            for (x in 0 until size) {
                val delta = rng.nextInt(-variance, variance + 1) + rowMod
                val r = (baseR + delta).coerceIn(0, 255)
                val g = (baseG + delta).coerceIn(0, 255)
                val b = (baseB + delta).coerceIn(0, 255)
                pixels[y * size + x] = Color.rgb(r, g, b)
            }
        }
        bmp.setPixels(pixels, 0, size, 0, 0, size, size)
        return uploadBitmap(bmp)
    }

    private fun createWoodPlankTexture(size: Int, seed: Int): Int {
        val rng = Random(seed)
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.rgb(218, 198, 174))
        val paint = Paint()
        val plankCount = 4
        val plankH = size / plankCount
        for (i in 0 until plankCount) {
            val shade = rng.nextInt(-18, 18)
            paint.color = Color.rgb(
                (212 + shade).coerceIn(0, 255),
                (192 + shade).coerceIn(0, 255),
                (165 + shade).coerceIn(0, 255)
            )
            canvas.drawRect(0f, (i * plankH).toFloat(), size.toFloat(), ((i + 1) * plankH - 2).toFloat(), paint)
            paint.color = Color.rgb(120, 98, 76)
            canvas.drawRect(0f, ((i + 1) * plankH - 2).toFloat(), size.toFloat(), ((i + 1) * plankH).toFloat(), paint)
            // Grain lines
            paint.color = Color.argb(35, 95, 70, 50)
            for (g in 0..3) {
                val gy = i * plankH + 4 + g * (plankH / 4)
                canvas.drawLine(0f, gy.toFloat(), size.toFloat(), gy.toFloat(), paint)
            }
        }
        return uploadBitmap(bmp)
    }

    private fun createRoofTileTexture(size: Int): Int {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.rgb(230, 224, 218))
        val paint = Paint()
        val rows = 6
        val rowH = size / rows
        for (r in 0 until rows) {
            val y = r * rowH
            paint.color = if (r % 2 == 0) Color.rgb(236, 232, 228) else Color.rgb(216, 210, 204)
            canvas.drawRect(0f, y.toFloat(), size.toFloat(), (y + rowH - 2).toFloat(), paint)
            paint.color = Color.rgb(155, 145, 140)
            canvas.drawRect(0f, (y + rowH - 2).toFloat(), size.toFloat(), (y + rowH).toFloat(), paint)
        }
        return uploadBitmap(bmp)
    }

    private fun uploadBitmap(bmp: Bitmap): Int {
        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        val texId = ids[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_REPEAT)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_REPEAT)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
        GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
        bmp.recycle()
        return texId
    }
}
