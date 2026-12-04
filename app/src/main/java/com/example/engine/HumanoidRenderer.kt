package com.example.engine

import android.opengl.GLES20
import android.opengl.Matrix
import com.example.data.HairStyle
import kotlin.math.cos
import kotlin.math.sin

/**
 * Renders an articulated 3D anime-blocky humanoid character with procedural animations:
 * IDLE, WALK, RUN, JUMP, FALL, SWIM, COMBAT_READY + 3-hit Attack Combo + Sword & Hat accessories.
 */
class HumanoidRenderer(
    private val unitCube: WorldMesh
) {
    private val baseMatrix = FloatArray(16)
    private val partMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val tmpModel = FloatArray(16)
    private val tmpLocal = FloatArray(16)
    private val colorTmp = FloatArray(4)

    fun drawCharacter(
        shader: WorldShader,
        vpMatrix: FloatArray,
        x: Float,
        y: Float,
        z: Float,
        yawDeg: Float,
        scale: Float,
        animState: AnimState,
        animTime: Float,
        attackTimer: Float,
        comboStep: Int,
        hitFlashTimer: Float,
        frozen: Boolean,
        skinArgb: Int,
        coatArgb: Int,
        pantsArgb: Int,
        hairArgb: Int,
        hatStyle: HairStyle,
        swordBladeArgb: Int?
    ) {
        // Compute procedural joint angles based on animState
        var bodyBob = 0f
        var bodyPitch = 0f
        var leftArmPitch = 0f
        var rightArmPitch = 0f
        var leftLegPitch = 0f
        var rightLegPitch = 0f
        var armSpread = 6f

        when (animState) {
            AnimState.IDLE -> {
                bodyBob = sin(animTime * 2.4f) * 0.03f
                leftArmPitch = sin(animTime * 2.4f) * 5f
                rightArmPitch = -sin(animTime * 2.4f) * 5f
            }
            AnimState.WALK -> {
                val swing = sin(animTime * 7.5f)
                bodyBob = kotlin.math.abs(swing) * 0.05f
                leftArmPitch = swing * 32f
                rightArmPitch = -swing * 32f
                leftLegPitch = -swing * 34f
                rightLegPitch = swing * 34f
            }
            AnimState.RUN -> {
                val swing = sin(animTime * 13.0f)
                bodyBob = kotlin.math.abs(swing) * 0.09f
                bodyPitch = 14f
                leftArmPitch = swing * 58f
                rightArmPitch = -swing * 58f
                leftLegPitch = -swing * 55f
                rightLegPitch = swing * 55f
            }
            AnimState.JUMP -> {
                bodyPitch = -6f
                leftArmPitch = -115f
                rightArmPitch = -115f
                armSpread = 22f
                leftLegPitch = 28f
                rightLegPitch = -18f
            }
            AnimState.FALL -> {
                val flutter = sin(animTime * 16f) * 14f
                leftArmPitch = -135f + flutter
                rightArmPitch = -135f - flutter
                armSpread = 32f
                leftLegPitch = -15f - flutter
                rightLegPitch = 15f + flutter
            }
            AnimState.SWIM -> {
                bodyPitch = 76f
                bodyBob = 0.55f
                val stroke = sin(animTime * 8.0f)
                leftArmPitch = -90f + stroke * 55f
                rightArmPitch = -90f - stroke * 55f
                leftLegPitch = stroke * 28f
                rightLegPitch = -stroke * 28f
            }
            AnimState.COMBAT_READY -> {
                bodyBob = sin(animTime * 5.0f) * 0.03f
                leftArmPitch = -62f
                rightArmPitch = -55f
                leftLegPitch = 12f
                rightLegPitch = -14f
            }
        }

        // Overlay 3-hit attack combo animation
        if (attackTimer > 0f) {
            val t = (1f - attackTimer / 0.30f).coerceIn(0f, 1f)
            val punchSwing = sin(t * Math.PI.toFloat())
            when (comboStep) {
                0 -> rightArmPitch = -95f * punchSwing - 25f
                1 -> leftArmPitch = -95f * punchSwing - 25f
                else -> {
                    rightArmPitch = -125f * punchSwing
                    leftArmPitch = -90f * punchSwing
                    bodyPitch += 16f * punchSwing
                }
            }
        }

        Matrix.setIdentityM(baseMatrix, 0)
        Matrix.translateM(baseMatrix, 0, x, y + bodyBob * scale, z)
        Matrix.rotateM(baseMatrix, 0, yawDeg, 0f, 1f, 0f)
        Matrix.scaleM(baseMatrix, 0, scale, scale, scale)
        // Pivot around hips/waist for forward lean or swimming
        Matrix.translateM(baseMatrix, 0, 0f, 0.9f, 0f)
        Matrix.rotateM(baseMatrix, 0, bodyPitch, 1f, 0f, 0f)
        Matrix.translateM(baseMatrix, 0, 0f, -0.9f, 0f)

        val effectiveSkin = when {
            hitFlashTimer > 0f -> 0xFFFF6B6B.toInt()
            frozen -> 0xFF7DD3FC.toInt()
            else -> skinArgb
        }
        val effectiveCoat = when {
            hitFlashTimer > 0f -> 0xFFFF8888.toInt()
            frozen -> 0xFF38BDF8.toInt()
            else -> coatArgb
        }

        // Torso
        drawBoxPart(shader, vpMatrix, 0f, 1.05f, 0f, 0.62f, 0.72f, 0.36f, 0f, 0f, effectiveCoat)
        // Belt / Sash
        drawBoxPart(shader, vpMatrix, 0f, 0.74f, 0f, 0.65f, 0.13f, 0.39f, 0f, 0f, 0xFFFFC845.toInt())

        // Head
        drawBoxPart(shader, vpMatrix, 0f, 1.66f, 0f, 0.50f, 0.50f, 0.50f, 0f, 0f, effectiveSkin)
        // Anime Eyes (dark expressive eyes on front +Z face)
        drawBoxPart(shader, vpMatrix, -0.11f, 1.68f, 0.255f, 0.08f, 0.09f, 0.02f, 0f, 0f, 0xFF111827.toInt())
        drawBoxPart(shader, vpMatrix, 0.11f, 1.68f, 0.255f, 0.08f, 0.09f, 0.02f, 0f, 0f, 0xFF111827.toInt())

        // Hair / Hat Customization
        drawHeadgear(shader, vpMatrix, hatStyle, hairArgb)

        // Left & Right Legs (hip pivot at y=0.68)
        drawLimb(shader, vpMatrix, -0.16f, 0.68f, 0f, 0.26f, 0.68f, 0.28f, leftLegPitch, 0f, pantsArgb)
        drawLimb(shader, vpMatrix, 0.16f, 0.68f, 0f, 0.26f, 0.68f, 0.28f, rightLegPitch, 0f, pantsArgb)

        // Left & Right Arms (shoulder pivot at y=1.34)
        drawLimb(shader, vpMatrix, -0.45f, 1.34f, 0f, 0.24f, 0.64f, 0.26f, leftArmPitch, armSpread, effectiveCoat)
        drawLimb(shader, vpMatrix, 0.45f, 1.34f, 0f, 0.24f, 0.64f, 0.26f, rightArmPitch, -armSpread, effectiveCoat)

        // Equipped Sword in Right Hand
        if (swordBladeArgb != null) {
            Matrix.setIdentityM(partMatrix, 0)
            Matrix.multiplyMM(partMatrix, 0, baseMatrix, 0, partMatrix, 0)
            Matrix.translateM(partMatrix, 0, 0.45f, 1.34f, 0f)
            Matrix.rotateM(partMatrix, 0, rightArmPitch, 1f, 0f, 0f)
            Matrix.rotateM(partMatrix, 0, -armSpread, 0f, 0f, 1f)
            // Hand position at bottom of arm
            Matrix.translateM(partMatrix, 0, 0f, -0.60f, 0.45f)
            Matrix.rotateM(partMatrix, 0, 75f, 1f, 0f, 0f)

            // Guard
            drawLocalSubBox(shader, vpMatrix, partMatrix, 0f, -0.45f, 0f, 0.24f, 0.07f, 0.10f, 0xFFFFC845.toInt(), spec = 0.6f)
            // Blade
            drawLocalSubBox(shader, vpMatrix, partMatrix, 0f, 0.15f, 0f, 0.08f, 1.15f, 0.04f, swordBladeArgb, spec = 0.85f)
        }
    }

    private fun drawHeadgear(shader: WorldShader, vpMatrix: FloatArray, style: HairStyle, hairArgb: Int) {
        when (style) {
            HairStyle.SPIKY_ANIME -> {
                drawBoxPart(shader, vpMatrix, 0f, 1.94f, 0f, 0.54f, 0.18f, 0.54f, 0f, 0f, hairArgb)
                drawBoxPart(shader, vpMatrix, 0f, 1.72f, -0.26f, 0.52f, 0.42f, 0.12f, 0f, 0f, hairArgb)
                drawBoxPart(shader, vpMatrix, -0.14f, 2.04f, 0.05f, 0.18f, 0.16f, 0.18f, 18f, 0f, hairArgb)
                drawBoxPart(shader, vpMatrix, 0.14f, 2.06f, -0.05f, 0.18f, 0.18f, 0.18f, -15f, 0f, hairArgb)
            }
            HairStyle.PIRATE_BANDANA -> {
                drawBoxPart(shader, vpMatrix, 0f, 1.88f, 0f, 0.54f, 0.18f, 0.54f, 0f, 0f, 0xFFDC2626.toInt())
                drawBoxPart(shader, vpMatrix, 0f, 1.66f, -0.26f, 0.50f, 0.26f, 0.10f, 0f, 0f, hairArgb)
            }
            HairStyle.STRAW_HAT -> {
                drawBoxPart(shader, vpMatrix, 0f, 1.72f, -0.25f, 0.52f, 0.36f, 0.12f, 0f, 0f, hairArgb)
                // Wide brim
                drawBoxPart(shader, vpMatrix, 0f, 1.92f, 0f, 0.92f, 0.07f, 0.92f, 0f, 0f, 0xFFF3C74A.toInt())
                // Red ribbon + crown
                drawBoxPart(shader, vpMatrix, 0f, 1.99f, 0f, 0.56f, 0.08f, 0.56f, 0f, 0f, 0xFFD9383A.toInt())
                drawBoxPart(shader, vpMatrix, 0f, 2.11f, 0f, 0.52f, 0.18f, 0.52f, 0f, 0f, 0xFFF3C74A.toInt())
            }
            HairStyle.CAPTAIN_HAT -> {
                drawBoxPart(shader, vpMatrix, 0f, 1.72f, -0.25f, 0.52f, 0.36f, 0.12f, 0f, 0f, hairArgb)
                // Tricorne / Captain hat
                drawBoxPart(shader, vpMatrix, 0f, 1.96f, 0f, 0.86f, 0.12f, 0.62f, 0f, 0f, 0xFF1E293B.toInt())
                drawBoxPart(shader, vpMatrix, 0f, 2.10f, 0f, 0.58f, 0.22f, 0.48f, 0f, 0f, 0xFF0F172A.toInt())
                drawBoxPart(shader, vpMatrix, 0f, 2.10f, 0.25f, 0.16f, 0.14f, 0.04f, 0f, 0f, 0xFFFFC845.toInt())
            }
            HairStyle.PONYTAIL -> {
                drawBoxPart(shader, vpMatrix, 0f, 1.93f, 0f, 0.53f, 0.14f, 0.53f, 0f, 0f, hairArgb)
                drawBoxPart(shader, vpMatrix, 0f, 1.72f, -0.32f, 0.22f, 0.46f, 0.18f, 18f, 0f, hairArgb)
            }
        }
    }

    private fun drawLimb(
        shader: WorldShader,
        vpMatrix: FloatArray,
        px: Float, py: Float, pz: Float,
        sx: Float, sy: Float, sz: Float,
        pitchDeg: Float,
        rollDeg: Float,
        argb: Int
    ) {
        Matrix.setIdentityM(partMatrix, 0)
        Matrix.translateM(partMatrix, 0, px, py, pz)
        Matrix.rotateM(partMatrix, 0, pitchDeg, 1f, 0f, 0f)
        if (rollDeg != 0f) Matrix.rotateM(partMatrix, 0, rollDeg, 0f, 0f, 1f)
        Matrix.translateM(partMatrix, 0, 0f, -sy * 0.5f, 0f)
        Matrix.scaleM(partMatrix, 0, sx, sy, sz)

        Matrix.multiplyMM(tmpModel, 0, baseMatrix, 0, partMatrix, 0)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, tmpModel, 0)

        Math3D.argbToRgbaArray(argb, colorTmp)
        GLES20.glUniformMatrix4fv(shader.uModelMatrix, 1, false, tmpModel, 0)
        GLES20.glUniformMatrix4fv(shader.uMVPMatrix, 1, false, mvpMatrix, 0)
        GLES20.glUniform4fv(shader.uTintColor, 1, colorTmp, 0)
        GLES20.glUniform1f(shader.uSpecStrength, 0.12f)
        unitCube.draw(shader)
    }

    private fun drawBoxPart(
        shader: WorldShader,
        vpMatrix: FloatArray,
        px: Float, py: Float, pz: Float,
        sx: Float, sy: Float, sz: Float,
        pitchDeg: Float,
        yawDeg: Float,
        argb: Int
    ) {
        Matrix.setIdentityM(partMatrix, 0)
        Matrix.translateM(partMatrix, 0, px, py, pz)
        if (yawDeg != 0f) Matrix.rotateM(partMatrix, 0, yawDeg, 0f, 1f, 0f)
        if (pitchDeg != 0f) Matrix.rotateM(partMatrix, 0, pitchDeg, 1f, 0f, 0f)
        Matrix.scaleM(partMatrix, 0, sx, sy, sz)

        Matrix.multiplyMM(tmpModel, 0, baseMatrix, 0, partMatrix, 0)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, tmpModel, 0)

        Math3D.argbToRgbaArray(argb, colorTmp)
        GLES20.glUniformMatrix4fv(shader.uModelMatrix, 1, false, tmpModel, 0)
        GLES20.glUniformMatrix4fv(shader.uMVPMatrix, 1, false, mvpMatrix, 0)
        GLES20.glUniform4fv(shader.uTintColor, 1, colorTmp, 0)
        GLES20.glUniform1f(shader.uSpecStrength, 0.12f)
        unitCube.draw(shader)
    }

    private fun drawLocalSubBox(
        shader: WorldShader,
        vpMatrix: FloatArray,
        parentMat: FloatArray,
        px: Float, py: Float, pz: Float,
        sx: Float, sy: Float, sz: Float,
        argb: Int,
        spec: Float
    ) {
        Matrix.setIdentityM(tmpLocal, 0)
        Matrix.translateM(tmpLocal, 0, px, py, pz)
        Matrix.scaleM(tmpLocal, 0, sx, sy, sz)
        Matrix.multiplyMM(tmpModel, 0, parentMat, 0, tmpLocal, 0)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, tmpModel, 0)

        Math3D.argbToRgbaArray(argb, colorTmp)
        GLES20.glUniformMatrix4fv(shader.uModelMatrix, 1, false, tmpModel, 0)
        GLES20.glUniformMatrix4fv(shader.uMVPMatrix, 1, false, mvpMatrix, 0)
        GLES20.glUniform4fv(shader.uTintColor, 1, colorTmp, 0)
        GLES20.glUniform1f(shader.uSpecStrength, spec)
        unitCube.draw(shader)
    }
}
