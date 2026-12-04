package com.example.engine

import android.opengl.Matrix
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

object Math3D {
    const val DEG_TO_RAD = (Math.PI / 180.0).toFloat()
    const val RAD_TO_DEG = (180.0 / Math.PI).toFloat()

    fun clamp(v: Float, min: Float, max: Float): Float = when {
        v < min -> min
        v > max -> max
        else -> v
    }

    fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    fun smoothStep(edge0: Float, edge1: Float, x: Float): Float {
        val t = clamp((x - edge0) / (edge1 - edge0), 0f, 1f)
        return t * t * (3f - 2f * t)
    }

    fun lerpAngleDeg(from: Float, to: Float, t: Float): Float {
        var diff = (to - from) % 360f
        if (diff > 180f) diff -= 360f
        if (diff < -180f) diff += 360f
        return from + diff * t
    }

    fun angleDiffDeg(a: Float, b: Float): Float {
        var diff = (a - b) % 360f
        if (diff > 180f) diff -= 360f
        if (diff < -180f) diff += 360f
        return diff
    }

    fun dist2D(x1: Float, z1: Float, x2: Float, z2: Float): Float {
        val dx = x2 - x1
        val dz = z2 - z1
        return sqrt(dx * dx + dz * dz)
    }

    fun distSq2D(x1: Float, z1: Float, x2: Float, z2: Float): Float {
        val dx = x2 - x1
        val dz = z2 - z1
        return dx * dx + dz * dz
    }

    fun argbToRgbaArray(argb: Int, out: FloatArray, offset: Int = 0) {
        out[offset] = ((argb ushr 16) and 0xFF) / 255f
        out[offset + 1] = ((argb ushr 8) and 0xFF) / 255f
        out[offset + 2] = (argb and 0xFF) / 255f
        out[offset + 3] = ((argb ushr 24) and 0xFF) / 255f
    }

    fun projectWorldToScreen(
        worldX: Float,
        worldY: Float,
        worldZ: Float,
        vpMatrix: FloatArray,
        screenWidth: Int,
        screenHeight: Int,
        tempVec: FloatArray,
        outResult: FloatArray
    ): Boolean {
        tempVec[0] = worldX
        tempVec[1] = worldY
        tempVec[2] = worldZ
        tempVec[3] = 1f
        Matrix.multiplyMV(outResult, 0, vpMatrix, 0, tempVec, 0)
        val w = outResult[3]
        if (w <= 0.05f) return false
        val ndcX = outResult[0] / w
        val ndcY = outResult[1] / w
        val ndcZ = outResult[2] / w
        if (ndcZ < -1f || ndcZ > 1f) return false
        if (ndcX < -1.25f || ndcX > 1.25f || ndcY < -1.25f || ndcY > 1.25f) return false
        outResult[0] = (ndcX + 1f) * 0.5f * screenWidth
        outResult[1] = (1f - ndcY) * 0.5f * screenHeight
        return true
    }

    fun forwardX(yawDeg: Float): Float = sin(yawDeg * DEG_TO_RAD)
    fun forwardZ(yawDeg: Float): Float = cos(yawDeg * DEG_TO_RAD)
}
