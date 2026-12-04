package com.example.engine

import com.example.data.ActiveQuestState
import com.example.data.CharacterCustomization
import com.example.data.EnemyArchetype
import com.example.data.FloatingDamageMarker
import com.example.data.GameCatalog
import com.example.data.GameHudSnapshot
import com.example.data.GameSettings
import com.example.data.NpcDefinition
import com.example.data.PlayerInventory
import com.example.data.PlayerStats
import com.example.data.ScreenMarker
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

enum class AnimState {
    IDLE, WALK, RUN, JUMP, FALL, SWIM, COMBAT_READY
}

enum class EnemyAiState {
    PATROL, CHASE, ATTACK, RETURN
}

class RuntimeEnemy(
    val spec: EnemySpawnSpec
) {
    var x: Float = spec.x
    var z: Float = spec.z
    var y: Float = IslandWorld.getWalkableSurfaceHeight(spec.x, spec.z)
    var yawDeg: Float = Random.nextFloat() * 360f
    var health: Float = spec.archetype.maxHealth
    var maxHealth: Float = spec.archetype.maxHealth
    var isAlive: Boolean = true
    var respawnTimer: Float = 0f
    var aiState: EnemyAiState = EnemyAiState.PATROL
    var patrolTargetX: Float = spec.x
    var patrolTargetZ: Float = spec.z
    var patrolWait: Float = Random.nextFloat() * 2f
    var attackCooldown: Float = 0f
    var attackAnimTimer: Float = 0f
    var hitFlashTimer: Float = 0f
    var freezeTimer: Float = 0f
    var isSlamCharging: Boolean = false
    var slamTimer: Float = 0f
    var animTime: Float = Random.nextFloat() * 5f
    var isMoving: Boolean = false
}

class VfxBurst(
    var x: Float,
    var y: Float,
    var z: Float,
    var colorArgb: Int,
    var startRadius: Float,
    var endRadius: Float,
    var duration: Float,
    var elapsed: Float = 0f,
    var isRing: Boolean = true
)

class WorldDamageText(
    val id: Long,
    var x: Float,
    var y: Float,
    var z: Float,
    val text: String,
    val isCrit: Boolean,
    val isHealOrReward: Boolean,
    var elapsed: Float = 0f,
    val duration: Float = 1.05f
)

interface GameWorldListener {
    fun onEnemyDefeated(archetype: EnemyArchetype)
    fun onPlayerStatsMutated(stats: PlayerStats)
    fun onSnapshotUpdated(snapshot: GameHudSnapshot)
    fun onBannerMessage(message: String, isLevelUp: Boolean)
}

class GameWorldState {
    private val lock = Any()
    var listener: GameWorldListener? = null

    // RPG state mirrored for fast 60Hz access
    var stats = PlayerStats()
        private set
    var inventory = PlayerInventory()
        private set
    var customization = CharacterCustomization()
        private set
    var settings = GameSettings()
        private set
    var activeQuest: ActiveQuestState? = null
        private set

    // Player physics & transform
    var playerX = 0f
    var playerY = 3.5f
    var playerZ = 3.5f
    var playerVy = 0f
    var playerYawDeg = 180f
    var isGrounded = true
    var isSwimming = false
    var isSailing = false
    var animState = AnimState.IDLE
    var animTime = 0f
    var combatReadyTimer = 0f
    var attackAnimTimer = 0f
    var attackCooldown = 0f
    var comboStep = 0
    var skillCooldown = 0f
    var dashCooldown = 0f
    var dashTimer = 0f
    var hitFlashTimer = 0f
    var outOfCombatTimer = 0f

    // Boat world state (spawned near wooden dock when player owns/selects a boat)
    var boatSpawned = false
    var boatX = IslandWorld.BOAT_DOCK_SPAWN_X
    var boatZ = IslandWorld.BOAT_DOCK_SPAWN_Z
    var boatYawDeg = 180f

    // Roblox-style camera state
    var camYawDeg = 180f
    var camPitchDeg = 18f
    var camDistance = 9.5f
    var smoothFocusX = 0f
    var smoothFocusY = 4.9f
    var smoothFocusZ = 3.5f
    var actualCamX = 0f
    var actualCamY = 8f
    var actualCamZ = 12f
    val isFirstPerson: Boolean
        get() = camDistance <= 0.65f && !isSailing

    // Input state (written from Compose / Touch thread, read on GL thread)
    @Volatile var inputMoveX = 0f
    @Volatile var inputMoveY = 0f
    @Volatile var inputSprint = false
    @Volatile private var pendingJump = false
    @Volatile private var pendingAttack = false
    @Volatile private var pendingSkill = false
    @Volatile private var pendingDash = false

    val enemies: List<RuntimeEnemy> = IslandWorld.enemySpawns.map { RuntimeEnemy(it) }
    val vfxBursts = mutableListOf<VfxBurst>()
    private val damageTexts = mutableListOf<WorldDamageText>()
    private var nextDamageId = 1L
    private val obstacleTmp = FloatArray(2)
    private val projTmp = FloatArray(4)
    private val projOut = FloatArray(4)

    var worldTime = 0f
        private set
    private var fpsAccumTime = 0f
    private var fpsFrameCount = 0
    private var currentFps = 60
    private var snapshotAccum = 0f

