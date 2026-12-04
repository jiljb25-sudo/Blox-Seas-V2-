package com.example.engine

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.data.GameCatalog
import com.example.data.HairStyle
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.sin

class PirateRenderer(
    private val worldState: GameWorldState
) : GLSurfaceView.Renderer {

    private lateinit var worldShader: WorldShader
    private lateinit var waterShader: WaterShader
    private lateinit var skyShader: SkyShader
    private lateinit var effectShader: UnlitEffectShader
    private lateinit var textures: TextureAtlas

    private lateinit var terrainMesh: WorldMesh
    private lateinit var waterMesh: WaterMesh
    private lateinit var dockMesh: WorldMesh
    private lateinit var propsMesh: WorldMesh
    private lateinit var buildingMeshes: List<Pair<WorldMesh, WorldMesh>>
    private lateinit var palmTrunkMesh: WorldMesh
    private lateinit var palmLeavesMesh: WorldMesh
    private lateinit var rockMesh: WorldMesh
    private lateinit var boatMesh: Pair<WorldMesh, WorldMesh>
    private lateinit var skyMesh: SimplePosMesh
    private lateinit var discMesh: SimplePosMesh
    private lateinit var ringMesh: SimplePosMesh
    private lateinit var unitCube: WorldMesh
    private lateinit var humanoidRenderer: HumanoidRenderer

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    private val lightDir = floatArrayOf(0.55f, 0.78f, 0.35f)
    private val fogColor = floatArrayOf(0.68f, 0.89f, 0.98f)
    private val whiteTint = floatArrayOf(1f, 1f, 1f, 1f)
    private val shadowColor = floatArrayOf(0.04f, 0.08f, 0.14f, 0.36f)
    private val colorTmp = FloatArray(4)

    private var screenWidth = 1280
    private var screenHeight = 720
    private var lastFrameNanos = System.nanoTime()

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(fogColor[0], fogColor[1], fogColor[2], 1f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)

        worldShader = WorldShader()
        waterShader = WaterShader()
        skyShader = SkyShader()
        effectShader = UnlitEffectShader()

        textures = TextureAtlas().apply { initTextures() }

        terrainMesh = MeshFactory.createTerrainMesh()
        waterMesh = MeshFactory.createWaterMesh()
        dockMesh = MeshFactory.createDockMesh()
        propsMesh = MeshFactory.createVillagePropsMesh()
        buildingMeshes = IslandWorld.buildings.map { MeshFactory.createBuildingMesh(it) }
        val palm = MeshFactory.createPalmTreeMesh()
        palmTrunkMesh = palm.first
        palmLeavesMesh = palm.second
        rockMesh = MeshFactory.createRockMesh()
        boatMesh = MeshFactory.createBoatMesh()
        skyMesh = MeshFactory.createSkyDomeMesh()
        discMesh = MeshFactory.createDiscMesh(16)
        ringMesh = MeshFactory.createRingMesh(24, 0.80f, 1.0f)
        unitCube = MeshFactory.createUnitCube()
        humanoidRenderer = HumanoidRenderer(unitCube)

        lastFrameNanos = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        screenWidth = width.coerceAtLeast(1)
        screenHeight = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, screenWidth, screenHeight)
        val aspect = screenWidth.toFloat() / screenHeight.toFloat()
        Matrix.perspectiveM(projMatrix, 0, 58f, aspect, 0.25f, 480f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastFrameNanos) / 1_000_000_000.0).toFloat()
        lastFrameNanos = now

        // Update camera View Matrix first using current smooth state, then step simulation
        if (worldState.isFirstPerson) {
            val yawRad = worldState.camYawDeg * Math3D.DEG_TO_RAD
            val pitchRad = worldState.camPitchDeg * Math3D.DEG_TO_RAD
            val lookX = worldState.actualCamX - kotlin.math.sin(yawRad) * kotlin.math.cos(pitchRad)
            val lookY = worldState.actualCamY - kotlin.math.sin(pitchRad)
            val lookZ = worldState.actualCamZ - kotlin.math.cos(yawRad) * kotlin.math.cos(pitchRad)
            Matrix.setLookAtM(
                viewMatrix, 0,
                worldState.actualCamX, worldState.actualCamY, worldState.actualCamZ,
                lookX, lookY, lookZ,
                0f, 1f, 0f
            )
        } else {
            Matrix.setLookAtM(
                viewMatrix, 0,
                worldState.actualCamX, worldState.actualCamY, worldState.actualCamZ,
                worldState.smoothFocusX, worldState.smoothFocusY, worldState.smoothFocusZ,
                0f, 1f, 0f
            )
        }
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        worldState.step(dt, vpMatrix, screenWidth, screenHeight)

        // Refresh View Matrix after step for zero-lag frame
        if (worldState.isFirstPerson) {
            val yawRad = worldState.camYawDeg * Math3D.DEG_TO_RAD
            val pitchRad = worldState.camPitchDeg * Math3D.DEG_TO_RAD
            val lookX = worldState.actualCamX - kotlin.math.sin(yawRad) * kotlin.math.cos(pitchRad)
            val lookY = worldState.actualCamY - kotlin.math.sin(pitchRad)
            val lookZ = worldState.actualCamZ - kotlin.math.cos(yawRad) * kotlin.math.cos(pitchRad)
            Matrix.setLookAtM(
                viewMatrix, 0,
                worldState.actualCamX, worldState.actualCamY, worldState.actualCamZ,
                lookX, lookY, lookZ,
                0f, 1f, 0f
            )
        } else {
            Matrix.setLookAtM(
                viewMatrix, 0,
                worldState.actualCamX, worldState.actualCamY, worldState.actualCamZ,
                worldState.smoothFocusX, worldState.smoothFocusY, worldState.smoothFocusZ,
                0f, 1f, 0f
            )
        }
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        val quality = worldState.settings.graphicsQuality
        val fogDensity = when (quality) {
            com.example.data.GraphicsQuality.LOW -> 0.0055f
            com.example.data.GraphicsQuality.MEDIUM -> 0.0040f
            com.example.data.GraphicsQuality.HIGH -> 0.0032f
        }

        // 1. Sky Dome
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glUseProgram(skyShader.programId)
        // Center sky around camera
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, worldState.actualCamX, 0f, worldState.actualCamZ)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(skyShader.uVPMatrix, 1, false, mvpMatrix, 0)
        GLES20.glUniform3fv(skyShader.uLightDir, 1, lightDir, 0)
        skyMesh.draw(skyShader.aPosition)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)

        // 2. Lit World Geometry
        GLES20.glUseProgram(worldShader.programId)
        GLES20.glUniform3fv(worldShader.uLightDir, 1, lightDir, 0)
        GLES20.glUniform3f(worldShader.uCameraPos, worldState.actualCamX, worldState.actualCamY, worldState.actualCamZ)
        GLES20.glUniform3fv(worldShader.uFogColor, 1, fogColor, 0)
        GLES20.glUniform1f(worldShader.uFogDensity, fogDensity)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glUniform1i(worldShader.uTexture, 0)

        // Terrain
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textures.terrainTexId)
        GLES20.glUniform1f(worldShader.uUseTexture, 1f)
        GLES20.glUniform4fv(worldShader.uTintColor, 1, whiteTint, 0)
        GLES20.glUniform1f(worldShader.uSpecStrength, 0.05f)
        GLES20.glUniformMatrix4fv(worldShader.uModelMatrix, 1, false, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(worldShader.uMVPMatrix, 1, false, mvpMatrix, 0)
        terrainMesh.draw(worldShader)

        // Wooden Docks
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textures.woodTexId)
        GLES20.glUniform1f(worldShader.uSpecStrength, 0.14f)
        dockMesh.draw(worldShader)

        // Village Props (Monument, Lanterns, Campfire)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textures.rockTexId)
        propsMesh.draw(worldShader)

        // Buildings
        for (i in IslandWorld.buildings.indices) {
            val spec = IslandWorld.buildings[i]
            val (walls, roof) = buildingMeshes[i]
            val by = IslandWorld.getTerrainHeight(spec.x, spec.z) - 0.1f
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, spec.x, by, spec.z)
            Matrix.rotateM(modelMatrix, 0, spec.yawDeg, 0f, 1f, 0f)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

            GLES20.glUniformMatrix4fv(worldShader.uModelMatrix, 1, false, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(worldShader.uMVPMatrix, 1, false, mvpMatrix, 0)
            GLES20.glUniform4fv(worldShader.uTintColor, 1, whiteTint, 0)

            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textures.wallTexId)
            GLES20.glUniform1f(worldShader.uSpecStrength, 0.06f)
            walls.draw(worldShader)

            GLES20.glDisable(GLES20.GL_CULL_FACE)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textures.roofTexId)
            GLES20.glUniform1f(worldShader.uSpecStrength, 0.18f)
            roof.draw(worldShader)
            GLES20.glEnable(GLES20.GL_CULL_FACE)
        }

        // Palm Trees (with gentle breeze sway)
        val breeze = sin(worldState.worldTime * 1.4f) * 1.8f
        for (p in IslandWorld.palmTrees) {
            val py = IslandWorld.getTerrainHeight(p.x, p.z) - 0.1f
            val scale = p.height / 7.2f
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, p.x, py, p.z)
            Matrix.rotateM(modelMatrix, 0, p.leanDirDeg, 0f, 1f, 0f)
            Matrix.rotateM(modelMatrix, 0, p.leanAngle + breeze * 0.4f, 0f, 0f, 1f)
            Matrix.scaleM(modelMatrix, 0, scale, scale, scale)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

            GLES20.glUniformMatrix4fv(worldShader.uModelMatrix, 1, false, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(worldShader.uMVPMatrix, 1, false, mvpMatrix, 0)
            GLES20.glUniform4fv(worldShader.uTintColor, 1, whiteTint, 0)

            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textures.woodTexId)
            palmTrunkMesh.draw(worldShader)

            GLES20.glDisable(GLES20.GL_CULL_FACE)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textures.foliageTexId)
            palmLeavesMesh.draw(worldShader)
            GLES20.glEnable(GLES20.GL_CULL_FACE)
        }

        // Rocks
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textures.rockTexId)
        for (r in IslandWorld.rocks) {
            val ry = IslandWorld.getTerrainHeight(r.x, r.z) - 0.25f
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, r.x, ry, r.z)
            Matrix.scaleM(modelMatrix, 0, r.radius, r.height, r.radius)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(worldShader.uModelMatrix, 1, false, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(worldShader.uMVPMatrix, 1, false, mvpMatrix, 0)
            GLES20.glUniform4fv(worldShader.uTintColor, 1, whiteTint, 0)
            rockMesh.draw(worldShader)
        }

        // Boat (if spawned)
        if (worldState.boatSpawned) {
            val boatSpec = GameCatalog.boatById(worldState.inventory.activeBoatId) ?: GameCatalog.boats.first()
            val bobY = IslandWorld.WATER_LEVEL + sin(worldState.worldTime * 2.2f) * 0.08f
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, worldState.boatX, bobY, worldState.boatZ)
            Matrix.rotateM(modelMatrix, 0, worldState.boatYawDeg, 0f, 1f, 0f)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

            GLES20.glUniformMatrix4fv(worldShader.uModelMatrix, 1, false, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(worldShader.uMVPMatrix, 1, false, mvpMatrix, 0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textures.woodTexId)
            Math3D.argbToRgbaArray(boatSpec.hullColorArgb, colorTmp)
            GLES20.glUniform4fv(worldShader.uTintColor, 1, colorTmp, 0)
            boatMesh.first.draw(worldShader)

            GLES20.glUniform1f(worldShader.uUseTexture, 0f)
            Math3D.argbToRgbaArray(boatSpec.sailColorArgb, colorTmp)
            GLES20.glUniform4fv(worldShader.uTintColor, 1, colorTmp, 0)
            boatMesh.second.draw(worldShader)
        }

        // Characters (untextured clean anime shading)
        GLES20.glUniform1f(worldShader.uUseTexture, 0f)

        // NPCs
        for (npc in GameCatalog.npcs) {
            val ny = IslandWorld.getWalkableSurfaceHeight(npc.x, npc.z)
            humanoidRenderer.drawCharacter(
                shader = worldShader,
                vpMatrix = vpMatrix,
                x = npc.x, y = ny, z = npc.z,
                yawDeg = npc.facingYawDeg,
                scale = 1.05f,
                animState = AnimState.IDLE,
                animTime = worldState.animTime + npc.x * 0.3f,
                attackTimer = 0f,
                comboStep = 0,
                hitFlashTimer = 0f,
                frozen = false,
                skinArgb = 0xFFF3C6A5.toInt(),
                coatArgb = npc.coatColorArgb,
                pantsArgb = 0xFF1E293B.toInt(),
                hairArgb = 0xFF1F2430.toInt(),
                hatStyle = npc.hatStyle,
                swordBladeArgb = if (npc.id == "npc_sword") 0xFF7DD3FC.toInt() else null
            )
        }

        // Enemies & Boss
        for (e in worldState.enemies) {
            if (!e.isAlive) continue
            val arch = e.spec.archetype
            val eAnim = when {
                e.isMoving -> AnimState.RUN
                else -> AnimState.COMBAT_READY
            }
            humanoidRenderer.drawCharacter(
                shader = worldShader,
                vpMatrix = vpMatrix,
                x = e.x, y = e.y, z = e.z,
                yawDeg = e.yawDeg,
                scale = arch.scale,
                animState = eAnim,
                animTime = e.animTime,
                attackTimer = e.attackAnimTimer,
                comboStep = 0,
                hitFlashTimer = e.hitFlashTimer,
                frozen = e.freezeTimer > 0f,
                skinArgb = 0xFFE5B493.toInt(),
                coatArgb = arch.shirtColorArgb,
                pantsArgb = 0xFF1F2937.toInt(),
                hairArgb = 0xFF111827.toInt(),
                hatStyle = if (arch.isBoss) HairStyle.CAPTAIN_HAT else HairStyle.PIRATE_BANDANA,
                swordBladeArgb = if (arch.isBoss) 0xFFFFC845.toInt() else null
            )
        }

        // Player Character (hidden in First-Person mode so it doesn't clip camera)
        if (!worldState.isFirstPerson) {
            val cust = worldState.customization
            val sword = GameCatalog.swordById(worldState.inventory.equippedSwordId)
            humanoidRenderer.drawCharacter(
                shader = worldShader,
                vpMatrix = vpMatrix,
                x = worldState.playerX,
                y = worldState.playerY,
                z = worldState.playerZ,
                yawDeg = worldState.playerYawDeg,
                scale = 1.0f,
                animState = worldState.animState,
                animTime = worldState.animTime,
                attackTimer = worldState.attackAnimTimer,
                comboStep = worldState.comboStep,
                hitFlashTimer = worldState.hitFlashTimer,
                frozen = false,
                skinArgb = cust.skinColorArgb,
                coatArgb = cust.coatColorArgb,
                pantsArgb = cust.pantsColorArgb,
                hairArgb = cust.hairColorArgb,
                hatStyle = cust.hairStyle,
                swordBladeArgb = sword?.bladeColorArgb
            )
        }

        // 3. Soft Ground Shadows & Combat / Boss Telegraph Rings (alpha blended)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glDepthMask(false)
        GLES20.glDisable(GLES20.GL_CULL_FACE)

        GLES20.glUseProgram(effectShader.programId)
        if (quality.drawShadows) {
            if (!worldState.isFirstPerson && !worldState.isSwimming && !worldState.isSailing) {
                val gy = IslandWorld.getWalkableSurfaceHeight(worldState.playerX, worldState.playerZ) + 0.05f
                drawShadowDisc(worldState.playerX, gy, worldState.playerZ, 0.72f)
            }
            for (npc in GameCatalog.npcs) {
                val ny = IslandWorld.getWalkableSurfaceHeight(npc.x, npc.z) + 0.05f
                drawShadowDisc(npc.x, ny, npc.z, 0.75f)
            }
            for (e in worldState.enemies) {
                if (!e.isAlive) continue
                drawShadowDisc(e.x, e.y + 0.05f, e.z, 0.78f * e.spec.archetype.scale)
                if (e.isSlamCharging) {
                    val pulse = 1.0f - (e.slamTimer / 1.05f).coerceIn(0f, 1f)
                    colorTmp[0] = 1f; colorTmp[1] = 0.25f; colorTmp[2] = 0.28f; colorTmp[3] = 0.68f
                    drawRing(e.x, e.y + 0.12f, e.z, 6.2f * pulse.coerceAtLeast(0.25f), colorTmp)
                }
            }
        }

        // 4. Animated Ocean Water Surface
        GLES20.glUseProgram(waterShader.programId)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(waterShader.uMVPMatrix, 1, false, mvpMatrix, 0)
        GLES20.glUniform1f(waterShader.uTime, worldState.worldTime)
        GLES20.glUniform3fv(waterShader.uLightDir, 1, lightDir, 0)
        GLES20.glUniform3f(waterShader.uCameraPos, worldState.actualCamX, worldState.actualCamY, worldState.actualCamZ)
        GLES20.glUniform3fv(waterShader.uFogColor, 1, fogColor, 0)
        GLES20.glUniform1f(waterShader.uFogDensity, fogDensity)
        GLES20.glUniform1f(waterShader.uHighQuality, if (quality == com.example.data.GraphicsQuality.LOW) 0f else 1f)
        waterMesh.draw(waterShader)

        // 5. Combat & Skill VFX Bursts (drawn after water so visible everywhere)
        GLES20.glUseProgram(effectShader.programId)
        for (v in worldState.vfxBursts) {
            val t = (v.elapsed / v.duration).coerceIn(0f, 1f)
            val rad = Math3D.lerp(v.startRadius, v.endRadius, t)
            Math3D.argbToRgbaArray(v.colorArgb, colorTmp)
            colorTmp[3] = (1f - t) * 0.78f
            if (v.isRing) {
                drawRing(v.x, v.y, v.z, rad, colorTmp)
            } else {
                drawDisc(v.x, v.y, v.z, rad, colorTmp)
            }
        }

        GLES20.glDepthMask(true)
        GLES20.glDisable(GLES20.GL_BLEND)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
    }

    private fun drawShadowDisc(x: Float, y: Float, z: Float, radius: Float) {
        drawDisc(x, y, z, radius, shadowColor)
    }

    private fun drawDisc(x: Float, y: Float, z: Float, radius: Float, rgba: FloatArray) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        Matrix.scaleM(modelMatrix, 0, radius, 1f, radius)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(effectShader.uMVPMatrix, 1, false, mvpMatrix, 0)
        GLES20.glUniform4fv(effectShader.uColor, 1, rgba, 0)
        discMesh.draw(effectShader.aPosition)
    }

    private fun drawRing(x: Float, y: Float, z: Float, radius: Float, rgba: FloatArray) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        Matrix.scaleM(modelMatrix, 0, radius, 1f, radius)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(effectShader.uMVPMatrix, 1, false, mvpMatrix, 0)
        GLES20.glUniform4fv(effectShader.uColor, 1, rgba, 0)
        ringMesh.draw(effectShader.aPosition)
    }
}