    fun applyLoadedState(
        loadedStats: PlayerStats,
        loadedInv: PlayerInventory,
        loadedCust: CharacterCustomization,
        loadedSettings: GameSettings,
        loadedQuest: ActiveQuestState?,
        x: Float,
        y: Float,
        z: Float,
        yaw: Float
    ) = synchronized(lock) {
        stats = loadedStats
        inventory = loadedInv
        customization = loadedCust
        settings = loadedSettings
        activeQuest = loadedQuest
        playerX = x
        playerZ = z
        playerY = max(y, IslandWorld.getWalkableSurfaceHeight(x, z))
        playerYawDeg = yaw
        camYawDeg = yaw
        smoothFocusX = playerX
        smoothFocusY = playerY + 1.45f
        smoothFocusZ = playerZ
        if (loadedInv.activeBoatId != null) {
            boatSpawned = true
            boatX = IslandWorld.BOAT_DOCK_SPAWN_X
            boatZ = IslandWorld.BOAT_DOCK_SPAWN_Z
            boatYawDeg = 180f
        }
        scaleEnemiesForPlayerLevel(loadedStats.level)
    }

    fun updateStats(newStats: PlayerStats) = synchronized(lock) {
        stats = newStats
        scaleEnemiesForPlayerLevel(newStats.level)
    }

    fun updateInventory(newInv: PlayerInventory) = synchronized(lock) {
        inventory = newInv
        if (newInv.activeBoatId != null && !boatSpawned) {
            boatSpawned = true
            boatX = IslandWorld.BOAT_DOCK_SPAWN_X
            boatZ = IslandWorld.BOAT_DOCK_SPAWN_Z
            boatYawDeg = 180f
        }
    }

    fun spawnActiveBoatAtDock(boatId: String) = synchronized(lock) {
        inventory = inventory.copy(activeBoatId = boatId)
        boatSpawned = true
        boatX = IslandWorld.BOAT_DOCK_SPAWN_X
        boatZ = IslandWorld.BOAT_DOCK_SPAWN_Z
        boatYawDeg = 180f
        isSailing = false
        vfxBursts.add(VfxBurst(boatX, 0.3f, boatZ, 0xFF38BDF8.toInt(), 0.8f, 4.0f, 0.7f, isRing = true))
    }

    fun updateCustomization(newCust: CharacterCustomization) = synchronized(lock) {
        customization = newCust
    }

    fun updateSettings(newSettings: GameSettings) = synchronized(lock) {
        settings = newSettings
    }

    fun updateQuest(quest: ActiveQuestState?) = synchronized(lock) {
        activeQuest = quest
    }

    fun unstuckToSpawn() = synchronized(lock) {
        isSailing = false
        playerX = 0f
        playerZ = 3.5f
        playerY = IslandWorld.getWalkableSurfaceHeight(0f, 3.5f) + 0.2f
        playerVy = 0f
        smoothFocusX = playerX
        smoothFocusY = playerY + 1.45f
        smoothFocusZ = playerZ
    }

    fun toggleBoardBoat(): Boolean = synchronized(lock) {
        if (isSailing) {
            isSailing = false
            // Place player safely toward dock or shore
            val dockDist = Math3D.dist2D(boatX, boatZ, IslandWorld.BOAT_DOCK_SPAWN_X, IslandWorld.BOAT_DOCK_SPAWN_Z)
            if (dockDist < 10f) {
                playerX = 6.5f
                playerZ = 48.0f
                playerY = IslandWorld.DOCK_DECK_Y + 0.2f
            } else {
                playerX = boatX
                playerZ = boatZ
                playerY = IslandWorld.WATER_LEVEL + 0.5f
            }
            playerVy = 2.5f
            return@synchronized true
        } else if (boatSpawned && Math3D.dist2D(playerX, playerZ, boatX, boatZ) < 7.5f) {
            isSailing = true
            isSwimming = false
            playerX = boatX
            playerZ = boatZ
            playerY = IslandWorld.WATER_LEVEL + 0.9f
            playerVy = 0f
            return@synchronized true
        }
        false
    }

    fun rotateCamera(deltaX: Float, deltaY: Float) {
        val sens = 0.24f * settings.cameraSensitivity
        camYawDeg = (camYawDeg - deltaX * sens) % 360f
        val ySign = if (settings.invertY) -1f else 1f
        camPitchDeg = Math3D.clamp(camPitchDeg + deltaY * sens * ySign, -60f, 72f)
    }

    fun zoomCamera(deltaZoom: Float) {
        camDistance = Math3D.clamp(camDistance + deltaZoom, 0.4f, 22f)
    }

    fun requestJump() { pendingJump = true }
    fun requestAttack() { pendingAttack = true }
    fun requestSkill() { pendingSkill = true }
    fun requestDash() { pendingDash = true }

    fun getNearbyNpc(): NpcDefinition? = synchronized(lock) {
        if (isSailing) return@synchronized null
        var best: NpcDefinition? = null
        var bestDist = 4.6f
        for (npc in GameCatalog.npcs) {
            val d = Math3D.dist2D(playerX, playerZ, npc.x, npc.z)
            if (d < bestDist) {
                bestDist = d
                best = npc
            }
        }
        best
    }

    private fun scaleEnemiesForPlayerLevel(playerLevel: Int) {
        val diffBoost = max(0, playerLevel - 1)
        for (e in enemies) {
            val arch = e.spec.archetype
            val scaleFactor = 1f + (diffBoost * 0.04f)
            val newMax = arch.maxHealth * scaleFactor
            val ratio = (e.health / e.maxHealth).coerceIn(0f, 1f)
            e.maxHealth = newMax
            if (e.isAlive) {
                e.health = (newMax * ratio).coerceAtLeast(1f)
            }
        }
    }

    fun step(rawDt: Float, vpMatrix: FloatArray, screenW: Int, screenH: Int) {
        val dt = rawDt.coerceIn(0.001f, 0.05f)
        synchronized(lock) {
            worldTime += dt
            animTime += dt

            // FPS counter
            fpsAccumTime += rawDt
            fpsFrameCount++
            if (fpsAccumTime >= 0.5f) {
                currentFps = (fpsFrameCount / fpsAccumTime).toInt().coerceIn(1, 120)
                fpsAccumTime = 0f
                fpsFrameCount = 0
            }

            if (attackCooldown > 0f) attackCooldown = max(0f, attackCooldown - dt)
            if (attackAnimTimer > 0f) attackAnimTimer = max(0f, attackAnimTimer - dt)
            if (skillCooldown > 0f) skillCooldown = max(0f, skillCooldown - dt)
            if (dashCooldown > 0f) dashCooldown = max(0f, dashCooldown - dt)
            if (dashTimer > 0f) dashTimer = max(0f, dashTimer - dt)
            if (combatReadyTimer > 0f) combatReadyTimer = max(0f, combatReadyTimer - dt)
            if (hitFlashTimer > 0f) hitFlashTimer = max(0f, hitFlashTimer - dt)
            outOfCombatTimer += dt

            // Passive health & energy regeneration
            val regenEnergy = (7.5f + stats.fruitStat * 0.5f) * dt
            val regenHp = if (outOfCombatTimer > 4.5f) stats.maxHealth * 0.035f * dt else 0f
            if (stats.energy < stats.maxEnergy || (regenHp > 0f && stats.health < stats.maxHealth)) {
                stats = stats.copy(
                    health = min(stats.maxHealth, stats.health + regenHp),
                    energy = min(stats.maxEnergy, stats.energy + regenEnergy)
                )
            }

            stepPlayerMovement(dt)
            stepCombatRequests()
            stepEnemies(dt)
            stepVfx(dt)
            stepCamera(dt)

            snapshotAccum += dt
            if (snapshotAccum >= 0.045f) { // ~22 Hz HUD updates
                snapshotAccum = 0f
                publishHudSnapshot(vpMatrix, screenW, screenH)
            }
        }
    }

    private fun stepPlayerMovement(dt: Float) {
        val joyLen = sqrt(inputMoveX * inputMoveX + inputMoveY * inputMoveY)
        val clampedLen = min(1f, joyLen)
        val normX = if (joyLen > 0.01f) inputMoveX / joyLen else 0f
        val normY = if (joyLen > 0.01f) inputMoveY / joyLen else 0f

        if (isSailing) {
            val boatSpec = GameCatalog.boatById(inventory.activeBoatId) ?: GameCatalog.boats.first()
            // Steer boat with A/D (normX) and W/S (normY)
            if (abs(normX) > 0.1f) {
                boatYawDeg = (boatYawDeg - normX * 85f * dt) % 360f
            }
            val forward = -normY * clampedLen // joystick up = negative inputMoveY -> forward
            if (abs(forward) > 0.05f) {
                val fx = Math3D.forwardX(boatYawDeg)
                val fz = Math3D.forwardZ(boatYawDeg)
                val speed = boatSpec.speed * (if (inputSprint) 1.2f else 1.0f)
                val nextX = (boatX + fx * forward * speed * dt).coerceIn(-270f, 270f)
                val nextZ = (boatZ + fz * forward * speed * dt).coerceIn(-270f, 270f)
                val terH = IslandWorld.getTerrainHeight(nextX, nextZ)
                // Prevent beaching boat on land
                if (terH < IslandWorld.WATER_LEVEL - 0.35f) {
                    boatX = nextX
                    boatZ = nextZ
                }
            }
            playerX = boatX
            playerZ = boatZ
            playerY = IslandWorld.WATER_LEVEL + 0.9f + sin(worldTime * 2.2f) * 0.08f
            playerYawDeg = boatYawDeg
            animState = AnimState.IDLE
            pendingJump = false
            return
        }

        // Convert 2D joystick/WASD into world XZ movement relative to camera yaw
        // Note: camera looks in direction (-sin(camYaw), -cos(camYaw)) toward focus
        val yawRad = camYawDeg * Math3D.DEG_TO_RAD
        val camFwdX = -sin(yawRad)
        val camFwdZ = -cos(yawRad)
        val camRightX = cos(yawRad)
        val camRightZ = -sin(yawRad)

        // inputMoveY: negative = UP (forward), positive = DOWN (backward)
        val worldDirX = camRightX * normX + camFwdX * (-normY)
        val worldDirZ = camRightZ * normX + camFwdZ * (-normY)
        val dirLen = sqrt(worldDirX * worldDirX + worldDirZ * worldDirZ)
        val moveX = if (dirLen > 0.001f) worldDirX / dirLen else 0f
        val moveZ = if (dirLen > 0.001f) worldDirZ / dirLen else 0f

        // Dash burst
        if (pendingDash) {
            pendingDash = false
            if (dashCooldown <= 0f && stats.energy >= 12f && !isSwimming) {
                dashCooldown = 1.6f
                dashTimer = 0.22f
                stats = stats.copy(energy = max(0f, stats.energy - 12f))
                val dashYaw = if (clampedLen > 0.1f) atan2(moveX, moveZ) * Math3D.RAD_TO_DEG else playerYawDeg
                playerYawDeg = dashYaw
                vfxBursts.add(VfxBurst(playerX, playerY + 0.8f, playerZ, 0xFF38BDF8.toInt(), 0.4f, 1.9f, 0.35f, isRing = true))
            }
        }

        val isSprinting = (inputSprint || clampedLen > 0.85f) && clampedLen > 0.25f && stats.energy > 2f && !isSwimming
        if (isSprinting) {
            stats = stats.copy(energy = max(0f, stats.energy - 5.5f * dt))
        }

        val baseSpeed = when {
            dashTimer > 0f -> 22.0f
            isSwimming -> 6.8f
            isSprinting -> 12.6f
            else -> 7.8f
        }

        val effectiveMove = if (dashTimer > 0f) 1f else clampedLen
        val vx = if (dashTimer > 0f && clampedLen < 0.1f) Math3D.forwardX(playerYawDeg) * baseSpeed else moveX * baseSpeed * effectiveMove
        val vz = if (dashTimer > 0f && clampedLen < 0.1f) Math3D.forwardZ(playerYawDeg) * baseSpeed else moveZ * baseSpeed * effectiveMove

        val nextX = playerX + vx * dt
        val nextZ = playerZ + vz * dt
        IslandWorld.resolveObstacles(nextX, nextZ, 0.55f, obstacleTmp)
        playerX = obstacleTmp[0]
        playerZ = obstacleTmp[1]

        // Smooth character orientation
        if (isFirstPerson) {
            playerYawDeg = (camYawDeg + 180f) % 360f
        } else if (clampedLen > 0.12f) {
            val targetYaw = atan2(moveX, moveZ) * Math3D.RAD_TO_DEG
            playerYawDeg = Math3D.lerpAngleDeg(playerYawDeg, targetYaw, min(1f, dt * 14f))
        }

        val groundH = IslandWorld.getWalkableSurfaceHeight(playerX, playerZ)
        val inDeepWater = groundH < IslandWorld.WATER_LEVEL - 0.58f && !IslandWorld.isOnDock(playerX, playerZ)

        if (inDeepWater) {
            isSwimming = true
            isGrounded = false
            val swimY = IslandWorld.WATER_LEVEL - 0.82f + sin(worldTime * 3.5f) * 0.08f
            playerY = Math3D.lerp(playerY, swimY, min(1f, dt * 8f))
            playerVy = 0f
            if (pendingJump) {
                pendingJump = false
                playerVy = 8.4f
                playerY = IslandWorld.WATER_LEVEL + 0.1f
                isSwimming = false
            }
        } else {
            isSwimming = false
            if (pendingJump && isGrounded) {
                pendingJump = false
                playerVy = 10.6f
                isGrounded = false
                vfxBursts.add(VfxBurst(playerX, playerY + 0.1f, playerZ, 0xFFE2E8F0.toInt(), 0.3f, 1.2f, 0.3f, isRing = true))
            } else {
                pendingJump = false
            }

            playerVy -= 25.5f * dt
            playerY += playerVy * dt
            if (playerY <= groundH) {
                playerY = groundH
                playerVy = 0f
                isGrounded = true
            } else if (playerY > groundH + 0.18f) {
                isGrounded = false
            }
        }

        // Determine animation state
        animState = when {
            isSwimming -> AnimState.SWIM
            !isGrounded && playerVy > 0.6f -> AnimState.JUMP
            !isGrounded && playerVy <= -1.2f -> AnimState.FALL
            clampedLen > 0.12f && isSprinting -> AnimState.RUN
            clampedLen > 0.12f -> AnimState.WALK
            combatReadyTimer > 0f -> AnimState.COMBAT_READY
            else -> AnimState.IDLE
        }
    }

    private fun stepCombatRequests() {
        val style = GameCatalog.styleById(inventory.equippedStyleId)
        val equippedSword = GameCatalog.swordById(inventory.equippedSwordId)
        val equippedFruit = GameCatalog.fruitById(inventory.equippedFruitId)

        if (pendingAttack) {
            pendingAttack = false
            if (attackCooldown <= 0f && !isSailing) {
                val cd = (0.38f / style.speedMultiplier).coerceAtLeast(0.22f)
                attackCooldown = cd
                attackAnimTimer = 0.28f
                combatReadyTimer = 3.5f
                comboStep = (comboStep + 1) % 3

                // Face camera direction in first person or snap slightly toward nearest enemy in cone
                val reach = 3.2f + (equippedSword?.rangeBonus ?: 0f)
                val baseMelee = (11f + stats.meleeStat * 3.8f) * style.damageMultiplier
                val swordBonus = if (equippedSword != null) equippedSword.bonusDamage + stats.swordStat * 3.4f else 0f
                val comboMult = if (comboStep == 2) 1.35f else 1.0f
                val isCrit = comboStep == 2 || Random.nextFloat() < 0.15f
                val damage = ((baseMelee + swordBonus) * comboMult * (if (isCrit) 1.35f else 1.0f)).coerceAtLeast(5f)

                val slashColor = equippedSword?.bladeColorArgb ?: style.auraColorArgb
                val fx = Math3D.forwardX(playerYawDeg)
                val fz = Math3D.forwardZ(playerYawDeg)
                vfxBursts.add(
                    VfxBurst(
                        x = playerX + fx * 1.4f,
                        y = playerY + 1.1f,
                        z = playerZ + fz * 1.4f,
                        colorArgb = slashColor,
                        startRadius = 0.5f,
                        endRadius = reach * 0.65f,
                        duration = 0.22f,
                        isRing = true
                    )
                )

                var hitAny = false
                for (enemy in enemies) {
                    if (!enemy.isAlive) continue
                    val dx = enemy.x - playerX
                    val dz = enemy.z - playerZ
                    val dist = sqrt(dx * dx + dz * dz)
                    if (dist <= reach + (if (enemy.spec.archetype.isBoss) 0.9f else 0.3f)) {
                        // Broad 140-degree forward cone or close proximity
                        val dot = if (dist > 0.01f) (dx / dist) * fx + (dz / dist) * fz else 1f
                        if (dist < 1.8f || dot > 0.15f) {
                            damageEnemy(enemy, damage, isCrit, knockback = if (comboStep == 2) 3.4f else 1.6f)
                            hitAny = true
                        }
                    }
                }
                if (hitAny) {
                    outOfCombatTimer = 0f
                }
            }
        }

        if (pendingSkill) {
            pendingSkill = false
            if (skillCooldown <= 0f && !isSailing) {
                val energyCost = equippedFruit?.energyCost ?: 18f
                if (stats.energy >= energyCost) {
                    val cd = equippedFruit?.cooldownSec ?: 3.8f
                    skillCooldown = cd
                    attackAnimTimer = 0.36f
                    combatReadyTimer = 4.0f
                    stats = stats.copy(energy = max(0f, stats.energy - energyCost))
                    listener?.onPlayerStatsMutated(stats)

                    val fx = Math3D.forwardX(playerYawDeg)
                    val fz = Math3D.forwardZ(playerYawDeg)
                    val burstX = if (equippedFruit?.id == "fruit_flame") playerX + fx * 3.0f else playerX
                    val burstZ = if (equippedFruit?.id == "fruit_flame") playerZ + fz * 3.0f else playerZ
                    val aoeRadius = if (equippedFruit != null) 5.8f else 4.2f
                    val color = equippedFruit?.elementColorArgb ?: style.auraColorArgb
                    val baseDmg = if (equippedFruit != null) {
                        equippedFruit.basePower + stats.fruitStat * 6.5f + stats.level * 3f
                    } else {
                        (24f + stats.meleeStat * 5.2f) * style.damageMultiplier
                    }

                    vfxBursts.add(VfxBurst(burstX, playerY + 0.5f, burstZ, color, 0.8f, aoeRadius, 0.48f, isRing = true))
                    vfxBursts.add(VfxBurst(burstX, playerY + 1.2f, burstZ, color, 0.4f, aoeRadius * 0.65f, 0.36f, isRing = false))

                    for (enemy in enemies) {
                        if (!enemy.isAlive) continue
                        val d = Math3D.dist2D(burstX, burstZ, enemy.x, enemy.z)
                        if (d <= aoeRadius + 0.8f) {
                            damageEnemy(enemy, baseDmg, isCrit = true, knockback = 4.6f)
                            if (equippedFruit?.id == "fruit_ice") {
                                enemy.freezeTimer = 2.4f
                            }
                        }
                    }
                } else {
                    listener?.onBannerMessage("Not enough Energy!", false)
                }
            }
        }
    }

    private fun damageEnemy(enemy: RuntimeEnemy, amount: Float, isCrit: Boolean, knockback: Float) {
        val dmgInt = amount.toInt().coerceAtLeast(1)
        enemy.health = max(0f, enemy.health - dmgInt)
        enemy.hitFlashTimer = 0.22f
        enemy.aiState = EnemyAiState.CHASE

        // Knockback away from player
        val dx = enemy.x - playerX
        val dz = enemy.z - playerZ
        val d = sqrt(dx * dx + dz * dz).coerceAtLeast(0.01f)
        val kb = if (enemy.spec.archetype.isBoss) knockback * 0.35f else knockback
        IslandWorld.resolveObstacles(enemy.x + (dx / d) * kb * 0.35f, enemy.z + (dz / d) * kb * 0.35f, 0.6f, obstacleTmp)
        enemy.x = obstacleTmp[0]
        enemy.z = obstacleTmp[1]
        enemy.y = IslandWorld.getWalkableSurfaceHeight(enemy.x, enemy.z)

        damageTexts.add(
            WorldDamageText(
                id = nextDamageId++,
                x = enemy.x + (Random.nextFloat() - 0.5f) * 0.6f,
                y = enemy.y + 2.3f * enemy.spec.archetype.scale,
                z = enemy.z,
                text = if (isCrit) "CRIT -$dmgInt!" else "-$dmgInt",
                isCrit = isCrit,
                isHealOrReward = false
            )
        )

        if (enemy.health <= 0f) {
            enemy.isAlive = false
            enemy.respawnTimer = enemy.spec.archetype.respawnSeconds
            enemy.isSlamCharging = false
            vfxBursts.add(
                VfxBurst(
                    enemy.x, enemy.y + 1.0f, enemy.z,
                    enemy.spec.archetype.accentColorArgb,
                    0.5f, 2.8f, 0.5f, isRing = false
                )
            )
            val arch = enemy.spec.archetype
            damageTexts.add(
                WorldDamageText(
                    id = nextDamageId++,
                    x = enemy.x,
                    y = enemy.y + 2.9f,
                    z = enemy.z,
                    text = "+${arch.xpReward} XP  +${arch.beliReward} Beli",
                    isCrit = false,
                    isHealOrReward = true,
                    duration = 1.45f
                )
            )
            listener?.onEnemyDefeated(arch)
        }
    }

    private fun stepEnemies(dt: Float) {
        for (enemy in enemies) {
            if (!enemy.isAlive) {
                enemy.respawnTimer -= dt
                if (enemy.respawnTimer <= 0f) {
                    enemy.isAlive = true
                    enemy.health = enemy.maxHealth
                    enemy.x = enemy.spec.x
                    enemy.z = enemy.spec.z
                    enemy.y = IslandWorld.getWalkableSurfaceHeight(enemy.x, enemy.z)
                    enemy.aiState = EnemyAiState.PATROL
                    enemy.freezeTimer = 0f
                    enemy.isSlamCharging = false
                    vfxBursts.add(VfxBurst(enemy.x, enemy.y + 0.3f, enemy.z, 0xFF2CE6D8.toInt(), 0.4f, 2.0f, 0.5f, isRing = true))
                }
                continue
            }

            enemy.animTime += dt
            if (enemy.hitFlashTimer > 0f) enemy.hitFlashTimer = max(0f, enemy.hitFlashTimer - dt)
            if (enemy.attackCooldown > 0f) enemy.attackCooldown = max(0f, enemy.attackCooldown - dt)
            if (enemy.attackAnimTimer > 0f) enemy.attackAnimTimer = max(0f, enemy.attackAnimTimer - dt)
            if (enemy.freezeTimer > 0f) {
                enemy.freezeTimer = max(0f, enemy.freezeTimer - dt)
                enemy.isMoving = false
                continue
            }

            val arch = enemy.spec.archetype
            val distToPlayer = Math3D.dist2D(enemy.x, enemy.z, playerX, playerZ)
            val distToHome = Math3D.dist2D(enemy.x, enemy.z, enemy.spec.x, enemy.spec.z)
            val aggroRange = if (arch.isBoss) 18f else 14f
            val leashRange = if (arch.isBoss) 24f else 22f
            val attackRange = if (arch.isBoss) 3.1f else 2.2f

            // Boss Slam AoE state
            if (enemy.isSlamCharging) {
                enemy.slamTimer -= dt
                enemy.isMoving = false
                if (enemy.slamTimer <= 0f) {
                    enemy.isSlamCharging = false
                    enemy.attackCooldown = 2.6f
                    enemy.attackAnimTimer = 0.45f
                    vfxBursts.add(VfxBurst(enemy.x, enemy.y + 0.25f, enemy.z, 0xFFFF4D5A.toInt(), 0.8f, 6.2f, 0.45f, isRing = true))
                    if (distToPlayer <= 6.2f && !isSailing) {
                        damagePlayer(arch.attackDamage * 1.45f)
                    }
                }
                continue
            }

            // State transitions
            if (isSailing || distToHome > leashRange) {
                enemy.aiState = EnemyAiState.RETURN
            } else if (distToPlayer <= attackRange) {
                enemy.aiState = EnemyAiState.ATTACK
            } else if (distToPlayer <= aggroRange && enemy.aiState != EnemyAiState.RETURN) {
                enemy.aiState = EnemyAiState.CHASE
            } else if (distToHome < 1.2f && enemy.aiState == EnemyAiState.RETURN) {
                enemy.aiState = EnemyAiState.PATROL
                enemy.health = min(enemy.maxHealth, enemy.health + enemy.maxHealth * 0.1f * dt)
            }

            when (enemy.aiState) {
                EnemyAiState.PATROL -> {
                    val dPat = Math3D.dist2D(enemy.x, enemy.z, enemy.patrolTargetX, enemy.patrolTargetZ)
                    if (dPat < 0.7f) {
                        enemy.isMoving = false
                        enemy.patrolWait -= dt
                        if (enemy.patrolWait <= 0f) {
                            val angle = Random.nextFloat() * (Math.PI * 2.0).toFloat()
                            val rad = 2.5f + Random.nextFloat() * 3.5f
                            enemy.patrolTargetX = enemy.spec.x + cos(angle) * rad
                            enemy.patrolTargetZ = enemy.spec.z + sin(angle) * rad
                            enemy.patrolWait = 1.5f + Random.nextFloat() * 2.5f
                        }
                    } else {
                        moveEnemyToward(enemy, enemy.patrolTargetX, enemy.patrolTargetZ, 2.3f, dt)
                    }
                }
                EnemyAiState.CHASE -> {
                    val chaseSpeed = if (arch.isBoss) 5.6f else 4.9f
                    moveEnemyToward(enemy, playerX, playerZ, chaseSpeed, dt)
                }
                EnemyAiState.RETURN -> {
                    moveEnemyToward(enemy, enemy.spec.x, enemy.spec.z, 6.2f, dt)
                }
                EnemyAiState.ATTACK -> {
                    enemy.isMoving = false
                    val targetYaw = atan2(playerX - enemy.x, playerZ - enemy.z) * Math3D.RAD_TO_DEG
                    enemy.yawDeg = Math3D.lerpAngleDeg(enemy.yawDeg, targetYaw, min(1f, dt * 10f))
                    if (enemy.attackCooldown <= 0f) {
                        if (arch.isBoss && Random.nextFloat() < 0.35f) {
                            enemy.isSlamCharging = true
                            enemy.slamTimer = 1.05f
                        } else {
                            enemy.attackCooldown = if (arch.isBoss) 1.35f else 1.55f
                            enemy.attackAnimTimer = 0.32f
                            if (distToPlayer <= attackRange + 0.65f && !isSailing) {
                                damagePlayer(arch.attackDamage)
                            }
                        }
                    }
                }
            }
        }
    }

    private fun moveEnemyToward(enemy: RuntimeEnemy, tx: Float, tz: Float, speed: Float, dt: Float) {
        val dx = tx - enemy.x
        val dz = tz - enemy.z
        val dist = sqrt(dx * dx + dz * dz)
        if (dist < 0.05f) {
            enemy.isMoving = false
            return
        }
        enemy.isMoving = true
        val nx = dx / dist
        val nz = dz / dist
        val targetYaw = atan2(nx, nz) * Math3D.RAD_TO_DEG
        enemy.yawDeg = Math3D.lerpAngleDeg(enemy.yawDeg, targetYaw, min(1f, dt * 9f))

        IslandWorld.resolveObstacles(enemy.x + nx * speed * dt, enemy.z + nz * speed * dt, 0.55f, obstacleTmp)
        // Avoid walking deep into ocean
        val nextH = IslandWorld.getWalkableSurfaceHeight(obstacleTmp[0], obstacleTmp[1])
        if (nextH > IslandWorld.WATER_LEVEL - 0.1f) {
            enemy.x = obstacleTmp[0]
            enemy.z = obstacleTmp[1]
            enemy.y = nextH
        }
    }

    private fun damagePlayer(rawAmount: Float) {
        val defenseMitigation = 1f / (1f + (stats.defenseStat - 1) * 0.04f)
        val dmg = (rawAmount * defenseMitigation).coerceAtLeast(2f)
        val newHp = stats.health - dmg
        hitFlashTimer = 0.25f
        outOfCombatTimer = 0f

        damageTexts.add(
            WorldDamageText(
                id = nextDamageId++,
                x = playerX,
                y = playerY + 2.3f,
                z = playerZ,
                text = "-${dmg.toInt()}",
                isCrit = false,
                isHealOrReward = false
            )
        )

        if (newHp <= 0f) {
            // Respawn safely at Central Spawn Plaza without losing XP/Level/Beli
            stats = stats.copy(health = stats.maxHealth, energy = stats.maxEnergy)
            playerX = 0f
            playerZ = 3.5f
            playerY = IslandWorld.getWalkableSurfaceHeight(0f, 3.5f) + 0.3f
            playerVy = 0f
            isSailing = false
            listener?.onPlayerStatsMutated(stats)
            listener?.onBannerMessage("Defeated! Respawned at Central Plaza.", false)
        } else {
            stats = stats.copy(health = newHp)
            listener?.onPlayerStatsMutated(stats)
        }
    }

    private fun stepVfx(dt: Float) {
        val vIt = vfxBursts.iterator()
        while (vIt.hasNext()) {
            val v = vIt.next()
            v.elapsed += dt
            if (v.elapsed >= v.duration) vIt.remove()
        }
        val dIt = damageTexts.iterator()
        while (dIt.hasNext()) {
            val d = dIt.next()
            d.elapsed += dt
            d.y += 1.35f * dt
            if (d.elapsed >= d.duration) dIt.remove()
        }
    }

    private fun stepCamera(dt: Float) {
        val targetFocusX = playerX
        val targetFocusY = playerY + (if (isSailing) 1.6f else 1.5f)
        val targetFocusZ = playerZ
        val smooth = min(1f, dt * 16f)
        smoothFocusX = Math3D.lerp(smoothFocusX, targetFocusX, smooth)
        smoothFocusY = Math3D.lerp(smoothFocusY, targetFocusY, smooth)
        smoothFocusZ = Math3D.lerp(smoothFocusZ, targetFocusZ, smooth)

        if (isFirstPerson) {
            actualCamX = smoothFocusX
            actualCamY = smoothFocusY + 0.1f
            actualCamZ = smoothFocusZ
        } else {
            val pitchRad = camPitchDeg * Math3D.DEG_TO_RAD
            val yawRad = camYawDeg * Math3D.DEG_TO_RAD
            val horiz = cos(pitchRad) * camDistance
            val vert = sin(pitchRad) * camDistance
            val cx = smoothFocusX + sin(yawRad) * horiz
            val cz = smoothFocusZ + cos(yawRad) * horiz
            var cy = smoothFocusY + vert

            // Clamp camera above ground & water to prevent clipping
            val minGround = max(IslandWorld.getWalkableSurfaceHeight(cx, cz), IslandWorld.WATER_LEVEL) + 0.55f
            if (cy < minGround) cy = minGround
            actualCamX = cx
            actualCamY = cy
            actualCamZ = cz
        }
    }

    private fun publishHudSnapshot(vpMatrix: FloatArray, screenW: Int, screenH: Int) {
        val markers = mutableListOf<ScreenMarker>()
        if (screenW > 0 && screenH > 0) {
            for (npc in GameCatalog.npcs) {
                val dist = Math3D.dist2D(playerX, playerZ, npc.x, npc.z)
                if (dist <= 38f) {
                    val ny = IslandWorld.getWalkableSurfaceHeight(npc.x, npc.z) + 2.45f
                    if (Math3D.projectWorldToScreen(npc.x, ny, npc.z, vpMatrix, screenW, screenH, projTmp, projOut)) {
                        markers.add(
                            ScreenMarker(
                                id = npc.id,
                                label = "${npc.name} (${npc.roleTitle})",
                                level = 0,
                                screenX = projOut[0],
                                screenY = projOut[1],
                                healthRatio = 1f,
                                isNpc = true,
                                isBoss = false,
                                distance = dist,
                                accentArgb = npc.accentColorArgb
                            )
                        )
                    }
                }
            }
            for (e in enemies) {
                if (!e.isAlive) continue
                val dist = Math3D.dist2D(playerX, playerZ, e.x, e.z)
                val maxVis = if (e.spec.archetype.isBoss) 55f else 28f
                if (dist <= maxVis) {
                    val ey = e.y + 2.4f * e.spec.archetype.scale
                    if (Math3D.projectWorldToScreen(e.x, ey, e.z, vpMatrix, screenW, screenH, projTmp, projOut)) {
                        markers.add(
                            ScreenMarker(
                                id = e.spec.id,
                                label = e.spec.archetype.displayName,
                                level = e.spec.archetype.level,
                                screenX = projOut[0],
                                screenY = projOut[1],
                                healthRatio = (e.health / e.maxHealth).coerceIn(0f, 1f),
                                isNpc = false,
                                isBoss = e.spec.archetype.isBoss,
                                distance = dist,
                                accentArgb = e.spec.archetype.accentColorArgb
                            )
                        )
                    }
                }
            }
        }

        val dmgList = mutableListOf<FloatingDamageMarker>()
        if (screenW > 0 && screenH > 0) {
            for (d in damageTexts) {
                if (Math3D.projectWorldToScreen(d.x, d.y, d.z, vpMatrix, screenW, screenH, projTmp, projOut)) {
                    val alpha = (1f - (d.elapsed / d.duration)).coerceIn(0f, 1f)
                    dmgList.add(
                        FloatingDamageMarker(
                            id = d.id,
                            text = d.text,
                            screenX = projOut[0],
                            screenY = projOut[1],
                            alpha = alpha,
                            isCrit = d.isCrit,
                            isHealOrReward = d.isHealOrReward
                        )
                    )
                }
            }
        }

        val fruit = GameCatalog.fruitById(inventory.equippedFruitId)
        val style = GameCatalog.styleById(inventory.equippedStyleId)
        val skillName = fruit?.skillName ?: "${style.name.substringBefore(" ")} Blast"
        val maxSkillCd = fruit?.cooldownSec ?: 3.8f
        val skillFrac = (skillCooldown / maxSkillCd).coerceIn(0f, 1f)
        val nearbyNpc = getNearbyNpc()
        val canBoard = isSailing || (boatSpawned && Math3D.dist2D(playerX, playerZ, boatX, boatZ) < 7.5f)

        val snapshot = GameHudSnapshot(
            stats = stats,
            inventory = inventory,
            customization = customization,
            settings = settings,
            activeQuest = activeQuest,
            zoneName = IslandWorld.getZoneName(playerX, playerZ),
            fps = currentFps,
            isFirstPerson = isFirstPerson,
            isSwimming = isSwimming,
            isSailing = isSailing,
            isSprinting = animState == AnimState.RUN,
            isCombatReady = combatReadyTimer > 0f,
            nearbyNpc = nearbyNpc,
            canBoardBoat = canBoard,
            skillName = skillName,
            skillCooldownFraction = skillFrac,
            skillEnergyCost = fruit?.energyCost ?: 18f,
            markers = markers,
            damageMarkers = dmgList,
            cameraZoomNormalized = ((camDistance - 0.4f) / (22f - 0.4f)).coerceIn(0f, 1f)
        )
        listener?.onSnapshotUpdated(snapshot)
    }
}
